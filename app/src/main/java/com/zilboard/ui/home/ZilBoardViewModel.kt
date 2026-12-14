package com.zilboard.ui.home

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zilboard.ZilBoardContainer
import com.zilboard.clipboard.CaptureResult
import com.zilboard.data.repository.AppAccentTheme
import com.zilboard.data.repository.UserSettings
import com.zilboard.domain.model.ClipboardItem
import com.zilboard.domain.model.DateFilterOption
import com.zilboard.domain.model.SearchFilter
import com.zilboard.security.encryption.AppLockHelper
import com.zilboard.service.QuickNotificationHelper
import com.zilboard.util.ShareUtils
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SnackbarEvent(
    val message: String,
    val canRestore: Boolean = false
)

class ZilBoardViewModel(application: Application) : AndroidViewModel(application) {

    private val container = ZilBoardContainer.get(application)
    private val repository = container.repository
    private val useCases = container.useCases
    private val clipboardManager = container.clipboardManager
    private val preferences = container.preferences

    private val _homeSearchQuery = MutableStateFlow("")
    val homeSearchQuery: StateFlow<String> = _homeSearchQuery.asStateFlow()

    private val _searchFilter = MutableStateFlow(SearchFilter())
    val searchFilter: StateFlow<SearchFilter> = _searchFilter.asStateFlow()

    private val _selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedIds: StateFlow<Set<Long>> = _selectedIds.asStateFlow()

    private val _editingItem = MutableStateFlow<ClipboardItem?>(null)
    val editingItem: StateFlow<ClipboardItem?> = _editingItem.asStateFlow()

    private val _lastDeletedItems = MutableStateFlow<List<ClipboardItem>>(emptyList())
    val lastDeletedItems: StateFlow<List<ClipboardItem>> = _lastDeletedItems.asStateFlow()

