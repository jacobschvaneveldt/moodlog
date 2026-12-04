package app.moodlog.ui.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.moodlog.data.DailyPoint
import app.moodlog.ui.theme.moodColor
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.abs

/**
 * Line chart of daily average mood (dots, colored by mood) with a 7-day rolling average line.
 * X axis is real time, so gaps between days show as gaps.
 */
@Composable
fun TrendChart(daily: List<DailyPoint>, rolling: List<Float>, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val lineColor = MaterialTheme.colorScheme.primary
    val labelStyle = TextStyle(fontSize = 10.sp, color = labelColor)
    val fmt = DateTimeFormatter.ofPattern("d MMM")

    Canvas(modifier.fillMaxWidth().height(220.dp)) {
        val left = 28.dp.toPx(); val bottom = 22.dp.toPx(); val top = 8.dp.toPx(); val right = 8.dp.toPx()
        val w = size.width - left - right; val h = size.height - top - bottom
        fun y(v: Float) = top + h * (1f - (v - 1f) / 9f)

        listOf(1, 4, 7, 10).forEach { g ->
            drawLine(gridColor, Offset(left, y(g.toFloat())), Offset(left + w, y(g.toFloat())), 1f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
            val t = measurer.measure("$g", labelStyle)
            drawText(t, topLeft = Offset(left - t.size.width - 6.dp.toPx(), y(g.toFloat()) - t.size.height / 2f))
        }
        if (daily.isEmpty()) return@Canvas

        val first = daily.first().date; val last = daily.last().date
        val span = ChronoUnit.DAYS.between(first, last).coerceAtLeast(1).toFloat()
        fun x(d: LocalDate) =
            if (daily.size == 1) left + w / 2f else left + w * (ChronoUnit.DAYS.between(first, d) / span)

        // daily line (thin)
        val raw = Path()
        daily.forEachIndexed { i, p -> if (i == 0) raw.moveTo(x(p.date), y(p.average)) else raw.lineTo(x(p.date), y(p.average)) }
        drawPath(raw, gridColor, style = Stroke(1.5.dp.toPx()))

        // rolling average (bold)
        if (rolling.size == daily.size && daily.size > 1) {
            val path = Path()
            daily.forEachIndexed { i, p -> if (i == 0) path.moveTo(x(p.date), y(rolling[i])) else path.lineTo(x(p.date), y(rolling[i])) }
            drawPath(path, lineColor, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
        }
        val r = if (daily.size > 60) 2.dp.toPx() else 4.dp.toPx()
        daily.forEach { p -> drawCircle(moodColor(p.average), r, Offset(x(p.date), y(p.average))) }

        val labels = if (daily.size == 1) listOf(first) else listOf(first, last)
        labels.forEachIndexed { i, d ->
            val t = measurer.measure(d.format(fmt), labelStyle)
            val lx = when {
                labels.size == 1 -> x(d) - t.size.width / 2f
                i == 0 -> left
                else -> left + w - t.size.width
            }
            drawText(t, topLeft = Offset(lx, size.height - t.size.height))
        }
    }
}

/**
 * Vertical bar chart. [values] may contain NaN for "no data". Bars are colored with [barColor].
 */
@Composable
fun BarChart(
    values: List<Float>,
    labels: List<String>,
    maxValue: Float,
    barColor: (index: Int, value: Float) -> Color,
    modifier: Modifier = Modifier,
    valueFormat: (Float) -> String = { if (it == it.toInt().toFloat()) it.toInt().toString() else "%.1f".format(it) },
    height: Int = 180,
) {
    val measurer = rememberTextMeasurer()
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val track = MaterialTheme.colorScheme.surfaceVariant
    val labelStyle = TextStyle(fontSize = 10.sp, color = labelColor, textAlign = TextAlign.Center)
    val valueStyle = TextStyle(fontSize = 10.sp, color = labelColor, fontWeight = FontWeight.SemiBold)

    Canvas(modifier.fillMaxWidth().height(height.dp)) {
        val bottom = 18.dp.toPx(); val top = 16.dp.toPx()
        val n = values.size.coerceAtLeast(1)
        val slot = size.width / n
        val barW = slot * 0.62f
        val h = size.height - top - bottom
        values.forEachIndexed { i, v ->
            val cx = slot * i + slot / 2f
            drawRoundRect(track, Offset(cx - barW / 2, top), Size(barW, h), CornerRadius(6f, 6f))
            if (!v.isNaN() && v > 0f && maxValue > 0f) {
                val bh = h * (v / maxValue).coerceIn(0f, 1f)
                drawRoundRect(barColor(i, v), Offset(cx - barW / 2, top + h - bh), Size(barW, bh), CornerRadius(6f, 6f))
                val t = measurer.measure(valueFormat(v), valueStyle)
                drawText(t, topLeft = Offset(cx - t.size.width / 2f, top + h - bh - t.size.height))
            }
            val l = measurer.measure(labels.getOrElse(i) { "" }, labelStyle)
            drawText(l, topLeft = Offset(cx - l.size.width / 2f, size.height - l.size.height))
        }
    }
}

/** Horizontal diverging bars: how much each tag moves mood above or below the overall average. */
@Composable
fun DivergingBars(items: List<Triple<String, Float, String>>, modifier: Modifier = Modifier) {
    val maxAbs = (items.maxOfOrNull { abs(it.second) } ?: 1f).coerceAtLeast(0.5f)
    val pos = moodColor(9); val neg = moodColor(2)
    Column(modifier.fillMaxWidth()) {
        items.forEach { (label, delta, trailing) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(84.dp), maxLines = 1)
                Row(Modifier.weight(1f).height(16.dp)) {
                    // negative half
                    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.CenterEnd) {
                        if (delta < 0) Box(
                            Modifier.fillMaxWidth(abs(delta) / maxAbs).fillMaxHeight()
                                .background(neg, RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp))
                        )
                    }
                    Box(Modifier.width(1.dp).fillMaxHeight().background(MaterialTheme.colorScheme.outline))
                    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
                        if (delta > 0) Box(
                            Modifier.fillMaxWidth(delta / maxAbs).fillMaxHeight()
                                .background(pos, RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                        )
                    }
                }
                Text(
                    trailing,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.width(72.dp).padding(start = 6.dp),
                    maxLines = 1,
                )
            }
        }
    }
}

