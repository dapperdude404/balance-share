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
    val userMessage: String? = null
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
}

class BalanceShareViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    fun onEvent(event: UiEvent) {
        when (event) {
            is UiEvent.Navigate -> _uiState.update { it.copy(screen = event.screen) }
            is UiEvent.SetStatus -> _uiState.update { it.copy(status = event.status) }
            is UiEvent.SetProgress -> _uiState.update { it.copy(progress = event.progress) }
            is UiEvent.SetSelectedUris -> _uiState.update { it.copy(selectedUris = event.uris) }
            is UiEvent.SetIpPort -> _uiState.update { it.copy(ipPort = event.ipPort) }
            is UiEvent.SetListening -> _uiState.update { it.copy(listening = event.listening) }
            is UiEvent.SetPendingApproval -> _uiState.update { it.copy(pendingApproval = event.pending) }
            is UiEvent.ShowMessage -> _uiState.update { it.copy(userMessage = event.message) }
            UiEvent.ClearMessage -> _uiState.update { it.copy(userMessage = null) }
            UiEvent.AcceptTransfer -> _uiState.update {
                it.copy(pendingApproval = false, status = "Approved. Receiving...", userMessage = "Transfer accepted")
            }
            UiEvent.RejectTransfer -> _uiState.update {
                it.copy(pendingApproval = false, status = "Rejected", userMessage = "Transfer rejected")
            }
        }
    }
}
