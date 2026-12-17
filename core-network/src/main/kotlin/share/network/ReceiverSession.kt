package share.network

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLServerSocket
import javax.net.ssl.SSLSocket

/** The caller must deliver this invitation privately over an authenticated out-of-band channel.
 * Never log, persist, or advertise its token. The receiver identity must be fresh per session.
 */
class PairingInvitation internal constructor(
    val endpoint: InetSocketAddress,
    pin: ByteArray,
    token: ByteArray
) {
    private val fingerprint = pin.copyOf()
    private val secret = token.copyOf()
    internal fun pin() = fingerprint.copyOf()
    internal fun token() = secret.copyOf()
    override fun toString() = "PairingInvitation(redacted)"
}

/** Single connection attempt; no file bytes are accepted by this layer.
 * TLS context and matching fresh identity are supplied by the platform identity provider.
 * Call accept on a worker thread; close cancels pending accept or handshake.
 */
class ReceiverSession(
    context: SSLContext,
    certificate: X509Certificate,
    bindAddress: InetAddress,
    private val now: () -> Long = System::nanoTime
) : AutoCloseable {
    private val issued = now()
    private val secret = ByteArray(32).also { SecureRandom().nextBytes(it) }
    private val pin = MessageDigest.getInstance("SHA-256").digest(certificate.publicKey.encoded)
    private val server = (context.serverSocketFactory.createServerSocket(0, 1, bindAddress) as SSLServerSocket).apply {
        enabledProtocols = supportedProtocols.filter { it == "TLSv1.3" || it == "TLSv1.2" }.toTypedArray()
        soTimeout = 120000
        needClientAuth = false
    }
    private val lock = Any()
    private var attempted = false
    private var closed = false
    private var active: SSLSocket? = null
    private fun remainingMs(): Int {
        val elapsed = now() - issued
        if (elapsed !in 0 until 120_000_000_000L) throw IOException("Pairing expired")
        return ((120_000_000_000L - elapsed) / 1_000_000L).coerceAtLeast(1).toInt()
    }

    fun invitation(): PairingInvitation = synchronized(lock) {
        check(!closed && !attempted)
        remainingMs()
        check(!server.inetAddress.isAnyLocalAddress)
        PairingInvitation(InetSocketAddress(server.inetAddress, server.localPort), pin, secret)
    }

    /** Token possession authenticates the invitation holder, not a named device.
     * Approval must be explicitly obtained by the caller; no default acceptance.
     * Returns only a boolean; sockets close after pairing, no transfer is enabled.
     */
    fun accept(approve: () -> Boolean): Boolean {
        synchronized(lock) { check(!closed && !attempted); attempted = true }
        try {
            server.soTimeout = remainingMs()
            val socket = server.accept() as SSLSocket
            socket.use {
                synchronized(lock) {
                    if (closed) throw IOException("Pairing cancelled")
                    active = socket
                }
                socket.soTimeout = minOf(10000, remainingMs())
                socket.startHandshake()
                val input = DataInputStream(socket.inputStream)
                val output = DataOutputStream(socket.outputStream)
                val version = input.readUnsignedByte()
                val candidate = ByteArray(32)
                try {
                    input.readFully(candidate)
                    val valid = synchronized(lock) {
                        remainingMs()
                        !closed && version == 1 && MessageDigest.isEqual(secret, candidate)
                    }
                    val approved = valid && approve()
                    val accepted = synchronized(lock) { remainingMs(); !closed && approved }
                    output.writeByte(if (accepted) 1 else 0)
                    output.flush()
                    return accepted
                } finally { candidate.fill(0) }
            }
        } finally { close() }
    }

    override fun close() {
        synchronized(lock) {
            if (closed) return
            closed = true
            secret.fill(0)
            runCatching { server.close() }
            runCatching { active?.close() }
        }
    }
}

/** Caller has already confirmed the invitation on the sending device. */
object PairingClient {
    fun pair(invitation: PairingInvitation): Boolean =
        PinnedTls.connect(invitation.endpoint, invitation.pin(), 30000).use { socket ->
            val token = invitation.token()
            try {
                val output = DataOutputStream(socket.outputStream)
                output.writeByte(1)
                output.write(token)
                output.flush()
                when (DataInputStream(socket.inputStream).readUnsignedByte()) {
                    0 -> false
                    1 -> true
                    else -> throw IOException("Invalid pairing response")
                }
            } finally { token.fill(0) }
        }
}
