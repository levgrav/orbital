package com.levieby.orbital.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.levieby.orbital.domain.*
import java.time.*

internal fun LazyListScope.upcomingScreen(
    upcoming: Map<LocalDate, List<Anniversary>>,
    zone: ZoneId,
    share: (Anniversary) -> Unit,
) {
    item {
        Text(
            "The next 12 months",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Text(
            "Line up birthdays across your whole constellation of people.",
            color = soft,
            fontSize = 13.sp,
        )
    }
    if (upcoming.isEmpty())
        item {
            Empty(
                "No celebrations in the next year with these filters. Open Orbits for later dates."
            )
        }
    upcoming.forEach { (date, entries) ->
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    date.format(displayDate),
                    color = cream,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                if (entries.size > 1)
                    Text("${entries.size} celebrations!", color = peach, fontSize = 12.sp)
            }
        }
        items(entries) { CelebrationCard(it, zone, share) }
    }
}
