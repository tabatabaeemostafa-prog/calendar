package com.example.shamsicalendar.ui.reminder.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.shamsicalendar.domain.model.TimeOfDay
import com.example.shamsicalendar.domain.util.DateUtils
import com.example.shamsicalendar.ui.theme.HolidayRed
import com.example.shamsicalendar.ui.theme.ReminderPurple
import com.example.shamsicalendar.ui.theme.ReminderPurpleBorderSoft
import com.example.shamsicalendar.ui.theme.ReminderPurpleSoft
import com.example.shamsicalendar.ui.theme.ReminderSurface
import com.example.shamsicalendar.ui.theme.ReminderTextPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerBottomSheet(
    hour: Int,
    minute: Int,
    error: String?,
    onHourSelected: (Int) -> Unit,
    onMinuteSelected: (Int) -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val hourIndex = TimeOfDay.HOUR_OPTIONS.indexOf(hour).coerceAtLeast(0)
    val minuteIndex = TimeOfDay.MINUTE_OPTIONS.indexOf(minute).let { index ->
        if (index >= 0) index else (minute / TimeOfDay.MINUTE_STEP)
            .coerceIn(0, TimeOfDay.MINUTE_OPTIONS.lastIndex)
    }
    // Keep the initially selected value visible in the middle area of each column.
    val hourListState = rememberLazyListState(initialFirstVisibleItemIndex = (hourIndex - 1).coerceAtLeast(0))
    val minuteListState = rememberLazyListState(initialFirstVisibleItemIndex = (minuteIndex - 1).coerceAtLeast(0))
    val twoDigits = { value: Int -> DateUtils.toPersianDigits("%02d".format(value)) }

    ModalBottomSheet(
        onDismissRequest = onCancel,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        containerColor = ReminderSurface,
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = 0.45f),
        dragHandle = { SheetHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "انتخاب ساعت",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = ReminderPurple,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = TimeOfDay(hour, minute).formatFa(),
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = ReminderPurple
                )
            }
            if (error != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = error,
                    color = HolidayRed,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(modifier = Modifier.height(14.dp))

            // Hour column is on the left and minute column is on the right
            // (the Row is RTL, so the first child appears on the right).
            // Each column is an independent, touch-scrollable vertical list so
            // the user can change hour and minute separately.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Top
            ) {
                VerticalTimeSelector(
                    label = "دقیقه",
                    options = TimeOfDay.MINUTE_OPTIONS,
                    selectedValue = minute,
                    listState = minuteListState,
                    valueLabel = twoDigits,
                    onSelected = onMinuteSelected,
                    modifier = Modifier.weight(1f)
                )

                VerticalTimeSelector(
                    label = "ساعت",
                    options = TimeOfDay.HOUR_OPTIONS,
                    selectedValue = hour,
                    listState = hourListState,
                    valueLabel = twoDigits,
                    onSelected = onHourSelected,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            SheetActionButtons(
                onConfirm = onConfirm,
                onCancel = onCancel
            )
        }
    }
}

@Composable
private fun VerticalTimeSelector(
    label: String,
    options: List<Int>,
    selectedValue: Int,
    listState: LazyListState,
    valueLabel: (Int) -> String,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = ReminderTextPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(6.dp))
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            userScrollEnabled = true
        ) {
            items(options, key = { it }) { value ->
                val selected = value == selectedValue
                val shape = RoundedCornerShape(11.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clickable { onSelected(value) },
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(1f / 3f)
                                .height(40.dp)
                                .clip(shape)
                                .background(ReminderPurpleSoft)
                                .border(
                                    width = 1.dp,
                                    color = ReminderPurpleBorderSoft,
                                    shape = shape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = valueLabel(value),
                                color = ReminderPurple,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Text(
                            text = valueLabel(value),
                            color = ReminderPurple,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
