package com.sreekar.metrodost.dictation

data class InsertionResult(val text: String, val cursor: Int)

object TextInsertion {
    fun insert(current: String, selectionStart: Int, selectionEnd: Int, spoken: String): InsertionResult {
        val start = selectionStart.takeIf { it in 0..current.length } ?: current.length
        val end = selectionEnd.takeIf { it in start..current.length } ?: start
        val before = current.substring(0, start)
        val after = current.substring(end)
        val words = spoken.trim()
        val leadingSpace = if (before.isNotEmpty() && !before.last().isWhitespace()) " " else ""
        val trailingSpace = if (after.isNotEmpty() && !after.first().isWhitespace()) " " else ""
        val inserted = leadingSpace + words + trailingSpace
        return InsertionResult(text = before + inserted + after, cursor = before.length + leadingSpace.length + words.length)
    }
}
