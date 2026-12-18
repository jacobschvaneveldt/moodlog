package app.moodlog.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** A saved tag the user can attach to entries. Deleting one doesn't change past entries. */
@Entity(tableName = "tags")
data class Tag(@PrimaryKey val name: String)

@Dao
interface TagDao {
    @Query("SELECT * FROM tags ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<Tag>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(tag: Tag)

    @Query("DELETE FROM tags WHERE name = :name")
    suspend fun delete(name: String)
}

val DEFAULT_TAGS = listOf(
    "Work", "Exercise", "Friends", "Family", "Sleep", "Outdoors",
    "Stress", "Hobby", "Food", "Health", "Partner", "Rest",
)
