package app.moodlog.data

import app.moodlog.sync.SyncProvider
import kotlinx.coroutines.flow.Flow

/**
 * Offline-first repository. All reads and writes go to Room; a [SyncProvider]
 * (currently a no-op) can push and pull changes in the background.
 */
class MoodRepository(
    private val dao: MoodDao,
    private val tagDao: TagDao,
    private val sync: SyncProvider,
) {
    val entries: Flow<List<MoodEntry>> = dao.observeAll()

    val tags: Flow<List<Tag>> = tagDao.observeAll()

    suspend fun addTag(name: String) {
        val clean = name.replace(",", " ").trim()
        if (clean.isNotEmpty()) tagDao.insert(Tag(clean))
    }

    suspend fun deleteTag(name: String) = tagDao.delete(name)

    suspend fun get(id: String): MoodEntry? = dao.getById(id)

    suspend fun save(entry: MoodEntry) {
        dao.upsert(entry.copy(updatedAt = System.currentTimeMillis(), dirty = true))
    }

    suspend fun delete(entry: MoodEntry) {
        dao.upsert(entry.copy(deleted = true, updatedAt = System.currentTimeMillis(), dirty = true))
    }

    /** Adds about two months of realistic-looking demo entries so the charts have something to show. */
    suspend fun addSampleData() {
        val rnd = java.util.Random(42)
        val tags = listOf("Work", "Exercise", "Friends", "Family", "Sleep", "Outdoors", "Stress", "Hobby")
        val boost = mapOf("Exercise" to 1.2, "Friends" to 1.0, "Outdoors" to 0.8, "Hobby" to 0.6, "Stress" to -1.8, "Work" to -0.5)
        val now = java.time.LocalDate.now()
        val zone = java.time.ZoneId.systemDefault()
        val list = mutableListOf<MoodEntry>()
        for (d in 0 until 60) {
            val day = now.minusDays(d.toLong())
            if (rnd.nextInt(10) == 0) continue
            repeat(1 + rnd.nextInt(2)) { k ->
                val chosen = tags.filter { rnd.nextInt(4) == 0 }
                var mood = 6.0 + 1.2 * kotlin.math.sin(d / 9.0) + rnd.nextGaussian() * 1.1
                if (day.dayOfWeek.value >= 6) mood += 0.7
                chosen.forEach { mood += boost[it] ?: 0.0 }
                val hour = if (k == 0) 8 + rnd.nextInt(5) else 17 + rnd.nextInt(5)
                val r = Math.round(mood).toInt().coerceIn(1, 10)
                val pool = Emotions.all.filter { it.level == 2 && when {
                    r >= 7 -> it.core.name in setOf("Happy", "Surprised")
                    r >= 5 -> it.core.name in setOf("Happy", "Bad", "Surprised")
                    else -> it.core.name in setOf("Sad", "Fearful", "Angry", "Bad")
                } }
                list += MoodEntry(
                    id = "sample-$d-$k",
                    emotion = pool[rnd.nextInt(pool.size)].id,
                    rating = Math.round(mood).toInt().coerceIn(1, 10),
                    note = if (rnd.nextInt(3) == 0) "Sample entry" else "",
                    tags = MoodEntry.joinTags(chosen),
                    timestamp = day.atTime(hour, rnd.nextInt(60)).atZone(zone).toInstant().toEpochMilli(),
                )
            }
        }
        dao.upsertAll(list)
    }

    suspend fun deleteSampleData() = dao.deleteSamples()

    suspend fun allForExport(): List<MoodEntry> = dao.getAll()

    /** Imports entries, keeping whichever version of each entry was edited most recently. */
    suspend fun import(entries: List<MoodEntry>): Int {
        var changed = 0
        val toWrite = entries.filter { incoming ->
            val existing = dao.getById(incoming.id)
            (existing == null || incoming.updatedAt > existing.updatedAt).also { if (it) changed++ }
        }.map { it.copy(dirty = true) }
        dao.upsertAll(toWrite)
        return changed
    }

    suspend fun syncNow(): SyncProvider.Result {
        if (!sync.isConfigured) return SyncProvider.Result.NotConfigured
        val local = dao.getDirty()
        val result = sync.sync(local)
        if (result is SyncProvider.Result.Success) {
            dao.markClean(local.map { it.id })
            if (result.remoteChanges.isNotEmpty()) import(result.remoteChanges)
            dao.markClean(result.remoteChanges.map { it.id })
            dao.purgeSyncedTombstones()
        }
        return result
    }
}
