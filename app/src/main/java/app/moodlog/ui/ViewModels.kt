package app.moodlog.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.moodlog.data.MoodEntry
import app.moodlog.data.MoodRepository
import app.moodlog.data.MoodStats
import app.moodlog.data.StatsRange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MoodViewModel(val repository: MoodRepository) : ViewModel() {

    val entries: StateFlow<List<MoodEntry>?> =
        repository.entries.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val range = MutableStateFlow(StatsRange.MONTH)

    val stats: StateFlow<MoodStats?> =
        combine(repository.entries, range) { list, r -> MoodStats.compute(list, r) }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun save(entry: MoodEntry) = viewModelScope.launch { repository.save(entry) }

    fun delete(entry: MoodEntry) = viewModelScope.launch { repository.delete(entry) }

    suspend fun get(id: String): MoodEntry? = repository.get(id)

    companion object {
        fun factory(repository: MoodRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { MoodViewModel(repository) }
        }
    }
}
