package com.sreekar.metrofriend.ui.faq

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sreekar.metrofriend.R
import com.sreekar.metrofriend.stations.MetroLine

private data class FaqItem(@StringRes val question: Int, @StringRes val answer: Int)

private data class FaqSection(@StringRes val title: Int, val line: MetroLine, val items: List<FaqItem>)

private val sections = listOf(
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
            FaqItem(R.string.faq_hours_q, R.string.faq_hours_a),
            FaqItem(R.string.faq_frequency_q, R.string.faq_frequency_a),
            FaqItem(R.string.faq_fare_q, R.string.faq_fare_a),
            FaqItem(R.string.faq_ticket_q, R.string.faq_ticket_a),
            FaqItem(R.string.faq_change_q, R.string.faq_change_a),
        ),
    ),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FaqScreen() {
    var open by rememberSaveable { mutableStateOf<Int?>(null) }
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.faq_title)) }) }) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            sections.forEach { section ->
                item(key = section.title) { SectionHeader(section) }
                item(key = "group-${section.title}") {
                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                        Column {
                            section.items.forEachIndexed { index, item ->
                                if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.outlineVariant)
                                QuestionRow(
                                    item = item,
                                    expanded = open == item.question,
                                    onToggle = { open = if (open == item.question) null else item.question },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(section: FaqSection) {
    val lineColor = Color(section.line.color)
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
        Text(stringResource(section.title), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun QuestionRow(item: FaqItem, expanded: Boolean, onToggle: () -> Unit) {
    val turn by animateFloatAsState(if (expanded) 180f else 0f, label = "chevron")
    Surface(onClick = onToggle, color = Color.Transparent, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(item.question),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp).rotate(turn),
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Text(
                    stringResource(item.answer),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp, end = 8.dp),
                )
            }
        }
    }
}
