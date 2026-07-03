package com.salmanbwq.projects.interfaces.witnesses

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.salmanbwq.projects.lib.api.bluetooth.OBDBluetoothManager

class FailureWitnessesViewModelFactory(
    private val bluetooth: OBDBluetoothManager
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass == FailureWitnessesViewModel::class.java)
        return FailureWitnessesViewModel(bluetooth) as T
    }
}