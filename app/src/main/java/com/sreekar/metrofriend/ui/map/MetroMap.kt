package com.sreekar.metrofriend.ui.map

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.sreekar.metrofriend.R
import com.sreekar.metrofriend.stations.MetroRoute
import com.sreekar.metrofriend.stations.MetroStation
import com.sreekar.metrofriend.stations.MetroStations

private const val MAX_ZOOM = 6f
private const val LABEL_ALL_ZOOM = 2.5f
private val EXPAND_BUTTON_AREA = 56.dp

private data class MapColors(
    val background: Color,
    val station: Color,
    val outline: Color,
    val label: Color,
    val labelBackground: Color,
    val from: Color,
    val to: Color,
    val arrow: Color,
)

@Composable
fun MetroMap(
    modifier: Modifier = Modifier,
    route: MetroRoute? = null,
    from: MetroStation? = route?.from,
    to: MetroStation? = route?.to,
    interactive: Boolean = false,
    labelAll: Boolean = false,
    onExpand: (() -> Unit)? = null,
) {
    val target = MetroMapGeometry.focus(route, from, to)
    val camera = remember { Animatable(MetroMapGeometry.network, Rect.VectorConverter) }
    val progress = remember { Animatable(if (route == null) 1f else 0f) }
    val fromMarker = remember { Animatable(0f) }
    val toMarker = remember { Animatable(0f) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(target, route) {
        zoom = 1f
        pan = Offset.Zero
        progress.snapTo(if (route == null) 1f else 0f)
        fromMarker.snapTo(0f)
        toMarker.snapTo(0f)
        camera.animateTo(target, tween(900, easing = FastOutSlowInEasing))
        launch { fromMarker.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 300f)) }
        if (route != null) {
            progress.animateTo(1f, tween((route.stops * 120).coerceIn(900, 2400), easing = LinearEasing))
        }
        toMarker.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 300f))
    }

    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse",
    )

    val scheme = MaterialTheme.colorScheme
    val colors = MapColors(
        background = scheme.surfaceContainerLow,
        station = scheme.surface,
        outline = scheme.onSurface,
        label = scheme.onSurface,
        labelBackground = scheme.surface.copy(alpha = 0.85f),
        from = scheme.primary,
        to = scheme.tertiary,
        arrow = if (scheme.surface.luminance() < 0.5f) Color.White else Color.Black,
    )
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = colors.label)
    val textMeasurer = rememberTextMeasurer(cacheSize = 96)
    val description = if (from != null && to != null && route != null) {
        stringResource(R.string.map_description_route, from.name, to.name)
    } else {
        stringResource(R.string.map_description)
    }

    val buttonArea = with(LocalDensity.current) { EXPAND_BUTTON_AREA.toPx() }
    Column(modifier) {
        Surface(Modifier.fillMaxWidth().weight(1f), shape = MaterialTheme.shapes.large, color = colors.background) {
            Box {
                Canvas(
                    Modifier
                        .fillMaxSize()
                        .semantics { contentDescription = description }
                        .then(
                            if (interactive) {
                                Modifier
                                    .pointerInput(Unit) {
                                        detectTransformGestures { centroid, panChange, zoomChange, _ ->
                                            val center = Offset(size.width / 2f, size.height / 2f)
                                            val newZoom = (zoom * zoomChange).coerceIn(1f, MAX_ZOOM)
                                            val moved = centroid + panChange - center - (centroid - center - pan) * (newZoom / zoom)
                                            val maxX = size.width * (newZoom - 1) / 2
                                            val maxY = size.height * (newZoom - 1) / 2
                                            zoom = newZoom
                                            pan = Offset(moved.x.coerceIn(-maxX, maxX), moved.y.coerceIn(-maxY, maxY))
                                        }
                                    }
                                    .pointerInput(Unit) {
                                        detectTapGestures(onDoubleTap = {
                                            zoom = 1f
                                            pan = Offset.Zero
                                        })
                                    }
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    val transform = MapTransform(camera.value, size)
                    val screenCenter = Offset(size.width / 2, size.height / 2)
                    val toScreenPoint = { point: Offset -> (transform.toScreen(point) - screenCenter) * zoom + screenCenter + pan }
                    val toScreen = { station: MetroStation -> toScreenPoint(MetroMapGeometry.position(station)) }
                    drawNetwork(toScreen, dimmed = route != null, colors)
                    val lit = route?.let { drawRoute(it, toScreenPoint, progress.value, colors) }.orEmpty()
                    val labels = placeLabels(
                        stations = labelledStations(route, from, to, labelAll || zoom >= LABEL_ALL_ZOOM),
                        toScreen = toScreen,
                        textMeasurer = textMeasurer,
                        style = labelStyle,
                        emphasis = setOfNotNull(from, to),
                        anySide = labelAll,
                        reserved = if (onExpand != null) {
                            val start = if (layoutDirection == LayoutDirection.Rtl) 0f else size.width - buttonArea
                            listOf(Rect(start, 0f, start + buttonArea, buttonArea))
                        } else {
                            emptyList()
                        },
                    )
                    drawDirectionArrows(
                        points = lit,
                        color = colors.arrow,
                        blockedAreas = labels.map { it.box },
                        blockedPoints = route?.path?.filter { it in MetroMapGeometry.interchanges }?.map(toScreen).orEmpty(),
                    )
                    drawMarkers(from, to, toScreen, fromMarker.value, toMarker.value, pulse, colors)
                    labels.forEach { drawLabel(it, colors) }
                }
                if (onExpand != null) {
                    FilledTonalIconButton(
                        onClick = onExpand,
                        modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
                    ) {
                        Icon(painterResource(R.drawable.ic_fullscreen), contentDescription = stringResource(R.string.map_open_full))
                    }
                }
            }
        }
        Text(
            MetroStations.ATTRIBUTION,
            style = MaterialTheme.typography.labelSmall,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.End).padding(top = 4.dp, end = 4.dp),
        )
    }
}

