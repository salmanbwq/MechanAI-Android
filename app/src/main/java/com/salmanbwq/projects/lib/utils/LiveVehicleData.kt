package com.salmanbwq.projects.lib.utils

data class LiveVehicleData(
    val velocity:      Int,   // km/h      PID 0x0D
    val rpm:           Int,   // rpm       PID 0x0C
    val fuel:          Int,   // %         PID 0x2F
    val oilTemp:       Int,   // °C        PID 0x5C
    val coolantTemp:   Int,   // °C        PID 0x05
    val engineLoad:    Int,   // %         PID 0x04
    val mapPressure:   Int,   // kPa       PID 0x0B
    val intakeAirTemp: Int,   // °C        PID 0x0F
) {
    companion object {
        val EMPTY = LiveVehicleData(
            velocity      = 0,
            rpm           = 0,
            fuel          = 0,
            oilTemp       = 0,
            coolantTemp   = 0,
            engineLoad    = 0,
            mapPressure   = 0,
            intakeAirTemp = 0
        )
    }
}