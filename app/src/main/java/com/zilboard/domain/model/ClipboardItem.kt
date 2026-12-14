package com.zilboard.domain.model

data class ClipboardItem(
    val id: Long = 0L,
    val content: String,
    val createdAt: Long,
    val updatedAt: Long,
    val isPinned: Boolean = false,
    val isFavorite: Boolean = false,
    val source: String = "Clipboard",
    val contentHash: String
)