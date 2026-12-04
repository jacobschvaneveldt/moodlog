package app.moodlog

import android.content.Context
import app.moodlog.data.MoodDatabase
import app.moodlog.data.MoodRepository
import app.moodlog.sync.NoOpSyncProvider

/** Tiny manual dependency container. */
class AppContainer(context: Context) {
    private val db = MoodDatabase.build(context)
    val repository = MoodRepository(db.moodDao(), NoOpSyncProvider)
}
