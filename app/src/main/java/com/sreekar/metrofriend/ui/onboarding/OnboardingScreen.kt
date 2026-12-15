package com.sreekar.metrofriend.ui.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.sreekar.metrofriend.R
import com.sreekar.metrofriend.stations.MetroRoute
import com.sreekar.metrofriend.stations.MetroStations
import com.sreekar.metrofriend.tracking.StationTracker
import com.sreekar.metrofriend.tracking.TrackingPermissions
import com.sreekar.metrofriend.ui.map.MetroMap
import com.sreekar.metrofriend.ui.setup.BackgroundLocationDisclosure
import com.sreekar.metrofriend.ui.setup.SetupState
import com.sreekar.metrofriend.ui.setup.currentSetupState
import com.sreekar.metrofriend.ui.station.StationLineDots
import kotlinx.coroutines.launch
import kotlin.math.floor

private const val PAGE_COUNT = 4
private const val WELCOME_PAGE = 0
private const val ALERTS_PAGE = 1
private const val BUBBLE_PAGE = 2
private const val STRIP_CYCLE_MS = 9000
private const val STRIP_TRAVEL_SHARE = 0.8f
private const val BUBBLE_CYCLE_MS = 5200

@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val context = LocalContext.current
    val pager = rememberPagerState { PAGE_COUNT }
    val scope = rememberCoroutineScope()
    val route = remember { OnboardingSample.route() }
    var state by remember { mutableStateOf(currentSetupState(context)) }
    var awaitingOverlay by remember { mutableStateOf(false) }
    var skipped by remember { mutableStateOf(emptySet<LocationStep>()) }
    var showDisclosure by remember { mutableStateOf(false) }

    fun refresh(locationDenied: Boolean = state.locationDenied) {
        state = currentSetupState(context, locationDenied)
    }
    fun goTo(page: Int) {
        scope.launch { pager.animateScrollToPage(page.coerceIn(0, PAGE_COUNT - 1)) }
    }

    LifecycleResumeEffect(Unit) {
        refresh()
        StationTracker.sync(context, "Setup")
        if (awaitingOverlay) {
            awaitingOverlay = false
            if (state.overlay) goTo(BUBBLE_PAGE + 1)
        }
        onPauseOrDispose { }
    }

    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        refresh()
        goTo(ALERTS_PAGE + 1)
    }
    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        refresh(locationDenied = !TrackingPermissions.hasLocation(context))
    }
    val backgroundLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        refresh()
        StationTracker.sync(context, "Setup")
    }

    val locationStep = locationStep(state, skipped)
    val page = pager.currentPage
    val primary: OnboardingAction
    val secondary: OnboardingAction?
    when (page) {
        WELCOME_PAGE -> {
            primary = OnboardingAction(stringResource(R.string.onboarding_next)) { goTo(page + 1) }
            secondary = OnboardingAction(stringResource(R.string.onboarding_skip), onFinish)
        }
        ALERTS_PAGE -> if (state.notifications || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            primary = OnboardingAction(stringResource(R.string.onboarding_next)) { goTo(page + 1) }
            secondary = null
        } else {
            primary = OnboardingAction(stringResource(R.string.setup_notifications_title)) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            secondary = OnboardingAction(stringResource(R.string.onboarding_not_now)) { goTo(page + 1) }
        }
        BUBBLE_PAGE -> if (state.overlay) {
            primary = OnboardingAction(stringResource(R.string.onboarding_next)) { goTo(page + 1) }
            secondary = null
        } else {
            primary = OnboardingAction(stringResource(R.string.setup_overlay_title)) {
                awaitingOverlay = true
                context.startActivity(TrackingPermissions.overlaySettingsIntent(context))
            }
            secondary = OnboardingAction(stringResource(R.string.onboarding_not_now)) { goTo(page + 1) }
        }
        else -> {
            primary = when (locationStep) {
                LocationStep.LOCATION -> if (state.locationDenied) {
                    OnboardingAction(stringResource(R.string.setup_open_settings)) {
                        context.startActivity(TrackingPermissions.appSettingsIntent(context))
                    }
                } else {
                    OnboardingAction(stringResource(R.string.setup_location_title)) {
                        locationLauncher.launch(
                            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                        )
                    }
                }
                LocationStep.BACKGROUND -> OnboardingAction(stringResource(R.string.setup_background_title)) {
                    showDisclosure = true
                }
                LocationStep.BATTERY -> OnboardingAction(stringResource(R.string.setup_battery_title)) {
                    context.startActivity(TrackingPermissions.appSettingsIntent(context))
                }
                null -> OnboardingAction(stringResource(R.string.onboarding_start), onFinish)
            }
            secondary = locationStep?.let { step ->
                OnboardingAction(stringResource(R.string.onboarding_not_now)) { skipped = skipped + step }
            }
        }
    }

    BackHandler(enabled = page > 0) { goTo(page - 1) }

    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth()) { index ->
            when (index) {
                WELCOME_PAGE -> OnboardingPage(
                    title = stringResource(R.string.onboarding_welcome_title),
                    body = stringResource(R.string.onboarding_welcome_body),
                ) { MetroMap(Modifier.fillMaxSize(), route = route) }
                ALERTS_PAGE -> OnboardingPage(
                    title = stringResource(R.string.onboarding_alerts_title),
                    body = stringResource(R.string.onboarding_alerts_body),
                    granted = state.notifications,
                ) { IllustrationFrame { TripAlertsIllustration(route) } }
                BUBBLE_PAGE -> OnboardingPage(
                    title = stringResource(R.string.onboarding_bubble_title),
                    body = stringResource(R.string.onboarding_bubble_body),
                    granted = state.overlay,
                ) { IllustrationFrame { StationBubbleIllustration() } }
                else -> OnboardingPage(
                    title = stringResource(R.string.onboarding_privacy_title),
                    body = stringResource(R.string.onboarding_privacy_body),
                    hint = when (locationStep) {
                        LocationStep.LOCATION -> stringResource(R.string.onboarding_hint_location)
                        LocationStep.BACKGROUND -> stringResource(R.string.onboarding_hint_background)
                        LocationStep.BATTERY -> stringResource(R.string.onboarding_hint_battery)
                        null -> null
                    },
                    granted = state.location && state.backgroundLocation && state.battery,
                ) { IllustrationFrame { PrivacyIllustration() } }
            }
        }
        Spacer(Modifier.height(16.dp))
        PageDots(current = page, count = PAGE_COUNT, modifier = Modifier.align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(16.dp))
        Button(onClick = primary.onClick, modifier = Modifier.fillMaxWidth()) {
            Text(primary.label)
        }
        TextButton(
            onClick = { secondary?.onClick?.invoke() },
            enabled = secondary != null,
            modifier = Modifier.fillMaxWidth().alpha(if (secondary == null) 0f else 1f),
        ) {
            Text(secondary?.label.orEmpty())
        }
    }

    if (showDisclosure) {
        BackgroundLocationDisclosure(
            onAgree = {
                showDisclosure = false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    backgroundLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                }
            },
            onDecline = {
                showDisclosure = false
                skipped = skipped + LocationStep.BACKGROUND
            },
        )
    }
}

