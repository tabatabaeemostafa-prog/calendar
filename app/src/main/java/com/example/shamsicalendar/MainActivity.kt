package com.example.shamsicalendar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.shamsicalendar.data.local.AssetHolidayLocalDataSource
import com.example.shamsicalendar.data.repository.HolidayRepository
import com.example.shamsicalendar.ui.calendar.CalendarScreen
import com.example.shamsicalendar.ui.calendar.CalendarViewModel
import com.example.shamsicalendar.ui.theme.ShamsiCalendarTheme

class MainActivity : ComponentActivity() {

    private val viewModel: CalendarViewModel by viewModels {
        val dataSource = AssetHolidayLocalDataSource(applicationContext)
        val repository = HolidayRepository(dataSource)
        CalendarViewModel.Factory(repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ShamsiCalendarTheme {
                CalendarScreen(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Refresh "today" when returning to app (in case date changed while app was paused).
        viewModel.refreshToday()
    }
}
