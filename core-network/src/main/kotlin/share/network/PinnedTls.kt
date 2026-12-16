package share.network

import java.net.InetSocketAddress
import java.net.Socket
import java.security.MessageDigest
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.X509TrustManager

/** Pin must be received through an independently authenticated pairing channel.
 * This authenticates the receiver only; application consent/token exchange is still required.
 */
object PinnedTls {
    internal fun matchesPin(certificate: X509Certificate, pin: ByteArray): Boolean =
        pin.size == 32 && MessageDigest.isEqual(
            MessageDigest.getInstance("SHA-256").digest(certificate.publicKey.encoded), pin
        )

    fun connect(endpoint: InetSocketAddress, expectedPin: ByteArray, timeoutMs: Int = 10000): SSLSocket {
        require(expectedPin.size == 32)
        require(timeoutMs in 1000..30000)
        val pin = expectedPin.copyOf()
        val manager = object : X509TrustManager {
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
            override fun checkClientTrusted(chain: Array<out X509Certificate>, authType: String) {
                throw CertificateException("Client authentication is not supported by this context")
            }
            override fun checkServerTrusted(chain: Array<out X509Certificate>, authType: String) {
                val leaf = chain.firstOrNull() ?: throw CertificateException("Missing certificate")
                leaf.checkValidity()
                if (!matchesPin(leaf, pin)) throw CertificateException("Peer public key mismatch")
            }
        }
        val context = SSLContext.getInstance("TLS")
        context.init(null, arrayOf(manager), null)
        val raw = Socket()
        try {
            raw.connect(endpoint, timeoutMs)
            val tls = context.socketFactory.createSocket(raw, endpoint.hostString, endpoint.port, true) as SSLSocket
            try {
                tls.enabledProtocols = tls.supportedProtocols.filter { it == "TLSv1.3" || it == "TLSv1.2" }.toTypedArray()
                tls.soTimeout = timeoutMs
                tls.startHandshake()
                return tls
            } catch (e: Exception) {
                runCatching { tls.close() }
                throw e
            }
        } catch (e: Exception) {
            runCatching { raw.close() }
            throw e
        }
    }
}
