package app.moodlog

import android.content.Context
import app.moodlog.data.MoodDatabase
import app.moodlog.data.MoodRepository
import app.moodlog.sync.NoOpSyncProvider
import app.moodlog.update.Updater

/** Tiny manual dependency container. */
class AppContainer(context: Context) {
    private val db = MoodDatabase.build(context)
    val repository = MoodRepository(db.moodDao(), db.tagDao(), NoOpSyncProvider)
    val updater = Updater(context.applicationContext)
}
