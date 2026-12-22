package com.example.shamsicalendar.data.local

import com.example.shamsicalendar.data.model.HolidayEvent
import org.json.JSONObject

interface HolidayLocalDataSource {
    fun loadEvents(): List<HolidayEvent>

    companion object {
        const val ASSET_NAME = "holidays.json"
        const val SUPPORTED_YEAR_START = 1400
        const val SUPPORTED_YEAR_END = 1410

        fun parseEvents(jsonText: String): List<HolidayEvent> {
            val root = JSONObject(jsonText)
            val array = root.getJSONArray("events")
            val result = ArrayList<HolidayEvent>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                result.add(
                    HolidayEvent(
                        year = obj.getInt("year"),
                        month = obj.getInt("month"),
                        day = obj.getInt("day"),
                        title = obj.getString("title"),
                        isOfficial = obj.optBoolean("isOfficial", false),
                        isHoliday = obj.optBoolean("isHoliday", false),
                        holidayType = if (obj.isNull("holidayType")) null else obj.getString("holidayType"),
                        gregorianDate = if (obj.isNull("gregorianDate")) null else obj.getString("gregorianDate")
                    )
                )
            }
            return result
        }

        fun isSupportedYear(year: Int): Boolean = year in SUPPORTED_YEAR_START..SUPPORTED_YEAR_END
    }
}
