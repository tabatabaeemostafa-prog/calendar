package com.example.shamsicalendar.data.repository

import com.example.shamsicalendar.data.local.HolidayLocalDataSource
import com.example.shamsicalendar.data.model.HolidayEvent
import com.example.shamsicalendar.domain.model.DayEvent
import com.example.shamsicalendar.domain.model.HolidayType
import com.example.shamsicalendar.domain.model.ShamsiDate

class HolidayRepository(
    private val localDataSource: HolidayLocalDataSource
) {
    @Volatile
    private var cache: Map<String, List<HolidayEvent>>? = null

    fun getEventsForDate(date: ShamsiDate): List<DayEvent> {
        val map = getOrLoad()
        val events = map[date.key()].orEmpty()
        return events.map { it.toDayEvent() }
    }

    fun hasDataForYear(year: Int): Boolean {
        if (!HolidayLocalDataSource.isSupportedYear(year)) return false
        val map = getOrLoad()
        return map.keys.any { it.startsWith("$year-") }
    }

    fun isSupportedYear(year: Int): Boolean = HolidayLocalDataSource.isSupportedYear(year)

    private fun getOrLoad(): Map<String, List<HolidayEvent>> {
        val existing = cache
        if (existing != null) return existing
        synchronized(this) {
            val again = cache
            if (again != null) return again
            val loaded = localDataSource.loadEvents().groupBy { it.key() }
            cache = loaded
            return loaded
        }
    }

    private fun HolidayEvent.toDayEvent(): DayEvent {
        val type = when (holidayType) {
            "official" -> HolidayType.OFFICIAL
            "weekly" -> HolidayType.WEEKLY
            else -> null
        }
        return DayEvent(
            title = title,
            isOfficial = isOfficial,
            isHoliday = isHoliday,
            holidayType = type
        )
    }
}
