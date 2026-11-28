package com.ishaan.clipq.domain.filters

import com.ishaan.clipq.data.models.SeparatorConfig
import java.util.Locale

object CleanupFilters {

    /**
     * Matches common list prefixes at the start of an entry or line:
     *   - "1. ", "02) ", "3: ", "4- "
     *   - "(3) ", "[3] "
     *   - "- ", "• ", "* ", "– ", "— "
     * Deliberately requires a delimiter + whitespace (or bullet + optional whitespace)
     * so numbers embedded inside usernames (e.g., "User123", "007bond") are never stripped.
     */
    private val LIST_PREFIX_REGEX = Regex(
        pattern = """^\s*(?:(?:\(\d+\)|\[\d+\]|\d+[.)]|\d+[:\-])\s+|[-•*–—]\s+)"""
    )

    /**
     * Matches Instagram profile URLs such as:
     *   https://www.instagram.com/username/
     *   http://instagram.com/user.name_123?igsh=abc
     *   www.instagram.com/username/?hl=en
     *   instagram.com/username/
     * Does NOT match regular usernames containing dots/underscores or non-profile Instagram paths
     * like /p/, /reel/, /reels/, /stories/, /explore/, /accounts/, /tv/, /direct/.
     */
    private val INSTAGRAM_PROFILE_URL_REGEX = Regex(
        pattern = """^(?:https?://)?(?:www\.|m\.)?instagram\.com/([^/?#\s]+)(?:[/?#].*)?$""",
        option = RegexOption.IGNORE_CASE
    )

    private val NON_PROFILE_SEGMENTS = setOf(
        "p", "reel", "reels", "stories", "explore", "accounts", "tv", "direct", "about", "legal"
    )

    fun removeListNumbering(value: String): String {
        var current = value
        // Strip repeatedly in case of nested prefixes like "1. - username"
        while (true) {
            val match = LIST_PREFIX_REGEX.find(current) ?: break
            current = current.substring(match.range.last + 1)
        }
        return current
    }

    fun splitEntry(value: String, separators: SeparatorConfig): List<String> {
        val delimiters = buildList {
            if (separators.spaces) add(' ')
            if (separators.tabs) add('\t')
            if (separators.commas) add(',')
            if (separators.semicolons) add(';')
            if (separators.pipes) add('|')
        }
        if (delimiters.isEmpty()) return listOf(value)

        // Never split on '$', '#', '_', or '.'
        val delimiterChars = delimiters.toCharArray()
        return value.split(*delimiterChars)
    }

    fun trimWhitespace(value: String): String = value.trim()

    fun cleanInstagramProfileUrl(value: String): String {
        val trimmed = value.trim()
        val match = INSTAGRAM_PROFILE_URL_REGEX.matchEntire(trimmed) ?: return value
        val segment = match.groupValues[1].trim()
        if (segment.isEmpty() || segment.lowercase(Locale.ROOT) in NON_PROFILE_SEGMENTS) {
            return value
        }
        return segment
    }

    fun removeLeadingAt(value: String): String {
        val trimmedStart = value.trimStart()
        return if (trimmedStart.startsWith("@")) {
            val leadingWhitespaceCount = value.length - trimmedStart.length
            val stripped = trimmedStart.dropWhile { it == '@' }
            if (leadingWhitespaceCount > 0) {
                value.substring(0, leadingWhitespaceCount) + stripped
            } else {
                stripped
            }
        } else {
            value
        }
    }

    fun removeDuplicatesCaseInsensitive(entries: List<String>): List<String> {
        val seen = LinkedHashSet<String>(entries.size)
        val result = ArrayList<String>(entries.size)
        for (entry in entries) {
            val key = entry.lowercase(Locale.ROOT)
            if (seen.add(key)) {
                result.add(entry)
            }
        }
        return result
    }
}
