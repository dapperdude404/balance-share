package studio.aryansingh.balanceshare.domain

import android.net.Uri

data class FileOffer(
    val name: String,
    val bytes: Long,
    val mimeType: String? = null
)

sealed class TransferPhase {
    data object Idle : TransferPhase()
    data object Discovering : TransferPhase()
    data object Connecting : TransferPhase()
    data object WaitingApproval : TransferPhase()
    data class Transferring(val progress: Float, val currentFile: String) : TransferPhase()
    data object Completed : TransferPhase()
    data class Failed(val reason: String) : TransferPhase()
}

sealed class TransferIntent {
    data class SelectFiles(val uris: List<Uri>) : TransferIntent()
    data class SetTarget(val ipPort: String) : TransferIntent()
    data object StartSend : TransferIntent()
    data object StartReceive : TransferIntent()
    data object Accept : TransferIntent()
    data object Reject : TransferIntent()
    data class UpdateProgress(val progress: Float, val file: String) : TransferIntent()
    data class Fail(val message: String) : TransferIntent()
    data object Complete : TransferIntent()
    data class SetPeers(val peers: List<String>) : TransferIntent()
    data class SetDestination(val uri: String?) : TransferIntent()
}

data class TransferState(
    val phase: TransferPhase = TransferPhase.Idle,
    val selectedFiles: List<Uri> = emptyList(),
    val target: String = "",
    val peers: List<String> = emptyList(),
    val destinationUri: String? = null,
    val statusMessage: String = "Ready"
)

fun reduceTransfer(state: TransferState, intent: TransferIntent): TransferState = when (intent) {
    is TransferIntent.SelectFiles -> state.copy(selectedFiles = intent.uris)
    is TransferIntent.SetTarget -> state.copy(target = intent.ipPort)
    is TransferIntent.SetPeers -> state.copy(peers = intent.peers)
    is TransferIntent.SetDestination -> state.copy(destinationUri = intent.uri)
    TransferIntent.StartSend -> state.copy(phase = TransferPhase.Connecting, statusMessage = "Connecting...")
    TransferIntent.StartReceive -> state.copy(phase = TransferPhase.Discovering, statusMessage = "Listening...")
    TransferIntent.Accept -> state.copy(phase = TransferPhase.Transferring(0f, ""), statusMessage = "Receiving...")
    TransferIntent.Reject -> state.copy(phase = TransferPhase.Failed("Rejected"), statusMessage = "Rejected")
    is TransferIntent.UpdateProgress -> state.copy(
        phase = TransferPhase.Transferring(intent.progress, intent.file),
        statusMessage = "Transferring ${intent.file}"
    )
    is TransferIntent.Fail -> state.copy(phase = TransferPhase.Failed(intent.message), statusMessage = intent.message)
    TransferIntent.Complete -> state.copy(phase = TransferPhase.Completed, statusMessage = "Complete")
}
