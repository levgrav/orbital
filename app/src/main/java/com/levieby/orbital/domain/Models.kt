package com.levieby.orbital.domain

import java.time.*
import kotlin.math.roundToLong

enum class Planet(val title: String, val days: Double, val color: Long) {
    MERCURY("Mercury", 87.969, 0xFFB9A9A0),
    VENUS("Venus", 224.701, 0xFFFFCC80),
    EARTH("Earth", 365.256, 0xFF80CBC4),
    MARS("Mars", 686.980, 0xFFFF8A65),
    JUPITER("Jupiter", 4332.589, 0xFFD7A77A),
    SATURN("Saturn", 10755.699, 0xFFE7D28D),
    URANUS("Uranus", 30685.400, 0xFF83DCE4),
    NEPTUNE("Neptune", 60189.018, 0xFF90A4FF);

    val periodMillis
        get() = (days * 86_400_000L).roundToLong()
}

enum class EventKind(val title: String) {
    BIRTHDAY("Birthday"),
    ANNIVERSARY("Anniversary"),
    EVENT("Other event"),
}

data class Event(
    val id: String,
    val name: String,
    val date: LocalDate,
    val time: LocalTime?,
    val zone: ZoneId,
    val reminders: Set<Planet> = emptySet(),
    val kind: EventKind = EventKind.EVENT,
) {
    val start: Instant = date.atTime(time ?: LocalTime.MIDNIGHT).atZone(zone).toInstant()
}

enum class Basis {
    CALENDAR,
    JPL,
    MEAN,
}

data class Anniversary(
    val event: Event,
    val planet: Planet,
    val number: Long,
    val instant: Instant,
    val basis: Basis,
) {
    val usesEphemeris
        get() = basis == Basis.JPL

    val aligned
        get() = basis == Basis.CALENDAR
}

data class OrbitProgress(val next: Anniversary, val fraction: Double, val previous: Instant)
