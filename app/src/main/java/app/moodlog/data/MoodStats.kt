package app.moodlog.data

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.sqrt

enum class StatsRange(val label: String, val days: Long?) {
    WEEK("7D", 7), MONTH("30D", 30), QUARTER("90D", 90), YEAR("1Y", 365), ALL("All", null)
}

data class DailyPoint(val date: LocalDate, val average: Float, val count: Int)

data class TagImpact(val tag: String, val average: Float, val count: Int, val delta: Float)

data class MoodStats(
    val count: Int,
    val average: Float,
    val median: Float,
    val stdDev: Float,
    val best: Int,
    val worst: Int,
    /** Average of this range minus average of the preceding range of the same length (null if no data). */
    val changeVsPrevious: Float?,
    val currentStreak: Int,
    val longestStreak: Int,
    val daily: List<DailyPoint>,
    /** 7-day rolling average aligned with [daily]. */
    val rolling: List<Float>,
    /** Count of entries per rating, index 0 = rating 1. */
    val distribution: IntArray,
    /** Average per weekday, Monday first; NaN where no data. */
    val byWeekday: FloatArray,
    /** Average per part of day: night, morning, afternoon, evening; NaN where no data. */
    val byTimeOfDay: FloatArray,
    val tagImpacts: List<TagImpact>,
    /** Average per calendar day across the whole history, for the heatmap. */
    val dayAverages: Map<LocalDate, Float>,
) {
    companion object {
        val TIME_OF_DAY_LABELS = listOf("Night", "Morning", "Afternoon", "Evening")

        fun compute(
            all: List<MoodEntry>,
            range: StatsRange,
            zone: ZoneId = ZoneId.systemDefault(),
            today: LocalDate = LocalDate.now(zone),
        ): MoodStats {
            fun dateOf(e: MoodEntry) = Instant.ofEpochMilli(e.timestamp).atZone(zone).toLocalDate()

            val start: LocalDate? = range.days?.let { today.minusDays(it - 1) }
            val inRange = if (start == null) all else all.filter { !dateOf(it).isBefore(start) }

            val previousAvg = range.days?.let { d ->
                val prevStart = start!!.minusDays(d)
                all.filter { val dt = dateOf(it); !dt.isBefore(prevStart) && dt.isBefore(start) }
                    .takeIf { it.isNotEmpty() }?.map { it.rating }?.average()?.toFloat()
            }

            val ratings = inRange.map { it.rating }.sorted()
            val avg = if (ratings.isEmpty()) 0f else ratings.average().toFloat()
            val median = when {
                ratings.isEmpty() -> 0f
                ratings.size % 2 == 1 -> ratings[ratings.size / 2].toFloat()
                else -> (ratings[ratings.size / 2 - 1] + ratings[ratings.size / 2]) / 2f
            }
            val std = if (ratings.size < 2) 0f else
                sqrt(ratings.sumOf { (it - avg).toDouble().let { d -> d * d } } / ratings.size).toFloat()

            val byDay = inRange.groupBy(::dateOf).toSortedMap()
            val daily = byDay.map { (d, es) -> DailyPoint(d, es.map { it.rating }.average().toFloat(), es.size) }
            val rolling = daily.map { p ->
                val window = daily.filter { !it.date.isAfter(p.date) && it.date.isAfter(p.date.minusDays(7)) }
                window.map { it.average }.average().toFloat()
            }

            val dist = IntArray(10)
            inRange.forEach { dist[(it.rating - 1).coerceIn(0, 9)]++ }

            val weekdaySum = FloatArray(7); val weekdayN = IntArray(7)
            val todSum = FloatArray(4); val todN = IntArray(4)
            inRange.forEach { e ->
                val z = Instant.ofEpochMilli(e.timestamp).atZone(zone)
                val w = z.dayOfWeek.value - 1
                weekdaySum[w] += e.rating; weekdayN[w]++
                val t = when (z.hour) { in 5..11 -> 1; in 12..16 -> 2; in 17..21 -> 3; else -> 0 }
                todSum[t] += e.rating; todN[t]++
            }
            val byWeekday = FloatArray(7) { if (weekdayN[it] == 0) Float.NaN else weekdaySum[it] / weekdayN[it] }
            val byTod = FloatArray(4) { if (todN[it] == 0) Float.NaN else todSum[it] / todN[it] }

            val tagImpacts = inRange.flatMap { e -> e.tagList.map { it to e.rating } }
                .groupBy({ it.first }, { it.second })
                .map { (tag, rs) -> TagImpact(tag, rs.average().toFloat(), rs.size, rs.average().toFloat() - avg) }
                .sortedByDescending { it.delta }

            val allDays = all.map(::dateOf).toSortedSet()
            var longest = 0; var run = 0; var prev: LocalDate? = null
            for (d in allDays) {
                run = if (prev != null && prev.plusDays(1) == d) run + 1 else 1
                longest = maxOf(longest, run); prev = d
            }
            var current = 0
            var cursor = if (today in allDays) today else today.minusDays(1)
            while (cursor in allDays) { current++; cursor = cursor.minusDays(1) }

            val dayAverages = all.groupBy(::dateOf).mapValues { (_, es) -> es.map { it.rating }.average().toFloat() }

            return MoodStats(
                count = inRange.size,
                average = avg,
                median = median,
                stdDev = std,
                best = ratings.maxOrNull() ?: 0,
                worst = ratings.minOrNull() ?: 0,
                changeVsPrevious = if (previousAvg != null && ratings.isNotEmpty()) avg - previousAvg else null,
                currentStreak = current,
                longestStreak = longest,
                daily = daily,
                rolling = rolling,
                distribution = dist,
                byWeekday = byWeekday,
                byTimeOfDay = byTod,
                tagImpacts = tagImpacts,
                dayAverages = dayAverages,
            )
        }

        val WEEKDAY_LABELS = DayOfWeek.entries.map { it.name.take(3).lowercase().replaceFirstChar(Char::uppercase) }
    }
}
