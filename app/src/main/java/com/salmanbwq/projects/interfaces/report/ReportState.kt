package com.salmanbwq.projects.interfaces.report

sealed class ReportState {
    object Idle : ReportState()
    object Loading : ReportState()
    object Generating : ReportState()
    data class Done(val filePath: String) : ReportState()
    data class Error(val message: String) : ReportState()
}