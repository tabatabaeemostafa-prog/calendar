package com.example.shamsicalendar

import com.example.shamsicalendar.data.local.HolidayLocalDataSource
import com.example.shamsicalendar.data.model.HolidayEvent
import com.example.shamsicalendar.data.repository.HolidayRepository
import com.example.shamsicalendar.domain.model.HolidayType
import com.example.shamsicalendar.domain.model.ShamsiDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HolidayRepositoryTest {

    private val sampleJson = """
        {
          "metadata": {"supported_years": "1400-1410"},
          "events": [
            {
              "year": 1405,
              "month": 1,
              "day": 1,
              "title": "آغاز نوروز",
              "isOfficial": true,
              "isHoliday": true,
              "holidayType": "official",
              "gregorianDate": "2026-03-21"
            },
            {
              "year": 1405,
              "month": 1,
              "day": 6,
              "title": "روز امید و شادباش‌نویسی",
              "isOfficial": false,
              "isHoliday": false,
              "holidayType": null,
              "gregorianDate": null
            }
          ]
        }
    """.trimIndent()

    @Test
    fun `parse events from json`() {
        val events = HolidayLocalDataSource.parseEvents(sampleJson)
        assertEquals(2, events.size)
        assertEquals("آغاز نوروز", events[0].title)
        assertTrue(events[0].isHoliday)
        assertEquals("official", events[0].holidayType)
    }

    @Test
    fun `repository returns events for a date`() {
        val repo = repositoryFromJson(sampleJson)
        val events = repo.getEventsForDate(ShamsiDate(1405, 1, 1))
        assertEquals(1, events.size)
        assertEquals("آغاز نوروز", events[0].title)
        assertTrue(events[0].isHoliday)
        assertEquals(HolidayType.OFFICIAL, events[0].holidayType)
    }

    @Test
    fun `repository returns empty list when no event exists`() {
        val repo = repositoryFromJson(sampleJson)
        val events = repo.getEventsForDate(ShamsiDate(1405, 1, 2))
        assertTrue(events.isEmpty())
    }

    @Test
    fun `supported year range behavior`() {
        val repo = repositoryFromJson(sampleJson)
        assertTrue(repo.isSupportedYear(1400))
        assertTrue(repo.isSupportedYear(1410))
        assertFalse(repo.isSupportedYear(1399))
        assertFalse(repo.isSupportedYear(1411))
    }

    @Test
    fun `no events for unsupported year returns empty without crash`() {
        val repo = repositoryFromJson(sampleJson)
        val events = repo.getEventsForDate(ShamsiDate(1390, 1, 1))
        assertTrue(events.isEmpty())
        assertFalse(repo.isSupportedYear(1390))
    }

    private fun repositoryFromJson(json: String): HolidayRepository {
        val fakeDataSource = object : HolidayLocalDataSource {
            override fun loadEvents(): List<HolidayEvent> = HolidayLocalDataSource.parseEvents(json)
        }
        return HolidayRepository(fakeDataSource)
    }
}