private class OnboardingAction(val label: String, val onClick: () -> Unit)

internal enum class LocationStep { LOCATION, BACKGROUND, BATTERY }

internal fun locationStep(state: SetupState, skipped: Set<LocationStep>): LocationStep? = when {
    !state.location && LocationStep.LOCATION !in skipped -> LocationStep.LOCATION
    state.location && !state.backgroundLocation && LocationStep.BACKGROUND !in skipped -> LocationStep.BACKGROUND
    !state.battery && LocationStep.BATTERY !in skipped -> LocationStep.BATTERY
    else -> null
}

@Composable
private fun OnboardingPage(
    title: String,
    body: String,
    hint: String? = null,
    granted: Boolean = false,
    illustration: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().weight(1.3f), contentAlignment = Alignment.Center) {
            illustration()
        }
        Spacer(Modifier.height(24.dp))
        Column(Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            Text(title, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(12.dp))
            Text(
                body,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (hint != null) {
                Spacer(Modifier.height(12.dp))
                Text(hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            }
            if (granted) {
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.onboarding_allowed),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun IllustrationFrame(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Box(Modifier.padding(20.dp), contentAlignment = Alignment.Center) { content() }
    }
}

@Composable
private fun PageDots(current: Int, count: Int, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.onboarding_page, current + 1, count)
    Row(
        modifier.semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { index ->
            val selected = index == current
            val width by animateDpAsState(if (selected) 24.dp else 8.dp, label = "dot")
            Box(
                Modifier
                    .size(width = width, height = 8.dp)
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        CircleShape,
                    ),
            )
        }
    }
}

