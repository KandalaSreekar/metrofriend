package com.sreekar.locationtracker.data

import kotlinx.coroutines.flow.Flow

/** The only way the app touches stored items. Keep backend details out of this interface. */
interface ItemRepository {
    fun observeItems(): Flow<List<Item>>
    suspend fun add(title: String)
    suspend fun update(item: Item)
    suspend fun delete(id: String)
}
