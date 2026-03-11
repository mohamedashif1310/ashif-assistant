package com.schedulemanager.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.schedulemanager.data.model.Priority

/**
 * A composable that displays a visual indicator for schedule priority levels.
 * Shows a colored circle that represents the priority (high, medium, low).
 *
 * @param priority The priority level to display
 * @param size The diameter of the indicator circle
 * @param modifier Optional modifier for the indicator
 */
@Composable
fun PriorityIndicator(
    priority: Priority,
    modifier: Modifier = Modifier,
    size: Dp = 12.dp
) {
    val color = when (priority) {
        Priority.HIGH -> MaterialTheme.colorScheme.error
        Priority.MEDIUM -> Color(0xFFFFA726) // Orange
        Priority.LOW -> MaterialTheme.colorScheme.tertiary
    }
    
    Box(
        modifier = modifier
            .size(size)
            .background(color = color, shape = CircleShape)
    )
}
