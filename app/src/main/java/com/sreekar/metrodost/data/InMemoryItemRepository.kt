package com.sreekar.metrodost.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

class InMemoryItemRepository(initial: List<Item> = emptyList()) : ItemRepository {
    private val items = MutableStateFlow(initial.sortedByDescending { it.createdAt })

    override fun observeItems(): Flow<List<Item>> = items.asStateFlow()

    override suspend fun add(title: String) {
        val item = Item(id = UUID.randomUUID().toString(), title = title, done = false, createdAt = System.currentTimeMillis())
        items.update { listOf(item) + it }
    }

    override suspend fun update(item: Item) {
        items.update { list -> list.map { if (it.id == item.id) item else it } }
    }

    override suspend fun delete(id: String) {
        items.update { list -> list.filterNot { it.id == id } }
    }

    companion object {
        fun withSampleItems(now: Long = System.currentTimeMillis()): InMemoryItemRepository = InMemoryItemRepository(
            listOf(
                Item(id = "sample-1", title = "Ameerpet to HITEC City", done = false, createdAt = now),
                Item(id = "sample-2", title = "Top up metro card", done = true, createdAt = now - 60_000),
                Item(id = "sample-3", title = "Check last train from MGBS", done = false, createdAt = now - 120_000),
            ),
        )
    }
}
