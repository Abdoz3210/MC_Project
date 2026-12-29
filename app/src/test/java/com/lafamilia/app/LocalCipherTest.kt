package com.lafamilia.app

import com.lafamilia.app.security.LocalCipher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.GeneralSecurityException
import javax.crypto.KeyGenerator

class LocalCipherTest {

    private val testKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
    private val cipher = LocalCipher { testKey }

    @Test
    fun encryptAndDecrypt_roundTripsArabicAndEnglish() {
        val original = "أهلاً بالعيلة! Dinner at 8 PM ❤️"
        val encrypted = cipher.encrypt(original)

        assertTrue(cipher.isEncrypted(encrypted))
        assertNotEquals(original, encrypted)
        assertEquals(original, cipher.decrypt(encrypted))
    }

    @Test
    fun encrypt_usesUniqueIvEachTime() {
        val a = cipher.encrypt("same text")
        val b = cipher.encrypt("same text")
        assertNotEquals(a, b)
        assertEquals("same text", cipher.decrypt(a))
        assertEquals("same text", cipher.decrypt(b))
    }

    @Test
    fun decrypt_passesPlainTextThroughSafely() {
        assertFalse(cipher.isEncrypted("legacy message"))
        assertEquals("legacy message", cipher.decrypt("legacy message"))
    }

    @Test(expected = GeneralSecurityException::class)
    fun decrypt_rejectsTamperedCiphertext() {
        val encrypted = cipher.encrypt("secret family note")
        val tampered = encrypted.dropLast(2) + "AA"
        cipher.decrypt(tampered)
    }
}
