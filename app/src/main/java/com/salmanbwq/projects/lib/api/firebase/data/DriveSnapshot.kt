package com.salmanbwq.projects.lib.api.firebase.data

data class DriveSnapshot(
    val timestamp: Long = 0L,
    val rpm: Int = 0,
    val velocity: Int = 0,
    val engineLoad: Int = 0,
    val fuel: Int = 0,
    val coolantTemp: Int = 0,
    val oilTemp: Int = 0,
    val intakeAirTemp: Int = 0,
    val mapPressure: Int = 0
)
