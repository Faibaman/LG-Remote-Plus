package com.lgremoteplus.security

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Abstraction for storing sensitive per-TV pairing credentials (webOS client keys
 * and pinned TLS certificate SHA-256 fingerprints).
 */
interface SecureStorage {
    fun saveClientKey(tvId: String, clientKey: String)
    fun getClientKey(tvId: String): String?
    fun removeClientKey(tvId: String)

    fun saveCertFingerprint(tvId: String, sha256Hex: String)
    fun getCertFingerprint(tvId: String): String?
    fun removeCertFingerprint(tvId: String)

    fun clearAllForTv(tvId: String) {
        removeClientKey(tvId)
        removeCertFingerprint(tvId)
    }
}

/**
 * Android Keystore-backed AES-256-GCM credential storage.
 *
 * Uses a hardware-backed (where available) non-exportable symmetric key in AndroidKeyStore
 * so pairing keys and pinned certificate fingerprints are never stored in plaintext.
 */
class AndroidKeystoreSecureStorage(
    context: Context,
    private val keyAlias: String = DEFAULT_KEY_ALIAS,
    prefsName: String = DEFAULT_PREFS_NAME
) : SecureStorage {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(keyAlias, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun encryptAndStore(prefKey: String, plaintext: String) {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
        val encoded = Base64.encodeToString(iv, Base64.NO_WRAP) + ":" +
            Base64.encodeToString(ciphertext, Base64.NO_WRAP)
        prefs.edit().putString(prefKey, encoded).apply()
    }

    private fun loadAndDecrypt(prefKey: String): String? {
        val stored = prefs.getString(prefKey, null) ?: return null
        val parts = stored.split(":")
        if (parts.size != 2) return null
        return runCatching {
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val ciphertext = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
        }.getOrNull()
    }

    override fun saveClientKey(tvId: String, clientKey: String) {
        encryptAndStore("client_key_$tvId", clientKey)
    }

    override fun getClientKey(tvId: String): String? = loadAndDecrypt("client_key_$tvId")

    override fun removeClientKey(tvId: String) {
        prefs.edit().remove("client_key_$tvId").apply()
    }

    override fun saveCertFingerprint(tvId: String, sha256Hex: String) {
        encryptAndStore("cert_fp_$tvId", sha256Hex)
    }

    override fun getCertFingerprint(tvId: String): String? = loadAndDecrypt("cert_fp_$tvId")

    override fun removeCertFingerprint(tvId: String) {
        prefs.edit().remove("cert_fp_$tvId").apply()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val DEFAULT_KEY_ALIAS = "lg_remote_plus_master_key_v1"
        private const val DEFAULT_PREFS_NAME = "lg_remote_plus_secure_store"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
    }
}

/**
 * In-memory implementation for unit tests.
 */
class InMemorySecureStorage : SecureStorage {
    private val clientKeys = mutableMapOf<String, String>()
    private val certFingerprints = mutableMapOf<String, String>()

    override fun saveClientKey(tvId: String, clientKey: String) {
        clientKeys[tvId] = clientKey
    }

    override fun getClientKey(tvId: String): String? = clientKeys[tvId]

    override fun removeClientKey(tvId: String) {
        clientKeys.remove(tvId)
    }

    override fun saveCertFingerprint(tvId: String, sha256Hex: String) {
        certFingerprints[tvId] = sha256Hex
    }

    override fun getCertFingerprint(tvId: String): String? = certFingerprints[tvId]

    override fun removeCertFingerprint(tvId: String) {
        certFingerprints.remove(tvId)
    }
}
