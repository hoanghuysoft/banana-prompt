package com.techfox.bananaprompt.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.techfox.bananaprompt.data.Prompt
import com.techfox.bananaprompt.data.PromptRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    val featuredPrompts: List<Prompt> = emptyList(),
    val pinnedPrompts: List<Prompt> = emptyList(),
    val regularPrompts: List<Prompt> = emptyList(),
    val pinnedPromptIds: Set<String> = emptySet(),
    val sortOption: SortOption = SortOption.LatestFirst
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val _sortOption = MutableStateFlow(SortOption.LatestFirst)
    val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()

    private val promptsFlow = PromptRepository.observePrompts(application)
    private val pinnedIdsFlow = PromptRepository.observePinnedPromptIds(application)

    val uiState: StateFlow<HomeUiState> = combine(
        promptsFlow,
        pinnedIdsFlow,
        _sortOption
    ) { prompts, pinnedIds, sortOption ->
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
            featuredPrompts = featured,
            pinnedPrompts = pinned,
            regularPrompts = regular,
            pinnedPromptIds = pinnedIds,
            sortOption = sortOption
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
