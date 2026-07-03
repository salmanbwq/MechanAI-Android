package com.salmanbwq.projects.interfaces.dataanalys

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.salmanbwq.projects.lib.api.firebase.AppBackend


class AnalysisViewModelFactory(
    private val backend: AppBackend,
    private val vin: String
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass == AnalysisViewModel::class.java)
        return AnalysisViewModel(backend, vin) as T
    }
}