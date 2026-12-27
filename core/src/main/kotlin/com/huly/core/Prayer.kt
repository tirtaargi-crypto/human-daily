package com.huly.core

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

enum class Prayer(val label: String, val obligatory: Boolean) {
    IMSAK("Imsak", false),
    SUBUH("Subuh", true),
    TERBIT("Terbit", false),
    DZUHUR("Dzuhur", true),
    ASHAR("Ashar", true),
    MAGHRIB("Maghrib", true),
    ISYA("Isya", true),
}

/** Sun depression angles and the safety margin (ihtiyat) added in minutes. */
enum class PrayerMethod(val label: String, val fajr: Double, val isha: Double, val margin: Int) {
    KEMENAG("Kemenag RI", 20.0, 18.0, 2),
    MWL("Muslim World League", 18.0, 17.0, 0),
    EGYPT("Egyptian Authority", 19.5, 17.5, 0),
}

private fun rad(d: Double) = d * PI / 180
private fun deg(r: Double) = r * 180 / PI
private fun wrap(v: Double, max: Double) = ((v % max) + max) % max

/**
 * Low precision solar position (accurate to about a minute). Returns local clock times.
 * A time is omitted when the sun never reaches that angle at the given latitude.
 */
fun prayerTimes(
    date: LocalDate,
    latitude: Double,
    longitude: Double,
    zone: ZoneId,
    method: PrayerMethod = PrayerMethod.KEMENAG,
    hanafi: Boolean = false,
): Map<Prayer, LocalDateTime> {
    val d = date.toEpochDay() + 2440587.5 - 2451545.0 + 0.5 - longitude / 360
    val g = rad(wrap(357.529 + 0.98560028 * d, 360.0))
    val q = wrap(280.459 + 0.98564736 * d, 360.0)
    val l = rad(wrap(q + 1.915 * sin(g) + 0.020 * sin(2 * g), 360.0))
    val e = rad(23.439 - 0.00000036 * d)
    val rightAscension = wrap(deg(atan2(cos(e) * sin(l), cos(l))) / 15, 24.0)
    val declination = asin(sin(e) * sin(l))
    var equation = q / 15 - rightAscension
    if (equation > 12) equation -= 24
    if (equation < -12) equation += 24

    val offset = date.atTime(12, 0).atZone(zone).offset.totalSeconds / 3600.0
    val noon = 12 - longitude / 15 - equation + offset
    val lat = rad(latitude)

    fun hourAngle(altitude: Double): Double? {
        val x = (sin(altitude) - sin(lat) * sin(declination)) / (cos(lat) * cos(declination))
        return if (x < -1 || x > 1) null else deg(acos(x)) / 15
    }

    val asrAltitude = atan(1 / ((if (hanafi) 2 else 1) + tan(abs(lat - declination))))
    val horizon = hourAngle(rad(-0.833))
    val raw = linkedMapOf(
        Prayer.SUBUH to hourAngle(rad(-method.fajr))?.let { noon - it },
        Prayer.TERBIT to horizon?.let { noon - it },
        Prayer.DZUHUR to noon,
        Prayer.ASHAR to hourAngle(asrAltitude)?.let { noon + it },
        Prayer.MAGHRIB to horizon?.let { noon + it },
        Prayer.ISYA to hourAngle(rad(-method.isha))?.let { noon + it },
    )
    val start = date.atStartOfDay()
    val result = linkedMapOf<Prayer, LocalDateTime>()
    raw.forEach { (prayer, hours) ->
        if (hours == null) return@forEach
        val minutes = hours * 60
        val rounded = if (prayer == Prayer.TERBIT) floor(minutes) - method.margin else ceil(minutes) + method.margin
        val time = start.plusMinutes(rounded.toLong())
        if (prayer == Prayer.SUBUH) result[Prayer.IMSAK] = time.minusMinutes(10)
        result[prayer] = time
    }
    return result
}

data class UpcomingPrayer(val prayer: Prayer, val time: ZonedDateTime)

/** First of [wanted] strictly after [now], looking into tomorrow if needed. */
fun nextPrayer(
    now: ZonedDateTime,
    latitude: Double,
    longitude: Double,
    method: PrayerMethod,
    hanafi: Boolean,
    wanted: Set<Prayer>,
): UpcomingPrayer? {
    val today = now.withZoneSameInstant(now.zone).toLocalDate()
    for (day in 0L..2L) {
        val times = prayerTimes(today.plusDays(day), latitude, longitude, now.zone, method, hanafi)
        for ((prayer, local) in times) {
            val time = local.atZone(now.zone)
            if (prayer in wanted && time.isAfter(now)) return UpcomingPrayer(prayer, time)
        }
    }
    return null
}

/** Great circle bearing to the Kaaba, degrees clockwise from true north. */
fun qiblaBearing(latitude: Double, longitude: Double): Double {
    val lat = rad(latitude)
    val kaaba = rad(21.4225)
    val delta = rad(39.8262 - longitude)
    return wrap(deg(atan2(sin(delta), cos(lat) * tan(kaaba) - sin(lat) * cos(delta))), 360.0)
}
