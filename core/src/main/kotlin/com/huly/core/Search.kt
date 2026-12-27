package com.huly.core

private val notLetterOrDigit = Regex("[^\\p{L}\\p{N}]")
private val reference = Regex("^\\s*(\\d{1,3})\\s*[:. ]\\s*(\\d{1,3})\\s*$")

/** "Al-Fatihah", "al fatihah" and "alfatihah" compare equal. */
fun normalizeSearch(text: String): String = text.lowercase().replace(notLetterOrDigit, "")

/** Parses "2:255" into surah and ayah. Null when it is not a reference. */
fun parseAyahReference(text: String): Pair<Int, Int>? {
    val match = reference.matchEntire(text) ?: return null
    val surah = match.groupValues[1].toInt()
    val ayah = match.groupValues[2].toInt()
    return if (surah in 1..114 && ayah in 1..286) surah to ayah else null
}
