package com.chronoscroll.app.ui.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.LinearScale
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.chronoscroll.app.domain.lunar.ChineseLunarCalendar
import com.chronoscroll.app.domain.model.Milestone
import com.chronoscroll.app.domain.model.MilestoneNote
import com.chronoscroll.app.domain.model.RecurrenceConfig
import com.chronoscroll.app.domain.model.RecurrenceType
import com.chronoscroll.app.domain.model.TimeCalculationResult
import com.chronoscroll.app.domain.model.TimerEvent
import com.chronoscroll.app.domain.model.TimerType
import com.chronoscroll.app.ui.components.ChronoDatePickerDialog
import com.chronoscroll.app.ui.components.ChronoRulerProgressBar
import com.chronoscroll.app.ui.components.ClickableBadge
import com.chronoscroll.app.ui.components.DateFormatters
import com.chronoscroll.app.ui.components.StationeryCard
import com.chronoscroll.app.ui.components.StationeryFilterChip
import com.chronoscroll.app.ui.theme.ChronoTheme
import com.chronoscroll.app.ui.theme.TabularNumericFeature
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

@Composable
private fun ModuleCardHeader(
    icon: ImageVector,
    title: String,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ChronoTheme.colors.accent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
            )
        }
        if (trailing != null) {
            trailing()
        }
    }
}

/**
 * Block 1: Interval Progress Bar (区间进度条)
 */
