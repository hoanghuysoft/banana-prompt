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

data class SearchUiState(
    val query: String = "",
    val filteredPrompts: List<Prompt> = emptyList(),
    val trendingPrompts: List<Prompt> = emptyList(),
    val pinnedPromptIds: Set<String> = emptySet(),
    val isLoading: Boolean = false
)

class SearchViewModel(application: Application) : AndroidViewModel(application) {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val promptsFlow = PromptRepository.observePrompts(application)
    private val pinnedIdsFlow = PromptRepository.observePinnedPromptIds(application)

    val uiState: StateFlow<SearchUiState> = combine(
        promptsFlow,
        pinnedIdsFlow,
        _query
    ) { prompts, pinnedIds, query ->
        val filtered = if (query.isBlank()) {
            emptyList()
        } else {
            prompts.filter {
                it.title.contains(query, ignoreCase = true) ||
                        it.promptText.contains(query, ignoreCase = true)
            }
        }

        val trending = prompts
            .sortedWith(compareByDescending<Prompt> { it.openCount }.thenByDescending { it.copyCount })
            .take(5)

        SearchUiState(
            query = query,
            filteredPrompts = filtered,
            trendingPrompts = trending,
            pinnedPromptIds = pinnedIds,
            isLoading = false
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        SearchUiState(isLoading = true)
    )

    fun onQueryChange(newQuery: String) {
        _query.value = newQuery
    }

    fun clearQuery() {
        _query.value = ""
    }

    fun togglePin(prompt: Prompt) {
        viewModelScope.launch {
            val current = uiState.value.pinnedPromptIds
            val updated = if (current.contains(prompt.id)) {
                current - prompt.id
            } else if (current.size < 10) {
                current + prompt.id
            } else current
            PromptRepository.savePinnedPromptIds(getApplication(), updated)
        }
    }
}
