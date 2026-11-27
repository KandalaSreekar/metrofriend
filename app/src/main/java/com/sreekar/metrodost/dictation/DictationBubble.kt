package com.sreekar.metrodost.dictation

import android.content.Context
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import com.sreekar.metrodost.R

class DictationBubble(private val context: Context, private val onTap: () -> Unit) {
    private val windowManager = context.getSystemService(WindowManager::class.java)
    private val density = context.resources.displayMetrics.density
    private val sizePx = (56 * density).toInt()
    private val marginPx = (16 * density).toInt()
    private val background = GradientDrawable().apply { shape = GradientDrawable.OVAL }
    private val view = FrameLayout(context).apply {
        this.background = this@DictationBubble.background
        elevation = 6 * density
        contentDescription = context.getString(R.string.bubble_start_dictation)
        isClickable = true
        setOnClickListener { onTap() }
        addView(
            ImageView(context).apply { setImageResource(R.drawable.ic_mic) },
            FrameLayout.LayoutParams((24 * density).toInt(), (24 * density).toInt(), Gravity.CENTER),
        )
    }
    private val params = WindowManager.LayoutParams(
        sizePx,
        sizePx,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT,
    ).apply { gravity = Gravity.TOP or Gravity.START }
    private var attached = false

    init {
        setListening(false)
    }

    fun showAbove(keyboard: Rect) {
        val screenWidth = context.resources.displayMetrics.widthPixels
        params.x = screenWidth - sizePx - marginPx
        params.y = (keyboard.top - sizePx - marginPx).coerceAtLeast(0)
        if (attached) {
            windowManager.updateViewLayout(view, params)
        } else {
            windowManager.addView(view, params)
            attached = true
        }
    }

    fun hide() {
        if (attached) {
            windowManager.removeView(view)
            attached = false
        }
    }

    fun setListening(listening: Boolean) {
        background.setColor(context.getColor(if (listening) R.color.bubble_listening else R.color.bubble_idle))
        view.contentDescription = context.getString(
            if (listening) R.string.bubble_stop_dictation else R.string.bubble_start_dictation,
        )
    }
}
