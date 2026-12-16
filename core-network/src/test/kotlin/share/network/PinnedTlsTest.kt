package share.network

import java.net.InetAddress
import java.net.InetSocketAddress
import java.nio.file.Files
import java.nio.file.Path
import java.security.KeyStore
import java.security.MessageDigest
import java.security.cert.X509Certificate
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLHandshakeException
import javax.net.ssl.SSLServerSocket
import javax.net.ssl.SSLSocket
import kotlin.test.*

class PinnedTlsTest {
    @Test fun acceptsCorrectPin() = withServer { endpoint, pin ->
        PinnedTls.connect(endpoint, pin).use { socket ->
            assertEquals(42, socket.inputStream.read())
            assertTrue(socket.session.protocol in listOf("TLSv1.2", "TLSv1.3"))
        }
    }

    @Test fun rejectsWrongPin() = withServer { endpoint, pin ->
        pin[0] = (pin[0].toInt() xor 1).toByte()
        assertFailsWith<SSLHandshakeException> { PinnedTls.connect(endpoint, pin).close() }
    }

    @Test fun rejectsMalformedPin() {
        assertFailsWith<IllegalArgumentException> {
            PinnedTls.connect(InetSocketAddress(InetAddress.getLoopbackAddress(), 1), ByteArray(31))
        }
    }

    private fun withServer(block: (InetSocketAddress, ByteArray) -> Unit) {
        val dir = Files.createTempDirectory("balance-tls-test")
        val store = dir.resolve("identity.p12")
        val password = "test-only-password"
        val executor = Executors.newSingleThreadExecutor()
        try {
            val keytool = Path.of(System.getProperty("java.home"), "bin", if (System.getProperty("os.name").startsWith("Windows")) "keytool.exe" else "keytool")
            val process = ProcessBuilder(keytool.toString(), "-genkeypair", "-alias", "test",
                "-keyalg", "EC", "-groupname", "secp256r1", "-validity", "2",
                "-dname", "CN=Balance Share Test", "-storetype", "PKCS12", "-keystore",
                store.toString(), "-storepass", password, "-keypass", password, "-noprompt")
                .redirectErrorStream(true).redirectOutput(dir.resolve("keytool.log").toFile()).start()
            if (!process.waitFor(30, TimeUnit.SECONDS)) { process.destroyForcibly(); error("keytool timeout") }
            assertEquals(0, process.exitValue(), Files.readString(dir.resolve("keytool.log")))
            val ks = KeyStore.getInstance("PKCS12")
            Files.newInputStream(store).use { ks.load(it, password.toCharArray()) }
            val cert = ks.getCertificate("test") as X509Certificate
            val pin = MessageDigest.getInstance("SHA-256").digest(cert.publicKey.encoded)
            val km = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm())
            km.init(ks, password.toCharArray())
            val context = SSLContext.getInstance("TLS")
            context.init(km.keyManagers, null, null)
            (context.serverSocketFactory.createServerSocket(0, 1, InetAddress.getLoopbackAddress()) as SSLServerSocket).use { server ->
                server.soTimeout = 10000
                val future = executor.submit {
                    try {
                        (server.accept() as SSLSocket).use { socket ->
                            socket.soTimeout = 10000
                            socket.startHandshake()
                            socket.outputStream.write(42)
                            socket.outputStream.flush()
                        }
                    } catch (_: SSLHandshakeException) { /* expected for wrong pin */ }
                }
                try { block(InetSocketAddress(server.inetAddress, server.localPort), pin) }
                finally { server.close(); future.get(15, TimeUnit.SECONDS) }
            }
        } finally {
            executor.shutdownNow()
            dir.toFile().deleteRecursively()
        }
    }
}
