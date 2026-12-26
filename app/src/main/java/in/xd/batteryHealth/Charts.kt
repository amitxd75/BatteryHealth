package `in`.xd.batteryHealth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Iconic M3 Expressive organic scalloped gauge using RoundedPolygon (cookie/clover badge)
 * with smooth spring arc progress, glowing live tip dot, and optional charging rotation shimmer.
 */
@Composable
fun OrganicHealthGauge(
    progress: Float?,
    displayText: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    size: Dp = 152.dp,
    accentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    trackColor: Color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.16f),
    badgeFill: Color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.10f),
    charging: Boolean = false
) {
    val targetSweep = ((progress ?: 0f).coerceIn(0f, 1f)) * 270f
    val animSweep by animateFloatAsState(
        targetValue = targetSweep,
        animationSpec = ExpressiveMotion.spatialDefault(),
        label = "gauge-sweep"
    )
    val inf = rememberInfiniteTransition(label = "gauge-rot")
    val slowRot by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(if (charging) 14000 else 36000, easing = LinearEasing)),
        label = "rot"
    )

    val cookiePolygon = remember {
        RoundedPolygon.star(
            numVerticesPerRadius = 10,
            radius = 1f,
            innerRadius = 0.89f,
            rounding = CornerRounding(radius = 0.22f)
        )
    }

    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val badgeRadius = minOf(w, h) * 0.355f

            // Rotating organic M3 Expressive cookie silhouette behind the gauge
            val rawPath = cookiePolygon.toPath().asComposePath()
            val matrix = Matrix().apply {
                translate(cx, cy)
                rotateZ(slowRot)
                scale(badgeRadius, badgeRadius)
            }
            rawPath.transform(matrix)
            drawPath(rawPath, color = badgeFill)

            // Sweep arc track & active progress
            val strokePx = 11.dp.toPx()
            val arcRadius = minOf(w, h) / 2f - strokePx * 0.7f
            val topLeft = Offset(cx - arcRadius, cy - arcRadius)
            val arcSize = Size(arcRadius * 2f, arcRadius * 2f)

            drawArc(
                color = trackColor,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (animSweep > 0.5f) {
                drawArc(
                    color = accentColor,
                    startAngle = 135f,
                    sweepAngle = animSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
                // Glowing endpoint bead
                val endRad = ((135f + animSweep) * PI / 180.0)
                val ex = cx + arcRadius * cos(endRad).toFloat()
                val ey = cy + arcRadius * sin(endRad).toFloat()
                drawCircle(accentColor.copy(alpha = 0.28f), radius = strokePx * 0.9f, center = Offset(ex, ey))
                drawCircle(accentColor, radius = strokePx * 0.36f, center = Offset(ex, ey))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.Bottom) {
                RollingDigits(
                    text = displayText,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontFamily = GoogleSansDisplay,
                        fontSize = if (displayText.length >= 3) 38.sp else 46.sp,
                        lineHeight = 46.sp
                    ),
                    color = accentColor,
                    fontWeight = FontWeight.Bold
                )
                if (progress != null) {
                    Text(
                        "%",
                        style = MaterialTheme.typography.titleMedium,
                        color = accentColor.copy(alpha = 0.8f),
                        modifier = Modifier.padding(bottom = 7.dp, start = 1.dp)
                    )
                }
            }
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor.copy(alpha = 0.72f),
                maxLines = 1
            )
        }
    }
}

enum class TimelineMetric(val label: String) {
    Level("Level %"),
    Power("Power W"),
    Temp("Temp °C")
}

/**
 * AccuBattery-style unified timeline chart combining BOTH charging (ascending emerald curve)
 * AND discharging (descending blue/tertiary curve) + screen-on baseline bands + interactive scrub tooltip.
 */
