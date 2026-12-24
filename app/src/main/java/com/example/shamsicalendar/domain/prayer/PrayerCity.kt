package com.example.shamsicalendar.domain.prayer

/**
 * A city used for offline prayer-time calculation.
 * Coordinates are geographic WGS-84 latitude/longitude in decimal degrees.
 */
data class PrayerCity(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String
)

object PrayerCities {
    val YAZD = PrayerCity(
        id = "yazd",
        name = "یزد",
        latitude = 31.8974,
        longitude = 54.3569,
        timeZoneId = "Asia/Tehran"
    )

    val ALL: List<PrayerCity> = listOf(YAZD)

    fun findById(id: String?): PrayerCity? = ALL.firstOrNull { it.id == id }

    fun getOrDefault(id: String?): PrayerCity = findById(id) ?: YAZD
}
