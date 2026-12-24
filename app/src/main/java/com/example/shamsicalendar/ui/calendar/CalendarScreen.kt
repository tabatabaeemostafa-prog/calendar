package com.example.shamsicalendar.ui.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.shamsicalendar.R
import com.example.shamsicalendar.data.reminder.Reminder
import com.example.shamsicalendar.domain.util.DateUtils
import com.example.shamsicalendar.ui.calendar.components.CalendarGrid
import com.example.shamsicalendar.ui.calendar.components.DayDetailsCard
import com.example.shamsicalendar.ui.calendar.components.WeekDayHeader
import com.example.shamsicalendar.ui.prayer.PrayerTimesCard
import com.example.shamsicalendar.ui.prayer.PrayerTimesViewModel
import com.example.shamsicalendar.ui.reminder.ReminderListCard
import com.example.shamsicalendar.ui.reminder.components.GradientButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel,
    prayerTimesViewModel: PrayerTimesViewModel,
    dayDetailsViewModel: DayDetailsViewModel,
    reminders: List<Reminder> = emptyList(),
    onAddReminder: () -> Unit = {},
    onEditReminder: (Reminder) -> Unit = {},
    onToggleReminder: (Reminder, Boolean) -> Unit = { _, _ -> },
    onDeleteReminder: (Reminder) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val prayerState by prayerTimesViewModel.state.collectAsStateWithLifecycle()
    val isDayDetailsExpanded by dayDetailsViewModel.isExpanded.collectAsStateWithLifecycle()

    // Keep prayer times aligned with the selected Shamsi date (including
    // month navigation and "today" refresh) without touching accordion state.
    LaunchedEffect(state.selectedDate, state.today) {
        prayerTimesViewModel.onDateSelected(state.selectedDate, state.today)
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            MonthHeader(
                monthTitle = DateUtils.monthYearTitle(state.displayedYear, state.displayedMonth),
                onPrevious = viewModel::onPreviousMonth,
                onNext = viewModel::onNextMonth,
                onToday = viewModel::onToday
            )

            Spacer(modifier = Modifier.height(12.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    WeekDayHeader()
                    Spacer(modifier = Modifier.height(4.dp))
                    CalendarGrid(
                        days = state.monthDays,
                        selectedDate = state.selectedDate,
                        onDaySelected = { date ->
                            viewModel.onSelectDate(date)
                            prayerTimesViewModel.onDateSelected(date, state.today)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            DayDetailsCard(
                selectedDay = state.selectedDay,
                showNoDataMessage = !state.hasEventsForSelectedYear,
                isExpanded = isDayDetailsExpanded,
                onToggleExpanded = dayDetailsViewModel::toggleExpanded
            )

            Spacer(modifier = Modifier.height(16.dp))

            PrayerTimesCard(
                state = prayerState,
                expectedDate = state.selectedDate,
                onToggleExpanded = prayerTimesViewModel::toggleExpanded
            )

            Spacer(modifier = Modifier.height(16.dp))

            GradientButton(
                text = "افزودن یادآوری",
                onClick = onAddReminder,
                leadingIcon = Icons.Filled.Add,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            ReminderListCard(
                reminders = reminders,
                onEditReminder = onEditReminder,
                onToggleReminder = onToggleReminder,
                onDeleteReminder = onDeleteReminder
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun MonthHeader(
    monthTitle: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit
) {
    val prevLabel = stringResource(R.string.previous_month)
    val nextLabel = stringResource(R.string.next_month)
    val todayLabel = stringResource(R.string.today)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = monthTitle,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onPrevious,
                    modifier = Modifier
                        .semantics { contentDescription = prevLabel }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null
                    )
                }

                FilledTonalButton(
                    onClick = onToday,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    modifier = Modifier.semantics { contentDescription = todayLabel }
                ) {
                    Icon(imageVector = Icons.Filled.Today, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = todayLabel)
                }

                IconButton(
                    onClick = onNext,
                    modifier = Modifier
                        .semantics { contentDescription = nextLabel }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null
                    )
                }
            }
        }
    }
}
