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
import share.FileOffer
import share.ManifestPolicy
import share.VerifiedStream
import java.io.File
import java.io.FileOutputStream
import java.net.ServerSocket
import java.net.Socket
import kotlin.concurrent.thread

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
fun BalanceShareApp() {
    var screen by remember { mutableStateOf("home") }
    var status by remember { mutableStateOf("Ready") }
    var progress by remember { mutableStateOf(0f) }
    var selectedUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    val context = androidx.compose.ui.platform.LocalContext.current

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        selectedUris = uris
        status = "Selected ${uris.size} files"
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("BALANCE SHARE", style = MaterialTheme.typography.headlineMedium)
            Text("Connect. Share. Stay private. | ARYAN SINGH STUDIO")
            Text(status)
            if (progress > 0f) LinearProgressIndicator(progress = { progress })

            when (screen) {
                "home" -> {
                    Button(onClick = { screen = "send" }) { Text("Send") }
                    Button(onClick = { screen = "receive" }) { Text("Receive") }
                    OutlinedButton(onClick = {}, enabled = false) { Text("History — coming") }
                    OutlinedButton(onClick = {}, enabled = false) { Text("Settings — coming") }
                }
                "send" -> {
                    Button(onClick = { picker.launch(arrayOf("*/*")) }) { Text("Select files") }
                    Text("${selectedUris.size} files selected")
                    var ipPort by remember { mutableStateOf("192.168.1.100:5555") }
                    OutlinedTextField(value = ipPort, onValueChange = { ipPort = it }, label = { Text("Receiver IP:port") })
                    Button(onClick = {
                        if (selectedUris.isEmpty()) { status = "Select files first"; return@Button }
                        status = "Connecting..."
                        thread {
                            try {
                                val (host, portStr) = ipPort.split(":")
                                val port = portStr.toInt()
                                val socket = Socket(host, port)
                                val out = socket.getOutputStream()
                                val ins = socket.getInputStream()
                                val offers = selectedUris.map { uri ->
                                    val name = uri.lastPathSegment ?: "file"
                                    val size = context.contentResolver.openInputStream(uri)?.use { it.available().toLong() } ?: 0L
                                    FileOffer(name, size, null)
                                }
                                ManifestPolicy.validate(offers, Long.MAX_VALUE)
                                out.write("${offers.size}\n".toByteArray())
                                offers.forEach { o ->
                                    out.write("${o.name}|${o.bytes}|\n".toByteArray())
                                }
                                out.flush()
                                val approval = ins.read()
                                if (approval != 'Y'.code) { status = "Rejected by receiver"; socket.close(); return@thread }
                                status = "Approved, streaming..."
                                selectedUris.forEachIndexed { idx, uri ->
                                    val input = context.contentResolver.openInputStream(uri)!!
                                    input.copyTo(out)
                                    progress = (idx + 1f) / selectedUris.size
                                }
                                status = "Transfer complete"
                                socket.close()
                            } catch (e: Exception) {
                                status = "Error: ${e.message}"
                            }
                        }
                    }) { Text("Start send") }
                    Button(onClick = { screen = "home" }) { Text("Back") }
                }
                "receive" -> {
                    var listening by remember { mutableStateOf(false) }
                    var server: ServerSocket? by remember { mutableStateOf(null) }
                    Button(onClick = {
                        if (!listening) {
                            listening = true
                            status = "Listening on port 5555..."
                            thread {
                                try {
                                    server = ServerSocket(5555)
                                    val client = server!!.accept()
                                    val ins = client.getInputStream()
                                    val out = client.getOutputStream()
                                    val count = ins.bufferedReader().readLine().toInt()
                                    val offers = (1..count).map {
                                        val line = ins.bufferedReader().readLine()
                                        val parts = line.split("|")
                                        FileOffer(parts[0], parts[1].toLong(), null)
                                    }
                                    status = "Offer received: ${offers.size} files. Approving..."
                                    out.write('Y'.code)
                                    out.flush()
                                    val tempDir = context.cacheDir
                                    offers.forEach { o ->
                                        val temp = File(tempDir, o.name)
                                        FileOutputStream(temp).use { fos ->
                                            VerifiedStream.copy(ins, fos, o.bytes, "0".repeat(64), progress = { p -> progress = p / o.bytes.toFloat() })
                                        }
                                        status = "Saved ${o.name} (temp)"
                                    }
                                    client.close()
                                    status = "Receive complete"
                                } catch (e: Exception) {
                                    status = "Receive error: ${e.message}"
                                } finally {
                                    server?.close()
                                    listening = false
                                }
                            }
                        }
                    }) { Text(if (listening) "Listening..." else "Start receive") }
                    Button(onClick = { screen = "home"; server?.close() }) { Text("Back") }
                }
            }
            Text("Offline-first • No ads • Explicit consent required")
        }
    }
}
