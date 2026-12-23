package com.levieby.orbital.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.levieby.orbital.domain.*
import java.time.*
import java.time.format.DateTimeFormatter

private val monthFormat = DateTimeFormatter.ofPattern("MMMM uuuu")

internal fun LazyListScope.calendarScreen(
    state: Dashboard,
    days: Map<LocalDate, List<Anniversary>>,
    share: (Anniversary) -> Unit,
    select: (LocalDate) -> Unit,
) {
    val zone = state.zone
    val today = state.now.atZone(zone).toLocalDate()
    val selectedDay = state.options.day
    val month = YearMonth.from(selectedDay)
    val selectedEvents = days[selectedDay].orEmpty()
    fun moveMonth(delta: Long) {
        val target = month.plusMonths(delta)
        select(if (target == YearMonth.from(today)) today else target.atDay(1))
    }
    item {
        Card(
            colors = CardDefaults.cardColors(containerColor = card),
            shape = RoundedCornerShape(25.dp),
        ) {
            Column(Modifier.padding(10.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { moveMonth(-1) }) { Text("\u2039", fontSize = 28.sp) }
                    Text(
                        month.format(monthFormat),
                        Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    TextButton(onClick = { moveMonth(1) }) { Text("\u203A", fontSize = 28.sp) }
                }
                Row(Modifier.fillMaxWidth()) {
                    listOf("S", "M", "T", "W", "T", "F", "S").forEach {
                        Text(
                            it,
                            Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            color = soft,
                            fontSize = 12.sp,
                        )
                    }
                }
                val offset = month.atDay(1).dayOfWeek.value % 7
                repeat((offset + month.lengthOfMonth() + 6) / 7) { week ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                        repeat(7) { d ->
                            val n = week * 7 + d - offset + 1
                            if (n !in 1..month.lengthOfMonth()) Spacer(Modifier.weight(1f))
                            else {
                                val day = month.atDay(n)
                                CalendarDay(
                                    day,
                                    days[day].orEmpty(),
                                    day == today,
                                    day == selectedDay,
                                    { select(day) },
                                    Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    TextButton(onClick = { select(today) }) { Text("Jump to today") }
                }
            }
        }
    }
    item {
        if (selectedEvents.size > 1) {
            Text(
                "A cosmic group party!",
                color = peach,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
            )
        }
        Text(
            selectedDay.format(displayDate),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        Text(
            "${selectedEvents.size} celebration${if (selectedEvents.size == 1) "" else "s"}  |  ${zone.id}",
            color = soft,
            fontSize = 12.sp,
        )
    }
    if (selectedEvents.isEmpty())
        item {
            Empty(
                if (state.sorted.isEmpty()) "Add a birthday to start the party."
                else "No celebrations on this day. The planets are still on their way!"
            )
        }
    items(selectedEvents) { CelebrationCard(it, zone, share) }
}

/** One marker per filtered celebration in the same order as the detail list. */
internal class DayMarkers(entries: List<Anniversary>) {
    val total = entries.size
    val colors = entries.take(3).map { personColor(it.event) }
    val overflow = total - colors.size
    val overflowLabel = if (overflow > 0) "+$overflow" else null
    val description =
        when (total) {
            0 -> "No celebrations"
            1 -> "1 celebration"
            else -> "$total celebrations"
        }
}

@Composable
private fun CalendarDay(
    day: LocalDate,
    entries: List<Anniversary>,
    today: Boolean,
    chosen: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier,
) {
    val markers = DayMarkers(entries)
    val shape = RoundedCornerShape(13.dp)
    val fill =
        when {
            chosen -> peach.copy(alpha = .18f)
            entries.isNotEmpty() -> Color(0xFF353153)
            else -> Color.Transparent
        }
    // A week takes the height of its tallest day. Text and markers never share a fixed height.
    Column(
        modifier
            .padding(2.dp)
            .heightIn(min = 49.dp)
            .background(fill, shape)
            .then(if (today || chosen) Modifier.border(1.dp, peach, shape) else Modifier)
            .clickable(role = Role.Button, onClick = onSelect)
            .clearAndSetSemantics {
                val prefix = if (today) "Today, " else ""
                contentDescription = prefix + day.format(displayDate) + ", " + markers.description
                selected = chosen
            }
            .padding(start = 2.dp, end = 2.dp, top = 8.dp, bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        DayNumber(day.dayOfMonth.toString(), 14, if (chosen || today) peach else cream)
        if (entries.isNotEmpty()) {
            // Keep the dots together. Only the overflow label moves down on narrow displays.
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    Modifier.width((markers.colors.size * 8 - 2).dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    markers.colors.forEach { color ->
                        Box(Modifier.weight(1f).aspectRatio(1f).background(color, CircleShape))
                    }
                }
                markers.overflowLabel?.let { DayNumber(it, 10, lavender, FontWeight.Bold) }
            }
        }
    }
}

@Composable
private fun DayNumber(
    value: String,
    size: Int,
    color: Color,
    weight: FontWeight = FontWeight.Normal,
) {
    BasicText(
        text = value,
        style =
            MaterialTheme.typography.bodySmall.copy(
                color = color,
                fontWeight = weight,
                fontSize = size.sp,
                lineHeight = 1.2.em,
                letterSpacing = 0.sp,
                textAlign = TextAlign.Center,
            ),
        autoSize = TextAutoSize.StepBased(minFontSize = 4.sp, maxFontSize = size.sp),
        maxLines = 1,
    )
}
