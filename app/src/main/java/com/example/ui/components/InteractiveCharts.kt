package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.CategoryBreakdown
import com.example.ui.ChartBarPoint
import com.example.ui.theme.MoneyTheme
import com.example.ui.theme.SpaceGrotesk
import com.example.util.IndianCurrencyFormatter
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.min
import kotlin.math.sqrt

@Composable
fun InteractiveIncomeExpenseBarChart(
    points: List<ChartBarPoint>,
    modifier: Modifier = Modifier
) {
    val moneyColors = MoneyTheme.colors
    val outlineColor = MaterialTheme.colorScheme.outlineVariant
    val primaryHighlight = MaterialTheme.colorScheme.primary.copy(alpha = 0.09f)
    var selectedIndex by remember(points) { mutableStateOf<Int?>(null) }
    var animStarted by remember(points) { mutableStateOf(false) }

    LaunchedEffect(points) {
        animStarted = false
        animStarted = true
        // Default select the most recent non-zero point if available
        selectedIndex = points.indexOfLast { it.incomePaise > 0 || it.expensePaise > 0 }
            .takeIf { it >= 0 }
    }

    val progress by animateFloatAsState(
        targetValue = if (animStarted) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 240f),
        label = "bar_progress"
    )

    val maxVal = remember(points) {
        points.maxOfOrNull { maxOf(it.incomePaise, it.expensePaise) }?.coerceAtLeast(100L) ?: 100L
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Legend + Interactive readout
        AnimatedVisibility(
            visible = selectedIndex != null && selectedIndex!! in points.indices,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            selectedIndex?.takeIf { it in points.indices }?.let { idx ->
                val pt = points[idx]
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pt.fullLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val net = pt.incomePaise - pt.expensePaise
                            Text(
                                text = "Net: ${IndianCurrencyFormatter.formatPaise(net, includeSign = true)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = SpaceGrotesk,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (net >= 0) moneyColors.income else moneyColors.expense
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "In",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = IndianCurrencyFormatter.formatCompact(pt.incomePaise),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = SpaceGrotesk,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = moneyColors.income
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Out",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = IndianCurrencyFormatter.formatCompact(pt.expensePaise),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = SpaceGrotesk,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = moneyColors.expense
                                )
                            }
                        }
                    }
                }
            }
        }

        if (points.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No chart data for this period",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            val incomeColor = moneyColors.income
            val expenseColor = moneyColors.expense

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(points) {
                            detectTapGestures { offset ->
                                val slotWidth = size.width.toFloat() / points.size.coerceAtLeast(1)
                                val tapped = (offset.x / slotWidth).toInt()
                                    .coerceIn(0, points.lastIndex)
                                selectedIndex = tapped
                            }
                        }
                ) {
                    val slotCount = points.size.coerceAtLeast(1)
                    val slotWidth = size.width / slotCount
                    val bottomPadding = 6.dp.toPx()
                    val topPadding = 10.dp.toPx()
                    val chartHeight = size.height - bottomPadding - topPadding

                    // Horizontal subtle dashed gridlines
                    val steps = 3
                    for (i in 0..steps) {
                        val y = topPadding + chartHeight * (i.toFloat() / steps)
                        drawLine(
                            color = outlineColor.copy(alpha = if (i == steps) 0.9f else 0.45f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    // Selected column highlight
                    selectedIndex?.takeIf { it in points.indices }?.let { idx ->
                        drawRoundRect(
                            color = primaryHighlight,
                            topLeft = Offset(idx * slotWidth + 1.dp.toPx(), topPadding - 4.dp.toPx()),
                            size = Size((slotWidth - 2.dp.toPx()).coerceAtLeast(2f), chartHeight + 8.dp.toPx()),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }

                    val pairGap = if (slotCount > 15) 1.dp.toPx() else 3.dp.toPx()
                    val barWidth = ((slotWidth * 0.68f) / 2f).coerceIn(2.5.dp.toPx(), 16.dp.toPx())
                    val radius = CornerRadius(barWidth / 2f, barWidth / 2f)

                    points.forEachIndexed { idx, pt ->
                        val centerX = idx * slotWidth + slotWidth / 2f
                        val isSelected = selectedIndex == idx
                        val alpha = if (selectedIndex == null || isSelected) 1f else 0.55f

                        val incRatio = (pt.incomePaise.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                        val expRatio = (pt.expensePaise.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)

                        val incH = incRatio * chartHeight * progress
                        val expH = expRatio * chartHeight * progress
                        val baseLine = topPadding + chartHeight

                        if (pt.incomePaise > 0) {
                            val h = incH.coerceAtLeast(3.dp.toPx())
                            drawRoundRect(
                                color = incomeColor.copy(alpha = alpha),
                                topLeft = Offset(centerX - barWidth - pairGap / 2f, baseLine - h),
                                size = Size(barWidth, h),
                                cornerRadius = radius
                            )
                        }
                        if (pt.expensePaise > 0) {
                            val h = expH.coerceAtLeast(3.dp.toPx())
                            drawRoundRect(
                                color = expenseColor.copy(alpha = alpha),
                                topLeft = Offset(centerX + pairGap / 2f, baseLine - h),
                                size = Size(barWidth, h),
                                cornerRadius = radius
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // X-Axis labels (sparsified for daily view so text never collides)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val stride = when {
                    points.size <= 7 -> 1
                    points.size <= 16 -> 3
                    else -> 5
                }
                points.forEachIndexed { idx, pt ->
                    val show = idx == 0 || idx == points.lastIndex || idx % stride == 0
                    if (points.size <= 7) {
                        Text(
                            text = pt.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selectedIndex == idx) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selectedIndex == idx) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    } else if (show) {
                        Text(
                            text = pt.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selectedIndex == idx) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selectedIndex == idx) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChartLegendDot(color = moneyColors.income, label = "Income")
                    ChartLegendDot(color = moneyColors.expense, label = "Expense")
                }
                Text(
                    text = "Max: ${IndianCurrencyFormatter.formatCompact(maxVal)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun InteractiveDonutChart(
    items: List<CategoryBreakdown>,
    colors: List<Color>,
    totalPaise: Long,
    centerTitle: String,
    selectedIndex: Int?,
    onSelectIndex: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    var animStarted by remember(items) { mutableStateOf(false) }
    LaunchedEffect(items) {
        animStarted = false
        animStarted = true
    }
    val sweepFactor by animateFloatAsState(
        targetValue = if (animStarted) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 200f),
        label = "donut_sweep"
    )

    val angles = remember(items, totalPaise) {
        if (totalPaise <= 0L) emptyList()
        else {
            var running = -90f
            items.map { item ->
                val sweep = (item.amountPaise.toFloat() / totalPaise.toFloat()) * 360f
                val start = running
                running += sweep
                start to sweep
            }
        }
    }

    Box(
        modifier = modifier
            .size(216.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(angles) {
                    detectTapGestures { tap ->
                        if (angles.isEmpty()) return@detectTapGestures
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val dx = tap.x - cx
                        val dy = tap.y - cy
                        val dist = sqrt(dx * dx + dy * dy)
                        val radius = min(cx, cy)
                        if (dist < radius * 0.48f || dist > radius * 1.05f) {
                            onSelectIndex(null)
                            return@detectTapGestures
                        }
                        var deg = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat()
                        deg = (deg + 90f + 360f) % 360f
                        var cumulative = 0f
                        val found = angles.indexOfFirst { (_, sweep) ->
                            cumulative += sweep
                            deg <= cumulative
                        }
                        if (found >= 0) {
                            onSelectIndex(if (selectedIndex == found) null else found)
                        }
                    }
                }
        ) {
            val baseStroke = 26.dp.toPx()
            val selectedExtra = 7.dp.toPx()
            val inset = baseStroke / 2f + selectedExtra
            val diameter = size.minDimension - inset * 2f
            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
            val arcSize = Size(diameter, diameter)

            if (items.isEmpty() || totalPaise <= 0L) {
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = baseStroke)
                )
            } else {
                val gap = if (items.size > 1) 2.2f else 0f
                angles.forEachIndexed { idx, (start, sweep) ->
                    val isSelected = selectedIndex == idx
                    val alpha = if (selectedIndex == null || isSelected) 1f else 0.35f
                    val drawSweep = ((sweep - gap).coerceAtLeast(1.2f)) * sweepFactor
                    val strokeWidth = if (isSelected) baseStroke + selectedExtra else baseStroke
                    drawArc(
                        color = colors[idx % colors.size].copy(alpha = alpha),
                        startAngle = start + gap / 2f,
                        sweepAngle = drawSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                    )
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 42.dp)
        ) {
            val selectedItem = selectedIndex?.takeIf { it in items.indices }?.let { items[it] }
            Text(
                text = selectedItem?.category ?: centerTitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = IndianCurrencyFormatter.formatCompact(selectedItem?.amountPaise ?: totalPaise),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            if (selectedItem != null) {
                Text(
                    text = "%.1f%% share".format(selectedItem.percentage),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors[(selectedIndex ?: 0) % colors.size]
                )
            } else if (items.isNotEmpty()) {
                Text(
                    text = "Tap slice to inspect",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                )
            }
        }
    }
}

@Composable
private fun ChartLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
