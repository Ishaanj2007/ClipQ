package com.ishaan.clipq.domain.parser

import com.ishaan.clipq.data.models.CleanupFilterConfig
import com.ishaan.clipq.domain.filters.CleanupFilters

/**
 * Deterministic pipeline transforming raw user input into clean clipboard queue entries.
 *
 * Processing order:
 * 1. Split raw text into lines (handling CRLF/CR/LF).
 * 2. Optional per-line list-numbering removal (runs before same-line splitting so prefixes like
 *    "1. Ishaan$133 ishaan#155" do not become stray "1." tokens).
 * 3. Optional same-line splitting by configured separators (spaces, tabs, commas, semicolons, pipes).
 *    Never splits on '$', '#', '_', or '.'.
 * 4. Optional post-split list-numbering removal (handles comma/semicolon lists such as "1. a, 2. b").
 * 5. Optional trim surrounding whitespace.
 * 6. Optional blank/whitespace-only entry removal.
 * 7. Optional Instagram profile URL extraction.
 * 8. Optional leading '@' removal (followed by blank check if removal leaves an empty string).
 * 9. Optional case-insensitive deduplication preserving original order and first occurrence spelling.
 */
object QueueParser {

    fun parse(rawInput: String, config: CleanupFilterConfig): List<String> {
        if (rawInput.isEmpty()) return emptyList()

        val rawLines = rawInput.replace("\r\n", "\n").replace('\r', '\n').split('\n')

        val afterLinePrefix = if (config.removeListNumbering) {
            rawLines.map { line -> CleanupFilters.removeListNumbering(line) }
        } else {
            rawLines
        }

        val afterSplit = if (config.splitSameLine) {
            afterLinePrefix.flatMap { line ->
                val parts = CleanupFilters.splitEntry(line, config.separators)
                if (config.removeListNumbering) {
                    parts.map { part -> CleanupFilters.removeListNumbering(part) }
                } else {
                    parts
                }
            }
        } else {
            afterLinePrefix
        }

        val afterTrim = if (config.trimWhitespace) {
            afterSplit.map { entry -> CleanupFilters.trimWhitespace(entry) }
        } else {
            afterSplit
        }

        val afterBlankFilter1 = if (config.removeBlankEntries) {
            afterTrim.filter { it.isNotBlank() }
        } else {
            afterTrim
        }

        val afterInstagram = if (config.cleanInstagramUrls) {
            afterBlankFilter1.map { entry -> CleanupFilters.cleanInstagramProfileUrl(entry) }
        } else {
            afterBlankFilter1
        }

        val afterLeadingAt = if (config.removeLeadingAt) {
            afterInstagram.map { entry -> CleanupFilters.removeLeadingAt(entry) }
        } else {
            afterInstagram
        }

        val afterBlankFilter2 = if (config.removeBlankEntries) {
            afterLeadingAt.filter { it.isNotBlank() }
        } else {
            afterLeadingAt
        }

        return if (config.removeDuplicates) {
            CleanupFilters.removeDuplicatesCaseInsensitive(afterBlankFilter2)
        } else {
            afterBlankFilter2
        }
    }

    fun formatAsLines(rawInput: String, config: CleanupFilterConfig): String {
        return parse(rawInput, config).joinToString(separator = "\n")
    }
}
