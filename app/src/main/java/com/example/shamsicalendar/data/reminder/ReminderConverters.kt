package com.example.shamsicalendar.data.reminder

import androidx.room.TypeConverter
import com.example.shamsicalendar.domain.model.ShamsiDate
import com.example.shamsicalendar.domain.model.TimeOfDay

class ReminderConverters {

    @TypeConverter
    fun fromShamsiDate(value: ShamsiDate?): String? = value?.key()

    @TypeConverter
    fun toShamsiDate(value: String?): ShamsiDate? {
        if (value.isNullOrBlank()) return null
        val parts = value.split("-")
        return ShamsiDate(parts[0].toInt(), parts[1].toInt(), parts[2].toInt())
    }

    @TypeConverter
    fun fromTimeOfDay(value: TimeOfDay?): String? =
        value?.let { "%02d:%02d".format(it.hour, it.minute) }

    @TypeConverter
    fun toTimeOfDay(value: String?): TimeOfDay? {
        if (value.isNullOrBlank()) return null
        val parts = value.split(":")
        return TimeOfDay(parts[0].toInt(), parts[1].toInt())
    }

    @TypeConverter
    fun fromWeekDays(value: List<Int>): String = value.sorted().joinToString(",")

    @TypeConverter
    fun toWeekDays(value: String): List<Int> {
        if (value.isBlank()) return emptyList()
        return value.split(",").mapNotNull { it.trim().toIntOrNull() }.filter { it in 0..6 }
    }

    @TypeConverter
    fun fromRepeatType(value: RepeatType): String = value.name

    @TypeConverter
    fun toRepeatType(value: String?): RepeatType {
        return when (value) {
            "NONE" -> RepeatType.NONE
            "DATE", "DAILY", "MONTHLY", "YEARLY" -> RepeatType.DATE
            "WEEK", "WEEKLY" -> RepeatType.WEEK
            "TIME", "HOURLY", "MINUTE" -> RepeatType.TIME
            else -> RepeatType.NONE
        }
    }

    @TypeConverter
    fun fromRepeatUnit(value: RepeatUnit?): String? = value?.name

    @TypeConverter
    fun toRepeatUnit(value: String?): RepeatUnit? {
        if (value.isNullOrBlank()) return null
        return RepeatUnit.entries.firstOrNull { it.name == value }
            ?: when (value) {
                "DAILY" -> RepeatUnit.DAY
                "MONTHLY" -> RepeatUnit.MONTH
                "YEARLY" -> RepeatUnit.YEAR
                "WEEKLY" -> RepeatUnit.WEEK
                "HOURLY" -> RepeatUnit.HOUR
                else -> null
            }
    }

    @TypeConverter
    fun fromNotificationMethod(value: NotificationMethod): String = value.name

    @TypeConverter
    fun toNotificationMethod(value: String): NotificationMethod =
        NotificationMethod.entries.firstOrNull { it.name == value } ?: NotificationMethod.NOTIFICATION
}
