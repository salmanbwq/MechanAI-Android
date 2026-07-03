package com.salmanbwq.projects.interfaces

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.salmanbwq.projects.lib.api.bluetooth.DeviceHandle
import com.salmanbwq.projects.lib.api.bluetooth.OBDBluetoothManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
fun BluetoothDevicePickerDialog(
    bluetooth: OBDBluetoothManager,
    onConnected: (DeviceHandle) -> Unit,
    onDisconnected: () -> Unit,
    onDismiss: () -> Unit
) {
    if (bluetooth.isConnected) {
        AlreadyConnectedDialog(
            bluetooth = bluetooth,
            onDisconnected = {
                onDisconnected()
                onDismiss()
            },
            onDismiss = onDismiss
        )
    } else {
        DevicePickerDialog(
            bluetooth = bluetooth,
            onConnected = onConnected,
            onDismiss = onDismiss
        )
    }
}

@Composable
private fun AlreadyConnectedDialog(
    bluetooth: OBDBluetoothManager,
    onDisconnected: () -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var isDisconnecting by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isDisconnecting) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Dispositivo conectado") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Conexión activa con:")
                Text(
                    text = bluetooth.currentDevice?.name ?: "Dispositivo desconocido",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = bluetooth.currentDevice?.id ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Para conectar a otro dispositivo, primero desconéctate del actual.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    scope.launch {
                        isDisconnecting = true
                        bluetooth.disconnect()
                        isDisconnecting = false
                        onDisconnected()
                    }
                },
                enabled = !isDisconnecting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                )
            ) {
                if (isDisconnecting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onError
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Desconectando…")
                } else {
                    Text("Desconectar")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isDisconnecting) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun DevicePickerDialog(
    bluetooth: OBDBluetoothManager,
    onConnected: (DeviceHandle) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()

    var isScanning by remember { mutableStateOf(false) }
    var isConnectingTo by remember { mutableStateOf<DeviceHandle?>(null) }
    var devices by remember { mutableStateOf<List<DeviceHandle>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var scanJob by remember { mutableStateOf<Job?>(null) }

    fun startScan() {
        scanJob?.cancel()
        devices = emptyList()
        error = null
        isScanning = true
        scanJob = scope.launch {
            try {
                bluetooth.search().collect { device ->
                    if (devices.none { it.id == device.id }) {
                        devices = devices + device
                    }
                }
            } catch (e: Exception) {
                error = e.message ?: "Error al buscar dispositivos"
            } finally {
                isScanning = false
            }
        }
    }


    LaunchedEffect(Unit) { startScan() }

    DisposableEffect(Unit) {
        onDispose { scanJob?.cancel() }
    }

    AlertDialog(
        onDismissRequest = { if (isConnectingTo == null) onDismiss() },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Dispositivos Bluetooth")
                    if (isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    }
                }
                IconButton(
                    onClick = { if (!isScanning && isConnectingTo == null) startScan() },
                    enabled = !isScanning && isConnectingTo == null
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refrescar",
                        tint = if (!isScanning && isConnectingTo == null)
                            MaterialTheme.colorScheme.primary
                        else
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    )
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {

                Text(
                    text = when {
                        isScanning && devices.isEmpty() -> "Buscando dispositivos…"
                        isScanning -> "Buscando… (${devices.size} encontrados)"
                        devices.isEmpty() -> "No se encontró ningún dispositivo. Pulsa ↺ para reintentar."
                        else -> "${devices.size} dispositivo(s) encontrado(s)"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                error?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                // Lista de dispositivos con animación de entrada
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 80.dp, max = 320.dp)
                ) {
                    items(devices, key = { it.id }) { device ->
                        AnimatedVisibility(
                            visible = true,
                            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 })
                        ) {
                            DeviceRow(
                                device = device,
                                isConnecting = isConnectingTo?.id == device.id,
                                isAnyConnecting = isConnectingTo != null,
                                onClick = {
                                    scope.launch {
                                        scanJob?.cancel()   // parar escaneo al intentar conectar
                                        isScanning = false
                                        isConnectingTo = device
                                        error = null
                                        val ok = try {
                                            bluetooth.connect(device)
                                        } catch (e: Exception) {
                                            error = e.message ?: "Error al conectar"
                                            false
                                        }
                                        isConnectingTo = null
                                        if (ok) {
                                            onConnected(device)
                                            onDismiss()
                                        } else if (error == null) {
                                            error = "No se pudo conectar al dispositivo."
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = {
                if (isConnectingTo == null) {
                    scanJob?.cancel()
                    onDismiss()
                }
            }) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun DeviceRow(
    device: DeviceHandle,
    isConnecting: Boolean,
    isAnyConnecting: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isAnyConnecting) { onClick() }
            .padding(vertical = 10.dp, horizontal = 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = device.name ?: "Sin nombre",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = device.id,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (isConnecting) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Conectando…", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        HorizontalDivider(modifier = Modifier.padding(top = 10.dp))
    }
}