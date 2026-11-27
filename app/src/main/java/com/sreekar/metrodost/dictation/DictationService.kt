package com.sreekar.metrodost.dictation

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import android.widget.Toast
import com.sreekar.metrodost.data.AndroidSpeechToText
import com.sreekar.metrodost.data.SpeechToText

class DictationService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private val refreshRunnable = Runnable { refreshBubble() }
    private lateinit var bubble: DictationBubble
    private lateinit var speech: SpeechToText
    private var listening = false
    private var target: AccessibilityNodeInfo? = null

    override fun onServiceConnected() {
        bubble = DictationBubble(this, ::onBubbleTap)
        speech = AndroidSpeechToText(this)
        refreshBubble()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        handler.removeCallbacks(refreshRunnable)
        handler.postDelayed(refreshRunnable, REFRESH_DELAY_MS)
    }

    override fun onInterrupt() {
        stopDictation()
    }

    override fun onDestroy() {
        handler.removeCallbacks(refreshRunnable)
        if (::speech.isInitialized) speech.cancel()
        if (::bubble.isInitialized) bubble.hide()
        super.onDestroy()
    }

    private fun refreshBubble() {
        val keyboard = keyboardBounds()
        val field = focusedTextField()
        if (keyboard != null && (field != null || listening)) {
            bubble.showAbove(keyboard)
        } else {
            if (listening) stopDictation()
            bubble.hide()
        }
    }

    private fun keyboardBounds(): Rect? {
        val window = windows.firstOrNull { it.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD } ?: return null
        return Rect().also { window.getBoundsInScreen(it) }.takeIf { !it.isEmpty }
    }

    private fun focusedTextField(): AccessibilityNodeInfo? =
        findFocus(AccessibilityNodeInfo.FOCUS_INPUT)?.takeIf { it.isEditable && !it.isPassword }

    private fun onBubbleTap() {
        if (listening) {
            speech.stop()
            return
        }
        if (!DictationSetup.hasMicrophonePermission(this)) {
            toast("Open MetroDost and allow the microphone to dictate.")
            return
        }
        val field = focusedTextField() ?: return
        target = field
        listening = true
        bubble.setListening(true)
        speech.start(
            onResult = { text ->
                finishDictation()
                insert(text)
            },
            onError = { message ->
                finishDictation()
                toast(message)
            },
        )
    }

    private fun stopDictation() {
        if (::speech.isInitialized) speech.cancel()
        finishDictation()
    }

    private fun finishDictation() {
        listening = false
        if (::bubble.isInitialized) bubble.setListening(false)
    }

    private fun insert(spoken: String) {
        val node = focusedTextField() ?: target?.takeIf { it.refresh() && it.isEditable }
        target = null
        if (node == null) {
            toast("The text box closed before dictation finished.")
            return
        }
        val current = if (node.isShowingHintText) "" else node.text?.toString().orEmpty()
        val result = TextInsertion.insert(current, node.textSelectionStart, node.textSelectionEnd, spoken)
        val setText = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, result.text)
        }
        if (!node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, setText)) {
            toast("This text box does not accept dictation.")
            return
        }
        val selection = Bundle().apply {
            putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, result.cursor)
            putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, result.cursor)
        }
        node.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, selection)
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private companion object { const val REFRESH_DELAY_MS = 120L }
}
