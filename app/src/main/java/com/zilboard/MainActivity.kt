package com.zilboard

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zilboard.navigation.ZilBoardMainScreen
import com.zilboard.ui.components.ZilBoardSplashScreen
import com.zilboard.ui.home.ZilBoardViewModel
import com.zilboard.ui.settings.AppLockScreen
import com.zilboard.ui.theme.ZilBoardTheme

class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val container = ZilBoardContainer.get(this)
        lifecycle.addObserver(container.clipboardMonitor)

        setContent {
            val viewModel: ZilBoardViewModel = viewModel()
            val settings by viewModel.userSettings.collectAsStateWithLifecycle()

            var showSplash by rememberSaveable { mutableStateOf(true) }
            var isSessionUnlocked by rememberSaveable { mutableStateOf(false) }

            LaunchedEffect(settings.isAppLockEnabled) {
                if (!settings.isAppLockEnabled) {
                    isSessionUnlocked = false
                }
            }

            LaunchedEffect(settings.isAntiScreenshotEnabled) {
                if (settings.isAntiScreenshotEnabled) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            ZilBoardTheme(
                darkTheme = settings.isDarkTheme,
                accentTheme = settings.accentTheme
            ) {
                when {
                    showSplash -> {
                        ZilBoardSplashScreen(
                            onFinished = { showSplash = false }
                        )
                    }
                    settings.isAppLockEnabled && !isSessionUnlocked -> {
                        AppLockScreen(
                            storedPinHash = settings.pinHash,
                            isBiometricEnabled = settings.isBiometricEnabled,
                            onUnlocked = { isSessionUnlocked = true }
                        )
                    }
                    else -> {
                        ZilBoardMainScreen(viewModel = viewModel)
                    }
                }
            }
        }
    }
}