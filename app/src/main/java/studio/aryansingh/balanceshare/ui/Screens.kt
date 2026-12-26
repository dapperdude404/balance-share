package studio.aryansingh.balanceshare.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun HistoryScreen(onBack: () -> Unit) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Transfer History", style = MaterialTheme.typography.headlineSmall)
        Text("No transfers yet. Completed transfers will appear here.")
        OutlinedButton(onClick = onBack) { Text("Back") }
    }
}

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Settings", style = MaterialTheme.typography.headlineSmall)
        Text("Theme, default port, and preferences will be available here.")
        OutlinedButton(onClick = onBack) { Text("Back") }
    }
}
