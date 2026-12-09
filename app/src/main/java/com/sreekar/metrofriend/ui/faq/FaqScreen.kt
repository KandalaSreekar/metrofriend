package com.sreekar.metrofriend.ui.faq

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sreekar.metrofriend.R
import com.sreekar.metrofriend.stations.FirstLastTrain
import com.sreekar.metrofriend.stations.MetroLine
import com.sreekar.metrofriend.stations.MetroStations
import com.sreekar.metrofriend.stations.MetroTimetable
import com.sreekar.metrofriend.stations.ServiceDay
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

private data class FaqItem(@StringRes val question: Int, @StringRes val answer: Int)

private data class FaqSection(@StringRes val title: Int, val line: MetroLine, val items: List<FaqItem>)

private val textSections = listOf(
    FaqSection(
        R.string.faq_section_app,
        MetroLine.BLUE,
        listOf(
            FaqItem(R.string.faq_bubble_q, R.string.faq_bubble_a),
            FaqItem(R.string.faq_location_q, R.string.faq_location_a),
            FaqItem(R.string.faq_privacy_q, R.string.faq_privacy_a),
            FaqItem(R.string.faq_alerts_q, R.string.faq_alerts_a),
            FaqItem(R.string.faq_no_route_q, R.string.faq_no_route_a),
            FaqItem(R.string.faq_official_q, R.string.faq_official_a),
        ),
    ),
    FaqSection(
        R.string.faq_section_metro,
        MetroLine.RED,
        listOf(
            FaqItem(R.string.faq_fare_q, R.string.faq_fare_a),
            FaqItem(R.string.faq_ticket_q, R.string.faq_ticket_a),
            FaqItem(R.string.faq_change_q, R.string.faq_change_a),
        ),
    ),
)

private val dayLabels = mapOf(
    ServiceDay.WEEKDAY to R.string.faq_day_weekdays,
    ServiceDay.SATURDAY to R.string.faq_day_saturday,
    ServiceDay.SUNDAY to R.string.faq_day_sunday,
)

private val lineOrder = listOf(MetroLine.RED, MetroLine.BLUE, MetroLine.GREEN)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FaqScreen() {
    val today = remember { ServiceDay.of(LocalDate.now().dayOfWeek) }
    var day by rememberSaveable { mutableStateOf(today) }
    val now by produceState(LocalTime.now()) {
        while (true) {
            delay(MINUTE_MS)
            value = LocalTime.now()
        }
    }
    val nowMinute = (now.hour * 60 + now.minute).takeIf { day == today }

    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.faq_title)) }) }) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "times-header") { SectionHeader(R.string.faq_section_times, MetroLine.GREEN) }
            item(key = "days") {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    ServiceDay.entries.forEachIndexed { i, entry ->
                        SegmentedButton(
                            selected = entry == day,
                            onClick = { day = entry },
                            shape = SegmentedButtonDefaults.itemShape(i, ServiceDay.entries.size),
                        ) { Text(stringResource(dayLabels.getValue(entry)), maxLines = 1) }
                    }
                }
            }
            item(key = "frequency") { FrequencyCard(day, nowMinute) }
            item(key = "first-last") { FirstLastCard() }
            item(key = "note") {
                Text(
                    stringResource(R.string.faq_times_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
            textSections.forEach { section ->
                item(key = section.title) { SectionHeader(section.title, section.line) }
                item(key = "group-${section.title}") { AnswerCard(section.items) }
            }
        }
    }
}

@Composable
private fun SectionHeader(@StringRes title: Int, line: MetroLine) {
    val lineColor = Color(line.color)
    val ringColor = MaterialTheme.colorScheme.onSurface
    val fill = MaterialTheme.colorScheme.surface
    Row(Modifier.padding(top = 12.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.width(36.dp).height(16.dp)) {
            val radius = 6.dp.toPx()
            val ringWidth = 2.5.dp.toPx()
            val y = size.height / 2
            drawLine(lineColor, Offset(0f, y), Offset(size.width - radius, y), 4.dp.toPx())
            val center = Offset(size.width - radius, y)
            drawCircle(fill, radius, center)
            drawCircle(ringColor, radius - ringWidth / 2, center, style = Stroke(ringWidth))
        }
        Spacer(Modifier.width(12.dp))
        Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun FrequencyCard(day: ServiceDay, nowMinute: Int?) {
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            lineOrder.forEach { line -> LineFrequency(line, day, nowMinute) }
            HourAxis()
        }
    }
}

