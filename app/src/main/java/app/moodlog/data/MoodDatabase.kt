package app.moodlog.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [MoodEntry::class, Tag::class], version = 2, exportSchema = true)
abstract class MoodDatabase : RoomDatabase() {
    abstract fun moodDao(): MoodDao
    abstract fun tagDao(): TagDao

    companion object {
        /** v2: emotion on each entry, and a table of saved tags. */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE mood_entries ADD COLUMN emotion TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE TABLE IF NOT EXISTS tags (name TEXT NOT NULL, PRIMARY KEY(name))")
                seedTags(db)
            }
        }

        private fun seedTags(db: SupportSQLiteDatabase) {
            DEFAULT_TAGS.forEach { db.execSQL("INSERT OR IGNORE INTO tags (name) VALUES (?)", arrayOf(it)) }
        }

        fun build(context: Context): MoodDatabase =
            Room.databaseBuilder(context, MoodDatabase::class.java, "moodlog.db")
                .addMigrations(MIGRATION_1_2)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) = seedTags(db)
                })
                .build()
    }
}
