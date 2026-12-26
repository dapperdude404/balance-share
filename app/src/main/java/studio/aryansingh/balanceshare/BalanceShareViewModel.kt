package studio.aryansingh.balanceshare

import android.net.Uri
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UiState(
    val screen: String = "home",
    val status: String = "Ready",
    val progress: Float = 0f,
    val selectedUris: List<Uri> = emptyList(),
    val ipPort: String = "192.168.1.100:5555",
    val listening: Boolean = false,
    val pendingApproval: Boolean = false
)

class BalanceShareViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    fun setScreen(screen: String) {
        _uiState.value = _uiState.value.copy(screen = screen)
    }

    fun setStatus(status: String) {
        _uiState.value = _uiState.value.copy(status = status)
    }

    fun setProgress(progress: Float) {
        _uiState.value = _uiState.value.copy(progress = progress)
    }

    fun setSelectedUris(uris: List<Uri>) {
        _uiState.value = _uiState.value.copy(selectedUris = uris)
    }

    fun setIpPort(ipPort: String) {
        _uiState.value = _uiState.value.copy(ipPort = ipPort)
    }

    fun setListening(listening: Boolean) {
        _uiState.value = _uiState.value.copy(listening = listening)
    }

    fun setPendingApproval(pending: Boolean) {
        _uiState.value = _uiState.value.copy(pendingApproval = pending)
    }
}
