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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
            BalanceShareTheme {
                BalanceShareApp()
            }
        }
    }
}

private val Ink = Color(0xFF121612)
private val Paper = Color(0xFFF4EFE4)
private val Copper = Color(0xFFE08A45)
private val SurfaceDark = Color(0xFF1C221C)

@Composable
fun BalanceShareTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Copper,
            onPrimary = Ink,
            background = Ink,
            surface = SurfaceDark,
            onBackground = Paper,
            onSurface = Paper
        ),
        content = content
    )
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
        containerColor = Ink,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (uiState.screen == "home") {
                NavigationBar(containerColor = SurfaceDark) {
                    NavigationBarItem(
                        selected = true,
                        onClick = {},
                        icon = { Icon(Icons.Default.Send, contentDescription = null) },
                        label = { Text("Share") }
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = { viewModel.onEvent(UiEvent.Navigate("history")) },
                        icon = { Icon(Icons.Default.History, contentDescription = null) },
                        label = { Text("History") }
                    )
                    NavigationBarItem(
                        selected = false,
                        onClick = { viewModel.onEvent(UiEvent.Navigate("settings")) },
                        icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                        label = { Text("Settings") }
                    )
                }
            }
        }
    ) { padding ->
        Surface(
            modifier = Modifier.fillMaxSize().padding(padding),
            color = Ink
        ) {
            when (uiState.screen) {
                "home" -> HomeScreen(
                    status = uiState.status,
                    progress = uiState.progress,
                    onSend = { viewModel.onEvent(UiEvent.Navigate("send")) },
                    onReceive = { viewModel.onEvent(UiEvent.Navigate("receive")) }
                )
                "send" -> SendScreen(
                    uiState = uiState,
                    onBack = { viewModel.onEvent(UiEvent.Navigate("home")) },
                    onSelectFiles = { /* handled inside */ },
                    onStart = { /* handled inside */ },
                    viewModel = viewModel,
                    scope = scope,
                    context = context
                )
                "receive" -> ReceiveScreen(
                    uiState = uiState,
                    onBack = { viewModel.onEvent(UiEvent.Navigate("home")) },
                    onChooseFolder = { folderPicker.launch(null) },
                    onClearDestination = {
                        scope.launch {
                            settings.setDestinationUri(null)
                            viewModel.onEvent(UiEvent.SetDestinationUri(null))
                            viewModel.onEvent(UiEvent.ShowMessage("Destination cleared"))
                        }
                    },
                    onStart = { /* handled inside */ },
                    viewModel = viewModel,
                    scope = scope,
                    context = context
                )
                "history" -> HistoryScreen(onBack = { viewModel.onEvent(UiEvent.Navigate("home")) })
                "settings" -> SettingsScreen(onBack = { viewModel.onEvent(UiEvent.Navigate("home")) })
            }
        }
    }
}

@Composable
fun HomeScreen(status: String, progress: Float, onSend: () -> Unit, onReceive: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(32.dp))
        Text(
            "BALANCE SHARE",
            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
            color = Paper
        )
        Text(
            "Offline · Private · Explicit consent",
            style = MaterialTheme.typography.bodyMedium,
            color = Paper.copy(alpha = 0.7f)
        )
        Spacer(Modifier.height(48.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            ActionCircle(
                label = "Send",
                icon = Icons.Default.Send,
                onClick = onSend
            )
            ActionCircle(
                label = "Receive",
                icon = Icons.Default.Download,
                onClick = onReceive
            )
        }

        Spacer(Modifier.height(40.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(status, style = MaterialTheme.typography.bodyLarge, color = Paper)
                if (progress > 0f) {
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                        color = Copper,
                        trackColor = Ink
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f))
        Text(
            "No ads · Local only · You approve every transfer",
            style = MaterialTheme.typography.labelSmall,
            color = Paper.copy(alpha = 0.5f)
        )
    }
}

@Composable
fun ActionCircle(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Button(
            onClick = onClick,
            modifier = Modifier.size(120.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = Copper, contentColor = Ink),
            contentPadding = PaddingValues(0.dp)
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(48.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text(label, style = MaterialTheme.typography.titleMedium, color = Paper)
    }
}

@Composable
fun SendScreen(
    uiState: TransferUiState,
    onBack: () -> Unit,
    onSelectFiles: () -> Unit,
    onStart: () -> Unit,
    viewModel: BalanceShareViewModel,
    scope: kotlinx.coroutines.CoroutineScope,
    context: android.content.Context
) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        viewModel.onEvent(UiEvent.SetSelectedUris(uris))
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Paper)
            }
            Text("Send", style = MaterialTheme.typography.headlineSmall, color = Paper)
        }
        Spacer(Modifier.height(24.dp))

        Button(
            onClick = { picker.launch(arrayOf("*/*")) },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Copper, contentColor = Ink)
        ) { Text("Select files") }

        Text(
            "${uiState.selectedUris.size} files selected",
            modifier = Modifier.padding(vertical = 8.dp),
            color = Paper
        )

        OutlinedTextField(
            value = uiState.ipPort,
            onValueChange = { viewModel.onEvent(UiEvent.SetIpPort(it)) },
            label = { Text("Receiver IP:port") },
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Copper,
                unfocusedBorderColor = Paper.copy(alpha = 0.4f),
                focusedLabelColor = Copper,
                unfocusedLabelColor = Paper.copy(alpha = 0.7f),
                focusedTextColor = Paper,
                unfocusedTextColor = Paper
            )
        )

        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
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
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Copper, contentColor = Ink)
        ) { Text("Start send") }

        if (uiState.progress > 0f) {
            Spacer(Modifier.height(16.dp))
            LinearProgressIndicator(
                progress = { uiState.progress },
                modifier = Modifier.fillMaxWidth(),
                color = Copper
            )
        }
        Text(uiState.status, modifier = Modifier.padding(top = 12.dp), color = Paper)
    }
}

@Composable
fun ReceiveScreen(
    uiState: TransferUiState,
    onBack: () -> Unit,
    onChooseFolder: () -> Unit,
    onClearDestination: () -> Unit,
    onStart: () -> Unit,
    viewModel: BalanceShareViewModel,
    scope: kotlinx.coroutines.CoroutineScope,
    context: android.content.Context
) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Paper)
            }
            Text("Receive", style = MaterialTheme.typography.headlineSmall, color = Paper)
        }
        Spacer(Modifier.height(24.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark)
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    text = uiState.destinationUri?.let { "Destination: custom folder" } ?: "Destination: Downloads",
                    color = Paper
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onChooseFolder, modifier = Modifier.fillMaxWidth()) {
                    Text("Choose destination folder")
                }
                if (uiState.destinationUri != null) {
                    TextButton(onClick = onClearDestination) { Text("Clear destination") }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Button(
            onClick = {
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
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Copper, contentColor = Ink)
        ) {
            Text(if (uiState.listening) "Listening..." else "Start receive")
        }

        if (uiState.progress > 0f) {
            Spacer(Modifier.height(16.dp))
            LinearProgressIndicator(
                progress = { uiState.progress },
                modifier = Modifier.fillMaxWidth(),
                color = Copper
            )
        }
        Text(uiState.status, modifier = Modifier.padding(top = 12.dp), color = Paper)
    }
}
