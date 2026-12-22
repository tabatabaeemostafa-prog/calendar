package com.example.shamsicalendar

import com.example.shamsicalendar.data.local.HolidayLocalDataSource
import com.example.shamsicalendar.data.repository.HolidayRepository
import com.example.shamsicalendar.domain.model.HolidayType
import com.example.shamsicalendar.domain.model.ShamsiDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class HolidayDatasetTest {

    private val events by lazy {
        HolidayLocalDataSource.parseEvents(File("src/main/assets/holidays.json").readText(Charsets.UTF_8))
    }

    private val repository by lazy {
        HolidayRepository(object : HolidayLocalDataSource {
            override fun loadEvents() = events
        })
    }

    @Test
    fun `dataset covers all supported years`() {
        for (year in 1400..1410) {
            assertTrue("Year $year should have events", events.any { it.year == year })
        }
    }

    @Test
    fun `2 dey 1405 is official holiday for Imam Ali birth and Fathers Day`() {
        val list = repository.getEventsForDate(ShamsiDate(1405, 10, 2))
        assertTrue(list.any { it.isHoliday && it.holidayType == HolidayType.OFFICIAL })
        assertTrue(list.any { it.title.contains("ولادت امام علی") && it.title.contains("روز پدر") })
    }

    @Test
    fun `friday is not stored as an event title`() {
        // Friday is handled by calendar logic; dataset should not duplicate it as an occasion
        val fridayWord = "\u062c\u0645\u0639\u0647"
        assertTrue(events.none { it.title == fridayWord })
    }

    @Test
    fun `holiday records are well formed`() {
        for (e in events) {
            assertTrue(e.month in 1..12)
            assertTrue(e.day in 1..31)
            assertTrue(e.title.isNotBlank())
            if (e.isHoliday) {
                assertEquals("official", e.holidayType)
            } else {
                assertFalse(e.isHoliday)
                assertEquals(null, e.holidayType)
            }
        }
    }
}
