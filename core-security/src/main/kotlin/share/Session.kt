package share
import java.security.SecureRandom
import java.security.MessageDigest
class PairingToken(private val now: () -> Long = System::nanoTime) {
 private val secret = ByteArray(32).also { SecureRandom().nextBytes(it) }
 private val issued = now()
 private var consumed = false
 @Synchronized fun export(): ByteArray { check(!consumed); return secret.copyOf() }
 @Synchronized fun consume(candidate: ByteArray): Boolean {
  if (consumed || now()-issued !in 0 until 120_000_000_000L || !MessageDigest.isEqual(secret,candidate)) return false
  consumed=true; secret.fill(0); return true
 }
}
