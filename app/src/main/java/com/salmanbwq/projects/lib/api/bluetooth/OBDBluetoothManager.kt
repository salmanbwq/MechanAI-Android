package com.salmanbwq.projects.lib.api.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.Context
import android.util.Log
import com.salmanbwq.projects.lib.utils.LiveVehicleData
import com.salmanbwq.projects.lib.utils.Witnesses
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Single entry point for Bluetooth communication.
 *
 * Wraps [ConnectionManager] and [OBDTransport] into a singleton that manages
 * the full connection lifecycle, exposes OBD-II queries, and maintains a
 * heartbeat to detect unexpected disconnections.
 *
 * Must be initialized once via [init] before use (typically in Application.onCreate).
 * Retrieve the instance with [get].
 *
 * ## Heartbeat
 * While connected, an AT ping is sent every 30 s. After [MAX_FAILED_PINGS]
 * consecutive failures the state transitions to [ConnectionState.CONNECTION_LOST]
 * and the socket is force-closed.
 */
class OBDBluetoothManager private constructor(
    private val connection: ConnectionManager,
    private val transport: OBDTransport
) {
    @Volatile
    private var connectedDevice: DeviceHandle? = null

    // Heartbeat
    private val heartbeatScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var heartbeatJob: Job? = null

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    val isConnected: Boolean
        get() = connectedDevice != null && connection.isConnected()

    val currentDevice: DeviceHandle?
        get() = connectedDevice

    /**
     * Returns a [Flow] of nearby and bonded Bluetooth devices.
     * Delegates to [ConnectionManager.startDiscovery].
     */
    fun search(): Flow<DeviceHandle> = connection.startDiscovery()

    /**
     * Connects to [device] and starts the heartbeat.
     *
     * @return true if the connection was established, false if already
     * connected or underlying the socket could not be opened.
     */
    suspend fun connect(device: DeviceHandle): Boolean {
        if (isConnected) return false
        connection.stopDiscovery()

        connection.connect(device)
            ?: run {
                transport.onDisconnected()
                _connectionState.value = ConnectionState.DISCONNECTED
                return false
            }

        transport.onConnected()
        connectedDevice = device
        _connectionState.value = ConnectionState.CONNECTED

        startHeartbeat()

        return true
    }

    /**
     * Stops the heartbeat, cleans up transport state, and closes the socket gracefully.
     */
    fun disconnect() {
        stopHeartbeat()
        transport.onDisconnected()
        connectedDevice = null
        _connectionState.value = ConnectionState.DISCONNECTED
    }

    /**
     * Forces the socket closed without sending any commands to the device.
     * Intended for cases where the device is already unreachable.
     * Safe to call from any thread.
     */
    fun forceDisconnect() {
        heartbeatScope.launch {
            stopHeartbeat()
            transport.onDisconnected()
            connectedDevice = null
            _connectionState.value = ConnectionState.DISCONNECTED
            connection.forceClose()
        }
    }

    /**
     * Requests warning light (witness) states from the vehicle.
     */
    suspend fun getWitnesses(): List<Witnesses> = transport.getWitnesses()

    /**
     * Returns the live vehicle data holder, updated during active polling.
     */
    fun getLiveData(): LiveVehicleData = transport.getLiveData()

    /**
     * Requests the Vehicle Identification Number (VIN) from the ECU.
     *
     * @return the VIN string, or null if the vehicle does not support the query
     * or no connection is active.
     */
    suspend fun getVin(): String? = transport.getVin()

    /**
     * Starts periodic polling of live vehicle data (speed, RPM, etc.).
     * No-op if polling is already active.
     */
    fun startLivePolling() = transport.startLivePolling()

    /**
     * Stops the polling thread completely.
     * Call this when leaving a live-data screen so the next [startLivePolling]
     * starts from a clean state.
     */
    fun stopLivePolling() = transport.stopLivePolling()


    private fun startHeartbeat() {
        stopHeartbeat()

        heartbeatJob = heartbeatScope.launch {
            var failedPings = 0

            while (isActive && isConnected) {
                delay(HEARTBEAT_INTERVAL_MS)

                try {
                    val alive = ping()

                    if (alive) {
                        failedPings = 0
                        Log.d(TAG, "Heartbeat OK")
                    } else {
                        failedPings++
                        Log.w(TAG, "Heartbeat failed ($failedPings/$MAX_FAILED_PINGS)")

                        if (failedPings >= MAX_FAILED_PINGS) {
                            Log.e(TAG, "Connection lost - auto-disconnecting")
                            _connectionState.value = ConnectionState.CONNECTION_LOST
                            forceDisconnect()
                            break
                        }
                    }
                } catch (e: Exception) {
                    failedPings++
                    Log.e(TAG, "Heartbeat error: ${e.message}")

                    if (failedPings >= MAX_FAILED_PINGS) {
                        Log.e(TAG, "Connection lost - auto-disconnecting")
                        _connectionState.value = ConnectionState.CONNECTION_LOST
                        forceDisconnect()
                        break
                    }
                }
            }
        }
    }

    private fun stopHeartbeat() {
        heartbeatJob?.cancel()
        heartbeatJob = null
    }

    private suspend fun ping(): Boolean = withContext(Dispatchers.IO) {
        try {
            val socket = connection.socket ?: return@withContext false

            socket.outputStream.write("AT\r".toByteArray())
            socket.outputStream.flush()

            val buffer = ByteArray(128)
            withTimeoutOrNull(PING_TIMEOUT_MS) {
                socket.inputStream.read(buffer)
            } ?: return@withContext false

            val response = String(buffer).trim().replace("\u0000", "")

            response.contains("OK") || response.endsWith(">")

        } catch (e: Exception) {
            Log.e(TAG, "Ping failed: ${e.message}")
            false
        }
    }

    companion object {
        private const val TAG = "OBDBluetoothManager"
        private const val HEARTBEAT_INTERVAL_MS = 30_000L
        private const val PING_TIMEOUT_MS = 2_000L
        private const val MAX_FAILED_PINGS = 3

        @Volatile
        private var instance: OBDBluetoothManager? = null

        /**
         * Initializes the singleton instance.
         * Must be called once before [get], typically in Application.onCreate.
         * Subsequent calls are no-ops.
         *
         * @param context used to access the [BluetoothManager] system service.
         */
        @SuppressLint("ServiceCast")
        fun init(context: Context) {
            if (instance != null) return
            synchronized(this) {
                if (instance != null) return
                val btManager =
                    context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
                val connection = ConnectionManager(context.applicationContext, btManager.adapter)
                val parser = Elm327Parser()
                val transport = OBDTransport(connection, parser)
                instance = OBDBluetoothManager(connection, transport)
            }
        }

        /**
         * Returns the singleton instance.
         * @throws IllegalStateException if [init] has not been called.
         */
        fun get(): OBDBluetoothManager =
            instance ?: error("OBDBluetoothManager.init(context) must be called first")
    }
}