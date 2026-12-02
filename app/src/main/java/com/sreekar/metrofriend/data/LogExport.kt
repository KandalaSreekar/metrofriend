package com.sreekar.metrofriend.data

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object LogExport {
    private val LINE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
    private val FILE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmm")

    fun fileName(nowMillis: Long, zone: ZoneId): String =
        "metrofriend-log-${FILE_TIME.format(Instant.ofEpochMilli(nowMillis).atZone(zone))}.txt"

    fun render(entries: List<LogEntry>, header: List<String>, nowMillis: Long, zone: ZoneId): String = buildString {
        header.forEach { appendLine(it) }
        appendLine("Exported: ${LINE_TIME.format(Instant.ofEpochMilli(nowMillis).atZone(zone))} ($zone)")
        appendLine("Entries: ${entries.size}, oldest first")
        appendLine()
        entries.sortedBy { it.timeMillis }.forEach {
            appendLine("${LINE_TIME.format(Instant.ofEpochMilli(it.timeMillis).atZone(zone))}  ${it.kind.padEnd(KIND_WIDTH)}  ${it.message}")
        }
    }

    private const val KIND_WIDTH = 7
}