@Composable
fun UnifiedTimelineChart(
    points: List<TimelinePoint>,
    metric: TimelineMetric,
    modifier: Modifier = Modifier,
    height: Dp = 196.dp
) {
    val sem = batteryColors
    val scheme = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    var scrubIdx by remember { mutableStateOf<Int?>(null) }
    val reveal = remember { Animatable(0f) }

    LaunchedEffect(points.size, metric) {
        reveal.snapTo(0.25f)
        reveal.animateTo(1f, ExpressiveMotion.spatialDefault())
    }

    val validPoints = remember(points, metric) {
        when (metric) {
            TimelineMetric.Level -> points
            TimelineMetric.Power -> points.filter { it.watts > 0.01 }
            TimelineMetric.Temp -> points.filter { it.tempC > 0.1 }
        }
    }

    Column(modifier.fillMaxWidth()) {
        // Floating tooltip area (fixed height to prevent layout jump during scrubbing!)
        Box(Modifier.fillMaxWidth().height(34.dp), contentAlignment = Alignment.CenterStart) {
            val active = scrubIdx?.let { validPoints.getOrNull(it) }
            androidx.compose.animation.AnimatedVisibility(
                visible = active != null,
                enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.94f),
                exit = fadeOut(tween(100)) + scaleOut(targetScale = 0.94f)
            ) {
                if (active != null) {
                    val dotColor = if (active.charging) sem.charging else sem.discharging
                    Surface(
                        shape = PillShape,
                        color = scheme.inverseSurface,
                        contentColor = scheme.inverseOnSurface,
                        tonalElevation = 4.dp
                    ) {
                        Row(
                            Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(dotColor))
                            Spacer(Modifier.width(7.dp))
                            val modeLabel = when {
                                active.charging -> "Charging"
                                active.screenOn -> "Screen on"
                                else -> "Screen off"
                            }
                            val metricText = when (metric) {
                                TimelineMetric.Level -> "${active.level}%"
                                TimelineMetric.Power -> "${Calc.fmtNumber(active.watts)} W"
                                TimelineMetric.Temp -> "${Calc.fmtNumber(active.tempC)}°C"
                            }
                            Text(
                                "${Calc.fmtTime(active.ts)} · $metricText · $modeLabel",
                                style = MaterialTheme.typography.labelMedium.tabular(),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            if (active == null) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChartLegendDot("Charging", sem.charging)
                    ChartLegendDot("On battery", sem.discharging)
                    if (metric == TimelineMetric.Level) {
                        ChartLegendDot("Screen on", sem.caution.copy(alpha = 0.85f))
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        if (validPoints.size < 2) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(height)
                    .clip(RoundedCornerShape(20.dp))
                    .background(scheme.surfaceContainerHigh.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                val sample = validPoints.firstOrNull()
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(16.dp)) {
                    PulseDot(color = if (sample?.charging == true) sem.charging else sem.discharging, active = true, size = 10.dp)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        when (metric) {
                            TimelineMetric.Level -> sample?.let { "Tracking live at ${it.level}%" } ?: "Waiting for readings"
                            TimelineMetric.Power -> "Waiting for power samples"
                            TimelineMetric.Temp -> "Waiting for temperature samples"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = scheme.onSurface
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Curve fills automatically as your battery charges & drains",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                }
            }
            return@Column
        }

        val values = validPoints.map {
            when (metric) {
                TimelineMetric.Level -> it.level.toFloat()
                TimelineMetric.Power -> it.watts.toFloat()
                TimelineMetric.Temp -> it.tempC.toFloat()
            }
        }
        val minT = validPoints.first().ts.toFloat()
        val maxT = validPoints.last().ts.toFloat().let { if (it <= minT) minT + 1f else it }
        val minY = when (metric) {
            TimelineMetric.Level -> 0f
            TimelineMetric.Power -> 0f
            TimelineMetric.Temp -> (values.minOrNull() ?: 20f).let { (it - 3f).coerceAtLeast(0f) }
        }
        val maxY = when (metric) {
            TimelineMetric.Level -> 100f
            TimelineMetric.Power -> ((values.maxOrNull() ?: 10f) * 1.18f).coerceAtLeast(5f)
            TimelineMetric.Temp -> ((values.maxOrNull() ?: 40f) + 3f).coerceAtLeast(minY + 8f)
        }
        val yRange = (maxY - minY).coerceAtLeast(1f)

        val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f) }
        val gridColor = scheme.outlineVariant.copy(alpha = 0.45f)
        val screenBandColor = sem.caution.copy(alpha = 0.42f)

        Box(
            Modifier
                .fillMaxWidth()
                .height(height)
                .pointerInput(validPoints) {
                    detectTapGestures { offset ->
                        val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val idx = (frac * (validPoints.size - 1)).roundToInt().coerceIn(0, validPoints.lastIndex)
                        scrubIdx = if (scrubIdx == idx) null else idx
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                }
                .pointerInput(validPoints) {
                    var lastIdx = -1
                    detectHorizontalDragGestures(
                        onDragEnd = { scrubIdx = null; lastIdx = -1 },
                        onDragCancel = { scrubIdx = null; lastIdx = -1 }
                    ) { change, _ ->
                        change.consume()
                        val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val idx = (frac * (validPoints.size - 1)).roundToInt().coerceIn(0, validPoints.lastIndex)
                        if (idx != lastIdx) {
                            lastIdx = idx
                            scrubIdx = idx
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val topPad = 20.dp.toPx()
                val bottomPad = 22.dp.toPx()
                val plotH = size.height - topPad - bottomPad
                val w = size.width

                // Reference horizontal dashed grid lines (3 lines: top, mid, low)
                listOf(0f, 0.5f, 1f).forEach { frac ->
                    val y = topPad + plotH * frac
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dashEffect
                    )
                }

                // Compute screen coordinates
                val coords = validPoints.mapIndexed { i, p ->
                    val tx = if (maxT > minT) (p.ts.toFloat() - minT) / (maxT - minT) else i.toFloat() / (validPoints.size - 1)
                    val x = tx.coerceIn(0f, 1f) * w
                    val v = values[i]
                    val y = topPad + (1f - ((v - minY) / yRange).coerceIn(0f, 1f)) * plotH
                    Offset(x, y)
                }

                // Clip progressively for entrance reveal
                val revealX = w * reveal.value

                // Screen-on activity strip along the bottom baseline (Level mode)
                if (metric == TimelineMetric.Level) {
                    val stripY = size.height - 6.dp.toPx()
                    val stripH = 5.dp.toPx()
                    for (i in 0 until validPoints.lastIndex) {
                        val p = validPoints[i]
                        if (p.screenOn && !p.charging && coords[i].x <= revealX) {
                            val endX = minOf(coords[i + 1].x, revealX)
                            val segW = (endX - coords[i].x).coerceAtLeast(3.dp.toPx())
                            drawRoundRect(
                                color = screenBandColor,
                                topLeft = Offset(coords[i].x, stripY - stripH / 2f),
                                size = Size(segW, stripH),
                                cornerRadius = CornerRadius(stripH / 2f, stripH / 2f)
                            )
                        }
                    }
                }

                // Segment-by-segment smooth colored curve + gradient fill (charging vs discharging!)
                // Color each span by the destination point's state so drains immediately render blue
                // and charges immediately render emerald!
                val baselineY = topPad + plotH
                var i = 0
                while (i < validPoints.lastIndex) {
                    val isCharge = validPoints[i + 1].charging
                    val segColor = when (metric) {
                        TimelineMetric.Temp -> sem.tempCurve
                        else -> if (isCharge) sem.charging else sem.discharging
                    }
                    val linePath = Path()
                    val fillPath = Path()
                    linePath.moveTo(coords[i].x, coords[i].y)
                    fillPath.moveTo(coords[i].x, baselineY)
                    fillPath.lineTo(coords[i].x, coords[i].y)

                    var j = i + 1
                    while (j <= validPoints.lastIndex) {
                        val p0 = coords[j - 1]
                        val p1 = coords[j]
                        if (p0.x > revealX) break
                        if (validPoints[j].charging != isCharge) break
                        val cx = (p0.x + p1.x) / 2f
                        linePath.cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                        fillPath.cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                        j++
                    }
                    val endIdx = (j - 1).coerceAtLeast(i + 1).coerceAtMost(coords.lastIndex)
                    fillPath.lineTo(coords[endIdx].x, baselineY)
                    fillPath.close()

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(segColor.copy(alpha = 0.28f), segColor.copy(alpha = 0.02f)),
                            startY = topPad,
                            endY = baselineY
                        )
                    )
                    drawPath(
                        path = linePath,
                        color = segColor,
                        style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    i = endIdx
                }

                // Latest live endpoint dot
                val lastCoord = coords.last()
                val lastColor = when (metric) {
                    TimelineMetric.Temp -> sem.tempCurve
                    else -> if (validPoints.last().charging) sem.charging else sem.discharging
                }
                drawCircle(lastColor.copy(alpha = 0.28f), radius = 10.dp.toPx(), center = lastCoord)
                drawCircle(lastColor, radius = 4.8.dp.toPx(), center = lastCoord)
                drawCircle(scheme.surfaceContainerLow, radius = 2.dp.toPx(), center = lastCoord)

                // Interactive scrub crosshair & glowing node
                scrubIdx?.let { si ->
                    val sc = coords.getOrNull(si) ?: return@let
                    val sp = validPoints[si]
                    val sColor = when (metric) {
                        TimelineMetric.Temp -> sem.tempCurve
                        else -> if (sp.charging) sem.charging else sem.discharging
                    }
                    drawLine(
                        color = sColor.copy(alpha = 0.55f),
                        start = Offset(sc.x, topPad - 6.dp.toPx()),
                        end = Offset(sc.x, baselineY),
                        strokeWidth = 1.6.dp.toPx(),
                        pathEffect = dashEffect
                    )
                    drawCircle(sColor.copy(alpha = 0.30f), radius = 12.dp.toPx(), center = sc)
                    drawCircle(sColor, radius = 6.dp.toPx(), center = sc)
                    drawCircle(Color.White, radius = 2.4.dp.toPx(), center = sc)
                }
            }

            // Minimal y-axis max/min labels overlaid subtly
            val maxLabel = when (metric) {
                TimelineMetric.Level -> "100%"
                TimelineMetric.Power -> "${Calc.fmtNumber(maxY.toDouble(), 0)}W"
                TimelineMetric.Temp -> "${Calc.fmtNumber(maxY.toDouble(), 0)}°"
            }
            val minLabel = when (metric) {
                TimelineMetric.Level -> "0%"
                TimelineMetric.Power -> "0W"
                TimelineMetric.Temp -> "${Calc.fmtNumber(minY.toDouble(), 0)}°"
            }
            Text(maxLabel, style = MaterialTheme.typography.labelSmall.tabular(), color = scheme.onSurfaceVariant.copy(alpha = 0.78f), modifier = Modifier.align(Alignment.TopStart).padding(top = 2.dp))
            Text(minLabel, style = MaterialTheme.typography.labelSmall.tabular(), color = scheme.onSurfaceVariant.copy(alpha = 0.78f), modifier = Modifier.align(Alignment.BottomStart).padding(bottom = 24.dp))
        }

        Row(Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(Calc.fmtTime(validPoints.first().ts), style = MaterialTheme.typography.labelSmall.tabular(), color = scheme.onSurfaceVariant)
            if (validPoints.size > 2) {
                Text(Calc.fmtTime(validPoints[validPoints.size / 2].ts), style = MaterialTheme.typography.labelSmall.tabular(), color = scheme.onSurfaceVariant.copy(alpha = 0.7f))
            }
            Text("Now · ${Calc.fmtTime(validPoints.last().ts)}", style = MaterialTheme.typography.labelSmall.tabular(), color = scheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ChartLegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Smooth cubic Bézier animated sparkline used on Health History, Session Detail, Discharge Detail. */
@Composable
fun LineChart(
    points: List<Pair<Float, Float>>,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    fill: Boolean = true,
    height: Dp = 144.dp
) {
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(points.size) {
        reveal.snapTo(0.2f)
        reveal.animateTo(1f, ExpressiveMotion.spatialDefault())
    }
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerLow
    Canvas(modifier.fillMaxWidth().height(height)) {
        if (points.size < 2) return@Canvas
        val minY = points.minOf { it.second }
        val maxY = points.maxOf { it.second }
        val range = (maxY - minY).takeIf { it > 0.0001f } ?: 1f
        val w = size.width
        val h = size.height
        val padY = 12.dp.toPx()

        val coords = points.mapIndexed { i, (_, y) ->
            val px = (i.toFloat() / (points.size - 1).coerceAtLeast(1)) * w
            val py = h - padY - ((y - minY) / range) * (h - padY * 2f)
            Offset(px, py)
        }

        val path = Path()
        val fillPath = Path()
        path.moveTo(coords.first().x, coords.first().y)
        fillPath.moveTo(coords.first().x, h)
        fillPath.lineTo(coords.first().x, coords.first().y)
        val maxX = w * reveal.value
        for (i in 1 until coords.size) {
            val prev = coords[i - 1]
            val cur = coords[i]
            if (prev.x > maxX) break
            val cx = (prev.x + cur.x) / 2f
            path.cubicTo(cx, prev.y, cx, cur.y, cur.x, cur.y)
            fillPath.cubicTo(cx, prev.y, cx, cur.y, cur.x, cur.y)
        }
        val last = coords.last()
        fillPath.lineTo(minOf(last.x, maxX), h)
        fillPath.close()

        if (fill) {
            drawPath(
                fillPath,
                brush = Brush.verticalGradient(listOf(color.copy(alpha = 0.28f), color.copy(alpha = 0.02f)))
            )
        }
        drawPath(path, color = color, style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(color.copy(alpha = 0.25f), radius = 9.dp.toPx(), center = Offset(last.x - 2.dp.toPx(), last.y))
        drawCircle(color, radius = 4.6.dp.toPx(), center = Offset(last.x - 2.dp.toPx(), last.y))
        drawCircle(surfaceColor, radius = 1.9.dp.toPx(), center = Offset(last.x - 2.dp.toPx(), last.y))
    }
}
