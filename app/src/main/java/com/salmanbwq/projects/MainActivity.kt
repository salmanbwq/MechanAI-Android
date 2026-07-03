package com.salmanbwq.projects

import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.google.firebase.auth.FirebaseAuth
import com.salmanbwq.projects.interfaces.*
import com.salmanbwq.projects.interfaces.dataanalys.ui.DataAnalysisRoute
import com.salmanbwq.projects.interfaces.initialClass.InitialScreenRoute
import com.salmanbwq.projects.interfaces.livedata.ui.LiveDataRoute
import com.salmanbwq.projects.interfaces.livedata.LiveDataViewModel
import com.salmanbwq.projects.interfaces.livedata.LiveDataViewModelFactory
import com.salmanbwq.projects.interfaces.login.LoginRoute
import com.salmanbwq.projects.interfaces.register.RegisterRoute
import com.salmanbwq.projects.interfaces.mechanaai.ui.MechanAIRoute
import com.salmanbwq.projects.interfaces.mechanaai.MechanAIViewModel
import com.salmanbwq.projects.interfaces.mechanaai.MechanAIViewModelFactory
import com.salmanbwq.projects.interfaces.record.ui.DataRecorderRoute
import com.salmanbwq.projects.interfaces.record.DataRecorderViewModel
import com.salmanbwq.projects.interfaces.record.DataRecorderViewModelFactory
import com.salmanbwq.projects.interfaces.report.ui.ReportRoute
import com.salmanbwq.projects.interfaces.settings.ui.SettingsRoute
import com.salmanbwq.projects.interfaces.vehicles.VehicleViewModel
import com.salmanbwq.projects.interfaces.vehicles.VehicleViewModelFactory
import com.salmanbwq.projects.interfaces.vehicles.ui.VehicleRoute
import com.salmanbwq.projects.interfaces.witnesses.FailureWitnessesViewModel
import com.salmanbwq.projects.interfaces.witnesses.FailureWitnessesViewModelFactory
import com.salmanbwq.projects.interfaces.witnesses.ui.FailureWitnessesRoute
import com.salmanbwq.projects.lib.api.bluetooth.OBDBluetoothManager
import com.salmanbwq.projects.lib.api.firebase.AppBackendFactory
import com.salmanbwq.projects.ui.theme.OBD2ScannerTheme

class MainActivity : ComponentActivity() {
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        OBDBluetoothManager.init(this)
        enableEdgeToEdge()
        setContent { OBD2ScannerTheme { AppNavigation() } }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
fun AppNavigation() {
    val firebaseAuth = remember { FirebaseAuth.getInstance() }
    var userId by remember { mutableStateOf(firebaseAuth.currentUser?.uid ?: "anonymous") }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            userId = auth.currentUser?.uid ?: "anonymous"
        }
        firebaseAuth.addAuthStateListener(listener)
        onDispose { firebaseAuth.removeAuthStateListener(listener) }
    }

    key(userId) {
        AppNavigationContent(userId = userId)
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun AppNavigationContent(userId: String) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val bluetooth = OBDBluetoothManager.get()
    val backend = AppBackendFactory.get()
    val startDestination = if (backend.isLogged()) Routes.Initial.route else Routes.Login.route

    val vehicleViewModel: VehicleViewModel = viewModel(
        key = "vehicle_$userId",
        factory = VehicleViewModelFactory(backend)
    )
    val liveDataViewModel: LiveDataViewModel = viewModel(
        key = "livedata_$userId",
        factory = LiveDataViewModelFactory(bluetooth)
    )
    val failureWitnessesViewModel: FailureWitnessesViewModel = viewModel(
        key = "witnesses_$userId",
        factory = FailureWitnessesViewModelFactory(bluetooth)
    )
    val mechanAIViewModel: MechanAIViewModel = viewModel(
        key = "mechanai_$userId",
        factory = MechanAIViewModelFactory()
    )
    val dataRecorderViewModel: DataRecorderViewModel = viewModel(
        key = "recorder_$userId",
        factory = DataRecorderViewModelFactory(
            backend = backend,
            liveData = liveDataViewModel.liveData
        )
    )

    var lastBackPress by remember { mutableLongStateOf(0L) }
    BackHandler {
        val now = System.currentTimeMillis()
        if (now - lastBackPress < 2000) {
            (context as? android.app.Activity)?.finish()
        } else {
            lastBackPress = now
            Toast.makeText(context, "Pulsa de nuevo para salir", Toast.LENGTH_SHORT).show()
        }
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

    NavHost(navController = navController, startDestination = startDestination) {

        composable(Routes.Initial.route) {
            InitialScreenRoute(navController, viewModel(key = "scanner_$userId"))
        }
        composable(Routes.Login.route) { LoginRoute(navController) }
        composable(Routes.Register.route) { RegisterRoute(navController) }
        composable(Routes.PairBluetooth.route) {
            InitialScreenRoute(navController, viewModel(key = "scanner_$userId"))
        }
        composable(Routes.Settings.route) { SettingsRoute(navController) }

        composable(Routes.VehicleFunctions.route) {
            VehicleRoute(navController, vehicleViewModel)
        }
        composable(Routes.Witnesses.route) {
            FailureWitnessesRoute(navController, failureWitnessesViewModel, vehicleViewModel)
        }
        composable(Routes.LiveData.route) {
            LiveDataRoute(navController, liveDataViewModel)
        }
        composable(Routes.MechanAI.route) {
            MechanAIRoute(
                navController = navController,
                mechanAIViewModel = mechanAIViewModel,
                vehicleViewModel = vehicleViewModel,
                liveDataViewModel = liveDataViewModel,
                witnessesViewModel = failureWitnessesViewModel
            )
        }

        composable(
            route = Routes.DataRecorder.route,
            arguments = listOf(navArgument("vin") { type = NavType.StringType })
        ) { backStackEntry ->
            val vin = backStackEntry.arguments?.getString("vin") ?: return@composable
            DataRecorderRoute(
                navController = navController,
                vehicleViewModel = vehicleViewModel,
                liveDataViewModel = liveDataViewModel,
                recorderViewModel = dataRecorderViewModel,
                vin = vin
            )
        }

        composable(
            route = Routes.Analysis.route,
            arguments = listOf(navArgument("vin") { type = NavType.StringType })
        ) { backStackEntry ->
            val vin = backStackEntry.arguments?.getString("vin") ?: return@composable
            DataAnalysisRoute(navController = navController, vin = vin)
        }

        composable(
            route = Routes.Report.route,
            arguments = listOf(navArgument("vin") { type = NavType.StringType })
        ) { backStackEntry ->
            val vin = backStackEntry.arguments?.getString("vin") ?: return@composable
            ReportRoute(navController = navController, vin = vin)
        }
    }
}