package com.example.shamsicalendar.domain.prayer

import com.example.shamsicalendar.domain.model.GregorianDate
import com.example.shamsicalendar.domain.model.ShamsiDate
import com.example.shamsicalendar.domain.model.TimeOfDay
import com.example.shamsicalendar.domain.util.JalaliConverter
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

/**
 * Fully offline prayer-time calculator based on the standard PrayTimes.org
 * solar-position algorithm (Jean Meeus / NOAA equations) with the Tehran
 * (Institute of Geophysics, University of Tehran) parameters:
 *
 * - Fajr: 17.7 degrees below the horizon
 * - Sunrise/Sunset: 0.833 degrees (upper limb + atmospheric refraction)
 * - Maghrib: 4.5 degrees below the horizon
 * - Midnight (Jafari): midpoint between sunset and the next day's Fajr
 *
 * The date is converted from the Jalali calendar using [JalaliConverter], and
 * the time zone offset for the selected date is taken from the city's time
 * zone, so DST/offset changes are handled when applicable. No network access
 * or Android APIs are required.
 */
class PrayerTimesCalculator {

    fun calculate(date: ShamsiDate, city: PrayerCity): List<PrayerTime> {
        val gregorian = JalaliConverter.jalaliToGregorian(date)
        val timeZone = TimeZone.getTimeZone(city.timeZoneId)
        val tzOffsetMinutes = timeZoneOffsetMinutes(gregorian, timeZone)

        val solarDay = solarDay(
            date = gregorian,
            latitude = city.latitude,
            longitude = city.longitude,
            timeZoneOffsetMinutes = tzOffsetMinutes
        )

        val fajr = solarDay.timeAtAltitude(PrayerAngles.FAJR, beforeNoon = true)
        val sunrise = solarDay.timeAtAltitude(PrayerAngles.SUNRISE_SUNSET, beforeNoon = true)
        val sunset = solarDay.timeAtAltitude(PrayerAngles.SUNRISE_SUNSET, beforeNoon = false)
        val maghrib = solarDay.timeAtAltitude(PrayerAngles.MAGHRIB, beforeNoon = false)

        val nextDate = JalaliConverter.jdnToJalali(
            JalaliConverter.jalaliToJdn(date.year, date.month, date.dayOfMonth) + 1L
        )
        val nextGregorian = JalaliConverter.jalaliToGregorian(nextDate)
        val nextTzOffsetMinutes = timeZoneOffsetMinutes(nextGregorian, timeZone)
        val nextSolarDay = solarDay(
            date = nextGregorian,
            latitude = city.latitude,
            longitude = city.longitude,
            timeZoneOffsetMinutes = nextTzOffsetMinutes
        )
        val nextFajrMinutes = nextSolarDay.timeAtAltitude(PrayerAngles.FAJR, beforeNoon = true) + MINUTES_PER_DAY
        val midnightMinutes = (sunset + nextFajrMinutes) / 2.0

        return listOf(
            PrayerTime(PrayerTimeName.FAJR, toTimeOfDay(fajr)),
            PrayerTime(PrayerTimeName.SUNRISE, toTimeOfDay(sunrise)),
            PrayerTime(PrayerTimeName.DHUHR, toTimeOfDay(solarDay.dhuhr)),
            PrayerTime(PrayerTimeName.SUNSET, toTimeOfDay(sunset)),
            PrayerTime(PrayerTimeName.MAGHRIB, toTimeOfDay(maghrib)),
            PrayerTime(PrayerTimeName.MIDNIGHT, toTimeOfDay(midnightMinutes))
        )
    }

    private fun timeZoneOffsetMinutes(date: GregorianDate, timeZone: TimeZone): Int {
        val calendar = Calendar.getInstance(timeZone)
        calendar.clear()
        calendar.set(date.year, date.month - 1, date.dayOfMonth, 12, 0, 0)
        return (calendar.get(Calendar.ZONE_OFFSET) + calendar.get(Calendar.DST_OFFSET)) / 60000
    }

