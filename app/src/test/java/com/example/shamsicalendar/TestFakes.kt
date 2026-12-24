package com.example.shamsicalendar

import com.example.shamsicalendar.data.prayer.DefaultPrayerTimesRepository
import com.example.shamsicalendar.data.prayer.PrayerTimesPreferences
import com.example.shamsicalendar.data.prayer.PrayerTimesRepository
import com.example.shamsicalendar.data.reminder.Reminder
import com.example.shamsicalendar.data.reminder.ReminderDao
import com.example.shamsicalendar.data.reminder.ReminderScheduler
import com.example.shamsicalendar.domain.model.ShamsiDate
import com.example.shamsicalendar.domain.prayer.PrayerCity
import com.example.shamsicalendar.domain.prayer.PrayerTime
import com.example.shamsicalendar.domain.reminder.RepeatCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import java.util.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    val dispatcher: TestDispatcher = UnconfinedTestDispatcher()
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

class FakeReminderDao : ReminderDao {
    private val state = MutableStateFlow<List<Reminder>>(emptyList())
    private var nextId = 1L

    override fun observeAll(): Flow<List<Reminder>> = state

    override suspend fun getAll(): List<Reminder> = state.value

    override suspend fun getById(id: Long): Reminder? = state.value.firstOrNull { it.id == id }

    override suspend fun insert(reminder: Reminder): Long {
        val id = if (reminder.id == 0L) nextId++ else reminder.id
        if (id >= nextId) nextId = id + 1
        val persisted = reminder.copy(id = id)
        state.value = state.value.filterNot { it.id == id } + persisted
        return id
    }

    override suspend fun update(reminder: Reminder) {
        state.value = state.value.map { if (it.id == reminder.id) reminder else it }
    }

    override suspend fun delete(reminder: Reminder) {
        state.value = state.value.filterNot { it.id == reminder.id }
    }
}

class FakeDayDetailsPreferences(
    var persistedExpanded: Boolean = true
) : com.example.shamsicalendar.data.calendar.DayDetailsPreferences {
    var setExpandedCalls = 0

    override fun isExpanded(): Boolean = persistedExpanded

    override fun setExpanded(isExpanded: Boolean) {
        persistedExpanded = isExpanded
        setExpandedCalls++
    }
}

class FakePrayerTimesPreferences(
    var persistedExpanded: Boolean = false,
    var cityId: String? = null
) : PrayerTimesPreferences {
    var setExpandedCalls = 0
    var setCityCalls = 0

    override fun isExpanded(): Boolean = persistedExpanded

    override fun setExpanded(isExpanded: Boolean) {
        persistedExpanded = isExpanded
        setExpandedCalls++
    }

    override fun getSelectedCityId(): String? = cityId

    override fun setSelectedCityId(cityId: String) {
        this.cityId = cityId
        setCityCalls++
    }
}

class CountingPrayerTimesRepository(
    private val delegate: PrayerTimesRepository = DefaultPrayerTimesRepository()
) : PrayerTimesRepository {
    val requests = mutableListOf<Pair<ShamsiDate, PrayerCity>>()

    override fun getPrayerTimes(date: ShamsiDate, city: PrayerCity): List<PrayerTime> {
        requests.add(date to city)
        return delegate.getPrayerTimes(date, city)
    }
}

class FailingPrayerTimesRepository : PrayerTimesRepository {
    override fun getPrayerTimes(date: ShamsiDate, city: PrayerCity): List<PrayerTime> {
        throw IllegalStateException("boom")
    }
}

/**
 * Test double that mirrors the real scheduler policy (enabled + future occurrence),
 * without touching Android's AlarmManager.
 */
class FakeReminderScheduler(
    private val timeZone: TimeZone,
    private val nowProvider: () -> Long
) : ReminderScheduler {

    val scheduled = mutableMapOf<Long, Reminder>()
    val scheduledAlarmAt = mutableMapOf<Long, Long>()
    val cancelCalls = mutableListOf<Long>()
    val rescheduleCalls = mutableListOf<List<Reminder>>()

    override fun schedule(reminder: Reminder) {
        val next = RepeatCalculator.nextAlarmAfter(reminder, null, nowProvider(), timeZone)
        if (next != null) {
            scheduled[reminder.id] = reminder
            scheduledAlarmAt[reminder.id] = next.second
        } else {
            scheduled.remove(reminder.id)
            scheduledAlarmAt.remove(reminder.id)
        }
    }

    override fun scheduleNext(reminder: Reminder, previousOccurrenceMs: Long) {
        val next = RepeatCalculator.nextAlarmAfter(reminder, previousOccurrenceMs, nowProvider(), timeZone)
        if (next != null) {
            scheduled[reminder.id] = reminder
            scheduledAlarmAt[reminder.id] = next.second
        } else {
            scheduled.remove(reminder.id)
            scheduledAlarmAt.remove(reminder.id)
        }
    }

    override fun cancel(reminderId: Long) {
        cancelCalls.add(reminderId)
        scheduled.remove(reminderId)
        scheduledAlarmAt.remove(reminderId)
    }

    override fun rescheduleAll(reminders: List<Reminder>) {
        rescheduleCalls.add(reminders)
        reminders.forEach { reminder ->
            if (reminder.isEnabled) {
                schedule(reminder)
            } else {
                scheduled.remove(reminder.id)
                scheduledAlarmAt.remove(reminder.id)
            }
        }
    }
}
