package com.example.shamsicalendar

import com.example.shamsicalendar.data.reminder.NotificationMethod
import com.example.shamsicalendar.data.reminder.RemindBefore
import com.example.shamsicalendar.data.reminder.Reminder
import com.example.shamsicalendar.data.reminder.ReminderRepository
import com.example.shamsicalendar.data.reminder.RepeatType
import com.example.shamsicalendar.data.reminder.RepeatUnit
import com.example.shamsicalendar.domain.model.ShamsiDate
import com.example.shamsicalendar.domain.model.TimeOfDay
import com.example.shamsicalendar.domain.reminder.DateRepeatOption
import com.example.shamsicalendar.domain.reminder.ReminderValidator
import com.example.shamsicalendar.domain.reminder.RepeatDraft
import com.example.shamsicalendar.domain.reminder.RepeatTab
import com.example.shamsicalendar.domain.reminder.TimePickerTarget
import com.example.shamsicalendar.ui.reminder.ReminderViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ReminderViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val tehran: TimeZone = TimeZone.getTimeZone("Asia/Tehran")
    private var nowMs: Long = epoch(2026, 12, 22, 10, 0)
    private val today = ShamsiDate(1405, 10, 1)

    private lateinit var dao: FakeReminderDao
    private lateinit var repository: ReminderRepository
    private lateinit var scheduler: FakeReminderScheduler
    private lateinit var viewModel: ReminderViewModel
    private var notificationsGranted = true

    private fun epoch(
        year: Int,
        month: Int,
        day: Int,
        hour: Int = 0,
        minute: Int = 0,
        timeZone: TimeZone = tehran
    ): Long {
        val cal = Calendar.getInstance(timeZone)
        cal.clear()
        cal.set(year, month - 1, day, hour, minute, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    @Before
    fun setUp() {
        nowMs = epoch(2026, 12, 22, 10, 0)
        notificationsGranted = true
        dao = FakeReminderDao()
        repository = ReminderRepository(dao)
        scheduler = FakeReminderScheduler(tehran) { nowMs }
        viewModel = ReminderViewModel(
            repository = repository,
            scheduler = scheduler,
            timeZoneProvider = { tehran },
            nowProvider = { nowMs },
            canPostNotifications = { notificationsGranted }
        )
    }

    private fun fillBasics(title: String = "دارو", time: TimeOfDay = TimeOfDay(11, 0)) {
        viewModel.onTitleChanged(title)
        viewModel.onOpenTimePicker()
        viewModel.onPickerHourSelected(time.hour)
        viewModel.onPickerMinuteSelected(time.minute)
        viewModel.onTimePickerConfirm()
    }

    private fun confirmDailyRepeat(endDate: ShamsiDate = ShamsiDate(1405, 10, 10)) {
        viewModel.onOpenRepeatSheet()
        viewModel.onRepeatTabSelected(RepeatTab.DATE)
        viewModel.onDateRepeatOptionSelected(DateRepeatOption.DAILY)
        viewModel.onRepeatEndDateChanged(endDate)
        viewModel.onRepeatConfirm()
    }

    private fun savedReminders(): List<Reminder> = runBlocking { repository.getAll() }

    // ------------------------- Form basics -------------------------

    @Test
    fun `opening new reminder form has expected default state`() {
        val state = viewModel.formState.value

        assertEquals(today, state.today)
        assertEquals(today, state.date)
        assertNull(state.endDate)
        assertEquals("", state.title)
        assertEquals("", state.description)
        assertNull(state.time)
        assertEquals("انتخاب ساعت", state.timeText)
        assertEquals("سه‌شنبه ۱ دی ۱۴۰۵", state.dateText)
        assertEquals("انتخاب ساعت", state.endTimeText)
        assertNull(state.repeatUnit)
        assertNull(state.repeatInterval)
        assertFalse(state.hasRepeat)
        assertEquals("بدون تکرار", state.repeatSummary)
        assertEquals(NotificationMethod.ALARM, state.notificationMethod)
        assertEquals(RemindBefore.AT_TIME, state.remindBefore)
        assertFalse(state.showTimePicker)
        assertFalse(state.showDatePicker)
        assertFalse(state.showRepeatSheet)
        assertFalse(state.saveSuccess)

        // Modifying then calling startNewReminder resets the form for a fresh entry.
        viewModel.onTitleChanged("عنوان موقت")
        viewModel.onDescriptionChanged("توضیح موقت")
        viewModel.onOpenRepeatSheet()
        viewModel.onRepeatCancel()
        viewModel.startNewReminder()

        val reset = viewModel.formState.value
        assertEquals("", reset.title)
        assertEquals("", reset.description)
        assertNull(reset.time)
        assertNull(reset.repeatUnit)
        assertNull(reset.repeatInterval)
        assertNull(reset.endDate)
        assertEquals(today, reset.date)
        assertEquals("بدون تکرار", reset.repeatSummary)
    }

    @Test
    fun `submitting empty form reports required title and time errors`() {
        viewModel.submitReminder()

        val state = viewModel.formState.value
        assertEquals(ReminderValidator.TITLE_REQUIRED, state.titleError)
        assertEquals(ReminderValidator.TIME_REQUIRED, state.timeError)
        assertNull(state.repeatError)
        assertFalse(state.saveSuccess)
        assertTrue(savedReminders().isEmpty())
        assertTrue(scheduler.scheduled.isEmpty())
    }

    @Test
    fun `title and description inputs are accepted and limited to max length`() {
        viewModel.onTitleChanged("  عنوان یادآوری  ")
        viewModel.onDescriptionChanged("خط اول\nخط دوم")
        assertEquals("  عنوان یادآوری  ", viewModel.formState.value.title)
        assertEquals("خط اول\nخط دوم", viewModel.formState.value.description)

        viewModel.onTitleChanged("a".repeat(ReminderValidator.MAX_TITLE_LENGTH + 50))
        assertEquals(ReminderValidator.MAX_TITLE_LENGTH, viewModel.formState.value.title.length)

        viewModel.onDescriptionChanged("ب".repeat(ReminderValidator.MAX_DESCRIPTION_LENGTH + 50))
        assertEquals(ReminderValidator.MAX_DESCRIPTION_LENGTH, viewModel.formState.value.description.length)
    }

    // ------------------------- Time picker -------------------------

    @Test
    fun `time picker selects confirms and cancel keeps previous value`() {
        viewModel.onOpenTimePicker()
        var state = viewModel.formState.value
        assertTrue(state.showTimePicker)
        assertEquals(TimePickerTarget.START, state.timePickerTarget)
        assertEquals(9, state.pickerHour)
        assertEquals(0, state.pickerMinute)

        // Cancel with no previous time leaves the field empty.
        viewModel.onTimePickerCancel()
        state = viewModel.formState.value
        assertFalse(state.showTimePicker)
        assertNull(state.time)
        assertEquals("انتخاب ساعت", state.timeText)

        viewModel.onOpenTimePicker()
        viewModel.onPickerHourSelected(14)
        viewModel.onPickerMinuteSelected(30)
        viewModel.onTimePickerConfirm()

        state = viewModel.formState.value
        assertFalse(state.showTimePicker)
        assertEquals(TimeOfDay(14, 30), state.time)
        assertEquals("۱۴:۳۰", state.timeText)

        // Reopening starts from the stored value.
        viewModel.onOpenTimePicker()
        state = viewModel.formState.value
        assertEquals(14, state.pickerHour)
        assertEquals(30, state.pickerMinute)

        // Out-of-range values are ignored.
        viewModel.onPickerHourSelected(24)
        viewModel.onPickerMinuteSelected(60)
        state = viewModel.formState.value
        assertEquals(14, state.pickerHour)
        assertEquals(30, state.pickerMinute)

        // Changing then cancelling keeps the previous confirmed time.
        viewModel.onPickerHourSelected(20)
        viewModel.onPickerMinuteSelected(45)
        viewModel.onTimePickerCancel()
        state = viewModel.formState.value
        assertFalse(state.showTimePicker)
        assertEquals(TimeOfDay(14, 30), state.time)
        assertEquals("۱۴:۳۰", state.timeText)
    }

    // ------------------------- Date picker -------------------------

    @Test
    fun `date picker navigates months selects date and closes sheet`() {
        viewModel.onOpenDatePicker()
        var state = viewModel.formState.value
        assertTrue(state.showDatePicker)
        assertEquals(1405, state.datePickerYear)
        assertEquals(10, state.datePickerMonth)

        viewModel.onDatePickerNextMonth()
        state = viewModel.formState.value
        assertEquals(1405, state.datePickerYear)
        assertEquals(11, state.datePickerMonth)

        viewModel.onDatePickerPreviousMonth()
        viewModel.onDatePickerPreviousMonth()
        state = viewModel.formState.value
        assertEquals(1405, state.datePickerYear)
        assertEquals(9, state.datePickerMonth)

        val newDate = ShamsiDate(1405, 11, 5)
        viewModel.onDatePickerSelect(newDate)
        state = viewModel.formState.value
        assertEquals(newDate, state.date)
        // No repeat is configured, so no end date is derived from date changes.
        assertNull(state.endDate)
        assertFalse(state.showDatePicker)

        viewModel.onOpenDatePicker()
        viewModel.onDatePickerSelect(ShamsiDate(1405, 10, 8))
        state = viewModel.formState.value
        assertEquals(ShamsiDate(1405, 10, 8), state.date)
        assertNull(state.endDate)
        assertFalse(state.showDatePicker)

        viewModel.onOpenDatePicker()
        viewModel.onDatePickerDismiss()
        assertFalse(viewModel.formState.value.showDatePicker)
    }

    // ------------------------- Repeat: date tab -------------------------

    @Test
    fun `daily repeat confirm sets repeat unit and summary`() {
        viewModel.onOpenRepeatSheet()
        assertEquals(RepeatTab.NONE, viewModel.formState.value.repeatDraft!!.tab)
        viewModel.onRepeatTabSelected(RepeatTab.DATE)
        val draft = viewModel.formState.value.repeatDraft!!
        assertEquals(RepeatTab.DATE, draft.tab)
        assertEquals(DateRepeatOption.DAILY, draft.dateOption)
        assertTrue(viewModel.formState.value.showRepeatSheet)

        viewModel.onRepeatEndDateChanged(ShamsiDate(1405, 10, 8))
        viewModel.onRepeatConfirm()

        val state = viewModel.formState.value
        assertEquals(RepeatUnit.DAY, state.repeatUnit)
        assertEquals(1, state.repeatInterval)
        assertTrue(state.hasRepeat)
        assertEquals("هر روز تا ۸ دی ۱۴۰۵", state.repeatSummary)
        assertEquals(ShamsiDate(1405, 10, 8), state.endDate)
        assertFalse(state.showRepeatSheet)
        assertNull(state.repeatDraft)
    }

    @Test
    fun `monthly repeat confirm sets monthly unit and summary`() {
        viewModel.onOpenRepeatSheet()
        viewModel.onRepeatTabSelected(RepeatTab.DATE)
        viewModel.onDateRepeatOptionSelected(DateRepeatOption.MONTHLY)
        viewModel.onRepeatEndDateChanged(ShamsiDate(1405, 12, 1))
        viewModel.onRepeatConfirm()

        val state = viewModel.formState.value
        assertEquals(RepeatUnit.MONTH, state.repeatUnit)
        assertEquals(1, state.repeatInterval)
        assertEquals("هر ماه تا ۱ اسفند ۱۴۰۵", state.repeatSummary)
    }

    @Test
    fun `yearly repeat confirm sets yearly unit and summary`() {
        viewModel.onOpenRepeatSheet()
        viewModel.onRepeatTabSelected(RepeatTab.DATE)
        viewModel.onDateRepeatOptionSelected(DateRepeatOption.YEARLY)
        viewModel.onRepeatEndDateChanged(ShamsiDate(1406, 10, 1))
        viewModel.onRepeatConfirm()

        val state = viewModel.formState.value
        assertEquals(RepeatUnit.YEAR, state.repeatUnit)
        assertEquals(1, state.repeatInterval)
        assertEquals("هر سال تا ۱ دی ۱۴۰۶", state.repeatSummary)
    }

    @Test
    fun `end date before start date is rejected and sheet stays open`() {
        fillBasics(time = TimeOfDay(10, 0))
        viewModel.onOpenRepeatSheet()
        viewModel.onRepeatTabSelected(RepeatTab.DATE)
        viewModel.onRepeatEndDateChanged(ShamsiDate(1405, 9, 20))
        viewModel.onRepeatConfirm()

        var state = viewModel.formState.value
        assertTrue(state.showRepeatSheet)
        assertNull(state.repeatUnit)
        val draft = state.repeatDraft!!
        assertEquals(ReminderValidator.END_DATE_BEFORE_START, draft.endDateError)
        assertEquals(ReminderValidator.END_DATE_BEFORE_START, draft.errorMessage)

        // Correcting the date clears the errors and allows confirmation.
        viewModel.onRepeatEndDateChanged(ShamsiDate(1405, 10, 5))
        state = viewModel.formState.value
        assertNull(state.repeatDraft!!.errorMessage)
        assertNull(state.repeatDraft!!.endDateError)

        viewModel.onRepeatConfirm()
        state = viewModel.formState.value
        assertFalse(state.showRepeatSheet)
        assertEquals(RepeatUnit.DAY, state.repeatUnit)
        assertEquals("هر روز تا ۵ دی ۱۴۰۵", state.repeatSummary)
    }

    // ------------------------- Repeat: week tab -------------------------

    @Test
    fun `weekly repeat supports multiple selected weekdays and summary`() {
        viewModel.onOpenRepeatSheet()
        viewModel.onRepeatTabSelected(RepeatTab.WEEK)

        var state = viewModel.formState.value
        assertTrue(state.showRepeatSheet)
        assertEquals(RepeatTab.WEEK, state.repeatDraft!!.tab)
        // 1405/10/1 is Tuesday (index 3); default is the start date weekday.
        assertEquals(setOf(3), state.repeatDraft!!.selectedWeekDays)

        viewModel.onWeekDayToggled(0) // Saturday
        state = viewModel.formState.value
        assertEquals(setOf(0, 3), state.repeatDraft!!.selectedWeekDays)
        assertTrue(state.showRepeatSheet)

        viewModel.onRepeatEndDateChanged(ShamsiDate(1405, 10, 10))
        viewModel.onRepeatConfirm()

        state = viewModel.formState.value
        assertFalse(state.showRepeatSheet)
        assertEquals(RepeatUnit.WEEK, state.repeatUnit)
        assertEquals(listOf(0, 3), state.selectedWeekDays)
        assertEquals("هر هفته در شنبه و سه‌شنبه تا ۱۰ دی ۱۴۰۵", state.repeatSummary)
    }

    @Test
    fun `weekly repeat confirm without any selected day shows error`() {
        viewModel.onOpenRepeatSheet()
        viewModel.onRepeatTabSelected(RepeatTab.WEEK)
        viewModel.onWeekDayToggled(3) // remove the default Tuesday

        viewModel.onRepeatConfirm()
        var state = viewModel.formState.value
        assertTrue(state.showRepeatSheet)
        assertNull(state.repeatUnit)
        val draft = state.repeatDraft!!
        assertTrue(draft.selectedWeekDays.isEmpty())
        assertEquals(ReminderValidator.WEEKDAY_REQUIRED, draft.weekDaysError)
        assertEquals(ReminderValidator.WEEKDAY_REQUIRED, draft.errorMessage)

        viewModel.onWeekDayToggled(5) // Thursday
        state = viewModel.formState.value
        assertNull(state.repeatDraft!!.weekDaysError)
        assertNull(state.repeatDraft!!.errorMessage)

        viewModel.onRepeatConfirm()
        state = viewModel.formState.value
        assertFalse(state.showRepeatSheet)
        assertEquals(RepeatUnit.WEEK, state.repeatUnit)
        assertEquals(listOf(5), state.selectedWeekDays)
        assertEquals("هر هفته در پنجشنبه تا ۱ دی ۱۴۰۵", state.repeatSummary)
    }

    @Test
    fun `end date is shared across repeat tabs and cancel discards draft`() {
        viewModel.onOpenRepeatSheet()
        viewModel.onRepeatTabSelected(RepeatTab.DATE)
        val sharedEndDate = ShamsiDate(1405, 10, 20)
        viewModel.onRepeatEndDateChanged(sharedEndDate)
        viewModel.onDateRepeatOptionSelected(DateRepeatOption.MONTHLY)

        viewModel.onRepeatTabSelected(RepeatTab.WEEK)
        assertEquals(sharedEndDate, viewModel.formState.value.repeatDraft!!.endDate)
        assertEquals(setOf(3), viewModel.formState.value.repeatDraft!!.selectedWeekDays)
        viewModel.onWeekDayToggled(0)
        viewModel.onWeekDayToggled(3)
        viewModel.onRepeatTabSelected(RepeatTab.TIME)
        assertEquals(sharedEndDate, viewModel.formState.value.repeatDraft!!.endDate)
        viewModel.onRepeatTabSelected(RepeatTab.DATE)
        assertEquals(sharedEndDate, viewModel.formState.value.repeatDraft!!.endDate)
        assertEquals(DateRepeatOption.MONTHLY, viewModel.formState.value.repeatDraft!!.dateOption)
        assertTrue(viewModel.formState.value.showRepeatSheet)

        viewModel.onRepeatCancel()
        var state = viewModel.formState.value
        assertFalse(state.showRepeatSheet)
        assertNull(state.repeatDraft)
        assertNull(state.repeatUnit)
        assertEquals("بدون تکرار", state.repeatSummary)
        assertNull(state.endDate)
        assertTrue(state.selectedWeekDays.isEmpty())

        // Reopening starts fresh from the form state (no repeat configured).
        viewModel.onOpenRepeatSheet()
        state = viewModel.formState.value
        val reopened = state.repeatDraft!!
        assertEquals(RepeatTab.NONE, reopened.tab)
        assertEquals(DateRepeatOption.DAILY, reopened.dateOption)
        assertNull(reopened.endDate)
        assertTrue(reopened.selectedWeekDays.isEmpty())
        assertEquals(1, reopened.hourInterval)
        assertEquals(1, reopened.minuteInterval)

        // Confirming on another tab carries the shared end date.
        val newEndDate = ShamsiDate(1405, 11, 5)
        viewModel.onRepeatTabSelected(RepeatTab.WEEK)
        viewModel.onRepeatEndDateChanged(newEndDate)
        viewModel.onRepeatConfirm()
        state = viewModel.formState.value
        assertEquals(RepeatUnit.WEEK, state.repeatUnit)
        assertEquals(newEndDate, state.endDate)
        assertEquals("هر هفته در سه‌شنبه تا ۵ بهمن ۱۴۰۵", state.repeatSummary)
    }

    // ------------------------- Repeat: time tab -------------------------

    @Test
    fun `hourly repeat with optional end time sets unit interval summary and end time`() {
        fillBasics(time = TimeOfDay(9, 0))
        viewModel.onOpenRepeatSheet()
        viewModel.onRepeatTabSelected(RepeatTab.TIME)

        var draft = viewModel.formState.value.repeatDraft!!
        assertEquals(RepeatTab.TIME, draft.tab)
        assertEquals(RepeatUnit.HOUR, draft.timeUnit)
        assertEquals(1, draft.hourInterval)
        assertNull(draft.endTime)

        viewModel.onHourIntervalSelected(2)
        draft = viewModel.formState.value.repeatDraft!!
        assertEquals(2, draft.hourInterval)

        // Opening the end-time picker targets the end time and starts at 09:00.
        viewModel.onOpenEndTimePicker()
        var state = viewModel.formState.value
        assertTrue(state.showTimePicker)
        assertEquals(TimePickerTarget.END, state.timePickerTarget)
        assertEquals(9, state.pickerHour)
        assertEquals(0, state.pickerMinute)

        // Cancel keeps the end time unset.
        viewModel.onTimePickerCancel()
        state = viewModel.formState.value
        assertFalse(state.showTimePicker)
        assertNull(state.repeatDraft!!.endTime)
        assertTrue(state.showRepeatSheet)

        viewModel.onOpenEndTimePicker()
        viewModel.onPickerHourSelected(18)
        viewModel.onPickerMinuteSelected(30)
        viewModel.onTimePickerConfirm()

        state = viewModel.formState.value
        assertFalse(state.showTimePicker)
        assertTrue(state.showRepeatSheet)
        assertEquals(TimeOfDay(18, 30), state.repeatDraft!!.endTime)

        // Cancel after changing time keeps previous end time.
        viewModel.onOpenEndTimePicker()
        state = viewModel.formState.value
        assertEquals(18, state.pickerHour)
        assertEquals(30, state.pickerMinute)
        viewModel.onPickerHourSelected(20)
        viewModel.onPickerMinuteSelected(15)
        viewModel.onTimePickerCancel()
        assertEquals(TimeOfDay(18, 30), viewModel.formState.value.repeatDraft!!.endTime)

        // End time is shared like the end date when switching tabs.
        viewModel.onRepeatTabSelected(RepeatTab.DATE)
        assertEquals(TimeOfDay(18, 30), viewModel.formState.value.repeatDraft!!.endTime)
        viewModel.onRepeatTabSelected(RepeatTab.TIME)

        viewModel.onRepeatConfirm()
        state = viewModel.formState.value
        assertFalse(state.showRepeatSheet)
        assertEquals(RepeatUnit.HOUR, state.repeatUnit)
        assertEquals(2, state.repeatInterval)
        assertEquals(TimeOfDay(18, 30), state.endTime)
        assertEquals("هر ۲ ساعت تا ساعت ۱۸:۳۰ در تاریخ ۱ دی ۱۴۰۵", state.repeatSummary)
    }

    @Test
    fun `optional end time can be validated cleared and canceled`() {
        fillBasics(time = TimeOfDay(9, 0))
        viewModel.onOpenRepeatSheet()
        viewModel.onRepeatTabSelected(RepeatTab.TIME)
        viewModel.onHourIntervalSelected(2)

        // End time earlier than start time on the same day is invalid.
        viewModel.onOpenEndTimePicker()
        viewModel.onPickerHourSelected(8)
        viewModel.onPickerMinuteSelected(0)
        viewModel.onTimePickerConfirm()
        viewModel.onRepeatConfirm()

        var state = viewModel.formState.value
        assertTrue(state.showRepeatSheet)
        assertNull(state.repeatUnit)
        assertEquals(ReminderValidator.END_TIME_BEFORE_START, state.repeatDraft!!.endTimeError)
        assertEquals(ReminderValidator.END_TIME_BEFORE_START, state.repeatDraft!!.errorMessage)

        // Fix it to 18:30 and confirm.
        viewModel.onOpenEndTimePicker()
        viewModel.onPickerHourSelected(18)
        viewModel.onPickerMinuteSelected(30)
        viewModel.onTimePickerConfirm()
        viewModel.onRepeatConfirm()

        state = viewModel.formState.value
        assertFalse(state.showRepeatSheet)
        assertEquals(RepeatUnit.HOUR, state.repeatUnit)
        assertEquals(2, state.repeatInterval)
        assertEquals(TimeOfDay(18, 30), state.endTime)

        // Reopen, clear, then cancel -> the saved form value is unchanged.
        viewModel.onOpenRepeatSheet()
        state = viewModel.formState.value
        assertEquals(RepeatTab.TIME, state.repeatDraft!!.tab)
        assertEquals(2, state.repeatDraft!!.hourInterval)
        assertEquals(TimeOfDay(18, 30), state.repeatDraft!!.endTime)

        viewModel.onClearEndTime()
        assertNull(viewModel.formState.value.repeatDraft!!.endTime)
        viewModel.onRepeatCancel()
        assertEquals(TimeOfDay(18, 30), viewModel.formState.value.endTime)

        // Reopen, clear and confirm -> end time becomes optional/unset.
        viewModel.onOpenRepeatSheet()
        viewModel.onClearEndTime()
        viewModel.onRepeatConfirm()

        state = viewModel.formState.value
        assertFalse(state.showRepeatSheet)
        assertNull(state.endTime)
        assertEquals(RepeatUnit.HOUR, state.repeatUnit)
        assertEquals(2, state.repeatInterval)
        assertEquals("هر ۲ ساعت تا ۱ دی ۱۴۰۵", state.repeatSummary)
    }

    @Test
    fun `minute repeat sets minute unit interval and summary with end time`() {
        fillBasics(time = TimeOfDay(9, 0))
        viewModel.onOpenRepeatSheet()
        viewModel.onRepeatTabSelected(RepeatTab.TIME)
        viewModel.onTimeUnitSelected(RepeatUnit.MINUTE)

        assertEquals(RepeatUnit.MINUTE, viewModel.formState.value.repeatDraft!!.timeUnit)
        assertEquals(1, viewModel.formState.value.repeatDraft!!.minuteInterval)

        viewModel.onMinuteIntervalSelected(30)
        viewModel.onOpenEndTimePicker()
        viewModel.onPickerHourSelected(18)
        viewModel.onPickerMinuteSelected(30)
        viewModel.onTimePickerConfirm()
        viewModel.onRepeatConfirm()

        val state = viewModel.formState.value
        assertFalse(state.showRepeatSheet)
        assertEquals(RepeatUnit.MINUTE, state.repeatUnit)
        assertEquals(30, state.repeatInterval)
        assertEquals(TimeOfDay(18, 30), state.endTime)
        assertEquals("هر ۳۰ دقیقه تا ساعت ۱۸:۳۰ در تاریخ ۱ دی ۱۴۰۵", state.repeatSummary)
    }

    // ------------------------- Save / permission / scheduling -------------------------

    @Test
    fun `successful submit saves reminder locally and schedules notification`() {
        viewModel.onTitleChanged("  دارو  ")
        viewModel.onDescriptionChanged("  یک قرص بعد از غذا  ")
        viewModel.onOpenTimePicker()
        viewModel.onPickerHourSelected(11)
        viewModel.onPickerMinuteSelected(0)
        viewModel.onTimePickerConfirm()
        confirmDailyRepeat(ShamsiDate(1405, 10, 10))

        viewModel.submitReminder()

        val state = viewModel.formState.value
        assertTrue(state.saveSuccess)
        assertFalse(state.isSaving)
        assertEquals(1L, state.reminderId)
        assertNull(state.titleError)
        assertNull(state.timeError)
        assertNull(state.repeatError)
        assertNull(state.permissionError)

        val saved = savedReminders().single()
        assertEquals(1L, saved.id)
        assertEquals("دارو", saved.title)
        assertEquals("یک قرص بعد از غذا", saved.description)
        assertEquals(today, saved.date)
        assertEquals(TimeOfDay(11, 0), saved.time)
        assertEquals(RepeatType.DATE, saved.repeatType)
        assertEquals(1, saved.repeatInterval)
        assertEquals(RepeatUnit.DAY, saved.repeatUnit)
        assertTrue(saved.selectedWeekDays.isEmpty())
        assertEquals(ShamsiDate(1405, 10, 10), saved.endDate)
        assertNull(saved.endTime)
        assertEquals(NotificationMethod.ALARM, saved.notificationMethod)
        assertEquals(0, saved.remindBefore)
        assertTrue(saved.isEnabled)
        assertEquals(nowMs, saved.createdAt)
        assertEquals(nowMs, saved.updatedAt)

        assertEquals(listOf(saved), viewModel.reminders.value)
        assertEquals(saved, scheduler.scheduled[1L])
        assertEquals(epoch(2026, 12, 22, 11, 0), scheduler.scheduledAlarmAt[1L])

        viewModel.consumeSaveSuccess()
        assertFalse(viewModel.formState.value.saveSuccess)
    }

    @Test
    fun `submitting without repeat saves single-shot reminder and schedules one alarm`() {
        viewModel.onTitleChanged("یادآوری یک‌باره")
        viewModel.onOpenTimePicker()
        viewModel.onPickerHourSelected(11)
        viewModel.onPickerMinuteSelected(30)
        viewModel.onTimePickerConfirm()

        assertEquals("بدون تکرار", viewModel.formState.value.repeatSummary)
        viewModel.submitReminder()

        val state = viewModel.formState.value
        assertTrue(state.saveSuccess)
        assertNull(state.repeatError)

        val saved = savedReminders().single()
        assertEquals("یادآوری یک‌باره", saved.title)
        assertEquals(RepeatType.NONE, saved.repeatType)
        assertNull(saved.repeatInterval)
        assertNull(saved.repeatUnit)
        assertTrue(saved.selectedWeekDays.isEmpty())
        assertNull(saved.endDate)
        assertNull(saved.endTime)
        assertTrue(saved.isEnabled)
        assertEquals(listOf(saved), scheduler.scheduled.values.toList())
        assertEquals(epoch(2026, 12, 22, 11, 30), scheduler.scheduledAlarmAt[saved.id])
    }

    @Test
    fun `choosing no repeat in sheet clears previous repeat settings`() {
        fillBasics(time = TimeOfDay(11, 0))
        confirmDailyRepeat(ShamsiDate(1405, 10, 10))

        viewModel.onOpenRepeatSheet()
        var draft = viewModel.formState.value.repeatDraft!!
        assertEquals(RepeatTab.DATE, draft.tab)
        assertEquals(ShamsiDate(1405, 10, 10), draft.endDate)

        viewModel.onRepeatTabSelected(RepeatTab.NONE)
        draft = viewModel.formState.value.repeatDraft!!
        assertEquals(RepeatTab.NONE, draft.tab)
        assertTrue(draft.isNoRepeat)
        assertNull(draft.endDate)
        assertNull(draft.endTime)
        assertTrue(draft.selectedWeekDays.isEmpty())

        viewModel.onRepeatConfirm()
        val state = viewModel.formState.value
        assertFalse(state.showRepeatSheet)
        assertNull(state.repeatUnit)
        assertNull(state.repeatInterval)
        assertTrue(state.selectedWeekDays.isEmpty())
        assertNull(state.endDate)
        assertNull(state.endTime)
        assertEquals("بدون تکرار", state.repeatSummary)

        viewModel.submitReminder()
        val saved = savedReminders().single()
        assertEquals(RepeatType.NONE, saved.repeatType)
        assertNull(saved.repeatInterval)
        assertNull(saved.repeatUnit)
        assertNull(saved.endDate)
        assertNull(saved.endTime)
        assertTrue(saved.selectedWeekDays.isEmpty())
        assertTrue(scheduler.scheduled.containsKey(saved.id))
    }

    @Test
    fun `reopening repeat sheet preserves saved repeat settings unless no repeat is confirmed`() {
        fillBasics(time = TimeOfDay(9, 0))
        viewModel.onOpenRepeatSheet()
        viewModel.onRepeatTabSelected(RepeatTab.TIME)
        viewModel.onHourIntervalSelected(2)
        viewModel.onRepeatEndDateChanged(ShamsiDate(1405, 10, 8))
        viewModel.onOpenEndTimePicker()
        viewModel.onPickerHourSelected(18)
        viewModel.onPickerMinuteSelected(30)
        viewModel.onTimePickerConfirm()
        viewModel.onRepeatConfirm()

        var state = viewModel.formState.value
        assertEquals(RepeatUnit.HOUR, state.repeatUnit)
        assertEquals(2, state.repeatInterval)
        assertEquals(ShamsiDate(1405, 10, 8), state.endDate)
        assertEquals(TimeOfDay(18, 30), state.endTime)
        val savedSummary = state.repeatSummary

        viewModel.onOpenRepeatSheet()
        state = viewModel.formState.value
        val draft = state.repeatDraft!!
        assertEquals(RepeatTab.TIME, draft.tab)
        assertEquals(RepeatUnit.HOUR, draft.timeUnit)
        assertEquals(2, draft.hourInterval)
        assertEquals(ShamsiDate(1405, 10, 8), draft.endDate)
        assertEquals(TimeOfDay(18, 30), draft.endTime)

        // Changing to NONE then cancelling discards the draft.
        viewModel.onRepeatTabSelected(RepeatTab.NONE)
        viewModel.onRepeatCancel()
        state = viewModel.formState.value
        assertEquals(RepeatUnit.HOUR, state.repeatUnit)
        assertEquals(2, state.repeatInterval)
        assertEquals(ShamsiDate(1405, 10, 8), state.endDate)
        assertEquals(TimeOfDay(18, 30), state.endTime)
        assertEquals(savedSummary, state.repeatSummary)
    }

    @Test
    fun `time picker supports all hours and five-minute intervals and keeps previous on cancel`() {
        assertEquals((0..23).toList(), TimeOfDay.HOUR_OPTIONS)
        assertEquals((0..55 step 5).toList(), TimeOfDay.MINUTE_OPTIONS)
        assertEquals(12, TimeOfDay.MINUTE_OPTIONS.size)

        viewModel.onOpenTimePicker()
        viewModel.onPickerHourSelected(0)
        viewModel.onPickerMinuteSelected(5)
        viewModel.onTimePickerConfirm()
        var state = viewModel.formState.value
        assertEquals(TimeOfDay(0, 5), state.time)
        assertEquals("۰۰:۰۵", state.timeText)

        viewModel.onOpenTimePicker()
        viewModel.onPickerHourSelected(23)
        viewModel.onPickerMinuteSelected(55)
        viewModel.onTimePickerConfirm()
        state = viewModel.formState.value
        assertEquals(TimeOfDay(23, 55), state.time)
        assertEquals("۲۳:۵۵", state.timeText)

        // Invalid hours/minutes are rejected; cancel preserves the previous confirmed value.
        viewModel.onOpenTimePicker()
        viewModel.onPickerHourSelected(-1)
        viewModel.onPickerHourSelected(24)
        viewModel.onPickerMinuteSelected(3)
        viewModel.onPickerMinuteSelected(17)
        viewModel.onPickerMinuteSelected(60)
        state = viewModel.formState.value
        assertEquals(23, state.pickerHour)
        assertEquals(55, state.pickerMinute)
        viewModel.onPickerMinuteSelected(20)
        viewModel.onTimePickerCancel()
        state = viewModel.formState.value
        assertFalse(state.showTimePicker)
        assertEquals(TimeOfDay(23, 55), state.time)
        assertEquals("۲۳:۵۵", state.timeText)
    }

    @Test
    fun `time picker rejects confirming a non five-minute stored minute with an error`() {
        viewModel.startEditReminder(
            Reminder(
                id = 7L,
                title = "قدیمی",
                date = today,
                time = TimeOfDay(14, 17)
            )
        )
        viewModel.onOpenTimePicker()
        viewModel.onTimePickerConfirm()

        var state = viewModel.formState.value
        assertTrue(state.showTimePicker)
        assertEquals(ReminderValidator.TIME_INVALID, state.timePickerError)
        assertEquals(TimeOfDay(14, 17), state.time)

        viewModel.onPickerMinuteSelected(20)
        state = viewModel.formState.value
        assertNull(state.timePickerError)
        viewModel.onTimePickerConfirm()
        state = viewModel.formState.value
        assertFalse(state.showTimePicker)
        assertNull(state.timePickerError)
        assertEquals(TimeOfDay(14, 20), state.time)
        assertEquals("۱۴:۲۰", state.timeText)
    }

    @Test
    fun `remind before option is saved and shifts scheduled alarm earlier`() {
        fillBasics(time = TimeOfDay(11, 30))
        viewModel.onRemindBeforeSelected(RemindBefore.ONE_HOUR)
        confirmDailyRepeat(ShamsiDate(1405, 10, 10))

        viewModel.submitReminder()

        val state = viewModel.formState.value
        assertTrue(state.saveSuccess)
        val saved = savedReminders().single()
        assertEquals(60, saved.remindBefore)
        assertEquals(NotificationMethod.ALARM, saved.notificationMethod)
        // Occurrence at 11:30, one hour before => alarm at 10:30 (now is 10:00).
        assertEquals(epoch(2026, 12, 22, 10, 30), scheduler.scheduledAlarmAt[saved.id])
    }

    @Test
    fun `notification method defaults to alarm and selected method is saved and restored on edit`() {
        fillBasics(time = TimeOfDay(11, 0))
        assertEquals(NotificationMethod.ALARM, viewModel.formState.value.notificationMethod)

        // NONE is a data sentinel, not selectable by the user.
        viewModel.onNotificationMethodSelected(NotificationMethod.NONE)
        assertEquals(NotificationMethod.ALARM, viewModel.formState.value.notificationMethod)

        viewModel.onNotificationMethodSelected(NotificationMethod.NOTIFICATION)
        assertEquals(NotificationMethod.NOTIFICATION, viewModel.formState.value.notificationMethod)

        viewModel.submitReminder()
        assertTrue(viewModel.formState.value.saveSuccess)
        val saved = savedReminders().single()
        assertEquals(NotificationMethod.NOTIFICATION, saved.notificationMethod)

        viewModel.consumeSaveSuccess()
        viewModel.startEditReminder(saved)
        assertEquals(NotificationMethod.NOTIFICATION, viewModel.formState.value.notificationMethod)

        viewModel.onNotificationMethodSelected(NotificationMethod.ALARM)
        viewModel.submitReminder()
        assertTrue(viewModel.formState.value.saveSuccess)
        assertEquals(NotificationMethod.ALARM, savedReminders().single().notificationMethod)
    }

    @Test
    fun `reminder without a valid method reports error until notification or alarm is selected`() {
        val id = runBlocking {
            repository.save(
                Reminder(
                    title = "بدون روش",
                    date = today,
                    time = TimeOfDay(11, 0),
                    notificationMethod = NotificationMethod.NONE,
                    repeatType = RepeatType.NONE,
                    createdAt = nowMs,
                    updatedAt = nowMs
                )
            )
        }
        viewModel.startEditReminder(savedReminders().single())
        assertEquals(NotificationMethod.NONE, viewModel.formState.value.notificationMethod)

        viewModel.submitReminder()
        var state = viewModel.formState.value
        assertEquals(
            ReminderValidator.NOTIFICATION_METHOD_REQUIRED,
            state.notificationMethodError
        )
        assertFalse(state.saveSuccess)
        assertEquals(NotificationMethod.NONE, savedReminders().single().notificationMethod)
        assertFalse(scheduler.scheduled.containsKey(id))

        viewModel.onNotificationMethodSelected(NotificationMethod.ALARM)
        state = viewModel.formState.value
        assertNull(state.notificationMethodError)
        viewModel.submitReminder()

        state = viewModel.formState.value
        assertTrue(state.saveSuccess)
        assertNull(state.notificationMethodError)
        assertEquals(NotificationMethod.ALARM, savedReminders().single().notificationMethod)
        assertTrue(scheduler.scheduled.containsKey(id))
    }

    @Test
    fun `missing notification permission blocks submit and shows message until granted`() {
        notificationsGranted = false
        fillBasics(time = TimeOfDay(11, 0))
        confirmDailyRepeat()

        viewModel.submitReminder()

        var state = viewModel.formState.value
        assertEquals(ReminderValidator.PERMISSION_REQUIRED, state.permissionError)
        assertNull(state.titleError)
        assertNull(state.timeError)
        assertNull(state.repeatError)
        assertFalse(state.saveSuccess)
        assertTrue(savedReminders().isEmpty())
        assertTrue(scheduler.scheduled.isEmpty())

        viewModel.onNotificationPermissionResult(false)
        assertNotNull(viewModel.formState.value.permissionError)

        viewModel.onNotificationPermissionResult(true)
        assertNull(viewModel.formState.value.permissionError)

        notificationsGranted = true
        viewModel.submitReminder()
        state = viewModel.formState.value
        assertTrue(state.saveSuccess)
        assertEquals(1, savedReminders().size)
        assertTrue(scheduler.scheduled.containsKey(1L))
    }

    @Test
    fun `disabling and deleting reminders cancel scheduled notifications`() {
        fillBasics(time = TimeOfDay(11, 0))
        confirmDailyRepeat()
        viewModel.submitReminder()
        val saved = viewModel.reminders.value.single()
        assertTrue(scheduler.scheduled.containsKey(saved.id))

        // Disable -> cancel notification alarm and persist disabled state.
        viewModel.onToggleReminder(saved, false)
        val disabled = viewModel.reminders.value.single()
        assertFalse(disabled.isEnabled)
        assertTrue(saved.id in scheduler.cancelCalls)
        assertFalse(scheduler.scheduled.containsKey(saved.id))

        // Re-enable -> schedule again.
        viewModel.onToggleReminder(disabled, true)
        val enabled = viewModel.reminders.value.single()
        assertTrue(enabled.isEnabled)
        assertTrue(scheduler.scheduled.containsKey(enabled.id))

        // Delete -> cancel and remove locally.
        viewModel.onDeleteReminder(enabled)
        assertTrue(viewModel.reminders.value.isEmpty())
        assertTrue(savedReminders().isEmpty())
        assertFalse(scheduler.scheduled.containsKey(saved.id))
        assertTrue(scheduler.cancelCalls.count { it == saved.id } >= 2)
    }

    @Test
    fun `reschedule after reboot schedules only enabled and non-expired reminders`() {
        val active = runBlocking {
            repository.save(
                Reminder(
                    title = "فعال",
                    date = today,
                    time = TimeOfDay(11, 0),
                    repeatType = RepeatType.DATE,
                    repeatInterval = 1,
                    repeatUnit = RepeatUnit.DAY,
                    endDate = ShamsiDate(1405, 10, 10),
                    createdAt = nowMs,
                    updatedAt = nowMs
                )
            )
        }
        val disabled = runBlocking {
            repository.save(
                Reminder(
                    title = "غیرفعال",
                    date = today,
                    time = TimeOfDay(11, 0),
                    repeatType = RepeatType.DATE,
                    repeatInterval = 1,
                    repeatUnit = RepeatUnit.DAY,
                    endDate = ShamsiDate(1405, 10, 10),
                    isEnabled = false,
                    createdAt = nowMs,
                    updatedAt = nowMs
                )
            )
        }
        val expired = runBlocking {
            repository.save(
                Reminder(
                    title = "منقضی",
                    date = today,
                    time = TimeOfDay(9, 0),
                    repeatType = RepeatType.DATE,
                    repeatInterval = 1,
                    repeatUnit = RepeatUnit.DAY,
                    endDate = today,
                    endTime = TimeOfDay(9, 0),
                    createdAt = nowMs,
                    updatedAt = nowMs
                )
            )
        }

        viewModel.rescheduleAllReminders()

        assertEquals(1, scheduler.rescheduleCalls.size)
        assertEquals(3, scheduler.rescheduleCalls.single().size)
        assertTrue(scheduler.scheduled.containsKey(active))
        assertFalse(scheduler.scheduled.containsKey(disabled))
        assertFalse(scheduler.scheduled.containsKey(expired))
        assertEquals(epoch(2026, 12, 22, 11, 0), scheduler.scheduledAlarmAt[active])
    }

    @Test
    fun `editing reminder updates in place and preserves created timestamp and enabled state`() {
        fillBasics(title = "عنوان اول", time = TimeOfDay(11, 0))
        confirmDailyRepeat(ShamsiDate(1405, 10, 10))
        viewModel.submitReminder()
        viewModel.consumeSaveSuccess()

        val created = savedReminders().single()
        assertEquals(nowMs, created.createdAt)

        // Disable it, then move the clock forward and edit the reminder.
        viewModel.onToggleReminder(created, false)
        val disabled = viewModel.reminders.value.single()
        nowMs = epoch(2026, 12, 22, 12, 0)

        viewModel.startEditReminder(disabled)
        val loaded = viewModel.formState.value
        assertEquals(disabled.id, loaded.reminderId)
        assertEquals("عنوان اول", loaded.title)
        assertEquals(TimeOfDay(11, 0), loaded.time)
        assertEquals(RepeatUnit.DAY, loaded.repeatUnit)
        assertEquals(ShamsiDate(1405, 10, 10), loaded.endDate)

        viewModel.onTitleChanged("عنوان ویرایش‌شده")
        viewModel.submitReminder()

        val state = viewModel.formState.value
        assertTrue(state.saveSuccess)
        val updated = savedReminders().single()
        assertEquals(disabled.id, updated.id)
        assertEquals("عنوان ویرایش‌شده", updated.title)
        assertEquals(created.createdAt, updated.createdAt)
        assertEquals(nowMs, updated.updatedAt)
        assertFalse(updated.isEnabled)
        assertEquals(1, savedReminders().size)
        assertFalse(scheduler.scheduled.containsKey(updated.id))
    }
}
