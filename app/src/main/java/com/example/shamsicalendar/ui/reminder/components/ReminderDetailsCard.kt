package com.example.shamsicalendar.ui.reminder.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.shamsicalendar.ui.theme.HolidayRed
import com.example.shamsicalendar.ui.theme.ReminderFieldBorder
import com.example.shamsicalendar.ui.theme.ReminderPurple
import com.example.shamsicalendar.ui.theme.ReminderPurpleLight
import com.example.shamsicalendar.ui.theme.ReminderSurface
import com.example.shamsicalendar.ui.theme.ReminderTextPrimary
import com.example.shamsicalendar.ui.theme.ReminderTextSecondary

@Composable
fun ReminderDetailsCard(
    title: String,
    description: String,
    titleError: String?,
    onTitleChanged: (String) -> Unit,
    onDescriptionChanged: (String) -> Unit,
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
                icon = Icons.Filled.EditNote,
                title = "جزئیات یادآوری"
            )

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "عنوان",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = ReminderTextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = title,
                onValueChange = onTitleChanged,
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        text = "عنوان یادآوری را بنویسید...",
                        fontSize = 13.sp,
                        color = ReminderTextSecondary,
                        maxLines = 1
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = null,
                        tint = ReminderPurpleLight
                    )
                },
                singleLine = true,
                isError = titleError != null,
                shape = RoundedCornerShape(14.dp),
                textStyle = TextStyle(
                    fontSize = 14.sp,
                    color = ReminderTextPrimary,
                    textAlign = TextAlign.Start
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ReminderPurple,
                    unfocusedBorderColor = ReminderFieldBorder,
                    errorBorderColor = HolidayRed,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    errorContainerColor = Color.White,
                    cursorColor = ReminderPurple
                )
            )
            if (titleError != null) {
                Text(
                    text = titleError,
                    color = HolidayRed,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "توضیحات",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = ReminderTextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = description,
                onValueChange = onDescriptionChanged,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 110.dp),
                placeholder = {
                    Text(
                        text = "توضیح کوتاه (اختیاری)",
                        fontSize = 13.sp,
                        color = ReminderTextSecondary
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Notes,
                        contentDescription = null,
                        tint = ReminderPurpleLight
                    )
                },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(14.dp),
                textStyle = TextStyle(
                    fontSize = 14.sp,
                    color = ReminderTextPrimary,
                    textAlign = TextAlign.Start,
                    lineHeight = 22.sp
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ReminderPurple,
                    unfocusedBorderColor = ReminderFieldBorder,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    cursorColor = ReminderPurple
                )
            )
        }
    }
}
