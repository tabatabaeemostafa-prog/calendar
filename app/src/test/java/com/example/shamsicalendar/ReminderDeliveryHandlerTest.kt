package com.example.shamsicalendar

import com.example.shamsicalendar.data.reminder.Reminder
import com.example.shamsicalendar.data.reminder.ReminderRepository
import com.example.shamsicalendar.data.reminder.RepeatType
import com.example.shamsicalendar.data.reminder.RepeatUnit
import com.example.shamsicalendar.domain.model.ShamsiDate
import com.example.shamsicalendar.domain.model.TimeOfDay
import com.example.shamsicalendar.domain.reminder.ReminderDeliveryHandler
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ReminderDeliveryHandlerTest {

    private val tehran: TimeZone = TimeZone.getTimeZone("Asia/Tehran")

    private lateinit var dao: FakeReminderDao
    private lateinit var repository: ReminderRepository
    private lateinit var scheduler: FakeReminderScheduler
    private lateinit var handler: ReminderDeliveryHandler
    private val notifications = mutableListOf<Reminder>()
    private var nowMs: Long = 0L

    private fun epoch(
        year: Int,
        month: Int,
        day: Int,
        hour: Int = 0,
        minute: Int = 0
    ): Long {
        val cal = Calendar.getInstance(tehran)
        cal.clear()
        cal.set(year, month - 1, day, hour, minute, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    @Before
    fun setUp() {
        nowMs = epoch(2026, 12, 22, 9, 0)
        dao = FakeReminderDao()
        repository = ReminderRepository(dao)
        scheduler = FakeReminderScheduler(tehran) { nowMs }
        notifications.clear()
        handler = ReminderDeliveryHandler(
            repository = repository,
            scheduler = scheduler,
            notifier = { reminder -> notifications.add(reminder) },
            timeZoneProvider = { tehran },
            nowProvider = { nowMs }
        )
    }

    private fun saveDailyReminder(
        time: TimeOfDay = TimeOfDay(9, 0),
        endDate: ShamsiDate? = ShamsiDate(1405, 10, 10),
        endTime: TimeOfDay? = null,
        enabled: Boolean = true
    ): Long = runBlocking {
        repository.save(
            Reminder(
                title = "دارو",
                description = "یک قرص",
                date = ShamsiDate(1405, 10, 1),
                time = time,
                repeatType = RepeatType.DATE,
                repeatInterval = 1,
                repeatUnit = RepeatUnit.DAY,
                endDate = endDate,
                endTime = endTime,
                isEnabled = enabled,
                createdAt = nowMs,
                updatedAt = nowMs
            )
        )
    }

    @Test
    fun `delivering due reminder creates local notification and schedules next occurrence`() {
        val id = saveDailyReminder()
        val occurrence = epoch(2026, 12, 22, 9, 0)

        runBlocking { handler.handle(id, occurrence) }

        val notified = notifications.single()
        assertEquals(id, notified.id)
        assertEquals("دارو", notified.title)
        assertEquals("یک قرص", notified.description)
        assertTrue(scheduler.cancelCalls.isEmpty())
        assertTrue(scheduler.scheduled.containsKey(id))
        assertEquals(
            epoch(2026, 12, 23, 9, 0),
            scheduler.scheduledAlarmAt[id]
        )
    }

    @Test
    fun `single-shot reminder is delivered once marked disabled and not rescheduled`() {
        val id = runBlocking {
            repository.save(
                Reminder(
                    title = "یک‌بار",
                    description = "",
                    date = ShamsiDate(1405, 10, 1),
                    time = TimeOfDay(9, 0),
                    repeatType = RepeatType.NONE,
                    repeatInterval = null,
                    repeatUnit = null,
                    selectedWeekDays = emptyList(),
                    endDate = null,
                    endTime = null,
                    isEnabled = true,
                    createdAt = nowMs,
                    updatedAt = nowMs
                )
            )
        }
        val occurrence = epoch(2026, 12, 22, 9, 0)

        runBlocking { handler.handle(id, occurrence) }

        val notified = notifications.single()
        assertEquals(id, notified.id)
        assertEquals("یک‌بار", notified.title)
        assertFalse(scheduler.scheduled.containsKey(id))
        assertTrue(id in scheduler.cancelCalls)

        val persisted = runBlocking { repository.getById(id) }
        assertFalse(persisted!!.isEnabled)
        assertNull(persisted.repeatUnit)
        assertNull(persisted.repeatInterval)
        assertNull(persisted.endDate)
        assertNull(persisted.endTime)

        // A duplicate/late delivery must not show another notification.
        runBlocking { handler.handle(id, occurrence) }
        assertEquals(1, notifications.size)
    }

    @Test
    fun `disabled reminder is not executed and any alarm is canceled`() {
        val id = saveDailyReminder(enabled = false)

        runBlocking { handler.handle(id, epoch(2026, 12, 22, 9, 0)) }

        assertTrue(notifications.isEmpty())
        assertFalse(scheduler.scheduled.containsKey(id))
        assertEquals(listOf(id), scheduler.cancelCalls)
    }

    @Test
    fun `expired reminder is not executed and any alarm is canceled`() {
        val id = saveDailyReminder(
            time = TimeOfDay(9, 0),
            endDate = ShamsiDate(1405, 10, 1),
            endTime = TimeOfDay(9, 0)
        )
        nowMs = epoch(2026, 12, 22, 10, 30)

        runBlocking { handler.handle(id, epoch(2026, 12, 22, 9, 0)) }

        assertTrue(notifications.isEmpty())
        assertFalse(scheduler.scheduled.containsKey(id))
        assertEquals(listOf(id), scheduler.cancelCalls)
    }

    @Test
    fun `deleted reminder is not executed and any alarm is canceled`() {
        val missingId = 42L

        runBlocking { handler.handle(missingId, epoch(2026, 12, 22, 9, 0)) }

        assertTrue(notifications.isEmpty())
        assertEquals(listOf(missingId), scheduler.cancelCalls)
    }
}
