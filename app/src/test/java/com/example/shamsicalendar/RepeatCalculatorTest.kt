package com.example.shamsicalendar

import com.example.shamsicalendar.data.reminder.Reminder
import com.example.shamsicalendar.data.reminder.RepeatType
import com.example.shamsicalendar.data.reminder.RepeatUnit
import com.example.shamsicalendar.domain.model.ShamsiDate
import com.example.shamsicalendar.domain.model.TimeOfDay
import com.example.shamsicalendar.domain.reminder.RepeatCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class RepeatCalculatorTest {

    private val tehran: TimeZone = TimeZone.getTimeZone("Asia/Tehran")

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

    private fun reminder(
        unit: RepeatUnit,
        interval: Int = 1,
        date: ShamsiDate = ShamsiDate(1405, 10, 1),
        time: TimeOfDay = TimeOfDay(9, 0),
        weekDays: List<Int> = emptyList(),
        endDate: ShamsiDate? = ShamsiDate(1405, 10, 10),
        endTime: TimeOfDay? = null,
        remindBefore: Int = 0,
        enabled: Boolean = true,
        id: Long = 1L
    ) = Reminder(
        id = id,
        title = "یادآوری",
        description = "",
        date = date,
        time = time,
        repeatType = unit.repeatType,
        repeatInterval = interval,
        repeatUnit = unit,
        selectedWeekDays = weekDays,
        endDate = endDate,
        endTime = endTime,
        remindBefore = remindBefore,
        isEnabled = enabled
    )

    private fun singleShotReminder(
        enabled: Boolean = true,
        remindBefore: Int = 0,
        id: Long = 9L
    ) = Reminder(
        id = id,
        title = "یادآوری یک‌باره",
        description = "",
        date = ShamsiDate(1405, 10, 1),
        time = TimeOfDay(9, 0),
        repeatType = RepeatType.NONE,
        repeatInterval = null,
        repeatUnit = null,
        selectedWeekDays = emptyList(),
        endDate = null,
        endTime = null,
        remindBefore = remindBefore,
        isEnabled = enabled
    )

    @Test
    fun `converts Jalali date and time with device time zone`() {
        val ms = RepeatCalculator.occurrenceToEpochMillis(
            ShamsiDate(1405, 10, 1),
            TimeOfDay(9, 0),
            tehran
        )
        assertEquals(epoch(2026, 12, 22, 9, 0), ms)
        assertEquals(ShamsiDate(1405, 10, 1), RepeatCalculator.epochMillisToShamsi(ms, tehran))
        assertEquals(TimeOfDay(9, 0), RepeatCalculator.epochMillisToTime(ms, tehran))
    }

    @Test
    fun `daily reminder triggers every day at same time`() {
        val r = reminder(RepeatUnit.DAY, endDate = ShamsiDate(1405, 10, 5))
        val first = RepeatCalculator.nextOccurrenceAfter(r, epoch(2026, 12, 21, 0, 0), tehran)
        assertEquals(epoch(2026, 12, 22, 9, 0), first)

        val second = RepeatCalculator.nextOccurrenceAfter(r, epoch(2026, 12, 22, 10, 0), tehran)
        assertEquals(epoch(2026, 12, 23, 9, 0), second)
    }

    @Test
    fun `daily reminder includes end date and stops after it`() {
        val r = reminder(RepeatUnit.DAY, endDate = ShamsiDate(1405, 10, 3))
        assertEquals(
            epoch(2026, 12, 24, 9, 0),
            RepeatCalculator.nextOccurrenceAfter(r, epoch(2026, 12, 23, 10, 0), tehran)
        )
        assertNull(
            RepeatCalculator.nextOccurrenceAfter(r, epoch(2026, 12, 24, 9, 0), tehran)
        )
    }

    @Test
    fun `weekly reminder supports multiple selected days`() {
        // 1405/10/1 is Tuesday (3), 1405/10/5 is Saturday (0)
        val r = reminder(
            unit = RepeatUnit.WEEK,
            weekDays = listOf(0, 3),
            endDate = ShamsiDate(1405, 10, 10)
        )
        assertEquals(
            epoch(2026, 12, 22, 9, 0),
            RepeatCalculator.nextOccurrenceAfter(r, epoch(2026, 12, 22, 8, 0), tehran)
        )
        assertEquals(
            epoch(2026, 12, 26, 9, 0),
            RepeatCalculator.nextOccurrenceAfter(r, epoch(2026, 12, 22, 9, 0), tehran)
        )
        assertEquals(
            epoch(2026, 12, 29, 9, 0),
            RepeatCalculator.nextOccurrenceAfter(r, epoch(2026, 12, 26, 9, 0), tehran)
        )
    }

    @Test
    fun `weekly reminder with no selected day has no occurrence`() {
        val r = reminder(RepeatUnit.WEEK, weekDays = emptyList())
        assertNull(RepeatCalculator.nextOccurrenceAfter(r, epoch(2026, 12, 21, 0, 0), tehran))
    }

    @Test
    fun `monthly reminder repeats on same day of month`() {
        val r = reminder(RepeatUnit.MONTH, endDate = ShamsiDate(1406, 1, 1))
        val next = RepeatCalculator.nextOccurrenceAfter(r, epoch(2026, 12, 22, 10, 0), tehran)
        assertEquals(epoch(2027, 1, 21, 9, 0), next)
        assertEquals(ShamsiDate(1405, 11, 1), RepeatCalculator.epochMillisToShamsi(next!!, tehran))

        val next2 = RepeatCalculator.nextOccurrenceAfter(r, next, tehran)
        assertEquals(epoch(2027, 2, 20, 9, 0), next2)
        assertEquals(ShamsiDate(1405, 12, 1), RepeatCalculator.epochMillisToShamsi(next2!!, tehran))
    }

    @Test
    fun `monthly reminder clamps day to shorter month`() {
        val start = ShamsiDate(1405, 6, 31) // Shahrivar has 31 days
        val r = reminder(
            RepeatUnit.MONTH,
            date = start,
            endDate = ShamsiDate(1405, 8, 1)
        )
        val startMs = RepeatCalculator.occurrenceToEpochMillis(start, TimeOfDay(9, 0), tehran)
        val next = RepeatCalculator.nextOccurrenceAfter(r, startMs, tehran)
        assertNotNull(next)
        assertEquals(ShamsiDate(1405, 7, 30), RepeatCalculator.epochMillisToShamsi(next!!, tehran))
    }

    @Test
    fun `yearly reminder repeats on same month and day next year`() {
        val r = reminder(RepeatUnit.YEAR, endDate = ShamsiDate(1407, 10, 1))
        val next = RepeatCalculator.nextOccurrenceAfter(r, epoch(2026, 12, 22, 10, 0), tehran)
        assertEquals(epoch(2027, 12, 22, 9, 0), next)
        assertEquals(ShamsiDate(1406, 10, 1), RepeatCalculator.epochMillisToShamsi(next!!, tehran))

        val last = RepeatCalculator.nextOccurrenceAfter(r, next, tehran)
        assertEquals(ShamsiDate(1407, 10, 1), RepeatCalculator.epochMillisToShamsi(last!!, tehran))
        assertNull(RepeatCalculator.nextOccurrenceAfter(r, last, tehran))
    }

    @Test
    fun `hourly reminder repeats by hour interval and honors end time`() {
        val r = reminder(
            RepeatUnit.HOUR,
            interval = 2,
            endDate = ShamsiDate(1405, 10, 1),
            endTime = TimeOfDay(12, 0)
        )
        assertEquals(
            epoch(2026, 12, 22, 11, 0),
            RepeatCalculator.nextOccurrenceAfter(r, epoch(2026, 12, 22, 9, 30), tehran)
        )
        assertEquals(
            epoch(2026, 12, 22, 11, 0),
            RepeatCalculator.nextOccurrenceAfter(r, epoch(2026, 12, 22, 10, 0), tehran)
        )
        assertNull(RepeatCalculator.nextOccurrenceAfter(r, epoch(2026, 12, 22, 11, 0), tehran))
    }

    @Test
    fun `minute reminder repeats by minute interval and honors end time`() {
        val r = reminder(
            RepeatUnit.MINUTE,
            interval = 30,
            endDate = ShamsiDate(1405, 10, 1),
            endTime = TimeOfDay(10, 0)
        )
        assertEquals(
            epoch(2026, 12, 22, 9, 30),
            RepeatCalculator.nextOccurrenceAfter(r, epoch(2026, 12, 22, 9, 0), tehran)
        )
        assertEquals(
            epoch(2026, 12, 22, 10, 0),
            RepeatCalculator.nextOccurrenceAfter(r, epoch(2026, 12, 22, 9, 30), tehran)
        )
        assertNull(RepeatCalculator.nextOccurrenceAfter(r, epoch(2026, 12, 22, 10, 0), tehran))
    }

    @Test
    fun `occurrence exactly at end time is allowed`() {
        val r = reminder(
            RepeatUnit.DAY,
            endDate = ShamsiDate(1405, 10, 1),
            endTime = TimeOfDay(9, 0)
        )
        assertEquals(
            epoch(2026, 12, 22, 9, 0),
            RepeatCalculator.nextOccurrenceAfter(r, epoch(2026, 12, 22, 8, 59), tehran)
        )
        assertNull(RepeatCalculator.nextOccurrenceAfter(r, epoch(2026, 12, 22, 9, 0), tehran))
    }

    @Test
    fun `end time earlier than start time on same day has no occurrence`() {
        val r = reminder(
            RepeatUnit.DAY,
            endDate = ShamsiDate(1405, 10, 1),
            endTime = TimeOfDay(8, 0)
        )
        assertNull(RepeatCalculator.nextOccurrenceAfter(r, epoch(2026, 12, 21, 0, 0), tehran))
    }

    @Test
    fun `reminder with end date before start date has no occurrence`() {
        val r = reminder(
            RepeatUnit.DAY,
            date = ShamsiDate(1405, 10, 5),
            endDate = ShamsiDate(1405, 10, 1)
        )
        assertNull(RepeatCalculator.nextOccurrenceAfter(r, epoch(2026, 12, 21, 0, 0), tehran))
    }

    @Test
    fun `disabled reminder is never scheduled or executed`() {
        val r = reminder(RepeatUnit.DAY, enabled = false)
        assertNull(RepeatCalculator.nextOccurrenceAfter(r, epoch(2026, 12, 21, 0, 0), tehran))
        assertNull(
            RepeatCalculator.nextAlarmAfter(r, null, epoch(2026, 12, 22, 10, 0), tehran)
        )
    }

    @Test
    fun `expired reminder is not scheduled`() {
        val r = reminder(
            RepeatUnit.DAY,
            endDate = ShamsiDate(1405, 10, 1),
            endTime = TimeOfDay(9, 0)
        )
        val now = epoch(2026, 12, 22, 10, 0)
        assertNull(RepeatCalculator.nextAlarmAfter(r, null, now, tehran))
        assertTrue(
            RepeatCalculator.remindersToSchedule(
                listOf(r),
                now,
                tehran
            ).isEmpty()
        )
    }

    @Test
    fun `remind before shifts alarm time and skips past alarm moments`() {
        val r = reminder(
            RepeatUnit.DAY,
            date = ShamsiDate(1405, 10, 2), // 2026-12-23 09:00
            endDate = ShamsiDate(1405, 10, 10),
            remindBefore = 60
        )
        val now = epoch(2026, 12, 22, 10, 0)
        val next = RepeatCalculator.nextAlarmAfter(r, null, now, tehran)
        assertNotNull(next)
        assertEquals(epoch(2026, 12, 23, 9, 0), next!!.first)
        assertEquals(epoch(2026, 12, 23, 8, 0), next.second)

        // Only 30 minutes before the occurrence: the 1-hour-before alarm moment already passed,
        // so the next day's occurrence is used instead.
        val later = epoch(2026, 12, 23, 8, 30)
        val nextLater = RepeatCalculator.nextAlarmAfter(r, null, later, tehran)
        assertNotNull(nextLater)
        assertEquals(epoch(2026, 12, 24, 9, 0), nextLater!!.first)
        assertEquals(epoch(2026, 12, 24, 8, 0), nextLater.second)
    }

    @Test
    fun `next alarm after delivered occurrence advances to next occurrence`() {
        val r = reminder(RepeatUnit.DAY, endDate = ShamsiDate(1405, 10, 10))
        val delivered = epoch(2026, 12, 22, 9, 0)
        val next = RepeatCalculator.nextAlarmAfter(r, delivered, delivered, tehran)
        assertNotNull(next)
        assertEquals(epoch(2026, 12, 23, 9, 0), next!!.first)
        assertEquals(epoch(2026, 12, 23, 9, 0), next.second)
    }

    @Test
    fun `reschedule list keeps only enabled reminders with future occurrence`() {
        val now = epoch(2026, 12, 22, 10, 0)
        val active = reminder(RepeatUnit.DAY, id = 1L, endDate = ShamsiDate(1405, 10, 10))
        val disabled = reminder(RepeatUnit.DAY, id = 2L, enabled = false, endDate = ShamsiDate(1405, 10, 10))
        val expired = reminder(
            RepeatUnit.DAY,
            id = 3L,
            endDate = ShamsiDate(1405, 10, 1),
            endTime = TimeOfDay(9, 0)
        )
        val result = RepeatCalculator.remindersToSchedule(listOf(active, disabled, expired), now, tehran)
        assertEquals(listOf(1L), result.map { it.id })
    }

    @Test
    fun `reminder without repeat triggers exactly once and never reschedules`() {
        val r = singleShotReminder()
        val start = epoch(2026, 12, 22, 9, 0)

        // Before the occurrence: the single occurrence is the start instant.
        val first = RepeatCalculator.nextOccurrenceAfter(r, start - 60_000L, tehran)
        assertEquals(start, first)

        // At/after the occurrence: no further occurrence.
        assertNull(RepeatCalculator.nextOccurrenceAfter(r, start, tehran))
        assertNull(RepeatCalculator.nextOccurrenceAfter(r, start + 60_000L, tehran))
        assertNull(RepeatCalculator.nextAlarmAfter(r, start, start, tehran))

        // Scheduling before occurrence produces one alarm at the start time.
        val nowBefore = epoch(2026, 12, 22, 8, 0)
        val next = RepeatCalculator.nextAlarmAfter(r, null, nowBefore, tehran)
        assertNotNull(next)
        assertEquals(start, next!!.first)
        assertEquals(start, next.second)

        // After the start time it is considered past and not scheduled again.
        assertNull(RepeatCalculator.nextAlarmAfter(r, null, start, tehran))
        assertTrue(
            RepeatCalculator.remindersToSchedule(listOf(r), start, tehran).isEmpty()
        )
    }

    @Test
    fun `single-shot reminder ignores end bounds and is deliverable once`() {
        val r = singleShotReminder().copy(
            endDate = ShamsiDate(1405, 9, 1),
            endTime = TimeOfDay(8, 0)
        )
        val start = epoch(2026, 12, 22, 9, 0)
        assertEquals(start, RepeatCalculator.nextOccurrenceAfter(r, start - 1, tehran))
        assertTrue(RepeatCalculator.shouldDeliver(r, start, start, tehran))
        assertTrue(!RepeatCalculator.shouldDeliver(r.copy(isEnabled = false), start, start, tehran))
    }

    @Test
    fun `should deliver skips disabled and expired occurrences`() {
        val r = reminder(
            RepeatUnit.DAY,
            endDate = ShamsiDate(1405, 10, 1),
            endTime = TimeOfDay(9, 0)
        )
        val occurrence = epoch(2026, 12, 22, 9, 0)
        assertTrue(RepeatCalculator.shouldDeliver(r, occurrence, occurrence, tehran))
        assertTrue(!RepeatCalculator.shouldDeliver(r.copy(isEnabled = false), occurrence, occurrence, tehran))
        // Occurrence after deadline
        assertTrue(!RepeatCalculator.shouldDeliver(r, epoch(2026, 12, 22, 9, 1), occurrence, tehran))
        // Alarm delivered long after the reminder expired
        assertTrue(!RepeatCalculator.shouldDeliver(r, occurrence, epoch(2026, 12, 22, 11, 0), tehran))
    }
}
