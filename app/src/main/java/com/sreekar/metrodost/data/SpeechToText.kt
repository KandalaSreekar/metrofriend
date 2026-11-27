package com.sreekar.metrodost.data

interface SpeechToText {
    fun start(onResult: (String) -> Unit, onError: (String) -> Unit)
    fun stop()
    fun cancel()
}
