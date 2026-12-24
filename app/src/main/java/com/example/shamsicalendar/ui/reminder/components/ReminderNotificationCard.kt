package com.example.shamsicalendar.ui.reminder.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.shamsicalendar.data.reminder.NotificationMethod
import com.example.shamsicalendar.data.reminder.RemindBefore
import com.example.shamsicalendar.ui.theme.HolidayRed
import com.example.shamsicalendar.ui.theme.ReminderSurface
import com.example.shamsicalendar.ui.theme.ReminderTextPrimary

@Composable
fun ReminderNotificationCard(
    notificationMethod: NotificationMethod,
    remindBefore: RemindBefore,
    onNotificationMethodSelected: (NotificationMethod) -> Unit,
    onRemindBeforeSelected: (RemindBefore) -> Unit,
    modifier: Modifier = Modifier,
    notificationMethodError: String? = null
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ReminderSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            ReminderCardHeader(
                icon = Icons.Filled.NotificationsActive,
                title = "یادآوری"
            )

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "روش یادآوری",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = ReminderTextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            DropdownField(
                selected = notificationMethod,
                options = NotificationMethod.selectable,
                optionLabel = { it.label },
                onSelected = onNotificationMethodSelected,
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = Icons.Filled.NotificationsActive
            )
            if (notificationMethodError != null) {
                Text(
                    text = notificationMethodError,
                    color = HolidayRed,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "قبل از موعد",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = ReminderTextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            DropdownField(
                selected = remindBefore,
                options = RemindBefore.entries,
                optionLabel = { it.label },
                onSelected = onRemindBeforeSelected,
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = Icons.Filled.Alarm
            )
        }
    }
}
