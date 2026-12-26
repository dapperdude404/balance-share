package studio.aryansingh.balanceshare

import android.net.Uri
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class UiState(
    val screen: String = "home",
    val status: String = "Ready",
    val progress: Float = 0f,
    val selectedUris: List<Uri> = emptyList(),
    val ipPort: String = "192.168.1.100:5555",
    val listening: Boolean = false,
    val pendingApproval: Boolean = false,
    val userMessage: String? = null,
    val destinationUri: String? = null,
    val discoveredPeers: List<String> = emptyList()
)

sealed class UiEvent {
    data class Navigate(val screen: String) : UiEvent()
    data class SetStatus(val status: String) : UiEvent()
    data class SetProgress(val progress: Float) : UiEvent()
    data class SetSelectedUris(val uris: List<Uri>) : UiEvent()
    data class SetIpPort(val ipPort: String) : UiEvent()
    data class SetListening(val listening: Boolean) : UiEvent()
    data class SetPendingApproval(val pending: Boolean) : UiEvent()
    data class ShowMessage(val message: String) : UiEvent()
    data object ClearMessage : UiEvent()
    data object AcceptTransfer : UiEvent()
    data object RejectTransfer : UiEvent()
    data class SetDestinationUri(val uri: String?) : UiEvent()
    data class SetDiscoveredPeers(val peers: List<String>) : UiEvent()
}

fun reduce(state: UiState, event: UiEvent): UiState = when (event) {
    is UiEvent.Navigate -> state.copy(screen = event.screen)
    is UiEvent.SetStatus -> state.copy(status = event.status)
    is UiEvent.SetProgress -> state.copy(progress = event.progress)
    is UiEvent.SetSelectedUris -> state.copy(selectedUris = event.uris)
    is UiEvent.SetIpPort -> state.copy(ipPort = event.ipPort)
    is UiEvent.SetListening -> state.copy(listening = event.listening)
    is UiEvent.SetPendingApproval -> state.copy(pendingApproval = event.pending)
    is UiEvent.ShowMessage -> state.copy(userMessage = event.message)
    UiEvent.ClearMessage -> state.copy(userMessage = null)
    UiEvent.AcceptTransfer -> state.copy(
        pendingApproval = false,
        status = "Approved. Receiving...",
        userMessage = "Transfer accepted"
    )
    UiEvent.RejectTransfer -> state.copy(
        pendingApproval = false,
        status = "Rejected",
        userMessage = "Transfer rejected"
    )
    is UiEvent.SetDestinationUri -> state.copy(destinationUri = event.uri)
    is UiEvent.SetDiscoveredPeers -> state.copy(discoveredPeers = event.peers)
}

class BalanceShareViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    fun onEvent(event: UiEvent) {
        _uiState.update { current -> reduce(current, event) }
    }
}
