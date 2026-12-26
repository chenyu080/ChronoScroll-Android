package com.chronoscroll.app.ui.detail

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LinearScale
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chronoscroll.app.domain.lunar.ChineseLunarCalendar
import com.chronoscroll.app.domain.model.BackgroundMode
import com.chronoscroll.app.domain.model.TimeUnitFormat
import com.chronoscroll.app.domain.model.TimerBackgroundConfig
import com.chronoscroll.app.domain.model.TimerModuleType
import com.chronoscroll.app.domain.model.TimerType
import com.chronoscroll.app.ui.background.ContrastUtils
import com.chronoscroll.app.ui.background.TimerBackgroundSheet
import com.chronoscroll.app.ui.background.TimerCardBackgroundBackdrop
import com.chronoscroll.app.ui.background.resolveEffectiveBackgroundForDetail
import com.chronoscroll.app.ui.components.ConfirmDeleteDialog
import com.chronoscroll.app.ui.components.DateFormatters
import com.chronoscroll.app.ui.components.StationeryCard
import com.chronoscroll.app.ui.components.rememberLiveClockState
import com.chronoscroll.app.ui.theme.ChronoCardShape
import com.chronoscroll.app.ui.theme.ChronoTheme
import com.chronoscroll.app.ui.theme.TabularNumericFeature

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimerDetailScreen(
    viewModel: TimerDetailViewModel,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    rememberLiveClockState(
        hasActivePreciseTimers = state.timer?.hasTimePrecision == true,
        onClockRefresh = { viewModel.refreshClock(it) }
    )

    var showMoreMenu by remember { mutableStateOf(false) }
    var showModuleSheet by remember { mutableStateOf(false) }
    var showBackgroundSheet by remember { mutableStateOf(false) }
    var showReminderSheet by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val timer = state.timer
    val calc = state.calculation

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                },
                title = {
                    Text(
                        text = timer?.title ?: "事件详情",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    if (timer != null) {
                        IconButton(onClick = { showBackgroundSheet = true }) {
                            Icon(imageVector = Icons.Outlined.Palette, contentDescription = "背景外观")
                        }
                        IconButton(onClick = { onEdit(timer.id) }) {
                            Icon(imageVector = Icons.Outlined.Edit, contentDescription = "编辑")
                        }
                        Box {
                            IconButton(onClick = { showMoreMenu = true }) {
                                Icon(imageVector = Icons.Outlined.MoreVert, contentDescription = "更多")
                            }
                            DropdownMenu(
                                expanded = showMoreMenu,
                                onDismissRequest = { showMoreMenu = false },
                                containerColor = ChronoTheme.colors.paperSurface
                            ) {
                                DropdownMenuItem(
                                    text = { Text(if (timer.isPinned) "取消置顶" else "置顶") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (timer.isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                                            contentDescription = null,
                                            tint = if (timer.isPinned) ChronoTheme.colors.accent else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        viewModel.togglePin()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("提醒设置") },
                                    leadingIcon = { Icon(Icons.Outlined.NotificationsActive, contentDescription = null) },
                                    onClick = {
                                        showMoreMenu = false
                                        showReminderSheet = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("分享") },
                                    leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
                                    onClick = {
                                        showMoreMenu = false
                                        val text = viewModel.buildShareText()
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, text)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "分享时间卷轴"))
                                    }
                                )
                                HorizontalDivider(thickness = 1.dp, color = ChronoTheme.colors.hairline)
                                DropdownMenuItem(
                                    text = { Text("移入历史归档") },
                                    leadingIcon = { Icon(Icons.Outlined.Archive, contentDescription = null) },
                                    onClick = {
                                        showMoreMenu = false
                                        viewModel.archiveTimer(onDone = onBack)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("永久删除", color = ChronoTheme.colors.accent) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = null,
                                            tint = ChronoTheme.colors.accent
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        showDeleteDialog = true
                                    }
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("正在读取……", color = ChronoTheme.colors.mutedText)
            }
            return@Scaffold
        }

        if (timer == null || calc == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("未找到该计时事件", color = ChronoTheme.colors.mutedText)
            }
            return@Scaffold
        }

        val unitLabel = when (timer.preferredUnit) {
            TimeUnitFormat.YMD -> "年月日"
            TimeUnitFormat.TOTAL_DAYS -> "总天数"
            TimeUnitFormat.TOTAL_WEEKS -> "总周数"
        }

        val lunarText = remember(timer.targetDate, timer.enabledModules) {
            if (TimerModuleType.RECURRENCE_LUNAR in timer.enabledModules) {
                runCatching { ChineseLunarCalendar.solarToLunar(timer.targetDate).displayFull() }.getOrNull()
            } else {
                null
            }
        }

        val resolvedBg = resolveEffectiveBackgroundForDetail(
            timerBg = timer.background,
            prefs = state.preferences,
            isDarkTheme = ChronoTheme.colors.isDark
        )
        val hasCustomHeroBackdrop = resolvedBg.isPhoto || !resolvedBg.usesGlobalPaperThemeFallback
        val heroPalette = when {
            resolvedBg.isPhoto -> ContrastUtils.resolveSurfacePaletteForPhoto(
                photoPath = resolvedBg.photoPath,
                scrimOpacity = resolvedBg.scrimOpacity
            )
            hasCustomHeroBackdrop -> ContrastUtils.resolveSurfacePaletteForSolid(resolvedBg.solidColorArgb)
            else -> null
        }

        val heroPrimaryText = heroPalette?.primaryText ?: MaterialTheme.colorScheme.onSurface
        val heroMutedText = heroPalette?.secondaryText ?: ChronoTheme.colors.mutedText
        val heroChipContainer = heroPalette?.chipContainer ?: MaterialTheme.colorScheme.surfaceVariant
        val heroAccentColor = when {
            calc.isEnded -> heroMutedText
            heroPalette != null && calc.effectiveType == TimerType.COUNTDOWN -> heroPalette.accent
            heroPalette != null -> heroPalette.primaryText
            calc.effectiveType == TimerType.COUNTDOWN -> ChronoTheme.colors.accent
            else -> MaterialTheme.colorScheme.primary
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Header Card rendered over its resolved background (per-timer override or inherited global)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = ChronoCardShape,
                color = if (hasCustomHeroBackdrop) Color.Transparent else ChronoTheme.colors.paperSurface,
                border = BorderStroke(
                    width = if (hasCustomHeroBackdrop) 1.5.dp else 1.dp,
                    color = heroPalette?.border ?: ChronoTheme.colors.hairline
                )
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (resolvedBg.isPhoto && !resolvedBg.photoPath.isNullOrBlank()) {
                        TimerCardBackgroundBackdrop(
                            background = TimerBackgroundConfig(
                                mode = BackgroundMode.PHOTO,
                                photoPath = resolvedBg.photoPath,
                                scrimOpacity = resolvedBg.scrimOpacity,
                                blurRadius = resolvedBg.blurRadius
                            ),
                            modifier = Modifier.matchParentSize()
                        )
                    } else if (hasCustomHeroBackdrop) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(Color(resolvedBg.solidColorArgb))
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = heroAccentColor.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = when {
                                            calc.isAutoConverted -> "自动转正计时"
                                            calc.effectiveType == TimerType.COUNTDOWN -> "倒计时"
                                            else -> "正计时"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = heroAccentColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                state.category?.let { category ->
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = heroChipContainer
                                    ) {
                                        Text(
                                            text = category.name,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = heroMutedText,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = heroChipContainer,
                                onClick = { viewModel.cycleUnit() }
                            ) {
                                Text(
                                    text = "单位：$unitLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = heroMutedText,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = timer.title,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = heroPrimaryText
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.cycleUnit() }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (calc.prefixLabel.isNotEmpty()) {
                                Text(
                                    text = calc.prefixLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = heroMutedText,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                            }
                            val rawHero = calc.unitDisplay(timer.preferredUnit)
                            val detailFontSize = when {
                                rawHero.length <= 8 -> 44.sp
                                rawHero.length <= 13 -> 34.sp
                                rawHero.length <= 15 -> 26.sp
                                else -> 22.sp
                            }
                            val detailLineHeight = when {
                                rawHero.length <= 8 -> 50.sp
                                rawHero.length <= 13 -> 40.sp
                                rawHero.length <= 15 -> 32.sp
                                else -> 28.sp
                            }
                            Text(
                                text = DateFormatters.formatHeroDisplayText(rawHero),
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = detailFontSize,
                                    lineHeight = detailLineHeight,
                                    fontFeatureSettings = TabularNumericFeature,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = heroAccentColor,
                                maxLines = 2
                            )
                        }

                        HorizontalDivider(
                            thickness = 1.dp,
                            color = heroPalette?.border ?: ChronoTheme.colors.hairline
                        )

                        val dateLine = if (timer.hasTimePrecision && timer.targetEpochMillis != null) {
                            DateFormatters.formatDateTime(timer.targetEpochMillis)
                        } else {
                            DateFormatters.formatChineseDate(timer.targetDate)
                        }
                        Text(
                            text = if (timer.type == TimerType.COUNTDOWN) "目标日期：$dateLine" else "起始日期：$dateLine",
                            style = MaterialTheme.typography.bodySmall,
                            color = heroMutedText
                        )
                        if (lunarText != null) {
                            Text(
                                text = "农历 $lunarText",
                                style = MaterialTheme.typography.bodySmall,
                                color = heroMutedText
                            )
                        }
                    }
                }
            }

            // Strict On-Demand Rendering: ONLY render enabled modular blocks!
            if (TimerModuleType.PROGRESS_BAR in timer.enabledModules) {
                ProgressBarModuleCard(
                    timer = timer,
                    calc = calc,
                    today = state.today,
                    onUpdateStartDate = { viewModel.updateStartDate(it) }
                )
            }

            if (TimerModuleType.MILESTONES in timer.enabledModules) {
                MilestonesModuleCard(
                    milestones = state.milestones,
                    today = state.today,
                    parentTargetDate = timer.targetDate,
                    parentType = timer.type,
                    onAddMilestone = { title, date -> viewModel.addMilestone(title, date) },
                    onToggleMilestone = { viewModel.toggleMilestone(it) },
                    onDeleteMilestone = { viewModel.deleteMilestone(it) }
                )
            }

            if (TimerModuleType.NOTES in timer.enabledModules) {
                NotesModuleCard(
                    notes = state.notes,
                    currentStampLabel = calc.progressStampLabel,
                    onAddNote = { viewModel.addNote(it) },
                    onUpdateNote = { note, text -> viewModel.updateNote(note, text) },
                    onDeleteNote = { viewModel.deleteNote(it) }
                )
            }

            if (TimerModuleType.RECURRENCE_LUNAR in timer.enabledModules) {
                RecurrenceLunarModuleCard(
                    timer = timer,
                    today = state.today,
                    onUpdateRecurrence = { cfg, date -> viewModel.updateRecurrence(cfg, date) }
                )
            }

            // Bottom Trigger: "+ 添加功能积木"
            OutlinedButton(
                onClick = { showModuleSheet = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, ChronoTheme.colors.hairline)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    tint = ChronoTheme.colors.accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.padding(horizontal = 3.dp))
                Text(
                    text = "添加功能积木",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showModuleSheet && timer != null) {
        ModuleToggleBottomSheet(
            enabledModules = timer.enabledModules,
            onToggle = { viewModel.toggleModule(it) },
            onDismiss = { showModuleSheet = false }
        )
    }

    if (showBackgroundSheet && timer != null && calc != null) {
        TimerBackgroundSheet(
            titlePreview = timer.title,
            counterPreview = if (calc.prefixLabel.isNotEmpty()) {
                "${calc.prefixLabel} ${calc.unitDisplay(timer.preferredUnit)}"
            } else {
                calc.unitDisplay(timer.preferredUnit)
            },
            initialConfig = timer.background,
            globalPrefs = state.preferences,
            imageStorage = viewModel.imageStorage,
            onDismiss = { showBackgroundSheet = false },
            onApply = { cfg ->
                viewModel.updateBackground(cfg)
                showBackgroundSheet = false
            }
        )
    }

    if (showReminderSheet && timer != null) {
        TimerReminderSheet(
            initialConfig = timer.reminder,
            onDismiss = { showReminderSheet = false },
            onSave = { cfg ->
                viewModel.updateReminder(cfg)
                showReminderSheet = false
            }
        )
    }

    if (showDeleteDialog && timer != null) {
        ConfirmDeleteDialog(
            title = "删除计时事件",
            message = "确定要永久删除「${timer.title}」及其全部里程碑与节点笔记吗？此操作无法撤销。",
            onDismiss = { showDeleteDialog = false },
            onConfirm = {
                showDeleteDialog = false
                viewModel.deleteTimer(onDone = onBack)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModuleToggleBottomSheet(
    enabledModules: Set<TimerModuleType>,
    onToggle: (TimerModuleType) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    data class ModuleMeta(val type: TimerModuleType, val icon: ImageVector, val title: String, val desc: String)

    val items = listOf(
        ModuleMeta(TimerModuleType.PROGRESS_BAR, Icons.Outlined.LinearScale, "区间进度条", "可视化百分比标尺与起始日调整"),
        ModuleMeta(TimerModuleType.MILESTONES, Icons.Outlined.CheckCircle, "阶段里程碑", "在主计时下拆解多个子目标节点"),
        ModuleMeta(TimerModuleType.NOTES, Icons.AutoMirrored.Outlined.Notes, "节点笔记", "自动盖章当前天数的纯文字时间胶囊"),
        ModuleMeta(TimerModuleType.RECURRENCE_LUNAR, Icons.Outlined.Repeat, "周期循环与农历", "支持月/年/自定义循环与离线农历转换")
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ChronoTheme.colors.paperSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = "管理功能积木", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "关闭积木仅隐藏展示，不会删除已有里程碑或节点笔记数据。",
                    style = MaterialTheme.typography.bodySmall,
                    color = ChronoTheme.colors.mutedText
                )
            }

            HorizontalDivider(thickness = 1.dp, color = ChronoTheme.colors.hairline)

            items.forEach { meta ->
                val enabled = meta.type in enabledModules
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggle(meta.type) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = meta.icon,
                            contentDescription = null,
                            tint = if (enabled) ChronoTheme.colors.accent else ChronoTheme.colors.mutedText,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(text = meta.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = meta.desc,
                                style = MaterialTheme.typography.bodySmall,
                                color = ChronoTheme.colors.mutedText
                            )
                        }
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = { onToggle(meta.type) },
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = ChronoTheme.colors.accent,
                            checkedThumbColor = Color.White
                        )
                    )
                }
            }
        }
    }
}
