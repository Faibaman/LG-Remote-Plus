package com.lgremoteplus.pairing

import com.lgremoteplus.data.PairedTv
import com.lgremoteplus.data.PairingState
import com.lgremoteplus.data.ProtocolMode
import com.lgremoteplus.data.TvDevice
import com.lgremoteplus.network.SsapIncomingMessage
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * Pure state transition helper for LG webOS SSAP pairing handshake.
 * Kept free of Android framework dependencies so every pairing scenario
 * (prompt, accepted, rejected, expired key, malformed error) is unit-testable.
 */
object PairingStateReducer {

    fun isRejectedError(errorMessage: String): Boolean {
        val lower = errorMessage.lowercase()
        return lower.contains("rejected") ||
            lower.contains("denied") ||
            lower.contains("cancel") ||
            lower.contains("403")
    }

    fun isExpiredCredentialError(errorMessage: String): Boolean {
        val lower = errorMessage.lowercase()
        return lower.contains("expired") ||
            lower.contains("invalid client") ||
            lower.contains("invalid key") ||
            lower.contains("pairing key") ||
            lower.contains("401") ||
            lower.contains("unregistered")
    }

    fun reduce(
        current: PairingState,
        device: TvDevice,
        scheme: String,
        port: Int,
        protocolMode: ProtocolMode,
        message: SsapIncomingMessage,
        hadExistingClientKey: Boolean,
        observedCertFingerprint: String?
    ): PairingState {
        val endpoint = "$scheme://${device.host}:$port"
        return when (message) {
            is SsapIncomingMessage.Response -> {
                val pairingType = message.payload["pairingType"]?.jsonPrimitive?.contentOrNull
                if (pairingType.equals("PROMPT", ignoreCase = true) || current is PairingState.Connecting) {
                    PairingState.AwaitingTvApproval(deviceName = device.name, endpoint = endpoint)
                } else {
                    current
                }
            }

            is SsapIncomingMessage.Registered -> {
                val key = message.clientKey
                val pairedTv = PairedTv(
                    id = device.id,
                    name = device.name,
                    host = device.host,
                    preferredProtocol = protocolMode,
                    resolvedPort = port,
                    resolvedScheme = scheme,
                    modelName = device.modelName,
                    macAddress = device.macAddress,
                    lastConnectedEpochMs = System.currentTimeMillis(),
                    hasStoredKey = !key.isNullOrBlank() || hadExistingClientKey,
                    certFingerprintSha256 = observedCertFingerprint
                )
                PairingState.Paired(pairedTv)
            }

            is SsapIncomingMessage.Error -> {
                when {
                    hadExistingClientKey && (isExpiredCredentialError(message.error) || isRejectedError(message.error)) ->
                        PairingState.Expired(
                            deviceName = device.name,
                            reason = "Saved pairing key is no longer accepted by the TV (${message.error}). Re-pair to authorize again."
                        )

                    isRejectedError(message.error) ->
                        PairingState.Rejected(
                            deviceName = device.name,
                            reason = "Pairing request was declined on the TV (${message.error})."
                        )

                    else ->
                        PairingState.Failed(
                            deviceName = device.name,
                            message = message.error
                        )
                }
            }

            is SsapIncomingMessage.Unknown -> current
        }
    }
}
