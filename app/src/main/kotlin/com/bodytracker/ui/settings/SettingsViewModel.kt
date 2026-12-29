package com.bodytracker.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.bodytracker.BodyTrackerApp
import com.bodytracker.health.HealthConnectSync
import com.bodytracker.health.HealthConnectSync.Availability
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HealthConnectState(
    val availability: Availability,
    val active: Boolean = false,
    val pending: Int = 0,
    val permissionDenied: Boolean = false
)

class SettingsViewModel(private val sync: HealthConnectSync) : ViewModel() {

    private val _state = MutableStateFlow(HealthConnectState(sync.availability()))
    val state: StateFlow<HealthConnectState> = _state.asStateFlow()

    /** Permission and installation can change outside the app, so this runs on every resume. */
    fun refresh() {
        viewModelScope.launch {
            sync.sync()
            updateState()
        }
    }

    fun onPermissionResult(granted: Set<String>) {
        viewModelScope.launch {
            val allowed = granted.containsAll(HealthConnectSync.PERMISSIONS)
            _state.update { it.copy(permissionDenied = !allowed) }
            if (allowed) {
                sync.enable()
                sync.sync()
            }
            updateState()
        }
    }

    fun disable() {
        viewModelScope.launch {
            sync.disable()
            updateState()
        }
    }

    // Leaves permissionDenied alone: this also runs on the resume right after the permission dialog
    private suspend fun updateState() {
        val active = sync.isActive()
        val pending = sync.pendingCount()
        _state.update {
            it.copy(
                availability = sync.availability(),
                active = active,
                pending = pending,
                permissionDenied = it.permissionDenied && !active
            )
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as BodyTrackerApp
                SettingsViewModel(app.healthConnectSync)
            }
        }
    }
}
