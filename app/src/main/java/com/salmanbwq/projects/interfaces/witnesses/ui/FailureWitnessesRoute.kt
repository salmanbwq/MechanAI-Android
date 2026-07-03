package com.salmanbwq.projects.interfaces.witnesses.ui

import android.widget.Toast
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavController
import com.salmanbwq.projects.interfaces.vehicles.VehicleView
import com.salmanbwq.projects.interfaces.witnesses.FailureWitnessesViewModel
import com.salmanbwq.projects.lib.api.bluetooth.OBDBluetoothManager

@Composable
fun FailureWitnessesRoute(
    navController: NavController,
    vm: FailureWitnessesViewModel,
    vehicleViewModel: VehicleView
) {
    val context = LocalContext.current

    val witnesses by vm.witnesses.collectAsState()
    val isLoading by vm.isLoading.collectAsState()
    val error by vm.error.collectAsState()
    val activeVehicle by vehicleViewModel.activeVehicle.collectAsState()
    val bluetooth = remember { OBDBluetoothManager.get() }

    var isConnected by remember { mutableStateOf(bluetooth.isConnected) }


    LaunchedEffect(witnesses, isLoading) {
        if (!isLoading && witnesses.isNotEmpty()) {
            val vin = activeVehicle?.vin ?: return@LaunchedEffect
            val codes = witnesses.map { it.code }
            vehicleViewModel.saveDtcScan(vin, codes)
        }
    }

    LaunchedEffect(error) {
        error?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            vm.consumeError()
        }
    }

    FailureWitnessesScreen(
        navController = navController,
        failureIcons  = witnesses,
        isLoading     = isLoading,
        isConnected   = isConnected,
        onScanClick   = vm::scanNow
    )
}