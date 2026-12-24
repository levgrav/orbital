package com.levieby.orbital

import android.app.Application
import com.levieby.orbital.data.*
import com.levieby.orbital.domain.*
import com.levieby.orbital.presentation.*
import java.time.Clock
import kotlinx.coroutines.*

class OrbitalApplication : Application() {
    val worker = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        worker.launch { CardCache(cacheDir).removeExpired() }
    }

    private val clock = Clock.systemUTC()
    private val positions by lazy { AssetPositions(this) }
    private val entries by lazy {
        listOf(
            MethodLabel(
                "CALENDAR",
                "Calendar-aligned",
                "Keeps Earth birthdays in the original time zone. All bodies scale their reference periods to calendar years. Feb 29 uses Feb 28 in common years.",
            ) to Recurrences(CalendarAlignedCalculator()),
            MethodLabel(
                "JPL",
                "Astronomical (JPL)",
                "Predicts returns to the original angle around the Sun. Earth can land on a different date. Small bodies use sampled Horizons estimates within coverage, then mean periods.",
            ) to Recurrences(AstronomicalCalculator(LongitudeReturns(positions))),
        )
    }
    private val methods = MethodLookup { id -> entries.single { it.first.id == id }.second }

    val library by lazy {
        val prefs = getSharedPreferences("orbital", MODE_PRIVATE)
        val reminders =
            ReminderCoordinator(methods, clock, AndroidAlarm(this, prefs), AndroidNotifier(this))
        ManageLibrary(Preferences(prefs, methods), reminders)
    }

    fun viewModel() =
        OrbitalViewModel(
            library,
            DashboardQuery(methods, entries.map { it.first }, SolarTracks(positions)),
            clock,
        )
}
