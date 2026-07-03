package com.salmanbwq.projects.interfaces.vehicles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.salmanbwq.projects.lib.api.firebase.AppBackend

class VehicleViewModelFactory(
    private val backend: AppBackend
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass == VehicleViewModel::class.java)
        return VehicleViewModel(backend) as T
    }
}