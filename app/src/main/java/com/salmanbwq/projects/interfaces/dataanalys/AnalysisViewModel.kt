package com.salmanbwq.projects.interfaces.dataanalys

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.salmanbwq.projects.lib.api.firebase.AppBackend
import com.salmanbwq.projects.lib.api.firebase.data.DrivingSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * Class in charge of processing and storing all relevant data for DataAnalyseScreen
 */
internal class AnalysisViewModel(
    private val backend: AppBackend,
    private val vin: String
) : ViewModel() {

    private val _period = MutableStateFlow(AnalysisPeriod.WEEK)
    val period: StateFlow<AnalysisPeriod> = _period.asStateFlow()

    private val _selectedDate = MutableStateFlow(Calendar.getInstance())
    val selectedDate: StateFlow<Calendar> = _selectedDate.asStateFlow()

    private val _sessions = MutableStateFlow<List<DrivingSession>>(emptyList())
    val sessions: StateFlow<List<DrivingSession>> = _sessions.asStateFlow()

    private val _summary = MutableStateFlow(PeriodSummary())
    val summary: StateFlow<PeriodSummary> = _summary.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init {
        loadSessions()
    }

    /**
     * Method to set current period
     */
    fun setPeriod(period: AnalysisPeriod) {
        _period.value = period
        loadSessions()
    }

    /**
     * Method in charge of move to the previous period f.e day, week, year.
     */
    fun goToPrevious() {
        movePeriod(-1)
    }

    private fun movePeriod(ammount: Int) {
        val newDate = _selectedDate.value.clone() as Calendar
        when (_period.value) {
            AnalysisPeriod.DAY -> newDate.add(Calendar.DAY_OF_YEAR, ammount)
            AnalysisPeriod.WEEK -> newDate.add(Calendar.WEEK_OF_YEAR, ammount)
            AnalysisPeriod.MONTH -> newDate.add(Calendar.MONTH, ammount)
            AnalysisPeriod.YEAR -> newDate.add(Calendar.YEAR, ammount)
        }
        _selectedDate.value = newDate
        loadSessions()
    }

    /**
     * Method in charge of move to the following period f.e day, week, year.
     */
    fun goToNext() {
        movePeriod(1)
    }
    private fun loadSessions() {
        viewModelScope.launch {
            _isLoading.value = true
            val (from, to) = getRangeMillis()
            backend.getSessionsInRange(vin, from, to)
                .onSuccess { list ->
                    _sessions.value = list
                    _summary.value = calculateSummary(list)
                }
                .onFailure { _error.value = it.message }
            _isLoading.value = false
        }
    }

    private fun getRangeMillis(): Pair<Long, Long> {
        val cal = _selectedDate.value.clone() as Calendar
        return when (_period.value) {
            AnalysisPeriod.DAY -> {
                cal.startOfDay()
                val from = cal.timeInMillis
                cal.endOfDay()
                from to cal.timeInMillis
            }

            AnalysisPeriod.WEEK -> {
                cal.set(Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)
                cal.startOfDay()
                val from = cal.timeInMillis
                cal.add(Calendar.DAY_OF_WEEK, 6)
                cal.endOfDay()
                from to cal.timeInMillis
            }

            AnalysisPeriod.MONTH -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.startOfDay()
                val from = cal.timeInMillis
                cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
                cal.endOfDay()
                from to cal.timeInMillis
            }

            AnalysisPeriod.YEAR -> {
                cal.set(Calendar.DAY_OF_YEAR, 1)
                cal.startOfDay()
                val from = cal.timeInMillis
                cal.set(Calendar.DAY_OF_YEAR, cal.getActualMaximum(Calendar.DAY_OF_YEAR))
                cal.endOfDay()
                from to cal.timeInMillis
            }
        }
    }

    private fun calculateSummary(sessions: List<DrivingSession>): PeriodSummary {
        if (sessions.isEmpty()) return PeriodSummary()
        return PeriodSummary(
            totalKm = sessions.sumOf { it.distanceKm.toDouble() }.toFloat(),
            avgSpeed = sessions.map { it.avgSpeed }.average().toFloat(),
            fuelConsumed = sessions.sumOf { it.fuelConsumed.toDouble() }.toFloat(),
            sessionCount = sessions.size
        )
    }

    fun consumeError() {
        _error.value = null
    }
}

private fun Calendar.startOfDay() {
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}

private fun Calendar.endOfDay() {
    set(Calendar.HOUR_OF_DAY, 23)
    set(Calendar.MINUTE, 59)
    set(Calendar.SECOND, 59)
    set(Calendar.MILLISECOND, 999)
}
