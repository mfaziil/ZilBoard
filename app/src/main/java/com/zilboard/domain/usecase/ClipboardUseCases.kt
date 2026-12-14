package com.zilboard.domain.usecase

import com.zilboard.data.repository.ClipboardRepository
import com.zilboard.domain.model.ClipboardItem
import com.zilboard.domain.model.DateFilterOption
import com.zilboard.domain.model.SearchFilter
import java.util.Calendar
import java.util.concurrent.TimeUnit

class ClipboardUseCases(private val repository: ClipboardRepository) {

    fun filterClipboardItems(
        items: List<ClipboardItem>,
        filter: SearchFilter
    ): List<ClipboardItem> {
        val now = System.currentTimeMillis()
        val trimmedQuery = filter.query.trim()

        return items.filter { item ->
            val matchesQuery = if (trimmedQuery.isEmpty()) {
                true
            } else {
                item.content.contains(trimmedQuery, ignoreCase = true)
            }

            val matchesFavorite = !filter.onlyFavorites || item.isFavorite
            val matchesPin = !filter.onlyPinned || item.isPinned

            val matchesDate = when (filter.dateFilter) {
                DateFilterOption.ALL -> true
                DateFilterOption.TODAY -> isSameDay(item.updatedAt, now)
                DateFilterOption.LAST_7_DAYS ->
                    item.updatedAt >= now - TimeUnit.DAYS.toMillis(7)
                DateFilterOption.LAST_30_DAYS ->
                    item.updatedAt >= now - TimeUnit.DAYS.toMillis(30)
                DateFilterOption.CUSTOM_DATE -> {
                    val selectedDate = filter.customDateMillis
                    if (selectedDate != null) isSameDay(item.updatedAt, selectedDate) else true
                }
            }

            matchesQuery && matchesFavorite && matchesPin && matchesDate
        }
    }

    private fun isSameDay(timestamp1: Long, timestamp2: Long): Boolean {
        val cal1 = Calendar.getInstance().apply { timeInMillis = timestamp1 }
        val cal2 = Calendar.getInstance().apply { timeInMillis = timestamp2 }
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
    }

    suspend fun captureText(text: String, source: String = "Clipboard"): Boolean {
        return repository.saveClipboardText(text, source)
    }
}