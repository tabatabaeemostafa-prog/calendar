package com.example.shamsicalendar.data.calendar

import android.content.Context

/**
 * Local persistence for the selected-day details / occasions accordion.
 *
 * This is intentionally separate from the prayer-times preferences so the
 * open/closed state of the two accordions never affects each other.
 */
interface DayDetailsPreferences {
    fun isExpanded(): Boolean
    fun setExpanded(isExpanded: Boolean)
}

/**
 * SharedPreferences implementation backed by its own file and key, distinct
 * from the prayer-times storage. The first-launch default is **expanded**
 * (`true`), and the value is independent of the selected date/month.
 */
class SharedPreferencesDayDetailsPreferences(
    context: Context
) : DayDetailsPreferences {

    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE
    )

    override fun isExpanded(): Boolean {
        return preferences.getBoolean(KEY_IS_EXPANDED, DEFAULT_IS_EXPANDED)
    }

    override fun setExpanded(isExpanded: Boolean) {
        // commit() makes the state durable immediately, even if the app is
        // closed/swiped away right after tapping the header.
        preferences.edit().putBoolean(KEY_IS_EXPANDED, isExpanded).commit()
    }

    companion object {
        const val PREFERENCES_NAME = "day_details_preferences"
        const val KEY_IS_EXPANDED = "isDayDetailsExpanded"
        const val DEFAULT_IS_EXPANDED = true
    }
}
