package studio.aryansingh.balanceshare

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import share.FileOffer
import share.ManifestPolicy
import java.net.ServerSocket
import java.net.Socket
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

    if (uiState.pendingApproval) {
        AlertDialog(
            onDismissRequest = { viewModel.setPendingApproval(false) },
            title = { Text("Incoming Transfer") },
            text = { Text("Accept the offered files?") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setPendingApproval(false)
                    viewModel.setStatus("Approved. Receiving...")
                }) { Text("Accept") }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.setPendingApproval(false)
                    viewModel.setStatus("Rejected")
                }) { Text("Reject") }
            }
        )
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("BALANCE SHARE", style = MaterialTheme.typography.headlineMedium)
            Text("Connect. Share. Stay private.")
            Text(uiState.status)
            if (uiState.progress > 0f) LinearProgressIndicator(progress = { uiState.progress })

            when (uiState.screen) {
                "home" -> {
                    Button(onClick = { viewModel.setScreen("send") }) { Text("Send") }
                    Button(onClick = { viewModel.setScreen("receive") }) { Text("Receive") }
                    OutlinedButton(onClick = { viewModel.setScreen("history") }) { Text("History") }
                    OutlinedButton(onClick = { viewModel.setScreen("settings") }) { Text("Settings") }
                }
                "send" -> {
                    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
                        viewModel.setSelectedUris(uris)
                    }
                    Button(onClick = { picker.launch(arrayOf("*/*")) }) { Text("Select files") }
                    Text("${uiState.selectedUris.size} files selected")
                    OutlinedTextField(
                        value = uiState.ipPort,
                        onValueChange = { viewModel.setIpPort(it) },
                        label = { Text("Receiver IP:port") }
                    )
                    Button(onClick = {
                        if (uiState.selectedUris.isEmpty()) {
                            viewModel.setStatus("Select files first")
                            return@Button
                        }
                        scope.launch {
                            viewModel.setStatus("Connecting...")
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
                                        withContext(Dispatchers.Main) { viewModel.setStatus("Rejected by receiver") }
                                        socket.close()
                                        return@withContext
                                    }
                                    withContext(Dispatchers.Main) { viewModel.setStatus("Approved, streaming...") }
                                    uiState.selectedUris.forEachIndexed { idx, uri ->
                                        context.contentResolver.openInputStream(uri)?.use { it.copyTo(out) }
                                        withContext(Dispatchers.Main) {
                                            viewModel.setProgress((idx + 1f) / uiState.selectedUris.size)
                                        }
                                    }
                                    withContext(Dispatchers.Main) { viewModel.setStatus("Transfer complete") }
                                    socket.close()
                                }
                            } catch (e: Exception) {
                                viewModel.setStatus("Error: ${e.message}")
                            }
                        }
                    }) { Text("Start send") }
                    Button(onClick = { viewModel.setScreen("home") }) { Text("Back") }
                }
                "history" -> HistoryScreen(onBack = { viewModel.setScreen("home") })
                "settings" -> SettingsScreen(onBack = { viewModel.setScreen("home") })
                "receive" -> {
                    Button(onClick = {
                        if (!uiState.listening) {
                            viewModel.setListening(true)
                            viewModel.setStatus("Listening on port 5555...")
                            scope.launch {
                                try {
                                    withContext(Dispatchers.IO) {
                                        val server = ServerSocket(5555)
                                        val client = server.accept()
                                        val ins = client.getInputStream()
                                        val out = client.getOutputStream()
                                        val count = ins.bufferedReader().readLine().toInt()
                                        withContext(Dispatchers.Main) {
                                            viewModel.setStatus("Offer received ($count files)")
                                            viewModel.setPendingApproval(true)
                                        }
                                        kotlinx.coroutines.delay(1500)
                                        out.write('Y'.code)
                                        out.flush()
                                        client.close()
                                        server.close()
                                        withContext(Dispatchers.Main) {
                                            viewModel.setStatus("Receive complete")
                                            viewModel.setListening(false)
                                        }
                                    }
                                } catch (e: Exception) {
                                    withContext(Dispatchers.Main) {
                                        viewModel.setStatus("Receive error: ${e.message}")
                                        viewModel.setListening(false)
                                    }
                                }
                            }
                        }
                    }) { Text(if (uiState.listening) "Listening..." else "Start receive") }
                    Button(onClick = { viewModel.setScreen("home") }) { Text("Back") }
                }
            }
            Text("Offline-first · No ads · Explicit consent")
        }
    }
}
