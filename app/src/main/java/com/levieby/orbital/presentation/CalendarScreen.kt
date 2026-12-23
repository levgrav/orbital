package com.levieby.orbital.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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
                            if (n !in 1..month.lengthOfMonth())
                                Spacer(Modifier.weight(1f).height(52.dp))
                            else {
                                val day = month.atDay(n)
                                val entries = days[day].orEmpty()
                                val chosen = selectedDay == day
                                val shape = RoundedCornerShape(13.dp)
                                val colors = entries.map { personColor(it.event) }.distinct()
                                Column(
                                    Modifier.weight(1f)
                                        .padding(2.dp)
                                        .height(49.dp)
                                        .background(
                                            if (chosen) peach.copy(alpha = .18f)
                                            else if (entries.isNotEmpty()) Color(0xFF353153)
                                            else Color.Transparent,
                                            shape,
                                        )
                                        .then(
                                            if (day == today || chosen)
                                                Modifier.border(1.dp, peach, shape)
                                            else Modifier
                                        )
                                        .clickable { select(day) }
                                        .padding(top = 5.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        n.toString(),
                                        fontSize = 14.sp,
                                        color = if (chosen || day == today) peach else cream,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        colors.take(3).forEach {
                                            Box(Modifier.size(6.dp).background(it, CircleShape))
                                        }
                                    }
                                    if (entries.size > 1)
                                        Text("${entries.size}", fontSize = 10.sp, color = soft)
                                }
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
