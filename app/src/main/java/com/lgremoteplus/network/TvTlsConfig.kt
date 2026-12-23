package com.lgremoteplus.network

import java.security.MessageDigest
import java.security.SecureRandom
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.X509TrustManager

data class TvTlsBundle(
    val sslSocketFactory: SSLSocketFactory,
    val trustManager: X509TrustManager,
    val hostnameVerifier: HostnameVerifier,
    val lastObservedFingerprint: () -> String?
)

/**
 * Trust-On-First-Use (TOFU) TLS configuration specifically scoped to LG webOS LAN connections
 * on port 3001.
 *
 * LG webOS TVs present a self-signed certificate whose CN does not match local IP addresses.
 * Instead of disabling verification globally, this trust manager:
 * - Captures the SHA-256 certificate fingerprint on first pairing (TOFU).
 * - Verifies that subsequent connections to that paired TV present the exact same fingerprint.
 * - Rejects unexpected certificate changes until the user explicitly re-pairs/resets the TV.
 */
object TvTlsConfig {

    fun sha256Hex(cert: X509Certificate): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(cert.encoded)
        return digest.joinToString(":") { "%02X".format(it) }
    }

    fun createTofuBundle(
        expectedHost: String,
        pinnedFingerprintSha256: String?
    ): TvTlsBundle {
        var observedFingerprint: String? = null

        val trustManager = object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {
                throw CertificateException("Client certificates are not supported")
            }

            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
                if (chain.isNullOrEmpty()) {
                    throw CertificateException("Empty server certificate chain from $expectedHost")
                }
                val fingerprint = sha256Hex(chain[0])
                observedFingerprint = fingerprint
                if (!pinnedFingerprintSha256.isNullOrBlank() &&
                    !fingerprint.equals(pinnedFingerprintSha256, ignoreCase = true)
                ) {
                    throw CertificateException(
                        "TV TLS certificate fingerprint mismatch for $expectedHost. Re-pair to trust the new certificate."
                    )
                }
            }

            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        }

        val sslContext = SSLContext.getInstance("TLS").apply {
            init(null, arrayOf(trustManager), SecureRandom())
        }

        // Only relax hostname matching for the exact local TV IP/host we intentionally dialed.
        val hostnameVerifier = HostnameVerifier { hostname, _ ->
            hostname.equals(expectedHost, ignoreCase = true)
        }

        return TvTlsBundle(
            sslSocketFactory = sslContext.socketFactory,
            trustManager = trustManager,
            hostnameVerifier = hostnameVerifier,
            lastObservedFingerprint = { observedFingerprint }
        )
    }
}
