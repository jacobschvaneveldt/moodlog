package app.moodlog.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * One mood check-in.
 *
 * The table is designed so cloud sync can be added later without a migration:
 *  - [id] is a UUID, so entries created on different devices never collide.
 *  - [updatedAt] lets a sync engine resolve conflicts (last write wins).
 *  - [deleted] is a soft-delete tombstone, so deletions can be pushed to the cloud.
 *  - [dirty] marks rows changed locally since the last successful sync.
 */
@Entity(
    tableName = "mood_entries",
    indices = [Index("timestamp"), Index("dirty")]
)
data class MoodEntry(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    /** Mood rating, 1 (worst) to 10 (best). */
    val rating: Int,
    val note: String = "",
    /** Feelings-wheel path, e.g. "Fearful/Scared/Helpless". Empty for older entries. */
    @ColumnInfo(defaultValue = "")
    val emotion: String = "",
    /** Comma-separated tags, e.g. "Work,Exercise". */
    val tags: String = "",
    /** When the mood was felt, epoch millis. */
    val timestamp: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deleted: Boolean = false,
    val dirty: Boolean = true,
) {
    val tagList: List<String>
        get() = tags.split(',').map { it.trim() }.filter { it.isNotEmpty() }

    companion object {
        fun joinTags(tags: Collection<String>): String = tags.joinToString(",") { it.replace(",", " ").trim() }
    }
}
