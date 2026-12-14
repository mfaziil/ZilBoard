package com.zilboard.data.repository

import com.zilboard.data.dao.ClipboardDao
import com.zilboard.data.database.ClipboardEntity
import com.zilboard.domain.model.ClipboardItem
import com.zilboard.security.encryption.CryptoManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class ClipboardRepository(
    private val dao: ClipboardDao,
    private val preferences: ZilBoardPreferences
) {

    val allItemsFlow: Flow<List<ClipboardItem>> = dao.getAllClipboard()
        .map { entities -> entities.map { it.toDomain() } }
        .flowOn(Dispatchers.Default)

    val favoritesFlow: Flow<List<ClipboardItem>> = dao.getFavorites()
        .map { entities -> entities.map { it.toDomain() } }
        .flowOn(Dispatchers.Default)

    val pinnedFlow: Flow<List<ClipboardItem>> = dao.getPinned()
        .map { entities -> entities.map { it.toDomain() } }
        .flowOn(Dispatchers.Default)

    val totalCountFlow: Flow<Int> = dao.getTotalCount()

    /**
     * Menyimpan teks baru ke clipboard history.
     * Jika teks identik (berdasarkan SHA-256) sudah ada, waktu pembaruan diperbarui
     * tanpa membuat entri duplikat berulang.
     */
    suspend fun saveClipboardText(
        rawText: String,
        source: String = "Clipboard"
    ): Boolean = withContext(Dispatchers.IO) {
        val cleaned = rawText.trim()
        if (cleaned.isEmpty()) return@withContext false

        val now = System.currentTimeMillis()
        val hash = CryptoManager.sha256(cleaned)
        val settings = preferences.getCurrentSettings()
        val storedContent = if (settings.isEncryptionEnabled) {
            CryptoManager.encrypt(cleaned)
        } else {
            cleaned
        }

        val existing = dao.findByContentHash(hash)
        if (existing != null) {
            dao.updateClipboard(
                existing.copy(
                    content = storedContent,
                    updatedAt = now,
                    source = source
                )
            )
            return@withContext true
        }

        val newEntity = ClipboardEntity(
            content = storedContent,
            createdAt = now,
            updatedAt = now,
            isPinned = false,
            isFavorite = false,
            source = source,
            contentHash = hash
        )
        dao.insertClipboard(newEntity)
        true
    }

    suspend fun updateClipboardText(id: Long, newPlainText: String): Boolean =
        withContext(Dispatchers.IO) {
            val cleaned = newPlainText.trim()
            if (cleaned.isEmpty()) return@withContext false

            val now = System.currentTimeMillis()
            val hash = CryptoManager.sha256(cleaned)
            val settings = preferences.getCurrentSettings()
            val storedContent = if (settings.isEncryptionEnabled) {
                CryptoManager.encrypt(cleaned)
            } else {
                cleaned
            }
            dao.updateContent(id, storedContent, hash, now)
            true
        }

    suspend fun togglePin(id: Long, currentPinned: Boolean) = withContext(Dispatchers.IO) {
        dao.updatePinStatus(
            id = id,
            isPinned = !currentPinned,
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun toggleFavorite(id: Long, currentFavorite: Boolean) = withContext(Dispatchers.IO) {
        dao.updateFavoriteStatus(
            id = id,
            isFavorite = !currentFavorite
        )
    }

    suspend fun deleteItem(item: ClipboardItem) = withContext(Dispatchers.IO) {
        dao.deleteByIds(listOf(item.id))
    }

    suspend fun deleteItemsByIds(ids: List<Long>) = withContext(Dispatchers.IO) {
        if (ids.isNotEmpty()) {
            dao.deleteByIds(ids)
        }
    }

    suspend fun clearAllHistory(keepPinned: Boolean = false) = withContext(Dispatchers.IO) {
        if (keepPinned) {
            dao.deleteAllUnpinned()
        } else {
            dao.deleteAllHistory()
        }
    }

    /**
     * Memulihkan kembali item clipboard yang baru dihapus (Restore Clipboard).
     */
    suspend fun restoreItems(items: List<ClipboardItem>) = withContext(Dispatchers.IO) {
        if (items.isEmpty()) return@withContext
        val settings = preferences.getCurrentSettings()
        val entities = items.map { item ->
            val storedContent = if (settings.isEncryptionEnabled) {
                CryptoManager.encrypt(item.content)
            } else {
                item.content
            }
            ClipboardEntity(
                id = 0L,
                content = storedContent,
                createdAt = item.createdAt,
                updatedAt = item.updatedAt,
                isPinned = item.isPinned,
                isFavorite = item.isFavorite,
                source = item.source,
                contentHash = item.contentHash
            )
        }
        dao.insertAll(entities)
    }

    /**
     * Menghapus otomatis riwayat yang lebih lama dari X hari (item yang di-pin tetap aman).
     */
    suspend fun runAutoDelete(days: Int): Int = withContext(Dispatchers.IO) {
        if (days <= 0) return@withContext 0
        val threshold = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(days.toLong())
        dao.deleteOlderThan(threshold)
    }

    /**
     * Mengenkripsi atau mendekripsi seluruh data yang sudah ada ketika opsi enkripsi diubah.
     */
    suspend fun migrateDatabaseEncryption(enableEncryption: Boolean) = withContext(Dispatchers.IO) {
        val allEntities = dao.getAllClipboardSnapshot()
        val updated = allEntities.map { entity ->
            val plain = CryptoManager.decrypt(entity.content)
            val newStored = if (enableEncryption) {
                CryptoManager.encrypt(plain)
            } else {
                plain
            }
            entity.copy(content = newStored)
        }
        if (updated.isNotEmpty()) {
            dao.insertAll(updated)
        }
    }

    /**
     * Mengekspor seluruh riwayat clipboard ke dalam format JSON yang dienkripsi AES-256-GCM.
     */
    suspend fun exportEncryptedBackup(password: String): String = withContext(Dispatchers.Default) {
        val snapshot = withContext(Dispatchers.IO) { dao.getAllClipboardSnapshot() }
        val jsonArray = JSONArray()

        snapshot.forEach { entity ->
            val plainText = CryptoManager.decrypt(entity.content)
            val obj = JSONObject().apply {
                put("content", plainText)
                put("createdAt", entity.createdAt)
                put("updatedAt", entity.updatedAt)
                put("isPinned", entity.isPinned)
                put("isFavorite", entity.isFavorite)
                put("source", entity.source)
                put("contentHash", entity.contentHash)
            }
            jsonArray.put(obj)
        }

        val root = JSONObject().apply {
            put("app", "ZilBoard")
            put("version", 1)
            put("exportedAt", System.currentTimeMillis())
            put("items", jsonArray)
        }

        CryptoManager.encryptWithPassword(root.toString(), password)
    }

    /**
     * Memulihkan riwayat clipboard dari file backup terenkripsi.
     */
    suspend fun importEncryptedBackup(
        encryptedPayload: String,
        password: String
    ): Result<Int> = withContext(Dispatchers.Default) {
        try {
            val decryptedJson = CryptoManager.decryptWithPassword(encryptedPayload, password)
            val root = JSONObject(decryptedJson)
            if (root.optString("app") != "ZilBoard") {
                return@withContext Result.failure(IllegalArgumentException("Format file backup tidak valid."))
            }

            val itemsArray = root.getJSONArray("items")
            val settings = preferences.getCurrentSettings()
            var importedCount = 0

            withContext(Dispatchers.IO) {
                for (i in 0 until itemsArray.length()) {
                    val obj = itemsArray.getJSONObject(i)
                    val plainText = obj.getString("content")
                    if (plainText.isBlank()) continue

                    val hash = obj.optString("contentHash").ifBlank {
                        CryptoManager.sha256(plainText)
                    }

                    val existing = dao.findByContentHash(hash)
                    if (existing == null) {
                        val storedContent = if (settings.isEncryptionEnabled) {
                            CryptoManager.encrypt(plainText)
                        } else {
                            plainText
                        }
                        dao.insertClipboard(
                            ClipboardEntity(
                                content = storedContent,
                                createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                                updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
                                isPinned = obj.optBoolean("isPinned", false),
                                isFavorite = obj.optBoolean("isFavorite", false),
                                source = obj.optString("source", "Backup"),
                                contentHash = hash
                            )
                        )
                        importedCount++
                    }
                }
            }

            Result.success(importedCount)
        } catch (e: Exception) {
            Result.failure(Exception("Kata sandi salah atau file backup rusak."))
        }
    }

    private fun ClipboardEntity.toDomain(): ClipboardItem {
        return ClipboardItem(
            id = id,
            content = CryptoManager.decrypt(content),
            createdAt = createdAt,
            updatedAt = updatedAt,
            isPinned = isPinned,
            isFavorite = isFavorite,
            source = source,
            contentHash = contentHash
        )
    }
}