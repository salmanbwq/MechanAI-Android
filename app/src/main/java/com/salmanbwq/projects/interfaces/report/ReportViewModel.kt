package com.salmanbwq.projects.interfaces.report

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.salmanbwq.projects.lib.api.firebase.AppBackend
import com.salmanbwq.projects.lib.api.firebase.data.DtcRecord
import com.salmanbwq.projects.lib.api.firebase.data.DrivingSession
import com.salmanbwq.projects.lib.api.firebase.data.Vehicle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Calendar

internal class ReportViewModel(
    private val backend: AppBackend,
    private val vin: String
) : ViewModel(), Report {

    private val _state = MutableStateFlow<ReportState>(ReportState.Idle)
    override val state: StateFlow<ReportState> = _state.asStateFlow()

    private val _selectedPeriod = MutableStateFlow(ReportPeriod.MONTH)
    override val selectedPeriod: StateFlow<ReportPeriod> = _selectedPeriod.asStateFlow()


    private var vehicle: Vehicle? = null
    private var dtcHistory: List<DtcRecord> = emptyList()
    private var sessions: List<DrivingSession> = emptyList()

    override fun setPeriod(period: ReportPeriod) {
        _selectedPeriod.value = period
    }


    override fun generateReport(context: Context) {
        viewModelScope.launch {
            _state.value = ReportState.Loading

            try {

                vehicle = backend.getVehicles()
                    .getOrElse { throw it }
                    .find { it.vin == vin }
                    ?: throw Exception("Vehículo no encontrado")


                dtcHistory = backend.getDtcHistory(vin)
                    .getOrElse { throw it }


                val (from, to) = getRangeMillis(_selectedPeriod.value)
                sessions = backend.getSessionsInRange(vin, from, to)
                    .getOrElse { throw it }

                _state.value = ReportState.Generating
                val filePath = PdfGenerator.generate(
                    context = context,
                    vehicle = vehicle!!,
                    dtcHistory = dtcHistory,
                    sessions = sessions,
                    period = _selectedPeriod.value
                )

                _state.value = ReportState.Done(filePath)

            } catch (e: Exception) {
                _state.value = ReportState.Error(e.message ?: "Error desconocido")
            }
        }
    }

    override fun reset() {
        _state.value = ReportState.Idle
    }

    private fun getRangeMillis(period: ReportPeriod): Pair<Long, Long> {
        val to = System.currentTimeMillis()
        val cal = Calendar.getInstance()

        val from = when (period) {
            ReportPeriod.WEEK -> {
                cal.add(Calendar.WEEK_OF_YEAR, -1); cal.timeInMillis
            }

            ReportPeriod.MONTH -> {
                cal.add(Calendar.MONTH, -1); cal.timeInMillis
            }

            ReportPeriod.THREE_MONTHS -> {
                cal.add(Calendar.MONTH, -3); cal.timeInMillis
            }

            ReportPeriod.YEAR -> {
                cal.add(Calendar.YEAR, -1); cal.timeInMillis
            }

            ReportPeriod.ALL -> 0L
        }

        return from to to
    }
}
