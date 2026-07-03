package com.salmanbwq.projects.interfaces.livedata

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.salmanbwq.projects.lib.api.bluetooth.ConnectionState
import com.salmanbwq.projects.lib.api.bluetooth.OBDBluetoothManager
import com.salmanbwq.projects.lib.utils.LiveVehicleData
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

internal class LiveDataViewModel(
    private val bluetooth: OBDBluetoothManager
) : ViewModel(), LiveData {
    private val logger = AppLogger.getLogger(this::class)

    private val _liveData = MutableStateFlow(LiveVehicleData.EMPTY)
    override val liveData: StateFlow<LiveVehicleData> = _liveData.asStateFlow()

    private val _isConnected = MutableStateFlow(bluetooth.isConnected)
    override val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    override val error: StateFlow<String?> = _error.asStateFlow()

    private var pollingJob: Job? = null
    private var connectionObserverJob: Job? = null

    init {
        connectionObserverJob = viewModelScope.launch {
            bluetooth.connectionState.collect { state ->
                val connected = state == ConnectionState.CONNECTED
                _isConnected.value = connected

                logger.info("Connection state changed: $state (connected=$connected)")

                if (!connected && pollingJob?.isActive == true) {
                    logger.info("Connection lost - stopping polling")
                    stopPolling()
                } else if (connected && pollingJob?.isActive != true) {
                    logger.info("Connection restored - restarting polling")
                    startPolling()
                }
            }
        }
    }

    override fun startPolling() {
        if (pollingJob?.isActive == true) {
            logger.info("Polling already active")
            return
        }

        if (!bluetooth.isConnected) {
            logger.warn("Cannot start polling - not connected")
            return
        }

        logger.info("Starting polling")
        logger.info("Calling bluetooth.startLivePolling()")
        bluetooth.startLivePolling()
        logger.info("bluetooth.startLivePolling() called")

        pollingJob = viewModelScope.launch {
            while (isActive) {
                if (bluetooth.isConnected) {
                    try {
                        logger.debug("Calling bluetooth.getLiveData()")
                        val data = bluetooth.getLiveData()
                        logger.debug("Got data: RPM=${data.rpm}, Speed=${data.velocity}, Coolant=${data.coolantTemp}")

                        _liveData.value = data
                        _error.value = null
                    } catch (e: Exception) {
                        logger.error("Polling error: ${e.message}")
                        _error.value = e.message
                    }
                }
                delay(500L)
            }
        }
    }

    override fun stopPolling() {
        logger.info("Stopping polling")
        pollingJob?.cancel()
        pollingJob = null
        bluetooth.stopLivePolling()
    }

    override fun onCleared() {
        super.onCleared()
        logger.info("ViewModel cleared")
        connectionObserverJob?.cancel()
        stopPolling()
    }
}