package com.salmanbwq.projects.interfaces.dataanalys.ui

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.salmanbwq.projects.interfaces.dataanalys.AnalysisViewModel
import com.salmanbwq.projects.interfaces.dataanalys.AnalysisViewModelFactory
import com.salmanbwq.projects.lib.api.firebase.AppBackendFactory

@Composable
fun DataAnalysisRoute(
    navController: NavController,
    vin: String
) {
    val context = LocalContext.current
    val vm: AnalysisViewModel = viewModel(
        key = vin,
        factory = AnalysisViewModelFactory(AppBackendFactory.get(), vin)
    )

    val period by vm.period.collectAsState()
    val selectedDate by vm.selectedDate.collectAsState()
    val summary by vm.summary.collectAsState()
    val isLoading by vm.isLoading.collectAsState()
    val error by vm.error.collectAsState()

    LaunchedEffect(error) {
        error?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show(); vm.consumeError() }
    }

    DataAnalysisScreen(
        navController = navController,
        period = period,
        selectedDate = selectedDate,
        summary = summary,
        isLoading = isLoading,
        onPeriodChange = vm::setPeriod,
        onPrevious = vm::goToPrevious,
        onNext = vm::goToNext
    )
}