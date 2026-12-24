package com.example.shamsicalendar.domain.prayer

import com.example.shamsicalendar.domain.model.TimeOfDay
import com.example.shamsicalendar.domain.util.DateUtils

/**
 * The six daily times displayed in the prayer-times card, in display order.
 */
enum class PrayerTimeName(val title: String) {
    FAJR("اذان صبح"),
    SUNRISE("طلوع آفتاب"),
    DHUHR("اذان ظهر"),
    SUNSET("غروب آفتاب"),
    MAGHRIB("اذان مغرب"),
    MIDNIGHT("نیمه‌شب شرعی")
}

data class PrayerTime(
    val name: PrayerTimeName,
    val time: TimeOfDay
)

/**
 * Formats prayer times with Persian digits and builds accessible labels for
 * the accordion and each prayer row.
 */
object PrayerTimeFormatter {

    fun formatTime(time: TimeOfDay): String = time.formatFa()

    fun rowAccessibilityLabel(prayer: PrayerTime): String {
        val hourText = DateUtils.toPersianDigits(prayer.time.hour)
        val minuteText = DateUtils.toPersianDigits(prayer.time.minute)
        return "${prayer.name.title}، ساعت $hourText و $minuteText دقیقه"
    }

    fun accordionAccessibilityLabel(isExpanded: Boolean): String {
        return if (isExpanded) {
            "اوقات شرعی، باز، برای بستن لمس کنید"
        } else {
            "اوقات شرعی، بسته، برای بازکردن لمس کنید"
        }
    }
}
