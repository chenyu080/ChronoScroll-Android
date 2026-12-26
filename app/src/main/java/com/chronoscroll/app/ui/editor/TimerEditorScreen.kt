package com.chronoscroll.app.ui.editor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chronoscroll.app.domain.lunar.ChineseLunarCalendar
import com.chronoscroll.app.domain.model.Category
import com.chronoscroll.app.domain.model.ExpirationRule
import com.chronoscroll.app.domain.model.QuickBlockPreset
import com.chronoscroll.app.domain.model.TimerType
import com.chronoscroll.app.ui.background.TimerBackgroundSheet
import com.chronoscroll.app.ui.components.AddCategoryDialog
import com.chronoscroll.app.ui.components.ChronoDatePickerDialog
import com.chronoscroll.app.ui.components.ChronoTimePickerDialog
import com.chronoscroll.app.ui.components.ConfirmDeleteDialog
import com.chronoscroll.app.ui.components.DateFormatters
import com.chronoscroll.app.ui.components.SectionLabel
import com.chronoscroll.app.ui.components.StationeryCard
import com.chronoscroll.app.ui.theme.ChronoCardShape
import com.chronoscroll.app.ui.theme.ChronoTheme

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalLayoutApi::class,
    ExperimentalFoundationApi::class
)
@Composable
fun TimerEditorScreen(
    viewModel: TimerEditorViewModel,
    onClose: () -> Unit,
    onSaved: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var categoryToDelete by remember { mutableStateOf<Category?>(null) }
    var bgExpanded by remember { mutableStateOf(false) }
    var showBackgroundSheet by remember { mutableStateOf(false) }

    val lunarPreview = remember(state.targetDate) {
        runCatching { ChineseLunarCalendar.solarToLunar(state.targetDate).displayMonthDay() }.getOrNull()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(imageVector = Icons.Outlined.Close, contentDescription = "关闭")
                    }
                },
                title = {
                    Text(
                        text = if (state.isEditing) "编辑计时" else "新建计时",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                actions = {
                    Button(
                        onClick = { viewModel.save(onSaved) },
                        enabled = !state.isSaving,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChronoTheme.colors.accent,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Text("保存")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Title
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("名称")
                OutlinedTextField(
                    value = state.title,
                    onValueChange = { viewModel.updateTitle(it) },
                    singleLine = true,
                    placeholder = { Text("例如：考研初试、恋爱纪念、戒糖挑战") },
                    isError = state.errorMessage != null,
                    supportingText = state.errorMessage?.let { msg -> { Text(msg) } },
                    shape = ChronoCardShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = ChronoTheme.colors.paperSurface,
                        unfocusedContainerColor = ChronoTheme.colors.paperSurface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = ChronoTheme.colors.hairline
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 2. Type toggle (倒计时 / 正计时)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("类型")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SegmentedChoiceCard(
                        label = "倒计时",
                        sublabel = "距离未来目标",
                        selected = state.type == TimerType.COUNTDOWN,
                        onClick = { viewModel.updateType(TimerType.COUNTDOWN) },
                        modifier = Modifier.weight(1f)
                    )
                    SegmentedChoiceCard(
                        label = "正计时",
                        sublabel = "记录已过时光",
                        selected = state.type == TimerType.COUNTUP,
                        onClick = { viewModel.updateType(TimerType.COUNTUP) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 3. Date + optional Hour:Minute
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel(if (state.type == TimerType.COUNTDOWN) "目标日期" else "起始日期")
                StationeryCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(onClick = { showDatePicker = true })
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarToday,
                                contentDescription = null,
                                tint = ChronoTheme.colors.accent,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = DateFormatters.formatChineseDate(state.targetDate),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                if (lunarPreview != null) {
                                    Text(
                                        text = "农历 $lunarPreview",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ChronoTheme.colors.mutedText
                                    )
                                }
                            }
                        }
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = "选择日期",
                            tint = ChronoTheme.colors.mutedText
                        )
                    }

                    HorizontalDivider(thickness = 1.dp, color = ChronoTheme.colors.hairline)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = "精确到时分", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = "启用后支持精确小时与分钟倒数",
                                style = MaterialTheme.typography.bodySmall,
                                color = ChronoTheme.colors.mutedText
                            )
                        }
                        Switch(
                            checked = state.hasTimePrecision,
                            onCheckedChange = { viewModel.updateHasTimePrecision(it) },
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = ChronoTheme.colors.accent,
                                checkedThumbColor = Color.White
                            )
                        )
                    }

                    AnimatedVisibility(visible = state.hasTimePrecision) {
                        Column {
                            HorizontalDivider(thickness = 1.dp, color = ChronoTheme.colors.hairline)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(onClick = { showTimePicker = true })
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Schedule,
                                        contentDescription = null,
                                        tint = ChronoTheme.colors.mutedText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = DateFormatters.formatHourMinute(state.targetHour, state.targetMinute),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                Text(
                                    text = "修改时间",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ChronoTheme.colors.accent
                                )
                            }
                        }
                    }
                }
            }

            // 4. Category tag (with long-press delete for custom categories)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("分类标签") {
                    Text(
                        text = "长按自定义标签可删除",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChronoTheme.colors.mutedText
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.categories.forEach { category ->
                        val selected = state.categoryId == category.id
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else ChronoTheme.colors.paperSurface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else ChronoTheme.colors.hairline
                            ),
                            modifier = Modifier.combinedClickable(
                                onClick = { viewModel.selectCategory(if (selected) null else category.id) },
                                onLongClick = {
                                    if (!category.isDefault) {
                                        categoryToDelete = category
                                    }
                                }
                            )
                        ) {
                            Text(
                                text = category.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ChronoTheme.colors.paperSurface,
                        border = BorderStroke(1.dp, ChronoTheme.colors.hairline),
                        onClick = { showAddCategoryDialog = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(text = "新建", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // 5 & 6. Conditional Expiration Rule (Countdown) OR Include Start Day (Count-up)
            if (state.type == TimerType.COUNTDOWN) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel("到期规则")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SegmentedChoiceCard(
                            label = "停留在 0 天",
                            sublabel = "到期标记已结束",
                            selected = state.expirationRule == ExpirationRule.STOP_AT_ZERO,
                            onClick = { viewModel.updateExpirationRule(ExpirationRule.STOP_AT_ZERO) },
                            modifier = Modifier.weight(1f)
                        )
                        SegmentedChoiceCard(
                            label = "自动转正计时",
                            sublabel = "无缝流转至正计时",
                            selected = state.expirationRule == ExpirationRule.AUTO_CONVERT_TO_COUNTUP,
                            onClick = { viewModel.updateExpirationRule(ExpirationRule.AUTO_CONVERT_TO_COUNTUP) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                StationeryCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = "包含起始日", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = if (state.includeStartDay) {
                                    "起始当天记为「第 1 天」（适合纪念日）"
                                } else {
                                    "起始当天显示「今天开始」，次日「已过去 1 天」"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = ChronoTheme.colors.mutedText
                            )
                        }
                        Switch(
                            checked = state.includeStartDay,
                            onCheckedChange = { viewModel.updateIncludeStartDay(it) },
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = ChronoTheme.colors.accent,
                                checkedThumbColor = Color.White
                            )
                        )
                    }
                }
            }

            // 7. Quick Block Preset (only shown during creation; decoupled from background)
            if (!state.isEditing) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel("快捷积木预置（可选）")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickBlockPreset.entries.forEach { preset ->
                            val selected = state.selectedPreset == preset
                            SegmentedChoiceCard(
                                label = preset.displayName,
                                sublabel = preset.description,
                                selected = selected,
                                onClick = { viewModel.togglePreset(preset) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Compact collapsible background appearance row (defaults to FOLLOW_GLOBAL)
            StationeryCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(onClick = { bgExpanded = !bgExpanded })
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Palette,
                            contentDescription = null,
                            tint = ChronoTheme.colors.mutedText,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(text = "背景外观", style = MaterialTheme.typography.bodyLarge)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = state.backgroundSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = ChronoTheme.colors.mutedText
                        )
                        Icon(
                            imageVector = if (bgExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = null,
                            tint = ChronoTheme.colors.mutedText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                AnimatedVisibility(visible = bgExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HorizontalDivider(thickness = 1.dp, color = ChronoTheme.colors.hairline)
                        Text(
                            text = "默认自动跟随全局背景。也可为这一条单独设定纸感纯色、HEX 色值或相册照片背景。",
                            style = MaterialTheme.typography.bodySmall,
                            color = ChronoTheme.colors.mutedText
                        )
                        Button(
                            onClick = { showBackgroundSheet = true },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Text("自定义这条背景")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showDatePicker) {
        ChronoDatePickerDialog(
            initialDate = state.targetDate,
            onDismiss = { showDatePicker = false },
            onConfirm = { viewModel.updateTargetDate(it) }
        )
    }

    if (showTimePicker) {
        ChronoTimePickerDialog(
            initialHour = state.targetHour,
            initialMinute = state.targetMinute,
            onDismiss = { showTimePicker = false },
            onConfirm = { h, m -> viewModel.updateTargetTime(h, m) }
        )
    }

    if (showAddCategoryDialog) {
        AddCategoryDialog(
            onDismiss = { showAddCategoryDialog = false },
            onConfirm = { name ->
                viewModel.addCustomCategory(name)
                showAddCategoryDialog = false
            }
        )
    }

    categoryToDelete?.let { category ->
        ConfirmDeleteDialog(
            title = "删除自定义分类",
            message = "确定要删除分类「${category.name}」吗？属于该分类的计时事件不会被删除。",
            onDismiss = { categoryToDelete = null },
            onConfirm = {
                viewModel.deleteCategory(category.id)
                categoryToDelete = null
            }
        )
    }

    if (showBackgroundSheet) {
        TimerBackgroundSheet(
            titlePreview = state.title.ifBlank { "示例事件" },
            counterPreview = if (state.type == TimerType.COUNTDOWN) "还剩 42 天" else "第 100 天",
            initialConfig = state.background,
            globalPrefs = state.globalPreferences,
            imageStorage = viewModel.imageStorage,
            onDismiss = { showBackgroundSheet = false },
            onApply = { cfg ->
                viewModel.updateBackground(cfg)
                showBackgroundSheet = false
            }
        )
    }
}

@Composable
private fun SegmentedChoiceCard(
    label: String,
    sublabel: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = ChronoCardShape,
        color = if (selected) MaterialTheme.colorScheme.primary else ChronoTheme.colors.paperSurface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else ChronoTheme.colors.hairline
        ),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = sublabel,
                style = MaterialTheme.typography.bodySmall,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                } else {
                    ChronoTheme.colors.mutedText
                }
            )
        }
    }
}
