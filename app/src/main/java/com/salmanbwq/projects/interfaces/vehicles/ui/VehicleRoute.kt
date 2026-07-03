package com.salmanbwq.projects.interfaces.vehicles.ui

import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.salmanbwq.projects.interfaces.Routes
import com.salmanbwq.projects.interfaces.vehicles.ObdConnectionState
import com.salmanbwq.projects.interfaces.vehicles.VehicleView
import com.salmanbwq.projects.lib.api.bluetooth.OBDBluetoothManager
import com.salmanbwq.projects.lib.api.firebase.data.Vehicle

@Composable
fun VehicleRoute(
    navController: NavController,
    vehicleViewModel: VehicleView,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bluetooth = remember { OBDBluetoothManager.get() }

    val vehicles by vehicleViewModel.vehicles.collectAsState()
    val activeVehicle by vehicleViewModel.activeVehicle.collectAsState()
    val isLoading by vehicleViewModel.isLoading.collectAsState()
    val error by vehicleViewModel.error.collectAsState()
    val showDialog by vehicleViewModel.showAddDialog.collectAsState()
    val prefillVin by vehicleViewModel.prefillVin.collectAsState()
    val obdConnection by vehicleViewModel.obdConnection.collectAsState()
    val unknownVin = (obdConnection as? ObdConnectionState.Connected)
        ?.takeIf { it.knownVehicle == null }?.vin

    var selectedVehicle by remember(activeVehicle, vehicles) {
        mutableStateOf(activeVehicle ?: vehicles.firstOrNull())
    }

    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                when (intent.action) {
                    BluetoothDevice.ACTION_ACL_CONNECTED ->
                        vehicleViewModel.onBluetoothConnected(bluetooth)

                    BluetoothDevice.ACTION_ACL_DISCONNECTED ->
                        vehicleViewModel.onBluetoothDisconnected()
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        }
        context.registerReceiver(receiver, filter)
        onDispose { context.unregisterReceiver(receiver) }
    }

    LaunchedEffect(Unit) {
        if (bluetooth.isConnected) vehicleViewModel.onBluetoothConnected(bluetooth)
        else vehicleViewModel.onBluetoothDisconnected()
    }

    LaunchedEffect(error) {
        error?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            vehicleViewModel.consumeError()
        }
    }

    VehicleScreen(
        modifier = modifier,
        navController = navController,
        vehicles = vehicles,
        activeVehicle = activeVehicle,
        selectedVehicle = selectedVehicle,
        unknownVin = unknownVin,
        isLoading = isLoading,
        onAddClick = { vehicleViewModel.openAddDialog() },
        onSelectVehicle = { selectedVehicle = it },
        onDeleteVehicle = vehicleViewModel::deleteVehicle,
        onAddUnknownVin = { vehicleViewModel.openAddDialog() },
        onNavigate = { route -> navController.navigate(route) }
    )

    if (showDialog) {
        AddVehicleDialog(
            prefillVin = prefillVin,
            onDismissRequest = vehicleViewModel::closeAddDialog,
            onVehicleAdded = { brand, model, year, fuel, vin ->
                vehicleViewModel.addVehicle(brand, model, year, fuel, vin)
            }
        )
    }
}
