package com.example.shamsicalendar.ui.reminder.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ViewWeek
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.shamsicalendar.data.reminder.RepeatUnit
import com.example.shamsicalendar.domain.model.ShamsiDate
import com.example.shamsicalendar.domain.model.TimeOfDay
import com.example.shamsicalendar.domain.reminder.DateRepeatOption
import com.example.shamsicalendar.domain.reminder.RepeatDraft
import com.example.shamsicalendar.domain.reminder.RepeatTab
import com.example.shamsicalendar.ui.theme.HolidayRed
import com.example.shamsicalendar.ui.theme.ReminderChipBackground
import com.example.shamsicalendar.ui.theme.ReminderFieldBorder
import com.example.shamsicalendar.ui.theme.ReminderPurple
import com.example.shamsicalendar.ui.theme.ReminderSurface
import com.example.shamsicalendar.ui.theme.ReminderTextPrimary
import com.example.shamsicalendar.ui.theme.ReminderTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepeatBottomSheet(
    draft: RepeatDraft,
    onTabSelected: (RepeatTab) -> Unit,
    onDateOptionSelected: (DateRepeatOption) -> Unit,
    onWeekDayToggled: (Int) -> Unit,
    onTimeUnitSelected: (RepeatUnit) -> Unit,
    onHourIntervalSelected: (Int) -> Unit,
    onMinuteIntervalSelected: (Int) -> Unit,
    onEndDateChanged: (ShamsiDate) -> Unit,
    onOpenEndTimePicker: () -> Unit,
    onClearEndTime: () -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
                .fillMaxHeight(0.72f)
                .padding(horizontal = 18.dp)
        ) {
            Text(
                text = "تنظیم تکرار",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = ReminderPurple,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))

            // Repeat mode options: بدون تکرار | تاریخ | هفته | ساعت
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RepeatTab.entries.chunked(2).forEach { rowTabs ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowTabs.forEach { tab ->
                            RepeatModeButton(
                                tab = tab,
                                selected = draft.tab == tab,
                                onClick = { onTabSelected(tab) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(2 - rowTabs.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                when (draft.tab) {
                    RepeatTab.NONE -> NoRepeatContent()
                    RepeatTab.DATE -> DateRepeatContent(
                        draft = draft,
                        onDateOptionSelected = onDateOptionSelected,
                        onEndDateChanged = onEndDateChanged
                    )
                    RepeatTab.WEEK -> WeekRepeatContent(
                        draft = draft,
                        onWeekDayToggled = onWeekDayToggled,
                        onEndDateChanged = onEndDateChanged
                    )
                    RepeatTab.TIME -> TimeRepeatContent(
                        draft = draft,
                        onTimeUnitSelected = onTimeUnitSelected,
                        onHourIntervalSelected = onHourIntervalSelected,
                        onMinuteIntervalSelected = onMinuteIntervalSelected,
                        onEndDateChanged = onEndDateChanged,
                        onOpenEndTimePicker = onOpenEndTimePicker,
                        onClearEndTime = onClearEndTime
                    )
                }
            }

            if (draft.errorMessage != null) {
                Text(
                    text = draft.errorMessage,
                    color = HolidayRed,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            SheetActionButtons(
                onConfirm = onConfirm,
                onCancel = onCancel
            )
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
private fun RepeatModeButton(
    tab: RepeatTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) ReminderPurple else ReminderChipBackground)
            .border(
                1.dp,
                if (selected) ReminderPurple else ReminderFieldBorder,
                RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = tabIcon(tab),
            contentDescription = null,
            tint = if (selected) Color.White else ReminderTextSecondary,
            modifier = Modifier.size(17.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = tab.title,
            color = if (selected) Color.White else ReminderTextSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun NoRepeatContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
    ) {
        Text(
            text = "بدون تکرار",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = ReminderPurple
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "این یادآوری فقط یک‌بار در تاریخ و ساعت مشخص‌شده اعلان می‌شود؛ تاریخ پایان و ساعت پایان استفاده نمی‌شوند.",
            fontSize = 13.sp,
            color = ReminderTextPrimary,
            lineHeight = 22.sp
        )
    }
}

private fun tabIcon(tab: RepeatTab): ImageVector {
    return when (tab) {
        RepeatTab.NONE -> Icons.Filled.Block
        RepeatTab.DATE -> Icons.Filled.CalendarMonth
        RepeatTab.WEEK -> Icons.Filled.ViewWeek
        RepeatTab.TIME -> Icons.Filled.AccessTime
    }
}
