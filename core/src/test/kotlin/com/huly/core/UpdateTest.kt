package com.huly.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateTest {
    @Test
    fun comparesVersionsByNumber() {
        assertTrue(isNewerVersion("v0.10.0", "0.9.5"))
        assertTrue(isNewerVersion("1.0", "0.9.9"))
        assertTrue(isNewerVersion("0.5.1", "0.5"))
        assertFalse(isNewerVersion("v0.5.0", "0.5.0"))
        assertFalse(isNewerVersion("0.4.9", "0.5.0"))
    }

    @Test
    fun rejectsTextThatIsNotAVersion() {
        assertNull(versionNumbers("nightly"))
        assertNull(versionNumbers(""))
        assertFalse(isNewerVersion("latest", "0.5.0"))
    }

    @Test
    fun keepsOnlyListItemsWithoutLinks() {
        val body = """
            ## 0.6.0
            - **Kalender** baru
            * Perbaikan `timer` (https://example.com/pull/1)
            - [Catatan](https://example.com) lebih rapi
            Full Changelog: https://example.com/compare
        """.trimIndent()
        assertEquals(listOf("Kalender baru", "Perbaikan timer", "Catatan lebih rapi"), releaseNotes(body))
    }
}
