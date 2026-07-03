package com.salmanbwq.projects.lib.api.firebase.data

data class DtcRecord(
    val id: String = "",
    val vin: String = "",
    val codes: List<String> = emptyList(),
    val timestamp: Long = 0L,
    val scanDate: String = ""
)