package com.huly.core

import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerTest {
    private val jakarta = ZoneId.of("Asia/Jakarta")

    /** Published Jakarta schedule for 27 Dec 2026 (jadwal-sholat.kompas.com, citing Bimas Islam). */
    @Test fun matchesPublishedJakartaSchedule() {
        val times = prayerTimes(LocalDate.of(2026, 12, 27), -6.2088, 106.8456, jakarta)
        val published = mapOf(
            Prayer.SUBUH to "04:16", Prayer.TERBIT to "05:36", Prayer.DZUHUR to "11:57",
            Prayer.ASHAR to "15:23", Prayer.MAGHRIB to "18:11", Prayer.ISYA to "19:27",
        )
        published.forEach { (prayer, expected) ->
            val actual = times.getValue(prayer).toLocalTime()
            val diff = abs(Duration.between(LocalTime.parse(expected), actual).toMinutes())
            assertTrue("$prayer $actual vs $expected", diff <= 2)
        }
    }

    @Test fun nextPrayerRollsOverToTomorrow() {
        val night = ZonedDateTime.of(2026, 12, 27, 23, 0, 0, 0, jakarta)
        val next = nextPrayer(night, -6.2, 106.8, PrayerMethod.KEMENAG, false, setOf(Prayer.SUBUH))!!
        assertEquals(LocalDate.of(2026, 12, 28), next.time.toLocalDate())
    }

    @Test fun noWantedPrayerGivesNull() {
        val now = ZonedDateTime.of(2026, 12, 27, 12, 0, 0, 0, jakarta)
        assertNull(nextPrayer(now, -6.2, 106.8, PrayerMethod.KEMENAG, false, emptySet()))
    }

    @Test fun qiblaFromJakartaPointsWestNorthWest() {
        assertEquals(295.1, qiblaBearing(-6.2088, 106.8456), 0.5)
    }

    @Test fun searchHelpers() {
        assertEquals(normalizeSearch("Al-Fatihah"), normalizeSearch("al fatihah"))
        assertEquals(2 to 255, parseAyahReference("2:255"))
        assertNull(parseAyahReference("115:1"))
        assertNull(parseAyahReference("yasin"))
    }
}
