package com.familyguard.child.crypto

import android.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import java.security.SecureRandom

/**
 * AES-256-GCM encryption for message bodies before they leave the device.
 * The shared key is generated once at pairing time and stored only on
 * the parent and child devices (not in plaintext in Firestore).
 */
class CryptoManager(private val keyBase64: String) {

    private val keyBytes = Base64.decode(keyBase64, Base64.NO_WRAP)
    private val secretKey = SecretKeySpec(keyBytes, "AES")

    fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val spec = GCMParameterSpec(128, iv)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, spec)

        val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val combined = iv + cipherBytes
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    fun decrypt(encoded: String): String {
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        val iv = combined.copyOfRange(0, 12)
        val cipherBytes = combined.copyOfRange(12, combined.size)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val spec = GCMParameterSpec(128, iv)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, spec)

        return String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
    }

    companion object {
        /** Call once during pairing; share result with the parent app via a secure channel (not Firestore). */
        fun generateKey(): String {
            val keyBytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
            return Base64.encodeToString(keyBytes, Base64.NO_WRAP)
        }
    }
}
