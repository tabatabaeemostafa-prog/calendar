package com.example.shamsicalendar.data.local

import android.content.Context
import com.example.shamsicalendar.data.model.HolidayEvent

class AssetHolidayLocalDataSource(private val context: Context) : HolidayLocalDataSource {
    override fun loadEvents(): List<HolidayEvent> {
        val jsonText = context.assets.open(HolidayLocalDataSource.ASSET_NAME)
            .bufferedReader()
            .use { it.readText() }
        return HolidayLocalDataSource.parseEvents(jsonText)
    }
}
