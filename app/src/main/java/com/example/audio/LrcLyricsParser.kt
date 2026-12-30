package com.example.audio

import com.example.model.LyricLine

/**
 * Parses standard offline `.lrc` time-synced lyric files into [LyricLine] entries.
 *
 * Supports:
 * - Standard `[mm:ss.xx]`, `[mm:ss.xxx]`, and `[mm:ss]` timestamps
 * - Multiple timestamps on a single line (e.g. `[00:12.00][01:05.50]Chorus line`)
 * - Bilingual lyrics either via consecutive duplicate timestamps or `Primary | Translation` separator
 */
object LrcLyricsParser {

    private val timestampRegex = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")

    fun parse(rawLrc: String): List<LyricLine> {
        if (rawLrc.isBlank()) return emptyList()

        val rawEntries = mutableListOf<Pair<Long, String>>()
        rawLrc.lineSequence().forEach { rawLine ->
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) return@forEach

            val matches = timestampRegex.findAll(trimmed).toList()
            if (matches.isEmpty()) return@forEach

            val lyricBody = trimmed.replace(timestampRegex, "").trim()
            if (lyricBody.isEmpty()) return@forEach

            matches.forEach { match ->
                val minutes = match.groupValues[1].toLongOrNull() ?: 0L
                val seconds = match.groupValues[2].toLongOrNull() ?: 0L
                val fracRaw = match.groupValues.getOrNull(3).orEmpty()
                val millis = when (fracRaw.length) {
                    1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                    3 -> fracRaw.toLongOrNull() ?: 0L
                    else -> 0L
                }
                val timestampMs = (minutes * 60_000L) + (seconds * 1_000L) + millis
                rawEntries.add(timestampMs to lyricBody)
            }
        }

        if (rawEntries.isEmpty()) return emptyList()

        // Sort by timestamp while preserving relative order for duplicate-timestamp bilingual lines
        val sorted = rawEntries.sortedBy { it.first }
        val merged = mutableListOf<LyricLine>()

        for ((ts, body) in sorted) {
            // Check inline bilingual separator ("Main line | Translation")
            val pipeParts = body.split("|", limit = 2).map { it.trim() }
            if (pipeParts.size == 2 && pipeParts[0].isNotBlank() && pipeParts[1].isNotBlank()) {
                merged.add(
                    LyricLine(
                        timestampMs = ts,
                        text = pipeParts[0],
                        secondaryText = pipeParts[1]
                    )
                )
                continue
            }

            // Merge consecutive lines sharing the exact same timestamp as bilingual secondary text
            val previous = merged.lastOrNull()
            if (previous != null && previous.timestampMs == ts && previous.secondaryText.isNullOrBlank()) {
                merged[merged.lastIndex] = previous.copy(secondaryText = body)
            } else {
                merged.add(LyricLine(timestampMs = ts, text = body))
            }
        }

        return merged
    }
}
