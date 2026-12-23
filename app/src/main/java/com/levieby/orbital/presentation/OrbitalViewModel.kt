package com.levieby.orbital.presentation

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.levieby.orbital.domain.*
import java.time.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class OrbitalViewModel(
    private val library: ManageLibrary,
    private val query: DashboardQuery,
    private val clock: Clock,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val cpu: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {
    private val writes = Mutex()
    private var options = Options(clock.instant().atZone(ZoneId.systemDefault()).toLocalDate())
    private var current: Library? = null
    private var calculation: Job? = null
    var screen by mutableStateOf<Dashboard?>(null)
        private set

    var warning by mutableStateOf<String?>(null)
        private set

    init {
        reload()
    }

    fun reload() = transact { library.load() }

    fun save(event: Event) = transact { library.change { it.save(event) } }

    fun delete(id: String) = transact { library.change { it.remove(id) } }

    fun selectBodies(bodies: Set<Planet>) = transact {
        library.change { it.copy(enabled = bodies) }
    }

    fun choose(id: String) = transact { library.change { it.copy(methodId = id) } }

    private fun transact(action: () -> LibraryResult) {
        viewModelScope.launch {
            writes.withLock {
                try {
                    val result = withContext(io) { action() }
                    if (current?.enabled != result.library.enabled)
                        options = options.copy(planets = result.library.enabled)
                    current = result.library
                    val ids = result.library.events.map { it.id }.toSet()
                    options =
                        options.copy(
                            person = options.person?.takeIf { it in ids },
                            focus = options.focus?.takeIf { it in ids },
                            atBirth = options.atBirth && ids.isNotEmpty(),
                        )
                    warning =
                        if (result.alarmFailed)
                            "Reminders could not be scheduled. Check notification settings and retry."
                        else null
                    refresh()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    warning =
                        "Could not read or save celebrations. Check device storage. Retry to reload saved data."
                }
            }
        }
    }

    var draft by mutableStateOf<CardDraft?>(null)
        private set

    private var preparing: Job? = null

    fun openCard(item: Anniversary) {
        val source = screen ?: return
        preparing?.cancel()
        preparing =
            viewModelScope.launch {
                try {
                    draft = withContext(cpu) { query.card(item, source) }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    warning = "Could not prepare this card. Please try again."
                }
            }
    }

    fun updateCard(value: CardDraft?) {
        draft = value
    }

    fun dismissWarning() {
        warning = null
    }

    fun update(transform: (Options) -> Options) {
        options = transform(options)
        refresh()
    }

    fun refresh() {
        val data = current ?: return
        val request = options
        calculation?.cancel()
        calculation =
            viewModelScope.launch {
                try {
                    screen =
                        withContext(cpu) {
                            query.run(data, request, clock.instant(), ZoneId.systemDefault())
                        }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    options = screen?.options ?: request.copy(tab = Tab.CALENDAR, choosing = false)
                    warning = "Could not calculate this view. Retry to refresh."
                }
            }
    }
}
