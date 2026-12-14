package com.zilboard.security.encryption

import android.content.Context
import androidx.biometric.BiometricManager

object AppLockHelper {

    private const val PIN_SALT = "ZilBoard_Local_Security_Salt_v1"

    /**
     * Mengubah PIN menjadi hash SHA-256 agar tidak pernah disimpan sebagai teks polos.
     */
    fun hashPin(pin: String): String {
        return CryptoManager.sha256("$PIN_SALT:$pin")
    }

    /**
     * Memverifikasi kecocokan PIN yang dimasukkan pengguna dengan hash tersimpan.
     */
    fun verifyPin(inputPin: String, storedHash: String): Boolean {
        if (storedHash.isBlank()) return false
        return hashPin(inputPin) == storedHash
    }

    /**
     * Mengecek apakah HP mendukung autentikasi biometrik (sidik jari / wajah).
     */
    fun isBiometricAvailable(context: Context): Boolean {
        val biometricManager = BiometricManager.from(context)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK
        return biometricManager.canAuthenticate(authenticators) ==
                BiometricManager.BIOMETRIC_SUCCESS
    }
}