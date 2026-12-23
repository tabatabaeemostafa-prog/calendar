package com.example.shamsicalendar.domain.reminder

import com.example.shamsicalendar.data.reminder.Reminder
import com.example.shamsicalendar.data.reminder.RepeatType
import com.example.shamsicalendar.data.reminder.RepeatUnit
import com.example.shamsicalendar.domain.model.GregorianDate
import com.example.shamsicalendar.domain.model.ShamsiDate
import com.example.shamsicalendar.domain.model.TimeOfDay
import com.example.shamsicalendar.domain.util.JalaliConverter
import java.util.Calendar
import java.util.TimeZone

/**
 * Pure recurrence calculations for reminders.
 *
 * All calculations follow the device time zone and the Jalali (Shamsi) calendar.
 * A reminder represents an infinite/periodic sequence of occurrences starting at
 * [Reminder.date] + [Reminder.time], bounded by [Reminder.endDate]/[Reminder.endTime].
 */
object RepeatCalculator {

    private const val DELIVERY_GRACE_MS = 60 * 60 * 1000L // 1 hour tolerance for late broadcasts

    fun occurrenceToEpochMillis(date: ShamsiDate, time: TimeOfDay, timeZone: TimeZone): Long {
        val gregorian = JalaliConverter.jalaliToGregorian(date)
        return gregorianDateTimeToEpochMillis(
            GregorianDate(gregorian.year, gregorian.month, gregorian.dayOfMonth),
            time.hour,
            time.minute,
            timeZone
        )
    }

    fun endOfDayEpochMillis(date: ShamsiDate, timeZone: TimeZone): Long {
        val gregorian = JalaliConverter.jalaliToGregorian(date)
        return gregorianDateTimeToEpochMillis(
            GregorianDate(gregorian.year, gregorian.month, gregorian.dayOfMonth),
            23,
            59,
            timeZone,
            second = 59,
            millisecond = 999
        )
    }

