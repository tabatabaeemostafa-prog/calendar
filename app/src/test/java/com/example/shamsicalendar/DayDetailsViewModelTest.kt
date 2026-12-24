package com.example.shamsicalendar

import com.example.shamsicalendar.data.prayer.DefaultPrayerTimesRepository
import com.example.shamsicalendar.ui.calendar.DayDetailsViewModel
import com.example.shamsicalendar.ui.prayer.PrayerTimesViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DayDetailsViewModelTest {

    private fun createViewModel(
        preferences: FakeDayDetailsPreferences = FakeDayDetailsPreferences()
    ): DayDetailsViewModel = DayDetailsViewModel(preferences)

    @Test
    fun `first launch defaults to expanded without writing preferences`() {
        val preferences = FakeDayDetailsPreferences()
        val viewModel = createViewModel(preferences)

        assertTrue(viewModel.isExpanded.value)
        assertTrue(preferences.persistedExpanded)
        assertEquals(0, preferences.setExpandedCalls)
    }

    @Test
    fun `tapping header closes card and persists false`() {
        val preferences = FakeDayDetailsPreferences()
        val viewModel = createViewModel(preferences)

        viewModel.toggleExpanded()

        assertFalse(viewModel.isExpanded.value)
        assertFalse(preferences.persistedExpanded)
        assertEquals(1, preferences.setExpandedCalls)
    }

    @Test
    fun `tapping header again reopens card and persists true`() {
        val preferences = FakeDayDetailsPreferences(persistedExpanded = false)
        val viewModel = createViewModel(preferences)
        assertFalse(viewModel.isExpanded.value)

        viewModel.toggleExpanded()

        assertTrue(viewModel.isExpanded.value)
        assertTrue(preferences.persistedExpanded)
        assertEquals(1, preferences.setExpandedCalls)
    }

    @Test
    fun `closed state is restored after app restart`() {
        val preferences = FakeDayDetailsPreferences()
        val firstSession = createViewModel(preferences)
        firstSession.toggleExpanded()
        assertFalse(firstSession.isExpanded.value)
        assertFalse(preferences.persistedExpanded)

        // New ViewModel simulates a fresh process launch reading local storage.
        val restartedSession = createViewModel(preferences)
        assertFalse(restartedSession.isExpanded.value)
    }

    @Test
    fun `open state is restored after app restart`() {
        val preferences = FakeDayDetailsPreferences(persistedExpanded = false)
        val firstSession = createViewModel(preferences)
        firstSession.toggleExpanded()
        assertTrue(firstSession.isExpanded.value)
        assertTrue(preferences.persistedExpanded)

        val restartedSession = createViewModel(preferences)
        assertTrue(restartedSession.isExpanded.value)
    }

    @Test
    fun `setExpanded persists only when state actually changes`() {
        val preferences = FakeDayDetailsPreferences()
        val viewModel = createViewModel(preferences)

        viewModel.setExpanded(true)
        assertEquals(0, preferences.setExpandedCalls)

        viewModel.setExpanded(false)
        assertFalse(viewModel.isExpanded.value)
        assertFalse(preferences.persistedExpanded)
        assertEquals(1, preferences.setExpandedCalls)

        viewModel.setExpanded(false)
        assertEquals(1, preferences.setExpandedCalls)
    }

    @Test
    fun `day details accordion state is independent from prayer times accordion`() {
        val dayDetailsPreferences = FakeDayDetailsPreferences(persistedExpanded = true)
        val prayerPreferences = FakePrayerTimesPreferences(persistedExpanded = false)
        val dayDetailsViewModel = createViewModel(dayDetailsPreferences)
        val prayerTimesViewModel = PrayerTimesViewModel(
            repository = DefaultPrayerTimesRepository(),
            preferences = prayerPreferences
        )

        // Closing day details must not touch the prayer-times accordion.
        dayDetailsViewModel.toggleExpanded()
        assertFalse(dayDetailsViewModel.isExpanded.value)
        assertFalse(prayerTimesViewModel.state.value.isExpanded)
        assertFalse(prayerPreferences.persistedExpanded)
        assertEquals(0, prayerPreferences.setExpandedCalls)
        assertEquals(1, dayDetailsPreferences.setExpandedCalls)

        // Opening prayer times must not touch the day-details accordion.
        prayerTimesViewModel.toggleExpanded()
        assertTrue(prayerTimesViewModel.state.value.isExpanded)
        assertTrue(prayerPreferences.persistedExpanded)
        assertEquals(1, prayerPreferences.setExpandedCalls)
        assertFalse(dayDetailsViewModel.isExpanded.value)
        assertFalse(dayDetailsPreferences.persistedExpanded)
        assertEquals(1, dayDetailsPreferences.setExpandedCalls)
    }
}
