package com.lgremoteplus.security

object MacAddressValidator {
    private val macRegex = Regex("^([0-9A-Fa-f]{2}[:-]){5}([0-9A-Fa-f]{2})$|^[0-9A-Fa-f]{12}$")

    fun isValid(input: String): Boolean {
        return macRegex.matches(input.trim())
    }

    /**
     * Normalizes a MAC address into uppercase colon-separated form (AA:BB:CC:DD:EE:FF).
     * Returns null if invalid.
     */
    fun normalize(input: String): String? {
        val trimmed = input.trim()
        if (!macRegex.matches(trimmed)) return null
        val hex = trimmed.replace(":", "").replace("-", "").uppercase()
        return hex.chunked(2).joinToString(":")
    }

    /**
     * Converts a validated MAC address into 6 raw bytes for Wake-on-LAN magic packets.
     */
    fun toBytes(input: String): ByteArray? {
        val normalized = normalize(input) ?: return null
        val parts = normalized.split(":")
        return ByteArray(6) { index ->
            parts[index].toInt(16).toByte()
        }
    }
}
