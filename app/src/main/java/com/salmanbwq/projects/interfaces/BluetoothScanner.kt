package com.salmanbwq.projects.interfaces

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.salmanbwq.projects.lib.api.bluetooth.OBDBluetoothManager

@Composable
fun BluetoothScanPermissionWrapper(
    core: OBDBluetoothManager,
    onDismissRequest: () -> Unit,
    onConnectionSuccess: () -> Unit,
    onDisconnectionSuccess: () -> Unit
) {
    var hasPermissions by remember { mutableStateOf(false) }
    var askedOnce by remember { mutableStateOf(false) }

    val permissions = remember {
        buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_SCAN)
                add(Manifest.permission.BLUETOOTH_CONNECT)
            } else {
                add(Manifest.permission.ACCESS_FINE_LOCATION)
            }
        }.toTypedArray()
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasPermissions = result.values.all { it }
        askedOnce = true
    }

    LaunchedEffect(Unit) { launcher.launch(permissions) }

    if (!hasPermissions && askedOnce) {
        AlertDialog(
            onDismissRequest = { onDismissRequest() },
            title = { Text("Permisos Bluetooth") },
            text = {
                Text(
                    "La app necesita permisos de Bluetooth (y ubicación en algunas versiones) " +
                            "para buscar y conectar con el escáner OBD2."
                )
            },
            confirmButton = {
                TextButton(onClick = { launcher.launch(permissions) }) { Text("Volver a intentar") }
            },
            dismissButton = {
                TextButton(onClick = { onDismissRequest() }) { Text("Cancelar") }
            }
        )
        return
    }


    if (!hasPermissions) return

    BluetoothDevicePickerDialog(
        bluetooth = core,
        onConnected = { onConnectionSuccess() },
        onDisconnected = { onDisconnectionSuccess() },
        onDismiss = { onDismissRequest() }
    )
}