package app.moodlog.sync

import app.moodlog.data.MoodEntry

/**
 * Seam for cloud sync. To add a backend (Firebase Firestore, Supabase, Google Drive app
 * data, ...), implement this interface and swap it in [app.moodlog.AppContainer].
 *
 * An implementation should upload [localChanges] (including soft-deleted tombstones) and
 * return every remote entry changed since the last sync. The repository merges them by
 * [MoodEntry.updatedAt] (last write wins).
 */
interface SyncProvider {
    val isConfigured: Boolean

    suspend fun sync(localChanges: List<MoodEntry>): Result

    sealed interface Result {
        data class Success(val remoteChanges: List<MoodEntry>) : Result
        data class Failure(val message: String) : Result
        data object NotConfigured : Result
    }
}

/** Default provider: the app is fully on-device until a real backend is plugged in. */
object NoOpSyncProvider : SyncProvider {
    override val isConfigured: Boolean = false
    override suspend fun sync(localChanges: List<MoodEntry>) = SyncProvider.Result.NotConfigured
}
