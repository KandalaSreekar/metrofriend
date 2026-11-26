package com.sreekar.locationtracker.data

import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/** Items live at users/{uid}/items/{itemId}. firestore.rules restricts each user to their own subtree. */
class FirestoreItemRepository(
    private val auth: AuthRepository,
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
) : ItemRepository {

    private fun collection(): CollectionReference {
        val uid = auth.currentUserId() ?: error("Not signed in")
        return db.collection("users").document(uid).collection("items")
    }

    override fun observeItems(): Flow<List<Item>> = callbackFlow {
        val registration = collection()
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val items = snapshot?.documents.orEmpty().mapNotNull { doc ->
                    doc.toObject(ItemDocument::class.java)?.let {
                        Item(id = doc.id, title = it.title, done = it.done, createdAt = it.createdAt)
                    }
                }
                trySend(items)
            }
        awaitClose { registration.remove() }
    }

    override suspend fun add(title: String) {
        collection().add(ItemDocument(title = title, done = false, createdAt = System.currentTimeMillis())).await()
    }

    override suspend fun update(item: Item) {
        collection().document(item.id)
            .set(ItemDocument(title = item.title, done = item.done, createdAt = item.createdAt))
            .await()
    }

    override suspend fun delete(id: String) {
        collection().document(id).delete().await()
    }
}
