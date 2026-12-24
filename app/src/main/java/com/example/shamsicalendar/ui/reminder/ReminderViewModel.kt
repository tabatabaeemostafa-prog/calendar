package com.example.shamsicalendar.ui.reminder

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.shamsicalendar.data.reminder.AndroidReminderScheduler
import com.example.shamsicalendar.data.reminder.NotificationMethod
import com.example.shamsicalendar.data.reminder.RemindBefore
import com.example.shamsicalendar.data.reminder.Reminder
import com.example.shamsicalendar.data.reminder.ReminderDatabase
import com.example.shamsicalendar.data.reminder.ReminderNotificationHelper
import com.example.shamsicalendar.data.reminder.ReminderRepository
import com.example.shamsicalendar.data.reminder.ReminderScheduler
import com.example.shamsicalendar.data.reminder.ReminderWorkScope
import com.example.shamsicalendar.data.reminder.RepeatType
import com.example.shamsicalendar.data.reminder.RepeatUnit
import com.example.shamsicalendar.domain.model.ShamsiDate
import com.example.shamsicalendar.domain.model.TimeOfDay
import com.example.shamsicalendar.domain.reminder.DateRepeatOption
import com.example.shamsicalendar.domain.reminder.ReminderFormState
import com.example.shamsicalendar.domain.reminder.ReminderValidator
import com.example.shamsicalendar.domain.reminder.RepeatCalculator
import com.example.shamsicalendar.domain.reminder.RepeatDraft
import com.example.shamsicalendar.domain.reminder.RepeatTab
import com.example.shamsicalendar.domain.reminder.TimePickerTarget
import com.example.shamsicalendar.domain.util.CalendarMonthCalculator
import com.example.shamsicalendar.domain.util.JalaliConverter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.TimeZone

