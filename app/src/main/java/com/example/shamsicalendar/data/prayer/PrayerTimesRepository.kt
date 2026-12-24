package com.example.shamsicalendar.data.prayer

import com.example.shamsicalendar.domain.model.ShamsiDate
import com.example.shamsicalendar.domain.prayer.PrayerCity
import com.example.shamsicalendar.domain.prayer.PrayerTime
import com.example.shamsicalendar.domain.prayer.PrayerTimesCalculator
import java.util.concurrent.ConcurrentHashMap

/**
 * In-memory cache for computed prayer times, keyed by city and Shamsi date.
 */
class PrayerTimesCache {
    private val values = ConcurrentHashMap<String, List<PrayerTime>>()

    fun get(key: String): List<PrayerTime>? = values[key]

    fun put(key: String, prayerTimes: List<PrayerTime>) {
        values[key] = prayerTimes
    }

    fun clear() {
        values.clear()
    }

    private fun key(date: ShamsiDate, city: PrayerCity): String = "${city.id}|${date.key()}"

    internal fun keyFor(date: ShamsiDate, city: PrayerCity): String = key(date, city)
}

interface PrayerTimesRepository {
    fun getPrayerTimes(date: ShamsiDate, city: PrayerCity): List<PrayerTime>
}

/**
 * Computes prayer times completely offline and caches the result per date/city.
 */
class DefaultPrayerTimesRepository(
    private val calculator: PrayerTimesCalculator = PrayerTimesCalculator(),
    private val cache: PrayerTimesCache = PrayerTimesCache()
) : PrayerTimesRepository {

    override fun getPrayerTimes(date: ShamsiDate, city: PrayerCity): List<PrayerTime> {
        val key = "${city.id}|${date.key()}"
        return cache.get(key) ?: calculator.calculate(date, city).also { cache.put(key, it) }
    }
}
