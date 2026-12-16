package share

import java.io.InputStream
import java.io.OutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.CancellationException

/** Writes only to caller-owned temporary storage. Caller must discard on any failure. */
object VerifiedStream {
 fun copy(input: InputStream, temporary: OutputStream, size: Long, expectedSha256: String,
          cancelled: () -> Boolean = { false }, progress: (Long) -> Unit = {}): String {
  require(size in 0..ManifestPolicy.MAX_BYTES)
  require(expectedSha256.matches(Regex("[0-9a-f]{64}")))
  val digest = MessageDigest.getInstance("SHA-256")
  val buffer = ByteArray(64 * 1024)
  var remaining = size
  while (remaining > 0) {
   if (cancelled()) throw CancellationException("Transfer cancelled")
   val n = input.read(buffer, 0, minOf(remaining, buffer.size.toLong()).toInt())
   if (n <= 0) throw IOException("Incomplete payload")
   digest.update(buffer, 0, n)
   temporary.write(buffer, 0, n)
   remaining -= n
   progress(size - remaining)
  }
  if (cancelled()) throw CancellationException("Transfer cancelled")
  val actual = digest.digest().joinToString("") { "%02x".format(it.toInt() and 255) }
  if (actual != expectedSha256) throw IOException("Checksum mismatch")
  temporary.flush()
  return actual
 }
}
