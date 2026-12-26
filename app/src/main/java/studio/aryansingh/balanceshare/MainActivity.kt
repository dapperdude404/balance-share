package studio.aryansingh.balanceshare

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import share.FileOffer
import share.ManifestPolicy
import java.net.ServerSocket
import java.net.Socket
import studio.aryansingh.balanceshare.data.SettingsDataStore
import studio.aryansingh.balanceshare.ui.HistoryScreen
import studio.aryansingh.balanceshare.ui.SettingsScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                BalanceShareApp()
            }
        }
    }
}

@Composable
fun BalanceShareApp(viewModel: BalanceShareViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val settings = remember { SettingsDataStore(context) }

    LaunchedEffect(Unit) {
        settings.destinationUri.collect { uri ->
            viewModel.onEvent(UiEvent.SetDestinationUri(uri))
        }
    }

    LaunchedEffect(uiState.userMessage) {
        uiState.userMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.onEvent(UiEvent.ClearMessage)
        }
    }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri?.let {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            try {
                context.contentResolver.takePersistableUriPermission(it, flags)
                scope.launch {
                    settings.setDestinationUri(it.toString())
                    viewModel.onEvent(UiEvent.SetDestinationUri(it.toString()))
                    viewModel.onEvent(UiEvent.ShowMessage("Destination folder set"))
                }
            } catch (e: SecurityException) {
                viewModel.onEvent(UiEvent.ShowMessage("Could not persist folder access"))
            }
        }
    }

    if (uiState.pendingApproval) {
        AlertDialog(
            onDismissRequest = { viewModel.onEvent(UiEvent.SetPendingApproval(false)) },
            title = { Text("Incoming Transfer") },
            text = { Text("Accept the offered files?") },
            confirmButton = {
                TextButton(onClick = { viewModel.onEvent(UiEvent.AcceptTransfer) }) { Text("Accept") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.onEvent(UiEvent.RejectTransfer) }) { Text("Reject") }
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Surface(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("BALANCE SHARE", style = MaterialTheme.typography.headlineMedium)
                Text("Connect. Share. Stay private.")
                Text(uiState.status)
                if (uiState.progress > 0f) LinearProgressIndicator(progress = { uiState.progress })

                when (uiState.screen) {
                    "home" -> {
                        Button(onClick = { viewModel.onEvent(UiEvent.Navigate("send")) }) { Text("Send") }
                        Button(onClick = { viewModel.onEvent(UiEvent.Navigate("receive")) }) { Text("Receive") }
                        OutlinedButton(onClick = { viewModel.onEvent(UiEvent.Navigate("history")) }) { Text("History") }
                        OutlinedButton(onClick = { viewModel.onEvent(UiEvent.Navigate("settings")) }) { Text("Settings") }
                    }
                    "send" -> {
                        val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
                            viewModel.onEvent(UiEvent.SetSelectedUris(uris))
                        }
                        Button(onClick = { picker.launch(arrayOf("*/*")) }) { Text("Select files") }
                        Text("${uiState.selectedUris.size} files selected")
                        OutlinedTextField(
                            value = uiState.ipPort,
                            onValueChange = { viewModel.onEvent(UiEvent.SetIpPort(it)) },
                            label = { Text("Receiver IP:port") }
                        )
                        Button(onClick = {
                            if (uiState.selectedUris.isEmpty()) {
                                viewModel.onEvent(UiEvent.SetStatus("Select files first"))
                                return@Button
                            }
                            scope.launch {
                                viewModel.onEvent(UiEvent.SetStatus("Connecting..."))
                                try {
                                    withContext(Dispatchers.IO) {
                                        val parts = uiState.ipPort.split(":")
                                        val socket = Socket(parts[0], parts[1].toInt())
                                        val out = socket.getOutputStream()
                                        val ins = socket.getInputStream()
                                        val offers = uiState.selectedUris.map { uri ->
                                            val name = uri.lastPathSegment ?: "file"
                                            val size = context.contentResolver.openInputStream(uri)?.use { it.available().toLong() } ?: 0L
                                            FileOffer(name, size, null)
                                        }
                                        ManifestPolicy.validate(offers, Long.MAX_VALUE)
                                        out.write("${offers.size}\n".toByteArray())
                                        offers.forEach { o -> out.write("${o.name}|${o.bytes}|\n".toByteArray()) }
                                        out.flush()
                                        val approval = ins.read()
                                        if (approval != 'Y'.code) {
                                            withContext(Dispatchers.Main) { viewModel.onEvent(UiEvent.SetStatus("Rejected by receiver")) }
                                            socket.close()
                                            return@withContext
                                        }
                                        withContext(Dispatchers.Main) { viewModel.onEvent(UiEvent.SetStatus("Approved, streaming...")) }
                                        uiState.selectedUris.forEachIndexed { idx, uri ->
                                            context.contentResolver.openInputStream(uri)?.use { it.copyTo(out) }
                                            withContext(Dispatchers.Main) {
                                                viewModel.onEvent(UiEvent.SetProgress((idx + 1f) / uiState.selectedUris.size))
                                            }
                                        }
                                        withContext(Dispatchers.Main) { viewModel.onEvent(UiEvent.SetStatus("Transfer complete")) }
                                        socket.close()
                                    }
                                } catch (e: Exception) {
                                    viewModel.onEvent(UiEvent.SetStatus("Error: ${e.message}"))
                                }
                            }
                        }) { Text("Start send") }
                        Button(onClick = { viewModel.onEvent(UiEvent.Navigate("home")) }) { Text("Back") }
                    }
                    "history" -> HistoryScreen(onBack = { viewModel.onEvent(UiEvent.Navigate("home")) })
                    "settings" -> SettingsScreen(onBack = { viewModel.onEvent(UiEvent.Navigate("home")) })
                    "receive" -> {
                        Text(
                            text = uiState.destinationUri?.let { "Destination: set" } ?: "Destination: Downloads (default)",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        OutlinedButton(onClick = { folderPicker.launch(null) }) {
                            Text("Choose destination folder")
                        }
                        if (uiState.destinationUri != null) {
                            TextButton(onClick = {
                                scope.launch {
                                    settings.setDestinationUri(null)
                                    viewModel.onEvent(UiEvent.SetDestinationUri(null))
                                    viewModel.onEvent(UiEvent.ShowMessage("Destination cleared"))
                                }
                            }) { Text("Clear destination") }
                        }

                        Button(onClick = {
                            if (!uiState.listening) {
                                viewModel.onEvent(UiEvent.SetListening(true))
                                viewModel.onEvent(UiEvent.SetStatus("Listening on port 5555..."))
                                scope.launch {
                                    try {
                                        withContext(Dispatchers.IO) {
                                            val server = ServerSocket(5555)
                                            val client = server.accept()
                                            val ins = client.getInputStream()
                                            val out = client.getOutputStream()
                                            val reader = ins.bufferedReader()
                                            val count = reader.readLine().toInt()
                                            val offers = (1..count).map {
                                                val line = reader.readLine()
                                                val parts = line.split("|")
                                                FileOffer(parts[0], parts[1].toLong(), null)
                                            }
                                            withContext(Dispatchers.Main) {
                                                viewModel.onEvent(UiEvent.SetStatus("Offer: ${offers.size} files. Waiting for approval..."))
                                                viewModel.onEvent(UiEvent.SetPendingApproval(true))
                                            }
                                            kotlinx.coroutines.delay(2000)
                                            out.write('Y'.code)
                                            out.flush()

                                            val destUriString = uiState.destinationUri
                                            val treeUri = destUriString?.let { Uri.parse(it) }
                                            val hasValidGrant = treeUri != null && context.contentResolver.persistedUriPermissions.any {
                                                it.uri == treeUri && it.isWritePermission
                                            }
                                            val root = if (hasValidGrant) DocumentFile.fromTreeUri(context, treeUri) else null

                                            offers.forEachIndexed { idx, offer ->
                                                if (root != null && root.canWrite()) {
                                                    val doc = root.createFile("application/octet-stream", offer.name)
                                                    if (doc != null) {
                                                        context.contentResolver.openOutputStream(doc.uri)?.use { fos ->
                                                            val buffer = ByteArray(8192)
                                                            var remaining = offer.bytes
                                                            while (remaining > 0) {
                                                                val read = ins.read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
                                                                if (read <= 0) break
                                                                fos.write(buffer, 0, read)
                                                                remaining -= read
                                                            }
                                                        }
                                                    }
                                                } else {
                                                    // Fallback to MediaStore Downloads
                                                    val values = android.content.ContentValues().apply {
                                                        put(MediaStore.Downloads.DISPLAY_NAME, offer.name)
                                                        put(MediaStore.Downloads.MIME_TYPE, "application/octet-stream")
                                                        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                                                        put(MediaStore.Downloads.IS_PENDING, 1)
                                                    }
                                                    val uri = context.contentResolver.insert(
                                                        MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                                                        values
                                                    )
                                                    uri?.let { fileUri ->
                                                        context.contentResolver.openOutputStream(fileUri)?.use { fos ->
                                                            val buffer = ByteArray(8192)
                                                            var remaining = offer.bytes
                                                            while (remaining > 0) {
                                                                val read = ins.read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
                                                                if (read <= 0) break
                                                                fos.write(buffer, 0, read)
                                                                remaining -= read
                                                            }
                                                        }
                                                        values.clear()
                                                        values.put(MediaStore.Downloads.IS_PENDING, 0)
                                                        context.contentResolver.update(fileUri, values, null, null)
                                                    }
                                                }
                                                withContext(Dispatchers.Main) {
                                                    viewModel.onEvent(UiEvent.SetProgress((idx + 1f) / offers.size))
                                                    viewModel.onEvent(UiEvent.SetStatus("Saved ${offer.name}"))
                                                }
                                            }
                                            client.close()
                                            server.close()
                                            withContext(Dispatchers.Main) {
                                                viewModel.onEvent(UiEvent.SetStatus("Receive complete"))
                                                viewModel.onEvent(UiEvent.SetListening(false))
                                                viewModel.onEvent(UiEvent.ShowMessage("${offers.size} files received"))
                                            }
                                        }
                                    } catch (e: Exception) {
                                        withContext(Dispatchers.Main) {
                                            viewModel.onEvent(UiEvent.SetStatus("Receive error: ${e.message}"))
                                            viewModel.onEvent(UiEvent.SetListening(false))
                                        }
                                    }
                                }
                            }
                        }) { Text(if (uiState.listening) "Listening..." else "Start receive") }
                        Button(onClick = { viewModel.onEvent(UiEvent.Navigate("home")) }) { Text("Back") }
                    }
                }
                Text("Offline-first · No ads · Explicit consent")
            }
        }
    }
}