@Composable
private fun TripAlertsIllustration(route: MetroRoute) {
    val colors = MaterialTheme.colorScheme
    val legs = route.legs
    val total = legs.sumOf { it.stops }
    val transfers = legs.dropLast(1).runningFold(0) { sum, leg -> sum + leg.stops }.drop(1)
    val cycle by rememberInfiniteTransition(label = "trip").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(STRIP_CYCLE_MS, easing = LinearEasing), RepeatMode.Restart),
        label = "trip",
    )
    val position = (cycle / STRIP_TRAVEL_SHARE).coerceAtMost(1f) * total
    val stop = floor(position).toInt().coerceIn(0, total)
    val next = route.path[(stop + 1).coerceAtMost(total)]
    val alertTransfer = transfers.indexOfFirst { position in (it - 1f)..(it + 0.3f) }
    val alertEnd = position >= total - 1f
    val alertTarget = if (alertTransfer >= 0 || alertEnd) 1f else 0f
    val alertAlpha by animateFloatAsState(alertTarget, tween(300), label = "alert")
    val lineIndex = legs.runningFold(0) { sum, leg -> sum + leg.stops }.drop(1).indexOfFirst { position < it }
    val currentLine = legs[if (lineIndex < 0) legs.lastIndex else lineIndex].line

    val alertTitle: String
    val alertDetail: String
    if (alertTransfer >= 0) {
        val nextLeg = legs[alertTransfer + 1]
        alertTitle = stringResource(R.string.alert_next_station, nextLeg.from.name)
        alertDetail = stringResource(R.string.alert_change_to, stringResource(nextLeg.line.nameRes), nextLeg.towards.name)
    } else {
        alertTitle = stringResource(R.string.alert_next_station, route.to.name)
        alertDetail = stringResource(R.string.alert_your_stop)
    }

    Column(
        Modifier.fillMaxWidth().widthIn(max = 360.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerHigh),
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MetroBadge(size = 20)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.trip_notification_title, route.to.name),
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(10.dp))
                TripStripCanvas(route, position, currentLine.color)
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.alert_next_station, next.name),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Card(
            modifier = Modifier.graphicsLayer {
                alpha = alertAlpha
                val scale = 0.92f + 0.08f * alertAlpha
                scaleX = scale
                scaleY = scale
            },
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = colors.primaryContainer),
        ) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                MetroBadge(size = 40)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(stringResource(R.string.trip_alert_label), style = MaterialTheme.typography.labelLarge, color = colors.primary)
                    Text(alertTitle, style = MaterialTheme.typography.titleSmall, color = colors.onPrimaryContainer)
                    Text(alertDetail, style = MaterialTheme.typography.bodySmall, color = colors.onPrimaryContainer)
                }
            }
        }
    }
}

@Composable
private fun TripStripCanvas(route: MetroRoute, position: Float, trainColor: Long) {
    val background = MaterialTheme.colorScheme.surfaceContainerHigh
    val ink = MaterialTheme.colorScheme.onSurface
    val train = rememberVectorPainter(ImageVector.vectorResource(R.drawable.ic_metro))
    val total = route.legs.sumOf { it.stops }.coerceAtLeast(1)
    Canvas(Modifier.fillMaxWidth().height(24.dp)) {
        val unit = density
        val centerY = size.height / 2
        val trainRadius = size.height / 2 - unit
        val left = trainRadius + unit
        val right = size.width - trainRadius - unit
        fun x(stop: Float) = left + (right - left) * stop / total
        var start = 0
        route.legs.forEach { leg ->
            val end = start + leg.stops
            val color = Color(leg.line.color)
            val passed = position.coerceIn(start.toFloat(), end.toFloat())
            drawLine(color.copy(alpha = 0.35f), Offset(x(passed), centerY), Offset(x(end.toFloat()), centerY), 5 * unit, StrokeCap.Round)
            if (passed > start) {
                drawLine(color, Offset(x(start.toFloat()), centerY), Offset(x(passed), centerY), 5 * unit, StrokeCap.Round)
            }
            if (end < total) ring(Offset(x(end.toFloat()), centerY), 5 * unit, background, ink)
            start = end
        }
        for (stop in 1 until total) {
            drawCircle(background, 1.3f * unit, Offset(x(stop.toFloat()), centerY))
        }
        ring(Offset(x(total.toFloat()), centerY), 6 * unit, background, ink)
        drawCircle(ink, 2.2f * unit, Offset(x(total.toFloat()), centerY))
        val center = Offset(x(position), centerY)
        drawCircle(background, trainRadius, center)
        drawCircle(Color(trainColor), trainRadius - 1.5f * unit, center)
        val iconHeight = trainRadius * 1.2f
        val iconWidth = iconHeight * train.intrinsicSize.width / train.intrinsicSize.height
        translate(center.x - iconWidth / 2, center.y - iconHeight / 2) {
            with(train) { draw(Size(iconWidth, iconHeight), colorFilter = ColorFilter.tint(Color.White)) }
        }
    }
}

private fun DrawScope.ring(center: Offset, radius: Float, fill: Color, stroke: Color) {
    drawCircle(fill, radius, center)
    drawCircle(stroke, radius, center, style = Stroke(width = 2 * density))
}

