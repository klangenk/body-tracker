package com.bodytracker.ui.body

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.bodytracker.BodyTrackerApp
import com.bodytracker.data.BodySite
import com.bodytracker.data.Measurement
import com.bodytracker.data.MeasurementDao
import com.bodytracker.data.SiteSelectionStore
import com.bodytracker.tape.TapeClient
import com.bodytracker.tape.TapeEvent
import com.bodytracker.tape.TapeReading
import com.bodytracker.tape.TapeStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MeasureState(
    val tapeSupported: Boolean,
    val tapePermitted: Boolean,
    /** The sites the user wants to measure, from top to bottom. */
    val sites: List<BodySite>,
    /** Null once every site has been measured. */
    val selected: BodySite? = sites.firstOrNull(),
    /** Null while not listening. */
    val tapeStatus: TapeStatus? = null,
    val reading: TapeReading? = null,
    val saved: Set<BodySite> = emptySet(),
    val lastSaved: Measurement? = null,
    val outOfRange: Boolean = false
)

class MeasureViewModel(
    private val dao: MeasurementDao,
    private val tape: TapeClient,
    selectionStore: SiteSelectionStore
) : ViewModel() {

    private val _state = MutableStateFlow(
        MeasureState(tape.isSupported, tape.hasPermissions(), selectionStore.selection.value.sites)
    )
    val state: StateFlow<MeasureState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            selectionStore.selection.collect { selection -> _state.update { it.withSites(selection.sites) } }
        }
    }

    fun refreshPermission() {
        _state.update { it.copy(tapePermitted = tape.hasPermissions()) }
    }

    /** Stays connected to the tape until cancelled. */
    suspend fun listenToTape() {
        try {
            tape.events().collect { event ->
                when (event) {
                    is TapeEvent.StatusChanged ->
                        _state.update { it.copy(tapeStatus = event.status, reading = null) }
                    is TapeEvent.Reading -> {
                        _state.update { it.copy(reading = event.reading) }
                        if (event.reading.savePressed) save(event.reading.millimeters)
                    }
                }
            }
        } finally {
            _state.update { it.copy(tapeStatus = null, reading = null) }
        }
    }

    fun select(site: BodySite) = _state.update { it.copy(selected = site, outOfRange = false) }

    /** Saves for the selected site and moves on to the next one that is still missing. */
    fun save(millimeters: Int) {
        val site = _state.value.selected ?: return
        if (millimeters !in VALID_MILLIMETERS) {
            _state.update { it.copy(outOfRange = true) }
            return
        }
        _state.update {
            val saved = it.saved + site
            it.copy(selected = nextSite(site, it.sites, saved), saved = saved, outOfRange = false)
        }
        viewModelScope.launch {
            val measurement = Measurement(site = site.key, millimeters = millimeters)
            val id = dao.insert(measurement)
            _state.update { it.copy(lastSaved = measurement.copy(id = id)) }
        }
    }

    fun undo() {
        val measurement = _state.value.lastSaved ?: return
        val site = BodySite.fromKey(measurement.site) ?: return
        _state.update {
            it.copy(
                lastSaved = null,
                saved = it.saved - site,
                // It may have been taken off the list since
                selected = if (site in it.sites) site else it.selected
            )
        }
        viewModelScope.launch { dao.deleteById(measurement.id) }
    }

    companion object {
        val VALID_MILLIMETERS = 100..3000

        /** The first of [sites] still missing after [current], starting over at the top. */
        internal fun nextSite(current: BodySite, sites: List<BodySite>, saved: Set<BodySite>): BodySite? =
            (sites.filter { it > current } + sites.filter { it < current }).firstOrNull { it !in saved }

        /** Stays at the selected site if it is still on the list. */
        internal fun MeasureState.withSites(sites: List<BodySite>): MeasureState = when (selected) {
            in sites -> copy(sites = sites)
            null -> copy(sites = sites, selected = sites.firstOrNull { it !in saved })
            else -> copy(sites = sites, selected = nextSite(selected, sites, saved), outOfRange = false)
        }

        /** Accepts both decimal separators; null if it isn't a length in cm within the valid range. */
        internal fun parseCentimeters(text: String): Int? =
            text.trim().replace(',', '.').toBigDecimalOrNull()
                ?.movePointRight(1)
                ?.setScale(0, java.math.RoundingMode.HALF_UP)
                ?.takeIf { it >= VALID_MILLIMETERS.first.toBigDecimal() && it <= VALID_MILLIMETERS.last.toBigDecimal() }
                ?.toInt()

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as BodyTrackerApp
                MeasureViewModel(app.database.measurementDao(), TapeClient(app), app.siteSelection)
            }
        }
    }
}
