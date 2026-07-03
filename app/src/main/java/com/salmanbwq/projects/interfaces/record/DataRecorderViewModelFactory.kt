package com.salmanbwq.projects.interfaces.record

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.salmanbwq.projects.lib.api.firebase.AppBackend
import com.salmanbwq.projects.lib.utils.LiveVehicleData
import kotlinx.coroutines.flow.StateFlow

class DataRecorderViewModelFactory(
    private val backend: AppBackend,
    private val liveData: StateFlow<LiveVehicleData>
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass == DataRecorderViewModel::class.java)
        return DataRecorderViewModel(backend, liveData) as T
    }
}