package com.openequalizer.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.openequalizer.app.dsp.EqMath
import com.openequalizer.app.ui.theme.StudioColors
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun FrequencyCurveCanvas(
    bandsDb: List<Float>,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val lineColor = if (enabled) StudioColors.Cyan else StudioColors.TextMuted

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(74.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(StudioColors.Surface)
            .border(1.dp, StudioColors.Border, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        val w = size.width
        val h = size.height
        val midY = h / 2f

        // 0 dB center reference line
        drawLine(
            color = StudioColors.Border,
            start = Offset(0f, midY),
            end = Offset(w, midY),
            strokeWidth = 1.5f
        )

        if (bandsDb.size < 2) return@Canvas

        val points = bandsDb.mapIndexed { idx, db ->
            val x = idx.toFloat() / (bandsDb.size - 1) * w
            val normalized = (db / EqMath.MAX_BAND_DB).coerceIn(-1f, 1f)
            val y = midY - normalized * (h * 0.42f)
            Offset(x, y)
        }

        val strokePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 0 until points.size - 1) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val cx = (p0.x + p1.x) / 2f
                cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
            }
        }

        val fillPath = Path().apply {
            addPath(strokePath)
            lineTo(points.last().x, midY)
            lineTo(points.first().x, midY)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    lineColor.copy(alpha = if (enabled) 0.22f else 0.08f),
                    Color.Transparent
                )
            )
        )

        drawPath(
            path = strokePath,
            color = lineColor,
            style = Stroke(width = 3.2f, cap = StrokeCap.Round)
        )

        points.forEach { pt ->
            drawCircle(
                color = lineColor,
                radius = 3.5f,
                center = pt
            )
        }
    }
}

@Composable
fun HorizontalBandRow(
    label: String,
    valueDb: Float,
    minDb: Float = EqMath.MIN_BAND_DB,
    maxDb: Float = EqMath.MAX_BAND_DB,
    enabled: Boolean,
    accentColor: Color = StudioColors.Cyan,
    onValueChange: (Float) -> Unit,
    onReset: () -> Unit
) {
    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    val activeColor = if (enabled) accentColor else StudioColors.TextMuted
    val rounded = (valueDb * 2f).roundToInt() / 2f

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = StudioColors.TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(46.dp)
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .height(36.dp)
                .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(enabled, minDb, maxDb) {
                    detectTapGestures { offset ->
                        val fraction = (offset.x / trackWidthPx).coerceIn(0f, 1f)
                        val db = minDb + fraction * (maxDb - minDb)
                        onValueChange(((db * 2f).roundToInt() / 2f).coerceIn(minDb, maxDb))
                    }
                }
                .pointerInput(enabled, minDb, maxDb) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val fraction = (change.position.x / trackWidthPx).coerceIn(0f, 1f)
                        val db = minDb + fraction * (maxDb - minDb)
                        onValueChange(((db * 2f).roundToInt() / 2f).coerceIn(minDb, maxDb))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val padX = 10.dp.toPx()
                val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                val centerY = size.height / 2f
                val trackH = 5.dp.toPx()

                // Track background
                drawRoundRect(
                    color = StudioColors.Border,
                    topLeft = Offset(padX, centerY - trackH / 2f),
                    size = Size(usableW, trackH),
                    cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                )

                // Zero dB tick
                val zeroFraction = ((0f - minDb) / (maxDb - minDb)).coerceIn(0f, 1f)
                val zeroX = padX + zeroFraction * usableW
                drawLine(
                    color = StudioColors.TextMuted.copy(alpha = 0.55f),
                    start = Offset(zeroX, centerY - 7.dp.toPx()),
                    end = Offset(zeroX, centerY + 7.dp.toPx()),
                    strokeWidth = 1.5f
                )

                val norm = ((valueDb - minDb) / (maxDb - minDb)).coerceIn(0f, 1f)
                val thumbX = padX + norm * usableW

                // Active fill from 0 dB to thumb
                val fillLeft = minOf(zeroX, thumbX)
                val fillW = abs(thumbX - zeroX)
                if (fillW > 1f) {
                    drawRoundRect(
                        color = activeColor.copy(alpha = 0.9f),
                        topLeft = Offset(fillLeft, centerY - trackH / 2f),
                        size = Size(fillW, trackH),
                        cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                    )
                }

                // Thumb circle
                drawCircle(
                    color = if (enabled) StudioColors.TextPrimary else StudioColors.TextMuted,
                    radius = 8.dp.toPx(),
                    center = Offset(thumbX, centerY)
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        val dbText = when {
            rounded > 0f -> "+${formatDb(rounded)}"
            else -> formatDb(rounded)
        }
        Text(
            text = "$dbText dB",
            color = if (rounded == 0f) StudioColors.TextMuted else activeColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End,
            modifier = Modifier
                .width(52.dp)
                .clip(RoundedCornerShape(6.dp))
                .clickable(onClick = onReset)
                .padding(vertical = 4.dp)
        )
    }
}

private fun formatDb(v: Float): String {
    return if (v % 1f == 0f) v.toInt().toString() else String.format("%.1f", v)
}
