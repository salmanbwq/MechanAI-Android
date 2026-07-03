package com.salmanbwq.projects.interfaces

sealed class Routes(val route: String) {
    object Initial : Routes("initial")
    object Login : Routes("login")
    object Register : Routes("register")
    object Settings : Routes("settings")
    object PairBluetooth : Routes("pair_bluetooth")
    object VehicleFunctions : Routes("vehicle_functions")
    object Witnesses : Routes("witnesses")
    object LiveData : Routes("live_data")

    object MechanAI : Routes("mechan_ai")

    object DataRecorder : Routes("data_recorder/{vin}") {
        fun createRoute(vin: String) = "data_recorder/$vin"
    }

    object Analysis : Routes("analysis/{vin}") {
        fun createRoute(vin: String) = "analysis/$vin"
    }

    object Report : Routes("report/{vin}") {
        fun createRoute(vin: String) = "report/$vin"
    }


}