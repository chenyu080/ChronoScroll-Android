package com.chronoscroll.app.ui.settings

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlin.math.roundToInt
import com.chronoscroll.app.AppContainer
import com.chronoscroll.app.data.backup.JsonBackupManager
import com.chronoscroll.app.data.datastore.UserPreferences
import com.chronoscroll.app.data.notification.ChronoNotificationManager
import com.chronoscroll.app.data.scheduler.MidnightRolloverScheduler
import com.chronoscroll.app.domain.model.Category
import com.chronoscroll.app.domain.model.GlobalBackgroundMode
import com.chronoscroll.app.domain.model.ThemeMode
import com.chronoscroll.app.ui.background.ContrastUtils
import com.chronoscroll.app.ui.components.AddCategoryDialog
import com.chronoscroll.app.ui.components.SectionLabel
import com.chronoscroll.app.ui.components.StationeryCard
import com.chronoscroll.app.ui.components.StationeryFilterChip
import com.chronoscroll.app.ui.theme.ChronoTheme
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val categories: List<Category> = emptyList()
)

class SettingsViewModel(private val container: AppContainer) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = combine(
        container.preferencesDataStore.preferencesFlow,
        container.categoryRepository.observeCategories()
    ) { prefs, cats ->
        SettingsUiState(preferences = prefs, categories = cats)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SettingsUiState()
    )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { container.preferencesDataStore.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { container.preferencesDataStore.setDynamicColorEnabled(enabled) }
    }

    fun setDefaultIncludeStartDay(include: Boolean) {
        viewModelScope.launch { container.preferencesDataStore.setDefaultIncludeStartDay(include) }
    }

    fun addCategory(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            runCatching {
                container.categoryRepository.insertCategory(
                    Category(name = trimmed, sortOrder = uiState.value.categories.size)
                )
            }
        }
    }

    fun deleteCategory(id: Long) {
        viewModelScope.launch { container.categoryRepository.deleteCategory(id) }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(container) as T
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    container: AppContainer,
    onBack: () -> Unit,
    onOpenGlobalBackground: () -> Unit,
    onOpenWidgetManagement: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs = state.preferences
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var showAddCategory by remember { mutableStateOf(false) }
    var notifOk by remember { mutableStateOf(ChronoNotificationManager.hasNotificationPermission(context)) }
    var exactOk by remember { mutableStateOf(MidnightRolloverScheduler.canScheduleExactAlarms(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notifOk = ChronoNotificationManager.hasNotificationPermission(context)
                exactOk = MidnightRolloverScheduler.canScheduleExactAlarms(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = JsonBackupManager.exportToUri(context, uri, container)
                val msg = res.fold(
                    onSuccess = { count -> "已成功导出 $count 条计时记录至 JSON 文件" },
                    onFailure = { "导出失败：${it.localizedMessage ?: "未知错误"}" }
                )
                snackbarHostState.showSnackbar(msg)
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = JsonBackupManager.importFromUri(context, uri, container)
                val msg = res.fold(
                    onSuccess = { summary ->
                        buildString {
                            append("已恢复 ${summary.addedTimers} 条计时记录")
                            if (summary.skippedTimers > 0) {
                                append("（跳过 ${summary.skippedTimers} 条已存在记录）")
                            }
                            if (summary.addedTemplates > 0) {
                                append(" · 模板 +${summary.addedTemplates}")
                            }
                        }
                    },
                    onFailure = { "导入失败：${it.localizedMessage ?: "文件格式无效"}" }
                )
                snackbarHostState.showSnackbar(msg)
            }
        }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        scope.launch {
            snackbarHostState.showSnackbar(if (granted) "已授权系统通知权限" else "未开启通知权限，将无法推送提醒")
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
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
                title = { Text("设置", style = MaterialTheme.typography.titleLarge) }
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
            // Theme & Appearance
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("外观与主题")
                StationeryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("主题模式", style = MaterialTheme.typography.bodyLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                ThemeMode.LIGHT to "浅色",
                                ThemeMode.DARK to "深色",
                                ThemeMode.SYSTEM to "跟随系统"
                            ).forEach { (mode, label) ->
                                StationeryFilterChip(
                                    label = label,
                                    selected = prefs.themeMode == mode,
                                    onClick = { viewModel.setThemeMode(mode) }
                                )
                            }
                        }

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            HorizontalDivider(thickness = 1.dp, color = ChronoTheme.colors.hairline)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Material You 动态取色", style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        "跟随系统壁纸调整界面主色（默认关闭以保持纸感三色）",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ChronoTheme.colors.mutedText
                                    )
                                }
                                Switch(
                                    checked = prefs.dynamicColorEnabled,
                                    onCheckedChange = { viewModel.setDynamicColor(it) },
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

            // Timer defaults
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("计时默认规则")
                StationeryCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("正计时默认包含起始日", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "开启后新建正计时默认将起始日记为「第 1 天」",
                                style = MaterialTheme.typography.bodySmall,
                                color = ChronoTheme.colors.mutedText
                            )
                        }
                        Switch(
                            checked = prefs.defaultIncludeStartDay,
                            onCheckedChange = { viewModel.setDefaultIncludeStartDay(it) },
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = ChronoTheme.colors.accent,
                                checkedThumbColor = Color.White
                            )
                        )
                    }
                }
            }

            // Category management
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("分类标签管理")
                StationeryCard(modifier = Modifier.fillMaxWidth()) {
                    FlowRow(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.categories.forEach { category ->
                            Surface(
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 12.dp, end = if (category.isDefault) 12.dp else 6.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = category.name,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    if (!category.isDefault) {
                                        IconButton(
                                            onClick = { viewModel.deleteCategory(category.id) },
                                            modifier = Modifier.size(18.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = "删除分类",
                                                modifier = Modifier.size(14.dp),
                                                tint = ChronoTheme.colors.mutedText
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        StationeryFilterChip(
                            label = "新增",
                            selected = false,
                            onClick = { showAddCategory = true },
                            leadingContent = {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        )
                    }
                }
            }

            // Feature modules
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("外观、小组件与提醒")
                StationeryCard(modifier = Modifier.fillMaxWidth()) {
                    val bgSummary = if (prefs.globalBgMode == GlobalBackgroundMode.PHOTO) {
                        "相册照片 · 卡片不透明度 ${(prefs.homeCardOpacity * 100f).roundToInt()}%"
                    } else {
                        "纯色 ${ContrastUtils.formatHexColor(prefs.globalBgColorArgb)}"
                    }
                    PlannedSettingRow(
                        icon = Icons.Outlined.Palette,
                        title = "全局背景外观",
                        subtitle = bgSummary,
                        onClick = onOpenGlobalBackground
                    )
                    HorizontalDivider(thickness = 1.dp, color = ChronoTheme.colors.hairline)
                    PlannedSettingRow(
                        icon = Icons.Outlined.Widgets,
                        title = "桌面小组件管理",
                        subtitle = "集中管理已添加的小组件实例与自定义模板",
                        onClick = onOpenWidgetManagement
                    )
                    HorizontalDivider(thickness = 1.dp, color = ChronoTheme.colors.hairline)
                    PlannedSettingRow(
                        icon = Icons.Outlined.NotificationsActive,
                        title = "通知与午夜刷新权限",
                        subtitle = "通知：${if (notifOk) "已授权" else "未授权"} · 精准闹钟：${if (exactOk) "已开启" else "未开启"}",
                        onClick = {
                            if (!notifOk && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else if (!exactOk && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                            data = Uri.parse("package:${context.packageName}")
                                        }
                                    )
                                }
                            } else {
                                scope.launch { snackbarHostState.showSnackbar("全部提醒与午夜刷新权限已就绪") }
                            }
                        }
                    )
                }
            }

            // Local JSON Backup & Restore
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("本地数据备份与恢复")
                StationeryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FolderZip,
                                contentDescription = null,
                                tint = ChronoTheme.colors.accent,
                                modifier = Modifier.size(20.dp)
                            )
                            Text("JSON 离线备份", style = MaterialTheme.typography.bodyLarge)
                        }
                        Text(
                            text = "包含全部计时事件、分类、里程碑、节点笔记、全局设置与小组件模板。导入时将自动跳过已存在的重复记录与同名模板。注：自定义照片文件仅保存在本地，不包含在 v1 JSON 备份中。",
                            style = MaterialTheme.typography.bodySmall,
                            color = ChronoTheme.colors.mutedText
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    exportLauncher.launch("chronoscroll_backup_${java.time.LocalDate.now()}.json")
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("导出 JSON")
                            }
                            OutlinedButton(
                                onClick = { importLauncher.launch(arrayOf("application/json", "text/*")) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("导入 JSON")
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showAddCategory) {
        AddCategoryDialog(
            onDismiss = { showAddCategory = false },
            onConfirm = { name ->
                viewModel.addCategory(name)
                showAddCategory = false
            }
        )
    }
}

@Composable
private fun PlannedSettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (onClick != null) ChronoTheme.colors.accent else ChronoTheme.colors.mutedText,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = ChronoTheme.colors.mutedText
            )
        }
        if (onClick != null) {
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = ChronoTheme.colors.mutedText
            )
        }
    }
}
