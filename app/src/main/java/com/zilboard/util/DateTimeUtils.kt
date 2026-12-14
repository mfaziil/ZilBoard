package com.zilboard.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DateTimeUtils {

    private val idLocale: Locale = Locale.Builder()
        .setLanguage("id")
        .setRegion("ID")
        .build()

    fun formatDateTime(timestamp: Long): String {
        val formatter = SimpleDateFormat("dd MMM yyyy • HH:mm", idLocale)
        return formatter.format(Date(timestamp))
    }

    fun formatDateOnly(timestamp: Long): String {
        val formatter = SimpleDateFormat("dd MMM yyyy", idLocale)
        return formatter.format(Date(timestamp))
    }

    fun formatFileTimestamp(timestamp: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US)
        return formatter.format(Date(timestamp))
    }
}