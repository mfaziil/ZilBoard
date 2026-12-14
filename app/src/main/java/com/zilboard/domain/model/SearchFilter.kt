package com.zilboard.domain.model

enum class DateFilterOption(val label: String) {
    ALL("Semua Waktu"),
    TODAY("Hari Ini"),
    LAST_7_DAYS("7 Hari Terakhir"),
    LAST_30_DAYS("30 Hari Terakhir"),
    CUSTOM_DATE("Pilih Tanggal")
}

data class SearchFilter(
    val query: String = "",
    val onlyFavorites: Boolean = false,
    val onlyPinned: Boolean = false,
    val dateFilter: DateFilterOption = DateFilterOption.ALL,
    val customDateMillis: Long? = null
)