    val canRestoreDeleted: StateFlow<Boolean> = _lastDeletedItems
        .combine(_selectedIds) { deleted, _ -> deleted.isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _snackbarEvents = MutableSharedFlow<SnackbarEvent>(extraBufferCapacity = 5)
    val snackbarEvents: SharedFlow<SnackbarEvent> = _snackbarEvents.asSharedFlow()

    val totalCount: StateFlow<Int> = repository.totalCountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val userSettings: StateFlow<UserSettings> = preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    val homeItems: StateFlow<List<ClipboardItem>> = combine(
        repository.allItemsFlow,
        _homeSearchQuery
    ) { items, query ->
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            items
        } else {
            items.filter { it.content.contains(trimmed, ignoreCase = true) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchResults: StateFlow<List<ClipboardItem>> = combine(
        repository.allItemsFlow,
        _searchFilter
    ) { items, filter ->
        useCases.filterClipboardItems(items, filter)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteItems: StateFlow<List<ClipboardItem>> = repository.favoritesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pinnedItems: StateFlow<List<ClipboardItem>> = repository.pinnedFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            val currentSettings = preferences.getCurrentSettings()
            if (currentSettings.autoDeleteDays > 0) {
                repository.runAutoDelete(currentSettings.autoDeleteDays)
            }
            if (currentSettings.isQuickNotificationEnabled) {
                QuickNotificationHelper.showQuickNotification(getApplication())
            }
        }
    }

    // --- Pencarian ---
    fun updateHomeSearchQuery(query: String) {
        _homeSearchQuery.value = query
    }

    fun updateSearchQuery(query: String) {
        _searchFilter.update { it.copy(query = query) }
    }

    fun toggleSearchFavoriteFilter() {
        _searchFilter.update { it.copy(onlyFavorites = !it.onlyFavorites) }
    }

    fun toggleSearchPinnedFilter() {
        _searchFilter.update { it.copy(onlyPinned = !it.onlyPinned) }
    }

    fun setSearchDateFilter(option: DateFilterOption, customDateMillis: Long? = null) {
        _searchFilter.update {
            it.copy(
                dateFilter = option,
                customDateMillis = if (option == DateFilterOption.CUSTOM_DATE) customDateMillis else null
            )
        }
    }

    fun resetSearchFilter() {
        _searchFilter.value = SearchFilter()
    }

    // --- Manajemen Clipboard ---
    fun captureClipboardManually() {
        viewModelScope.launch {
            when (val result = clipboardManager.captureCurrentClipboard(source = "Tombol Capture")) {
                is CaptureResult.Success -> {
                    _snackbarEvents.tryEmit(SnackbarEvent("Disimpan: ${result.preview}"))
                }
                is CaptureResult.IgnoredSensitive -> {
                    _snackbarEvents.tryEmit(
                        SnackbarEvent("Teks sensitif (kata sandi) diabaikan demi keamanan")
                    )
                }
                is CaptureResult.Empty -> {
                    _snackbarEvents.tryEmit(SnackbarEvent("Clipboard perangkat sedang kosong"))
                }
            }
        }
    }

    fun addManualNote(text: String) {
        viewModelScope.launch {
            val saved = repository.saveClipboardText(text, source = "Input Manual")
            if (saved) {
                _snackbarEvents.tryEmit(SnackbarEvent("Teks berhasil ditambahkan"))
            }
        }
    }

    fun copyItemToClipboard(item: ClipboardItem) {
        clipboardManager.copyToSystemClipboard(item.content)
        _snackbarEvents.tryEmit(SnackbarEvent("Teks disalin ke clipboard"))
    }

    fun startEditing(item: ClipboardItem) {
        _editingItem.value = item
    }

    fun dismissEditing() {
        _editingItem.value = null
    }

    fun saveEditedText(newText: String) {
        val current = _editingItem.value ?: return
        viewModelScope.launch {
            val updated = repository.updateClipboardText(current.id, newText)
            _editingItem.value = null
            if (updated) {
                _snackbarEvents.tryEmit(SnackbarEvent("Perubahan teks disimpan"))
            }
        }
    }

    fun togglePin(item: ClipboardItem) {
        viewModelScope.launch {
            repository.togglePin(item.id, item.isPinned)
            val status = if (!item.isPinned) "Teks disematkan (Pinned)" else "Sematkan dilepas"
            _snackbarEvents.tryEmit(SnackbarEvent(status))
        }
    }

    fun toggleFavorite(item: ClipboardItem) {
        viewModelScope.launch {
            repository.toggleFavorite(item.id, item.isFavorite)
            val status = if (!item.isFavorite) "Ditambahkan ke Favorit" else "Dihapus dari Favorit"
            _snackbarEvents.tryEmit(SnackbarEvent(status))
        }
    }

    // --- Seleksi Banyak Item (Multi-Select Share & Delete) ---
    fun toggleSelection(id: Long) {
        _selectedIds.update { current ->
            if (id in current) current - id else current + id
        }
    }

    fun selectAll(items: List<ClipboardItem>) {
        _selectedIds.value = items.map { it.id }.toSet()
    }

    fun clearSelection() {
        _selectedIds.value = emptySet()
    }

    fun shareSelectedItems(context: Context) {
        val idsToShare = _selectedIds.value
        if (idsToShare.isEmpty()) return

        viewModelScope.launch {
            val allCurrent = repository.allItemsFlow.first()
            val selectedTexts = allCurrent
                .filter { it.id in idsToShare }
                .joinToString(separator = "\n\n---\n\n") { it.content }

            if (selectedTexts.isNotBlank()) {
                ShareUtils.shareText(context, selectedTexts)
            }
        }
    }

    fun deleteSingleItem(item: ClipboardItem) {
        viewModelScope.launch {
            _lastDeletedItems.value = listOf(item)
            repository.deleteItem(item)
            _selectedIds.update { it - item.id }
            _snackbarEvents.tryEmit(
                SnackbarEvent("1 item dipindah ke Sampah", canRestore = true)
            )
        }
    }

    fun deleteSelectedItems() {
        val idsToDelete = _selectedIds.value.toList()
        if (idsToDelete.isEmpty()) return

        viewModelScope.launch {
            val allCurrent = repository.allItemsFlow.first()
            val deletedBackup = allCurrent.filter { it.id in idsToDelete }
            _lastDeletedItems.value = deletedBackup
            repository.deleteItemsByIds(idsToDelete)
            _selectedIds.value = emptySet()
            _snackbarEvents.tryEmit(
                SnackbarEvent("${deletedBackup.size} item dipindah ke Sampah", canRestore = true)
            )
        }
    }

    fun clearAllHistory(keepPinned: Boolean) {
        viewModelScope.launch {
            val allCurrent = repository.allItemsFlow.first()
            val toDelete = if (keepPinned) {
                allCurrent.filter { !it.isPinned }
            } else {
                allCurrent
            }
            if (toDelete.isEmpty()) {
                _snackbarEvents.tryEmit(SnackbarEvent("Tidak ada riwayat untuk dihapus"))
                return@launch
            }
            _lastDeletedItems.value = toDelete
            repository.clearAllHistory(keepPinned = keepPinned)
            _selectedIds.value = emptySet()
            _snackbarEvents.tryEmit(
                SnackbarEvent("${toDelete.size} riwayat dipindah ke Sampah", canRestore = true)
            )
        }
    }

    fun restoreLastDeleted() {
        val itemsToRestore = _lastDeletedItems.value
        if (itemsToRestore.isEmpty()) return

        viewModelScope.launch {
            repository.restoreItems(itemsToRestore)
            _lastDeletedItems.value = emptyList()
            _snackbarEvents.tryEmit(
                SnackbarEvent("${itemsToRestore.size} item berhasil dipulihkan")
            )
        }
    }

    fun emptyTrashPermanently() {
        _lastDeletedItems.value = emptyList()
        _snackbarEvents.tryEmit(SnackbarEvent("Sampah dikosongkan permanen"))
    }

    // --- Pengaturan & Keamanan ---
    fun setEncryptionEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setEncryptionEnabled(enabled)
            repository.migrateDatabaseEncryption(enabled)
            val msg = if (enabled) {
                "Enkripsi AES-256-GCM diaktifkan"
            } else {
                "Enkripsi dinonaktifkan"
            }
            _snackbarEvents.tryEmit(SnackbarEvent(msg))
        }
    }

