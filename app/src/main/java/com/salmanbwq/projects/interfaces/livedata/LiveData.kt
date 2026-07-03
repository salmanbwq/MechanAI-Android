package com.salmanbwq.projects.interfaces.livedata

import com.salmanbwq.projects.lib.utils.LiveVehicleData
import kotlinx.coroutines.flow.StateFlow

interface LiveData {
    val liveData: StateFlow<LiveVehicleData>
    val isConnected: StateFlow<Boolean>
    val error: StateFlow<String?>

    fun startPolling()
    fun stopPolling()
}