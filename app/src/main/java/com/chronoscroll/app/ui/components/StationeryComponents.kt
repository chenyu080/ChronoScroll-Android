package com.chronoscroll.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.chronoscroll.app.ui.theme.ChronoCardShape
import com.chronoscroll.app.ui.theme.ChronoTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun StationeryCard(
    modifier: Modifier = Modifier,
    containerColor: Color = ChronoTheme.colors.paperSurface,
    borderColor: Color = ChronoTheme.colors.hairline,
    borderWidth: Dp = 1.dp,
    shape: RoundedCornerShape = ChronoCardShape,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    if (onClick != null) {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = BorderStroke(borderWidth, borderColor),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            onClick = onClick
        ) {
            Column(content = content)
        }
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = BorderStroke(borderWidth, borderColor),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Column(content = content)
        }
    }
}

/**
 * Signature Swiss-ruler horizontal progress bar echoing the 时间卷轴 app icon:
 * fine baseline track, minimalist vertical ruler ticks, vermilion progress fill & cursor marker.
 */
@Composable
fun ChronoRulerProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    accentColor: Color = ChronoTheme.colors.accent,
    trackColor: Color = ChronoTheme.colors.hairline,
    tickColor: Color = ChronoTheme.colors.mutedText.copy(alpha = 0.38f),
    tickCount: Int = 20,
    height: Dp = 18.dp
) {
    val clamped = progress.coerceIn(0f, 1f)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val w = size.width
        val h = size.height
        val baselineY = h - 3.dp.toPx()

        // Track baseline
        drawLine(
            color = trackColor,
            start = Offset(0f, baselineY),
            end = Offset(w, baselineY),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Ruler ticks
        val safeTicks = tickCount.coerceAtLeast(4)
        for (i in 0..safeTicks) {
            val x = (i.toFloat() / safeTicks.toFloat()) * w
            val isMajor = i % 5 == 0
            val tickHeight = if (isMajor) 8.dp.toPx() else 4.dp.toPx()
            drawLine(
                color = if (x <= w * clamped) accentColor.copy(alpha = 0.65f) else tickColor,
                start = Offset(x, baselineY),
                end = Offset(x, baselineY - tickHeight),
                strokeWidth = if (isMajor) 1.4.dp.toPx() else 1.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Active fill bar
        val markerX = w * clamped
        if (markerX > 0f) {
            drawLine(
                color = accentColor,
                start = Offset(0f, baselineY),
                end = Offset(markerX, baselineY),
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Vertical Signal Vermilion cursor marker
        drawLine(
            color = accentColor,
            start = Offset(markerX, baselineY + 2.dp.toPx()),
            end = Offset(markerX, 1.dp.toPx()),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = accentColor,
            radius = 2.5.dp.toPx(),
            center = Offset(markerX, 2.dp.toPx())
        )
    }
}

@Composable
fun StationeryFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingContent: (@Composable () -> Unit)? = null
) {
    val bgColor = if (selected) MaterialTheme.colorScheme.primary else ChronoTheme.colors.paperSurface
    val contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else ChronoTheme.colors.hairline

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        contentColor = contentColor,
        border = BorderStroke(1.dp, borderColor),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (leadingContent != null) {
                leadingContent()
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    confirmText: String = "确认删除",
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ChronoTheme.colors.paperSurface,
        title = {
            Text(text = title, style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = ChronoTheme.colors.mutedText
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ChronoTheme.colors.accent,
                    contentColor = Color.White
                )
            ) {
                Text(confirmText)
            }
        }
    )
}

@Composable
fun AddCategoryDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ChronoTheme.colors.paperSurface,
        title = {
            Text(text = "新建分类", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 12) name = it },
                singleLine = true,
                label = { Text("分类名称") },
                placeholder = { Text("例如：旅行、纪念日") },
                modifier = Modifier.fillMaxWidth()
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isNotEmpty()) {
                        onConfirm(trimmed)
                    }
                },
                enabled = name.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text("添加")
            }
        }
    )
}

/**
 * Timezone-safe DatePicker wrapper converting LocalDate via UTC midnight millis.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChronoDatePickerDialog(
    initialDate: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit
) {
    val initialUtcMillis = remember(initialDate) {
        initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = datePickerState.selectedDateMillis
                    if (millis != null) {
                        val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        onConfirm(picked)
                    }
                    onDismiss()
                }
            ) {
                Text("确定", color = ChronoTheme.colors.accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChronoTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    val timePickerState = rememberTimePickerState(
        initialHour = initialHour.coerceIn(0, 23),
        initialMinute = initialMinute.coerceIn(0, 59),
        is24Hour = true
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ChronoTheme.colors.paperSurface,
        title = {
            Text(text = "选择具体时间", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                TimePicker(state = timePickerState)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(timePickerState.hour, timePickerState.minute)
                    onDismiss()
                }
            ) {
                Text("确定", color = ChronoTheme.colors.accent)
            }
        }
    )
}

@Composable
fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = ChronoTheme.colors.mutedText
        )
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun ClickableBadge(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    textColor: Color = ChronoTheme.colors.accent
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = textColor.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, textColor.copy(alpha = 0.25f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = textColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
