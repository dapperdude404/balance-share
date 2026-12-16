import share.VerifiedStream
import java.io.*
import java.security.MessageDigest
fun main() {
 val bytes = ByteArray(200000) { it.toByte() }
 val hash = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it.toInt() and 255) }
 val out = ByteArrayOutputStream(); var progress = 0L
 check(VerifiedStream.copy(bytes.inputStream(), out, bytes.size.toLong(), hash, progress = { progress = it }) == hash)
 check(out.toByteArray().contentEquals(bytes) && progress == bytes.size.toLong())
 check(runCatching { VerifiedStream.copy(bytes.inputStream(), ByteArrayOutputStream(), bytes.size.toLong()+1, hash) }.exceptionOrNull() is IOException)
 check(runCatching { VerifiedStream.copy(bytes.inputStream(), ByteArrayOutputStream(), bytes.size.toLong(), "0".repeat(64)) }.exceptionOrNull() is IOException)
 check(runCatching { VerifiedStream.copy(bytes.inputStream(), ByteArrayOutputStream(), bytes.size.toLong(), hash, cancelled = { true }) }.exceptionOrNull() is java.util.concurrent.CancellationException)
 println("PASS: bounded streaming, progress, truncation, corruption, cancellation")
}
