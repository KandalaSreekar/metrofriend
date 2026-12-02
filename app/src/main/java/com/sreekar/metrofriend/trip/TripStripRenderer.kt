package com.sreekar.metrofriend.trip

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withTranslation
import com.sreekar.metrofriend.R

object TripStripRenderer {
    private const val REMAINING_ALPHA = 90

    fun render(context: Context, strip: TripStrip, widthPx: Int, heightPx: Int): Bitmap {
        val density = context.resources.displayMetrics.density
        val night = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        val background = if (night) Color.rgb(32, 33, 36) else Color.WHITE
        val ink = if (night) Color.WHITE else Color.rgb(32, 33, 36)

        val bitmap = createBitmap(widthPx, heightPx)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val centerY = heightPx / 2f
        val trainRadius = heightPx / 2f - density
        val left = trainRadius + density
        val right = widthPx - trainRadius - density
        val total = strip.total.coerceAtLeast(1)
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeWidth = 5 * density
        val lineStart = paint.strokeWidth / 2
        fun x(stop: Int) = left + (right - left) * stop / total
        fun lineX(stop: Int) = if (stop == 0) lineStart else x(stop)
        var start = 0
        strip.legs.forEach { leg ->
            val end = start + leg.stops
            val color = leg.line.color.toInt()
            val passedEnd = strip.position.coerceIn(start, end)
            if (passedEnd > start) {
                paint.color = color
                canvas.drawLine(lineX(start), centerY, lineX(passedEnd), centerY, paint)
            }
            if (passedEnd < end) {
                paint.color = withAlpha(color, REMAINING_ALPHA)
                canvas.drawLine(lineX(passedEnd), centerY, x(end), centerY, paint)
            }
            start = end
        }

        paint.style = Paint.Style.FILL
        for (stop in 1 until total) {
            if (stop in strip.transfers) continue
            paint.color = withAlpha(background, if (stop <= strip.position) 255 else 170)
            canvas.drawCircle(x(stop), centerY, 1.3f * density, paint)
        }

        strip.transfers.forEach { stop -> ring(canvas, paint, x(stop), centerY, 5 * density, background, ink, density) }
        ring(canvas, paint, x(total), centerY, 6 * density, background, ink, density)
        paint.style = Paint.Style.FILL
        paint.color = ink
        canvas.drawCircle(x(total), centerY, 2.2f * density, paint)

        paint.color = background
        canvas.drawCircle(x(strip.position), centerY, trainRadius, paint)
        drawTrain(context, canvas, paint, x(strip.position), centerY, trainRadius - 1.5f * density, strip.currentLine.color.toInt())
        return bitmap
    }

    private fun drawTrain(context: Context, canvas: Canvas, paint: Paint, x: Float, y: Float, radius: Float, color: Int) {
        paint.style = Paint.Style.FILL
        paint.color = color
        canvas.drawCircle(x, y, radius, paint)
        ContextCompat.getDrawable(context, R.drawable.ic_metro)?.mutate()?.let { icon ->
            val iconHeight = (radius * 1.25f).toInt()
            val iconWidth = iconHeight * icon.intrinsicWidth / icon.intrinsicHeight
            icon.setTint(Color.WHITE)
            icon.setBounds(0, 0, iconWidth, iconHeight)
            canvas.withTranslation(x - iconWidth / 2f, y - iconHeight / 2f) { icon.draw(this) }
        }
    }

    private fun ring(canvas: Canvas, paint: Paint, x: Float, y: Float, radius: Float, fill: Int, stroke: Int, density: Float) {
        paint.style = Paint.Style.FILL
        paint.color = fill
        canvas.drawCircle(x, y, radius, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2 * density
        paint.color = stroke
        canvas.drawCircle(x, y, radius - density, paint)
    }

    private fun withAlpha(color: Int, alpha: Int): Int = Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
}
