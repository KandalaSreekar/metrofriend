package com.sreekar.locationtracker.data

/** App-level model. The UI only ever sees this, never Firestore types. */
data class Item(
    val id: String,
    val title: String,
    val done: Boolean,
    val createdAt: Long,
)

/** Firestore storage shape. Needs a no-arg constructor and default values. */
data class ItemDocument(
    val title: String = "",
    val done: Boolean = false,
    val createdAt: Long = 0L,
)
