package com.zilboard.clipboard

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager as AndroidClipboardManager
import android.content.Context
import android.os.Build
import com.zilboard.data.repository.ClipboardRepository
import com.zilboard.data.repository.ZilBoardPreferences

sealed class CaptureResult {
    data class Success(val preview: String) : CaptureResult()
    data object IgnoredSensitive : CaptureResult()
    data object Empty : CaptureResult()
}

class ZilBoardClipboardManager(
    context: Context,
    private val repository: ClipboardRepository,
    private val preferences: ZilBoardPreferences
) {
    private val appContext = context.applicationContext
    private val systemClipboard =
        appContext.getSystemService(Context.CLIPBOARD_SERVICE) as AndroidClipboardManager

    /**
     * Membaca isi clipboard sistem secara aman dan menyimpannya ke database lokal.
     */
    suspend fun captureCurrentClipboard(source: String = "Manual"): CaptureResult {
        return try {
            if (!systemClipboard.hasPrimaryClip()) {
                return CaptureResult.Empty
            }

            val clipData = systemClipboard.primaryClip ?: return CaptureResult.Empty
            if (clipData.itemCount <= 0) {
                return CaptureResult.Empty
            }

            // Cek apakah clipboard ditandai sebagai data sensitif (Android 13+ / API 33+)
            val settings = preferences.getCurrentSettings()
            if (settings.ignoreSensitiveClipboard && isClipSensitive(clipData.description)) {
                return CaptureResult.IgnoredSensitive
            }

            val text = clipData.getItemAt(0)
                ?.coerceToText(appContext)
                ?.toString()
                ?.trim()
                .orEmpty()

            if (text.isEmpty()) {
                return CaptureResult.Empty
            }

            val saved = repository.saveClipboardText(rawText = text, source = source)
            if (saved) {
                val preview = if (text.length > 40) "${text.take(40)}..." else text
                CaptureResult.Success(preview)
            } else {
                CaptureResult.Empty
            }
        } catch (e: Exception) {
            CaptureResult.Empty
        }
    }

    /**
     * Menyalin teks dari riwayat ZilBoard kembali ke clipboard sistem HP.
     */
    fun copyToSystemClipboard(text: String, label: String = "ZilBoard") {
        if (text.isEmpty()) return
        val clip = ClipData.newPlainText(label, text)
        systemClipboard.setPrimaryClip(clip)
    }

    private fun isClipSensitive(description: ClipDescription?): Boolean {
        if (description == null) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val sensitiveFlag = description.extras?.getBoolean(
                ClipDescription.EXTRA_IS_SENSITIVE,
                false
            ) ?: false
            if (sensitiveFlag) return true
        }
        return false
    }
}