    fun epochMillisToShamsi(millis: Long, timeZone: TimeZone): ShamsiDate {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = millis }
        return JalaliConverter.gregorianToJalali(
            GregorianDate(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)
            )
        )
    }

    fun epochMillisToTime(millis: Long, timeZone: TimeZone): TimeOfDay {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = millis }
        return TimeOfDay(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
    }

    private fun gregorianDateTimeToEpochMillis(
        date: GregorianDate,
        hour: Int,
        minute: Int,
        timeZone: TimeZone,
        second: Int = 0,
        millisecond: Int = 0
    ): Long {
        val cal = Calendar.getInstance(timeZone)
        cal.clear()
        cal.set(date.year, date.month - 1, date.dayOfMonth, hour, minute, second)
        cal.set(Calendar.MILLISECOND, millisecond)
        return cal.timeInMillis
    }

    /**
     * Latest occurrence instant allowed by the reminder's end date/time.
     * If endDate is null there is no upper bound.
     */
    fun deadlineMillis(reminder: Reminder, timeZone: TimeZone): Long? {
        if (reminder.repeatType == RepeatType.NONE || reminder.repeatUnit == null) return null
        val endDate = reminder.endDate ?: return null
        val endTime = reminder.endTime
        return if (endTime != null) {
            occurrenceToEpochMillis(endDate, endTime, timeZone)
        } else {
            endOfDayEpochMillis(endDate, timeZone)
        }
    }

    /**
     * Returns the next occurrence strictly after [afterMs], or null if the reminder
     * is disabled, invalid, or has no occurrence after [afterMs] within its end bound.
     *
     * A reminder without repeat configuration (NONE) has exactly one occurrence:
     * its start date and time.
     */
    fun nextOccurrenceAfter(reminder: Reminder, afterMs: Long, timeZone: TimeZone): Long? {
        if (!reminder.isEnabled) return null
        val startMs = occurrenceToEpochMillis(reminder.date, reminder.time, timeZone)

        val repeatUnit = reminder.repeatUnit
        if (reminder.repeatType == RepeatType.NONE || repeatUnit == null) {
            return if (startMs > afterMs) startMs else null
        }

        val repeatInterval = reminder.repeatInterval ?: return null
        if (repeatInterval <= 0) return null

        val deadline = deadlineMillis(reminder, timeZone)
        if (deadline != null && afterMs >= deadline) return null

        val startJdn = jdn(reminder.date)

        val candidate = when (repeatUnit) {
            RepeatUnit.DAY -> nextByDays(reminder, startMs, startJdn, afterMs, timeZone)
            RepeatUnit.WEEK -> nextByWeek(reminder, startMs, startJdn, afterMs, timeZone)
            RepeatUnit.MONTH -> nextByMonths(reminder, startJdn, startMs, afterMs, timeZone)
            RepeatUnit.YEAR -> nextByYears(reminder, startMs, afterMs, timeZone)
            RepeatUnit.HOUR -> nextByFixedInterval(
                startMs = startMs,
                stepMs = repeatInterval * 3_600_000L,
                afterMs = afterMs
            )
            RepeatUnit.MINUTE -> nextByFixedInterval(
                startMs = startMs,
                stepMs = repeatInterval * 60_000L,
                afterMs = afterMs
            )
        } ?: return null

        if (candidate <= afterMs) return null
        if (deadline != null && candidate > deadline) return null
        return candidate
    }

    private fun nextByDays(
        reminder: Reminder,
        startMs: Long,
        startJdn: Long,
        afterMs: Long,
        timeZone: TimeZone
    ): Long? {
        val afterDate = epochMillisToShamsi(afterMs, timeZone)
        val afterJdn = jdn(afterDate)
        var offset = if (afterMs < startMs) 0L else maxOf(0L, afterJdn - startJdn - 1L)
        repeat(10) {
            val date = JalaliConverter.jdnToJalali(startJdn + offset)
            val candidate = occurrenceToEpochMillis(date, reminder.time, timeZone)
            if (candidate > afterMs) return candidate
            offset++
        }
        return null
    }

    private fun nextByWeek(
        reminder: Reminder,
        startMs: Long,
        startJdn: Long,
        afterMs: Long,
        timeZone: TimeZone
    ): Long? {
        val weekDays = reminder.selectedWeekDays.filter { it in 0..6 }.toSet()
        if (weekDays.isEmpty()) return null

        val afterDate = epochMillisToShamsi(afterMs, timeZone)
        val afterJdn = jdn(afterDate)
        var offset = if (afterMs < startMs) 0L else maxOf(0L, afterJdn - startJdn - 1L)
        repeat(21) {
            val jdn = startJdn + offset
            val dow = JalaliConverter.dayOfWeekIranianFromJdn(jdn)
            if (dow in weekDays) {
                val date = JalaliConverter.jdnToJalali(jdn)
                val candidate = occurrenceToEpochMillis(date, reminder.time, timeZone)
                if (candidate > afterMs) return candidate
            }
            offset++
        }
        return null
    }

    private fun nextByMonths(
        reminder: Reminder,
        startJdn: Long,
        startMs: Long,
        afterMs: Long,
        timeZone: TimeZone
    ): Long? {
        val startDate = reminder.date
        val startIndex = startDate.year * 12 + (startDate.month - 1)
        val targetIndex = if (afterMs < startMs) {
            startIndex
        } else {
            val afterDate = epochMillisToShamsi(afterMs, timeZone)
            (afterDate.year * 12 + (afterDate.month - 1)) - 1
        }
        var index = maxOf(startIndex, targetIndex)
        repeat(24) {
            val year = index / 12
            val month = index % 12 + 1
            val day = minOf(startDate.dayOfMonth, JalaliConverter.daysInJalaliMonth(year, month))
            val date = ShamsiDate(year, month, day)
            val candidate = occurrenceToEpochMillis(date, reminder.time, timeZone)
            if (candidate > afterMs) return candidate
            index++
        }
        return null
    }

    private fun nextByYears(
        reminder: Reminder,
        startMs: Long,
        afterMs: Long,
        timeZone: TimeZone
    ): Long? {
        val startDate = reminder.date
        val targetYear = if (afterMs < startMs) {
            startDate.year
        } else {
            epochMillisToShamsi(afterMs, timeZone).year - 1
        }
        var year = maxOf(startDate.year, targetYear)
        repeat(10) {
            val month = startDate.month
            val day = minOf(startDate.dayOfMonth, JalaliConverter.daysInJalaliMonth(year, month))
            val date = ShamsiDate(year, month, day)
            val candidate = occurrenceToEpochMillis(date, reminder.time, timeZone)
            if (candidate > afterMs) return candidate
            year++
        }
        return null
    }

    private fun nextByFixedInterval(startMs: Long, stepMs: Long, afterMs: Long): Long? {
        if (stepMs <= 0L) return null
        if (afterMs < startMs) return startMs
        val steps = (afterMs - startMs) / stepMs + 1L
        return try {
            Math.addExact(startMs, Math.multiplyExact(steps, stepMs))
        } catch (e: ArithmeticException) {
            null
        }
    }

    /**
     * Computes the next alarm instant for a reminder.
     *
     * @param afterOccurrenceMs when called after a previous occurrence was delivered,
     *        the next occurrence is strictly after that occurrence.
     * @param nowMs current device time; occurrences whose advanced alarm time is already
     *        in the past are skipped.
     * @return pair of (occurrenceEpochMs, alarmEpochMs), or null if nothing should be scheduled.
     */
    fun nextAlarmAfter(
        reminder: Reminder,
        afterOccurrenceMs: Long?,
        nowMs: Long,
        timeZone: TimeZone
    ): Pair<Long, Long>? {
        if (!reminder.isEnabled) return null
        val remindMs = reminder.remindBefore.coerceAtLeast(0) * 60_000L
        val threshold = maxOf(afterOccurrenceMs ?: Long.MIN_VALUE, nowMs + remindMs)
        val occurrence = nextOccurrenceAfter(reminder, threshold, timeZone) ?: return null
        val alarmAt = occurrence - remindMs
        if (alarmAt <= nowMs) return null
        return occurrence to alarmAt
    }

    /**
     * Reminders that still have a future occurrence and are enabled.
     * Used after device boot / app start to rebuild alarms.
     */
    fun remindersToSchedule(
        reminders: List<Reminder>,
        nowMs: Long,
        timeZone: TimeZone
    ): List<Reminder> {
        return reminders.filter { nextAlarmAfter(it, null, nowMs, timeZone) != null }
    }

    /**
     * Whether a delivered alarm should actually show a notification.
     * Disabled reminders and expired occurrences are skipped.
     */
    fun shouldDeliver(
        reminder: Reminder,
        occurrenceMs: Long?,
        nowMs: Long,
        timeZone: TimeZone
    ): Boolean {
        if (!reminder.isEnabled) return false
        val deadline = deadlineMillis(reminder, timeZone)
        if (occurrenceMs != null && deadline != null && occurrenceMs > deadline) return false
        if (deadline != null && nowMs > deadline + DELIVERY_GRACE_MS) return false
        return true
    }

    private fun jdn(date: ShamsiDate): Long {
        return JalaliConverter.jalaliToJdn(date.year, date.month, date.dayOfMonth)
    }
}
