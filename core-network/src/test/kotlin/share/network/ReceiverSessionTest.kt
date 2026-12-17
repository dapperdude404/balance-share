package share.network

import java.net.InetAddress
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.security.KeyStore
import java.security.cert.X509Certificate
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext
import kotlin.test.*

class ReceiverSessionTest {
    @Test fun approvesOnce() = withSession { session ->
        val invitation = session.invitation()
        exchange(session, invitation, true, true)
        assertFailsWith<IllegalStateException> { session.invitation() }
        assertFailsWith<IllegalStateException> { session.accept { true } }
    }
    @Test fun rejectsConsentDenied() = withSession { session ->
        exchange(session, session.invitation(), false, false)
    }
    @Test fun rejectsWrongTokenWithoutPrompt() = withSession { session ->
        val invitation = session.invitation()
        val wrong = invitation.token().also { it[0] = (it[0].toInt() xor 1).toByte() }
        exchange(session, PairingInvitation(invitation.endpoint, invitation.pin(), wrong), true, false, false)
    }
    @Test fun rejectsExpiredInvitation() {
        var clock = 0L
        withSession({ clock }) { session ->
            clock = 120_000_000_000L
            assertFailsWith<IOException> { session.invitation() }
            assertFailsWith<IOException> { session.accept { true } }
        }
    }

    private fun exchange(session: ReceiverSession, invitation: PairingInvitation, approve: Boolean,
                         expected: Boolean, prompt: Boolean = true) {
        val executor = Executors.newSingleThreadExecutor()
        try {
            var called = false
            val result = executor.submit<Boolean> { session.accept { called = true; approve } }
            assertEquals(expected, PairingClient.pair(invitation))
            assertEquals(expected, result.get(15, TimeUnit.SECONDS))
            assertEquals(prompt, called)
        } finally { session.close(); executor.shutdownNow() }
    }

    private fun withSession(now: () -> Long = System::nanoTime, block: (ReceiverSession) -> Unit) {
        val dir = Files.createTempDirectory("balance-receiver")
        val store = dir.resolve("identity.p12")
        val password = "test-only-password"
        try {
            val executable = Path.of(System.getProperty("java.home"), "bin",
                if (System.getProperty("os.name").startsWith("Windows")) "keytool.exe" else "keytool")
            val process = ProcessBuilder(executable.toString(), "-genkeypair", "-alias", "test",
                "-keyalg", "EC", "-groupname", "secp256r1", "-validity", "2", "-dname", "CN=Test",
                "-storetype", "PKCS12", "-keystore", store.toString(), "-storepass", password,
                "-keypass", password, "-noprompt").redirectErrorStream(true)
                .redirectOutput(dir.resolve("keytool.log").toFile()).start()
            if (!process.waitFor(30, TimeUnit.SECONDS)) { process.destroyForcibly(); error("keytool timeout") }
            assertEquals(0, process.exitValue(), Files.readString(dir.resolve("keytool.log")))
            val ks = KeyStore.getInstance("PKCS12")
            Files.newInputStream(store).use { ks.load(it, password.toCharArray()) }
            val km = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm())
            km.init(ks, password.toCharArray())
            val context = SSLContext.getInstance("TLS").apply { init(km.keyManagers, null, null) }
            ReceiverSession(context, ks.getCertificate("test") as X509Certificate,
                InetAddress.getLoopbackAddress(), now).use(block)
        } finally { dir.toFile().deleteRecursively() }
    }
}
