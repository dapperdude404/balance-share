package studio.aryansingh.balanceshare

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext

@Composable
fun DiscoveredPeersList(
    peers: List<String>,
    onSelect: (String) -> Unit
) {
    if (peers.isEmpty()) {
        Text(
            "No peers found yet. Make sure both devices are on the same Wi-Fi or hotspot.",
            color = Paper.copy(alpha = 0.7f),
            modifier = Modifier.padding(vertical = 8.dp)
        )
    } else {
        Text("Nearby devices", style = MaterialTheme.typography.titleSmall, color = Paper)
        LazyColumn(modifier = Modifier.heightIn(max = 200.dp)) {
            items(peers) { peer ->
                OutlinedButton(
                    onClick = { onSelect(peer) },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    Text(peer)
                }
            }
        }
    }
}

@Composable
fun rememberNsdHelper(): NsdHelper {
    val context = LocalContext.current
    return remember { NsdHelper(context) }
}
