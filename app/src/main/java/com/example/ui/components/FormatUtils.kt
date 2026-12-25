package com.example.ui.components

import java.util.Locale

fun formatDuration(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) / 1000L).toInt()
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}

fun formatCountdown(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return String.format(Locale.US, "%02d:%02d", m, s)
}

fun formatSampleRate(hz: Int): String {
    return if (hz >= 1000) {
        val khz = hz / 1000.0
        if (hz % 1000 == 0) {
            "${hz / 1000} kHz"
        } else {
            String.format(Locale.US, "%.1f kHz", khz)
        }
    } else {
        "$hz Hz"
    }
}

/** "1 трек", "2 трека", "5 треков". */
fun pluralTracks(count: Int): String {
    val word = when {
        count % 100 in 11..14 -> "треков"
        count % 10 == 1 -> "трек"
        count % 10 in 2..4 -> "трека"
        else -> "треков"
    }
    return "$count $word"
}

/** Length of a collection: "48 мин" or "3 ч 05 мин". */
fun formatTotalDuration(ms: Long): String {
    val minutes = ms.coerceAtLeast(0L) / 60_000L
    return if (minutes < 60) "$minutes мин" else String.format(Locale.US, "%d ч %02d мин", minutes / 60, minutes % 60)
}
