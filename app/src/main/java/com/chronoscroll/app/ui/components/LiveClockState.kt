package com.chronoscroll.app.ui.components

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.chronoscroll.app.ChronoScrollApplication
import com.chronoscroll.app.data.scheduler.MidnightRolloverScheduler
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class ClockSnapshot(
    val today: LocalDate = LocalDate.now(),
    val nowInstant: Instant = Instant.now(),
    val zoneId: ZoneId = ZoneId.systemDefault()
) {
    companion object {
        fun now(): ClockSnapshot = ClockSnapshot(
            today = LocalDate.now(),
            nowInstant = Instant.now(),
            zoneId = ZoneId.systemDefault()
        )
    }
}

/**
 * Observes the device clock using:
 * 1. Lifecycle ON_RESUME refresh
 * 2. Dynamic BroadcastReceiver for ACTION_DATE_CHANGED / ACTION_TIME_CHANGED / ACTION_TIMEZONE_CHANGED
 * 3. Lightweight 15-second coroutine ticker strictly when precise H:M timers are visible
 */
@Composable
fun rememberLiveClockState(
    hasActivePreciseTimers: Boolean,
    onClockRefresh: (ClockSnapshot) -> Unit = {}
): State<ClockSnapshot> {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentCallback by rememberUpdatedState(onClockRefresh)
    val clockState = remember { mutableStateOf(ClockSnapshot.now()) }
    val lastDateRef = remember { mutableStateOf(clockState.value.today) }

    fun triggerWidgetRollover() {
        val app = context.applicationContext as? ChronoScrollApplication ?: return
        app.container.applicationScope.launch {
            runCatching { MidnightRolloverScheduler.runRolloverPipeline(app) }
        }
    }

    fun pushNow(forceWidgetSync: Boolean = false) {
        val snapshot = ClockSnapshot.now()
        val dateChanged = snapshot.today != lastDateRef.value
        lastDateRef.value = snapshot.today
        clockState.value = snapshot
        currentCallback(snapshot)
        if (dateChanged || forceWidgetSync) {
            triggerWidgetRollover()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                pushNow()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(context) {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                pushNow(forceWidgetSync = true)
            }
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    LaunchedEffect(hasActivePreciseTimers) {
        if (!hasActivePreciseTimers) return@LaunchedEffect
        while (true) {
            delay(15_000L)
            pushNow()
        }
    }

    return clockState
}
