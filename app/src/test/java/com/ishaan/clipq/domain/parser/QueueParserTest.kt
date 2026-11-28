package com.ishaan.clipq.domain.parser

import com.ishaan.clipq.data.models.CleanupFilterConfig
import com.ishaan.clipq.data.models.SeparatorConfig
import org.junit.Assert.assertEquals
import org.junit.Test

class QueueParserTest {

    @Test
    fun `parses prompt example with split and numbering removal keeping leading at`() {
        val input = """
            1. @ishaan
            @another_user
            Ishaan$133 ishaan#155
        """.trimIndent()

        val config = CleanupFilterConfig(
            splitSameLine = true,
            removeListNumbering = true,
            removeLeadingAt = false,
            removeBlankEntries = true,
            trimWhitespace = true
        )

        val result = QueueParser.parse(input, config)
        assertEquals(
            listOf("@ishaan", "@another_user", "Ishaan$133", "ishaan#155"),
            result
        )
    }

    @Test
    fun `parses prompt example with remove leading at enabled`() {
        val input = """
            1. @ishaan
            @another_user
            Ishaan$133 ishaan#155
        """.trimIndent()

        val config = CleanupFilterConfig(
            splitSameLine = true,
            removeListNumbering = true,
            removeLeadingAt = true,
            removeBlankEntries = true,
            trimWhitespace = true
        )

        val result = QueueParser.parse(input, config)
        assertEquals(
            listOf("ishaan", "another_user", "Ishaan$133", "ishaan#155"),
            result
        )
    }

    @Test
    fun `formatAsLines cleans numbered multi-entry lines without breaking special chars`() {
        val input = """
            1. Ishaan$133 ishaan#155
            2. another_user example_user
        """.trimIndent()

        val config = CleanupFilterConfig(
            splitSameLine = true,
            removeListNumbering = true
        )

        val formatted = QueueParser.formatAsLines(input, config)
        assertEquals(
            "Ishaan$133\nishaan#155\nanother_user\nexample_user",
            formatted
        )
    }

    @Test
    fun `removes list numbering prefixes without stripping numbers inside usernames`() {
        val input = """
            1. Ishaan
            02) AnotherUser
            (3) Example
            - Username
            • User123
            007bond
            user_42.test
        """.trimIndent()

        val config = CleanupFilterConfig(
            splitSameLine = false,
            removeListNumbering = true
        )

        val result = QueueParser.parse(input, config)
        assertEquals(
            listOf(
                "Ishaan",
                "AnotherUser",
                "Example",
                "Username",
                "User123",
                "007bond",
                "user_42.test"
            ),
            result
        )
    }

    @Test
    fun `removes duplicate entries case-insensitively preserving first spelling and order`() {
        val input = """
            Ishaan
            another_user
            ishaan
            ANOTHER_USER
            ThirdUser
            ISHaan
        """.trimIndent()

        val config = CleanupFilterConfig(
            splitSameLine = false,
            removeDuplicates = true
        )

        val result = QueueParser.parse(input, config)
        assertEquals(listOf("Ishaan", "another_user", "ThirdUser"), result)
    }

    @Test
    fun `cleans instagram profile URLs and preserves regular usernames with punctuation`() {
        val input = """
            https://www.instagram.com/username/
            http://instagram.com/user.name_99/?hl=en&utm_source=ig
            www.instagram.com/Another_Profile/
            instagram.com/plain_handle
            regular.user_name
            Ishaan$133
            user#tag
        """.trimIndent()

        val config = CleanupFilterConfig(
            splitSameLine = false,
            cleanInstagramUrls = true
        )

        val result = QueueParser.parse(input, config)
        assertEquals(
            listOf(
                "username",
                "user.name_99",
                "Another_Profile",
                "plain_handle",
                "regular.user_name",
                "Ishaan$133",
                "user#tag"
            ),
            result
        )
    }

    @Test
    fun `removes blank and whitespace-only entries`() {
        val input = "\n   \nalpha\n\t\n  beta  \n\n"
        val config = CleanupFilterConfig(
            splitSameLine = false,
            removeBlankEntries = true,
            trimWhitespace = true
        )

        val result = QueueParser.parse(input, config)
        assertEquals(listOf("alpha", "beta"), result)
    }

    @Test
    fun `splits on configured separators while preserving dollar hash underscore and period`() {
        val input = "a.b_1,c$2;d#3|e.f\tg_h i$#._j"
        val config = CleanupFilterConfig(
            splitSameLine = true,
            separators = SeparatorConfig(
                spaces = true,
                tabs = true,
                commas = true,
                semicolons = true,
                pipes = true
            )
        )

        val result = QueueParser.parse(input, config)
        assertEquals(
            listOf("a.b_1", "c$2", "d#3", "e.f", "g_h", "i$#._j"),
            result
        )
    }

    @Test
    fun `respects disabled individual separators`() {
        val input = "user_one,user_two|user_three user_four"
        val config = CleanupFilterConfig(
            splitSameLine = true,
            separators = SeparatorConfig(
                spaces = false,
                tabs = false,
                commas = true,
                semicolons = false,
                pipes = false
            )
        )

        val result = QueueParser.parse(input, config)
        assertEquals(
            listOf("user_one", "user_two|user_three user_four"),
            result
        )
    }
}
