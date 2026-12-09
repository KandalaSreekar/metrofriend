package com.sreekar.metrofriend.ui.times

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sreekar.metrofriend.R
import com.sreekar.metrofriend.stations.FirstLastTrain
import com.sreekar.metrofriend.stations.HeadwaySlot
import com.sreekar.metrofriend.stations.MetroLine
import com.sreekar.metrofriend.stations.MetroStations
import com.sreekar.metrofriend.stations.MetroTimetable
import com.sreekar.metrofriend.stations.ServiceDay
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale
import kotlinx.coroutines.delay

private val dayLabels = mapOf(
    ServiceDay.WEEKDAY to R.string.faq_day_weekdays,
    ServiceDay.SATURDAY to R.string.faq_day_saturday,
    ServiceDay.SUNDAY to R.string.faq_day_sunday,
)

private val lineOrder = listOf(MetroLine.RED, MetroLine.BLUE, MetroLine.GREEN)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimingsScreen() {
    val today = remember { ServiceDay.of(LocalDate.now().dayOfWeek) }
    var day by rememberSaveable { mutableStateOf(today) }
    val now by produceState(LocalTime.now()) {
        while (true) {
            delay(MINUTE_MS)
            value = LocalTime.now()
        }
    }
    val nowMinute = (now.hour * 60 + now.minute).takeIf { day == today }

    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.faq_section_times)) }) }) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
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
            item(key = "frequency") { ScheduleTable(day, nowMinute) }
            item(key = "first-last") { FirstLastCard() }
            item(key = "note") {
                Text(
                    stringResource(R.string.faq_times_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }
}

private val MetroLine.shortLabel: Int
    get() = when (this) {
        MetroLine.RED -> R.string.faq_line_red_short
        MetroLine.BLUE -> R.string.faq_line_blue_short
        MetroLine.GREEN -> R.string.faq_line_green_short
    }

private data class ScheduleRow(val startMinute: Int, val endMinute: Int, val cells: List<HeadwaySlot?>)

private fun scheduleRows(day: ServiceDay): List<ScheduleRow> {
    val bounds = lineOrder.flatMap { line -> MetroTimetable.slots(line, day).flatMap { listOf(it.startMinute, it.endMinute) } }
        .distinct()
        .sorted()
    return bounds.zipWithNext().map { (start, end) ->
        ScheduleRow(start, end, lineOrder.map { MetroTimetable.slotAt(it, day, start) })
    }
}

@Composable
private fun ScheduleTable(day: ServiceDay, nowMinute: Int?) {
    val rows = remember(day) { scheduleRows(day) }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val nowRow = nowMinute?.let { minute -> rows.firstOrNull { minute >= it.startMinute && minute < it.endMinute } }
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 14.dp)) {
            if (nowRow != null) {
                Text(
                    stringResource(R.string.faq_table_now_title),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
                Spacer(Modifier.height(8.dp))
                Row(Modifier.padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    lineOrder.forEachIndexed { index, line ->
                        val slot = nowRow.cells[index] ?: return@forEachIndexed
                        Column {
                            Text(stringResource(line.nameRes), style = MaterialTheme.typography.labelMedium, color = muted)
                            Text(
                                stringResource(R.string.faq_every, roundMinutes(slot.seconds)),
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(line.color),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                HorizontalDivider(Modifier.padding(horizontal = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(12.dp))
            }
            Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.faq_table_caption),
                    style = MaterialTheme.typography.labelMedium,
                    color = muted,
                    modifier = Modifier.weight(1f),
                )
                lineOrder.forEach { line ->
                    Row(Modifier.width(CELL_WIDTH), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.width(8.dp).height(8.dp).background(Color(line.color), RoundedCornerShape(4.dp)))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(line.shortLabel), style = MaterialTheme.typography.labelMedium, color = muted)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            rows.forEach { row ->
                val current = row == nowRow
                Row(
                    Modifier
                        .fillMaxWidth()
                        .then(
                            if (current) {
                                Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(10.dp))
                            } else {
                                Modifier
                            },
                        )
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            leftToRight(clockRange(row.startMinute, row.endMinute)),
                            style = MaterialTheme.typography.bodyMedium.merge(TextStyle(fontFeatureSettings = "tnum")),
                        )
                        if (current) {
                            Text(stringResource(R.string.faq_table_now), style = MaterialTheme.typography.labelSmall, color = muted)
                        }
                    }
                    row.cells.forEachIndexed { index, slot -> ScheduleCell(lineOrder[index], slot) }
                }
            }
            Spacer(Modifier.height(12.dp))
            ScheduleLegend()
        }
    }
}

