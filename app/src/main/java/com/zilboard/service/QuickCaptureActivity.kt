package com.zilboard.service

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.zilboard.ZilBoardContainer
import com.zilboard.clipboard.CaptureResult
import kotlinx.coroutines.launch

class QuickCaptureActivity : ComponentActivity() {

    private var hasCaptured = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        // Android 10+ mewajibkan fokus jendela aktif sebelum membaca clipboard
        if (hasFocus && !hasCaptured) {
            hasCaptured = true
            lifecycleScope.launch {
                val container = ZilBoardContainer.get(this@QuickCaptureActivity)
                val result = container.clipboardManager.captureCurrentClipboard(
                    source = "Quick Tile / Notifikasi"
                )
                val message = when (result) {
                    is CaptureResult.Success -> "Tersimpan ke ZilBoard: ${result.preview}"
                    is CaptureResult.IgnoredSensitive -> "Teks sensitif tidak disimpan demi keamanan"
                    is CaptureResult.Empty -> "Clipboard saat ini kosong"
                }
                Toast.makeText(this@QuickCaptureActivity, message, Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }
}