package com.example.shamsicalendar.ui.calendar

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.shamsicalendar.data.calendar.DayDetailsPreferences
import com.example.shamsicalendar.data.calendar.SharedPreferencesDayDetailsPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Owns only the open/closed state of the selected-day details accordion.
 *
 * The state is restored from local storage on creation and persisted whenever
 * the user toggles the accordion. It has no dependency on the selected date,
 * month or the prayer-times accordion.
 */
class DayDetailsViewModel(
    private val preferences: DayDetailsPreferences
) : ViewModel() {

    private val _isExpanded = MutableStateFlow(preferences.isExpanded())
    val isExpanded: StateFlow<Boolean> = _isExpanded.asStateFlow()

    fun toggleExpanded() {
        setExpanded(!_isExpanded.value)
    }

    fun setExpanded(isExpanded: Boolean) {
        if (_isExpanded.value == isExpanded) return
        preferences.setExpanded(isExpanded)
        _isExpanded.value = isExpanded
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(DayDetailsViewModel::class.java)) {
                return DayDetailsViewModel(
                    preferences = SharedPreferencesDayDetailsPreferences(context.applicationContext)
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
