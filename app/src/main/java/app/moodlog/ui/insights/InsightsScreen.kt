package app.moodlog.ui.insights

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.moodlog.data.MoodStats
import app.moodlog.data.StatsRange
import app.moodlog.ui.MoodViewModel
import app.moodlog.ui.charts.BarChart
import app.moodlog.ui.charts.DivergingBars
import app.moodlog.ui.charts.MoodCalendar
import app.moodlog.ui.charts.TrendChart
import app.moodlog.ui.theme.moodColor
import app.moodlog.ui.theme.moodEmoji

@Composable
fun InsightsScreen(vm: MoodViewModel) {
    val stats by vm.stats.collectAsState()
    val range by vm.range.collectAsState()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Insights", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatsRange.entries.forEach { r ->
                FilterChip(selected = r == range, onClick = { vm.range.value = r }, label = { Text(r.label) })
            }
        }

        val s = stats ?: return@Column
        if (s.count == 0) {
            Text(
                "No entries in this period yet. Log a few moods and your charts will appear here.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (s.dayAverages.isNotEmpty()) Section("Mood calendar") { MoodCalendar(s.dayAverages) }
            return@Column
        }

        SummaryGrid(s)

        Section("Mood over time", "Dots are daily averages, the line is the 7-day rolling average") {
            TrendChart(s.daily, s.rolling)
        }

        Section("Mood calendar") { MoodCalendar(s.dayAverages) }

        Section("Rating distribution", "How often you gave each rating") {
            BarChart(
                values = s.distribution.map { it.toFloat() },
                labels = (1..10).map { "$it" },
                maxValue = (s.distribution.maxOrNull() ?: 1).toFloat(),
                barColor = { i, _ -> moodColor(i + 1) },
            )
        }

        Section("By day of week", "Average mood for each weekday") {
            BarChart(
                values = s.byWeekday.toList(),
                labels = MoodStats.WEEKDAY_LABELS,
                maxValue = 10f,
                barColor = { _, v -> moodColor(v) },
            )
        }

        Section("By time of day", "Night 22 to 5, morning 5 to 12, afternoon 12 to 17, evening 17 to 22") {
            BarChart(
                values = s.byTimeOfDay.toList(),
                labels = MoodStats.TIME_OF_DAY_LABELS,
                maxValue = 10f,
                barColor = { _, v -> moodColor(v) },
            )
        }

        if (s.tagImpacts.isNotEmpty()) {
            Section("What lifts or lowers your mood", "Average mood with each tag compared to your overall average") {
                DivergingBars(
                    s.tagImpacts.take(12).map { t ->
                        Triple(t.tag, t.delta, "%+.1f (%d×)".format(t.delta, t.count))
                    }
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SummaryGrid(s: MoodStats) {
    val change = s.changeVsPrevious
    val tiles = listOf(
        Tile("Average", "%.1f".format(s.average), moodEmoji(Math.round(s.average).coerceIn(1, 10)), moodColor(s.average)),
        Tile("Entries", "${s.count}", "in ${s.daily.size} days"),
        Tile("Median", "%.1f".format(s.median)),
        Tile("Range", "${s.worst} – ${s.best}", "lowest – highest"),
        Tile(
            "vs previous period",
            change?.let { "%+.1f".format(it) } ?: "–",
            if (change == null) "not enough data" else if (change >= 0) "better" else "lower",
            change?.let { if (it >= 0) moodColor(9) else moodColor(2) },
        ),
        Tile("Volatility", "%.1f".format(s.stdDev), "std. deviation"),
        Tile("Current streak", "${s.currentStreak} d", "days in a row logged"),
        Tile("Longest streak", "${s.longestStreak} d"),
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        tiles.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { t -> StatTile(t, Modifier.weight(1f)) }
            }
        }
    }
}

private data class Tile(val label: String, val value: String, val sub: String? = null, val accent: Color? = null)

@Composable
private fun StatTile(t: Tile, modifier: Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
        Column(Modifier.padding(12.dp).fillMaxWidth()) {
            Text(t.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                t.value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = t.accent ?: MaterialTheme.colorScheme.onSurface,
            )
            t.sub?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

@Composable
private fun Section(title: String, subtitle: String? = null, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}
