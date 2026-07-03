package com.salmanbwq.projects.interfaces.report.ui

import android.content.Intent
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.salmanbwq.projects.interfaces.report.ReportState
import com.salmanbwq.projects.interfaces.report.ReportViewModel
import com.salmanbwq.projects.interfaces.report.ReportViewModelFactory
import com.salmanbwq.projects.lib.api.firebase.AppBackendFactory
import java.io.File

@Composable
fun ReportRoute(
    navController: NavController,
    vin: String
) {
    val context = LocalContext.current

    val vm: ReportViewModel = viewModel(
        key = vin,
        factory = ReportViewModelFactory(AppBackendFactory.get(), vin)
    )

    val state by vm.state.collectAsState()
    val selectedPeriod by vm.selectedPeriod.collectAsState()

    LaunchedEffect(state) {
        if (state is ReportState.Done) {
            val filePath = (state as ReportState.Done).filePath
            val file = File(filePath)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY)
            }
            try {
                context.startActivity(intent)
            } catch (e: Exception) {
                Toast.makeText(context, "No hay app para abrir PDF", Toast.LENGTH_SHORT).show()
            }
            vm.reset()
        }
    }

    ReportScreen(
        navController = navController,
        state = state,
        selectedPeriod = selectedPeriod,
        onPeriodSelect = vm::setPeriod,
        onGenerate = { vm.generateReport(context) },
        onDismissError = vm::reset
    )
}
