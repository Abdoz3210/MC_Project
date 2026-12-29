package com.lafamilia.app.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Local AES-256-GCM encryption for protecting sensitive message data on the device.
 * Uses Android Keystore in the app and accepts a pluggable [SecretKey] provider for JVM unit tests.
 */
class LocalCipher(
    private val keyProvider: () -> SecretKey = ::getOrCreateKeystoreKey
) {

    /** Encrypts [plainText] into a versioned Base64 string (`enc:v1:<iv>:<ciphertext>`). */
    fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val iv = ByteArray(IV_BYTES).also { SecureRandom().nextBytes(it) }
        cipher.init(Cipher.ENCRYPT_MODE, keyProvider(), GCMParameterSpec(TAG_BITS, iv))
        val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val encIv = Base64.getEncoder().encodeToString(iv)
        val encData = Base64.getEncoder().encodeToString(encrypted)
        return "$PREFIX$encIv:$encData"
    }

    /** Decrypts a payload produced by [encrypt]. Plain non-prefixed strings pass through safely. */
    fun decrypt(payload: String): String {
        if (!payload.startsWith(PREFIX)) return payload
        val parts = payload.removePrefix(PREFIX).split(":", limit = 2)
        require(parts.size == 2) { "Malformed encrypted payload" }
        val iv = Base64.getDecoder().decode(parts[0])
        val encrypted = Base64.getDecoder().decode(parts[1])
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, keyProvider(), GCMParameterSpec(TAG_BITS, iv))
        return String(cipher.doFinal(encrypted), Charsets.UTF_8)
    }

    fun isEncrypted(text: String): Boolean = text.startsWith(PREFIX)

    companion object {
        private const val PREFIX = "enc:v1:"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "lafamilia_local_aes_key"
        private const val IV_BYTES = 12
        private const val TAG_BITS = 128

        fun getOrCreateKeystoreKey(): SecretKey {
            val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
            val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(false)
                .build()
            generator.init(spec)
            return generator.generateKey()
        }
    }
}
