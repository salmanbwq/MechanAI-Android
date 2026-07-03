package com.salmanbwq.projects.interfaces.record

import com.salmanbwq.projects.lib.api.firebase.data.Vehicle
import com.salmanbwq.projects.lib.utils.RecordingState
import kotlinx.coroutines.flow.StateFlow

interface DataRecord {
    val recordingState: StateFlow<RecordingState>
    val elapsedSeconds: StateFlow<Long>
    val distanceKm: StateFlow<Float>
    val error: StateFlow<String?>
    fun startRecording(vehicle: Vehicle)

    fun stopRecording(vehicle: Vehicle)
    fun reset()
    fun consumeError()
}