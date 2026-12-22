package com.levieby.orbital

import java.time.*
import java.time.temporal.ChronoUnit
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
    val periodMillis get() = (days * 86_400_000L).roundToLong()
}
enum class EventKind(val title: String) {
    BIRTHDAY("Birthday"), ANNIVERSARY("Anniversary"), EVENT("Other event")
}
data class Event(
    val id: String, val name: String, val date: LocalDate,
    val time: LocalTime?, val zone: ZoneId, val reminders: Set<Planet> = emptySet(), val kind: EventKind = EventKind.EVENT
) {
    val start: Instant get() = date.atTime(time ?: LocalTime.MIDNIGHT).atZone(zone).toInstant()
}
data class Anniversary(val event: Event, val planet: Planet, val number: Long, val instant: Instant, val usesEphemeris: Boolean = false, val aligned: Boolean = false)
data class OrbitProgress(val next: Anniversary, val fraction: Double, val previous: Instant)

enum class Orbit(val title: String) {
    CALENDAR("Calendar-aligned"), JPL("Astronomical (JPL)");

    private fun alignedInstant(event: Event, planet: Planet, number: Long): Instant {
        // Always anchor to the original date so Feb 29 returns in leap years.
        val years = number * (planet.days / Planet.EARTH.days)
        val whole = years.toLong()
        fun anchor(n: Long) = event.date.plusYears(n)
            .atTime(event.time ?: LocalTime.MIDNIGHT).atZone(event.zone).toInstant()
        val start = anchor(whole)
        val span = Duration.between(start, anchor(whole + 1)).toMillis()
        return start.plusMillis(((years - whole) * span).roundToLong())
    }

    private data class Key(val kernel:JplKernel,val origin:Instant,val planet:Planet,val number:Long)
    private val cache=object:LinkedHashMap<Key,Instant>(128,.75f,true) {
        override fun removeEldestEntry(eldest:MutableMap.MutableEntry<Key,Instant>?)=size>4096
    }
    fun at(event: Event, planet: Planet, number: Long): Anniversary {
        require(number >= 1)
        if (this == CALENDAR)
            return Anniversary(event, planet, number, alignedInstant(event, planet, number), aligned = true)
        val kernel=Ephemeris.kernel
        if(kernel!=null) {
            val key=Key(kernel,event.start,planet,number)
            val cached=synchronized(cache){cache[key]}
            val exact=cached?:Ephemeris.returnAt(planet,event.start,number)?.also{ synchronized(cache){cache[key]=it} }
            if(exact!=null)return Anniversary(event,planet,number,exact,true)
        }
        // Outside the data span only: keep a clearly labeled estimate.
        val instant = event.start.plusMillis(Math.multiplyExact(number,planet.periodMillis))
        return Anniversary(event,planet,number,instant)
    }
    fun next(event: Event, planet: Planet, from: Instant): Anniversary {
        var n = (ChronoUnit.MILLIS.between(event.start,from)/planet.periodMillis).coerceAtLeast(1)
        var a=at(event,planet,n)
        while(a.instant<from) a=at(event,planet,++n)
        while(n>1 && at(event,planet,n-1).instant>=from) a=at(event,planet,--n)
        return a
    }
    fun progress(event:Event,planet:Planet,now:Instant):OrbitProgress {
        val next=next(event,planet,now.plusNanos(1))
        val previous=if(next.number==1L)event.start else at(event,planet,next.number-1).instant
        val fraction=if(now<event.start) 0.0 else
            (if (this == JPL) Ephemeris.fraction(planet,event.start,now) else null) ?: run {
                val cycle=Duration.between(previous,next.instant).toMillis().toDouble()
                (Duration.between(previous,now).toMillis()/cycle).coerceIn(0.0,1.0)
            }
        return OrbitProgress(next,fraction,previous)
    }
    fun between(events:List<Event>,planets:Set<Planet>,from:Instant,until:Instant):List<Anniversary> {
        require(until>=from)
        return buildList {
            for(event in events)for(planet in planets) {
                var a=next(event,planet,from)
                while(a.instant<until) { add(a); a=at(event,planet,a.number+1) }
            }
        }.sortedBy{it.instant}
    }
}

