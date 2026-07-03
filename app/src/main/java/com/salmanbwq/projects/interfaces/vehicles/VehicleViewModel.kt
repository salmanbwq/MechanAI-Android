package com.salmanbwq.projects.interfaces.vehicles

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.salmanbwq.projects.lib.api.bluetooth.OBDBluetoothManager
import com.salmanbwq.projects.lib.api.firebase.AppBackend
import com.salmanbwq.projects.lib.api.firebase.data.DtcRecord
import com.salmanbwq.projects.lib.api.firebase.data.Vehicle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal class VehicleViewModel(
    private val backend: AppBackend,
) : ViewModel(), VehicleView {
    private val logger = AppLogger.getLogger(this::class)

    /** Vehiculos almacenados en la base de datos **/
    private val _vehicles = MutableStateFlow<List<Vehicle>>(emptyList())
    override val vehicles: StateFlow<List<Vehicle>> = _vehicles.asStateFlow()

    /** Vehiculo actualmente conectado por OBD **/
    private val _activeVehicle = MutableStateFlow<Vehicle?>(null)
    override val activeVehicle: StateFlow<Vehicle?> = _activeVehicle.asStateFlow()

    /** Estado de la conexión OBD/Bluetooth (VIN solo existe aquí) **/
    private val _obdConnection = MutableStateFlow<ObdConnectionState>(ObdConnectionState.Idle)
    override val obdConnection: StateFlow<ObdConnectionState> = _obdConnection.asStateFlow()


    /** Historial de DTCs asociados al vehiculo **/
    private val _dtcHistory = MutableStateFlow<List<DtcRecord>>(emptyList())
    override val dtcHistory: StateFlow<List<DtcRecord>> = _dtcHistory.asStateFlow()

    /** Estado de carga **/
    private val _isLoading = MutableStateFlow(false)
    override val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    override val error: StateFlow<String?> = _error.asStateFlow()

    private val _showAddDialog = MutableStateFlow(false)
    override val showAddDialog: StateFlow<Boolean> = _showAddDialog.asStateFlow()

    private val _prefillVin = MutableStateFlow<String?>(null)
    override val prefillVin: StateFlow<String?> = _prefillVin.asStateFlow()

    init {
        if (backend.isLogged()) {
            loadVehicles()
        }
    }



    override fun loadVehicles() {
        viewModelScope.launch {
            _isLoading.value = true
            backend.getVehicles()
                .onSuccess {
                    logger.debug("Vehículos cargados: ${it.size}")
                    _vehicles.value = it
                }
                .onFailure {
                    logger.error("Error cargando vehículos: ${it.message}", it as? Throwable)
                    _error.value = it.message
                }
            _isLoading.value = false
        }
    }


    /**
     * La logica es la siguiente:
     * Si VIN es conocido y está en la lista de vehículos, se selecciona.
     * Si VIN no es conocido, se guarda en _unknownVin y muestra si se quiere registrar
     */
    private fun crossVin(vin: String, list: List<Vehicle>) {
        Log.d("VehicleVM", "crossVin() llamado con vin='$vin'")

        val match = list.find { it.vin.equals(vin, ignoreCase = true) }
        Log.d("VehicleVM", "Match encontrado: $match")

        _obdConnection.value = ObdConnectionState.Connected(vin, match)
        Log.d("VehicleVM", "obdConnection actualizado: ${_obdConnection.value}")

        if (match != null) {
            _activeVehicle.value = match
            Log.d("VehicleVM", "activeVehicle asignado: ${match.brand} ${match.model}")
            loadDtcHistory(match.vin)
        } else {
            Log.d("VehicleVM", "VIN desconocido, esperando que el usuario lo añada")
        }
    }


    override fun onBluetoothConnected(bluetooth: OBDBluetoothManager) {
        Log.d("VehicleVM", "═══ onBluetoothConnected() INICIADO ═══")

        viewModelScope.launch {
            Log.d("VehicleVM", "Corrutina lanzada, intentando obtener VIN...")

            val vin = bluetooth.getVin()
            Log.d("VehicleVM", "VIN obtenido: '$vin'")

            if (vin == null) {
                Log.w("VehicleVM", "VIN es null, saliendo")
                return@launch
            }

            Log.d("VehicleVM", "VIN no es null, cargando vehículos...")

            // Asegurar que tenemos vehículos cargados antes de cruzar
            val list = _vehicles.value.ifEmpty {
                Log.d("VehicleVM", "Lista vacía, pidiendo al backend...")
                backend.getVehicles()
                    .onSuccess {
                        _vehicles.value = it
                        Log.d("VehicleVM", "Vehículos cargados: ${it.size}")
                    }
                    .getOrElse {
                        Log.e("VehicleVM", "Error cargando vehículos: ${it.message}")
                        return@launch
                    }
            }

            Log.d("VehicleVM", "Cruzando VIN: '$vin' con ${list.size} vehículos")
            crossVin(vin, list)
            Log.d("VehicleVM", "crossVin() completado")
        }
    }

    override fun onBluetoothDisconnected() {
        _obdConnection.value = ObdConnectionState.Disconnected
    }



    override fun addVehicle(brand: String, model: String, year: String, fuel: String, vin: String) {
        val yearInt = year.toIntOrNull() ?: run { _error.value = "Año no válido"; return }
        viewModelScope.launch {
            _isLoading.value = true
            backend.addVehicle(
                Vehicle(
                    vin = vin,
                    brand = brand,
                    model = model,
                    year = yearInt,
                    fuel = fuel
                )
            )
                .onSuccess {
                    loadVehicles()
                    val obdVin = (_obdConnection.value as? ObdConnectionState.Connected)?.vin
                    if (obdVin == vin) crossVin(vin, _vehicles.value)
                }
                .onFailure { _error.value = it.message }
            _isLoading.value = false
            _showAddDialog.value = false
            _prefillVin.value = null
        }
    }


    override fun deleteVehicle(vin: String) {
        viewModelScope.launch {
            _isLoading.value = true
            backend.deleteVehicle(vin)
                .onSuccess {
                    if (_activeVehicle.value?.vin == vin) _activeVehicle.value = null
                    loadVehicles()
                }
                .onFailure { _error.value = it.message }
            _isLoading.value = false
        }
    }

    override fun selectVehicle(vehicle: Vehicle) {
        _activeVehicle.value = vehicle
        loadDtcHistory(vehicle.vin)
    }


    override fun saveDtcScan(vin: String, codes: List<String>) {
        if (codes.isEmpty()) return
        viewModelScope.launch {
            backend.saveDtcRecord(vin, codes)
                .onSuccess { loadDtcHistory(vin) }
                .onFailure { _error.value = it.message }
        }
    }

    private fun loadDtcHistory(vin: String) {
        viewModelScope.launch {
            backend.getDtcHistory(vin)
                .onSuccess { _dtcHistory.value = it }
                .onFailure { _error.value = it.message }
        }
    }

    override fun clearDtcHistory(vin: String) {
        viewModelScope.launch {
            _isLoading.value = true
            logger.info("Clearing DTC history for VIN: $vin")
            _dtcHistory.value = emptyList()
            _isLoading.value = false
        }
    }

    override fun openAddDialog(prefillVin: String?) {
        _prefillVin.value = prefillVin
        _showAddDialog.value = true
    }

    override fun closeAddDialog() {
        _showAddDialog.value = false
        _prefillVin.value = null
    }

    override fun consumeError() {
        _error.value = null
    }
}

