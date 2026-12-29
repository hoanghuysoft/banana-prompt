package com.techfox.bananaprompt.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.techfox.bananaprompt.data.Prompt
import com.techfox.bananaprompt.data.PromptRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

enum class SortOption(val displayName: String) {
    LatestFirst("Latest first"),
    OldestFirst("Oldest first"),
    NameAscending("Name (A-Z)"),
    NameDescending("Name (Z-A)"),
    MostCopiedFirst("Most copied first")
}

data class HomeUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val featuredPrompts: List<Prompt> = emptyList(),
    val pinnedPrompts: List<Prompt> = emptyList(),
    val regularPrompts: List<Prompt> = emptyList(),
    val pinnedPromptIds: Set<String> = emptySet(),
    val sortOption: SortOption = SortOption.LatestFirst
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val _sortOption = MutableStateFlow(SortOption.LatestFirst)
    val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()

    private val _loadError = MutableStateFlow<String?>(null)

    private val promptsFlow = PromptRepository.observePrompts(application)
        .catch { e ->
            Log.e("HomeViewModel", "Failed to observe prompts", e)
            _loadError.value = e.message ?: e::class.java.simpleName
            emit(emptyList())
        }

    private val pinnedIdsFlow = PromptRepository.observePinnedPromptIds(application)
        .catch { e ->
            Log.e("HomeViewModel", "Failed to observe pinned prompt IDs", e)
            emit(emptySet())
        }

    val uiState: StateFlow<HomeUiState> = combine(
        promptsFlow,
        pinnedIdsFlow,
        _sortOption,
        _loadError,
    ) { prompts, pinnedIds, sortOption, loadError ->
        val sorted = when (sortOption) {
            SortOption.LatestFirst -> prompts.sortedByDescending {
                try {
                    LocalDateTime.parse(it.createdDate, DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                } catch (_: Exception) {
                    LocalDateTime.MIN
                }
            }
            SortOption.OldestFirst -> prompts.sortedBy {
                try {
                    LocalDateTime.parse(it.createdDate, DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                } catch (_: Exception) {
                    LocalDateTime.MAX
                }
            }
            SortOption.NameAscending -> prompts.sortedBy { it.title.lowercase() }
            SortOption.NameDescending -> prompts.sortedByDescending { it.title.lowercase() }
            SortOption.MostCopiedFirst -> prompts.sortedByDescending { it.copyCount }
        }

        val featured = sorted.filter { it.copyCount >= 10 }
            .sortedByDescending { it.copyCount }
            .take(5)

        val pinned = sorted.filter { pinnedIds.contains(it.id) }

        val excluded = (featured + pinned).toSet()
        val regular = if (excluded.isEmpty()) sorted else sorted - excluded

        HomeUiState(
            isLoading = false,
            errorMessage = loadError,
            featuredPrompts = featured,
            pinnedPrompts = pinned,
            regularPrompts = regular,
            pinnedPromptIds = pinnedIds,
            sortOption = sortOption
        )
    }.catch { e ->
        Log.e("HomeViewModel", "Failed to build HomeUiState", e)
        emit(
            HomeUiState(
                isLoading = false,
                errorMessage = e.message ?: e::class.java.simpleName,
            )
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        HomeUiState(isLoading = true)
    )

    fun setSortOption(option: SortOption) {
        _sortOption.value = option
    }

    fun togglePin(prompt: Prompt) {
        viewModelScope.launch {
            val currentPinned = uiState.value.pinnedPromptIds
            val updated = if (currentPinned.contains(prompt.id)) {
                currentPinned - prompt.id
            } else if (currentPinned.size < 10) {
                currentPinned + prompt.id
            } else {
                currentPinned
            }
            PromptRepository.savePinnedPromptIds(getApplication(), updated)
        }
    }
}
