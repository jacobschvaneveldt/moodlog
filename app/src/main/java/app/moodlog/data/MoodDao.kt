package app.moodlog.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface MoodDao {
    @Query("SELECT * FROM mood_entries WHERE deleted = 0 ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<MoodEntry>>

    @Query("SELECT * FROM mood_entries WHERE deleted = 0 ORDER BY timestamp DESC")
    suspend fun getAll(): List<MoodEntry>

    @Query("SELECT * FROM mood_entries WHERE id = :id")
    suspend fun getById(id: String): MoodEntry?

    @Query("SELECT * FROM mood_entries WHERE dirty = 1")
    suspend fun getDirty(): List<MoodEntry>

    @Upsert
    suspend fun upsert(entry: MoodEntry)

    @Upsert
    suspend fun upsertAll(entries: List<MoodEntry>)

    @Query("UPDATE mood_entries SET dirty = 0 WHERE id IN (:ids)")
    suspend fun markClean(ids: List<String>)

    @Query("UPDATE mood_entries SET deleted = 1, dirty = 1, updatedAt = :now WHERE id LIKE 'sample-%'")
    suspend fun deleteSamples(now: Long = System.currentTimeMillis())

    @Query("DELETE FROM mood_entries WHERE deleted = 1 AND dirty = 0")
    suspend fun purgeSyncedTombstones()
}
