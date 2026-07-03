package com.salmanbwq.projects.lib.api.firebase.data

data class DrivingSession(
    val id           : String = "",
    val vin          : String = "",
    val startTime    : Long   = 0L,
    val endTime      : Long   = 0L,
    val durationSeconds: Long = 0L,
    val distanceKm   : Float  = 0f,
    val avgSpeed     : Float  = 0f,
    val maxSpeed     : Int    = 0,
    val avgRpm       : Float  = 0f,
    val maxRpm       : Int    = 0,
    val avgEngineLoad: Float  = 0f,
    val fuelConsumed : Float  = 0f,
    val avgCoolantTemp: Float = 0f,
    val avgOilTemp   : Float  = 0f,
    val maxOilTemp   : Int    = 0
)
