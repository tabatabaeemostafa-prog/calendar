package com.example.shamsicalendar

import androidx.compose.ui.graphics.Color
import com.example.shamsicalendar.data.calendar.SharedPreferencesDayDetailsPreferences
import com.example.shamsicalendar.data.prayer.SharedPreferencesPrayerTimesPreferences
import com.example.shamsicalendar.ui.calendar.components.DayDetailsAccessibility
import com.example.shamsicalendar.ui.theme.DarkColors
import com.example.shamsicalendar.ui.theme.LightColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class DayDetailsUiContractTest {

    @Test
    fun `day details accordion accessibility labels match collapsed and expanded states`() {
        assertEquals(
            "اطلاعات روز انتخاب‌شده، بسته، برای بازکردن لمس کنید",
            DayDetailsAccessibility.accordionLabel("اطلاعات روز انتخاب‌شده", isExpanded = false)
        )
        assertEquals(
            "اطلاعات روز انتخاب‌شده، باز، برای بستن لمس کنید",
            DayDetailsAccessibility.accordionLabel("اطلاعات روز انتخاب‌شده", isExpanded = true)
        )
        assertEquals("باز", DayDetailsAccessibility.STATE_OPEN)
        assertEquals("بسته", DayDetailsAccessibility.STATE_CLOSED)
    }

    @Test
    fun `day details storage is separate with expanded as first launch default`() {
        assertTrue(SharedPreferencesDayDetailsPreferences.DEFAULT_IS_EXPANDED)
        assertNotEquals(
            SharedPreferencesPrayerTimesPreferences.PREFERENCES_NAME,
            SharedPreferencesDayDetailsPreferences.PREFERENCES_NAME
        )
        assertNotEquals(
            SharedPreferencesPrayerTimesPreferences.KEY_IS_EXPANDED,
            SharedPreferencesDayDetailsPreferences.KEY_IS_EXPANDED
        )

        val preferencesSource = readMainSource("data/calendar/DayDetailsPreferences.kt")
        assertTrue(preferencesSource.contains("DEFAULT_IS_EXPANDED = true"))
        assertTrue(preferencesSource.contains("getBoolean(KEY_IS_EXPANDED, DEFAULT_IS_EXPANDED)"))
        assertTrue(preferencesSource.contains(".commit()"))
        assertFalse(preferencesSource.contains("isPrayerTimesExpanded"))
        assertFalse(preferencesSource.contains("prayer_times_preferences"))
    }

    @Test
    fun `day details card stays between calendar and prayer card with position unchanged`() {
        val calendarScreen = readMainSource("ui/calendar/CalendarScreen.kt")

        val calendarGridIndex = calendarScreen.indexOf("CalendarGrid(")
        val dayDetailsIndex = calendarScreen.indexOf("DayDetailsCard(")
        val prayerCardIndex = calendarScreen.indexOf("PrayerTimesCard(")
        val addReminderIndex = calendarScreen.indexOf("GradientButton(")
        val reminderListIndex = calendarScreen.indexOf("ReminderListCard(")

        assertTrue(calendarGridIndex >= 0)
        assertTrue(dayDetailsIndex > calendarGridIndex)
        assertTrue(prayerCardIndex > dayDetailsIndex)
        assertTrue(addReminderIndex > prayerCardIndex)
        assertTrue(reminderListIndex > addReminderIndex)
    }

    @Test
    fun `calendar screen wires independent day details view model into card`() {
        val calendarScreen = readMainSource("ui/calendar/CalendarScreen.kt")

        assertTrue(calendarScreen.contains("dayDetailsViewModel: DayDetailsViewModel"))
        assertTrue(calendarScreen.contains("dayDetailsViewModel.isExpanded.collectAsStateWithLifecycle()"))
        assertTrue(calendarScreen.contains("isExpanded = isDayDetailsExpanded"))
        assertTrue(calendarScreen.contains("onToggleExpanded = dayDetailsViewModel::toggleExpanded"))
        // Date/month sync only targets prayer times; day details state is date-independent.
        assertFalse(calendarScreen.contains("dayDetailsViewModel.onDateSelected"))
        assertFalse(calendarScreen.contains("dayDetailsViewModel.setExpanded"))
        assertFalse(calendarScreen.contains("dayDetailsViewModel.toggleExpanded()"))
    }

    @Test
    fun `main activity wires the independent day details view model`() {
        val activity = readMainSource("MainActivity.kt")
        assertTrue(activity.contains("DayDetailsViewModel"))
        assertTrue(activity.contains("DayDetailsViewModel.Factory(applicationContext)"))
        assertTrue(activity.contains("dayDetailsViewModel = dayDetailsViewModel"))
    }

    @Test
    fun `day details view model has no date or month dependency`() {
        val viewModelSource = readMainSource("ui/calendar/DayDetailsViewModel.kt")
        val preferencesSource = readMainSource("data/calendar/DayDetailsPreferences.kt")

        assertFalse(viewModelSource.contains("ShamsiDate"))
        assertFalse(viewModelSource.contains("onDateSelected"))
        assertFalse(viewModelSource.contains("selectedMonth"))
        assertFalse(viewModelSource.contains("CalendarViewModel"))
        assertFalse(viewModelSource.contains("PrayerTimes"))
        assertFalse(preferencesSource.contains("ShamsiDate"))
    }

    @Test
    fun `day details accordion has rtl header order title icon arrow and smooth animation`() {
        val card = readMainSource("ui/calendar/components/DayDetailsCard.kt")
        val accordion = readMainSource("ui/calendar/components/DayDetailsAccordion.kt")

        val iconIndex = card.indexOf("DayDetailsIconCircle(")
        val titleIndex = card.indexOf("text = title")
        val arrowIndex = card.indexOf("DayDetailsArrow(")
        assertTrue("Header should contain an icon", iconIndex >= 0)
        assertTrue("Header should contain the title", titleIndex >= 0)
        assertTrue("Header should contain an arrow", arrowIndex >= 0)
        assertTrue("In RTL the icon should come before the title, arrow on the left", iconIndex < titleIndex && titleIndex < arrowIndex)

        assertTrue(card.contains("Icons.Filled.Event"))
        assertTrue(accordion.contains("AnimatedVisibility"))
        assertTrue(accordion.contains("expandVertically"))
        assertTrue(accordion.contains("shrinkVertically"))
        assertTrue(accordion.contains("fadeIn"))
        assertTrue(accordion.contains("fadeOut"))
        assertTrue(accordion.contains("animateFloatAsState"))
        assertTrue(accordion.contains("Icons.Filled.KeyboardArrowDown"))
        assertTrue(accordion.contains("Role.Button"))
        assertTrue(accordion.contains("stateDescription"))
        assertTrue(accordion.contains("onClick = onToggle"))
    }

    @Test
    fun `day details card uses theme colors and no hardcoded white or network`() {
        val files = listOf(
            "ui/calendar/components/DayDetailsCard.kt",
            "ui/calendar/components/DayDetailsAccordion.kt"
        )
        for (relative in files) {
            val source = readMainSource(relative)
            assertTrue("$relative should use MaterialTheme.colorScheme", source.contains("MaterialTheme.colorScheme"))
            assertFalse("$relative must not hardcode Color.White", source.contains("Color.White"))
            assertFalse("$relative must not use network APIs", source.contains("http://") || source.contains("https://"))
        }
    }

    @Test
    fun `dark and light theme keep readable contrast for day details card`() {
        val schemes = listOf("dark" to DarkColors, "light" to LightColors)
        for ((name, scheme) in schemes) {
            assertTrue(
                "$name onSurface on surface contrast should be >= 4.5",
                contrast(scheme.onSurface, scheme.surface) >= 4.5
            )
            assertTrue(
                "$name onSurfaceVariant on surface contrast should be >= 4.5",
                contrast(scheme.onSurfaceVariant, scheme.surface) >= 4.5
            )
            assertTrue(
                "$name primary on surface contrast should be >= 4.5",
                contrast(scheme.primary, scheme.surface) >= 4.5
            )
            assertTrue(
                "$name error on surface contrast should be >= 4.5",
                contrast(scheme.error, scheme.surface) >= 4.5
            )
        }
    }

    private fun readMainSource(relativePath: String): String {
        val prefix = "src/main/java/com/example/shamsicalendar/"
        val candidates = listOf(
            File(prefix + relativePath),
            File("app/$prefix$relativePath"),
            File("../$prefix$relativePath"),
            File("../app/$prefix$relativePath")
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("Could not locate source file $relativePath in ${candidates.map { it.absolutePath }}")
        return file.readText()
    }

    private fun contrast(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        val lighter = max(la, lb)
        val darker = min(la, lb)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun luminance(color: Color): Double {
        fun linear(channel: Float): Double {
            val c = channel.toDouble()
            return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * linear(color.red) + 0.7152 * linear(color.green) + 0.0722 * linear(color.blue)
    }
}
