package com.sreekar.metrofriend.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

class FileEventLog(
    private val file: File,
    private val clock: () -> Long = System::currentTimeMillis,
) : EventLog {
    private val lock = Any()
    private val _entries = MutableStateFlow(prune(load()))
    override val entries: StateFlow<List<LogEntry>> = _entries.asStateFlow()

    init {
        rewrite(_entries.value)
    }

    override fun add(kind: String, message: String) {
        synchronized(lock) {
            val entry = LogEntry(clock(), clean(kind), clean(message))
            val updated = _entries.value + entry
            if (updated.size > MAX_ENTRIES + PRUNE_SLACK) {
                val pruned = prune(updated)
                rewrite(pruned)
                _entries.value = pruned
            } else {
                runCatching { file.appendText(encode(entry)) }
                _entries.value = updated
            }
        }
    }

    override fun clear() {
        synchronized(lock) {
            rewrite(emptyList())
            _entries.value = emptyList()
        }
    }

    private fun prune(list: List<LogEntry>): List<LogEntry> {
        val oldest = clock() - MAX_AGE_MS
        return list.filter { it.timeMillis >= oldest }.takeLast(MAX_ENTRIES)
    }

    private fun load(): List<LogEntry> = runCatching {
        if (!file.exists()) return@runCatching emptyList()
        file.readLines().mapNotNull { line ->
            val parts = line.split('\t', limit = 3)
            val time = parts.getOrNull(0)?.toLongOrNull() ?: return@mapNotNull null
            if (parts.size < 3) return@mapNotNull null
            LogEntry(time, parts[1], parts[2])
        }
    }.getOrDefault(emptyList())

    private fun rewrite(list: List<LogEntry>) {
        runCatching { file.writeText(list.joinToString("") { encode(it) }) }
    }

    private fun encode(entry: LogEntry) = "${entry.timeMillis}\t${entry.kind}\t${entry.message}\n"

    private fun clean(text: String) = text.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ')

    companion object {
        const val MAX_ENTRIES = 1000
        const val MAX_AGE_MS = 3L * 24 * 60 * 60 * 1000
        private const val PRUNE_SLACK = 200
    }
}
