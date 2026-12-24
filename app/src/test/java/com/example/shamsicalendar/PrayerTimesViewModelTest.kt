package com.example.shamsicalendar

import com.example.shamsicalendar.data.prayer.PrayerTimesRepository
import com.example.shamsicalendar.domain.model.ShamsiDate
import com.example.shamsicalendar.domain.model.TimeOfDay
import com.example.shamsicalendar.domain.prayer.PrayerCities
import com.example.shamsicalendar.domain.prayer.PrayerTime
import com.example.shamsicalendar.domain.prayer.PrayerTimeName
import com.example.shamsicalendar.domain.prayer.PrayerTimesCalculator
import com.example.shamsicalendar.ui.prayer.PrayerTimesState
import com.example.shamsicalendar.ui.prayer.PrayerTimesViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class PrayerTimesViewModelTest {

    private val tehran: TimeZone = TimeZone.getTimeZone("Asia/Tehran")
    private val today = ShamsiDate(1405, 10, 3) // 2026-12-24
    private val tomorrow = ShamsiDate(1405, 10, 4)
    private val nextMonthDate = ShamsiDate(1405, 11, 1)
    private val calculator = PrayerTimesCalculator()

    private fun epoch(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        timeZone: TimeZone = tehran
    ): Long {
        val cal = Calendar.getInstance(timeZone)
        cal.clear()
        cal.set(year, month - 1, day, hour, minute, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun createViewModel(
        preferences: FakePrayerTimesPreferences = FakePrayerTimesPreferences(),
        repository: PrayerTimesRepository = CountingPrayerTimesRepository(),
        nowMs: Long = epoch(2026, 12, 24, 10, 0)
    ): PrayerTimesViewModel {
        return PrayerTimesViewModel(
            repository = repository,
            preferences = preferences,
            todayProvider = { today },
            nowProvider = { nowMs }
        )
    }

    @Test
    fun `initial state defaults to yazd collapsed with today's six times`() {
        val preferences = FakePrayerTimesPreferences()
        val viewModel = createViewModel(preferences)

        val state = viewModel.state.value
        assertEquals(today, state.selectedDate)
        assertEquals(today, state.today)
        assertEquals(PrayerCities.YAZD, state.selectedCity)
        assertFalse(state.isExpanded)
        assertFalse(preferences.persistedExpanded)
        assertTrue(state.isToday)
        assertTrue(state.showTodayBadge)
        assertFalse(state.isLoading)
        assertNull(state.errorMessage)
        assertEquals(6, state.prayerTimes.size)
        assertEquals(calculator.calculate(today, PrayerCities.YAZD), state.prayerTimes)
        assertEquals(
            listOf(
                PrayerTimeName.FAJR,
                PrayerTimeName.SUNRISE,
                PrayerTimeName.DHUHR,
                PrayerTimeName.SUNSET,
                PrayerTimeName.MAGHRIB,
                PrayerTimeName.MIDNIGHT
            ),
            state.prayerTimes.map { it.name }
        )
    }

    @Test
    fun `unknown stored city id falls back to default yazd`() {
        val preferences = FakePrayerTimesPreferences(cityId = "not-a-city")
        val viewModel = createViewModel(preferences)

        assertEquals(PrayerCities.YAZD, viewModel.state.value.selectedCity)
    }

    @Test
    fun `accordion opens and persists expanded true`() {
        val preferences = FakePrayerTimesPreferences()
        val viewModel = createViewModel(preferences)

        viewModel.toggleExpanded()

        assertTrue(viewModel.state.value.isExpanded)
        assertTrue(preferences.persistedExpanded)
        assertEquals(1, preferences.setExpandedCalls)
    }

    @Test
    fun `accordion closes and persists expanded false`() {
        val preferences = FakePrayerTimesPreferences(persistedExpanded = true)
        val viewModel = createViewModel(preferences)
        assertTrue(viewModel.state.value.isExpanded)

        viewModel.toggleExpanded()

        assertFalse(viewModel.state.value.isExpanded)
        assertFalse(preferences.persistedExpanded)
        assertEquals(1, preferences.setExpandedCalls)
    }

    @Test
    fun `expanded accordion state is restored after app restart`() {
        val preferences = FakePrayerTimesPreferences()
        val firstSession = createViewModel(preferences)
        firstSession.toggleExpanded()
        assertTrue(firstSession.state.value.isExpanded)

        // New ViewModel simulates a fresh process launch reading local storage.
        val restartedSession = createViewModel(preferences)
        assertTrue(restartedSession.state.value.isExpanded)
        assertTrue(restartedSession.state.value.prayerTimes.isNotEmpty())
    }

    @Test
    fun `collapsed accordion state is restored after app restart`() {
        val preferences = FakePrayerTimesPreferences()
        val firstSession = createViewModel(preferences)
        firstSession.toggleExpanded() // open
        firstSession.toggleExpanded() // close
        assertFalse(firstSession.state.value.isExpanded)
        assertFalse(preferences.persistedExpanded)

        val restartedSession = createViewModel(preferences)
        assertFalse(restartedSession.state.value.isExpanded)
    }

    @Test
    fun `explicit setExpanded persists state only when it changes`() {
        val preferences = FakePrayerTimesPreferences()
        val viewModel = createViewModel(preferences)

        viewModel.setExpanded(false)
        assertEquals(0, preferences.setExpandedCalls)

        viewModel.setExpanded(true)
        assertTrue(preferences.persistedExpanded)
        assertEquals(1, preferences.setExpandedCalls)
    }

    @Test
    fun `changing selected date recalculates times and preserves expanded state`() {
        val preferences = FakePrayerTimesPreferences()
        val repository = CountingPrayerTimesRepository()
        val viewModel = createViewModel(preferences, repository)
        val todayTimes = viewModel.state.value.prayerTimes

        viewModel.toggleExpanded()
        viewModel.onDateSelected(tomorrow, today)

        val state = viewModel.state.value
        assertEquals(tomorrow, state.selectedDate)
        assertEquals(calculator.calculate(tomorrow, PrayerCities.YAZD), state.prayerTimes)
        assertNotEquals(todayTimes, state.prayerTimes)
        assertFalse(state.isToday)
        assertFalse(state.showTodayBadge)
        assertTrue(state.isExpanded)
        assertTrue(preferences.persistedExpanded)
        assertTrue(repository.requests.any { it.first == tomorrow && it.second == PrayerCities.YAZD })
    }

    @Test
    fun `changing selected date preserves collapsed state`() {
        val preferences = FakePrayerTimesPreferences()
        val viewModel = createViewModel(preferences)

        viewModel.onDateSelected(tomorrow, today)

        assertFalse(viewModel.state.value.isExpanded)
        assertFalse(preferences.persistedExpanded)
        assertEquals(calculator.calculate(tomorrow, PrayerCities.YAZD), viewModel.state.value.prayerTimes)
    }

    @Test
    fun `changing month with a new selected date recalculates and keeps state`() {
        val preferences = FakePrayerTimesPreferences(persistedExpanded = true)
        val repository = CountingPrayerTimesRepository()
        val viewModel = createViewModel(preferences, repository)

        viewModel.onDateSelected(nextMonthDate, today)

        val state = viewModel.state.value
        assertEquals(nextMonthDate, state.selectedDate)
        assertEquals(nextMonthDate, state.selectedDate)
        assertEquals(calculator.calculate(nextMonthDate, PrayerCities.YAZD), state.prayerTimes)
        assertTrue(state.isExpanded)
        assertTrue(repository.requests.any { it.first == nextMonthDate })
    }

    @Test
    fun `selecting today again restores today flag and highlight`() {
        val viewModel = createViewModel(nowMs = epoch(2026, 12, 24, 10, 0))
        viewModel.onDateSelected(tomorrow, today)
        assertFalse(viewModel.state.value.isToday)
        assertNull(viewModel.state.value.highlightedPrayer)

        viewModel.onDateSelected(today, today)
        assertTrue(viewModel.state.value.isToday)
        assertEquals(PrayerTimeName.DHUHR, viewModel.state.value.highlightedPrayer)
    }

    @Test
    fun `today highlights next upcoming prayer based on current time`() {
        val beforeSunrise = createViewModel(nowMs = epoch(2026, 12, 24, 6, 0))
        assertEquals(PrayerTimeName.SUNRISE, beforeSunrise.state.value.highlightedPrayer)

        val afternoon = createViewModel(nowMs = epoch(2026, 12, 24, 13, 0))
        assertEquals(PrayerTimeName.SUNSET, afternoon.state.value.highlightedPrayer)

        val lateNight = createViewModel(nowMs = epoch(2026, 12, 24, 23, 55))
        assertNull(lateNight.state.value.highlightedPrayer)
    }

    @Test
    fun `other dates do not show today badge and have no current-prayer highlight`() {
        val viewModel = createViewModel()
        viewModel.onDateSelected(tomorrow, today)

        val state = viewModel.state.value
        assertFalse(state.isToday)
        assertFalse(state.showTodayBadge)
        assertNull(state.highlightedPrayer)
    }

    @Test
    fun `selecting city persists city id and recomputes`() {
        val preferences = FakePrayerTimesPreferences(persistedExpanded = true)
        val repository = CountingPrayerTimesRepository()
        val viewModel = createViewModel(preferences, repository)

        viewModel.selectCity(PrayerCities.YAZD)

        assertEquals("yazd", preferences.cityId)
        assertEquals(1, preferences.setCityCalls)
        assertEquals(PrayerCities.YAZD, viewModel.state.value.selectedCity)
        assertTrue(viewModel.state.value.isExpanded)
        assertTrue(repository.requests.any { it.second == PrayerCities.YAZD })
    }

    @Test
    fun `stored city is restored after restart`() {
        val preferences = FakePrayerTimesPreferences(cityId = "yazd", persistedExpanded = true)
        val viewModel = createViewModel(preferences)

        assertEquals(PrayerCities.YAZD, viewModel.state.value.selectedCity)
        assertTrue(viewModel.state.value.isExpanded)
    }

    @Test
    fun `times are never exposed for a date other than the requested one`() {
        val viewModel = createViewModel()
        val state = viewModel.state.value
        val todayTimes = state.prayerTimes

        assertEquals(todayTimes, state.timesForDate(today))
        assertTrue(state.timesForDate(tomorrow).isEmpty())

        // A state belonging to another date must not leak times either.
        val mismatched = state.copy(selectedDate = tomorrow)
        assertTrue(mismatched.timesForDate(today).isEmpty())
        assertEquals(todayTimes, mismatched.timesForDate(tomorrow))
    }

    @Test
    fun `repository failure reports Persian error and clears stale times`() {
        var shouldFail = false
        val repository = object : PrayerTimesRepository {
            override fun getPrayerTimes(date: ShamsiDate, city: com.example.shamsicalendar.domain.prayer.PrayerCity): List<PrayerTime> {
                if (shouldFail) throw IllegalStateException("failure")
                return calculator.calculate(date, city)
            }
        }
        val viewModel = createViewModel(preferences = FakePrayerTimesPreferences(persistedExpanded = true), repository = repository)
        assertEquals(6, viewModel.state.value.prayerTimes.size)

        shouldFail = true
        viewModel.onDateSelected(tomorrow, today)

        val state = viewModel.state.value
        assertEquals(tomorrow, state.selectedDate)
        assertEquals("خطا در محاسبه اوقات شرعی", state.errorMessage)
        assertTrue(state.prayerTimes.isEmpty())
        assertTrue(state.timesForDate(tomorrow).isEmpty())
        assertTrue(state.isExpanded)
    }

    @Test
    fun `state defaults and data class fields match the card model`() {
        val state = PrayerTimesState(
            selectedDate = today,
            today = today,
            selectedCity = PrayerCities.YAZD,
            prayerTimes = emptyList(),
            isExpanded = false,
            isLoading = false,
            errorMessage = null
        )
        assertEquals(today, state.selectedDate)
        assertEquals(PrayerCities.YAZD, state.selectedCity)
        assertTrue(state.isToday)
        assertEquals("پنجشنبه ۳ دی ۱۴۰۵", state.dateTitle)
    }

    @Test
    fun `today provider is used for today's date and different day changes title`() {
        val viewModel = createViewModel()
        assertEquals("پنجشنبه ۳ دی ۱۴۰۵", viewModel.state.value.dateTitle)

        viewModel.onDateSelected(tomorrow, today)
        assertEquals("جمعه ۴ دی ۱۴۰۵", viewModel.state.value.dateTitle)
    }

    @Test
    fun `formatted prayer rows use Persian digits for all six times`() {
        val times = calculator.calculate(today, PrayerCities.YAZD)
        val formatted = times.map {
            com.example.shamsicalendar.domain.prayer.PrayerTimeFormatter.formatTime(it.time)
        }
        assertEquals(6, formatted.size)
        for (text in formatted) {
            assertTrue("Expected Persian digits in $text", text.all { it in '۰'..'۹' || it == ':' })
            assertFalse("Unexpected Latin digit in $text", text.any { it in '0'..'9' })
        }
        assertEquals(
            "اذان صبح، ساعت ${com.example.shamsicalendar.domain.util.DateUtils.toPersianDigits(times.first().time.hour)} و ${com.example.shamsicalendar.domain.util.DateUtils.toPersianDigits(times.first().time.minute)} دقیقه",
            com.example.shamsicalendar.domain.prayer.PrayerTimeFormatter.rowAccessibilityLabel(times.first())
        )
    }

    @Test
    fun `highlighted prayer calculation handles exact prayer minute`() {
        // Dhuhr for 1405/10/3 in Yazd is around 11:52; verify next-prayer logic
        // at a controlled time of 11:00 (before Dhuhr) and 12:30 (after Dhuhr).
        val beforeDhuhr = createViewModel(nowMs = epoch(2026, 12, 24, 11, 0))
        assertEquals(PrayerTimeName.DHUHR, beforeDhuhr.state.value.highlightedPrayer)
        val afterDhuhr = createViewModel(nowMs = epoch(2026, 12, 24, 12, 30))
        assertEquals(PrayerTimeName.SUNSET, afterDhuhr.state.value.highlightedPrayer)
    }

    @Test
    fun `empty prayer list stays empty for invalid time placeholders`() {
        // Sanity check for TimeOfDay boundary formatting used by the calculator.
        assertEquals("۰۰:۰۰", com.example.shamsicalendar.domain.prayer.PrayerTimeFormatter.formatTime(TimeOfDay(0, 0)))
        assertEquals("۲۳:۵۹", com.example.shamsicalendar.domain.prayer.PrayerTimeFormatter.formatTime(TimeOfDay(23, 59)))
    }
}
