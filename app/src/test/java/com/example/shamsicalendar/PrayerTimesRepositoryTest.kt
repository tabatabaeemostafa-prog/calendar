package com.example.shamsicalendar

import com.example.shamsicalendar.data.prayer.DefaultPrayerTimesRepository
import com.example.shamsicalendar.data.prayer.PrayerTimesCache
import com.example.shamsicalendar.data.prayer.SharedPreferencesPrayerTimesPreferences
import com.example.shamsicalendar.domain.model.ShamsiDate
import com.example.shamsicalendar.domain.model.TimeOfDay
import com.example.shamsicalendar.domain.prayer.PrayerCities
import com.example.shamsicalendar.domain.prayer.PrayerTime
import com.example.shamsicalendar.domain.prayer.PrayerTimeName
import com.example.shamsicalendar.domain.prayer.PrayerTimesCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerTimesRepositoryTest {

    private val yazd = PrayerCities.YAZD
    private val date = ShamsiDate(1405, 10, 3)
    private val otherDate = ShamsiDate(1405, 10, 4)

    @Test
    fun `cache stores retrieves and clears prayer times`() {
        val cache = PrayerTimesCache()
        val key = cache.keyFor(date, yazd)
        val times = listOf(PrayerTime(PrayerTimeName.FAJR, TimeOfDay(5, 12)))

        assertNull(cache.get(key))
        cache.put(key, times)
        assertEquals(times, cache.get(key))
        cache.clear()
        assertNull(cache.get(key))
    }

    @Test
    fun `cache keys are distinct for different dates and cities`() {
        val cache = PrayerTimesCache()
        val key = cache.keyFor(date, yazd)
        val otherDateKey = cache.keyFor(otherDate, yazd)
        val otherCityKey = cache.keyFor(date, yazd.copy(id = "other"))

        assertNotEquals(key, otherDateKey)
        assertNotEquals(key, otherCityKey)
        assertTrue(key.contains("yazd"))
        assertTrue(key.contains(date.key()))
    }

    @Test
    fun `repository uses cached value for the matching city and date`() {
        val cache = PrayerTimesCache()
        val sentinel = listOf(
            PrayerTime(PrayerTimeName.FAJR, TimeOfDay(1, 2)),
            PrayerTime(PrayerTimeName.MIDNIGHT, TimeOfDay(23, 45))
        )
        cache.put(cache.keyFor(date, yazd), sentinel)

        val repository = DefaultPrayerTimesRepository(
            calculator = PrayerTimesCalculator(),
            cache = cache
        )

        assertEquals(sentinel, repository.getPrayerTimes(date, yazd))
        // A different date must not receive the cached data of another date.
        val nextDayTimes = repository.getPrayerTimes(otherDate, yazd)
        assertNotEquals(sentinel, nextDayTimes)
        assertEquals(6, nextDayTimes.size)
    }

    @Test
    fun `repository computes offline times for any selected date without network`() {
        val repository = DefaultPrayerTimesRepository()
        val todayTimes = repository.getPrayerTimes(date, yazd)
        val tomorrowTimes = repository.getPrayerTimes(otherDate, yazd)

        assertEquals(6, todayTimes.size)
        assertEquals(6, tomorrowTimes.size)
        assertEquals(todayTimes, PrayerTimesCalculator().calculate(date, yazd))
        assertEquals(tomorrowTimes, PrayerTimesCalculator().calculate(otherDate, yazd))
        assertNotEquals(todayTimes, tomorrowTimes)
    }

    @Test
    fun `preference keys match the required local storage names`() {
        assertEquals(
            "isPrayerTimesExpanded",
            SharedPreferencesPrayerTimesPreferences.KEY_IS_EXPANDED
        )
        assertEquals(
            "prayer_times_preferences",
            SharedPreferencesPrayerTimesPreferences.PREFERENCES_NAME
        )
        assertEquals(
            "prayerTimesSelectedCity",
            SharedPreferencesPrayerTimesPreferences.KEY_SELECTED_CITY
        )
    }
}
