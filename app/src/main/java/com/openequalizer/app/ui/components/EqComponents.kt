package com.openequalizer.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import kotlin.math.roundToInt

@Composable
fun FrequencyCurveCanvas(
    effectiveGains: List<Float>,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val lineColor = if (enabled) StudioColors.Cyan else StudioColors.TextMuted

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(StudioColors.Background)
            .border(1.dp, StudioColors.Border, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        val w = size.width
        val h = size.height
        val midY = h / 2f

        // Subtle grid lines (+6, 0, -6 dB)
        listOf(0.25f, 0.5f, 0.75f).forEach { fraction ->
            val y = h * fraction
            drawLine(
                color = if (fraction == 0.5f) StudioColors.Border.copy(alpha = 0.9f)
                else StudioColors.Border.copy(alpha = 0.4f),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = if (fraction == 0.5f) 1.5f else 1f
            )
        }

        if (effectiveGains.size < 2) return@Canvas

        val points = effectiveGains.mapIndexed { idx, db ->
            val x = idx.toFloat() / (effectiveGains.size - 1) * w
            val normalized = (db / EqMath.MAX_EFFECTIVE_DB).coerceIn(-1f, 1f)
            val y = midY - normalized * (h * 0.44f)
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
            lineTo(points.last().x, h)
            lineTo(points.first().x, h)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    lineColor.copy(alpha = if (enabled) 0.28f else 0.10f),
                    Color.Transparent
                )
            )
        )

        drawPath(
            path = strokePath,
            color = lineColor,
            style = Stroke(width = 3.5f, cap = StrokeCap.Round)
        )

        points.forEach { pt ->
            drawCircle(
                color = lineColor,
                radius = 4f,
                center = pt
            )
        }
    }
}

@Composable
fun VerticalBandFader(
    label: String,
    valueDb: Float,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var trackHeightPx by remember { mutableFloatStateOf(1f) }
    val activeColor = if (enabled) StudioColors.Cyan else StudioColors.TextMuted

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val rounded = (valueDb * 2f).roundToInt() / 2f
        val text = if (rounded > 0f) "+${formatDb(rounded)}" else formatDb(rounded)

        Text(
            text = text,
            color = if (rounded == 0f) StudioColors.TextMuted else activeColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1
        )

        Spacer(modifier = Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .width(28.dp)
                .height(168.dp)
                .onSizeChanged { trackHeightPx = it.height.toFloat().coerceAtLeast(1f) }
                .pointerInput(enabled) {
                    detectTapGestures { offset ->
                        val fraction = 1f - (offset.y / trackHeightPx).coerceIn(0f, 1f)
                        val db = EqMath.MIN_BAND_DB + fraction * (EqMath.MAX_BAND_DB - EqMath.MIN_BAND_DB)
                        onValueChange(((db * 2f).roundToInt() / 2f))
                    }
                }
                .pointerInput(enabled) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val fraction = 1f - (change.position.y / trackHeightPx).coerceIn(0f, 1f)
                        val db = EqMath.MIN_BAND_DB + fraction * (EqMath.MAX_BAND_DB - EqMath.MIN_BAND_DB)
                        onValueChange(((db * 2f).roundToInt() / 2f))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val trackW = 5.dp.toPx()
                val centerX = size.width / 2f
                val topPad = 8.dp.toPx()
                val usableH = size.height - topPad * 2f
                val midY = topPad + usableH / 2f

                // Track background
                drawRoundRect(
                    color = StudioColors.Border,
                    topLeft = Offset(centerX - trackW / 2f, topPad),
                    size = Size(trackW, usableH),
                    cornerRadius = CornerRadius(trackW / 2f, trackW / 2f)
                )

                // Zero dB tick
                drawLine(
                    color = StudioColors.TextMuted.copy(alpha = 0.45f),
                    start = Offset(centerX - 8.dp.toPx(), midY),
                    end = Offset(centerX + 8.dp.toPx(), midY),
                    strokeWidth = 1.5f
                )

                val norm = ((valueDb - EqMath.MIN_BAND_DB) /
                    (EqMath.MAX_BAND_DB - EqMath.MIN_BAND_DB)).coerceIn(0f, 1f)
                val thumbY = topPad + (1f - norm) * usableH

                // Active fill from 0 dB center to thumb
                val fillTop = minOf(midY, thumbY)
                val fillH = kotlin.math.abs(thumbY - midY)
                if (fillH > 1f) {
                    drawRoundRect(
                        color = activeColor.copy(alpha = 0.85f),
                        topLeft = Offset(centerX - trackW / 2f, fillTop),
                        size = Size(trackW, fillH),
                        cornerRadius = CornerRadius(trackW / 2f, trackW / 2f)
                    )
                }

                // Thumb
                drawRoundRect(
                    color = if (enabled) StudioColors.TextPrimary else StudioColors.TextMuted,
                    topLeft = Offset(centerX - 10.dp.toPx(), thumbY - 5.dp.toPx()),
                    size = Size(20.dp.toPx(), 10.dp.toPx()),
                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = label,
            color = StudioColors.TextMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
fun StudioMacroSlider(
    title: String,
    subtitle: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    accentColor: Color = StudioColors.Cyan,
    onValueChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(StudioColors.Background)
            .border(1.dp, StudioColors.Border, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = title,
                    color = StudioColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    color = StudioColors.TextMuted,
                    fontSize = 11.sp
                )
            }
            Text(
                text = valueText,
                color = accentColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = StudioColors.TextPrimary,
                activeTrackColor = accentColor,
                inactiveTrackColor = StudioColors.Border
            )
        )
    }
}

private fun formatDb(v: Float): String {
    return if (v % 1f == 0f) v.toInt().toString() else String.format("%.1f", v)
}
