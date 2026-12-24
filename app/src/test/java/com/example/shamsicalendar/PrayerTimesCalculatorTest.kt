package com.example.shamsicalendar

import com.example.shamsicalendar.domain.model.ShamsiDate
import com.example.shamsicalendar.domain.model.TimeOfDay
import com.example.shamsicalendar.domain.prayer.PrayerCities
import com.example.shamsicalendar.domain.prayer.PrayerCity
import com.example.shamsicalendar.domain.prayer.PrayerTimeName
import com.example.shamsicalendar.domain.prayer.PrayerTimesCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerTimesCalculatorTest {

    private val calculator = PrayerTimesCalculator()
    private val yazd = PrayerCities.YAZD
    private val winterDate = ShamsiDate(1405, 10, 3) // 2026-12-24
    private val summerDate = ShamsiDate(1405, 4, 10) // 2026-07-01

    @Test
    fun `yazd is the default city with expected coordinates and timezone`() {
        assertEquals("yazd", yazd.id)
        assertEquals("یزد", yazd.name)
        assertEquals(31.8974, yazd.latitude, 0.0001)
        assertEquals(54.3569, yazd.longitude, 0.0001)
        assertEquals("Asia/Tehran", yazd.timeZoneId)

        assertEquals(yazd, PrayerCities.getOrDefault(null))
        assertEquals(yazd, PrayerCities.getOrDefault(""))
        assertEquals(yazd, PrayerCities.getOrDefault("unknown-city"))
        assertEquals(yazd, PrayerCities.findById("yazd"))
        assertNotNull(PrayerCities.findById("yazd"))
        assertTrue(PrayerCities.ALL.contains(yazd))
    }

    @Test
    fun `calculates six prayer times in the required display order`() {
        val times = calculator.calculate(winterDate, yazd)

        assertEquals(6, times.size)
        assertEquals(
            listOf(
                PrayerTimeName.FAJR,
                PrayerTimeName.SUNRISE,
                PrayerTimeName.DHUHR,
                PrayerTimeName.SUNSET,
                PrayerTimeName.MAGHRIB,
                PrayerTimeName.MIDNIGHT
            ),
            times.map { it.name }
        )
        assertEquals(
            listOf(
                "اذان صبح",
                "طلوع آفتاب",
                "اذان ظهر",
                "غروب آفتاب",
                "اذان مغرب",
                "نیمه‌شب شرعی"
            ),
            times.map { it.name.title }
        )
    }

    @Test
    fun `winter day in yazd has plausible prayer times`() {
        val times = calculator.calculate(winterDate, yazd).associate { it.name to it.time }

        assertTimeBetween(times[PrayerTimeName.FAJR]!!, 5 * 60, 5 * 60 + 50)
        assertTimeBetween(times[PrayerTimeName.SUNRISE]!!, 6 * 60 + 30, 7 * 60 + 10)
        assertTimeBetween(times[PrayerTimeName.DHUHR]!!, 11 * 60 + 40, 12 * 60 + 15)
        assertTimeBetween(times[PrayerTimeName.SUNSET]!!, 16 * 60 + 40, 17 * 60 + 15)
        assertTimeBetween(times[PrayerTimeName.MAGHRIB]!!, 17 * 60, 17 * 60 + 35)
        assertTimeBetween(times[PrayerTimeName.MIDNIGHT]!!, 22 * 60 + 45, 23 * 60 + 40)
    }

    @Test
    fun `times are ordered correctly throughout the year`() {
        val dates = listOf(
            ShamsiDate(1405, 1, 1),
            ShamsiDate(1405, 4, 10),
            ShamsiDate(1405, 7, 15),
            ShamsiDate(1405, 10, 3),
            ShamsiDate(1405, 12, 29)
        )
        for (date in dates) {
            val times = calculator.calculate(date, yazd).associate { it.name to it.time.toMinutesOfDay() }
            val fajr = times.getValue(PrayerTimeName.FAJR)
            val sunrise = times.getValue(PrayerTimeName.SUNRISE)
            val dhuhr = times.getValue(PrayerTimeName.DHUHR)
            val sunset = times.getValue(PrayerTimeName.SUNSET)
            val maghrib = times.getValue(PrayerTimeName.MAGHRIB)
            val midnight = times.getValue(PrayerTimeName.MIDNIGHT)

            assertTrue("fajr < sunrise on $date", fajr < sunrise)
            assertTrue("sunrise < dhuhr on $date", sunrise < dhuhr)
            assertTrue("dhuhr < sunset on $date", dhuhr < sunset)
            assertTrue("sunset < maghrib on $date", sunset < maghrib)
            assertTrue("maghrib < midnight on $date", maghrib < midnight)
            assertTrue("midnight < 24:00 on $date", midnight < 24 * 60)
        }
    }

    @Test
    fun `summer and winter dates produce different calculated times`() {
        val winter = calculator.calculate(winterDate, yazd)
        val summer = calculator.calculate(summerDate, yazd)

        assertNotEquals(winter, summer)
        // Summer sunrise is earlier and sunset is later than in winter.
        val winterTimes = winter.associate { it.name to it.time.toMinutesOfDay() }
        val summerTimes = summer.associate { it.name to it.time.toMinutesOfDay() }
        assertTrue(summerTimes.getValue(PrayerTimeName.SUNRISE) < winterTimes.getValue(PrayerTimeName.SUNRISE))
        assertTrue(summerTimes.getValue(PrayerTimeName.SUNSET) > winterTimes.getValue(PrayerTimeName.SUNSET))
    }

    @Test
    fun `same date and city always computes identical deterministic times`() {
        val first = calculator.calculate(winterDate, yazd)
        val second = calculator.calculate(winterDate, yazd)
        assertEquals(first, second)
    }

    @Test
    fun `city timezone offset is applied to calculated clock times`() {
        val tehran = calculator.calculate(winterDate, yazd).first { it.name == PrayerTimeName.DHUHR }.time
        val utcCity = yazd.copy(timeZoneId = "UTC")
        val utc = calculator.calculate(winterDate, utcCity).first { it.name == PrayerTimeName.DHUHR }.time

        val diff = Math.floorMod(
            tehran.toMinutesOfDay() - utc.toMinutesOfDay(),
            24 * 60
        )
        // Asia/Tehran is UTC+03:30 (210 minutes) in December.
        assertEquals(210, diff)
    }

    @Test
    fun `daylight saving time offset of the city timezone is honored`() {
        // Same coordinates/date, but New York observes DST (UTC-4) in July while
        // Bogota stays at UTC-5. Local clock noon should differ by one hour.
        val julyDate = ShamsiDate(1405, 4, 10) // 2026-07-01
        val baseCity = PrayerCity(
            id = "same-place",
            name = "مکان آزمایشی",
            latitude = 40.7128,
            longitude = -74.0060,
            timeZoneId = "America/New_York"
        )
        val newYorkNoon = calculator.calculate(julyDate, baseCity)
            .first { it.name == PrayerTimeName.DHUHR }.time
        val bogotaNoon = calculator.calculate(
            julyDate,
            baseCity.copy(timeZoneId = "America/Bogota")
        ).first { it.name == PrayerTimeName.DHUHR }.time

        val diff = Math.floorMod(
            newYorkNoon.toMinutesOfDay() - bogotaNoon.toMinutesOfDay(),
            24 * 60
        )
        assertEquals(60, diff)
    }

    private fun assertTimeBetween(time: TimeOfDay, minMinutes: Int, maxMinutes: Int) {
        val minutes = time.toMinutesOfDay()
        assertTrue(
            "Expected $time between $minMinutes and $maxMinutes minutes",
            minutes in minMinutes..maxMinutes
        )
    }
}
