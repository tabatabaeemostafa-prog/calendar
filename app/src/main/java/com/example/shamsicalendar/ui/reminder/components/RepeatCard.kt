package com.example.shamsicalendar.ui.reminder.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import com.example.shamsicalendar.ui.theme.HolidayRed
import com.example.shamsicalendar.ui.theme.ReminderFieldBorder
import com.example.shamsicalendar.ui.theme.ReminderPurple
import com.example.shamsicalendar.ui.theme.ReminderPurpleSoft
import com.example.shamsicalendar.ui.theme.ReminderSurface
import com.example.shamsicalendar.ui.theme.ReminderTextPrimary
import com.example.shamsicalendar.ui.theme.ReminderTextSecondary

@Composable
fun RepeatCard(
    summary: String,
    isRepeating: Boolean,
    error: String?,
    onOpenRepeatSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ReminderSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            ReminderCardHeader(
                icon = Icons.Filled.Repeat,
                title = "تکرار"
            )

            Spacer(modifier = Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ReminderPurpleSoft)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = summary,
                    color = ReminderPurple,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = onOpenRepeatSheet,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, ReminderPurple),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.White,
                    contentColor = ReminderPurple
                )
            ) {
                Icon(
                    imageVector = if (isRepeating) Icons.Filled.Edit else Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isRepeating) "ویرایش تکرار" else "تنظیم تکرار",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            if (error != null) {
                Text(
                    text = error,
                    color = HolidayRed,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            if (!isRepeating && error == null) {
                Text(
                    text = "در صورت نیاز می‌توانید تکرار را فعال کنید.",
                    color = ReminderTextSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}