    fun setAutoDeleteDays(days: Int) {
        viewModelScope.launch {
            preferences.setAutoDeleteDays(days)
            if (days > 0) {
                val deletedCount = repository.runAutoDelete(days)
                if (deletedCount > 0) {
                    _snackbarEvents.tryEmit(
                        SnackbarEvent("$deletedCount riwayat lama otomatis dihapus")
                    )
                }
            }
        }
    }

    fun setupPinLock(pin: String) {
        viewModelScope.launch {
            val hash = AppLockHelper.hashPin(pin)
            preferences.setAppLock(enabled = true, pinHash = hash)
            _snackbarEvents.tryEmit(SnackbarEvent("Kunci PIN aplikasi diaktifkan"))
        }
    }

    fun disableAppLock() {
        viewModelScope.launch {
            preferences.setAppLock(enabled = false, pinHash = "")
            preferences.setBiometricEnabled(false)
            _snackbarEvents.tryEmit(SnackbarEvent("Kunci aplikasi dinonaktifkan"))
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setBiometricEnabled(enabled)
        }
    }

    fun setQuickNotificationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setQuickNotificationEnabled(enabled)
            if (enabled) {
                QuickNotificationHelper.showQuickNotification(getApplication())
            } else {
                QuickNotificationHelper.hideQuickNotification(getApplication())
            }
        }
    }

    fun setIgnoreSensitiveClipboard(ignore: Boolean) {
        viewModelScope.launch {
            preferences.setIgnoreSensitiveClipboard(ignore)
        }
    }

    fun setAntiScreenshotEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setAntiScreenshotEnabled(enabled)
        }
    }

    fun setDarkTheme(isDark: Boolean) {
        viewModelScope.launch {
            preferences.setDarkTheme(isDark)
        }
    }

    fun setAccentTheme(theme: AppAccentTheme) {
        viewModelScope.launch {
            preferences.setAccentTheme(theme)
        }
    }

    suspend fun exportBackupPayload(password: String): Result<String> {
        return try {
            val payload = repository.exportEncryptedBackup(password)
            Result.success(payload)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun importBackupPayload(encryptedContent: String, password: String) {
        viewModelScope.launch {
            val result = repository.importEncryptedBackup(encryptedContent, password)
            result.onSuccess { count ->
                _snackbarEvents.tryEmit(
                    SnackbarEvent("Berhasil memulihkan $count item clipboard baru")
                )
            }.onFailure { error ->
                _snackbarEvents.tryEmit(
                    SnackbarEvent(error.message ?: "Gagal mengimpor backup")
                )
            }
        }
    }
}