package com.bodytracker.ui.body

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.bodytracker.BodyTrackerApp
import com.bodytracker.data.BodySite
import com.bodytracker.data.MeasurementDao
import com.bodytracker.data.SiteSelection
import com.bodytracker.data.SiteSelectionStore
import com.bodytracker.ui.common.ValuePoint
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BodyViewModel(private val dao: MeasurementDao, private val selectionStore: SiteSelectionStore) : ViewModel() {

    val selection: StateFlow<SiteSelection> = selectionStore.selection

    /** Values in cm for every site that has any, newest first. */
    val history: StateFlow<Map<BodySite, List<ValuePoint>>> = dao.getAll()
        .map { all ->
            BodySite.entries.associateWith { site ->
                all.filter { it.site == site.key }.map { ValuePoint(it.id, it.timestamp, it.centimeters) }
            }.filterValues { it.isNotEmpty() }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    fun choose(selection: SiteSelection) = selectionStore.set(selection)

    fun delete(point: ValuePoint) {
        viewModelScope.launch { dao.deleteById(point.id) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as BodyTrackerApp
                BodyViewModel(app.database.measurementDao(), app.siteSelection)
            }
        }
    }
}