private fun labelledStations(route: MetroRoute?, from: MetroStation?, to: MetroStation?, all: Boolean): List<MetroStation> {
    val base = when {
        all -> MetroMapGeometry.interchanges + MetroStations.all
        route != null -> route.legs.drop(1).map { it.from }
        else -> MetroMapGeometry.interchanges + MetroMapGeometry.terminals
    }
    return (listOfNotNull(from, to) + base).distinct()
}

private fun DrawScope.polyline(points: List<Offset>, color: Color, width: Float) {
    if (points.size < 2) return
    val path = Path().apply {
        moveTo(points.first().x, points.first().y)
        points.drop(1).forEach { lineTo(it.x, it.y) }
    }
    drawPath(path, color, style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawNetwork(toScreen: (MetroStation) -> Offset, dimmed: Boolean, colors: MapColors) {
    val alpha = if (dimmed) 0.3f else 1f
    val lineWidth = 4.dp.toPx()
    MetroMapGeometry.lines.forEach { (line, stations) ->
        polyline(stations.map(toScreen), Color(line.color).copy(alpha = alpha), lineWidth)
    }
    MetroMapGeometry.lines.forEach { (line, stations) ->
        stations.filter { it !in MetroMapGeometry.interchanges }.forEach { station ->
            val point = toScreen(station)
            drawCircle(colors.station.copy(alpha = alpha), 3.dp.toPx(), point)
            drawCircle(Color(line.color).copy(alpha = alpha), 3.dp.toPx(), point, style = Stroke(1.5.dp.toPx()))
        }
    }
    MetroMapGeometry.interchanges.forEach { station ->
        val point = toScreen(station)
        drawCircle(colors.station, 5.5.dp.toPx(), point)
        drawCircle(colors.outline.copy(alpha = alpha), 5.5.dp.toPx(), point, style = Stroke(2.dp.toPx()))
    }
}

private fun DrawScope.drawRoute(route: MetroRoute, toScreen: (Offset) -> Offset, progress: Float, colors: MapColors): List<Offset> {
    val legPoints = route.legs.map { leg -> leg.stations.map(MetroMapGeometry::position) }
    val legLengths = legPoints.map(MetroMapGeometry::length)
    var remaining = legLengths.sum() * progress
    val lit = mutableListOf<Offset>()
    route.legs.forEachIndexed { index, leg ->
        val visible = remaining.coerceIn(0f, legLengths[index])
        remaining -= legLengths[index]
        if (visible <= 0f) return@forEachIndexed
        val points = MetroMapGeometry.trim(legPoints[index], visible).map(toScreen)
        polyline(points, colors.station, 11.dp.toPx())
        polyline(points, Color(leg.line.color), 7.dp.toPx())
        lit += if (lit.isEmpty()) points else points.drop(1)
        var travelled = 0f
        legPoints[index].forEachIndexed { i, position ->
            if (i > 0) travelled += (position - legPoints[index][i - 1]).getDistance()
            if (travelled <= visible) drawCircle(colors.station, 2.dp.toPx(), toScreen(position))
        }
    }
    if (progress <= 0f) return emptyList()
    route.legs.drop(1).forEach { leg ->
        val point = toScreen(MetroMapGeometry.position(leg.from))
        drawCircle(colors.station, 7.dp.toPx(), point)
        drawCircle(colors.outline, 7.dp.toPx(), point, style = Stroke(2.5.dp.toPx()))
    }
    return lit
}

private fun DrawScope.drawDirectionArrows(
    points: List<Offset>,
    color: Color,
    blockedAreas: List<Rect>,
    blockedPoints: List<Offset>,
) {
    if (points.size < 2) return
    val spacing = 64.dp.toPx()
    val clearance = 14.dp.toPx()
    val arm = 4.5.dp.toPx()
    val tail = 11.dp.toPx()
    val stroke = 2.5.dp.toPx()
    val step = 3.dp.toPx()
    val margin = 3.dp.toPx()
    val pointClearance = 12.dp.toPx()
    val total = points.zipWithNext { a, b -> (b - a).getDistance() }.sum()
    var target = clearance + tail
    var walked = 0f
    for ((a, b) in points.zipWithNext()) {
        val segment = (b - a).getDistance()
        if (segment == 0f) continue
        val direction = (b - a) / segment
        while (target <= walked + segment && target <= total - clearance) {
            val tip = a + direction * (target - walked)
            val back = direction * arm
            val side = Offset(-direction.y, direction.x) * arm
            val shape = listOf(tip, tip - direction * tail, tip - back + side, tip - back - side)
            val bounds = Rect(
                shape.minOf { it.x } - margin,
                shape.minOf { it.y } - margin,
                shape.maxOf { it.x } + margin,
                shape.maxOf { it.y } + margin,
            )
            val blocked = blockedAreas.any { it.overlaps(bounds) } ||
                blockedPoints.any { point -> shape.any { (it - point).getDistance() < pointClearance } }
            if (blocked) {
                target += step
                continue
            }
            drawLine(color, tip - direction * tail, tip, strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(color, tip, tip - back + side, strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(color, tip, tip - back - side, strokeWidth = stroke, cap = StrokeCap.Round)
            target += spacing
        }
        walked += segment
    }
}

private fun DrawScope.drawMarkers(
    from: MetroStation?,
    to: MetroStation?,
    toScreen: (MetroStation) -> Offset,
    fromAppear: Float,
    toAppear: Float,
    pulse: Float,
    colors: MapColors,
) {
    from?.takeIf { fromAppear > 0f }?.let { station ->
        val appear = fromAppear
        val point = toScreen(station)
        drawCircle(colors.from.copy(alpha = 0.35f * (1 - pulse)), (8 + 16 * pulse).dp.toPx() * appear, point)
        drawCircle(colors.station, 9.dp.toPx() * appear, point)
        drawCircle(colors.from, 7.dp.toPx() * appear, point)
    }
    to?.takeIf { it != from && toAppear > 0f }?.let { station ->
        val appear = toAppear
        val point = toScreen(station)
        val radius = 9.dp.toPx() * appear
        drawCircle(colors.to.copy(alpha = 0.35f * (1 - pulse)), (8 + 16 * pulse).dp.toPx() * appear, point)
        drawCircle(colors.station, radius, point)
        drawCircle(colors.to, radius - 2.dp.toPx(), point)
        drawCircle(colors.station, 3.dp.toPx() * appear, point)
    }
}

private class PlacedLabel(val layout: TextLayoutResult, val box: Rect, val textOrigin: Offset)

private fun DrawScope.placeLabels(
    stations: List<MetroStation>,
    toScreen: (MetroStation) -> Offset,
    textMeasurer: TextMeasurer,
    style: TextStyle,
    emphasis: Set<MetroStation>,
    anySide: Boolean,
    reserved: List<Rect>,
): List<PlacedLabel> {
    val gap = 10.dp.toPx()
    val padX = 4.dp.toPx()
    val padY = 1.dp.toPx()
    val placed = mutableListOf<PlacedLabel>()
    stations.forEach { station ->
        val point = toScreen(station)
        if (point.x < 0 || point.y < 0 || point.x > size.width || point.y > size.height) return@forEach
        val layout = textMeasurer.measure(
            station.name,
            if (station in emphasis) style.copy(fontWeight = FontWeight.Bold) else style,
        )
        val width = layout.size.width
        val height = layout.size.height
        val y = (point.y - height / 2f).coerceIn(padY, size.height - height - padY)
        val sides = listOf(Offset(point.x + gap, y), Offset(point.x - gap - width, y))
        val aboveBelow = if (anySide) {
            listOf(
                Offset(point.x - width / 2f, point.y - gap - height),
                Offset(point.x - width / 2f, point.y + gap),
            )
        } else {
            emptyList()
        }
        val box = (sides + aboveBelow)
            .map { o -> Rect(o.x - padX, o.y - padY, o.x + width + padX, o.y + height + padY) }
            .filter { it.left >= 0f && it.right <= size.width && it.top >= 0f && it.bottom <= size.height }
            .firstOrNull { candidate -> placed.none { it.box.overlaps(candidate) } && reserved.none { it.overlaps(candidate) } }
            ?: return@forEach
        placed += PlacedLabel(layout, box, Offset(box.left + padX, box.top + padY))
    }
    return placed
}

private fun DrawScope.drawLabel(label: PlacedLabel, colors: MapColors) {
    drawRoundRect(colors.labelBackground, topLeft = label.box.topLeft, size = label.box.size, cornerRadius = CornerRadius(4.dp.toPx()))
    drawText(label.layout, topLeft = label.textOrigin)
}
