package com.sreekar.metrodost.bubble

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.os.Build
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import com.sreekar.metrodost.MainActivity
import com.sreekar.metrodost.R
import com.sreekar.metrodost.data.EventLog
import com.sreekar.metrodost.data.PresetRoute
import com.sreekar.metrodost.data.PresetRouteRepository
import com.sreekar.metrodost.data.PresetSuggestion
import com.sreekar.metrodost.data.ThemeMode
import com.sreekar.metrodost.stations.MetroHours
import com.sreekar.metrodost.stations.MetroStation
import com.sreekar.metrodost.stations.MetroStations
import com.sreekar.metrodost.stations.RoutePlanner
import com.sreekar.metrodost.tracking.TrackingPermissions
import com.sreekar.metrodost.ui.station.StationCardOverlay
import com.sreekar.metrodost.trip.TripManager
import com.sreekar.metrodost.ui.theme.AppTheme
import java.time.LocalTime
import kotlin.math.hypot

class StationBubble(
    context: Context,
    private val themeMode: () -> ThemeMode,
    private val presets: PresetRouteRepository,
    private val tripManager: TripManager,
    private val log: EventLog,
) {
    private val appContext = context.applicationContext
    private val windowManager = appContext.getSystemService(WindowManager::class.java)
    private val density = appContext.resources.displayMetrics.density
    private val touchSlop = ViewConfiguration.get(appContext).scaledTouchSlop
    private val bubbleSize = dp(60)
    private val targetSize = dp(64)
    private val targetWindowSize = dp(96)
    private val edgeMargin = dp(12)
    private val targetBottomMargin = dp(48)
    private val dismissed = mutableMapOf<String, String>()

    private var station: MetroStation? = null
    private var cardOpened = false
    private var appInForeground = false
    private var bubble: View? = null
    private var target: FrameLayout? = null
    private var targetCircle: View? = null
    private val card = ComposeOverlay(appContext)
    private val bubbleParams = overlayParams(bubbleSize, bubbleSize)

    fun show(station: MetroStation) {
        val blocked = when {
            station.id in dismissed -> dismissed.getValue(station.id)
            tripManager.isActive -> "a trip is in progress"
            !TrackingPermissions.canDrawOverlays(appContext) -> "'Display over other apps' is off"
            else -> null
        }
        if (blocked != null) {
            log.add("BUBBLE", "No bubble at ${station.name}: $blocked.")
            return
        }
        log.add("BUBBLE", "Bubble shown for ${station.name}.")
        this.station = station
        cardOpened = false
        if (card.isShowing) {
            closeCard()
            openCard()
        } else {
            attachBubble()
        }
    }

    fun leave(stationId: String) {
        dismissed.remove(stationId)
        val current = station
        if (current?.id == stationId) {
            log.add(
                "BUBBLE",
                "Bubble removed: you left ${current.name}" + if (cardOpened) "." else " without opening it.",
            )
            removeAll()
        }
    }

    fun hideAll() {
        dismissed.clear()
        removeAll()
    }

    fun setAppInForeground(foreground: Boolean) {
        appInForeground = foreground
        if (!card.isShowing) bubble?.visibility = if (foreground) View.GONE else View.VISIBLE
    }

    fun quietAfterArrival(stationId: String) {
        dismissed[stationId] = "your trip ended here, so it stays hidden until you leave"
        if (station?.id == stationId) removeAll()
    }

    private fun dismiss() {
        station?.let {
            dismissed[it.id] = "you dismissed it here until you leave"
            log.add("BUBBLE", "Not taking the metro at ${it.name}. Hidden until you leave.")
        }
        removeAll()
    }

    private fun removeAll() {
        closeCard()
        target?.let(windowManager::removeView)
        target = null
        targetCircle = null
        bubble?.let(windowManager::removeView)
        bubble = null
        station = null
    }

    private fun attachBubble() {
        if (bubble != null) return
        attachTarget()
        val screen = screenBounds()
        bubbleParams.x = screen.width() - bubbleSize - edgeMargin
        bubbleParams.y = (screen.height() * 0.55f).toInt()
        val view = createBubbleView()
        if (appInForeground) view.visibility = View.GONE
        windowManager.addView(view, bubbleParams)
        bubble = view
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createBubbleView(): View {
        val background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(appContext.getColor(R.color.bubble_background))
        }
        return FrameLayout(appContext).apply {
            this.background = background
            elevation = 8 * density
            isClickable = true
            contentDescription = appContext.getString(R.string.bubble_open_station)
            setOnClickListener { openCard() }
            addView(
                ImageView(appContext).apply {
                    setImageResource(R.drawable.ic_metro)
                    setColorFilter(appContext.getColor(R.color.bubble_icon))
                },
                FrameLayout.LayoutParams(dp(22), dp(30), Gravity.CENTER),
            )
            setOnTouchListener(BubbleTouchListener())
        }
    }

    private inner class BubbleTouchListener : View.OnTouchListener {
        private var startX = 0
        private var startY = 0
        private var downX = 0f
        private var downY = 0f
        private var dragging = false

        override fun onTouch(view: View, event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = bubbleParams.x
                    startY = bubbleParams.y
                    downX = event.rawX
                    downY = event.rawY
                    dragging = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downX
                    val dy = event.rawY - downY
                    if (!dragging && hypot(dx, dy) > touchSlop) {
                        dragging = true
                        showTarget()
                    }
                    if (dragging) {
                        bubbleParams.x = startX + dx.toInt()
                        bubbleParams.y = startY + dy.toInt()
                        windowManager.updateViewLayout(view, bubbleParams)
                        highlightTarget(isOverTarget())
                    }
                }
                MotionEvent.ACTION_UP -> {
                    if (dragging) {
                        val overTarget = isOverTarget()
                        hideTarget()
                        if (overTarget) dismiss() else snapToEdge(view)
                    } else {
                        view.performClick()
                    }
                }
                MotionEvent.ACTION_CANCEL -> hideTarget()
            }
            return true
        }
    }

    private fun snapToEdge(view: View) {
        val screen = screenBounds()
        val center = bubbleParams.x + bubbleSize / 2
        bubbleParams.x = if (center < screen.width() / 2) edgeMargin else screen.width() - bubbleSize - edgeMargin
        bubbleParams.y = bubbleParams.y.coerceIn(edgeMargin, screen.height() - bubbleSize - edgeMargin)
        windowManager.updateViewLayout(view, bubbleParams)
    }

    private fun screenBounds(): Rect =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            windowManager.maximumWindowMetrics.bounds
        } else {
            val metrics = appContext.resources.displayMetrics
            Rect(0, 0, metrics.widthPixels, metrics.heightPixels)
        }

    private fun targetCenter(): Pair<Int, Int> {
        val screen = screenBounds()
        return screen.width() / 2 to screen.height() - targetBottomMargin - targetSize / 2
    }

    private fun isOverTarget(): Boolean {
        val (tx, ty) = targetCenter()
        val bx = bubbleParams.x + bubbleSize / 2
        val by = bubbleParams.y + bubbleSize / 2
        return hypot((bx - tx).toFloat(), (by - ty).toFloat()) < dp(80)
    }

    private fun attachTarget() {
        if (target != null) return
        val (tx, ty) = targetCenter()
        val params = overlayParams(targetWindowSize, targetWindowSize).apply {
            x = tx - targetWindowSize / 2
            y = ty - targetWindowSize / 2
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }
        val circle = FrameLayout(appContext).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(appContext.getColor(R.color.bubble_dismiss_target))
            }
            contentDescription = appContext.getString(R.string.bubble_dismiss_target)
            addView(
                ImageView(appContext).apply { setImageResource(R.drawable.ic_close) },
                FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER),
            )
        }
        val container = FrameLayout(appContext).apply {
            visibility = View.INVISIBLE
            addView(circle, FrameLayout.LayoutParams(targetSize, targetSize, Gravity.CENTER))
        }
        windowManager.addView(container, params)
        target = container
        targetCircle = circle
    }

    private fun showTarget() {
        highlightTarget(false)
        target?.visibility = View.VISIBLE
    }

    private fun highlightTarget(active: Boolean) {
        val circle = targetCircle ?: return
        val scale = if (active) 1.3f else 1f
        circle.scaleX = scale
        circle.scaleY = scale
        (circle.background as? GradientDrawable)?.setColor(
            appContext.getColor(if (active) R.color.bubble_dismiss_active else R.color.bubble_dismiss_target),
        )
    }

    private fun hideTarget() {
        target?.visibility = View.INVISIBLE
    }

    private fun openCard() {
        val current = station ?: return
        if (card.isShowing) return
        bubble?.visibility = View.GONE
        cardOpened = true
        val suggestion = PresetSuggestion.suggest(presets.presets.value, current.id, LocalTime.now(MetroHours.ZONE))
        val suggestedRoute = suggestion?.let { RoutePlanner.plan(it.fromStationId, it.toStationId) }
        log.add(
            "BUBBLE",
            "Card opened at ${current.name}: " +
                (suggestion?.let { "asked about route '${it.name}' to ${MetroStations.byId(it.toStationId)?.name}" } ?: "no preset starts here") + ".",
        )
        card.show {
            AppTheme(themeMode()) {
                StationCardOverlay(
                    station = current,
                    suggestion = suggestion,
                    suggestedRoute = suggestedRoute,
                    onStartSuggestion = { suggestion?.let(::startPreset) },
                    onSomewhereElse = { openWhereTo(current) },
                    onNotTakingMetro = ::dismiss,
                    onClose = {
                        log.add("BUBBLE", "Card closed at ${current.name} with no choice.")
                        closeCard()
                    },
                )
            }
        }
    }

    private fun closeCard() {
        card.hide()
        bubble?.visibility = if (appInForeground) View.GONE else View.VISIBLE
    }

    private fun startPreset(preset: PresetRoute) {
        val route = RoutePlanner.plan(preset.fromStationId, preset.toStationId) ?: return
        log.add("BUBBLE", "Yes, started route '${preset.name}'.")
        station?.let { dismissed[it.id] = "your trip started here" }
        removeAll()
        tripManager.start(route, preset.reminder)
    }

    private fun openWhereTo(station: MetroStation) {
        log.add("BUBBLE", "Somewhere else, from ${station.name}.")
        closeCard()
        appContext.startActivity(
            Intent(appContext, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .setAction(MainActivity.ACTION_WHERE_TO)
                .putExtra(MainActivity.EXTRA_STATION_ID, station.id),
        )
    }

    private fun dp(value: Int): Int = (value * density).toInt()
}
