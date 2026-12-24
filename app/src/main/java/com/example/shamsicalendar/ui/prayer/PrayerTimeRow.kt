package com.example.shamsicalendar.ui.prayer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.shamsicalendar.domain.prayer.PrayerTime
import com.example.shamsicalendar.domain.prayer.PrayerTimeFormatter
import com.example.shamsicalendar.domain.prayer.PrayerTimeName
import androidx.compose.foundation.shape.RoundedCornerShape

/**
 * One row of the prayer-times list: name on the right (start in RTL),
 * formatted time on the left, with an icon and optional highlight for the
 * next prayer of today.
 */
@Composable
fun PrayerTimeRow(
    prayer: PrayerTime,
    isHighlighted: Boolean,
    modifier: Modifier = Modifier
) {
    val highlightColor = MaterialTheme.colorScheme.primary
    val rowBackground = if (isHighlighted) {
        highlightColor.copy(alpha = 0.10f)
    } else {
        Color.Transparent
    }
    val iconTint = if (isHighlighted) highlightColor else MaterialTheme.colorScheme.primary
    val timeColor = if (isHighlighted) highlightColor else MaterialTheme.colorScheme.onSurface
    val accessibilityLabel = PrayerTimeFormatter.rowAccessibilityLabel(prayer)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(rowBackground)
            .semantics(mergeDescendants = true) {
                contentDescription = accessibilityLabel
            }
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PrayerIconCircle(
            icon = prayerTimeIcon(prayer.name),
            tint = iconTint,
            size = 34
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = prayer.name.title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = PrayerTimeFormatter.formatTime(prayer.time),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = timeColor
        )
    }
}

internal fun prayerTimeIcon(name: PrayerTimeName): ImageVector {
    return when (name) {
        PrayerTimeName.FAJR -> Icons.Filled.Bedtime
        PrayerTimeName.SUNRISE -> Icons.Filled.WbTwilight
        PrayerTimeName.DHUHR -> Icons.Filled.WbSunny
        PrayerTimeName.SUNSET -> Icons.Filled.WbTwilight
        PrayerTimeName.MAGHRIB -> Icons.Filled.NightsStay
        PrayerTimeName.MIDNIGHT -> Icons.Filled.Schedule
    }
}
