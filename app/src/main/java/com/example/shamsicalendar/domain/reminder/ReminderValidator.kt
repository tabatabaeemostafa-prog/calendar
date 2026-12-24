package com.example.shamsicalendar.domain.reminder

import com.example.shamsicalendar.data.reminder.NotificationMethod
import com.example.shamsicalendar.data.reminder.RepeatUnit
import com.example.shamsicalendar.domain.model.ShamsiDate
import com.example.shamsicalendar.domain.model.TimeOfDay

data class FormValidationResult(
    val titleError: String? = null,
    val timeError: String? = null,
    val repeatError: String? = null,
    val notificationMethodError: String? = null
) {
    val hasErrors: Boolean
        get() = titleError != null || timeError != null || repeatError != null ||
            notificationMethodError != null
}

object ReminderValidator {

    const val MAX_TITLE_LENGTH = 100
    const val MAX_DESCRIPTION_LENGTH = 1000

    const val TITLE_REQUIRED = "لطفاً عنوان یادآوری را وارد کنید."
    const val TIME_REQUIRED = "لطفاً ساعت یادآوری را انتخاب کنید."
    const val TIME_INVALID = "لطفاً ساعت و دقیقه معتبر انتخاب کنید."
    const val WEEKDAY_REQUIRED = "لطفاً حداقل یک روز هفته را انتخاب کنید."
    const val END_DATE_BEFORE_START = "تاریخ پایان نباید قبل از تاریخ شروع باشد."
    const val END_TIME_BEFORE_START = "ساعت پایان نباید قبل از ساعت شروع باشد."
    const val INTERVAL_REQUIRED = "لطفاً بازه تکرار را انتخاب کنید."
    const val NOTIFICATION_METHOD_REQUIRED = "لطفاً روش یادآوری را انتخاب کنید."
    const val PERMISSION_REQUIRED = "برای نمایش یادآوری، مجوز اعلان را فعال کنید."

    fun validateForm(state: ReminderFormState): FormValidationResult {
        val titleError = if (state.title.trim().isEmpty()) TITLE_REQUIRED else null
        val timeError = if (state.time == null) TIME_REQUIRED else null
        val methodError = if (state.notificationMethod == NotificationMethod.NONE) {
            NOTIFICATION_METHOD_REQUIRED
        } else {
            null
        }

        val unit = state.repeatUnit
        val repeatError = if (unit == null) {
            null // Repeat configuration is optional (single execution).
        } else {
            val interval = state.repeatInterval
            val time = state.time
            val endDate = state.endDate
            val endTime = state.endTime
            when {
                unit == RepeatUnit.WEEK && state.selectedWeekDays.isEmpty() -> WEEKDAY_REQUIRED
                (unit == RepeatUnit.HOUR || unit == RepeatUnit.MINUTE) && (interval == null || interval <= 0) ->
                    INTERVAL_REQUIRED
                endDate != null && endDate < state.date -> END_DATE_BEFORE_START
                time != null && endDate == state.date && endTime != null && endTime < time ->
                    END_TIME_BEFORE_START
                else -> null
            }
        }

        return FormValidationResult(
            titleError = titleError,
            timeError = timeError,
            repeatError = repeatError,
            notificationMethodError = methodError
        )
    }

    fun validateDraft(draft: RepeatDraft, startDate: ShamsiDate, startTime: TimeOfDay?): RepeatDraft {
        val unit = draft.activeUnit
        if (unit == null) {
            return draft.copy(
                errorMessage = null,
                weekDaysError = null,
                endDateError = null,
                endTimeError = null
            )
        }

        var weekDaysError: String? = null
        var endDateError: String? = null
        var endTimeError: String? = null
        var generalError: String? = null

        if (unit == RepeatUnit.WEEK && draft.selectedWeekDays.isEmpty()) {
            weekDaysError = WEEKDAY_REQUIRED
            generalError = WEEKDAY_REQUIRED
        } else if ((unit == RepeatUnit.HOUR || unit == RepeatUnit.MINUTE) && draft.activeInterval <= 0) {
            generalError = INTERVAL_REQUIRED
        }

        val endDate = draft.endDate
        if (endDate != null && endDate < startDate) {
            endDateError = END_DATE_BEFORE_START
            if (generalError == null) generalError = END_DATE_BEFORE_START
        } else if (endDate != null && endDate == startDate &&
            draft.endTime != null && startTime != null && draft.endTime < startTime
        ) {
            endTimeError = END_TIME_BEFORE_START
            if (generalError == null) generalError = END_TIME_BEFORE_START
        }

        return draft.copy(
            errorMessage = generalError,
            weekDaysError = weekDaysError,
            endDateError = endDateError,
            endTimeError = endTimeError
        )
    }
}
