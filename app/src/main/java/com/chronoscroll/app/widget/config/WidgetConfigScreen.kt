package com.chronoscroll.app.widget.config

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.chronoscroll.app.domain.calculator.LongTermTimeCalculator
import com.chronoscroll.app.domain.model.BackgroundMode
import com.chronoscroll.app.domain.model.GlobalBackgroundMode
import com.chronoscroll.app.domain.model.TimeCalculationResult
import com.chronoscroll.app.domain.model.TimerEvent
import com.chronoscroll.app.domain.model.TimerType
import com.chronoscroll.app.domain.model.WidgetBgSource
import com.chronoscroll.app.domain.model.WidgetBoardSource
import com.chronoscroll.app.domain.model.WidgetConfig
import com.chronoscroll.app.domain.model.WidgetCornerStyle
import com.chronoscroll.app.domain.model.WidgetPresetType
import com.chronoscroll.app.domain.model.WidgetSizeType
import com.chronoscroll.app.domain.model.WidgetTapAction
import com.chronoscroll.app.domain.model.WidgetTextAlign
import com.chronoscroll.app.domain.model.WidgetTextColorMode
import com.chronoscroll.app.domain.model.WidgetUnitMode
import com.chronoscroll.app.ui.background.ContrastUtils
import com.chronoscroll.app.ui.background.CuratedSwatchGrid
import com.chronoscroll.app.ui.background.HsvColorWheelAndHexPicker
import com.chronoscroll.app.ui.background.PhotoCropDialog
import com.chronoscroll.app.ui.components.ChronoRulerProgressBar
import com.chronoscroll.app.ui.components.DateFormatters
import com.chronoscroll.app.ui.components.SectionLabel
import com.chronoscroll.app.ui.components.StationeryCard
import com.chronoscroll.app.ui.components.StationeryFilterChip
import com.chronoscroll.app.ui.theme.ChronoTheme
import com.chronoscroll.app.ui.theme.TabularNumericFeature
import com.chronoscroll.app.widget.glance.WidgetDataLoader
import com.chronoscroll.app.widget.renderer.WidgetBitmapRenderer
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

private enum class PreviewBackdrop(val label: String) {
    LIGHT("浅色"),
    DARK("深色"),
    GRID("网格")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WidgetConfigScreen(
    viewModel: WidgetConfigViewModel,
    onCancel: () -> Unit,
    onSaved: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val config = state.config

    var selectedTab by remember { mutableIntStateOf(0) }
    var previewBackdrop by remember { mutableStateOf(PreviewBackdrop.GRID) }
    var showSaveTemplateDialog by remember { mutableStateOf(false) }
    var showSolidHsv by remember { mutableStateOf(false) }
    var showTextHsv by remember { mutableStateOf(false) }

    val photoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.importCustomPhoto(uri)
    }

    val calculator = remember { LongTermTimeCalculator() }
    val today = remember { LocalDate.now() }
    val nowInstant = remember { Instant.now() }
    val zoneId = remember { ZoneId.systemDefault() }

    val selectedTimer = state.timers.firstOrNull { it.id == config.timerId }
        ?: state.timers.firstOrNull { it.isPinned }
        ?: state.timers.firstOrNull()

    val previewBoardTimers = remember(state.timers, config.boardSource, config.boardCategoryId, config.boardSelectedTimerIds) {
        when (config.boardSource) {
            WidgetBoardSource.ALL_PINNED -> {
                val pinned = state.timers.filter { it.isPinned }
                (if (pinned.isNotEmpty()) pinned else state.timers).take(4)
            }
            WidgetBoardSource.BY_CATEGORY -> {
                state.timers.filter { it.categoryId == config.boardCategoryId }.take(4)
            }
            WidgetBoardSource.MANUAL_SELECTION -> {
                val map = state.timers.associateBy { it.id }
                config.boardSelectedTimerIds.mapNotNull { map[it] }.take(4)
            }
        }
    }