class ReminderViewModel(
    private val repository: ReminderRepository,
    private val scheduler: ReminderScheduler,
    private val timeZoneProvider: () -> TimeZone = { TimeZone.getDefault() },
    private val nowProvider: () -> Long = { System.currentTimeMillis() },
    private val canPostNotifications: () -> Boolean = { true },
    /**
     * Scope used for persistence + AlarmManager operations. The real app passes
     * an application-wide scope so saving/deleting/scheduling cannot be
     * cancelled when the Activity/ViewModel is destroyed. Tests default to
     * viewModelScope.
     */
    private val operationScope: CoroutineScope? = null
) : ViewModel() {

    private fun currentToday(): ShamsiDate {
        return RepeatCalculator.epochMillisToShamsi(nowProvider(), timeZoneProvider())
    }

    private fun createEmptyState(): ReminderFormState {
        val today = currentToday()
        return ReminderFormState(
            today = today,
            date = today
        )
    }

    private val _formState = MutableStateFlow(createEmptyState())
    val formState: StateFlow<ReminderFormState> = _formState.asStateFlow()

    val reminders: StateFlow<List<Reminder>> = repository.observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun startNewReminder() {
        _formState.value = createEmptyState()
    }

    fun startEditReminder(reminder: Reminder) {
        val today = currentToday()
        _formState.value = ReminderFormState(
            reminderId = reminder.id,
            today = today,
            title = reminder.title,
            description = reminder.description,
            date = reminder.date,
            time = reminder.time,
            repeatUnit = reminder.repeatUnit,
            repeatInterval = reminder.repeatInterval,
            selectedWeekDays = reminder.selectedWeekDays,
            endDate = reminder.endDate,
            endTime = reminder.endTime,
            notificationMethod = reminder.notificationMethod,
            remindBefore = RemindBefore.fromMinutes(reminder.remindBefore),
            datePickerYear = reminder.date.year,
            datePickerMonth = reminder.date.month
        )
    }

    // ------------------------- Details card -------------------------

    fun onTitleChanged(value: String) {
        val limited = value.take(ReminderValidator.MAX_TITLE_LENGTH)
        _formState.update { it.copy(title = limited, titleError = null) }
    }

    fun onDescriptionChanged(value: String) {
        val limited = value.take(ReminderValidator.MAX_DESCRIPTION_LENGTH)
        _formState.update { it.copy(description = limited) }
    }

    // ------------------------- Time picker -------------------------

    fun onOpenTimePicker() {
        val current = _formState.value.time
        _formState.update {
            it.copy(
                showTimePicker = true,
                timePickerTarget = TimePickerTarget.START,
                pickerHour = current?.hour ?: 9,
                pickerMinute = current?.minute ?: 0,
                timePickerError = null
            )
        }
    }

    fun onOpenEndTimePicker() {
        val draft = _formState.value.repeatDraft ?: return
        val current = draft.endTime
        _formState.update {
            it.copy(
                showTimePicker = true,
                timePickerTarget = TimePickerTarget.END,
                pickerHour = current?.hour ?: 9,
                pickerMinute = current?.minute ?: 0,
                timePickerError = null
            )
        }
    }

    fun onPickerHourSelected(hour: Int) {
        if (hour !in TimeOfDay.HOUR_OPTIONS) return
        _formState.update { it.copy(pickerHour = hour, timePickerError = null) }
    }

    fun onPickerMinuteSelected(minute: Int) {
        if (minute !in TimeOfDay.MINUTE_OPTIONS) return
        _formState.update { it.copy(pickerMinute = minute, timePickerError = null) }
    }

    fun onTimePickerConfirm() {
        val state = _formState.value
        val valid = state.pickerHour in TimeOfDay.HOUR_OPTIONS &&
            state.pickerMinute in TimeOfDay.MINUTE_OPTIONS
        if (!valid) {
            _formState.update { it.copy(timePickerError = ReminderValidator.TIME_INVALID) }
            return
        }

        val selected = TimeOfDay(state.pickerHour, state.pickerMinute)
        when (state.timePickerTarget) {
            TimePickerTarget.START -> {
                _formState.update {
                    it.copy(
                        time = selected,
                        timeError = null,
                        timePickerError = null,
                        showTimePicker = false
                    )
                }
            }
            TimePickerTarget.END -> {
                updateDraft { draft ->
                    draft.copy(endTime = selected).cleared()
                }
                _formState.update {
                    it.copy(
                        timePickerError = null,
                        showTimePicker = false
                    )
                }
            }
        }
    }

    fun onTimePickerCancel() {
        _formState.update {
            it.copy(
                showTimePicker = false,
                timePickerError = null
            )
        }
    }

    fun onClearEndTime() {
        updateDraft { draft -> draft.copy(endTime = null).cleared() }
    }

    // ------------------------- Date picker -------------------------

    fun onOpenDatePicker() {
        val state = _formState.value
        _formState.update {
            it.copy(
                showDatePicker = true,
                datePickerYear = state.date.year,
                datePickerMonth = state.date.month
            )
        }
    }

    fun onDatePickerPreviousMonth() {
        _formState.update { state ->
            val (y, m) = CalendarMonthCalculator.previousMonth(state.datePickerYear, state.datePickerMonth)
            state.copy(datePickerYear = y, datePickerMonth = m)
        }
    }

    fun onDatePickerNextMonth() {
        _formState.update { state ->
            val (y, m) = CalendarMonthCalculator.nextMonth(state.datePickerYear, state.datePickerMonth)
            state.copy(datePickerYear = y, datePickerMonth = m)
        }
    }

    fun onDatePickerSelect(date: ShamsiDate) {
        _formState.update { state ->
            val updatedEndDate = state.endDate?.let { existing ->
                if (existing < date) date else existing
            }
            state.copy(
                date = date,
                endDate = updatedEndDate,
                showDatePicker = false
            )
        }
    }

    fun onDatePickerDismiss() {
        _formState.update { it.copy(showDatePicker = false) }
    }

    // ------------------------- Notification card -------------------------

    fun onNotificationMethodSelected(method: NotificationMethod) {
        if (method !in NotificationMethod.selectable) return
        _formState.update {
            it.copy(
                notificationMethod = method,
                notificationMethodError = null
            )
        }
    }

    fun onRemindBeforeSelected(option: RemindBefore) {
        _formState.update { it.copy(remindBefore = option) }
    }

    // ------------------------- Repeat sheet -------------------------

    fun onOpenRepeatSheet() {
        val s = _formState.value
        val startDow = JalaliConverter.dayOfWeekIranian(s.date)
        val savedUnit = s.repeatUnit

        val tab = when (savedUnit) {
            null -> RepeatTab.NONE
            RepeatUnit.WEEK -> RepeatTab.WEEK
            RepeatUnit.HOUR, RepeatUnit.MINUTE -> RepeatTab.TIME
            else -> RepeatTab.DATE
        }
        val dateOption = when (savedUnit) {
            RepeatUnit.MONTH -> DateRepeatOption.MONTHLY
            RepeatUnit.YEAR -> DateRepeatOption.YEARLY
            else -> DateRepeatOption.DAILY
        }
        val timeUnit = if (savedUnit == RepeatUnit.MINUTE) RepeatUnit.MINUTE else RepeatUnit.HOUR
        val savedInterval = s.repeatInterval
        val hourInterval = if (savedUnit == RepeatUnit.HOUR && savedInterval != null &&
            savedInterval in RepeatDraft.hourOptions
        ) {
            savedInterval
        } else 1
        val minuteInterval = if (savedUnit == RepeatUnit.MINUTE && savedInterval != null &&
            savedInterval in RepeatDraft.minuteOptions
        ) {
            savedInterval
        } else 1
        val weekDays = if (savedUnit == RepeatUnit.WEEK) {
            if (s.selectedWeekDays.isNotEmpty()) s.selectedWeekDays.toSet() else setOf(startDow)
        } else {
            emptySet()
        }

        val draft = RepeatDraft(
            tab = tab,
            dateOption = dateOption,
            selectedWeekDays = weekDays,
            timeUnit = timeUnit,
            hourInterval = hourInterval,
            minuteInterval = minuteInterval,
            endDate = if (savedUnit == null) null else (s.endDate ?: s.date),
            endTime = if (savedUnit == null) null else s.endTime
        )
        _formState.update {
            it.copy(
                showRepeatSheet = true,
                repeatDraft = draft,
                repeatError = null
            )
        }
    }

    fun onRepeatTabSelected(tab: RepeatTab) {
        val state = _formState.value
        val startDow = JalaliConverter.dayOfWeekIranian(state.date)
        updateDraft { draft ->
            if (tab == RepeatTab.NONE) {
                draft.copy(
                    tab = RepeatTab.NONE,
                    selectedWeekDays = emptySet(),
                    endDate = null,
                    endTime = null
                ).cleared()
            } else {
                val endDate = draft.endDate ?: state.endDate ?: state.date
                val weekDays = if (tab == RepeatTab.WEEK && draft.selectedWeekDays.isEmpty()) {
                    setOf(startDow)
                } else {
                    draft.selectedWeekDays
                }
                draft.copy(
                    tab = tab,
                    endDate = endDate,
                    selectedWeekDays = weekDays
                ).cleared()
            }
        }
    }

    fun onDateRepeatOptionSelected(option: DateRepeatOption) {
        updateDraft { it.copy(dateOption = option).cleared() }
    }

    fun onWeekDayToggled(day: Int) {
        if (day !in 0..6) return
        updateDraft { draft ->
            val updated = if (day in draft.selectedWeekDays) {
                draft.selectedWeekDays - day
            } else {
                draft.selectedWeekDays + day
            }
            draft.copy(selectedWeekDays = updated).cleared()
        }
    }

    fun onTimeUnitSelected(unit: RepeatUnit) {
        if (unit != RepeatUnit.HOUR && unit != RepeatUnit.MINUTE) return
        updateDraft { it.copy(timeUnit = unit).cleared() }
    }

    fun onHourIntervalSelected(interval: Int) {
        if (interval !in RepeatDraft.hourOptions) return
        updateDraft { it.copy(hourInterval = interval).cleared() }
    }

    fun onMinuteIntervalSelected(interval: Int) {
        if (interval !in RepeatDraft.minuteOptions) return
        updateDraft { it.copy(minuteInterval = interval).cleared() }
    }

    fun onRepeatEndDateChanged(endDate: ShamsiDate) {
        updateDraft { it.copy(endDate = endDate).cleared() }
    }

    fun onRepeatConfirm() {
        val state = _formState.value
        val draft = state.repeatDraft ?: return

        if (draft.tab == RepeatTab.NONE) {
            _formState.update {
                it.copy(
                    repeatUnit = null,
                    repeatInterval = null,
                    selectedWeekDays = emptyList(),
                    endDate = null,
                    endTime = null,
                    repeatError = null,
                    showRepeatSheet = false,
                    repeatDraft = null
                )
            }
            return
        }

        val validated = ReminderValidator.validateDraft(draft, state.date, state.time)
        if (validated.errorMessage != null) {
            _formState.update { it.copy(repeatDraft = validated) }
            return
        }

        val unit = validated.activeUnit ?: return
        val interval = if (unit == RepeatUnit.HOUR || unit == RepeatUnit.MINUTE) {
            validated.activeInterval
        } else {
            1
        }
        _formState.update {
            it.copy(
                repeatUnit = unit,
                repeatInterval = interval,
                selectedWeekDays = if (unit == RepeatUnit.WEEK) validated.selectedWeekDays.sorted() else emptyList(),
                endDate = validated.endDate,
                endTime = validated.endTime,
                repeatError = null,
                showRepeatSheet = false,
                repeatDraft = null
            )
        }
    }

    fun onRepeatCancel() {
        _formState.update { it.copy(showRepeatSheet = false, repeatDraft = null) }
    }

    // ------------------------- Submit / permission -------------------------

    fun onNotificationPermissionResult(granted: Boolean) {
        if (granted) {
            _formState.update { it.copy(permissionError = null) }
        }
    }

    fun submitReminder() {
        val state = _formState.value
        if (state.isSaving || state.saveSuccess) return

        val validation = ReminderValidator.validateForm(state)
        if (validation.hasErrors) {
            _formState.update {
                it.copy(
                    titleError = validation.titleError,
                    timeError = validation.timeError,
                    repeatError = validation.repeatError,
                    notificationMethodError = validation.notificationMethodError,
                    permissionError = null
                )
            }
            return
        }

        if (!canPostNotifications()) {
            _formState.update {
                it.copy(
                    titleError = null,
                    timeError = null,
                    repeatError = null,
                    notificationMethodError = null,
                    permissionError = ReminderValidator.PERMISSION_REQUIRED
                )
            }
            return
        }

        launchOperation {
            _formState.update {
                it.copy(
                    isSaving = true,
                    titleError = null,
                    timeError = null,
                    repeatError = null,
                    notificationMethodError = null,
                    permissionError = null
                )
            }

            val unit = state.repeatUnit
            val time = state.time ?: return@launchOperation
            val now = nowProvider()
            val existing = state.reminderId?.let { repository.getById(it) }

            val repeatType = unit?.repeatType ?: RepeatType.NONE
            val repeatInterval = when (unit) {
                null -> null
                RepeatUnit.HOUR, RepeatUnit.MINUTE -> state.repeatInterval
                else -> 1
            }
            val reminder = Reminder(
                id = existing?.id ?: 0L,
                title = state.title.trim(),
                description = state.description.trim(),
                date = state.date,
                time = time,
                repeatType = repeatType,
                repeatInterval = repeatInterval,
                repeatUnit = unit,
                selectedWeekDays = if (unit == RepeatUnit.WEEK) state.selectedWeekDays.sorted() else emptyList(),
                endDate = if (unit == null) null else state.endDate,
                endTime = if (unit == null) null else state.endTime,
                notificationMethod = state.notificationMethod,
                remindBefore = state.remindBefore.minutes,
                isEnabled = existing?.isEnabled ?: true,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now
            )

            val savedId = repository.save(reminder)
            val saved = reminder.copy(id = savedId)
            scheduler.schedule(saved)

            _formState.update {
                it.copy(
                    isSaving = false,
                    saveSuccess = true,
                    reminderId = savedId
                )
            }
        }
    }

    fun consumeSaveSuccess() {
        _formState.update { it.copy(saveSuccess = false) }
    }

    // ------------------------- Reminder list actions -------------------------

    fun onToggleReminder(reminder: Reminder, enabled: Boolean) {
        launchOperation {
            val updated = reminder.copy(isEnabled = enabled, updatedAt = nowProvider())
            repository.save(updated)
            if (enabled) {
                scheduler.schedule(updated)
            } else {
                scheduler.cancel(updated.id)
            }
        }
    }

    fun onDeleteReminder(reminder: Reminder) {
        launchOperation {
            scheduler.cancel(reminder.id)
            repository.delete(reminder)
        }
    }

    fun rescheduleAllReminders() {
        launchOperation {
            scheduler.rescheduleAll(repository.getAll())
        }
    }

    private fun launchOperation(block: suspend CoroutineScope.() -> Unit) {
        val scope = operationScope ?: viewModelScope
        scope.launch(block = block)
    }

    private fun updateDraft(transform: (RepeatDraft) -> RepeatDraft) {
        _formState.update { state ->
            val draft = state.repeatDraft ?: return@update state
            state.copy(repeatDraft = transform(draft))
        }
    }

    private fun RepeatDraft.cleared(): RepeatDraft {
        return copy(
            errorMessage = null,
            weekDaysError = null,
            endDateError = null,
            endTimeError = null
        )
    }

    class Factory(private val appContext: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (!modelClass.isAssignableFrom(ReminderViewModel::class.java)) {
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
            val dao = ReminderDatabase.getInstance(appContext).reminderDao()
            val repository = ReminderRepository(dao)
            val scheduler = AndroidReminderScheduler(appContext)
            return ReminderViewModel(
                repository = repository,
                scheduler = scheduler,
                canPostNotifications = { ReminderNotificationHelper.canPostNotifications(appContext) },
                operationScope = ReminderWorkScope.scope
            ) as T
        }
    }
}
