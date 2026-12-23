package com.levieby.orbital.domain

import java.time.*
import kotlin.math.roundToLong

enum class Family(val title: String) {
    PLANET("Planets"),
    DWARF("Dwarf planets"),
    COMET("Comets"),
}

// The original eight IDs and their ordering are part of the preference and DE440 contracts.
// New rows use the same stable IDs, periods and coverage as tools/ephemeris/catalog.json.
enum class Planet(
    val title: String,
    val days: Double,
    val color: Long,
    val family: Family = Family.PLANET,
    val firstYear: Int = 1550,
    val lastYear: Int = 2650,
    val designation: String = title,
) {
    MERCURY("Mercury", 87.969, 0xFFB9A9A0),
    VENUS("Venus", 224.701, 0xFFFFCC80),
    EARTH("Earth", 365.256, 0xFF80CBC4),
    MARS("Mars", 686.980, 0xFFFF8A65),
    JUPITER("Jupiter", 4332.589, 0xFFD7A77A),
    SATURN("Saturn", 10755.699, 0xFFE7D28D),
    URANUS("Uranus", 30685.400, 0xFF83DCE4),
    NEPTUNE("Neptune", 60189.018, 0xFF90A4FF),
    CERES("Ceres", 1679.853119758983, 0xFFB4B7D9, Family.DWARF, 1601, 2499, "1 Ceres"),
    PLUTO("Pluto", 90981.71647718345, 0xFFEEB996, Family.DWARF, 1601, 2499, "Pluto Barycenter"),
    HAUMEA("Haumea", 103208.1173403618, 0xFFB1DCFF, Family.DWARF, 1601, 2499, "136108 Haumea"),
    MAKEMAKE(
        "Makemake",
        112364.8068762869,
        0xFFEF9482,
        Family.DWARF,
        1601,
        2499,
        "136472 Makemake",
    ),
    ERIS("Eris", 204516.6629430732, 0xFFDFCCF9, Family.DWARF, 1601, 2499, "136199 Eris"),
    HALLEY("Halley", 27728.04608790421, 0xFF78E3CD, Family.COMET, 1900, 2150, "1P/Halley"),
    ENCKE("Encke", 1206.709940576615, 0xFFFFD785, Family.COMET, 1960, 2100, "2P/Encke"),
    CHURYUMOV(
        "67P",
        2353.076067903661,
        0xFF9ABDF9,
        Family.COMET,
        1960,
        2100,
        "67P/Churyumov-Gerasimenko",
    ),
    TEMPEL("Tempel 1", 2038.203058538307, 0xFFFF9FB7, Family.COMET, 1960, 2100, "9P/Tempel 1"),
    SWIFT_TUTTLE(
        "Swift–Tuttle",
        48681.19346262312,
        0xFFC4ABFF,
        Family.COMET,
        1900,
        2150,
        "109P/Swift-Tuttle",
    );

    val small
        get() = family != Family.PLANET

    val first by lazy { LocalDate.of(firstYear, 1, 1).atStartOfDay().toInstant(ZoneOffset.UTC) }
    val last by lazy {
        LocalDate.of(lastYear + 1, 1, 1).atStartOfDay().toInstant(ZoneOffset.UTC).minusMillis(1)
    }

    companion object {
        val defaults by lazy { entries.filter { !it.small }.toSet() }

        fun selection(ids: Set<String>?): Set<Planet> =
            if (ids == null) defaults
            else entries.filter { it.name in ids }.toSet().ifEmpty { defaults }
    }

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
