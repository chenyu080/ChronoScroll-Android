package com.chronoscroll.app.ui.background

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chronoscroll.app.domain.model.GlobalBackgroundMode
import com.chronoscroll.app.ui.components.SectionLabel
import com.chronoscroll.app.ui.components.StationeryCard
import com.chronoscroll.app.ui.components.StationeryFilterChip
import com.chronoscroll.app.ui.theme.ChronoCardShape
import com.chronoscroll.app.ui.theme.ChronoTheme
import com.chronoscroll.app.ui.theme.DarkInkSurface
import com.chronoscroll.app.ui.theme.TabularNumericFeature
import com.chronoscroll.app.ui.theme.WarmOffWhite
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalBackgroundScreen(
    viewModel: GlobalBackgroundViewModel,
    onBack: () -> Unit
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val isImporting by viewModel.isImportingPhoto.collectAsStateWithLifecycle()
    val importError by viewModel.importError.collectAsStateWithLifecycle()
    val pendingCrop by viewModel.pendingCrop.collectAsStateWithLifecycle()
    val isDark = ChronoTheme.colors.isDark
    val config = LocalConfiguration.current
    val screenAspect = remember(config.screenWidthDp, config.screenHeightDp) {
        (config.screenWidthDp.toFloat() / config.screenHeightDp.toFloat().coerceAtLeast(1f))
            .coerceIn(0.42f, 0.75f)
    }

    var showCustomHsv by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.stageGlobalPhoto(uri)
        }
    }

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
                title = { Text("全局背景外观", style = MaterialTheme.typography.titleLarge) },
                actions = {
                    TextButton(onClick = { viewModel.resetToDefaultPaper() }) {
                        Icon(
                            imageVector = Icons.Outlined.RestartAlt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(" 恢复默认")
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
            // Real-time 3-tier layering preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .clip(ChronoCardShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                GlobalBackgroundCanvas(
                    preferences = prefs,
                    isDarkTheme = isDark,
                    modifier = Modifier.fillMaxSize()
                )

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    // Middle layer card (inherits global)
                    val photoActive = hasActiveGlobalPhoto(prefs)
                    val middleColor = if (photoActive) {
                        (if (isDark) DarkInkSurface else WarmOffWhite).copy(alpha = prefs.homeCardOpacity)
                    } else {
                        ChronoTheme.colors.paperSurface
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(106.dp),
                        shape = ChronoCardShape,
                        color = middleColor,
                        border = BorderStroke(1.dp, ChronoTheme.colors.hairline)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "跟随全局卡片",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChronoTheme.colors.mutedText
                            )
                            Text(
                                text = "还剩 18 天",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFeatureSettings = TabularNumericFeature,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = ChronoTheme.colors.accent
                            )
                        }
                    }

                    // Top layer card (independent 100% opaque override)
                    if (prefs.showPerTimerBgOnHome) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(106.dp),
                            shape = ChronoCardShape,
                            color = Color(0xFF152033L),
                            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.55f)),
                            shadowElevation = 2.dp
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "独立背景卡片",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                                Text(
                                    text = "第 100 天",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFeatureSettings = TabularNumericFeature,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // Mode selector
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StationeryFilterChip(
                    label = "纯色背景",
                    selected = prefs.globalBgMode == GlobalBackgroundMode.SOLID_COLOR,
                    onClick = { viewModel.setSolidColor(prefs.globalBgColorArgb) }
                )
                StationeryFilterChip(
                    label = "相册照片",
                    selected = prefs.globalBgMode == GlobalBackgroundMode.PHOTO,
                    onClick = { viewModel.switchToPhotoMode() }
                )
            }

            if (prefs.globalBgMode == GlobalBackgroundMode.SOLID_COLOR) {
                StationeryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SectionLabel("极简纸感预设色板")
                        CuratedSwatchGrid(
                            selectedArgb = prefs.globalBgColorArgb,
                            onSelect = { viewModel.setSolidColor(it) }
                        )

                        HorizontalDivider(thickness = 1.dp, color = ChronoTheme.colors.hairline)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "自定义色盘 / HEX (${ContrastUtils.formatHexColor(prefs.globalBgColorArgb)})",
                                style = MaterialTheme.typography.labelLarge
                            )
                            TextButton(onClick = { showCustomHsv = !showCustomHsv }) {
                                Text(if (showCustomHsv) "收起" else "展开")
                                Icon(
                                    imageVector = if (showCustomHsv) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        AnimatedVisibility(visible = showCustomHsv) {
                            HsvColorWheelAndHexPicker(
                                colorArgb = prefs.globalBgColorArgb,
                                onColorChange = { viewModel.setSolidColor(it) }
                            )
                        }
                    }
                }
            } else {
                StationeryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Button(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isImporting,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ChronoTheme.colors.accent,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(if (isImporting) " 正在压缩并导入本地……" else " 从相册选择背景照片")
                        }

                        importError?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = ChronoTheme.colors.accent
                            )
                        }

                        if (!prefs.globalBgImagePath.isNullOrBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "已导入本地裁剪照片",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ChronoTheme.colors.mutedText
                                )
                                TextButton(onClick = { viewModel.startRecropCurrentPhoto() }) {
                                    Text("重新裁剪取景", color = ChronoTheme.colors.accent)
                                }
                            }
                        }

                        LabeledSliderRow(
                            label = "暗度 / 柔白遮罩",
                            valueText = "${(prefs.globalBgScrimOpacity * 100).roundToInt()}%",
                            value = prefs.globalBgScrimOpacity,
                            valueRange = 0f..0.85f,
                            onValueChange = { viewModel.updatePhotoScrim(it) }
                        )

                        LabeledSliderRow(
                            label = "背景模糊强度",
                            valueText = "${prefs.globalBgBlurRadius.roundToInt()} dp",
                            value = prefs.globalBgBlurRadius,
                            valueRange = 0f..24f,
                            onValueChange = { viewModel.updatePhotoBlur(it) }
                        )

                        HorizontalDivider(thickness = 1.dp, color = ChronoTheme.colors.hairline)

                        LabeledSliderRow(
                            label = "首页卡片透明度",
                            valueText = "${(prefs.homeCardOpacity * 100).roundToInt()}%",
                            value = prefs.homeCardOpacity,
                            valueRange = 0.50f..0.95f,
                            onValueChange = { viewModel.updateHomeCardOpacity(it) }
                        )
                        Text(
                            text = "当全局背景为照片时，跟随全局的首页卡片将以半透明纸感呈现（浅色默认 78%），独立背景卡片始终保持 100% 不透明。",
                            style = MaterialTheme.typography.bodySmall,
                            color = ChronoTheme.colors.mutedText
                        )
                    }
                }
            }

            // Anti-clutter fallback switch
            StationeryCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("首页显示单条独立背景", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "关闭后首页列表将保持 100% 统一视觉；单条自定义背景仍在详情页与桌面小组件内生效。",
                            style = MaterialTheme.typography.bodySmall,
                            color = ChronoTheme.colors.mutedText
                        )
                    }
                    Switch(
                        checked = prefs.showPerTimerBgOnHome,
                        onCheckedChange = { viewModel.setShowPerTimerBgOnHome(it) },
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = ChronoTheme.colors.accent,
                            checkedThumbColor = Color.White
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    pendingCrop?.let { staged ->
        PhotoCropDialog(
            stagedImage = staged,
            frameAspectRatio = screenAspect,
            frameLabel = "全局全屏适应框",
            onCancel = { viewModel.cancelCrop() },
            onConfirmCrop = { rect -> viewModel.confirmCrop(rect) }
        )
    }
}

@Composable
internal fun LabeledSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = TabularNumericFeature),
                color = ChronoTheme.colors.accent
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = ChronoTheme.colors.accent,
                activeTrackColor = ChronoTheme.colors.accent
            )
        )
    }
}
