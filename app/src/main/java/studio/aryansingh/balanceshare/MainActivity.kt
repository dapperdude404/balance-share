package studio.aryansingh.balanceshare
import android.os.Bundle
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
class MainActivity : ComponentActivity() {
 override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent {
 MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) {
 var selected by remember { mutableStateOf<List<Uri>>(emptyList()) }
 val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { selected = it }
 Surface(modifier=Modifier.fillMaxSize()) { Column(Modifier.padding(24.dp), verticalArrangement=Arrangement.spacedBy(16.dp)) {
 Text("BALANCE SHARE", style=MaterialTheme.typography.headlineMedium)
 Text("Connect. Share. Stay private.")
 Text("Foundation preview — networking not enabled")
 Button(onClick={picker.launch(arrayOf("*/*"))}) { Text("Select files") }
 Text("${selected.size} files selected")
 OutlinedButton(onClick={selected=emptyList()}, enabled=selected.isNotEmpty()) { Text("Clear selection") }
 listOf("Send", "Receive", "History", "Settings").forEach { OutlinedButton(onClick={}, enabled=false) { Text("$it — planned") } }
 Text("ARYAN SINGH STUDIO")
 } }
 } } }
}