/** Month calendar, each day tinted by that day's average mood. */
@Composable
fun MoodCalendar(dayAverages: Map<LocalDate, Float>, modifier: Modifier = Modifier) {
    var month by remember { mutableStateOf(YearMonth.now()) }
    val empty = MaterialTheme.colorScheme.surfaceVariant
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { month = month.minusMonths(1) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous month")
            }
            Text(
                month.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
            )
            IconButton(onClick = { month = month.plusMonths(1) }, enabled = month < YearMonth.now()) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next month")
            }
        }
        Row(Modifier.fillMaxWidth()) {
            DayOfWeek.entries.forEach {
                Text(
                    it.name.take(1), modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        val offset = month.atDay(1).dayOfWeek.value - 1
        val days = month.lengthOfMonth()
        val cells = offset + days
        val rows = (cells + 6) / 7
        for (r in 0 until rows) {
            Row(Modifier.fillMaxWidth()) {
                for (c in 0 until 7) {
                    val dayNum = r * 7 + c - offset + 1
                    Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp), contentAlignment = Alignment.Center) {
                        if (dayNum in 1..days) {
                            val avg = dayAverages[month.atDay(dayNum)]
                            Box(
                                Modifier.fillMaxWidth().fillMaxHeight()
                                    .background(avg?.let { moodColor(it) } ?: empty, RoundedCornerShape(6.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "$dayNum",
                                    fontSize = 11.sp,
                                    color = if (avg != null) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (avg != null) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("1", style = MaterialTheme.typography.labelSmall)
            (1..10).forEach { Box(Modifier.padding(horizontal = 1.dp).width(14.dp).height(8.dp).background(moodColor(it), RoundedCornerShape(2.dp))) }
            Text("10", style = MaterialTheme.typography.labelSmall)
        }
    }
}
