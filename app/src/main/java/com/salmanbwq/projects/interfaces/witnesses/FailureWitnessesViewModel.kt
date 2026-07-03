package com.salmanbwq.projects.interfaces.witnesses

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.salmanbwq.projects.lib.api.bluetooth.OBDBluetoothManager
import com.salmanbwq.projects.lib.utils.FailureWitness
import com.salmanbwq.projects.lib.utils.Witnesses
import com.salmanbwq.projects.lib.utils.WitnessesStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class FailureWitnessesViewModel(
    private val bluetooth: OBDBluetoothManager
) : ViewModel() {

    private val _witnesses = MutableStateFlow<List<FailureWitness>>(emptyList())
    val witnesses: StateFlow<List<FailureWitness>> = _witnesses.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun scanNow() {
        if (!bluetooth.isConnected) {
            _error.value = "No hay conexión activa con el escáner."
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val raw = bluetooth.getWitnesses()
                _witnesses.value = raw.mapIndexed { index, w -> w.toFailureWitness(index) }
            } catch (e: Exception) {
                _error.value = e.message ?: "Error al leer los fallos."
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun consumeError() { _error.value = null }
}


private fun Witnesses.toFailureWitness(index: Int): FailureWitness {
    val status = when {
        state.length >= 2 && state[1] == '0' -> WitnessesStatus.ERROR
        state.length >= 2 && state[1] == '1' -> WitnessesStatus.WARNING
        else -> WitnessesStatus.ERROR
    }
    return FailureWitness(
        id          = index,
        code        = state,                  // código DTC original
        description = dtcDescription(state),
        status      = status
    )
}

private fun dtcDescription(code: String): String = when (code) {
    "P0100" -> "Flujo de masa de aire"
    "P0101" -> "Rango/rendimiento MAF"
    "P0110" -> "Sensor temperatura aire admisión"
    "P0115" -> "Sensor temperatura refrigerante"
    "P0116" -> "Rango/rendimiento temperatura refrigerante"
    "P0120" -> "Sensor posición acelerador A"
    "P0121" -> "Rango/rendimiento TPS A"
    "P0130" -> "Sonda lambda banco 1 sensor 1"
    "P0131" -> "Tensión baja sonda lambda B1S1"
    "P0132" -> "Tensión alta sonda lambda B1S1"
    "P0171" -> "Mezcla pobre banco 1"
    "P0172" -> "Mezcla rica banco 1"
    "P0200" -> "Circuito inyector"
    "P0300" -> "Fallo de encendido aleatorio"
    "P0301" -> "Fallo encendido cilindro 1"
    "P0302" -> "Fallo encendido cilindro 2"
    "P0303" -> "Fallo encendido cilindro 3"
    "P0304" -> "Fallo encendido cilindro 4"
    "P0325" -> "Sensor de detonación banco 1"
    "P0335" -> "Sensor posición cigüeñal A"
    "P0340" -> "Sensor posición árbol de levas A"
    "P0400" -> "Flujo EGR"
    "P0401" -> "Flujo EGR insuficiente"
    "P0402" -> "Flujo EGR excesivo"
    "P0420" -> "Eficiencia catalizador banco 1"
    "P0430" -> "Eficiencia catalizador banco 2"
    "P0440" -> "Sistema evaporativo emisiones"
    "P0500" -> "Sensor velocidad vehículo"
    "P0505" -> "Sistema ralentí"
    "P0600" -> "Bus CAN / comunicación"
    "P0601" -> "Error memoria interna ECU"
    "P0700" -> "Sistema control transmisión"
    "C0031" -> "Sensor velocidad rueda delantera izq."
    "C0034" -> "Sensor velocidad rueda delantera dcha."
    "C0037" -> "Sensor velocidad rueda trasera izq."
    "C0040" -> "Sensor velocidad rueda trasera dcha."
    "C0110" -> "Motor bomba ABS"
    "C0121" -> "Válvula solenoide ABS"
    "B0001" -> "Circuito airbag conductor"
    "B0002" -> "Circuito airbag acompañante"
    "B1000" -> "ECU sistema confort"
    "U0001" -> "Bus CAN de alta velocidad"
    "U0100" -> "Comunicación perdida ECU motor"
    "U0101" -> "Comunicación perdida TCM"
    "U0155" -> "Comunicación perdida cuadro instrumentos"
    else -> code
}

