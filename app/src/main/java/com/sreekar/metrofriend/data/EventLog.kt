package com.sreekar.metrofriend.data

import kotlinx.coroutines.flow.StateFlow

data class LogEntry(val timeMillis: Long, val kind: String, val message: String)

interface EventLog {
    val entries: StateFlow<List<LogEntry>>
    fun add(kind: String, message: String)
    fun clear()
}
