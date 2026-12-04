package com.samev1ultra.driveos.features.obd

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.samev1ultra.driveos.DriveOsContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ObdViewModel(private val container: DriveOsContainer) : ViewModel() {

    val obdState: StateFlow<ObdTelemetryState> = container.obdManager.state

    private val _showClearDtcDialog = MutableStateFlow(false)
    val showClearDtcDialog: StateFlow<Boolean> = _showClearDtcDialog.asStateFlow()

    private val _dtcActionMessage = MutableStateFlow<String?>(null)
    val dtcActionMessage: StateFlow<String?> = _dtcActionMessage.asStateFlow()

    fun refreshAdapters() {
        container.obdManager.refreshPairedDevices()
    }

    fun connectAdapter(address: String, name: String) {
        viewModelScope.launch {
            container.preferences.setLastObdDevice(name, address)
            container.obdManager.connect(address, name)
        }
    }

    fun disconnect() {
        container.obdManager.disconnect()
    }

    fun requestClearDtcs() {
        _showClearDtcDialog.value = true
    }

    fun dismissClearDtcs() {
        _showClearDtcDialog.value = false
    }

    fun confirmClearDtcs() {
        _showClearDtcDialog.value = false
        viewModelScope.launch {
            container.obdManager.clearTroubleCodes()
                .onSuccess { _dtcActionMessage.value = "Trouble codes cleared and ECU re-scanned." }
                .onFailure { _dtcActionMessage.value = it.message ?: "Failed to clear trouble codes." }
        }
    }

    fun clearActionMessage() {
        _dtcActionMessage.value = null
    }

    class Factory(private val container: DriveOsContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ObdViewModel(container) as T
        }
    }
}