@Composable
private fun ScheduleCell(line: MetroLine, slot: HeadwaySlot?) {
    Box(Modifier.width(CELL_WIDTH), contentAlignment = Alignment.Center) {
        if (slot != null) {
            val minutes = roundMinutes(slot.seconds)
            val text = stringResource(R.string.faq_minutes, minutes)
            val style = MaterialTheme.typography.bodyMedium.merge(TextStyle(fontFeatureSettings = "tnum"))
            when {
                minutes <= BUSY_MINUTES -> Text(
                    text,
                    style = style,
                    color = Color.White,
                    modifier = Modifier
                        .background(Color(line.color), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 1.dp),
                )
                minutes >= SLOW_MINUTES -> Text(text, style = style, color = MaterialTheme.colorScheme.outline)
                else -> Text(text, style = style, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScheduleLegend() {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val style = MaterialTheme.typography.labelMedium
    FlowRow(
        Modifier.padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            lineOrder.take(2).forEach { line ->
                Box(Modifier.width(12.dp).height(12.dp).background(Color(line.color), RoundedCornerShape(3.dp)))
                Spacer(Modifier.width(3.dp))
            }
            Spacer(Modifier.width(3.dp))
            Text(stringResource(R.string.faq_table_busy), style = style, color = muted)
        }
        Spacer(Modifier.width(10.dp))
        Text(stringResource(R.string.faq_minutes, SLOW_MINUTES), style = style, color = MaterialTheme.colorScheme.outline)
        Text(stringResource(R.string.faq_table_slow), style = style, color = muted)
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
                    TimeCell(leftToRight(clock(train.firstMinute)), MaterialTheme.colorScheme.onSurface, MaterialTheme.typography.bodyMedium)
                    TimeCell(leftToRight(clock(train.lastMinute)), MaterialTheme.colorScheme.onSurface, MaterialTheme.typography.bodyMedium)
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
        modifier = Modifier.width(TIME_CELL_WIDTH),
    )
}

private fun roundMinutes(seconds: Int): Int = ((seconds + 30) / 60).coerceAtLeast(1)

private fun leftToRight(text: String): String = Char(LEFT_TO_RIGHT_ISOLATE) + text + Char(POP_DIRECTIONAL_ISOLATE)

private fun clock(minuteOfDay: Int): String = "${clockTime(minuteOfDay)} ${period(minuteOfDay)}"

private fun clockRange(start: Int, end: Int): String =
    if (period(start) == period(end)) {
        "${clockTime(start)}–${clockTime(end)} ${period(end)}"
    } else {
        "${clock(start)}–${clock(end)}"
    }

private fun clockTime(minuteOfDay: Int): String {
    val hour = (minuteOfDay / 60) % 12
    return String.format(Locale.ENGLISH, "%d:%02d", if (hour == 0) 12 else hour, minuteOfDay % 60)
}

private fun period(minuteOfDay: Int): String = if ((minuteOfDay / 60) % 24 < 12) "AM" else "PM"

private val CELL_WIDTH = 64.dp
private val TIME_CELL_WIDTH = 72.dp
private const val BUSY_MINUTES = 5
private const val SLOW_MINUTES = 10
private const val MINUTE_MS = 60_000L
private const val LEFT_TO_RIGHT_ISOLATE = 0x2066
private const val POP_DIRECTIONAL_ISOLATE = 0x2069
