package com.zilboard

import android.content.Context
import com.zilboard.clipboard.ClipboardMonitor
import com.zilboard.clipboard.ZilBoardClipboardManager
import com.zilboard.data.database.ZilBoardDatabase
import com.zilboard.data.repository.ClipboardRepository
import com.zilboard.data.repository.ZilBoardPreferences
import com.zilboard.domain.usecase.ClipboardUseCases

class ZilBoardContainer private constructor(context: Context) {

    private val appContext = context.applicationContext

    val database: ZilBoardDatabase = ZilBoardDatabase.getInstance(appContext)
    val preferences: ZilBoardPreferences = ZilBoardPreferences(appContext)
    val repository: ClipboardRepository = ClipboardRepository(
        dao = database.clipboardDao(),
        preferences = preferences
    )
    val useCases: ClipboardUseCases = ClipboardUseCases(repository)
    val clipboardManager: ZilBoardClipboardManager = ZilBoardClipboardManager(
        context = appContext,
        repository = repository,
        preferences = preferences
    )
    val clipboardMonitor: ClipboardMonitor = ClipboardMonitor(
        context = appContext,
        zilBoardClipboardManager = clipboardManager
    )

    companion object {
        @Volatile
        private var INSTANCE: ZilBoardContainer? = null

        fun get(context: Context): ZilBoardContainer {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: ZilBoardContainer(context).also { INSTANCE = it }
            }
        }
    }
}