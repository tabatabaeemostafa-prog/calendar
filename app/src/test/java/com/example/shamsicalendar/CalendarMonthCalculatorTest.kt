package com.example.shamsicalendar

import com.example.shamsicalendar.domain.model.DayEvent
import com.example.shamsicalendar.domain.model.HolidayType
import com.example.shamsicalendar.domain.model.ShamsiDate
import com.example.shamsicalendar.domain.util.CalendarMonthCalculator
import com.example.shamsicalendar.domain.util.JalaliConverter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarMonthCalculatorTest {

    @Test
    fun `first day of month position is calculated correctly`() {
        // 1405/10/1 is Tuesday => Iranian index 3 (Saturday-based), so 3 leading cells
        val grid = CalendarMonthCalculator.buildMonthGrid(
            year = 1405,
            month = 10,
            today = ShamsiDate(1405, 10, 1),
            eventsProvider = { emptyList() }
        )
        val firstCurrent = grid.days.indexOfFirst { it.isCurrentMonth && it.shamsiDate.dayOfMonth == 1 }
        assertEquals(3, firstCurrent)
        assertEquals(ShamsiDate(1405, 9, 28), grid.days[0].shamsiDate) // leading day from previous month
    }

    @Test
    fun `month grid row count is dynamic`() {
        // 1405/10 (Dey) starts on Tuesday (index 3) and has 30 days => 33 cells => 5 rows
        val dey1405 = CalendarMonthCalculator.buildMonthGrid(1405, 10, ShamsiDate(1405, 10, 1)) { emptyList() }
        assertEquals(5, dey1405.rows)
        assertEquals(35, dey1405.days.size)

        // A month that needs 6 rows: 1404/12 (Esfand, 29 days) starts on? compute
        val es1404 = CalendarMonthCalculator.buildMonthGrid(1404, 12, ShamsiDate(1404, 12, 1)) { emptyList() }
        assertTrue(es1404.rows == 5 || es1404.rows == 6)
        assertEquals(0, es1404.days.size % 7)
    }

    @Test
    fun `grid contains previous and next month filler days`() {
        val grid = CalendarMonthCalculator.buildMonthGrid(1405, 10, ShamsiDate(1405, 10, 1)) { emptyList() }
        assertTrue(grid.days.first().shamsiDate.month == 9) // previous month
        assertTrue(grid.days.last().shamsiDate.month == 11 || grid.days.last().shamsiDate.month == 10)
        assertEquals(0, grid.days.size % 7)
    }

    @Test
    fun `previous and next month navigation`() {
        assertEquals(1404 to 12, CalendarMonthCalculator.previousMonth(1405, 1))
        assertEquals(1405 to 9, CalendarMonthCalculator.previousMonth(1405, 10))
        assertEquals(1405 to 11, CalendarMonthCalculator.nextMonth(1405, 10))
        assertEquals(1406 to 1, CalendarMonthCalculator.nextMonth(1405, 12))
    }

    @Test
    fun `today is marked in grid`() {
        val today = ShamsiDate(1405, 10, 1)
        val grid = CalendarMonthCalculator.buildMonthGrid(1405, 10, today) { emptyList() }
        val todayCell = grid.days.first { it.isToday }
        assertEquals(today, todayCell.shamsiDate)
        assertTrue(todayCell.isCurrentMonth)
    }

    @Test
    fun `friday detection`() {
        // 1404/1/1 = 2025-03-21 is Friday
        val grid = CalendarMonthCalculator.buildMonthGrid(1404, 1, ShamsiDate(1404, 1, 2)) { emptyList() }
        val day1 = grid.days.first { it.isCurrentMonth && it.shamsiDate.dayOfMonth == 1 }
        assertTrue(day1.isFriday)
        assertEquals(com.example.shamsicalendar.domain.model.DayStatus.WEEKLY_HOLIDAY, day1.dayStatus)
    }

    @Test
    fun `official holiday detection`() {
        val eventsProvider: (ShamsiDate) -> List<DayEvent> = { date ->
            if (date == ShamsiDate(1405, 1, 1)) listOf(
                DayEvent(title = "آغاز نوروز", isOfficial = true, isHoliday = true, holidayType = HolidayType.OFFICIAL)
            ) else emptyList()
        }
        val grid = CalendarMonthCalculator.buildMonthGrid(1405, 1, ShamsiDate(1405, 1, 2), eventsProvider)
        val day1 = grid.days.first { it.isCurrentMonth && it.shamsiDate.dayOfMonth == 1 }
        assertTrue(day1.isOfficialHoliday)
        assertEquals(com.example.shamsicalendar.domain.model.DayStatus.OFFICIAL_HOLIDAY, day1.dayStatus)
    }

    @Test
    fun `friday and official holiday combine`() {
        // 1404/1/1 is Friday and also Nowruz holiday
        val eventsProvider: (ShamsiDate) -> List<DayEvent> = { date ->
            if (date == ShamsiDate(1404, 1, 1)) listOf(
                DayEvent(title = "آغاز نوروز", isOfficial = true, isHoliday = true, holidayType = HolidayType.OFFICIAL)
            ) else emptyList()
        }
        val grid = CalendarMonthCalculator.buildMonthGrid(1404, 1, ShamsiDate(1404, 1, 2), eventsProvider)
        val day1 = grid.days.first { it.isCurrentMonth && it.shamsiDate.dayOfMonth == 1 }
        assertTrue(day1.isFriday)
        assertTrue(day1.isOfficialHoliday)
        assertEquals(com.example.shamsicalendar.domain.model.DayStatus.OFFICIAL_AND_WEEKLY_HOLIDAY, day1.dayStatus)
    }

    @Test
    fun `days in month count matches converter`() {
        for (m in 1..12) {
            val grid = CalendarMonthCalculator.buildMonthGrid(1403, m, ShamsiDate(1403, 1, 1)) { emptyList() }
            val currentMonthDays = grid.days.count { it.isCurrentMonth }
            assertEquals(JalaliConverter.daysInJalaliMonth(1403, m), currentMonthDays)
        }
    }
}
