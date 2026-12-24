package com.example.shamsicalendar.domain.reminder

import com.example.shamsicalendar.data.reminder.NotificationMethod
import com.example.shamsicalendar.data.reminder.RemindBefore
import com.example.shamsicalendar.data.reminder.RepeatUnit
import com.example.shamsicalendar.domain.model.ShamsiDate
import com.example.shamsicalendar.domain.model.TimeOfDay
import com.example.shamsicalendar.domain.util.DateUtils

enum class RepeatTab(val title: String) {
    NONE("بدون تکرار"),
    DATE("تاریخ"),
    WEEK("هفته"),
    TIME("ساعت")
}

enum class TimePickerTarget {
    START, END
}

enum class DateRepeatOption(val label: String, val unit: RepeatUnit) {
    DAILY("هر روز", RepeatUnit.DAY),
    MONTHLY("هر ماه", RepeatUnit.MONTH),
    YEARLY("هر سال", RepeatUnit.YEAR)
}

/**
 * Temporary state of the repeat bottom sheet. Nothing is persisted to the form
 * until the user confirms.
 */
data class RepeatDraft(
    val tab: RepeatTab = RepeatTab.NONE,
    val dateOption: DateRepeatOption = DateRepeatOption.DAILY,
    val selectedWeekDays: Set<Int> = emptySet(),
    val timeUnit: RepeatUnit = RepeatUnit.HOUR,
    val hourInterval: Int = 1,
    val minuteInterval: Int = 1,
    val endDate: ShamsiDate? = null,
    val endTime: TimeOfDay? = null,
    val errorMessage: String? = null,
    val weekDaysError: String? = null,
    val endDateError: String? = null,
    val endTimeError: String? = null
) {
    val isNoRepeat: Boolean
        get() = tab == RepeatTab.NONE

    val activeUnit: RepeatUnit?
        get() = when (tab) {
            RepeatTab.NONE -> null
            RepeatTab.DATE -> dateOption.unit
            RepeatTab.WEEK -> RepeatUnit.WEEK
            RepeatTab.TIME -> timeUnit
        }

    val activeInterval: Int
        get() = when (tab) {
            RepeatTab.NONE -> 0
            RepeatTab.TIME -> if (timeUnit == RepeatUnit.HOUR) hourInterval else minuteInterval
            else -> 1
        }

    companion object {
        val hourOptions = listOf(1, 2, 3, 4, 6, 8, 12)
        val minuteOptions = listOf(1, 5, 10, 15, 30, 45)
    }
}

data class ReminderFormState(
    val reminderId: Long? = null,
    val today: ShamsiDate,
    val title: String = "",
    val description: String = "",
    val date: ShamsiDate = today,
    val time: TimeOfDay? = null,
    val repeatUnit: RepeatUnit? = null,
    val repeatInterval: Int? = null,
    val selectedWeekDays: List<Int> = emptyList(),
    val endDate: ShamsiDate? = null,
    val endTime: TimeOfDay? = null,
    val notificationMethod: NotificationMethod = NotificationMethod.ALARM,
    val remindBefore: RemindBefore = RemindBefore.AT_TIME,
    val titleError: String? = null,
    val timeError: String? = null,
    val repeatError: String? = null,
    val notificationMethodError: String? = null,
    val permissionError: String? = null,
    val isSaving: Boolean = false,
    val saveSuccess: Boolean = false,
    val showTimePicker: Boolean = false,
    val timePickerTarget: TimePickerTarget = TimePickerTarget.START,
    val pickerHour: Int = 9,
    val pickerMinute: Int = 0,
    val timePickerError: String? = null,
    val showDatePicker: Boolean = false,
    val datePickerYear: Int = date.year,
    val datePickerMonth: Int = date.month,
    val showRepeatSheet: Boolean = false,
    val repeatDraft: RepeatDraft? = null
) {
    val hasRepeat: Boolean
        get() = repeatUnit != null

    val repeatSummary: String
        get() = RepeatSummaryFormatter.format(
            repeatUnit = repeatUnit,
            repeatInterval = repeatInterval,
            selectedWeekDays = selectedWeekDays,
            endDate = endDate,
            endTime = endTime
        )

    val dateText: String
        get() = DateUtils.fullShamsiDateText(date)

    val timeText: String
        get() = time?.formatFa() ?: "انتخاب ساعت"

    val endTimeText: String
        get() = endTime?.formatFa() ?: "انتخاب ساعت"
}
