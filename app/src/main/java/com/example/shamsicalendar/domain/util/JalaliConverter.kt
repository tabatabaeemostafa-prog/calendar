package com.example.shamsicalendar.domain.util

import com.example.shamsicalendar.domain.model.GregorianDate
import com.example.shamsicalendar.domain.model.ShamsiDate
import kotlin.math.floor

/**
 * Converts between Jalali (Shamsi) and Gregorian calendars.
 *
 * Implementation is based on the widely used Julian Day Number (JDN) algorithm
 * for the Jalali calendar (33-year cycle), compatible with the algorithm used by
 * the popular "jalaali-js" reference implementation and common Iranian calendar tools.
 *
 * References:
 * - https://github.com/jalaali/jalaali-js (algorithmic reference)
 * - Kazimierz Borkowski, "Persian calendar for 3000 years"
 */
object JalaliConverter {

    fun jalaliToGregorian(date: ShamsiDate): GregorianDate {
        return jdnToGregorian(jalaliToJdn(date.year, date.month, date.dayOfMonth))
    }

    fun gregorianToJalali(date: GregorianDate): ShamsiDate {
        return jdnToJalali(gregorianToJdn(date.year, date.month, date.dayOfMonth))
    }

    fun isJalaliLeapYear(year: Int): Boolean {
        return jalaliCalendarInfo(year).leap
    }

    /**
     * Returns the number of days in a Jalali month.
     */
    fun daysInJalaliMonth(year: Int, month: Int): Int {
        return when (month) {
            in 1..6 -> 31
            in 7..11 -> 30
            12 -> if (isJalaliLeapYear(year)) 30 else 29
            else -> throw IllegalArgumentException("Invalid Jalali month: $month")
        }
    }

    /**
     * Day of week for a Jalali date.
     * Returns 0 = Saturday, 1 = Sunday, ..., 6 = Friday (Iranian week).
     */
    fun dayOfWeekIranian(date: ShamsiDate): Int {
        val jdn = jalaliToJdn(date.year, date.month, date.dayOfMonth)
        return dayOfWeekIranianFromJdn(jdn)
    }

    /**
     * Day of week for a Gregorian date in Iranian convention.
     * Returns 0 = Saturday, 1 = Sunday, ..., 6 = Friday.
     */
    fun dayOfWeekIranian(date: GregorianDate): Int {
        val jdn = gregorianToJdn(date.year, date.month, date.dayOfMonth)
        return dayOfWeekIranianFromJdn(jdn)
    }

    fun dayOfWeekIranianFromJdn(jdn: Long): Int {
        // JDN 0 was a Monday, so JDN % 7 gives 0=Monday..6=Sunday
        val gregorianDow = Math.floorMod(jdn, 7) // 0=Mon,...,6=Sun
        // Map to Iranian: 0=Sat,1=Sun,2=Mon,3=Tue,4=Wed,5=Thu,6=Fri
        return when (gregorianDow.toInt()) {
            0 -> 2 // Mon
            1 -> 3 // Tue
            2 -> 4 // Wed
            3 -> 5 // Thu
            4 -> 6 // Fri
            5 -> 0 // Sat
            6 -> 1 // Sun
            else -> 0
        }
    }

    // ---------------------- JDN conversions ----------------------

    internal fun gregorianToJdn(gy: Int, gm: Int, gd: Int): Long {
        val a = (14 - gm) / 12
        val y = gy + 4800 - a
        val m = gm + 12 * a - 3
        return gd + (153 * m + 2) / 5 + 365L * y + y / 4 - y / 100 + y / 400 - 32045
    }

