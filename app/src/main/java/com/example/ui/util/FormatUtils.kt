package com.example.ui.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FormatUtils {

    fun formatDateTime(timestamp: Long): String {
        if (timestamp <= 0) return "Unknown"
        val now = System.currentTimeMillis()
        val diff = now - timestamp

        val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
        val timeStr = timeFormat.format(Date(timestamp))

        val dateFormat = SimpleDateFormat("MMM d", Locale.getDefault())
        val dateStr = dateFormat.format(Date(timestamp))

        return when {
            diff < 24 * 60 * 60 * 1000 && isSameDay(now, timestamp) -> "Today — $timeStr"
            diff < 48 * 60 * 60 * 1000 && isYesterday(now, timestamp) -> "Yesterday — $timeStr"
            else -> "$dateStr — $timeStr"
        }
    }

    fun formatDuration(durationMs: Long): String {
        return when {
            durationMs < 1000 -> "${durationMs}ms"
            else -> String.format(Locale.US, "%.1fs", durationMs / 1000.0)
        }
    }

    private fun isSameDay(t1: Long, t2: Long): Boolean {
        val fmt = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
        return fmt.format(Date(t1)) == fmt.format(Date(t2))
    }

    private fun isYesterday(now: Long, t2: Long): Boolean {
        val fmt = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
        val yesterday = Date(now - 24 * 60 * 60 * 1000)
        return fmt.format(yesterday) == fmt.format(Date(t2))
    }
}
