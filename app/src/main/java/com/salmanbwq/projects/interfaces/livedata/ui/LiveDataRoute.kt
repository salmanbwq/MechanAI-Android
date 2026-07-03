package com.salmanbwq.projects.interfaces.livedata.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.*
import androidx.navigation.NavController
import com.salmanbwq.projects.interfaces.livedata.LiveData

@Composable
fun LiveDataRoute(
    navController: NavController,
    liveDataViewModel: LiveData
) {
    val liveData by liveDataViewModel.liveData.collectAsState()
    val isConnected by liveDataViewModel.isConnected.collectAsState()

    DisposableEffect(Unit) {
        liveDataViewModel.startPolling()
        onDispose {
            liveDataViewModel.stopPolling()
        }
    }

    BackHandler {
        navController.popBackStack()
    }

    LiveDataScreen(
        liveData = liveData,
        isConnected = isConnected,
        onBackClick = {
            navController.popBackStack()
        }
    )
}