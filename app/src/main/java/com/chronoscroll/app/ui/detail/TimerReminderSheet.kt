package com.chronoscroll.app.ui.detail

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.chronoscroll.app.data.notification.ChronoNotificationManager
import com.chronoscroll.app.data.scheduler.MidnightRolloverScheduler
import com.chronoscroll.app.domain.model.ReminderConfig
import com.chronoscroll.app.ui.components.StationeryFilterChip
import com.chronoscroll.app.ui.theme.ChronoTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TimerReminderSheet(
    initialConfig: ReminderConfig,
    onDismiss: () -> Unit,
    onSave: (ReminderConfig) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember(initialConfig) { mutableStateOf(initialConfig) }
    var hasNotifPerm by remember { mutableStateOf(ChronoNotificationManager.hasNotificationPermission(context)) }
    var hasExactAlarm by remember { mutableStateOf(MidnightRolloverScheduler.canScheduleExactAlarms(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifPerm = ChronoNotificationManager.hasNotificationPermission(context)
                hasExactAlarm = MidnightRolloverScheduler.canScheduleExactAlarms(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
    }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("提醒设置", style = MaterialTheme.typography.titleLarge)
                Button(
                    onClick = { onSave(draft) },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ChronoTheme.colors.accent,
                        contentColor = Color.White
                    )
                ) {
                    Text("保存")
                }
            }

            if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                OutlinedButton(
                    onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("授权系统通知权限（Android 13+）")
                }
            }

            if (!hasExactAlarm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("开启午夜精准闹钟权限（提升刷新准时性）")
                }
            }

            HorizontalDivider(thickness = 1.dp, color = ChronoTheme.colors.hairline)

            ReminderSwitchRow("当天提醒", "在目标日期当天发送提醒通知", draft.notifyOnDay) {
                draft = draft.copy(notifyOnDay = it)
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("提前阶段提醒（倒计时）", style = MaterialTheme.typography.bodyLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 3, 7, 30).forEach { days ->
                        val selected = days in draft.advanceNotifyDays
                        StationeryFilterChip(
                            label = "提前 $days 天",
                            selected = selected,
                            onClick = {
                                val next = draft.advanceNotifyDays.toMutableList()
                                if (selected) next.remove(days) else next.add(days)
                                draft = draft.copy(advanceNotifyDays = next.sorted())
                            }
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = ChronoTheme.colors.hairline)

            ReminderSwitchRow("整百天里程碑提醒", "正计时满 100、200、300 天时提醒", draft.notifyHundredDayMilestone) {
                draft = draft.copy(notifyHundredDayMilestone = it)
            }

            ReminderSwitchRow("整周年纪念提醒", "正计时满整周年时发送纪念通知", draft.notifyAnniversary) {
                draft = draft.copy(notifyAnniversary = it)
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun ReminderSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = ChronoTheme.colors.mutedText)
        }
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
