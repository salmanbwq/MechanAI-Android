package com.salmanbwq.projects.interfaces.report

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.salmanbwq.projects.lib.api.firebase.AppBackend

class ReportViewModelFactory(
    private val backend: AppBackend,
    private val vin: String
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass == ReportViewModel::class.java)
        return ReportViewModel(backend, vin) as T
    }
}