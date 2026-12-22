package com.levieby.orbital.domain

import java.time.*
import kotlin.math.roundToLong

class CalendarAlignedCalculator : CalculationMethod {
    override fun anniversary(event: Event, planet: Planet, number: Long): Anniversary {

        // Always anchor to the original date so Feb 29 returns in leap years.
        val years = number * (planet.days / Planet.EARTH.days)
        val whole = years.toLong()
        fun anchor(n: Long) =
            event.date
                .plusYears(n)
                .atTime(event.time ?: LocalTime.MIDNIGHT)
                .atZone(event.zone)
                .toInstant()
        val start = anchor(whole)
        val span = Duration.between(start, anchor(whole + 1)).toMillis()
        val instant = start.plusMillis(((years - whole) * span).roundToLong())
        return Anniversary(event, planet, number, instant, Basis.CALENDAR)
    }
}
