package com.example.shamsicalendar

import com.example.shamsicalendar.domain.model.GregorianDate
import com.example.shamsicalendar.domain.model.ShamsiDate
import com.example.shamsicalendar.domain.util.JalaliConverter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JalaliConverterTest {

    @Test
    fun `gregorian to shamsi - known reference dates`() {
        assertEquals(ShamsiDate(1405, 10, 1), JalaliConverter.gregorianToJalali(GregorianDate(2026, 12, 22)))
        assertEquals(ShamsiDate(1400, 1, 1), JalaliConverter.gregorianToJalali(GregorianDate(2021, 3, 21)))
        assertEquals(ShamsiDate(1401, 1, 1), JalaliConverter.gregorianToJalali(GregorianDate(2022, 3, 21)))
        assertEquals(ShamsiDate(1402, 1, 1), JalaliConverter.gregorianToJalali(GregorianDate(2023, 3, 21)))
        assertEquals(ShamsiDate(1403, 1, 1), JalaliConverter.gregorianToJalali(GregorianDate(2024, 3, 20)))
        assertEquals(ShamsiDate(1404, 1, 1), JalaliConverter.gregorianToJalali(GregorianDate(2025, 3, 21)))
        assertEquals(ShamsiDate(1404, 12, 29), JalaliConverter.gregorianToJalali(GregorianDate(2026, 3, 20)))
    }

    @Test
    fun `shamsi to gregorian - known reference dates`() {
        assertEquals(GregorianDate(2026, 12, 22), JalaliConverter.jalaliToGregorian(ShamsiDate(1405, 10, 1)))
        assertEquals(GregorianDate(2021, 3, 21), JalaliConverter.jalaliToGregorian(ShamsiDate(1400, 1, 1)))
        assertEquals(GregorianDate(2024, 3, 20), JalaliConverter.jalaliToGregorian(ShamsiDate(1403, 1, 1)))
        assertEquals(GregorianDate(2025, 3, 20), JalaliConverter.jalaliToGregorian(ShamsiDate(1403, 12, 30)))
        assertEquals(GregorianDate(2026, 3, 20), JalaliConverter.jalaliToGregorian(ShamsiDate(1404, 12, 29)))
        assertEquals(GregorianDate(2025, 3, 21), JalaliConverter.jalaliToGregorian(ShamsiDate(1404, 1, 1)))
    }

    @Test
    fun `round trip conversion is stable`() {
        val samples = listOf(
            ShamsiDate(1400, 1, 1),
            ShamsiDate(1403, 12, 30),
            ShamsiDate(1404, 6, 31),
            ShamsiDate(1405, 10, 1),
            ShamsiDate(1410, 7, 15)
        )
        for (sh in samples) {
            val g = JalaliConverter.jalaliToGregorian(sh)
            val back = JalaliConverter.gregorianToJalali(g)
            assertEquals(sh, back)
        }
    }

    @Test
    fun `leap year detection`() {
        assertTrue(JalaliConverter.isJalaliLeapYear(1399))
        assertTrue(JalaliConverter.isJalaliLeapYear(1403))
        assertTrue(JalaliConverter.isJalaliLeapYear(1408))
        assertFalse(JalaliConverter.isJalaliLeapYear(1400))
        assertFalse(JalaliConverter.isJalaliLeapYear(1401))
        assertFalse(JalaliConverter.isJalaliLeapYear(1402))
        assertFalse(JalaliConverter.isJalaliLeapYear(1404))
        assertFalse(JalaliConverter.isJalaliLeapYear(1405))
    }

    @Test
    fun `days in month`() {
        // 31-day months
        for (m in 1..6) {
            assertEquals(31, JalaliConverter.daysInJalaliMonth(1404, m))
        }
        // 30-day months
        for (m in 7..11) {
            assertEquals(30, JalaliConverter.daysInJalaliMonth(1404, m))
        }
        // Esfand non-leap
        assertEquals(29, JalaliConverter.daysInJalaliMonth(1404, 12))
        // Esfand leap
        assertEquals(30, JalaliConverter.daysInJalaliMonth(1403, 12))
    }

    @Test
    fun `day of week - iranian`() {
        // 1405/10/1 = 2026-12-22 is Tuesday => Iranian index 3 (Sat=0,Sun=1,Mon=2,Tue=3,...,Fri=6)
        assertEquals(3, JalaliConverter.dayOfWeekIranian(ShamsiDate(1405, 10, 1)))
        // 1404/1/1 = 2025-03-21 is Friday => 6
        assertEquals(6, JalaliConverter.dayOfWeekIranian(ShamsiDate(1404, 1, 1)))
        // 1403/1/1 = 2024-03-20 is Wednesday => 4
        assertEquals(4, JalaliConverter.dayOfWeekIranian(ShamsiDate(1403, 1, 1)))
    }

    @Test
    fun `gregorian day of week iranian`() {
        // 2026-12-22 is Tuesday
        assertEquals(3, JalaliConverter.dayOfWeekIranian(GregorianDate(2026, 12, 22)))
        // 2026-12-25 is Friday
        assertEquals(6, JalaliConverter.dayOfWeekIranian(GregorianDate(2026, 12, 25)))
    }
}
