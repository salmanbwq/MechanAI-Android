package com.salmanbwq.projects.interfaces.initialClass

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import com.salmanbwq.projects.R
import com.salmanbwq.projects.interfaces.Routes
import com.salmanbwq.projects.lib.api.bluetooth.ConnectionState
import com.salmanbwq.projects.lib.api.bluetooth.OBDBluetoothManager
import com.salmanbwq.projects.lib.api.firebase.AppBackendFactory
import com.salmanbwq.projects.lib.viewModals.ScannerUiState
import com.salmanbwq.projects.lib.viewModals.ScannerViewModel
import kotlinx.coroutines.launch

@Composable
fun InitialScreenRoute(
    navController: NavController,
    scannerViewModel: ScannerViewModel,
    modifier: Modifier = Modifier
) {
    val scannerState by scannerViewModel.state.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val btInstance = remember { OBDBluetoothManager.get() }
    val isConnected = scannerState == ScannerUiState.CONNECTED
    val isLogged = AppBackendFactory.get().isLogged()

    val connectionState by btInstance.connectionState.collectAsState()

    LaunchedEffect(connectionState) {
        when (connectionState) {
            ConnectionState.CONNECTION_LOST -> {
                scannerViewModel.setDisconnected()

                Toast.makeText(
                    context,
                    "Conexión OBD perdida - Dispositivo desconectado",
                    Toast.LENGTH_LONG
                ).show()
            }

            ConnectionState.DISCONNECTED -> {
                scannerViewModel.setDisconnected()
            }

            ConnectionState.CONNECTED -> {
            }
        }
    }

    val failuresTitle = stringResource(R.string.Button_Failures_title)
    val failuresDesc = stringResource(R.string.Button_Failures_description)
    val failuresIcon = painterResource(R.drawable.witnesses_icon)

    val liveDataTitle = stringResource(R.string.Button_LiveData_title)
    val liveDataDesc = stringResource(R.string.Button_LiveData_description)
    val liveDataIcon = painterResource(R.drawable.mechanic)

    val vehiclesTitle = stringResource(R.string.Button_Vehicles_title)
    val vehiclesDesc = stringResource(R.string.Button_Vehicles_description)

    val mechanAiTitle = stringResource(R.string.Button_MechanAI_title)
    val mechanAiDesc = stringResource(R.string.Button_MechanAI_description)

    val carsIcon = painterResource(R.drawable.cars)

    val buttons = remember(isLogged, isConnected) {
        buildList {
            add(
                ButtonItem(failuresTitle, failuresDesc, Routes.Witnesses.route, failuresIcon)
                        to isConnected
            )

            add(
                ButtonItem(liveDataTitle, liveDataDesc, Routes.LiveData.route, liveDataIcon)
                        to isConnected
            )

            if (isLogged) {
                add(
                    ButtonItem(vehiclesTitle, vehiclesDesc, Routes.VehicleFunctions.route, carsIcon)
                            to true
                )
                add(
                    ButtonItem(mechanAiTitle, mechanAiDesc, Routes.MechanAI.route, carsIcon)
                            to isConnected
                )
            } else {
                add(
                    ButtonItem(
                        "Iniciar sesión",
                        "Accede para gestionar vehículos",
                        Routes.Login.route,
                        carsIcon
                    )
                            to true
                )
            }
        }
    }

    InitialScreen(
        modifier = modifier,
        scannerState = scannerState,
        isLogged = isLogged,
        btInstance = btInstance,
        onNavigate = { route ->
            if (route == Routes.Login.route && btInstance.isConnected) {
                scope.launch {
                    btInstance.disconnect()
                    scannerViewModel.setDisconnected()
                    navController.navigate(route)
                }
            } else {
                navController.navigate(route)
            }
        },
        onConnect = { scannerViewModel.setConnecting() },
        onDisconnect = {
            scope.launch {
                btInstance.disconnect()
                scannerViewModel.setDisconnected()
            }
        },
        onScannerConnected = { scannerViewModel.setConnected() },
        onScannerDisconnected = { scannerViewModel.setDisconnected() },
        buttons = buttons,
    )
}