    private fun solarDay(
        date: GregorianDate,
        latitude: Double,
        longitude: Double,
        timeZoneOffsetMinutes: Int
    ): SolarDay {
        val jdn = gregorianToJulianDayNumber(date.year, date.month, date.dayOfMonth)
        val t = (jdn - J2000_JULIAN_DAY) / 36525.0

        val meanLongitude = normalizeDegrees(
            280.46646 + t * (36000.76983 + t * 0.0003032)
        )
        val meanAnomalyDegrees = normalizeDegrees(
            357.52911 + t * (35999.05029 - t * 0.0001537)
        )
        val meanAnomaly = Math.toRadians(meanAnomalyDegrees)
        val eccentricity = 0.016708634 - t * (0.000042037 + 0.0000001267 * t)

        val equationOfCenter =
            sin(meanAnomaly) * (1.914602 - t * (0.004817 + 0.000014 * t)) +
                sin(2 * meanAnomaly) * (0.019993 - 0.000101 * t) +
                sin(3 * meanAnomaly) * 0.000289

        val trueLongitude = meanLongitude + equationOfCenter
        val omega = Math.toRadians(125.04 - 1934.136 * t)
        val apparentLongitude = Math.toRadians(trueLongitude - 0.00569 - 0.00478 * sin(omega))

        val meanObliquitySeconds =
            84381.448 - 46.8150 * t - 0.00059 * t * t + 0.001813 * t * t * t
        val meanObliquity = meanObliquitySeconds / 3600.0
        val correctedObliquity = Math.toRadians(meanObliquity + 0.00256 * kotlin.math.cos(omega))

        val declination = asin(sin(correctedObliquity) * sin(apparentLongitude))

        val y = tan(correctedObliquity / 2.0) * tan(correctedObliquity / 2.0)
        val meanLongitudeRad = Math.toRadians(meanLongitude)
        val equationOfTimeMinutes = 4.0 * Math.toDegrees(
            y * sin(2 * meanLongitudeRad) -
                2 * eccentricity * sin(meanAnomaly) +
                4 * eccentricity * y * sin(meanAnomaly) * cos(2 * meanLongitudeRad) -
                0.5 * y * y * sin(4 * meanLongitudeRad) -
                1.25 * eccentricity * eccentricity * sin(2 * meanAnomaly)
        )

        val dhuhrMinutes = 720.0 - 4.0 * longitude - equationOfTimeMinutes + timeZoneOffsetMinutes

        return SolarDay(
            latitude = latitude,
            declination = declination,
            dhuhr = dhuhrMinutes
        )
    }

    private fun gregorianToJulianDayNumber(year: Int, month: Int, day: Int): Double {
        val a = (14 - month) / 12
        val y = year + 4800 - a
        val m = month + 12 * a - 3
        return (day + (153 * m + 2) / 5 + 365.0 * y + y / 4 - y / 100 + y / 400 - 32045).toDouble()
    }

    private fun normalizeDegrees(value: Double): Double {
        val normalized = value % 360.0
        return if (normalized < 0) normalized + 360.0 else normalized
    }

    private fun toTimeOfDay(totalMinutes: Double): TimeOfDay {
        val rounded = ((totalMinutes.roundToInt() % MINUTES_PER_DAY) + MINUTES_PER_DAY) % MINUTES_PER_DAY
        return TimeOfDay(hour = rounded / 60, minute = rounded % 60)
    }

    private data class SolarDay(
        val latitude: Double,
        val declination: Double,
        val dhuhr: Double
    ) {
        fun timeAtAltitude(altitudeDegrees: Double, beforeNoon: Boolean): Double {
            val latitudeRad = Math.toRadians(latitude)
            val altitudeRad = Math.toRadians(altitudeDegrees)
            val cosHourAngle = (
                sin(altitudeRad) - sin(latitudeRad) * sin(declination)
                ) / (cos(latitudeRad) * cos(declination))
            val clamped = cosHourAngle.coerceIn(-1.0, 1.0)
            val hourAngleDegrees = Math.toDegrees(acos(clamped))
            val offsetMinutes = hourAngleDegrees * 4.0
            return if (beforeNoon) {
                dhuhr - offsetMinutes
            } else {
                dhuhr + offsetMinutes
            }
        }
    }

    private object PrayerAngles {
        const val FAJR = -17.7
        const val SUNRISE_SUNSET = -0.833
        const val MAGHRIB = -4.5
    }

    private companion object {
        const val J2000_JULIAN_DAY = 2451545.0
        const val MINUTES_PER_DAY = 24 * 60
    }
}
