package com.salmanbwq.projects.interfaces.record.ui

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavController
import com.salmanbwq.projects.interfaces.livedata.LiveData
import com.salmanbwq.projects.interfaces.record.DataRecord
import com.salmanbwq.projects.interfaces.vehicles.VehicleView
import com.salmanbwq.projects.lib.utils.RecordingState

@Composable
fun DataRecorderRoute(
    navController: NavController,
    vehicleViewModel: VehicleView,
    liveDataViewModel: LiveData,
    recorderViewModel: DataRecord,
    vin: String
) {
    val context = LocalContext.current
    val vehicles by vehicleViewModel.vehicles.collectAsState()
    val liveData by liveDataViewModel.liveData.collectAsState()

    val vehicle = vehicles.find { it.vin == vin }

    val recordingState by recorderViewModel.recordingState.collectAsState()
    val elapsedSeconds by recorderViewModel.elapsedSeconds.collectAsState()
    val distanceKm by recorderViewModel.distanceKm.collectAsState()
    val error by recorderViewModel.error.collectAsState()
    val isConnected by liveDataViewModel.isConnected.collectAsState()

    LaunchedEffect(Unit) {
        recorderViewModel.reset()
    }



    LaunchedEffect(isConnected) {
        if (isConnected) liveDataViewModel.startPolling()
        else liveDataViewModel.stopPolling()
    }

    DisposableEffect(Unit) {
        onDispose { liveDataViewModel.stopPolling() }
    }

    LaunchedEffect(recordingState) {
        if (recordingState == RecordingState.Saved) {
            navController.popBackStack()
        }
    }

    LaunchedEffect(error) {
        error?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            recorderViewModel.consumeError()
        }
    }

    DataRecorderScreen(
        liveData = liveData,
        recordingState = recordingState,
        elapsedSeconds = elapsedSeconds,
        distanceKm = distanceKm,
        onStart = { vehicle?.let { recorderViewModel.startRecording(it) } },
        onStop = { vehicle?.let { recorderViewModel.stopRecording(it) } },
        onBack = { navController.popBackStack() }
    )
}