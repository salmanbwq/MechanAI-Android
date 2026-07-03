package com.salmanbwq.projects.interfaces.record

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.salmanbwq.projects.lib.api.firebase.AppBackend
import com.salmanbwq.projects.lib.api.firebase.data.DriveSnapshot
import com.salmanbwq.projects.lib.api.firebase.data.DrivingSession
import com.salmanbwq.projects.lib.api.firebase.data.Vehicle
import com.salmanbwq.projects.lib.utils.LiveVehicleData
import com.salmanbwq.projects.lib.utils.RecordingState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal class DataRecorderViewModel(
    private val backend: AppBackend,
    private val liveData: StateFlow<LiveVehicleData>
) : ViewModel(), DataRecord {

    private val _recordingState = MutableStateFlow<RecordingState>(RecordingState.Idle)
    override val recordingState: StateFlow<RecordingState> = _recordingState.asStateFlow()

    private val _elapsedSeconds = MutableStateFlow(0L)
    override val elapsedSeconds: StateFlow<Long> = _elapsedSeconds.asStateFlow()

    private val _distanceKm = MutableStateFlow(0f)
    override val distanceKm: StateFlow<Float> = _distanceKm.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    override val error: StateFlow<String?> = _error.asStateFlow()


    private var sessionId: String = ""
    private var startTime: Long = 0L
    private var snapshots: MutableList<DriveSnapshot> = mutableListOf()
    private var timerJob: Job? = null
    private var snapshotJob: Job? = null



    override fun startRecording(vehicle: Vehicle) {
        if (_recordingState.value != RecordingState.Idle) return

        startTime = System.currentTimeMillis()
        sessionId = "${vehicle.vin}_$startTime"
        snapshots.clear()
        _elapsedSeconds.value = 0L
        _distanceKm.value = 0f
        _recordingState.value = RecordingState.Recording


        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                _elapsedSeconds.value++
            }
        }


        snapshotJob = viewModelScope.launch {
            while (true) {
                delay(5000L)
                val current = liveData.value
                val snapshot = DriveSnapshot(
                    timestamp = System.currentTimeMillis(),
                    rpm = current.rpm,
                    velocity = current.velocity,
                    engineLoad = current.engineLoad,
                    fuel = current.fuel,
                    coolantTemp = current.coolantTemp,
                    oilTemp = current.oilTemp,
                    intakeAirTemp = current.intakeAirTemp,
                    mapPressure = current.mapPressure
                )
                snapshots.add(snapshot)
                _distanceKm.value += (current.velocity * 5f) / 3600f
            }
        }
    }


    override fun stopRecording(vehicle: Vehicle) {
        if (_recordingState.value != RecordingState.Recording) return

        timerJob?.cancel()
        snapshotJob?.cancel()
        timerJob = null
        snapshotJob = null

        _recordingState.value = RecordingState.Saving

        viewModelScope.launch {
            try {
                val endTime = System.currentTimeMillis()
                val session = buildSession(vehicle, endTime)

                backend.saveSession(session)
                    .onFailure { throw it }

                snapshots.forEach { snapshot ->
                    backend.saveSnapshot(sessionId, snapshot)
                        .onFailure { throw it }
                }

                _recordingState.value = RecordingState.Saved

            } catch (e: Exception) {
                _error.value = "Error al guardar la sesión: ${e.message}"
                _recordingState.value = RecordingState.Idle
            }
        }
    }


    private fun buildSession(vehicle: Vehicle, endTime: Long): DrivingSession {
        val velocities = snapshots.map { it.velocity }
        val rpms = snapshots.map { it.rpm }
        val loads = snapshots.map { it.engineLoad }
        val coolants = snapshots.map { it.coolantTemp }
        val oils = snapshots.map { it.oilTemp }
        val fuels = snapshots.map { it.fuel }

        val fuelConsumed = if (fuels.size >= 2)
            (fuels.first() - fuels.last()).coerceAtLeast(0).toFloat()
        else 0f

        return DrivingSession(
            id = sessionId,
            vin = vehicle.vin,
            startTime = startTime,
            endTime = endTime,
            durationSeconds = _elapsedSeconds.value,
            distanceKm = _distanceKm.value,
            avgSpeed = if (velocities.isEmpty()) 0f else velocities.average().toFloat(),
            maxSpeed = velocities.maxOrNull() ?: 0,
            avgRpm = if (rpms.isEmpty()) 0f else rpms.average().toFloat(),
            maxRpm = rpms.maxOrNull() ?: 0,
            avgEngineLoad = if (loads.isEmpty()) 0f else loads.average().toFloat(),
            fuelConsumed = fuelConsumed,
            avgCoolantTemp = if (coolants.isEmpty()) 0f else coolants.average().toFloat(),
            avgOilTemp = if (oils.isEmpty()) 0f else oils.average().toFloat(),
            maxOilTemp = oils.maxOrNull() ?: 0
        )
    }

    override fun reset() {
        if (_recordingState.value == RecordingState.Saved) {
            _recordingState.value = RecordingState.Idle
            _elapsedSeconds.value = 0L
            _distanceKm.value = 0f
            snapshots.clear()
        }
    }

    override fun consumeError() {
        _error.value = null
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        snapshotJob?.cancel()
    }
}

