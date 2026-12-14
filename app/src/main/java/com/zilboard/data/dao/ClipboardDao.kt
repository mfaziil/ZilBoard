package com.zilboard.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.zilboard.data.database.ClipboardEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ClipboardDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClipboard(item: ClipboardEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ClipboardEntity>)

    @Update
    suspend fun updateClipboard(item: ClipboardEntity)

    @Delete
    suspend fun deleteClipboard(item: ClipboardEntity)

    @Query("DELETE FROM clipboard_items WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM clipboard_items")
    suspend fun deleteAllHistory()

    @Query("DELETE FROM clipboard_items WHERE isPinned = 0")
    suspend fun deleteAllUnpinned()

    @Query("DELETE FROM clipboard_items WHERE updatedAt < :thresholdTimestamp AND isPinned = 0")
    suspend fun deleteOlderThan(thresholdTimestamp: Long): Int

    @Query("SELECT * FROM clipboard_items ORDER BY isPinned DESC, updatedAt DESC")
    fun getAllClipboard(): Flow<List<ClipboardEntity>>

    @Query("SELECT * FROM clipboard_items ORDER BY isPinned DESC, updatedAt DESC")
    suspend fun getAllClipboardSnapshot(): List<ClipboardEntity>

    @Query("SELECT * FROM clipboard_items WHERE isFavorite = 1 ORDER BY updatedAt DESC")
    fun getFavorites(): Flow<List<ClipboardEntity>>

    @Query("SELECT * FROM clipboard_items WHERE isPinned = 1 ORDER BY updatedAt DESC")
    fun getPinned(): Flow<List<ClipboardEntity>>

    @Query("SELECT * FROM clipboard_items WHERE content LIKE '%' || :query || '%' ORDER BY isPinned DESC, updatedAt DESC")
    fun searchClipboard(query: String): Flow<List<ClipboardEntity>>

    @Query("SELECT * FROM clipboard_items WHERE contentHash = :hash LIMIT 1")
    suspend fun findByContentHash(hash: String): ClipboardEntity?

    @Query("SELECT * FROM clipboard_items WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ClipboardEntity?

    @Query("SELECT COUNT(*) FROM clipboard_items")
    fun getTotalCount(): Flow<Int>

    @Query("UPDATE clipboard_items SET isPinned = :isPinned, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updatePinStatus(id: Long, isPinned: Boolean, updatedAt: Long)

    @Query("UPDATE clipboard_items SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun updateFavoriteStatus(id: Long, isFavorite: Boolean)

    @Query("UPDATE clipboard_items SET content = :content, contentHash = :contentHash, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateContent(id: Long, content: String, contentHash: String, updatedAt: Long)
}