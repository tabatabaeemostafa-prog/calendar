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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.shamsicalendar.domain.model.ShamsiDate
import com.example.shamsicalendar.domain.util.DateUtils
import com.example.shamsicalendar.domain.util.JalaliConverter
import com.example.shamsicalendar.ui.theme.HolidayRed
import com.example.shamsicalendar.ui.theme.ReminderCancelBackground
import com.example.shamsicalendar.ui.theme.ReminderChipBackground
import com.example.shamsicalendar.ui.theme.ReminderFieldBorder
import com.example.shamsicalendar.ui.theme.ReminderPurple
import com.example.shamsicalendar.ui.theme.ReminderPurpleLight
import com.example.shamsicalendar.ui.theme.ReminderPurpleSoft
import com.example.shamsicalendar.ui.theme.ReminderSurface
import com.example.shamsicalendar.ui.theme.ReminderTextPrimary
import com.example.shamsicalendar.ui.theme.ReminderTextSecondary

@Composable
fun ReminderCardHeader(icon: ImageVector, title: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(ReminderPurpleSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ReminderPurple,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = ReminderPurple
        )
    }
}

@Composable
fun ClickableField(
    text: String,
    hasValue: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    hasError: Boolean = false,
    fontSize: TextUnit = 13.sp
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(ReminderSurface)
            .border(
                width = 1.dp,
                color = if (hasError) HolidayRed else ReminderFieldBorder,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = ReminderPurpleLight,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            modifier = Modifier.weight(1f),
            color = if (hasValue) ReminderTextPrimary else ReminderTextSecondary,
            fontSize = fontSize,
            fontWeight = if (hasValue) FontWeight.Medium else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Start
        )
        Icon(
            imageVector = Icons.Filled.ArrowDropDown,
            contentDescription = null,
            tint = ReminderTextSecondary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun <T> DropdownField(
    selected: T,
    options: List<T>,
    optionLabel: (T) -> String,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    centerText: Boolean = false,
    showArrow: Boolean = true,
    fontSize: TextUnit = 13.sp,
    fieldHeight: Dp = 52.dp,
    enabled: Boolean = true
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(fieldHeight)
                .clip(RoundedCornerShape(14.dp))
                .background(ReminderSurface)
                .border(1.dp, ReminderFieldBorder, RoundedCornerShape(14.dp))
                .clickable(enabled = enabled) { expanded = true }
                .padding(horizontal = if (centerText) 4.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = ReminderPurpleLight,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = optionLabel(selected),
                modifier = Modifier.weight(1f),
                color = ReminderTextPrimary,
                fontSize = fontSize,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = if (centerText) TextAlign.Center else TextAlign.Start
            )
            if (showArrow) {
                Icon(
                    imageVector = Icons.Filled.ArrowDropDown,
                    contentDescription = null,
                    tint = ReminderTextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(ReminderSurface)
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = optionLabel(option),
                            fontSize = 14.sp,
                            color = ReminderTextPrimary
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelected(option)
                    }
                )
            }
        }
    }
}

@Composable
fun SelectChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 42.dp,
    fontSize: TextUnit = 12.sp
) {
    val shape = RoundedCornerShape(13.dp)
    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(if (selected) ReminderPurpleSoft else ReminderChipBackground)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) ReminderPurple else ReminderFieldBorder,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) ReminderPurple else ReminderTextPrimary,
            fontSize = fontSize,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun PrimaryActionButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(if (selected) ReminderPurple else ReminderChipBackground)
            .border(1.dp, if (selected) ReminderPurple else ReminderFieldBorder, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) Color.White else ReminderTextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 54.dp,
    leadingIcon: ImageVector? = null
) {
    val shape = RoundedCornerShape(18.dp)
    val colors = if (enabled) {
        listOf(ReminderPurple, ReminderPurpleLight)
    } else {
        listOf(Color(0xFFB9A8D9), Color(0xFFCBBDE6))
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(brush = Brush.horizontalGradient(colors), shape = shape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun SheetHandle() {
    Box(
        modifier = Modifier
            .padding(top = 10.dp, bottom = 12.dp)
            .size(width = 42.dp, height = 4.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(Color(0xFFC9C2D3))
    )
}

@Composable
fun SheetActionButtons(
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    confirmText: String = "تأیید",
    cancelText: String = "لغو"
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Button(
            onClick = onConfirm,
            modifier = Modifier
                .weight(1f)
                .height(50.dp),
            shape = RoundedCornerShape(25.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ReminderPurple,
                contentColor = Color.White
            )
        ) {
            Text(text = confirmText, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        Button(
            onClick = onCancel,
            modifier = Modifier
                .weight(1f)
                .height(50.dp),
            shape = RoundedCornerShape(25.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ReminderCancelBackground,
                contentColor = ReminderPurple
            ),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 0.dp,
                pressedElevation = 0.dp,
                focusedElevation = 0.dp,
                hoveredElevation = 0.dp,
                disabledElevation = 0.dp
            )
        ) {
            Text(text = cancelText, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}

/**
 * Three compact dropdowns for "تا تاریخ": [ روز ] [ ماه ] [ سال ].
 */
@Composable
fun EndDatePickerRow(
    endDate: ShamsiDate,
    error: String?,
    onEndDateChanged: (ShamsiDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val daysInMonth = JalaliConverter.daysInJalaliMonth(endDate.year, endDate.month)
    val days = (1..daysInMonth).toList()
    val months = (1..12).toList()
    val years = remember(endDate.year) {
        val start = minOf(1400, endDate.year)
        val end = maxOf(1430, endDate.year)
        (start..end).toList()
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "تا تاریخ:",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = ReminderTextPrimary
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.weight(0.85f)) {
                DropdownField(
                    selected = endDate.dayOfMonth,
                    options = days,
                    optionLabel = { DateUtils.toPersianDigits(it) },
                    onSelected = { newDay ->
                        onEndDateChanged(
                            ShamsiDate(
                                endDate.year,
                                endDate.month,
                                minOf(newDay, JalaliConverter.daysInJalaliMonth(endDate.year, endDate.month))
                            )
                        )
                    },
                    centerText = true,
                    showArrow = false,
                    fontSize = 12.sp,
                    fieldHeight = 44.dp
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Box(modifier = Modifier.weight(1.25f)) {
                DropdownField(
                    selected = endDate.month,
                    options = months,
                    optionLabel = { DateUtils.persianMonthNames[it - 1] },
                    onSelected = { newMonth ->
                        val maxDay = JalaliConverter.daysInJalaliMonth(endDate.year, newMonth)
                        onEndDateChanged(
                            ShamsiDate(endDate.year, newMonth, minOf(endDate.dayOfMonth, maxDay))
                        )
                    },
                    centerText = true,
                    showArrow = false,
                    fontSize = 12.sp,
                    fieldHeight = 44.dp
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Box(modifier = Modifier.weight(1.1f)) {
                DropdownField(
                    selected = endDate.year,
                    options = years,
                    optionLabel = { DateUtils.toPersianDigits(it) },
                    onSelected = { newYear ->
                        val maxDay = JalaliConverter.daysInJalaliMonth(newYear, endDate.month)
                        onEndDateChanged(
                            ShamsiDate(newYear, endDate.month, minOf(endDate.dayOfMonth, maxDay))
                        )
                    },
                    centerText = true,
                    showArrow = false,
                    fontSize = 12.sp,
                    fieldHeight = 44.dp
                )
            }
        }
        if (error != null) {
            Text(
                text = error,
                color = HolidayRed,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}
