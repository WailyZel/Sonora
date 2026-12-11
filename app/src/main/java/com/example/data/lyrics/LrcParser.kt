package com.example.data.lyrics

/** One line of synced lyrics. [timeMs] is when the line starts. */
data class LyricLine(val timeMs: Long, val text: String)

/** Lyrics for a track: synced lines when available, otherwise plain text. */
data class Lyrics(
    val syncedLines: List<LyricLine> = emptyList(),
    val plainText: String = "",
    val isInstrumental: Boolean = false,
    val source: String = "LRCLIB"
) {
    val isSynced: Boolean get() = syncedLines.isNotEmpty()
    val isEmpty: Boolean get() = !isInstrumental && syncedLines.isEmpty() && plainText.isBlank()
}

/**
 * Parser for the LRC format (`[mm:ss.xx] line text`).
 * Supports several timestamps per line, `[offset:+/-ms]` and ignores other metadata tags.
 */
object LrcParser {

    private val timeTag = Regex("""\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?]""")
    private val offsetTag = Regex("""\[offset:\s*([+-]?\d+)\s*]""", RegexOption.IGNORE_CASE)

    fun parse(lrc: String?): List<LyricLine> {
        if (lrc.isNullOrBlank()) return emptyList()
        // Positive offset in LRC means lyrics should appear earlier.
        val offsetMs = offsetTag.find(lrc)?.groupValues?.get(1)?.toLongOrNull() ?: 0L

        val result = ArrayList<LyricLine>()
        lrc.lineSequence().forEach { raw ->
            val line = raw.trim()
            var cursor = 0
            val times = ArrayList<Long>()
            while (true) {
                val match = timeTag.find(line, cursor) ?: break
                if (match.range.first != cursor) break
                times += toMillis(match)
                cursor = match.range.last + 1
            }
            if (times.isEmpty()) return@forEach
            val text = line.substring(cursor).trim()
            times.forEach { t -> result += LyricLine((t - offsetMs).coerceAtLeast(0L), text) }
        }
        return result.sortedBy { it.timeMs }
    }

    /** Index of the line that should be highlighted at [positionMs], or -1 before the first line. */
    fun activeLineIndex(lines: List<LyricLine>, positionMs: Long): Int {
        if (lines.isEmpty() || positionMs < lines.first().timeMs) return -1
        var low = 0
        var high = lines.lastIndex
        while (low < high) {
            val mid = (low + high + 1) ushr 1
            if (lines[mid].timeMs <= positionMs) low = mid else high = mid - 1
        }
        return low
    }

    private fun toMillis(match: MatchResult): Long {
        val minutes = match.groupValues[1].toLong()
        val seconds = match.groupValues[2].toLong()
        val fraction = match.groupValues[3]
        val fractionMs = when (fraction.length) {
            0 -> 0L
            1 -> fraction.toLong() * 100
            2 -> fraction.toLong() * 10
            else -> fraction.take(3).toLong()
        }
        return minutes * 60_000 + seconds * 1_000 + fractionMs
    }
}
