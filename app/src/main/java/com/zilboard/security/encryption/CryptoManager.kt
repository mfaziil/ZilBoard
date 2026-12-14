package com.zilboard.security.encryption

import android.util.Base64
import com.zilboard.security.keystore.KeystoreManager
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object CryptoManager {

    private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_IV_LENGTH = 12
    private const val GCM_TAG_LENGTH_BITS = 128
    private const val ENCRYPTED_PREFIX = "ENC_V1:"

    private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val PBKDF2_ITERATIONS = 100_000
    private const val AES_KEY_SIZE_BITS = 256
    private const val SALT_LENGTH = 16

    /**
     * Mengenkripsi teks menggunakan kunci AES-256-GCM dari Android Keystore.
     */
    fun encrypt(plainText: String): String {
        if (plainText.isEmpty()) return plainText
        if (isEncrypted(plainText)) return plainText

        val secretKey = KeystoreManager.getOrCreateSecretKey()
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)

        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))

        val combined = ByteBuffer.allocate(1 + iv.size + cipherBytes.size)
            .put(iv.size.toByte())
            .put(iv)
            .put(cipherBytes)
            .array()

        val base64Payload = Base64.encodeToString(combined, Base64.NO_WRAP)
        return "$ENCRYPTED_PREFIX$base64Payload"
    }

    /**
     * Mendekripsi teks terenkripsi. Jika teks masih berupa teks biasa,
     * langsung dikembalikan apa adanya.
     */
    fun decrypt(storedText: String): String {
        if (storedText.isEmpty() || !isEncrypted(storedText)) {
            return storedText
        }

        return try {
            val base64Payload = storedText.removePrefix(ENCRYPTED_PREFIX)
            val combined = Base64.decode(base64Payload, Base64.NO_WRAP)
            val buffer = ByteBuffer.wrap(combined)

            val ivLength = buffer.get().toInt() and 0xFF
            val iv = ByteArray(ivLength)
            buffer.get(iv)

            val cipherBytes = ByteArray(buffer.remaining())
            buffer.get(cipherBytes)

            val secretKey = KeystoreManager.getOrCreateSecretKey()
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            val gcmSpec = GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, gcmSpec)

            val plainBytes = cipher.doFinal(cipherBytes)
            String(plainBytes, Charsets.UTF_8)
        } catch (e: Exception) {
            "[Gagal mendekripsi data]"
        }
    }

    fun isEncrypted(text: String): Boolean {
        return text.startsWith(ENCRYPTED_PREFIX)
    }

    /**
     * Menghasilkan hash SHA-256 untuk identifikasi teks duplikat secara cepat.
     */
    fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hashBytes = digest.digest(input.toByteArray(Charsets.UTF_8))
        return hashBytes.joinToString("") { "%02x".format(it) }
    }

    /**
     * Enkripsi AES-256-GCM berbasis kata sandi untuk fitur Export Backup.
     */
    fun encryptWithPassword(plainText: String, password: String): String {
        val random = SecureRandom()
        val salt = ByteArray(SALT_LENGTH).also { random.nextBytes(it) }
        val iv = ByteArray(GCM_IV_LENGTH).also { random.nextBytes(it) }

        val secretKey = deriveKeyFromPassword(password, salt)
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        val gcmSpec = GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, gcmSpec)

        val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))

        val combined = ByteBuffer.allocate(salt.size + iv.size + cipherBytes.size)
            .put(salt)
            .put(iv)
            .put(cipherBytes)
            .array()

        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    /**
     * Dekripsi file backup terenkripsi pada fitur Import Backup.
     */
    fun decryptWithPassword(encryptedPayload: String, password: String): String {
        val combined = Base64.decode(encryptedPayload.trim(), Base64.NO_WRAP)
        val buffer = ByteBuffer.wrap(combined)

        val salt = ByteArray(SALT_LENGTH)
        buffer.get(salt)

        val iv = ByteArray(GCM_IV_LENGTH)
        buffer.get(iv)

        val cipherBytes = ByteArray(buffer.remaining())
        buffer.get(cipherBytes)

        val secretKey = deriveKeyFromPassword(password, salt)
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        val gcmSpec = GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, gcmSpec)

        val plainBytes = cipher.doFinal(cipherBytes)
        return String(plainBytes, Charsets.UTF_8)
    }

    private fun deriveKeyFromPassword(password: String, salt: ByteArray): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
        val spec = PBEKeySpec(
            password.toCharArray(),
            salt,
            PBKDF2_ITERATIONS,
            AES_KEY_SIZE_BITS
        )
        val keyBytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(keyBytes, "AES")
    }
}