@Composable
fun ProgressBarModuleCard(
    timer: TimerEvent,
    calc: TimeCalculationResult,
    today: LocalDate,
    onUpdateStartDate: (LocalDate) -> Unit
) {
    var showStartPicker by remember { mutableStateOf(false) }

    val isCountdown = calc.effectiveType == TimerType.COUNTDOWN && timer.type == TimerType.COUNTDOWN
    val effectiveStart = timer.startDate ?: timer.createdAtDate

    val (progressFloat, percentLabel, leftLabel, rightLabel) = if (isCountdown) {
        val pct = calc.progressPercent ?: 0.0
        val label = calc.progressFormatted ?: "0.0%"
        Quadruple(
            (pct / 100.0).toFloat(),
            label,
            "起始 ${DateFormatters.formatShortDate(effectiveStart)}",
            "目标 ${DateFormatters.formatShortDate(timer.targetDate)}"
        )
    } else {
        // Count-up milestone ruler toward next 100-day mark
        val rawElapsed = ChronoUnit.DAYS.between(timer.targetDate, today).coerceAtLeast(0L)
        val counted = if (timer.includeStartDay) rawElapsed + 1L else rawElapsed
        val nextHundred = ((counted / 100L) + 1L) * 100L
        val mod = counted % 100L
        val pct = (mod.toDouble() / 100.0) * 100.0
        Quadruple(
            (pct / 100.0).toFloat(),
            String.format(Locale.US, "%.1f%%", pct),
            "起始 ${DateFormatters.formatShortDate(timer.targetDate)}",
            "下一个百日 · 第 $nextHundred 天"
        )
    }

    StationeryCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ModuleCardHeader(
                icon = Icons.Outlined.LinearScale,
                title = "区间进度条",
                trailing = {
                    ClickableBadge(
                        text = "修改起始日",
                        onClick = { showStartPicker = true }
                    )
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = percentLabel,
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontFeatureSettings = TabularNumericFeature,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = ChronoTheme.colors.accent
                )
                Text(
                    text = if (isCountdown) "已完成区间" else "当前百日周期",
                    style = MaterialTheme.typography.bodySmall,
                    color = ChronoTheme.colors.mutedText,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }

            ChronoRulerProgressBar(
                progress = progressFloat,
                accentColor = ChronoTheme.colors.accent,
                height = 22.dp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = leftLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = ChronoTheme.colors.mutedText
                )
                Text(
                    text = rightLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = ChronoTheme.colors.mutedText
                )
            }
        }
    }

    if (showStartPicker) {
        ChronoDatePickerDialog(
            initialDate = if (timer.type == TimerType.COUNTUP) timer.targetDate else effectiveStart,
            onDismiss = { showStartPicker = false },
            onConfirm = { onUpdateStartDate(it) }
        )
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

/**
 * Block 2: Milestones Checklist / Timeline (阶段里程碑)
 */
@Composable
fun MilestonesModuleCard(
    milestones: List<Milestone>,
    today: LocalDate,
    parentTargetDate: LocalDate = today.plusDays(7),
    parentType: TimerType = TimerType.COUNTDOWN,
    onAddMilestone: (String, LocalDate) -> Unit,
    onToggleMilestone: (Milestone) -> Unit,
    onDeleteMilestone: (Long) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }

    StationeryCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ModuleCardHeader(
                icon = Icons.Outlined.CheckCircle,
                title = "阶段里程碑",
                trailing = {
                    ClickableBadge(
                        text = "+ 添加",
                        onClick = { showAddDialog = true }
                    )
                }
            )

            if (milestones.isEmpty()) {
                Text(
                    text = "尚未添加子目标，可将长期计划拆解为清晰节点。",
                    style = MaterialTheme.typography.bodySmall,
                    color = ChronoTheme.colors.mutedText
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    milestones.forEachIndexed { index, milestone ->
                        val diffDays = ChronoUnit.DAYS.between(today, milestone.targetDate)
                        val relLabel = when {
                            milestone.isCompleted -> "已完成"
                            diffDays > 0 -> "还剩 ${diffDays} 天"
                            diffDays == 0L -> "就是今天"
                            else -> "已过 ${-diffDays} 天"
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onToggleMilestone(milestone) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = if (milestone.isCompleted) {
                                        Icons.Outlined.CheckCircle
                                    } else {
                                        Icons.Outlined.RadioButtonUnchecked
                                    },
                                    contentDescription = if (milestone.isCompleted) "标记未完成" else "标记完成",
                                    tint = if (milestone.isCompleted) ChronoTheme.colors.accent else ChronoTheme.colors.mutedText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = milestone.title,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        textDecoration = if (milestone.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    color = if (milestone.isCompleted) ChronoTheme.colors.mutedText else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${DateFormatters.formatShortDate(milestone.targetDate)} · $relLabel",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (!milestone.isCompleted && diffDays == 0L) ChronoTheme.colors.accent else ChronoTheme.colors.mutedText
                                )
                            }
                            IconButton(
                                onClick = { onDeleteMilestone(milestone.id) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "删除里程碑",
                                    tint = ChronoTheme.colors.mutedText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        if (index < milestones.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 38.dp),
                                thickness = 1.dp,
                                color = ChronoTheme.colors.hairline
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        val defaultDate = if (parentType == TimerType.COUNTDOWN && !parentTargetDate.isBefore(today)) {
            val plus7 = today.plusDays(7)
            if (plus7.isAfter(parentTargetDate)) parentTargetDate else plus7
        } else {
            today.plusDays(7)
        }
        AddMilestoneDialog(
            initialDate = defaultDate,
            parentTargetDate = parentTargetDate,
            parentType = parentType,
            onDismiss = { showAddDialog = false },
            onConfirm = { title, date ->
                onAddMilestone(title, date)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddMilestoneDialog(
    initialDate: LocalDate,
    parentTargetDate: LocalDate,
    parentType: TimerType,
    onDismiss: () -> Unit,
    onConfirm: (String, LocalDate) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(initialDate) }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ChronoTheme.colors.paperSurface,
        title = { Text("添加阶段里程碑", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    singleLine = true,
                    label = { Text("节点名称") },
                    placeholder = { Text("例如：完成一轮复习") },
                    modifier = Modifier.fillMaxWidth()
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "目标日期", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = DateFormatters.formatShortDate(date),
                            style = MaterialTheme.typography.titleSmall,
                            color = ChronoTheme.colors.accent
                        )
                    }
                }
                if (parentType == TimerType.COUNTDOWN && date.isAfter(parentTargetDate)) {
                    Text(
                        text = "提示：所选日期晚于主事件目标日（${DateFormatters.formatShortDate(parentTargetDate)}）",
                        style = MaterialTheme.typography.bodySmall,
                        color = ChronoTheme.colors.accent
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title.trim(), date) },
                enabled = title.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ChronoTheme.colors.accent,
                    contentColor = Color.White
                )
            ) {
                Text("添加")
            }
        }
    )

    if (showDatePicker) {
        ChronoDatePickerDialog(
            initialDate = date,
            onDismiss = { showDatePicker = false },
            onConfirm = { date = it }
        )
    }
}

/**
 * Block 3: Milestone Notes / Time Capsule (节点笔记 — text-only with auto-stamped progress label)
 */
@Composable
fun NotesModuleCard(
    notes: List<MilestoneNote>,
    currentStampLabel: String,
    onAddNote: (String) -> Unit,
    onUpdateNote: (MilestoneNote, String) -> Unit,
    onDeleteNote: (Long) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<MilestoneNote?>(null) }

    StationeryCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ModuleCardHeader(
                icon = Icons.AutoMirrored.Outlined.Notes,
                title = "节点笔记",
                trailing = {
                    ClickableBadge(
                        text = "+ 记一笔",
                        onClick = { showAddDialog = true }
                    )
                }
            )

            if (notes.isEmpty()) {
                Text(
                    text = "纯文字时间胶囊。新增笔记将自动盖章当前进度「$currentStampLabel」。",
                    style = MaterialTheme.typography.bodySmall,
                    color = ChronoTheme.colors.mutedText
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    notes.forEachIndexed { index, note ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = ChronoTheme.colors.accent.copy(alpha = 0.1f)
                                    ) {
                                        Text(
                                            text = note.progressStampLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ChronoTheme.colors.accent,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = DateFormatters.formatDateTime(note.createdAtEpochMillis),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChronoTheme.colors.mutedText
                                    )
                                }

                                Row {
                                    IconButton(
                                        onClick = { editingNote = note },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = "编辑笔记",
                                            tint = ChronoTheme.colors.mutedText,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteNote(note.id) },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "删除笔记",
                                            tint = ChronoTheme.colors.mutedText,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = note.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        if (index < notes.lastIndex) {
                            HorizontalDivider(thickness = 1.dp, color = ChronoTheme.colors.hairline)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        NoteInputDialog(
            title = "写下节点笔记",
            stampHint = "将自动标记：$currentStampLabel",
            initialText = "",
            onDismiss = { showAddDialog = false },
            onConfirm = { content ->
                onAddNote(content)
                showAddDialog = false
            }
        )
    }

    editingNote?.let { target ->
        NoteInputDialog(
            title = "编辑节点笔记",
            stampHint = "原始标记：${target.progressStampLabel}",
            initialText = target.content,
            onDismiss = { editingNote = null },
            onConfirm = { content ->
                onUpdateNote(target, content)
                editingNote = null
            }
        )
    }
}

@Composable
private fun NoteInputDialog(
    title: String,
    stampHint: String,
    initialText: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var content by remember { mutableStateOf(initialText) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ChronoTheme.colors.paperSurface,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stampHint,
                    style = MaterialTheme.typography.labelMedium,
                    color = ChronoTheme.colors.accent
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    minLines = 3,
                    maxLines = 6,
                    placeholder = { Text("记录此刻的想法与进度……") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(content.trim()) },
                enabled = content.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ChronoTheme.colors.accent,
                    contentColor = Color.White
                )
            ) {
                Text("保存")
            }
        }
    )
}

/**
 * Block 4: Recurrence & Offline Chinese Lunar Calendar (周期循环与农历)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecurrenceLunarModuleCard(
    timer: TimerEvent,
    today: LocalDate,
    onUpdateRecurrence: (RecurrenceConfig, LocalDate?) -> Unit
) {
    val rec = timer.recurrence
    var showCustomDaysDialog by remember { mutableStateOf(false) }
    var showLunarPickerDialog by remember { mutableStateOf(false) }

    val solarAsLunar = remember(timer.targetDate) {
        runCatching { ChineseLunarCalendar.solarToLunar(timer.targetDate) }.getOrNull()
    }

    val nextLunarSolar = remember(rec.useLunar, rec.lunarMonth, rec.lunarDay, rec.isLunarLeapMonth, today) {
        if (rec.useLunar && rec.lunarMonth != null && rec.lunarDay != null) {
            runCatching {
                ChineseLunarCalendar.nextSolarDateForLunar(
                    lunarMonth = rec.lunarMonth,
                    lunarDay = rec.lunarDay,
                    isLeapMonth = rec.isLunarLeapMonth,
                    onOrAfter = today
                )
            }.getOrNull()
        } else {
            null
        }
    }

    StationeryCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ModuleCardHeader(
                icon = Icons.Outlined.Repeat,
                title = "周期循环与农历"
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val options = listOf(
                    RecurrenceType.NONE to "不循环",
                    RecurrenceType.MONTHLY to "每月",
                    RecurrenceType.YEARLY to "每年",
                    RecurrenceType.CUSTOM_DAYS to if (rec.customIntervalDays > 0) "每${rec.customIntervalDays}天" else "自定义"
                )
                options.forEach { (type, label) ->
                    StationeryFilterChip(
                        label = label,
                        selected = rec.type == type,
                        onClick = {
                            if (type == RecurrenceType.CUSTOM_DAYS) {
                                showCustomDaysDialog = true
                            } else {
                                onUpdateRecurrence(rec.copy(type = type), null)
                            }
                        }
                    )
                }
            }

            HorizontalDivider(thickness = 1.dp, color = ChronoTheme.colors.hairline)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "农历日期联动（1900–2100 离线）", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = solarAsLunar?.let { "当前公历对应：${it.displayFull()}（${it.zodiac()}年）" }
                            ?: "支持传统节日与农历生日自动跨年滚动",
                        style = MaterialTheme.typography.bodySmall,
                        color = ChronoTheme.colors.mutedText
                    )
                }
                Switch(
                    checked = rec.useLunar,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            val lunar = solarAsLunar
                            val updated = rec.copy(
                                useLunar = true,
                                type = if (rec.type == RecurrenceType.NONE) RecurrenceType.YEARLY else rec.type,
                                lunarMonth = rec.lunarMonth ?: lunar?.month ?: 1,
                                lunarDay = rec.lunarDay ?: lunar?.day ?: 1,
                                isLunarLeapMonth = rec.isLunarLeapMonth || (lunar?.isLeapMonth ?: false)
                            )
                            onUpdateRecurrence(updated, null)
                        } else {
                            onUpdateRecurrence(rec.copy(useLunar = false), null)
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = ChronoTheme.colors.accent,
                        checkedThumbColor = Color.White
                    )
                )
            }

            if (rec.useLunar) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    onClick = { showLunarPickerDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = null,
                                tint = ChronoTheme.colors.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                val lunarLabel = com.chronoscroll.app.domain.model.LunarDate(
                                    year = solarAsLunar?.year ?: today.year,
                                    month = rec.lunarMonth ?: 1,
                                    day = rec.lunarDay ?: 1,
                                    isLeapMonth = rec.isLunarLeapMonth
                                ).displayMonthDay()
                                Text(text = "锁定农历：$lunarLabel", style = MaterialTheme.typography.titleSmall)
                                if (nextLunarSolar != null) {
                                    Text(
                                        text = "下次公历日期：${DateFormatters.formatChineseDate(nextLunarSolar)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ChronoTheme.colors.mutedText
                                    )
                                }
                            }
                        }
                        Text(
                            text = "修改",
                            style = MaterialTheme.typography.labelLarge,
                            color = ChronoTheme.colors.accent
                        )
                    }
                }
            }
        }
    }

    if (showCustomDaysDialog) {
        CustomIntervalDialog(
            initialDays = if (rec.customIntervalDays > 0) rec.customIntervalDays else 30,
            onDismiss = { showCustomDaysDialog = false },
            onConfirm = { days ->
                onUpdateRecurrence(rec.copy(type = RecurrenceType.CUSTOM_DAYS, customIntervalDays = days), null)
                showCustomDaysDialog = false
            }
        )
    }

    if (showLunarPickerDialog) {
        LunarMonthDayPickerDialog(
            initialMonth = rec.lunarMonth ?: solarAsLunar?.month ?: 1,
            initialDay = rec.lunarDay ?: solarAsLunar?.day ?: 1,
            initialIsLeap = rec.isLunarLeapMonth,
            onDismiss = { showLunarPickerDialog = false },
            onConfirm = { month, day, isLeap ->
                val resolvedSolar = runCatching {
                    ChineseLunarCalendar.nextSolarDateForLunar(
                        lunarMonth = month,
                        lunarDay = day,
                        isLeapMonth = isLeap,
                        onOrAfter = today
                    )
                }.getOrNull()
                onUpdateRecurrence(
                    rec.copy(
                        useLunar = true,
                        type = RecurrenceType.YEARLY,
                        lunarMonth = month,
                        lunarDay = day,
                        isLunarLeapMonth = isLeap
                    ),
                    resolvedSolar
                )
                showLunarPickerDialog = false
            }
        )
    }
}

@Composable
private fun CustomIntervalDialog(
    initialDays: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var text by remember { mutableStateOf(initialDays.toString()) }
    val parsed = text.toIntOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ChronoTheme.colors.paperSurface,
        title = { Text("自定义循环间隔", style = MaterialTheme.typography.titleLarge) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.all(Char::isDigit) && it.length <= 4) text = it },
                singleLine = true,
                label = { Text("每隔多少天循环") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
        confirmButton = {
            Button(
                onClick = { if (parsed != null && parsed > 0) onConfirm(parsed) },
                enabled = parsed != null && parsed > 0,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ChronoTheme.colors.accent,
                    contentColor = Color.White
                )
            ) {
                Text("确定")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LunarMonthDayPickerDialog(
    initialMonth: Int,
    initialDay: Int,
    initialIsLeap: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (month: Int, day: Int, isLeap: Boolean) -> Unit
) {
    var month by remember { mutableIntStateOf(initialMonth.coerceIn(1, 12)) }
    var day by remember { mutableIntStateOf(initialDay.coerceIn(1, 30)) }
    var isLeap by remember { mutableStateOf(initialIsLeap) }

    val monthNames = listOf("正月", "二月", "三月", "四月", "五月", "六月", "七月", "八月", "九月", "十月", "冬月", "腊月")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ChronoTheme.colors.paperSurface,
        title = { Text("选择农历月日", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("月份", style = MaterialTheme.typography.labelLarge, color = ChronoTheme.colors.mutedText)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    monthNames.forEachIndexed { idx, name ->
                        val m = idx + 1
                        StationeryFilterChip(
                            label = name,
                            selected = month == m,
                            onClick = { month = m }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("若当年含闰月则匹配闰月", style = MaterialTheme.typography.bodySmall)
                    Switch(
                        checked = isLeap,
                        onCheckedChange = { isLeap = it },
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = ChronoTheme.colors.accent,
                            checkedThumbColor = Color.White
                        )
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("日期", style = MaterialTheme.typography.labelLarge, color = ChronoTheme.colors.mutedText)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(onClick = { if (day > 1) day-- }) { Text("－") }
                        Text(
                            text = com.chronoscroll.app.domain.model.LunarDate(2025, month, day, isLeap).displayMonthDay(),
                            style = MaterialTheme.typography.titleSmall,
                            color = ChronoTheme.colors.accent
                        )
                        TextButton(onClick = { if (day < 30) day++ }) { Text("＋") }
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
        confirmButton = {
            Button(
                onClick = { onConfirm(month, day, isLeap) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ChronoTheme.colors.accent,
                    contentColor = Color.White
                )
            ) {
                Text("应用")
            }
        }
    )
}