@Composable
private fun MetroBadge(size: Int) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(size.dp)) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painterResource(R.drawable.ic_metro),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(width = (size * 0.4f).dp, height = (size * 0.55f).dp),
            )
        }
    }
}

@Composable
private fun StationBubbleIllustration() {
    val colors = MaterialTheme.colorScheme
    val station = remember { MetroStations.byId(OnboardingSample.BUBBLE_STATION_ID) }
    val cycle by rememberInfiniteTransition(label = "bubble").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(BUBBLE_CYCLE_MS, easing = LinearEasing), RepeatMode.Restart),
        label = "bubble",
    )
    val enter = FastOutSlowInEasing.transform((cycle / 0.15f).coerceIn(0f, 1f))
    val fadeOut = 1f - ((cycle - 0.92f) / 0.08f).coerceIn(0f, 1f)
    val pulse = (cycle * 3f) % 1f
    val tap = ((cycle - 0.45f) / 0.08f).coerceIn(0f, 1f)
    val card = FastOutSlowInEasing.transform(((cycle - 0.52f) / 0.1f).coerceIn(0f, 1f))
    val bubbleColor = colorResource(R.color.bubble_background)
    val iconColor = colorResource(R.color.bubble_icon)

    BoxWithConstraints(Modifier.fillMaxHeight().widthIn(max = 220.dp)) {
        val frameHeight = maxHeight
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(24.dp),
            color = colors.surface,
            tonalElevation = 1.dp,
            shadowElevation = 2.dp,
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.fillMaxWidth().height(frameHeight * 0.32f).clip(RoundedCornerShape(12.dp)).background(colors.surfaceVariant))
                Box(Modifier.fillMaxWidth(0.85f).height(10.dp).background(colors.surfaceVariant, CircleShape))
                Box(Modifier.fillMaxWidth(0.6f).height(10.dp).background(colors.surfaceVariant, CircleShape))
                Box(Modifier.fillMaxWidth(0.75f).height(10.dp).background(colors.surfaceVariant, CircleShape))
            }
        }
        val bubbleSize = 52.dp
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .offset(x = (-12).dp + 80.dp * (1f - enter), y = frameHeight * 0.08f)
                .size(bubbleSize * 1.8f)
                .alpha(fadeOut),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val base = bubbleSize.toPx() / 2
                drawCircle(bubbleColor.copy(alpha = 0.35f * (1f - pulse) * enter), base + base * 0.75f * pulse)
                if (tap > 0f && tap < 1f) {
                    drawCircle(iconColor.copy(alpha = 0.5f * (1f - tap)), base * 0.4f + base * 0.5f * tap)
                }
            }
            Surface(
                shape = CircleShape,
                color = bubbleColor,
                shadowElevation = 6.dp,
                modifier = Modifier.size(bubbleSize).graphicsLayer {
                    val press = if (tap > 0f && tap < 1f) 1f - 0.12f * (1f - kotlin.math.abs(2 * tap - 1)) else 1f
                    scaleX = press
                    scaleY = press
                },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painterResource(R.drawable.ic_metro),
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(width = 18.dp, height = 25.dp),
                    )
                }
            }
        }
        if (station != null) {
            Card(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(12.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = card * fadeOut
                        translationY = (1f - card) * 24.dp.toPx()
                    },
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerHigh),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(stringResource(R.string.station_card_label), style = MaterialTheme.typography.labelMedium, color = colors.primary)
                    Spacer(Modifier.height(2.dp))
                    Text(station.name, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    StationLineDots(station)
                }
            }
        }
    }
}

@Composable
private fun PrivacyIllustration() {
    val colors = MaterialTheme.colorScheme
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val pulse by rememberInfiniteTransition(label = "lock").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "lock",
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(140.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val base = 44.dp.toPx()
                drawCircle(colors.primary.copy(alpha = 0.25f * (1f - pulse)), base + (size.minDimension / 2 - base) * pulse)
            }
            Surface(shape = CircleShape, color = colors.primary, modifier = Modifier.size(88.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(40.dp))
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(R.string.onboarding_free, R.string.onboarding_no_login, R.string.onboarding_offline).forEachIndexed { index, text ->
                val alpha by animateFloatAsState(
                    if (shown) 1f else 0f,
                    tween(400, delayMillis = 250 + 250 * index),
                    label = "point",
                )
                Row(
                    Modifier.graphicsLayer {
                        this.alpha = alpha
                        translationX = (1f - alpha) * 16.dp.toPx()
                    },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(shape = CircleShape, color = colors.secondaryContainer, modifier = Modifier.size(28.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = colors.onSecondaryContainer, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(text), style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Start)
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun OnboardingScreenPreview() {
    MaterialTheme { OnboardingScreen(onFinish = {}) }
}
