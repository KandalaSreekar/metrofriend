package com.sreekar.locationtracker.ui.items

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sreekar.locationtracker.data.Item
import com.sreekar.locationtracker.data.ItemRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ItemsUiState(val loading: Boolean = true, val items: List<Item> = emptyList())

class ItemsViewModel(private val repository: ItemRepository) : ViewModel() {

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    val state: StateFlow<ItemsUiState> = repository.observeItems()
        .map { ItemsUiState(loading = false, items = it) }
        .catch { _error.value = it.message; emit(ItemsUiState(loading = false)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ItemsUiState())

    fun add(title: String) = run { repository.add(title.trim()) }
    fun rename(item: Item, title: String) = run { repository.update(item.copy(title = title.trim())) }
    fun toggle(item: Item) = run { repository.update(item.copy(done = !item.done)) }
    fun delete(item: Item) = run { repository.delete(item.id) }
    fun clearError() { _error.value = null }

    private fun run(block: suspend () -> Unit) {
        viewModelScope.launch {
            try { block() } catch (e: Exception) { _error.value = e.message ?: e.javaClass.simpleName }
        }
    }
}
