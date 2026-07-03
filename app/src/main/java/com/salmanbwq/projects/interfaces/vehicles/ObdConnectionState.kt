package com.salmanbwq.projects.interfaces.vehicles

import com.salmanbwq.projects.lib.api.firebase.data.Vehicle

/**
 * Representa el estado de la conexión OBD/Bluetooth actual.
 * Local a la sesión activa; se limpia al desconectar.
 */
sealed class ObdConnectionState {
    object Idle : ObdConnectionState()
    data class Connected(
        val vin: String,
        val knownVehicle: Vehicle? = null
    ) : ObdConnectionState()

    object Disconnected : ObdConnectionState()
}
