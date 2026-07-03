package com.salmanbwq.projects.interfaces.livedata

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.salmanbwq.projects.lib.api.bluetooth.OBDBluetoothManager

class LiveDataViewModelFactory(
    private val bluetooth: OBDBluetoothManager
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LiveDataViewModel::class.java)) {
            return LiveDataViewModel(bluetooth) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}