@Composable
private fun LineFrequency(line: MetroLine, day: ServiceDay, nowMinute: Int?) {
    val slots = MetroTimetable.slots(line, day)
    val current = nowMinute?.let { MetroTimetable.headwaySecondsAt(line, day, it) }
    val summary = when {
        current != null -> stringResource(R.string.faq_every_now, roundMinutes(current))
        else -> {
            val low = roundMinutes(slots.minOf { it.seconds })
            val high = roundMinutes(slots.maxOf { it.seconds })
            if (low == high) stringResource(R.string.faq_every, low) else stringResource(R.string.faq_every_range, low, high)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(line.nameRes), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text(summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        ServiceProfile(line, day, nowMinute)
    }
}

@Composable
private fun ServiceProfile(line: MetroLine, day: ServiceDay, nowMinute: Int?) {
    val slots = MetroTimetable.slots(line, day)
    val lineColor = Color(line.color)
    val track = MaterialTheme.colorScheme.outlineVariant
    val ring = MaterialTheme.colorScheme.onSurface
    val fill = MaterialTheme.colorScheme.surfaceContainer
    Canvas(Modifier.fillMaxWidth().height(28.dp)) {
        val radius = 6.dp.toPx()
        val ringWidth = 2.5.dp.toPx()
        val bottom = size.height
        val tallest = size.height - radius
        val span = (MetroTimetable.SERVICE_END_MINUTE - MetroTimetable.SERVICE_START_MINUTE).toFloat()
        fun xOf(minute: Float) = (minute - MetroTimetable.SERVICE_START_MINUTE) / span * size.width
        fun heightOf(seconds: Int) = tallest * MetroTimetable.shortestHeadwaySeconds / seconds
        drawLine(track, Offset(0f, bottom - 1.dp.toPx()), Offset(size.width, bottom - 1.dp.toPx()), 2.dp.toPx())
        slots.forEach { slot ->
            val left = xOf(slot.startMinute.toFloat())
            val right = xOf(slot.endMinute.toFloat())
            val top = bottom - heightOf(slot.seconds)
            drawRect(lineColor, topLeft = Offset(left, top), size = Size(right - left, bottom - top))
        }
        val current = nowMinute?.let { MetroTimetable.headwaySecondsAt(line, day, it) }
        if (nowMinute != null && current != null) {
            val center = Offset(xOf(nowMinute.toFloat()), bottom - heightOf(current))
            drawCircle(fill, radius, center)
            drawCircle(ring, radius - ringWidth / 2, center, style = Stroke(ringWidth))
        }
    }
}

@Composable
private fun HourAxis() {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelSmall.merge(TextStyle(color = MaterialTheme.colorScheme.onSurfaceVariant))
    Canvas(Modifier.fillMaxWidth().height(16.dp)) {
        val span = (MetroTimetable.SERVICE_END_MINUTE - MetroTimetable.SERVICE_START_MINUTE).toFloat()
        AXIS_HOURS.forEach { hour ->
            val layout = measurer.measure("$hour:00", style)
            val x = (hour * 60 - MetroTimetable.SERVICE_START_MINUTE) / span * size.width
            val left = (x - layout.size.width / 2f).coerceIn(0f, size.width - layout.size.width)
            drawText(layout, topLeft = Offset(left, 0f))
        }
    }
}

@Composable
private fun FirstLastCard() {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(stringResource(R.string.faq_first_last), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                TimeCell(stringResource(R.string.faq_first), muted, MaterialTheme.typography.labelMedium)
                TimeCell(stringResource(R.string.faq_last), muted, MaterialTheme.typography.labelMedium)
            }
            lineOrder.forEach { line ->
                val trains = MetroTimetable.firstLast.filter { it.line == line }
                if (trains.isNotEmpty()) LineTrains(line, trains)
            }
        }
    }
}

@Composable
private fun LineTrains(line: MetroLine, trains: List<FirstLastTrain>) {
    Row(Modifier.height(IntrinsicSize.Min)) {
        Box(
            Modifier
                .width(6.dp)
                .fillMaxHeight()
                .background(Color(line.color), RoundedCornerShape(3.dp)),
        )
        Column(Modifier.padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            trains.forEach { train ->
                val from = MetroStations.byId(train.fromStationId)?.name.orEmpty()
                val to = MetroStations.byId(train.towardsStationId)?.name.orEmpty()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("$from → $to", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    TimeCell(clock(train.firstMinute), MaterialTheme.colorScheme.onSurface, MaterialTheme.typography.bodyMedium)
                    TimeCell(clock(train.lastMinute), MaterialTheme.colorScheme.onSurface, MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun TimeCell(text: String, color: Color, style: TextStyle) {
    Text(
        text,
        style = style.merge(TextStyle(fontFeatureSettings = "tnum")),
        color = color,
        textAlign = TextAlign.End,
        modifier = Modifier.width(52.dp),
    )
}

@Composable
private fun AnswerCard(items: List<FaqItem>) {
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Column {
            items.forEachIndexed { index, item ->
                if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.outlineVariant)
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp)) {
                    Text(stringResource(item.question), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(item.answer),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private fun roundMinutes(seconds: Int): Int = ((seconds + 30) / 60).coerceAtLeast(1)

private fun clock(minuteOfDay: Int): String = String.format(Locale.ENGLISH, "%d:%02d", minuteOfDay / 60, minuteOfDay % 60)

private val AXIS_HOURS = listOf(6, 12, 18, 23)
private const val MINUTE_MS = 60_000L
