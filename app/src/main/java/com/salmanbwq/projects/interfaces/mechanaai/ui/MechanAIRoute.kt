package com.salmanbwq.projects.interfaces.mechanaai.ui

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import com.salmanbwq.projects.R
import com.salmanbwq.projects.interfaces.livedata.LiveData
import com.salmanbwq.projects.interfaces.mechanaai.MechanAiData
import com.salmanbwq.projects.interfaces.vehicles.VehicleView
import com.salmanbwq.projects.interfaces.witnesses.FailureWitnessesViewModel
import kotlinx.coroutines.launch

@Composable
fun MechanAIRoute(
    navController: NavController,
    mechanAIViewModel: MechanAiData,
    vehicleViewModel: VehicleView,
    liveDataViewModel: LiveData,
    witnessesViewModel: FailureWitnessesViewModel
) {
    val messages by mechanAIViewModel.messages.collectAsState()
    val isThinking by mechanAIViewModel.isThinking.collectAsState()
    val error by mechanAIViewModel.error.collectAsState()
    val liveData by liveDataViewModel.liveData.collectAsState()
    val activeVehicle by vehicleViewModel.activeVehicle.collectAsState()
    val isScanning by witnessesViewModel.isLoading.collectAsState()
    val isConnected by liveDataViewModel.isConnected.collectAsState()

    val witnesses by witnessesViewModel.witnesses.collectAsState()
    val dtcHistory by vehicleViewModel.dtcHistory.collectAsState()

    val systemPrompt = stringResource(R.string.MechanAI_system_prompt)
    val initialPrompt = stringResource(R.string.MechanAI_initial_prompt)
    val ackMessage = stringResource(R.string.MechanAI_ack_message)

    DisposableEffect(systemPrompt, initialPrompt, ackMessage) {
        mechanAIViewModel.updateLocalizedStrings(systemPrompt, initialPrompt, ackMessage)
        onDispose { }
    }

    DisposableEffect(Unit) {
        Log.d("MechanAIRoute", "Starting polling")
        liveDataViewModel.startPolling()

        onDispose {
            Log.d("MechanAIRoute", "Stopping polling")
            liveDataViewModel.stopPolling()
        }
    }

    LaunchedEffect(isConnected) {
        if (isConnected) {
            Log.d("MechanAIRoute", "Auto-scanning DTCs on entry")
            witnessesViewModel.scanNow()
        }
    }

    LaunchedEffect(witnesses, activeVehicle) {
        Log.d("MechanAIRoute", "Updating MechanAI context - DTCs or vehicle changed")
        Log.d("MechanAIRoute", "Active DTCs: ${witnesses.size}")
        mechanAIViewModel.updateContext(
            activeVehicle,
            liveData,
            witnesses,
            emptyList()
        )
    }

    val scope = rememberCoroutineScope()

    val handleAction = { action: MechanAction ->
        scope.launch {
            Log.d("MechanAIRoute", "═══════════════════════════════")
            Log.d("MechanAIRoute", "Action triggered: ${action.label}")
            Log.d("MechanAIRoute", "Witnesses count: ${witnesses.size}")
            witnesses.forEach {
                Log.d("MechanAIRoute", "  → ${it.code}: ${it.description}")
            }

            mechanAIViewModel.sendMessage(action.prompt)
        }
    }

    error?.let { errorMsg ->
        Log.e("MechanAIRoute", "Gemini error: $errorMsg")
    }

    MechanAIScreen(
        navController = navController,
        messages = messages,
        isThinking = isThinking,
        liveData = liveData,
        isConnected = isConnected,
        isScanning = isScanning,
        onAction = handleAction
    )
}