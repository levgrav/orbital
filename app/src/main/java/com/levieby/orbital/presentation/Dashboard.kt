package com.levieby.orbital.presentation

import com.levieby.orbital.domain.*
import java.time.*

enum class Tab {
    CALENDAR,
    UPCOMING,
    ORBITS,
    PEOPLE,
    SPACE,
}

data class Options(
    val day: LocalDate,
    val tab: Tab = Tab.CALENDAR,
    val planets: Set<Planet> = Planet.entries.toSet(),
    val person: String? = null,
    val focus: String? = null,
    val atBirth: Boolean = false,
    val choosing: Boolean = false,
)

data class MethodLabel(val id: String, val title: String, val description: String)

data class Choice(val label: MethodLabel, val example: Anniversary?)

sealed interface Content {
    data class Dates(val days: Map<LocalDate, List<Anniversary>>) : Content

    data class People(val next: Map<String, Anniversary>) : Content

    data class Orbits(
        val progress: Map<Planet, OrbitProgress>,
        val marks: Map<Planet, List<Anniversary>>,
    ) : Content

    data class Space(val time: Instant, val tracks: List<Track>) : Content
}

data class Dashboard(
    val options: Options,
    val now: Instant,
    val zone: ZoneId,
    val sorted: List<Event>,
    val focus: Event?,
    val method: MethodLabel,
    val choices: List<Choice>,
    val content: Content,
    val enabled: Set<Planet> = Planet.defaults,
)

/** Only compute the active tab. Reuse the timeline marks for both charts. */
class DashboardQuery(
    private val methods: MethodLookup,
    private val labels: List<MethodLabel>,
    private val solar: SolarTracks,
) {
    fun card(primary: Anniversary, state: Dashboard) =
        cardFor(primary, state.sorted, state.zone, methods.resolve(state.method.id), state.enabled)

    fun run(library: Library, options: Options, now: Instant, zone: ZoneId): Dashboard {
        val enabled = Planet.entries.filter { it in library.enabled }.toSet()
        val sorted =
            library.events.sortedWith(
                compareBy<Event> { it.kind != EventKind.BIRTHDAY }.thenBy { it.name.lowercase() }
            )
        val visible = sorted.filter { it.id == options.person }.ifEmpty { sorted }
        val focus = sorted.firstOrNull { it.id == options.focus } ?: sorted.firstOrNull()
        val method = methods.resolve(library.methodId)
        val through = now.atZone(zone).plusYears(1).toInstant()

        val content =
            when (options.tab) {
                Tab.CALENDAR,
                Tab.UPCOMING -> {
                    val month = YearMonth.from(options.day)
                    val upcoming = options.tab == Tab.UPCOMING
                    val from = if (upcoming) now else month.atDay(1).atStartOfDay(zone).toInstant()
                    val until =
                        if (upcoming) through
                        else month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant()
                    Content.Dates(
                        method
                            .between(visible, enabled.intersect(options.planets), from, until)
                            .groupBy { it.instant.atZone(zone).toLocalDate() }
                    )
                }
                Tab.PEOPLE ->
                    Content.People(
                        sorted.associate { event ->
                            event.id to
                                enabled.map { method.next(event, it, now) }.minBy { it.instant }
                        }
                    )
                Tab.ORBITS ->
                    if (focus == null) Content.Orbits(emptyMap(), emptyMap())
                    else {
                        val progress = enabled.associateWith { method.progress(focus, it, now) }
                        val marks = method.between(listOf(focus), enabled, now, through)
                        Content.Orbits(progress, marks.groupBy { it.planet })
                    }
                Tab.SPACE -> {
                    val time = if (options.atBirth && focus != null) focus.start else now
                    Content.Space(time, solar.calculate(focus, time, enabled))
                }
            }
        val example = if (content is Content.Dates) visible.firstOrNull() else focus
        val choices = if (options.choosing) compare(example, now) else emptyList()
        return Dashboard(
            options,
            now,
            zone,
            sorted,
            focus,
            labels.first { it.id == library.methodId },
            choices,
            content,
            enabled,
        )
    }

    private fun compare(event: Event?, now: Instant): List<Choice> {
        val number = event?.let { methods.resolve("CALENDAR").next(it, Planet.EARTH, now).number }
        return labels.map { label ->
            val result =
                if (event != null && number != null)
                    methods.resolve(label.id).at(event, Planet.EARTH, number)
                else null
            Choice(label, result)
        }
    }
}
