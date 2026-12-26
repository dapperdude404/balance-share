package studio.aryansingh.balanceshare.domain

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import java.net.ServerSocket
import java.net.Socket

class TransferEngine(private val context: Context) {

    suspend fun send(
        target: String,
        files: List<Uri>,
        onProgress: suspend (Float, String) -> Unit
    ) = withContext(Dispatchers.IO) {
        val parts = target.split(":")
        require(parts.size == 2) { "Invalid target" }
        Socket(parts[0], parts[1].toInt()).use { socket ->
            val out = socket.getOutputStream()
            val ins = socket.getInputStream()
            val offers = files.map { uri ->
                val name = uri.lastPathSegment ?: "file"
                val size = context.contentResolver.openInputStream(uri)?.use { it.available().toLong() } ?: 0L
                FileOffer(name, size)
            }
            out.write("${offers.size}\n".toByteArray())
            offers.forEach { o -> out.write("${o.name}|${o.bytes}|\n".toByteArray()) }
            out.flush()
            if (ins.read() != 'Y'.code) error("Rejected by receiver")
            files.forEachIndexed { index, uri ->
                val name = offers[index].name
                context.contentResolver.openInputStream(uri)?.use { input ->
                    input.copyTo(out)
                }
                onProgress((index + 1f) / files.size, name)
            }
        }
    }

    suspend fun receive(
        port: Int,
        destinationUri: String?,
        onOffer: suspend (List<FileOffer>) -> Boolean,
        onProgress: suspend (Float, String) -> Unit
    ) = withContext(Dispatchers.IO) {
        ServerSocket(port).use { server ->
            server.accept().use { client ->
                val ins = client.getInputStream()
                val out = client.getOutputStream()
                val reader = ins.bufferedReader()
                val count = reader.readLine()?.toIntOrNull() ?: error("Bad offer")
                val offers = (1..count).map {
                    val line = reader.readLine() ?: error("Incomplete offer")
                    val p = line.split("|")
                    FileOffer(p[0], p.getOrNull(1)?.toLongOrNull() ?: 0L)
                }
                val accepted = onOffer(offers)
                out.write(if (accepted) 'Y'.code else 'N'.code)
                out.flush()
                if (!accepted) return@withContext

                offers.forEachIndexed { index, offer ->
                    writeFile(destinationUri, offer.name, ins, offer.bytes)
                    onProgress((index + 1f) / offers.size, offer.name)
                }
            }
        }
    }

    private fun writeFile(destUri: String?, name: String, input: InputStream, size: Long) {
        val out: OutputStream = if (destUri != null) {
            val tree = android.net.Uri.parse(destUri)
            val root = androidx.documentfile.provider.DocumentFile.fromTreeUri(context, tree)
            val file = root?.createFile("application/octet-stream", name)
            context.contentResolver.openOutputStream(file?.uri ?: return) ?: return
        } else {
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, name)
                put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, "Download/")
            }
            val uri = context.contentResolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            context.contentResolver.openOutputStream(uri ?: return) ?: return
        }
        out.use { input.copyTo(it) }
    }
}
