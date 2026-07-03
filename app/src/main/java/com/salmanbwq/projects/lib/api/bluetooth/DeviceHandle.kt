package com.salmanbwq.projects.lib.api.bluetooth

/**
 * Lightweight representation of a discovered Bluetooth device.
 *
 * @property id MAC address of the device, used as unique identifier.
 * @property name human-readable name as advertised by the device, or null if unavailable.
 */
data class DeviceHandle(
    val id: String,
    val name: String? = null
)
