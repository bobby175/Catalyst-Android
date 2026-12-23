package com.catalyst.ai.util

private val TAG_REGEX = Regex("#([\\w\\-]+)")

/** Ekstrak hashtag dari teks. Return list nama tag tanpa "#". */
fun extractTags(text: String?): List<String> {
    if (text.isNullOrBlank()) return emptyList()
    return TAG_REGEX.findAll(text)
        .map { it.groupValues[1] }
        .toList()
        .distinct()
}

/** Hilangkan hashtag dari teks (untuk display utama). */
fun stripTags(text: String?): String {
    if (text.isNullOrBlank()) return ""
    return TAG_REGEX.replace(text, "").replace(Regex("\\s+"), " ").trim()
}
