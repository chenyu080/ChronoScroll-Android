package com.chronoscroll.app.widget.glance

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.chronoscroll.app.domain.model.TimerType
import com.chronoscroll.app.domain.model.WidgetSizeType
import com.chronoscroll.app.domain.model.WidgetTapAction
import com.chronoscroll.app.domain.model.WidgetTextAlign
import com.chronoscroll.app.ui.background.ContrastUtils
import com.chronoscroll.app.ui.components.DateFormatters
import com.chronoscroll.app.widget.renderer.WidgetBitmapRenderer

abstract class BaseChronoGlanceWidget(
    private val sizeType: WidgetSizeType
) : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val coldSnapshot = WidgetSnapshotStore.loadFreshSnapshot(context, appWidgetId, sizeType)

        provideContent {
            val prefs = currentState<Preferences>()
            val nonce = prefs[WIDGET_REFRESH_NONCE_KEY] ?: 0L
            val snapshot = WidgetSnapshotStore.getForNonce(appWidgetId, nonce) ?: coldSnapshot
            ChronoWidgetContent(
                context = context,
                snapshot = snapshot,
                sizeType = sizeType
            )
        }
    }
}

class Strip2x1GlanceWidget : BaseChronoGlanceWidget(WidgetSizeType.STRIP_2X1)
class Focus2x2GlanceWidget : BaseChronoGlanceWidget(WidgetSizeType.FOCUS_2X2)
class Ruler4x1GlanceWidget : BaseChronoGlanceWidget(WidgetSizeType.RULER_4X1)
class Board4x2GlanceWidget : BaseChronoGlanceWidget(WidgetSizeType.BOARD_4X2)

@Composable
private fun ChronoWidgetContent(
    context: Context,
    snapshot: WidgetSnapshot,
    sizeType: WidgetSizeType
) {
    val data = snapshot.data
    val bgBitmap = snapshot.bgBitmap
    val borderBitmap = snapshot.borderBitmap
    val fallbackSolidArgb = snapshot.fallbackSolidArgb
    val config = data.config
    val textColor = Color(data.textColorArgb)
    val mutedColor = textColor.copy(alpha = 0.68f)
    val accentColor = if (ContrastUtils.isDarkColor(data.textColorArgb)) {
        Color(ContrastUtils.SIGNAL_VERMILION_ARGB)
    } else {
        Color(ContrastUtils.SIGNAL_VERMILION_DARK_ARGB)
    }
    val textAlign = when (config.textAlign) {
        WidgetTextAlign.START -> TextAlign.Start
        WidgetTextAlign.CENTER -> TextAlign.Center
        WidgetTextAlign.END -> TextAlign.End
    }
    val horizontalAlign = when (config.textAlign) {
        WidgetTextAlign.START -> Alignment.Start
        WidgetTextAlign.CENTER -> Alignment.CenterHorizontally
        WidgetTextAlign.END -> Alignment.End
    }

    val primary = data.primaryItem
    val isEmptyState = (sizeType != WidgetSizeType.BOARD_4X2 && primary == null) ||
        (sizeType == WidgetSizeType.BOARD_4X2 && data.boardItems.isEmpty())
    val tapModifier = if (isEmptyState) {
        GlanceModifier.clickable(
            actionStartActivity(openWidgetConfigIntent(context, config.appWidgetId, sizeType))
        )
    } else if (sizeType != WidgetSizeType.BOARD_4X2 && primary != null) {
        when (config.tapAction) {
            WidgetTapAction.OPEN_DETAIL ->
                GlanceModifier.clickable(actionStartActivity(openTimerDetailIntent(context, primary.timer.id)))
            WidgetTapAction.CYCLE_UNIT ->
                GlanceModifier.clickable(
                    actionRunCallback<CycleWidgetUnitAction>(
                        actionParametersOf(TimerIdParamKey to primary.timer.id)
                    )
                )
        }
    } else {
        GlanceModifier
    }

    // NOTE: In Glance 1.1.1, GlanceModifier.background(ImageProvider) ONLY supports
    // AndroidResourceImageProvider and silently drops BitmapImageProvider.
    // Pre-rendered bitmaps MUST be rendered with the Image composable (setImageViewBitmap).
    val solidFallbackModifier = if (bgBitmap == null && config.bgOpacity > 0.01f) {
        GlanceModifier.background(
            ColorProvider(Color(fallbackSolidArgb).copy(alpha = config.bgOpacity.coerceIn(0f, 1f)))
        )
    } else {
        GlanceModifier
    }

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .cornerRadius(config.cornerStyle.radiusDp.dp)
            .then(solidFallbackModifier)
            .then(tapModifier),
        contentAlignment = Alignment.Center
    ) {
        if (bgBitmap != null) {
            if (snapshot.isPhotoBg) {
                Image(
                    provider = ImageProvider(bgBitmap),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .cornerRadius(config.cornerStyle.radiusDp.dp)
                )
                if (borderBitmap != null) {
                    Image(
                        provider = ImageProvider(borderBitmap),
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        modifier = GlanceModifier.fillMaxSize()
                    )
                }
            } else {
                Image(
                    provider = ImageProvider(bgBitmap),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = GlanceModifier.fillMaxSize()
                )
            }
        }

        when (sizeType) {
            WidgetSizeType.STRIP_2X1 -> StripLayout(
                item = primary,
                config = config,
                textColor = textColor,
                mutedColor = mutedColor,
                accentColor = accentColor
            )
            WidgetSizeType.FOCUS_2X2 -> FocusLayout(
                item = primary,
                config = config,
                textColor = textColor,
                mutedColor = mutedColor,
                accentColor = accentColor,
                textAlign = textAlign,
                horizontalAlign = horizontalAlign
            )
            WidgetSizeType.RULER_4X1 -> RulerLayout(
                item = primary,
                milestoneFractions = data.milestoneFractions,
                config = config,
                textColor = textColor,
                mutedColor = mutedColor,
                accentColor = accentColor
            )
            WidgetSizeType.BOARD_4X2 -> BoardLayout(
                context = context,
                items = data.boardItems,
                config = config,
                textColor = textColor,
                mutedColor = mutedColor,
                accentColor = accentColor
            )
        }
    }
}

