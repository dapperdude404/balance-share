package share
import kotlin.test.*
class SessionTest {
 @Test fun replayAndExpiry() {
  var now=0L; val session=PairingToken { now }; val token=session.export()
  assertFalse(session.consume(ByteArray(32))); assertTrue(session.consume(token)); assertFalse(session.consume(token))
  val expired=PairingToken { now }; val other=expired.export(); now=120_000_000_000L; assertFalse(expired.consume(other))
 }
}