    val sizeLabel = when (config.sizeType) {
        WidgetSizeType.STRIP_2X1 -> "极简长条 2×1"
        WidgetSizeType.FOCUS_2X2 -> "单事件聚焦 2×2"
        WidgetSizeType.RULER_4X1 -> "时间标尺 4×1"
        WidgetSizeType.BOARD_4X2 -> "多事件看板 4×2"
    }

    val previewAspectRatio = remember(context, config.appWidgetId, config.sizeType) {
        WidgetBitmapRenderer.resolveWidgetAspectRatio(context, config.appWidgetId, config.sizeType)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.Outlined.Close, contentDescription = "取消")
                    }
                },
                title = { Text("配置桌面小组件", style = MaterialTheme.typography.titleMedium) },
                actions = {
                    TextButton(onClick = { viewModel.resetToCurrentPreset() }) {
                        Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(" 重置")
                    }
                    Button(
                        onClick = { viewModel.saveAndRender(context, onSaved) },
                        enabled = !state.isSaving,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChronoTheme.colors.accent,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.padding(end = 10.dp)
                    ) {
                        Text(if (state.isSaving) "保存中" else "保存")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Live Preview Header: separate top control bar & centered preview area (ZERO overlap!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        when (previewBackdrop) {
                            PreviewBackdrop.LIGHT -> Color(0xFFECEAE4)
                            PreviewBackdrop.DARK -> Color(0xFF1A2230)
                            PreviewBackdrop.GRID -> Color(0xFFE5E2DC)
                        }
                    )
            ) {
                if (previewBackdrop == PreviewBackdrop.GRID) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val step = 20.dp.toPx()
                        val lineColor = Color(0xFFCCC7BC)
                        var x = 0f
                        while (x < size.width) {
                            drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                            x += step
                        }
                        var y = 0f
                        while (y < size.height) {
                            drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                            y += step
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "实时预览 · $sizeLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (previewBackdrop == PreviewBackdrop.DARK) {
                                Color.White.copy(alpha = 0.72f)
                            } else {
                                Color(0xFF3E4756)
                            }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            PreviewBackdrop.entries.forEach { mode ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (previewBackdrop == mode) ChronoTheme.colors.accent else Color.Black.copy(alpha = 0.28f),
                                    onClick = { previewBackdrop = mode }
                                ) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    val effectiveBgTimer = if (config.sizeType == WidgetSizeType.BOARD_4X2) {
                        previewBoardTimers.firstOrNull()
                    } else {
                        selectedTimer
                    }
                    val textArgb = WidgetBitmapRenderer.resolveWidgetTextColorArgb(
                        context = context,
                        config = config,
                        resolvedTimerBg = effectiveBgTimer?.background,
                        globalPrefs = state.globalPrefs
                    )

                    val singlePair = selectedTimer?.let { t ->
                        t to calculator.calculate(t, today, nowInstant, zoneId)
                    }
                    val boardPairs = previewBoardTimers.map { t ->
                        t to calculator.calculate(t, today, nowInstant, zoneId)
                    }

                    WidgetLivePreviewCard(
                        config = config,
                        previewAspectRatio = previewAspectRatio,
                        singleItem = singlePair,
                        boardItems = boardPairs,
                        textColor = Color(textArgb),
                        globalPrefs = state.globalPrefs,
                        timerBg = effectiveBgTimer?.background
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                }
            }

            // Two-tier tabs: 快捷预设 / 高级自定义
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = ChronoTheme.colors.paperSurface
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("预设与数据") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("高级自定义") }
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (selectedTab == 0) {
                    // Data Source Selection
                    SectionLabel(
                        if (config.sizeType == WidgetSizeType.BOARD_4X2) "看板数据源" else "绑定计时事件"
                    )
                    if (config.sizeType == WidgetSizeType.BOARD_4X2) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WidgetBoardSource.entries.forEach { src ->
                                StationeryFilterChip(
                                    label = src.displayName,
                                    selected = config.boardSource == src,
                                    onClick = { viewModel.updateConfig { it.copy(boardSource = src) } }
                                )
                            }
                        }
                        if (config.boardSource == WidgetBoardSource.ALL_PINNED) {
                            val pinnedCount = state.timers.count { it.isPinned }
                            Text(
                                text = if (pinnedCount > 0) "当前已置顶 $pinnedCount 条，看板将最多展示 4 条" else "当前暂无置顶，将自动展示前 4 条事件",
                                style = MaterialTheme.typography.bodySmall,
                                color = ChronoTheme.colors.mutedText
                            )
                        } else if (config.boardSource == WidgetBoardSource.BY_CATEGORY) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                state.categories.forEach { cat ->
                                    StationeryFilterChip(
                                        label = cat.name,
                                        selected = config.boardCategoryId == cat.id,
                                        onClick = { viewModel.updateConfig { it.copy(boardCategoryId = cat.id) } }
                                    )
                                }
                            }
                        } else if (config.boardSource == WidgetBoardSource.MANUAL_SELECTION) {
                            val activeIdSet = state.timers.map { it.id }.toSet()
                            val validSelectedIds = config.boardSelectedTimerIds.filter { it in activeIdSet }.distinct()
                            Text(
                                text = "已勾选 ${validSelectedIds.size} / 4 条（点击下方标签增删）",
                                style = MaterialTheme.typography.bodySmall,
                                color = ChronoTheme.colors.mutedText
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                state.timers.forEach { timer ->
                                    val chosen = timer.id in validSelectedIds
                                    StationeryFilterChip(
                                        label = timer.title,
                                        selected = chosen,
                                        onClick = {
                                            viewModel.updateConfig { cfg ->
                                                val list = cfg.boardSelectedTimerIds
                                                    .filter { it in activeIdSet }
                                                    .distinct()
                                                    .toMutableList()
                                                if (chosen) list.remove(timer.id)
                                                else if (list.size < 4) list.add(timer.id)
                                                cfg.copy(boardSelectedTimerIds = list)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.timers.forEach { timer ->
                                StationeryFilterChip(
                                    label = timer.title,
                                    selected = config.timerId == timer.id,
                                    onClick = { viewModel.updateConfig { it.copy(timerId = timer.id) } }
                                )
                            }
                        }
                    }

                    // 4 One-Tap Presets
                    SectionLabel("一键预设风格")
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        WidgetPresetType.entries.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { preset ->
                                    val selected = config.preset == preset
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primary else ChronoTheme.colors.paperSurface,
                                        border = BorderStroke(
                                            if (selected) 1.5.dp else 1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else ChronoTheme.colors.hairline
                                        ),
                                        onClick = { viewModel.applyPreset(preset) }
                                    ) {
                                        Text(
                                            text = preset.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Saved Custom Templates
                    if (state.templates.isNotEmpty()) {
                        SectionLabel("我的自定义模板")
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.templates.forEach { tpl ->
                                StationeryFilterChip(
                                    label = tpl.name,
                                    selected = false,
                                    onClick = { viewModel.applyTemplate(tpl) }
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { showSaveTemplateDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(" 将当前样式存为我的模板")
                    }
                } else {
                    // Section 1: 背景与边界
                    StationeryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SectionLabel("背景与边界")
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                WidgetBgSource.entries.forEach { src ->
                                    StationeryFilterChip(
                                        label = src.displayName,
                                        selected = config.bgSource == src,
                                        onClick = {
                                            viewModel.updateConfig { cfg ->
                                                cfg.copy(
                                                    bgSource = src,
                                                    bgOpacity = if (cfg.bgOpacity < 0.05f) 1.0f else cfg.bgOpacity
                                                )
                                            }
                                        }
                                    )
                                }
                            }

                            if (config.bgSource == WidgetBgSource.SOLID_COLOR) {
                                CuratedSwatchGrid(
                                    selectedArgb = config.bgSolidColorArgb,
                                    onSelect = { color ->
                                        viewModel.updateConfig { cfg ->
                                            cfg.copy(
                                                bgSolidColorArgb = color,
                                                bgOpacity = if (cfg.bgOpacity < 0.05f) 1.0f else cfg.bgOpacity
                                            )
                                        }
                                    }
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "自定义色盘 / HEX (${ContrastUtils.formatHexColor(config.bgSolidColorArgb)})",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    TextButton(onClick = { showSolidHsv = !showSolidHsv }) {
                                        Text(if (showSolidHsv) "收起" else "展开")
                                    }
                                }
                                if (showSolidHsv) {
                                    HsvColorWheelAndHexPicker(
                                        colorArgb = config.bgSolidColorArgb,
                                        onColorChange = { color ->
                                            viewModel.updateConfig { cfg ->
                                                cfg.copy(
                                                    bgSolidColorArgb = color,
                                                    bgOpacity = if (cfg.bgOpacity < 0.05f) 1.0f else cfg.bgOpacity
                                                )
                                            }
                                        }
                                    )
                                }
                            }

                            if (config.bgSource == WidgetBgSource.CUSTOM_PHOTO) {
                                Button(
                                    onClick = {
                                        photoLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text(" 选择小组件照片")
                                }
                                state.errorMessage?.let { msg ->
                                    Text(
                                        text = msg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ChronoTheme.colors.accent
                                    )
                                }
                                val hasValidPhoto = !config.bgPhotoPath.isNullOrBlank() && File(config.bgPhotoPath).exists()
                                if (hasValidPhoto) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "已导入裁剪照片",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ChronoTheme.colors.mutedText
                                        )
                                        TextButton(onClick = { viewModel.startRecropCurrentPhoto() }) {
                                            Text("重新裁剪取景", color = ChronoTheme.colors.accent)
                                        }
                                    }
                                } else {
                                    Text(
                                        text = "尚未选择照片，请点击上方按钮导入",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ChronoTheme.colors.mutedText
                                    )
                                }
                                SimpleSlider("照片暗色遮罩", "${(config.bgScrimOpacity * 100).roundToInt()}%", config.bgScrimOpacity, 0f..0.85f) { v ->
                                    viewModel.updateConfig { it.copy(bgScrimOpacity = v) }
                                }
                                SimpleSlider("照片模糊半径", "${config.bgBlurRadius.roundToInt()} dp", config.bgBlurRadius, 0f..24f) { v ->
                                    viewModel.updateConfig { it.copy(bgBlurRadius = v) }
                                }
                            }

                            SimpleSlider("背景不透明度", "${(config.bgOpacity * 100).roundToInt()}%", config.bgOpacity, 0f..1f) { v ->
                                viewModel.updateConfig { it.copy(bgOpacity = v) }
                            }

                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                WidgetCornerStyle.entries.forEach { style ->
                                    StationeryFilterChip(
                                        label = style.displayName,
                                        selected = config.cornerStyle == style,
                                        onClick = { viewModel.updateConfig { it.copy(cornerStyle = style) } }
                                    )
                                }
                            }

                            SwitchRow("显示 1.dp 细边框", config.showBorder) { v ->
                                viewModel.updateConfig { it.copy(showBorder = v) }
                            }
                        }
                    }

                    // Section 2: 文字与排版
                    StationeryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SectionLabel("文字与排版")
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                WidgetTextAlign.entries.forEach { align ->
                                    StationeryFilterChip(
                                        label = align.displayName,
                                        selected = config.textAlign == align,
                                        onClick = { viewModel.updateConfig { it.copy(textAlign = align) } }
                                    )
                                }
                            }
                            SimpleSlider("字体缩放", "${(config.fontScale * 100).roundToInt()}%", config.fontScale, 0.8f..1.3f) { v ->
                                viewModel.updateConfig { it.copy(fontScale = v) }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                WidgetTextColorMode.entries.forEach { mode ->
                                    StationeryFilterChip(
                                        label = mode.displayName,
                                        selected = config.textColorMode == mode,
                                        onClick = { viewModel.updateConfig { it.copy(textColorMode = mode) } }
                                    )
                                }
                            }
                            if (config.textColorMode == WidgetTextColorMode.CUSTOM) {
                                CuratedSwatchGrid(
                                    selectedArgb = config.customTextColorArgb,
                                    onSelect = { color ->
                                        viewModel.updateConfig { it.copy(customTextColorArgb = color) }
                                    }
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "文字 HEX (${ContrastUtils.formatHexColor(config.customTextColorArgb)})",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    TextButton(onClick = { showTextHsv = !showTextHsv }) {
                                        Text(if (showTextHsv) "收起" else "展开")
                                    }
                                }
                                if (showTextHsv) {
                                    HsvColorWheelAndHexPicker(
                                        colorArgb = config.customTextColorArgb,
                                        onColorChange = { color ->
                                            viewModel.updateConfig { it.copy(customTextColorArgb = color) }
                                        }
                                    )
                                }
                            }
                            SwitchRow("文字防背景干扰阴影", config.enableDropShadow) { v ->
                                viewModel.updateConfig { it.copy(enableDropShadow = v) }
                            }
                        }
                    }

                    // Section 3: 信息显示与交互
                    StationeryCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SectionLabel("信息显示与交互")
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                WidgetUnitMode.entries.forEach { mode ->
                                    StationeryFilterChip(
                                        label = mode.displayName,
                                        selected = config.unitMode == mode,
                                        onClick = { viewModel.updateConfig { it.copy(unitMode = mode) } }
                                    )
                                }
                            }
                            SwitchRow("显示目标日期", config.showTargetDate) { v ->
                                viewModel.updateConfig { it.copy(showTargetDate = v) }
                            }
                            SwitchRow("显示分类标签", config.showCategoryTag) { v ->
                                viewModel.updateConfig { it.copy(showCategoryTag = v) }
                            }
                            SwitchRow("显示迷你进度标尺", config.showMiniProgressBar) { v ->
                                viewModel.updateConfig { it.copy(showMiniProgressBar = v) }
                            }
                            HorizontalDivider(thickness = 1.dp, color = ChronoTheme.colors.hairline)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                WidgetTapAction.entries.forEach { action ->
                                    StationeryFilterChip(
                                        label = "点击：${action.displayName}",
                                        selected = config.tapAction == action,
                                        onClick = { viewModel.updateConfig { it.copy(tapAction = action) } }
                                    )
                                }
                            }
                        }
                    }

                    // Section 4: 安全兜底与复用
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.resetToCurrentPreset() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("重置为当前预设")
                        }
                        Button(
                            onClick = { showSaveTemplateDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("存为我的模板")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showSaveTemplateDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveTemplateDialog = false },
            containerColor = ChronoTheme.colors.paperSurface,
            title = { Text("保存为自定义模板") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 16) name = it },
                    singleLine = true,
                    label = { Text("模板名称") },
                    placeholder = { Text("例如：极简磨砂标尺") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            dismissButton = {
                TextButton(onClick = { showSaveTemplateDialog = false }) { Text("取消") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveAsTemplate(name)
                        showSaveTemplateDialog = false
                    },
                    enabled = name.trim().isNotEmpty(),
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

    state.pendingCrop?.let { staged ->
        PhotoCropDialog(
            stagedImage = staged,
            frameAspectRatio = previewAspectRatio,
            frameLabel = "$sizeLabel 适应框",
            onCancel = { viewModel.cancelCrop() },
            onConfirmCrop = { rect -> viewModel.confirmCrop(rect) }
        )
    }
}

@Composable
private fun WidgetLivePreviewCard(
    config: WidgetConfig,
    previewAspectRatio: Float,
    singleItem: Pair<TimerEvent, TimeCalculationResult>?,
    boardItems: List<Pair<TimerEvent, TimeCalculationResult>>,
    textColor: Color,
    globalPrefs: com.chronoscroll.app.data.datastore.UserPreferences,
    timerBg: com.chronoscroll.app.domain.model.TimerBackgroundConfig?
) {
    val safeAspect = previewAspectRatio.coerceIn(0.45f, 4.2f)
    val maxPreviewW = 308f
    val maxPreviewH = 156f
    val (calcW, calcH) = if (maxPreviewW / maxPreviewH > safeAspect) {
        val h = maxPreviewH
        (h * safeAspect) to h
    } else {
        val w = maxPreviewW
        w to (w / safeAspect)
    }
    val widthDp = calcW.coerceAtLeast(110f).dp
    val heightDp = calcH.coerceAtLeast(68f).dp

    val previewContext = LocalContext.current
    val shape = RoundedCornerShape(config.cornerStyle.radiusDp.dp)
    val resolvedSolidLong = WidgetBitmapRenderer.resolveEffectiveSolidColorArgb(
        context = previewContext,
        config = config,
        resolvedTimerBg = timerBg,
        globalPrefs = globalPrefs
    )
    val solidBgColor = Color(resolvedSolidLong).copy(alpha = config.bgOpacity.coerceIn(0f, 1f))
    val effectiveBlur = when (config.bgSource) {
        WidgetBgSource.CUSTOM_PHOTO -> config.bgBlurRadius
        WidgetBgSource.FOLLOW_EVENT -> timerBg?.blurRadius ?: globalPrefs.globalBgBlurRadius
        else -> 0f
    }
    val effectiveScrim = when (config.bgSource) {
        WidgetBgSource.CUSTOM_PHOTO -> config.bgScrimOpacity
        WidgetBgSource.FOLLOW_EVENT -> when {
            timerBg?.mode == BackgroundMode.PHOTO -> timerBg.scrimOpacity
            else -> globalPrefs.globalBgScrimOpacity
        }
        else -> 0f
    }

    val photoPath = when (config.bgSource) {
        WidgetBgSource.CUSTOM_PHOTO -> config.bgPhotoPath
        WidgetBgSource.FOLLOW_EVENT -> when {
            timerBg?.mode == BackgroundMode.PHOTO -> timerBg.photoPath
            (timerBg == null || timerBg.mode == BackgroundMode.FOLLOW_GLOBAL) && globalPrefs.globalBgMode == GlobalBackgroundMode.PHOTO -> globalPrefs.globalBgImagePath
            else -> null
        }
        else -> null
    }?.takeIf { File(it).exists() }

    val shadow = if (config.enableDropShadow) Shadow(color = Color.Black.copy(alpha = 0.55f), blurRadius = 6f) else null
    val alignment = when (config.textAlign) {
        WidgetTextAlign.START -> TextAlign.Start
        WidgetTextAlign.CENTER -> TextAlign.Center
        WidgetTextAlign.END -> TextAlign.End
    }
    val horizontalAlign = when (config.textAlign) {
        WidgetTextAlign.START -> Alignment.Start
        WidgetTextAlign.CENTER -> Alignment.CenterHorizontally
        WidgetTextAlign.END -> Alignment.End
    }

    Surface(
        modifier = Modifier
            .size(widthDp, heightDp)
            .clip(shape),
        shape = shape,
        color = if (photoPath != null) Color.Transparent else solidBgColor,
        border = if (config.showBorder) BorderStroke(1.dp, textColor.copy(alpha = 0.25f)) else null
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (photoPath != null && config.bgOpacity > 0.01f) {
                AsyncImage(
                    model = File(photoPath),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = config.bgOpacity,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (effectiveBlur > 0.5f) Modifier.blur(effectiveBlur.dp) else Modifier)
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = effectiveScrim * config.bgOpacity))
                )
            }

            if (config.sizeType == WidgetSizeType.BOARD_4X2) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = if (boardItems.isEmpty()) Arrangement.Center else Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
                ) {
                    if (boardItems.isEmpty()) {
                        Text(
                            text = "暂无匹配事件",
                            style = MaterialTheme.typography.bodySmall.copy(shadow = shadow),
                            color = textColor.copy(alpha = 0.7f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        boardItems.forEach { (timer, calc) ->
                            val value = WidgetDataLoader.formatWidgetDisplayValue(timer, calc, config.unitMode)
                            val valueLabel = if (calc.prefixLabel.isNotEmpty()) "${calc.prefixLabel} $value" else value
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = timer.title,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = (12f * config.fontScale).sp,
                                        shadow = shadow
                                    ),
                                    color = textColor,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = valueLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = (12f * config.fontScale).sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = TabularNumericFeature,
                                        shadow = shadow
                                    ),
                                    color = if (calc.effectiveType == TimerType.COUNTDOWN && !calc.isEnded) ChronoTheme.colors.accent else textColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            } else {
                val title = singleItem?.first?.title ?: "时间卷轴示例"
                val calc = singleItem?.second
                val rawValue = if (singleItem != null && calc != null) {
                    WidgetDataLoader.formatWidgetDisplayValue(singleItem.first, calc, config.unitMode)
                } else {
                    if (config.unitMode == WidgetUnitMode.PERCENTAGE) "42.6%" else "42 天"
                }
                val displayValue = if (singleItem != null && calc != null) {
                    if (calc.prefixLabel.isNotEmpty()) "${calc.prefixLabel} $rawValue" else rawValue
                } else {
                    if (config.unitMode == WidgetUnitMode.PERCENTAGE) "42.6%" else "还剩 42 天"
                }
                val progress = ((calc?.progressPercent ?: 42.6) / 100.0).toFloat()
                val accentValueColor = if (calc == null || (calc.effectiveType == TimerType.COUNTDOWN && !calc.isEnded)) {
                    ChronoTheme.colors.accent
                } else {
                    textColor
                }

                when (config.sizeType) {
                    WidgetSizeType.STRIP_2X1 -> {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = (14f * config.fontScale).sp,
                                        shadow = shadow
                                    ),
                                    color = textColor,
                                    maxLines = 1
                                )
                                if (config.showTargetDate && singleItem != null) {
                                    Text(
                                        text = DateFormatters.formatShortDate(singleItem.first.targetDate),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = (10f * config.fontScale).sp,
                                            shadow = shadow
                                        ),
                                        color = textColor.copy(alpha = 0.65f),
                                        maxLines = 1
                                    )
                                }
                            }
                            Text(
                                text = rawValue,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = (18f * config.fontScale).sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = TabularNumericFeature,
                                    shadow = shadow
                                ),
                                color = accentValueColor,
                                maxLines = 1
                            )
                        }
                    }
                    WidgetSizeType.FOCUS_2X2 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = horizontalAlign
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = (14f * config.fontScale).sp,
                                    shadow = shadow,
                                    textAlign = alignment
                                ),
                                color = textColor,
                                maxLines = 1,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            if (calc != null && calc.prefixLabel.isNotEmpty()) {
                                Text(
                                    text = calc.prefixLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = (11f * config.fontScale).sp,
                                        shadow = shadow,
                                        textAlign = alignment
                                    ),
                                    color = textColor.copy(alpha = 0.68f),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Text(
                                text = rawValue,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontSize = (24f * config.fontScale).sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = TabularNumericFeature,
                                    shadow = shadow,
                                    textAlign = alignment
                                ),
                                color = accentValueColor,
                                maxLines = 1,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (config.showTargetDate && singleItem != null) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = DateFormatters.formatShortDate(singleItem.first.targetDate),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = (10f * config.fontScale).sp,
                                        shadow = shadow,
                                        textAlign = alignment
                                    ),
                                    color = textColor.copy(alpha = 0.65f),
                                    maxLines = 1,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                    else -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontSize = (14f * config.fontScale).sp,
                                            shadow = shadow
                                        ),
                                        color = textColor,
                                        maxLines = 1
                                    )
                                    if (config.showTargetDate && singleItem != null) {
                                        Text(
                                            text = "${DateFormatters.formatShortDate(singleItem.first.targetDate)}${calc?.progressFormatted?.let { " · $it" } ?: ""}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = (10f * config.fontScale).sp,
                                                shadow = shadow
                                            ),
                                            color = textColor.copy(alpha = 0.65f),
                                            maxLines = 1
                                        )
                                    }
                                }
                                Text(
                                    text = displayValue,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = (16f * config.fontScale).sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = TabularNumericFeature,
                                        shadow = shadow
                                    ),
                                    color = accentValueColor,
                                    maxLines = 1
                                )
                            }
                            if (config.showMiniProgressBar) {
                                Spacer(modifier = Modifier.height(6.dp))
                                ChronoRulerProgressBar(progress = progress, height = 16.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SimpleSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(valueText, style = MaterialTheme.typography.labelLarge, color = ChronoTheme.colors.accent)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = ChronoTheme.colors.accent,
                activeTrackColor = ChronoTheme.colors.accent
            )
        )
    }
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = ChronoTheme.colors.accent,
                checkedThumbColor = Color.White
            )
        )
    }
}
