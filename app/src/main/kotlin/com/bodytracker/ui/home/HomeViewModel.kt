package com.bodytracker.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.bodytracker.BodyTrackerApp
import com.bodytracker.data.WeightEntry
import com.bodytracker.data.WeightRepository
import com.bodytracker.health.HealthConnectSync
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HomeViewModel(
    private val repository: WeightRepository,
    private val healthConnectSync: HealthConnectSync
) : ViewModel() {

    val entries: StateFlow<List<WeightEntry>> = repository.allEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val latestEntry: StateFlow<WeightEntry?> = repository.latestEntry
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    // Currently selected weight from the picker (default 70 kg until DB loads)
    private val _weightKg = MutableStateFlow(70f)
    val weightKg: StateFlow<Float> = _weightKg.asStateFlow()

    private val _pendingPhotoPath = MutableStateFlow<String?>(null)
    val pendingPhotoPath: StateFlow<String?> = _pendingPhotoPath.asStateFlow()

    private var prefilled = false

    init {
        // Catches up on entries that couldn't be copied when they were saved
        viewModelScope.launch { healthConnectSync.sync() }
        viewModelScope.launch {
            latestEntry.collect { entry ->
                if (!prefilled && entry != null) {
                    prefilled = true
                    _weightKg.value = entry.weightKg
                }
            }
        }
    }

    fun onWeightSelected(kg: Float) {
        _weightKg.value = kg
    }

    fun incrementWeight() {
        _weightKg.update { (it + 0.1f).coerceAtMost(250f) }
    }

    fun decrementWeight() {
        _weightKg.update { (it - 0.1f).coerceAtLeast(30f) }
    }

    fun setPendingPhoto(path: String) {
        _pendingPhotoPath.value = path
    }

    fun clearPendingPhoto() {
        _pendingPhotoPath.value = null
    }

    fun saveEntry() {
        viewModelScope.launch {
            repository.saveEntry(_weightKg.value, _pendingPhotoPath.value)
            _pendingPhotoPath.value = null
            healthConnectSync.sync()
        }
    }

    fun deleteEntry(entry: WeightEntry) {
        viewModelScope.launch {
            repository.deleteEntry(entry)
            healthConnectSync.delete(entry)
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as BodyTrackerApp
                HomeViewModel(app.repository, app.healthConnectSync)
            }
        }
    }
}
