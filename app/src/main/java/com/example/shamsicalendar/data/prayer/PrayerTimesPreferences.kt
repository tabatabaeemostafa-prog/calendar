package com.example.shamsicalendar.data.prayer

import android.content.Context

/**
 * Local persistence for the prayer-times card.
 */
interface PrayerTimesPreferences {
    fun isExpanded(): Boolean
    fun setExpanded(isExpanded: Boolean)
    fun getSelectedCityId(): String?
    fun setSelectedCityId(cityId: String)
}

/**
 * SharedPreferences implementation. The accordion state is stored under
 * [KEY_IS_EXPANDED] and is independent of the selected date.
 */
class SharedPreferencesPrayerTimesPreferences(
    context: Context
) : PrayerTimesPreferences {

    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE
    )

    override fun isExpanded(): Boolean {
        return preferences.getBoolean(KEY_IS_EXPANDED, false)
    }

    override fun setExpanded(isExpanded: Boolean) {
        // commit() makes the boolean durable immediately even if the app is
        // closed/swiped away right after tapping the accordion.
        preferences.edit().putBoolean(KEY_IS_EXPANDED, isExpanded).commit()
    }

    override fun getSelectedCityId(): String? {
        return preferences.getString(KEY_SELECTED_CITY, null)
    }

    override fun setSelectedCityId(cityId: String) {
        preferences.edit().putString(KEY_SELECTED_CITY, cityId).commit()
    }

    companion object {
        const val PREFERENCES_NAME = "prayer_times_preferences"
        const val KEY_IS_EXPANDED = "isPrayerTimesExpanded"
        const val KEY_SELECTED_CITY = "prayerTimesSelectedCity"
    }
}
