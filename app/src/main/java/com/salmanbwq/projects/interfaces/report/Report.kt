package com.salmanbwq.projects.interfaces.report

import android.content.Context
import kotlinx.coroutines.flow.StateFlow

interface Report {
    val state: StateFlow<ReportState>
    val selectedPeriod: StateFlow<ReportPeriod>
    fun setPeriod(period: ReportPeriod)
    fun generateReport(context: Context)
    fun reset()
}