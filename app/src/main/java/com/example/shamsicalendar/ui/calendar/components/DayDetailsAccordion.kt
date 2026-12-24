package com.example.shamsicalendar.ui.calendar.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp

/**
 * Persian accessibility text for the selected-day details accordion.
 */
object DayDetailsAccessibility {
    const val STATE_OPEN = "باز"
    const val STATE_CLOSED = "بسته"

    fun accordionLabel(title: String, isExpanded: Boolean): String {
        return if (isExpanded) {
            "$title، باز، برای بستن لمس کنید"
        } else {
            "$title، بسته، برای بازکردن لمس کنید"
        }
    }
}

/**
 * Accordion container for the selected-day details / occasions card,
 * independent from the prayer-times accordion.
 *
 * The header is the tappable toggle and the content is revealed/hidden with
 * a short vertical expand + fade animation.
 */
@Composable
fun DayDetailsAccordion(
    title: String,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    header: @Composable (isExpanded: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    role = Role.Button,
                    onClickLabel = if (isExpanded) "بستن" else "باز کردن",
                    onClick = onToggle
                )
                .semantics(mergeDescendants = true) {
                    contentDescription = DayDetailsAccessibility.accordionLabel(title, isExpanded)
                    stateDescription = if (isExpanded) {
                        DayDetailsAccessibility.STATE_OPEN
                    } else {
                        DayDetailsAccessibility.STATE_CLOSED
                    }
                }
        ) {
            header(isExpanded)
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically(animationSpec = tween(durationMillis = 200)) +
                fadeIn(animationSpec = tween(durationMillis = 180)),
            exit = shrinkVertically(animationSpec = tween(durationMillis = 180)) +
                fadeOut(animationSpec = tween(durationMillis = 120))
        ) {
            content()
        }
    }
}

/**
 * Chevron on the left (end in RTL) side of the header. Rotates smoothly when
 * the card opens or closes.
 */
@Composable
fun DayDetailsArrow(
    isExpanded: Boolean,
    modifier: Modifier = Modifier
) {
    val rotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "day_details_arrow_rotation"
    )
    Icon(
        imageVector = Icons.Filled.KeyboardArrowDown,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .size(28.dp)
            .rotate(rotation)
    )
}

/**
 * Circular icon container for the right side of the header, tinted from the
 * active Material theme so it remains readable in dark mode.
 */
@Composable
fun DayDetailsIconCircle(
    icon: ImageVector,
    tint: Color = MaterialTheme.colorScheme.primary,
    size: Int = 40,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size((size * 0.55f).dp)
        )
    }
}
