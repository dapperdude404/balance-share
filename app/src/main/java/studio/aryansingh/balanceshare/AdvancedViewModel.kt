package studio.aryansingh.balanceshare

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import studio.aryansingh.balanceshare.domain.TransferEngine
import studio.aryansingh.balanceshare.domain.TransferIntent
import studio.aryansingh.balanceshare.domain.TransferState
import studio.aryansingh.balanceshare.domain.reduceTransfer

class AdvancedTransferViewModel(
    private val engine: TransferEngine
) : ViewModel() {

    private val _state = MutableStateFlow(TransferState())
    val state: StateFlow<TransferState> = _state.asStateFlow()

    fun onIntent(intent: TransferIntent) {
        _state.update { reduceTransfer(it, intent) }
        when (intent) {
            TransferIntent.StartSend -> startSend()
            TransferIntent.StartReceive -> startReceive()
            else -> Unit
        }
    }

    private fun startSend() {
        val current = _state.value
        if (current.selectedFiles.isEmpty() || current.target.isBlank()) {
            onIntent(TransferIntent.Fail("Select files and target"))
            return
        }
        viewModelScope.launch {
            try {
                engine.send(current.target, current.selectedFiles) { progress, file ->
                    onIntent(TransferIntent.UpdateProgress(progress, file))
                }
                onIntent(TransferIntent.Complete)
            } catch (e: Exception) {
                onIntent(TransferIntent.Fail(e.message ?: "Send failed"))
            }
        }
    }

    private fun startReceive() {
        viewModelScope.launch {
            try {
                engine.receive(
                    port = 5555,
                    destinationUri = _state.value.destinationUri,
                    onOffer = { offers ->
                        onIntent(TransferIntent.Fail("Waiting approval for ${offers.size} files"))
                        true // simplified; real UI would suspend for user choice
                    },
                    onProgress = { progress, file ->
                        onIntent(TransferIntent.UpdateProgress(progress, file))
                    }
                )
                onIntent(TransferIntent.Complete)
            } catch (e: Exception) {
                onIntent(TransferIntent.Fail(e.message ?: "Receive failed"))
            }
        }
    }

    companion object {
        fun create(context: Context) = AdvancedTransferViewModel(TransferEngine(context))
    }
}
