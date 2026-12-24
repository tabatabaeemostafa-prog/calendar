package com.example.shamsicalendar

import com.example.shamsicalendar.data.reminder.NotificationMethod
import com.example.shamsicalendar.data.reminder.RepeatUnit
import com.example.shamsicalendar.domain.model.ShamsiDate
import com.example.shamsicalendar.domain.model.TimeOfDay
import com.example.shamsicalendar.domain.reminder.ReminderFormState
import com.example.shamsicalendar.domain.reminder.ReminderValidator
import com.example.shamsicalendar.domain.reminder.RepeatDraft
import com.example.shamsicalendar.domain.reminder.RepeatTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderValidatorTest {

    private val startDate = ShamsiDate(1405, 10, 1)
    private val startTime = TimeOfDay(10, 0)

    private fun validState() = ReminderFormState(
        today = startDate,
        title = "دارو",
        description = "توضیح",
        date = startDate,
        time = startTime,
        repeatUnit = RepeatUnit.DAY,
        repeatInterval = 1,
        endDate = ShamsiDate(1405, 10, 10)
    )

    private fun singleState() = ReminderFormState(
        today = startDate,
        title = "دارو",
        description = "توضیح",
        date = startDate,
        time = startTime
    )

    @Test
    fun `missing notification method is rejected`() {
        val result = ReminderValidator.validateForm(
            validState().copy(notificationMethod = NotificationMethod.NONE)
        )
        assertEquals(ReminderValidator.NOTIFICATION_METHOD_REQUIRED, result.notificationMethodError)
        assertTrue(result.hasErrors)
    }

    @Test
    fun `notification and alarm methods are both valid`() {
        val notification = ReminderValidator.validateForm(
            validState().copy(notificationMethod = NotificationMethod.NOTIFICATION)
        )
        assertNull(notification.notificationMethodError)
        assertFalse(notification.hasErrors)

        val alarm = ReminderValidator.validateForm(
            validState().copy(notificationMethod = NotificationMethod.ALARM)
        )
        assertNull(alarm.notificationMethodError)
        assertFalse(alarm.hasErrors)
    }

    @Test
    fun `valid form has no errors`() {
        val result = ReminderValidator.validateForm(validState())
        assertFalse(result.hasErrors)
    }

    @Test
    fun `form without repeat configuration is valid for single execution`() {
        val result = ReminderValidator.validateForm(singleState())
        assertFalse(result.hasErrors)
        assertNull(result.repeatError)
    }

    @Test
    fun `empty title is rejected`() {
        val result = ReminderValidator.validateForm(validState().copy(title = "   "))
        assertEquals(ReminderValidator.TITLE_REQUIRED, result.titleError)
        assertTrue(result.hasErrors)
    }

    @Test
    fun `missing time is rejected`() {
        val result = ReminderValidator.validateForm(validState().copy(time = null))
        assertEquals(ReminderValidator.TIME_REQUIRED, result.timeError)
    }

    @Test
    fun `weekly repeat without a day is rejected`() {
        val result = ReminderValidator.validateForm(
            validState().copy(
                repeatUnit = RepeatUnit.WEEK,
                selectedWeekDays = emptyList()
            )
        )
        assertEquals(ReminderValidator.WEEKDAY_REQUIRED, result.repeatError)
    }

    @Test
    fun `end date before start date is rejected`() {
        val result = ReminderValidator.validateForm(
            validState().copy(endDate = ShamsiDate(1405, 9, 29))
        )
        assertEquals(ReminderValidator.END_DATE_BEFORE_START, result.repeatError)
    }

    @Test
    fun `active repeat with no end date is valid`() {
        val result = ReminderValidator.validateForm(
            validState().copy(endDate = null, endTime = null)
        )
        assertFalse(result.hasErrors)
    }

    @Test
    fun `end time before start time on same day is rejected`() {
        val result = ReminderValidator.validateForm(
            validState().copy(
                endDate = startDate,
                endTime = TimeOfDay(9, 59)
            )
        )
        assertEquals(ReminderValidator.END_TIME_BEFORE_START, result.repeatError)
    }

    @Test
    fun `invalid interval for hourly repeat is rejected`() {
        val result = ReminderValidator.validateForm(
            validState().copy(
                repeatUnit = RepeatUnit.HOUR,
                repeatInterval = 0
            )
        )
        assertEquals(ReminderValidator.INTERVAL_REQUIRED, result.repeatError)
    }

    @Test
    fun `missing interval for minute repeat is rejected`() {
        val result = ReminderValidator.validateForm(
            validState().copy(
                repeatUnit = RepeatUnit.MINUTE,
                repeatInterval = null
            )
        )
        assertEquals(ReminderValidator.INTERVAL_REQUIRED, result.repeatError)
    }

    @Test
    fun `draft no-repeat mode passes validation`() {
        val draft = RepeatDraft(tab = RepeatTab.NONE)
        val validated = ReminderValidator.validateDraft(draft, startDate, startTime)
        assertNull(validated.errorMessage)
        assertNull(validated.endDateError)
    }

    @Test
    fun `draft week tab without selected day fails validation`() {
        val draft = RepeatDraft(
            tab = RepeatTab.WEEK,
            selectedWeekDays = emptySet(),
            endDate = startDate
        )
        val validated = ReminderValidator.validateDraft(draft, startDate, startTime)
        assertEquals(ReminderValidator.WEEKDAY_REQUIRED, validated.weekDaysError)
        assertEquals(ReminderValidator.WEEKDAY_REQUIRED, validated.errorMessage)
    }

    @Test
    fun `draft end date before start date fails validation`() {
        val draft = RepeatDraft(
            tab = RepeatTab.DATE,
            endDate = ShamsiDate(1405, 9, 20)
        )
        val validated = ReminderValidator.validateDraft(draft, startDate, startTime)
        assertEquals(ReminderValidator.END_DATE_BEFORE_START, validated.endDateError)
        assertEquals(ReminderValidator.END_DATE_BEFORE_START, validated.errorMessage)
    }

    @Test
    fun `draft active repeat with no end date passes validation`() {
        val draft = RepeatDraft(tab = RepeatTab.DATE, endDate = null)
        val validated = ReminderValidator.validateDraft(draft, startDate, startTime)
        assertNull(validated.errorMessage)
        assertNull(validated.endDateError)
    }

    @Test
    fun `draft zero interval fails validation`() {
        val draft = RepeatDraft(
            tab = RepeatTab.TIME,
            timeUnit = RepeatUnit.HOUR,
            hourInterval = 0,
            endDate = startDate
        )
        val validated = ReminderValidator.validateDraft(draft, startDate, startTime)
        assertEquals(ReminderValidator.INTERVAL_REQUIRED, validated.errorMessage)
    }

    @Test
    fun `draft end time before start time on same day fails validation`() {
        val draft = RepeatDraft(
            tab = RepeatTab.TIME,
            timeUnit = RepeatUnit.MINUTE,
            minuteInterval = 30,
            endDate = startDate,
            endTime = TimeOfDay(9, 0)
        )
        val validated = ReminderValidator.validateDraft(draft, startDate, startTime)
        assertEquals(ReminderValidator.END_TIME_BEFORE_START, validated.endTimeError)
        assertEquals(ReminderValidator.END_TIME_BEFORE_START, validated.errorMessage)
    }

    @Test
    fun `valid drafts pass validation`() {
        val dateDraft = RepeatDraft(tab = RepeatTab.DATE, endDate = startDate)
        assertNull(ReminderValidator.validateDraft(dateDraft, startDate, startTime).errorMessage)

        val weekDraft = RepeatDraft(
            tab = RepeatTab.WEEK,
            selectedWeekDays = setOf(0, 3),
            endDate = startDate
        )
        assertNull(ReminderValidator.validateDraft(weekDraft, startDate, startTime).errorMessage)

        val timeDraft = RepeatDraft(
            tab = RepeatTab.TIME,
            timeUnit = RepeatUnit.HOUR,
            hourInterval = 2,
            endDate = startDate,
            endTime = TimeOfDay(18, 30)
        )
        assertNull(ReminderValidator.validateDraft(timeDraft, startDate, startTime).errorMessage)
    }
}
