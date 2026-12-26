package com.chronoscroll.app.ui.background

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chronoscroll.app.ui.theme.ChronoTheme
import com.chronoscroll.app.ui.theme.CuratedPaperSwatches

@Composable
fun CuratedSwatchGrid(
    selectedArgb: Long,
    onSelect: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CuratedPaperSwatches.chunked(4).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { (label, argb) ->
                    val selected = (selectedArgb and 0x00FFFFFFL) == (argb and 0x00FFFFFFL)
                    val palette = ContrastUtils.resolveSurfacePaletteForSolid(argb)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelect(argb) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(argb))
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) ChronoTheme.colors.accent else ChronoTheme.colors.hairline,
                                    shape = RoundedCornerShape(12.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "已选中",
                                    tint = palette.primaryText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) ChronoTheme.colors.accent else ChronoTheme.colors.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Interactive 2D Saturation × Value plane + Hue spectrum slider + HEX input with live WCAG contrast badge.
 */
@Composable
fun HsvColorWheelAndHexPicker(
    colorArgb: Long,
    onColorChange: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val initialHsv = remember(colorArgb) { ContrastUtils.argbToHsv(colorArgb) }
    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember { mutableFloatStateOf(initialHsv[1]) }
    var value by remember { mutableFloatStateOf(initialHsv[2]) }
    var hexInput by remember { mutableStateOf(ContrastUtils.formatHexColor(colorArgb)) }
    var hexError by remember { mutableStateOf(false) }

    LaunchedEffect(colorArgb) {
        val hsv = ContrastUtils.argbToHsv(colorArgb)
        val formatted = ContrastUtils.formatHexColor(colorArgb)
        if (!hexInput.equals(formatted, ignoreCase = true)) {
            hexInput = formatted
            hexError = false
        }
        val currentRendered = ContrastUtils.hsvToArgb(hue, saturation, value)
        if ((currentRendered and 0x00FFFFFFL) != (colorArgb and 0x00FFFFFFL)) {
            hue = hsv[0]
            saturation = hsv[1]
            value = hsv[2]
        }
    }

    val pureHueColor = remember(hue) { Color(ContrastUtils.hsvToArgb(hue, 1f, 1f)) }
    val contrastLabel = if (ContrastUtils.isDarkColor(colorArgb)) "纯白文字" else "深墨蓝文字"

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 2D Saturation x Value panel
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, ChronoTheme.colors.hairline, RoundedCornerShape(12.dp))
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val s = (offset.x / size.width).coerceIn(0f, 1f)
                            val v = (1f - offset.y / size.height).coerceIn(0f, 1f)
                            saturation = s
                            value = v
                            onColorChange(ContrastUtils.hsvToArgb(hue, s, v))
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            val s = (change.position.x / size.width).coerceIn(0f, 1f)
                            val v = (1f - change.position.y / size.height).coerceIn(0f, 1f)
                            saturation = s
                            value = v
                            onColorChange(ContrastUtils.hsvToArgb(hue, s, v))
                        }
                    }
            ) {
                drawRect(brush = Brush.horizontalGradient(listOf(Color.White, pureHueColor)))
                drawRect(brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))

                val cx = saturation * size.width
                val cy = (1f - value) * size.height
                drawCircle(
                    color = Color.White,
                    radius = 8.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.dp.toPx())
                )
                drawCircle(
                    color = Color.Black.copy(alpha = 0.45f),
                    radius = 9.5.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }

        // Hue slider bar
        val hueSpectrum = remember {
            listOf(
                Color.Red,
                Color.Yellow,
                Color.Green,
                Color.Cyan,
                Color.Blue,
                Color.Magenta,
                Color.Red
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .clip(RoundedCornerShape(11.dp))
                .border(1.dp, ChronoTheme.colors.hairline, RoundedCornerShape(11.dp))
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val h = ((offset.x / size.width) * 360f).coerceIn(0f, 360f)
                        hue = h
                        onColorChange(ContrastUtils.hsvToArgb(h, saturation, value))
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val h = ((change.position.x / size.width) * 360f).coerceIn(0f, 360f)
                        hue = h
                        onColorChange(ContrastUtils.hsvToArgb(h, saturation, value))
                    }
                }
        ) {
            drawRect(brush = Brush.horizontalGradient(hueSpectrum))
            val hx = (hue / 360f) * size.width
            drawCircle(
                color = Color.White,
                radius = 9.dp.toPx(),
                center = Offset(hx.coerceIn(9.dp.toPx(), size.width - 9.dp.toPx()), size.height / 2f),
                style = Stroke(width = 2.5.dp.toPx())
            )
        }

        // HEX input + preview swatch + WCAG contrast badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(colorArgb))
                    .border(1.dp, ChronoTheme.colors.hairline, CircleShape)
            )

            OutlinedTextField(
                value = hexInput,
                onValueChange = { raw ->
                    if (raw.length <= 7) {
                        hexInput = raw.uppercase()
                        val parsed = ContrastUtils.parseHexColorOrNull(raw)
                        if (parsed != null) {
                            hexError = false
                            val hsv = ContrastUtils.argbToHsv(parsed)
                            hue = hsv[0]
                            saturation = hsv[1]
                            value = hsv[2]
                            onColorChange(parsed)
                        } else {
                            hexError = raw.removePrefix("#").length == 6
                        }
                    }
                },
                singleLine = true,
                label = { Text("HEX 色值") },
                isError = hexError,
                modifier = Modifier.weight(1f)
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(colorArgb),
                border = BorderStroke(1.dp, ChronoTheme.colors.hairline)
            ) {
                Text(
                    text = contrastLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(ContrastUtils.autoContrastForegroundArgb(colorArgb)),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                )
            }
        }
    }
}
