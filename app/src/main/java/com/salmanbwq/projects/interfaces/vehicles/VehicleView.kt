package com.salmanbwq.projects.interfaces.vehicles

import com.salmanbwq.projects.lib.api.bluetooth.OBDBluetoothManager
import com.salmanbwq.projects.lib.api.firebase.data.DtcRecord
import com.salmanbwq.projects.lib.api.firebase.data.Vehicle
import kotlinx.coroutines.flow.StateFlow

interface VehicleView {
    val vehicles: StateFlow<List<Vehicle>>
    val activeVehicle: StateFlow<Vehicle?>
    val obdConnection: StateFlow<ObdConnectionState>
    val dtcHistory: StateFlow<List<DtcRecord>>
    val isLoading: StateFlow<Boolean>
    val error: StateFlow<String?>
    val showAddDialog: StateFlow<Boolean>
    val prefillVin: StateFlow<String?>
    fun loadVehicles()
    fun onBluetoothConnected(bluetooth: OBDBluetoothManager)
    fun onBluetoothDisconnected()
    fun addVehicle(brand: String, model: String, year: String, fuel: String, vin: String)
    fun deleteVehicle(vin: String)
    fun selectVehicle(vehicle: Vehicle)
    fun saveDtcScan(vin: String, codes: List<String>)
    fun clearDtcHistory(vin: String)
    fun closeAddDialog()
    fun openAddDialog(prefillVin: String? = null)
    fun consumeError()
}