package com.example.shamsicalendar.data.reminder

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.shamsicalendar.domain.model.ShamsiDate
import com.example.shamsicalendar.domain.model.TimeOfDay

enum class RepeatType {
    NONE, DATE, WEEK, TIME
}

enum class RepeatUnit(val label: String, val repeatType: RepeatType) {
    DAY("روز", RepeatType.DATE),
    MONTH("ماه", RepeatType.DATE),
    YEAR("سال", RepeatType.DATE),
    WEEK("هفته", RepeatType.WEEK),
    HOUR("ساعت", RepeatType.TIME),
    MINUTE("دقیقه", RepeatType.TIME)
}

enum class NotificationMethod(val label: String) {
    NOTIFICATION("اعلان در زمان مقرر")
}

enum class RemindBefore(val minutes: Int, val label: String) {
    AT_TIME(0, "همان لحظه"),
    FIVE_MINUTES(5, "۵ دقیقه قبل"),
    TEN_MINUTES(10, "۱۰ دقیقه قبل"),
    FIFTEEN_MINUTES(15, "۱۵ دقیقه قبل"),
    THIRTY_MINUTES(30, "۳۰ دقیقه قبل"),
    ONE_HOUR(60, "۱ ساعت قبل"),
    ONE_DAY(1440, "۱ روز قبل");

    companion object {
        fun fromMinutes(minutes: Int): RemindBefore =
            entries.firstOrNull { it.minutes == minutes } ?: AT_TIME
    }
}

@Entity(tableName = "reminders")
data class Reminder(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val description: String = "",
    val date: ShamsiDate,
    val time: TimeOfDay,
    val repeatType: RepeatType = RepeatType.NONE,
    val repeatInterval: Int? = null,
    val repeatUnit: RepeatUnit? = null,
    val selectedWeekDays: List<Int> = emptyList(),
    val endDate: ShamsiDate? = null,
    val endTime: TimeOfDay? = null,
    val notificationMethod: NotificationMethod = NotificationMethod.NOTIFICATION,
    val remindBefore: Int = 0,
    val isEnabled: Boolean = true,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)
