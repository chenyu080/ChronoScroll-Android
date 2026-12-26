package com.chronoscroll.app.ui.background

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chronoscroll.app.data.datastore.UserPreferences
import com.chronoscroll.app.data.storage.BackgroundImageStorage
import com.chronoscroll.app.data.storage.StagedImage
import com.chronoscroll.app.domain.model.BackgroundMode
import com.chronoscroll.app.domain.model.TimerBackgroundConfig
import com.chronoscroll.app.ui.components.StationeryFilterChip
import com.chronoscroll.app.ui.theme.ChronoCardShape
import com.chronoscroll.app.ui.theme.ChronoTheme
import com.chronoscroll.app.ui.theme.TabularNumericFeature
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Reusable ModalBottomSheet for configuring Per-Timer Background Override:
 * FOLLOW_GLOBAL / SOLID_COLOR / PHOTO with live WCAG auto-contrast preview.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimerBackgroundSheet(
    titlePreview: String,
    counterPreview: String,
    initialConfig: TimerBackgroundConfig,
    globalPrefs: UserPreferences,
    imageStorage: BackgroundImageStorage,
    onDismiss: () -> Unit,
    onApply: (TimerBackgroundConfig) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var draft by remember(initialConfig) { mutableStateOf(initialConfig) }
    var isImporting by remember { mutableStateOf(false) }
    var importError by remember { mutableStateOf<String?>(null) }
    var pendingCrop by remember { mutableStateOf<StagedImage?>(null) }
    var showHsv by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isImporting = true
                importError = null
                val staged = imageStorage.stageUriForCrop(uri)
                if (staged != null) {
                    pendingCrop = staged
                } else {
                    importError = "图片读取失败，请尝试选择其他照片"
                }
                isImporting = false
            }
        }
    }

    val isDarkTheme = ChronoTheme.colors.isDark
    val resolvedPreview = resolveEffectiveBackgroundForDetail(draft, globalPrefs, isDarkTheme)
    val previewPalette = when {
        resolvedPreview.isPhoto -> ContrastUtils.resolveSurfacePaletteForPhoto(
            photoPath = resolvedPreview.photoPath,
            scrimOpacity = resolvedPreview.scrimOpacity
        )
        else -> ContrastUtils.resolveSurfacePaletteForSolid(resolvedPreview.solidColorArgb)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ChronoTheme.colors.paperSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("单条背景外观", style = MaterialTheme.typography.titleLarge)
                Button(
                    onClick = { onApply(draft) },
                    enabled = !isImporting,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ChronoTheme.colors.accent,
                        contentColor = Color.White
                    )
                ) {
                    Text("应用")
                }
            }

            // Live card preview (100% opaque override or inherited global)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.65f),
                shape = ChronoCardShape,
                color = Color.Transparent,
                border = BorderStroke(1.5.dp, previewPalette.border)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (resolvedPreview.isPhoto && !resolvedPreview.photoPath.isNullOrBlank()) {
                        TimerCardBackgroundBackdrop(
                            background = TimerBackgroundConfig(
                                mode = BackgroundMode.PHOTO,
                                photoPath = resolvedPreview.photoPath,
                                scrimOpacity = resolvedPreview.scrimOpacity,
                                blurRadius = resolvedPreview.blurRadius
                            )
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(resolvedPreview.solidColorArgb))
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = titlePreview.ifBlank { "示例事件" },
                            style = MaterialTheme.typography.titleSmall,
                            color = previewPalette.primaryText
                        )
                        Text(
                            text = counterPreview.ifBlank { "还剩 42 天" },
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFeatureSettings = TabularNumericFeature,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = previewPalette.accent
                        )
                    }
                }
            }

            // 3 Mode Chips
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StationeryFilterChip(
                    label = "跟随全局",
                    selected = draft.mode == BackgroundMode.FOLLOW_GLOBAL,
                    onClick = { draft = draft.copy(mode = BackgroundMode.FOLLOW_GLOBAL) }
                )
                StationeryFilterChip(
                    label = "独立纯色",
                    selected = draft.mode == BackgroundMode.SOLID_COLOR,
                    onClick = {
                        draft = draft.copy(
                            mode = BackgroundMode.SOLID_COLOR,
                            solidColorArgb = draft.solidColorArgb ?: 0xFF152033L
                        )
                    }
                )
                StationeryFilterChip(
                    label = "独立照片",
                    selected = draft.mode == BackgroundMode.PHOTO,
                    onClick = { draft = draft.copy(mode = BackgroundMode.PHOTO) }
                )
            }

            when (draft.mode) {
                BackgroundMode.FOLLOW_GLOBAL -> {
                    Text(
                        text = "当前继承全局背景；若全局为照片背景，首页卡片将保持统一的半透明纸感叠层。",
                        style = MaterialTheme.typography.bodySmall,
                        color = ChronoTheme.colors.mutedText
                    )
                }
                BackgroundMode.SOLID_COLOR -> {
                    val activeColor = draft.solidColorArgb ?: 0xFF152033L
                    CuratedSwatchGrid(
                        selectedArgb = activeColor,
                        onSelect = { draft = draft.copy(solidColorArgb = it) }
                    )
                    HorizontalDivider(thickness = 1.dp, color = ChronoTheme.colors.hairline)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "自定义色盘 / HEX (${ContrastUtils.formatHexColor(activeColor)})",
                            style = MaterialTheme.typography.labelLarge
                        )
                        TextButton(onClick = { showHsv = !showHsv }) {
                            Text(if (showHsv) "收起" else "展开")
                        }
                    }
                    if (showHsv) {
                        HsvColorWheelAndHexPicker(
                            colorArgb = activeColor,
                            onColorChange = { draft = draft.copy(solidColorArgb = it) }
                        )
                    }
                }
                BackgroundMode.PHOTO -> {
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
                        Text(if (isImporting) " 正在压缩并保存本地……" else " 选择照片")
                    }

                    importError?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = ChronoTheme.colors.accent
                        )
                    }

                    if (!draft.photoPath.isNullOrBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "已导入裁剪照片，点「应用」保存",
                                style = MaterialTheme.typography.bodySmall,
                                color = ChronoTheme.colors.mutedText
                            )
                            TextButton(
                                onClick = {
                                    val staged = imageStorage.probeLocalImage(draft.photoPath)
                                    if (staged != null) pendingCrop = staged
                                }
                            ) {
                                Text("重新裁剪", color = ChronoTheme.colors.accent)
                            }
                        }
                    }

                    LabeledSliderRow(
                        label = "暗色遮罩强度",
                        valueText = "${(draft.scrimOpacity * 100).roundToInt()}%",
                        value = draft.scrimOpacity,
                        valueRange = 0f..0.85f,
                        onValueChange = { draft = draft.copy(scrimOpacity = it) }
                    )

                    LabeledSliderRow(
                        label = "背景模糊半径",
                        valueText = "${draft.blurRadius.roundToInt()} dp",
                        value = draft.blurRadius,
                        valueRange = 0f..24f,
                        onValueChange = { draft = draft.copy(blurRadius = it) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }

    pendingCrop?.let { staged ->
        PhotoCropDialog(
            stagedImage = staged,
            frameAspectRatio = 1.65f,
            frameLabel = "事件卡片适应框",
            onCancel = {
                imageStorage.discardStagedImage(staged)
                pendingCrop = null
            },
            onConfirmCrop = { rect ->
                pendingCrop = null
                scope.launch {
                    isImporting = true
                    val savedPath = imageStorage.cropAndSaveStagedImage(staged, rect)
                    if (savedPath != null) {
                        draft = draft.copy(mode = BackgroundMode.PHOTO, photoPath = savedPath)
                    } else {
                        importError = "裁剪保存失败，请重试"
                    }
                    isImporting = false
                }
            }
        )
    }
}
