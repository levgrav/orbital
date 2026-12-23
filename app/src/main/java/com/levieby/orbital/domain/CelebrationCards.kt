package com.levieby.orbital.domain

import java.time.ZoneId

const val DOWNLOAD_URL = "https://github.com/levgrav/orbital/releases"

fun ordinal(number: Long): String {
    require(number > 0)
    val suffix =
        if (number % 100 in 11L..13L) "th"
        else
            when (number % 10) {
                1L -> "st"
                2L -> "nd"
                3L -> "rd"
                else -> "th"
            }
    return "$number$suffix"
}

/** Deliberately excludes event identifiers, dates, times, zones and reminder settings. */
data class CardMilestone(
    val name: String,
    val kind: EventKind,
    val planet: Planet,
    val number: Long,
) {
    val occasion
        get() = if (kind == EventKind.BIRTHDAY) "birthday" else "anniversary"

    val label
        get() = "${ordinal(number)} ${planet.title} $occasion"
}

data class CardContent(val entries: List<CardMilestone>, val message: String) {
    init {
        require(entries.isNotEmpty())
    }

    val joint
        get() = entries.size > 1

    val description
        get() = entries.joinToString(". ") { "${it.name}, ${it.label}" } + ". " + message
}

data class CardDraft(
    val choices: List<CardMilestone>,
    val extras: Set<Int> = emptySet(),
    val message: String = "Wishing you a whole universe of joy!",
    val includeLink: Boolean = false,
) {
    init {
        require(choices.isNotEmpty() && extras.all { it in 1..choices.lastIndex })
    }

    fun rename(index: Int, name: String) =
        copy(
            choices =
                choices.mapIndexed { i, item -> if (index == i) item.copy(name = name) else item }
        )

    fun toggle(index: Int): CardDraft {
        require(index in 1..choices.lastIndex)
        return copy(extras = if (index in extras) extras - index else extras + index)
    }

    val content
        get() =
            CardContent(
                choices
                    .filterIndexed { index, _ -> index == 0 || index in extras }
                    .map { it.copy(name = it.name.trim()) },
                message.trim(),
            )

    val shareText
        get() = if (includeLink) DOWNLOAD_URL else null
}

/** A full civil day may have 23 or 25 hours. Include events outside the visible UI filters. */
fun cardFor(
    primary: Anniversary,
    events: List<Event>,
    zone: ZoneId,
    model: Recurrences,
    enabled: Set<Planet> = Planet.defaults,
): CardDraft {
    val day = primary.instant.atZone(zone).toLocalDate()
    val sameDay =
        model.between(
            events,
            enabled,
            day.atStartOfDay(zone).toInstant(),
            day.plusDays(1).atStartOfDay(zone).toInstant(),
        )
    val items = (listOf(primary) + sameDay).distinctBy { Triple(it.event.id, it.planet, it.number) }
    return CardDraft(
        items.map { CardMilestone(it.event.name, it.event.kind, it.planet, it.number) }
    )
}

/** Coordinates in the shared PNG. Extra rows grow vertically instead of shrinking the people. */
data class CardGeometry(val count: Int) {
    init {
        require(count > 0)
    }

    companion object {
        // Keep even the largest ARGB bitmap under 28 MiB.
        const val MAX_HEIGHT = 6750
    }

    val width = 1080
    val height = 1350 + (count - 2).coerceAtLeast(0) * 350
    val messageTop = height - 282

    fun rowTop(index: Int): Int {
        require(count > 1 && index in 0 until count)
        return 306 + index * 350
    }
}
