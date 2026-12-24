package com.example.shamsicalendar

import androidx.compose.ui.graphics.Color
import com.example.shamsicalendar.domain.model.TimeOfDay
import com.example.shamsicalendar.domain.prayer.PrayerTime
import com.example.shamsicalendar.domain.prayer.PrayerTimeFormatter
import com.example.shamsicalendar.domain.prayer.PrayerTimeName
import com.example.shamsicalendar.ui.theme.DarkColors
import com.example.shamsicalendar.ui.theme.LightColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class PrayerTimesUiContractTest {

    @Test
    fun `accordion accessibility labels match required collapsed and expanded texts`() {
        assertEquals(
            "اوقات شرعی، بسته، برای بازکردن لمس کنید",
            PrayerTimeFormatter.accordionAccessibilityLabel(isExpanded = false)
        )
        assertEquals(
            "اوقات شرعی، باز، برای بستن لمس کنید",
            PrayerTimeFormatter.accordionAccessibilityLabel(isExpanded = true)
        )
    }

    @Test
    fun `prayer row accessibility labels include name and Persian time phrase`() {
        val fajr = PrayerTime(PrayerTimeName.FAJR, TimeOfDay(5, 12))
        assertEquals(
            "اذان صبح، ساعت ۵ و ۱۲ دقیقه",
            PrayerTimeFormatter.rowAccessibilityLabel(fajr)
        )

        val midnight = PrayerTime(PrayerTimeName.MIDNIGHT, TimeOfDay(23, 45))
        assertEquals(
            "نیمه‌شب شرعی، ساعت ۲۳ و ۴۵ دقیقه",
            PrayerTimeFormatter.rowAccessibilityLabel(midnight)
        )
    }

    @Test
    fun `time formatting uses Persian digits with leading zero`() {
        assertEquals("۰۵:۱۲", PrayerTimeFormatter.formatTime(TimeOfDay(5, 12)))
        assertEquals("۱۲:۰۸", PrayerTimeFormatter.formatTime(TimeOfDay(12, 8)))
        assertEquals("۱۷:۰۲", PrayerTimeFormatter.formatTime(TimeOfDay(17, 2)))
        assertFalse(PrayerTimeFormatter.formatTime(TimeOfDay(5, 12)).any { it in '0'..'9' })
    }

    @Test
    fun `prayer times card is placed directly after day details card in calendar screen`() {
        val calendarScreen = readMainSource("ui/calendar/CalendarScreen.kt")

        val dayDetailsIndex = calendarScreen.indexOf("DayDetailsCard(")
        val prayerCardIndex = calendarScreen.indexOf("PrayerTimesCard(")
        val addReminderIndex = calendarScreen.indexOf("GradientButton(")

        assertTrue("DayDetailsCard should exist in CalendarScreen", dayDetailsIndex >= 0)
        assertTrue("PrayerTimesCard should exist in CalendarScreen", prayerCardIndex >= 0)
        assertTrue(
            "PrayerTimesCard must be placed after DayDetailsCard (occasions)",
            prayerCardIndex > dayDetailsIndex
        )
        if (addReminderIndex >= 0) {
            assertTrue(
                "PrayerTimesCard must be placed before the add-reminder button",
                prayerCardIndex < addReminderIndex
            )
        }
        assertTrue(
            "CalendarScreen should pass selected calendar date to the prayer card",
            calendarScreen.contains("expectedDate = state.selectedDate")
        )
        assertTrue(
            "CalendarScreen should sync selected date with the prayer ViewModel",
            calendarScreen.contains("prayerTimesViewModel.onDateSelected")
        )
        assertTrue(
            "CalendarScreen should collect prayer card state",
            calendarScreen.contains("prayerTimesViewModel.state.collectAsStateWithLifecycle()")
        )
    }

    @Test
    fun `main activity wires the prayer times view model into calendar screen`() {
        val activity = readMainSource("MainActivity.kt")
        assertTrue(activity.contains("PrayerTimesViewModel"))
        assertTrue(activity.contains("prayerTimesViewModel = prayerTimesViewModel"))
    }

    @Test
    fun `prayer card sources use Material theme colors compatible with dark mode`() {
        val files = listOf(
            "ui/prayer/PrayerTimesCard.kt",
            "ui/prayer/PrayerTimesAccordion.kt",
            "ui/prayer/PrayerTimeRow.kt"
        )
        for (relative in files) {
            val source = readMainSource(relative)
            assertTrue("$relative should use MaterialTheme.colorScheme", source.contains("MaterialTheme.colorScheme"))
            assertFalse("$relative must not hardcode Color.White", source.contains("Color.White"))
            assertFalse("$relative must not use network APIs", source.contains("http://") || source.contains("https://"))
        }
    }

    @Test
    fun `prayer sources contain no online API or network dependency`() {
        val sources = listOf(
            "domain/prayer/PrayerTimesCalculator.kt",
            "domain/prayer/PrayerCity.kt",
            "domain/prayer/PrayerTime.kt",
            "data/prayer/PrayerTimesRepository.kt"
        ).map { readMainSource(it) }

        for (source in sources) {
            assertFalse(source.contains("HttpURLConnection"))
            assertFalse(source.contains("Retrofit"))
            assertFalse(source.contains("OkHttp"))
            assertFalse(source.contains("java.net."))
            assertFalse(source.contains("android.permission.INTERNET"))
        }
    }

    @Test
    fun `dark and light theme text colors keep readable contrast for prayer card`() {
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
            val highlightedBackground = blend(scheme.primary, scheme.surface, 0.10f)
            assertTrue(
                "$name onSurface on highlighted row contrast should be >= 4.5",
                contrast(scheme.onSurface, highlightedBackground) >= 4.5
            )
            assertTrue(
                "$name highlighted time color contrast should be >= 4.5",
                contrast(scheme.primary, highlightedBackground) >= 4.5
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

    private fun blend(foreground: Color, background: Color, alpha: Float): Color {
        return Color(
            red = foreground.red * alpha + background.red * (1f - alpha),
            green = foreground.green * alpha + background.green * (1f - alpha),
            blue = foreground.blue * alpha + background.blue * (1f - alpha),
            alpha = 1f
        )
    }
}
