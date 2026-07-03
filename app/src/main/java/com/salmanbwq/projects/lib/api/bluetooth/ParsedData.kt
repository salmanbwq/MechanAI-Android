package com.salmanbwq.projects.lib.api.bluetooth

import com.salmanbwq.projects.lib.utils.LiveVehicleData
import com.salmanbwq.projects.lib.utils.Witnesses

/**
 * Holds the result of a single [Elm327Parser] parse operation.
 * Fields are null when the parsed frame did not contain that data type.
 *
 * @property witnesses list of active DTCs, present when the response is a Mode 03 frame.
 * @property liveData live vehicle metrics, present when the response is a Mode 01 frame.
 */
internal data class ParsedData(
    val witnesses: List<Witnesses>? = null,
    val liveData: LiveVehicleData? = null
)
