package com.chronoscroll.app.ui.background

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.chronoscroll.app.data.storage.StagedImage
import com.chronoscroll.app.ui.theme.ChronoTheme
import com.chronoscroll.app.ui.theme.TabularNumericFeature
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Full-screen interactive photo cropper with pinch-to-zoom, drag panning, rule-of-thirds
 * framing box, and exact aspect ratio matching the destination surface (Global / Card / Widget).
 */
@Composable
fun PhotoCropDialog(
    stagedImage: StagedImage,
    frameAspectRatio: Float,
    frameLabel: String,
    onCancel: () -> Unit,
    onConfirmCrop: (NormalizedCropRect) -> Unit
) {
    val imageBitmap = remember(stagedImage.filePath) {
        BitmapFactory.decodeFile(stagedImage.filePath)?.asImageBitmap()
    }

    var zoom by remember(stagedImage.filePath) { mutableFloatStateOf(1f) }
    var offsetX by remember(stagedImage.filePath) { mutableFloatStateOf(0f) }
    var offsetY by remember(stagedImage.filePath) { mutableFloatStateOf(0f) }
    var confirmedRect by remember(stagedImage.filePath) {
        mutableStateOf(NormalizedCropRect(0f, 0f, 1f, 1f))
    }

    val safeAspect = frameAspectRatio.coerceIn(0.35f, 4.5f)
    val imgW = stagedImage.width.toFloat().coerceAtLeast(1f)
    val imgH = stagedImage.height.toFloat().coerceAtLeast(1f)

    var frameWState by remember { mutableFloatStateOf(0f) }
    var frameHState by remember { mutableFloatStateOf(0f) }

    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFF0E131D)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top action bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = onCancel) {
                        Text("取消", color = Color.White.copy(alpha = 0.85f))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "自由截取背景",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            text = frameLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.65f)
                        )
                    }
                    Button(
                        onClick = {
                            val rect = if (frameWState > 0f && frameHState > 0f) {
                                CropMath.computeNormalizedCropRect(
                                    imageW = imgW,
                                    imageH = imgH,
                                    frameW = frameWState,
                                    frameH = frameHState,
                                    zoom = zoom,
                                    offsetX = offsetX,
                                    offsetY = offsetY
                                )
                            } else {
                                confirmedRect
                            }
                            onConfirmCrop(rect)
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChronoTheme.colors.accent,
                            contentColor = Color.White
                        )
                    ) {
                        Text("确定裁剪")
                    }
                }

                // Interactive viewport with exact aspect ratio framing box
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color.Black)
                        .clipToBounds(),
                    contentAlignment = Alignment.Center
                ) {
                    val density = LocalDensity.current
                    val vpW = with(density) { maxWidth.toPx() }
                    val vpH = with(density) { maxHeight.toPx() }
                    val paddingPx = with(density) { 24.dp.toPx() }

                    val maxFrameW = (vpW - paddingPx * 2f).coerceAtLeast(100f)
                    val maxFrameH = (vpH - paddingPx * 2f).coerceAtLeast(100f)

                    val frameW = min(maxFrameW, maxFrameH * safeAspect)
                    val frameH = frameW / safeAspect
                    val frameLeft = (vpW - frameW) / 2f
                    val frameTop = (vpH - frameH) / 2f

                    LaunchedEffect(frameW, frameH, zoom, offsetX, offsetY, imgW, imgH) {
                        frameWState = frameW
                        frameHState = frameH
                        confirmedRect = CropMath.computeNormalizedCropRect(
                            imageW = imgW,
                            imageH = imgH,
                            frameW = frameW,
                            frameH = frameH,
                            zoom = zoom,
                            offsetX = offsetX,
                            offsetY = offsetY
                        )
                    }

                    val baseCoverScale = CropMath.computeCoverScale(imgW, imgH, frameW, frameH)
                    val baseDisplayW = with(density) { (imgW * baseCoverScale).toDp() }
                    val baseDisplayH = with(density) { (imgH * baseCoverScale).toDp() }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(frameW, frameH, imgW, imgH) {
                                detectTransformGestures { _, pan, gestureZoom, _ ->
                                    val nextZoom = (zoom * gestureZoom).coerceIn(1f, 4f)
                                    val (clampedX, clampedY) = CropMath.clampPanOffset(
                                        offsetX = offsetX + pan.x,
                                        offsetY = offsetY + pan.y,
                                        imageW = imgW,
                                        imageH = imgH,
                                        frameW = frameW,
                                        frameH = frameH,
                                        zoom = nextZoom
                                    )
                                    zoom = nextZoom
                                    offsetX = clampedX
                                    offsetY = clampedY
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (imageBitmap != null) {
                            Image(
                                bitmap = imageBitmap,
                                contentDescription = "待裁剪照片",
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier
                                    .requiredSize(baseDisplayW, baseDisplayH)
                                    .graphicsLayer {
                                        scaleX = zoom
                                        scaleY = zoom
                                        translationX = offsetX
                                        translationY = offsetY
                                    }
                            )
                        }

                        // Dark scrim outside the framing box + rule-of-thirds grid + Signal Vermilion corner brackets
                        val accentColor = ChronoTheme.colors.accent
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val mask = Color.Black.copy(alpha = 0.64f)
                            drawRect(mask, Offset.Zero, Size(size.width, frameTop))
                            drawRect(mask, Offset(0f, frameTop + frameH), Size(size.width, size.height - frameTop - frameH))
                            drawRect(mask, Offset(0f, frameTop), Size(frameLeft, frameH))
                            drawRect(mask, Offset(frameLeft + frameW, frameTop), Size(size.width - frameLeft - frameW, frameH))

                            drawRect(
                                color = Color.White.copy(alpha = 0.9f),
                                topLeft = Offset(frameLeft, frameTop),
                                size = Size(frameW, frameH),
                                style = Stroke(width = 1.5.dp.toPx())
                            )

                            val gridColor = Color.White.copy(alpha = 0.28f)
                            val gridStroke = 0.8.dp.toPx()
                            for (i in 1..2) {
                                val gx = frameLeft + frameW * (i / 3f)
                                val gy = frameTop + frameH * (i / 3f)
                                drawLine(gridColor, Offset(gx, frameTop), Offset(gx, frameTop + frameH), gridStroke)
                                drawLine(gridColor, Offset(frameLeft, gy), Offset(frameLeft + frameW, gy), gridStroke)
                            }

                            val cornerLen = min(22.dp.toPx(), min(frameW, frameH) * 0.25f)
                            val cornerStroke = 3.dp.toPx()
                            drawLine(accentColor, Offset(frameLeft, frameTop), Offset(frameLeft + cornerLen, frameTop), cornerStroke)
                            drawLine(accentColor, Offset(frameLeft, frameTop), Offset(frameLeft, frameTop + cornerLen), cornerStroke)
                            drawLine(accentColor, Offset(frameLeft + frameW, frameTop), Offset(frameLeft + frameW - cornerLen, frameTop), cornerStroke)
                            drawLine(accentColor, Offset(frameLeft + frameW, frameTop), Offset(frameLeft + frameW, frameTop + cornerLen), cornerStroke)
                            drawLine(accentColor, Offset(frameLeft, frameTop + frameH), Offset(frameLeft + cornerLen, frameTop + frameH), cornerStroke)
                            drawLine(accentColor, Offset(frameLeft, frameTop + frameH), Offset(frameLeft, frameTop + frameH - cornerLen), cornerStroke)
                            drawLine(accentColor, Offset(frameLeft + frameW, frameTop + frameH), Offset(frameLeft + frameW - cornerLen, frameTop + frameH), cornerStroke)
                            drawLine(accentColor, Offset(frameLeft + frameW, frameTop + frameH), Offset(frameLeft + frameW, frameTop + frameH - cornerLen), cornerStroke)
                        }
                    }
                }

                // Separate bottom control bar (never overlaps framing box)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF141B28))
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "缩放 ${(zoom * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = TabularNumericFeature),
                            color = Color.White
                        )
                        TextButton(
                            onClick = {
                                zoom = 1f
                                offsetX = 0f
                                offsetY = 0f
                            }
                        ) {
                            Text("重置居中", color = Color.White.copy(alpha = 0.85f))
                        }
                    }

                    Slider(
                        value = zoom,
                        onValueChange = { next ->
                            val (cx, cy) = CropMath.clampPanOffset(
                                offsetX = offsetX,
                                offsetY = offsetY,
                                imageW = imgW,
                                imageH = imgH,
                                frameW = frameWState.coerceAtLeast(1f),
                                frameH = frameHState.coerceAtLeast(1f),
                                zoom = next
                            )
                            zoom = next
                            offsetX = cx
                            offsetY = cy
                        },
                        valueRange = 1f..4f,
                        colors = SliderDefaults.colors(
                            thumbColor = ChronoTheme.colors.accent,
                            activeTrackColor = ChronoTheme.colors.accent
                        )
                    )
                    Text(
                        text = "拖动照片或双指缩放，将希望保留的区域放入适应框内",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                }
            }
        }
    }
}
