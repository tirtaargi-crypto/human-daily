package com.huly.core

/** The numbers in "1.2.3" or "v1.2.3", or null when [text] is not a version. */
fun versionNumbers(text: String): List<Int>? {
    val parts = text.trim().removePrefix("v").substringBefore('-').split('.')
    return parts.map { part -> part.toIntOrNull()?.takeIf { it >= 0 } ?: return null }
}

/** True only when both are versions and [candidate] is the higher one. */
fun isNewerVersion(candidate: String, current: String): Boolean {
    val a = versionNumbers(candidate) ?: return false
    val b = versionNumbers(current) ?: return false
    for (i in 0 until maxOf(a.size, b.size)) {
        val difference = a.getOrElse(i) { 0 } - b.getOrElse(i) { 0 }
        if (difference != 0) return difference > 0
    }
    return false
}

private val bullet = Regex("""^\s*[-*]\s+(.+)$""")
private val markdownLink = Regex("""\[([^\]]*)]\([^)]*\)""")
private val address = Regex("""\(?https?://\S+""")

/** The list items of a changelog as plain text, without any web addresses. */
fun releaseNotes(body: String, limit: Int = 20): List<String> = body.lines()
    .mapNotNull { bullet.find(it)?.groupValues?.get(1) }
    .map {
        it.replace(markdownLink, "$1").replace(address, "").replace("**", "").replace("`", "").trim()
    }
    .filter { it.isNotEmpty() }
    .take(limit)
