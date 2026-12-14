package com.zilboard.clipboard

import android.content.ClipboardManager as AndroidClipboardManager
import android.content.Context
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

class ClipboardMonitor(
    context: Context,
    private val zilBoardClipboardManager: ZilBoardClipboardManager
) : DefaultLifecycleObserver, AndroidClipboardManager.OnPrimaryClipChangedListener {

    private val systemClipboard =
        context.applicationContext.getSystemService(Context.CLIPBOARD_SERVICE) as AndroidClipboardManager

    private val monitorScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _captureEvents = MutableSharedFlow<CaptureResult>(extraBufferCapacity = 5)
    val captureEvents: SharedFlow<CaptureResult> = _captureEvents.asSharedFlow()

    override fun onStart(owner: LifecycleOwner) {
        super.onStart(owner)
        systemClipboard.addPrimaryClipChangedListener(this)
    }

    override fun onResume(owner: LifecycleOwner) {
        super.onResume(owner)
        // Otomatis menangkap teks yang disalin pengguna sesaat sebelum membuka ZilBoard
        monitorScope.launch {
            val result = zilBoardClipboardManager.captureCurrentClipboard(source = "Otomatis")
            if (result is CaptureResult.IgnoredSensitive) {
                _captureEvents.tryEmit(result)
            }
        }
    }

    override fun onStop(owner: LifecycleOwner) {
        super.onStop(owner)
        // Hentikan listener saat aplikasi ke background agar hemat baterai
        systemClipboard.removePrimaryClipChangedListener(this)
    }

    override fun onPrimaryClipChanged() {
        monitorScope.launch {
            val result = zilBoardClipboardManager.captureCurrentClipboard(source = "Aplikasi Aktif")
            _captureEvents.tryEmit(result)
        }
    }
}