@Composable
private fun StripLayout(
    item: WidgetTimerItem?,
    config: com.chronoscroll.app.domain.model.WidgetConfig,
    textColor: Color,
    mutedColor: Color,
    accentColor: Color
) {
    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (item == null) {
            Text(
                text = "点击配置时间卷轴",
                style = TextStyle(color = ColorProvider(mutedColor), fontSize = (13f * config.fontScale).sp)
            )
            return@Row
        }
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = item.timer.title,
                style = TextStyle(
                    color = ColorProvider(textColor),
                    fontSize = (14f * config.fontScale).sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1
            )
            if (config.showTargetDate) {
                Text(
                    text = DateFormatters.formatShortDate(item.timer.targetDate),
                    style = TextStyle(
                        color = ColorProvider(mutedColor),
                        fontSize = (10f * config.fontScale).sp
                    ),
                    maxLines = 1
                )
            }
        }
        Spacer(modifier = GlanceModifier.width(8.dp))
        val valueColor = if (item.calculation.effectiveType == TimerType.COUNTDOWN && !item.calculation.isEnded) {
            accentColor
        } else {
            textColor
        }
        Text(
            text = item.displayValue,
            style = TextStyle(
                color = ColorProvider(valueColor),
                fontSize = (18f * config.fontScale).sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun FocusLayout(
    item: WidgetTimerItem?,
    config: com.chronoscroll.app.domain.model.WidgetConfig,
    textColor: Color,
    mutedColor: Color,
    accentColor: Color,
    textAlign: TextAlign,
    horizontalAlign: Alignment.Horizontal
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = horizontalAlign
    ) {
        if (item == null) {
            Text(
                text = "时间卷轴\n暂无事件",
                style = TextStyle(
                    color = ColorProvider(mutedColor),
                    fontSize = (13f * config.fontScale).sp,
                    textAlign = textAlign
                )
            )
            return@Column
        }
        if (config.showCategoryTag && item.category != null) {
            Text(
                text = item.category.name,
                style = TextStyle(
                    color = ColorProvider(mutedColor),
                    fontSize = (10f * config.fontScale).sp,
                    textAlign = textAlign
                ),
                maxLines = 1
            )
        }
        Text(
            text = item.timer.title,
            style = TextStyle(
                color = ColorProvider(textColor),
                fontSize = (14f * config.fontScale).sp,
                fontWeight = FontWeight.Medium,
                textAlign = textAlign
            ),
            maxLines = 1
        )
        Spacer(modifier = GlanceModifier.height(6.dp))
        if (item.calculation.prefixLabel.isNotEmpty()) {
            Text(
                text = item.calculation.prefixLabel,
                style = TextStyle(
                    color = ColorProvider(mutedColor),
                    fontSize = (11f * config.fontScale).sp,
                    textAlign = textAlign
                )
            )
        }
        val valueColor = if (item.calculation.effectiveType == TimerType.COUNTDOWN && !item.calculation.isEnded) {
            accentColor
        } else {
            textColor
        }
        Text(
            text = item.displayValue,
            style = TextStyle(
                color = ColorProvider(valueColor),
                fontSize = (26f * config.fontScale).sp,
                fontWeight = FontWeight.Bold,
                textAlign = textAlign
            ),
            maxLines = 1
        )
        if (config.showTargetDate) {
            Spacer(modifier = GlanceModifier.height(6.dp))
            Text(
                text = DateFormatters.formatShortDate(item.timer.targetDate),
                style = TextStyle(
                    color = ColorProvider(mutedColor),
                    fontSize = (10f * config.fontScale).sp,
                    textAlign = textAlign
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RulerLayout(
    item: WidgetTimerItem?,
    milestoneFractions: List<Float>,
    config: com.chronoscroll.app.domain.model.WidgetConfig,
    textColor: Color,
    mutedColor: Color,
    accentColor: Color
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (item == null) {
            Text(
                text = "点击配置时间标尺小组件",
                style = TextStyle(color = ColorProvider(mutedColor), fontSize = (13f * config.fontScale).sp)
            )
            return@Column
        }
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = item.timer.title,
                    style = TextStyle(
                        color = ColorProvider(textColor),
                        fontSize = (14f * config.fontScale).sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1
                )
                if (config.showTargetDate) {
                    Text(
                        text = "${DateFormatters.formatShortDate(item.timer.targetDate)}${item.calculation.progressFormatted?.let { " · $it" } ?: ""}",
                        style = TextStyle(
                            color = ColorProvider(mutedColor),
                            fontSize = (10f * config.fontScale).sp
                        ),
                        maxLines = 1
                    )
                }
            }
            val valueColor = if (item.calculation.effectiveType == TimerType.COUNTDOWN && !item.calculation.isEnded) {
                accentColor
            } else {
                textColor
            }
            Text(
                text = buildString {
                    if (item.calculation.prefixLabel.isNotEmpty()) append("${item.calculation.prefixLabel} ")
                    append(item.displayValue)
                },
                style = TextStyle(
                    color = ColorProvider(valueColor),
                    fontSize = (17f * config.fontScale).sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }

        if (config.showMiniProgressBar) {
            Spacer(modifier = GlanceModifier.height(6.dp))
            val pct = ((item.calculation.progressPercent ?: 50.0) / 100.0).toFloat()
            val accentInt = android.graphics.Color.argb(
                255,
                (accentColor.red * 255).toInt(),
                (accentColor.green * 255).toInt(),
                (accentColor.blue * 255).toInt()
            )
            val mutedInt = android.graphics.Color.argb(
                100,
                (textColor.red * 255).toInt(),
                (textColor.green * 255).toInt(),
                (textColor.blue * 255).toInt()
            )
            val tickInt = android.graphics.Color.argb(
                130,
                (textColor.red * 255).toInt(),
                (textColor.green * 255).toInt(),
                (textColor.blue * 255).toInt()
            )
            val rulerBitmap = WidgetBitmapRenderer.renderRulerStripBitmap(
                progress = pct,
                milestoneFractions = milestoneFractions,
                accentArgb = accentInt,
                trackArgb = mutedInt,
                tickArgb = tickInt
            )
            Image(
                provider = ImageProvider(rulerBitmap),
                contentDescription = "时间标尺进度",
                contentScale = ContentScale.FillBounds,
                modifier = GlanceModifier.fillMaxWidth().height(26.dp)
            )
        }
    }
}

@Composable
private fun BoardLayout(
    context: Context,
    items: List<WidgetTimerItem>,
    config: com.chronoscroll.app.domain.model.WidgetConfig,
    textColor: Color,
    mutedColor: Color,
    accentColor: Color
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (items.isEmpty()) {
            Text(
                text = "暂无可展示的事件",
                style = TextStyle(color = ColorProvider(mutedColor), fontSize = (13f * config.fontScale).sp)
            )
            return@Column
        }
        items.forEachIndexed { index, item ->
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .clickable(actionStartActivity(openTimerDetailIntent(context, item.timer.id)))
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = item.timer.title,
                        style = TextStyle(
                            color = ColorProvider(textColor),
                            fontSize = (13f * config.fontScale).sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1
                    )
                    if ((config.showCategoryTag && item.category != null) || config.showTargetDate) {
                        val sub = buildList {
                            if (config.showCategoryTag && item.category != null) add(item.category.name)
                            if (config.showTargetDate) add(DateFormatters.formatShortDate(item.timer.targetDate))
                        }.joinToString(" · ")
                        Text(
                            text = sub,
                            style = TextStyle(
                                color = ColorProvider(mutedColor),
                                fontSize = (9.5f * config.fontScale).sp
                            ),
                            maxLines = 1
                        )
                    }
                }
                Spacer(modifier = GlanceModifier.width(8.dp))
                val valueColor = if (item.calculation.effectiveType == TimerType.COUNTDOWN && !item.calculation.isEnded) {
                    accentColor
                } else {
                    textColor
                }
                val displayText = buildString {
                    if (item.calculation.prefixLabel.isNotEmpty()) append("${item.calculation.prefixLabel} ")
                    append(item.displayValue)
                }
                Text(
                    text = displayText,
                    style = TextStyle(
                        color = ColorProvider(valueColor),
                        fontSize = (13f * config.fontScale).sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }
            if (index < items.lastIndex) {
                Spacer(modifier = GlanceModifier.height(3.dp))
            }
        }
    }
}