    internal fun jdnToGregorian(jdn: Long): GregorianDate {
        val j = jdn + 32044
        val g = j / 146097
        val dg = j % 146097
        val c = ((dg / 36524 + 1) * 3) / 4
        val dc = dg - c * 36524
        val b = dc / 1461
        val db = dc % 1461
        val a = ((db / 365 + 1) * 3) / 4
        val da = db - a * 365
        val y = g * 400 + c * 100 + b * 4 + a
        val m = (da * 5 + 308) / 153 - 2
        val d = da - ((m + 4) * 153) / 5 + 122
        val year = (y - 4800 + (m + 2) / 12).toInt()
        val month = ((m + 2) % 12 + 1).toInt()
        val day = (d + 1).toInt()
        return GregorianDate(year, month, day)
    }

    internal fun jalaliToJdn(jy: Int, jm: Int, jd: Int): Long {
        val r = jalaliCalendarInfo(jy)
        return gregorianToJdn(r.gy, 3, r.march) + (jm - 1) * 31L - (jm / 7) * (jm - 7) + jd - 1
    }

    internal fun jdnToJalali(jdn: Long): ShamsiDate {
        val gy = jdnToGregorian(jdn).year
        var jy = gy - 621
        val r = jalaliCalendarInfo(jy)
        val jdn1f = gregorianToJdn(gy, 3, r.march)
        var k = jdn - jdn1f
        if (k >= 0) {
            if (k <= 185) {
                val jm = 1 + (k / 31).toInt()
                val jd = (k % 31).toInt() + 1
                return ShamsiDate(jy, jm, jd)
            } else {
                k -= 186
            }
        } else {
            jy -= 1
            val rPrev = jalaliCalendarInfo(jy)
            k = jdn - gregorianToJdn(rPrev.gy, 3, rPrev.march)
            if (k <= 185) {
                val jm = 1 + (k / 31).toInt()
                val jd = (k % 31).toInt() + 1
                return ShamsiDate(jy, jm, jd)
            } else {
                k -= 186
            }
        }
        val jm = 7 + (k / 30).toInt()
        val jd = (k % 30).toInt() + 1
        return ShamsiDate(jy, jm, jd)
    }

    internal data class JalaliCalInfo(val leap: Boolean, val gy: Int, val march: Int)

    /**
     * Computes leap/leap-year metadata for a Jalali year.
     * Port of the canonical jalaali-js `jalCal` algorithm.
     */
    internal fun jalaliCalendarInfo(jy: Int): JalaliCalInfo {
        return jalCal(jy)
    }

    private fun jalCal(jy: Int): JalaliCalInfo {
        val breaks = intArrayOf(
            -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181, 1210,
            1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178
        )
        val bl = breaks.size
        val gy = jy + 621
        var leapJ = -14
        var jp = breaks[0]
        var jm = 0
        var jump = 0
        var leap = 0
        var leapG = 0
        var march = 0
        var n = 0
        var i: Int

        if (jy < jp || jy >= breaks[bl - 1]) {
            throw IllegalArgumentException("Jalali year out of supported range: $jy")
        }

        i = 1
        while (i < bl) {
            jm = breaks[i]
            jump = jm - jp
            if (jy < jm) break
            leapJ = leapJ + div(jump, 33) * 8 + div(mod(jump, 33), 4)
            jp = jm
            i++
        }
        n = jy - jp

        leapJ = leapJ + div(n, 33) * 8 + div(mod(n, 33) + 3, 4)
        if (mod(jump, 33) == 4 && jump - n == 4) {
            leapJ += 1
        }

        leapG = div(gy, 4) - div((div(gy, 100) + 1) * 3, 4) - 150
        march = 20 + leapJ - leapG

        if (jump - n < 6) {
            n = n - jump + div(jump + 4, 33) * 33
        }
        leap = mod(mod(n + 1, 33) - 1, 4)
        if (leap == -1) leap = 4

        return JalaliCalInfo(leap = (leap == 0), gy = gy, march = march)
    }

    private fun div(a: Int, b: Int): Int = Math.floorDiv(a, b)
    private fun mod(a: Int, b: Int): Int = Math.floorMod(a, b)
}
