package com.salmanbwq.projects.lib.api.bluetooth

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.UUID

/**
 * Manages the full Bluetooth SPP (Serial Port Profile) lifecycle:
 * device discovery (bonded + active scan), RFCOMM socket connection,
 * and raw byte I/O with the remote device.
 *
 * Only one socket is held at a time; connecting to a new device
 * implicitly disconnects the previous one.
 */
internal class ConnectionManager(
    private val context: Context,
    private val adapter: BluetoothAdapter
) {
    companion object {
        private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }

    @Volatile
    private var _socket: BluetoothSocket? = null
    val socket: BluetoothSocket?
        get() = _socket

    /**
     * Starts Bluetooth device discovery and returns a [Flow] of [DeviceHandle].
     *
     * Emits bonded devices immediately, then performs an active scan until
     * the system signals discovery is finished. Duplicate devices (by MAC
     * address) are suppressed across both phases.
     *
     * The scan is cancelled and the [BroadcastReceiver] unregistered when
     * the flow collection is cancelled.
     *
     * @return a cold [Flow] that completes when discovery finishes, or closes
     * exceptionally if [Manifest.permission.BLUETOOTH_SCAN] or
     * [Manifest.permission.BLUETOOTH_CONNECT] are not granted.
     */
    fun startDiscovery(): Flow<DeviceHandle> = callbackFlow {
        val seen = HashSet<String>()

        fun tryEmit(device: BluetoothDevice) {
            val addr = device.address ?: return
            if (seen.add(addr)) {
                trySend(
                    DeviceHandle(
                        id = addr,
                        name = try {
                            device.name
                        } catch (_: SecurityException) {
                            null
                        } ?: "Unknown"
                    )
                )
            }
        }

        try {
            adapter.bondedDevices?.forEach { tryEmit(it) }
        } catch (_: SecurityException) {
            close(SecurityException("BLUETOOTH_CONNECT permission missing")); return@callbackFlow
        } catch (_: Exception) {
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    BluetoothDevice.ACTION_FOUND -> {
                        @Suppress("DEPRECATION")
                        val dev =
                            intent.getParcelableExtra<BluetoothDevice>(BluetoothDevice.EXTRA_DEVICE)
                        if (dev != null) tryEmit(dev)
                    }

                    BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> channel.close()
                }
            }
        }

        try {
            context.registerReceiver(receiver, IntentFilter().apply {
                addAction(BluetoothDevice.ACTION_FOUND)
                addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            })
        } catch (e: Exception) {
            close(e); return@callbackFlow
        }

        try {
            if (adapter.isDiscovering) adapter.cancelDiscovery()
            adapter.startDiscovery()
        } catch (_: SecurityException) {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
            close(SecurityException("BLUETOOTH_SCAN permission missing")); return@callbackFlow
        } catch (e: Exception) {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
            close(e); return@callbackFlow
        }

        awaitClose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
            try {
                if (context.checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
                    && adapter.isDiscovering
                ) adapter.cancelDiscovery()
            } catch (_: Exception) {
            }
        }
    }

    /**
     * Stops an ongoing Bluetooth scan if one is active.
     * No-op if discovery is not running or permission is missing.
     */
    fun stopDiscovery() {
        try {
            if (context.checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
                && adapter.isDiscovering
            ) adapter.cancelDiscovery()
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        }
    }

    /**
     * Returns true if the application is connected to a bluetooth device
     */
    fun isConnected(): Boolean = _socket?.isConnected == true

    /**
     * Connects to the given [device] over RFCOMM (SPP profile).
     *
     * Any existing connection is closed before attempting the new one.
     * Discovery is stopped prior to connecting, as required by the Android API.
     *
     * @param device the target device handle containing the MAC address.
     * @return the connected [BluetoothSocket], or null if the connection failed
     * or a required permission is missing.
     */
    suspend fun connect(device: DeviceHandle): BluetoothSocket? = withContext(Dispatchers.IO) {
        disconnect()
        stopDiscovery()

        val btDevice = try {
            adapter.getRemoteDevice(device.id)
        } catch (_: IllegalArgumentException) {
            return@withContext null
        }

        val newSocket = try {
            btDevice.createRfcommSocketToServiceRecord(SPP_UUID)
        } catch (_: SecurityException) {
            return@withContext null
        } catch (_: Exception) {
            return@withContext null
        }

        return@withContext try {
            newSocket.connect()
            _socket = newSocket
            newSocket
        } catch (_: SecurityException) {
            try {
                newSocket.close()
            } catch (_: IOException) {
            }
            _socket = null
            null
        } catch (_: IOException) {
            try {
                newSocket.close()
            } catch (_: IOException) {
            }
            _socket = null
            null
        }
    }

    /**
     * Closes the current socket and releases it.
     *
     * @return true if the socket was closed successfully or was already null,
     * false if an [IOException] occurred while closing.
     */
    fun disconnect(): Boolean {
        val s = _socket ?: return true
        _socket = null
        return try {
            s.close()
            true
        } catch (_: IOException) {
            false
        }
    }

    /**
     * Closes the current socket unconditionally, suppressing any exception.
     * Intended for cleanup paths where the result is irrelevant.
     */
    fun forceClose() {
        _socket?.let { s ->
            try {
                s.close()
            } catch (_: Exception) {
            } finally {
                _socket = null
            }
        }
    }

    /**
     * Writes [bytes] to the output stream of the current socket.
     *
     * @param bytes the data to send.
     * @return true if the write succeeded, false if there is no active
     * connection or an [IOException] occurred.
     */
    fun write(bytes: ByteArray): Boolean {
        val s = _socket ?: return false
        return try {
            s.outputStream.write(bytes)
            s.outputStream.flush()
            true
        } catch (_: IOException) {
            false
        }
    }

    /**
     * Reads available bytes from the input stream of the current socket.
     *
     * Blocks up to 500 ms waiting for data to arrive, then reads whatever
     * is available in the buffer.
     *
     * @return the bytes read, or null if no data arrived within the timeout,
     * the socket is not connected, or an [IOException] occurred.
     */
    fun read(): ByteArray? {
        val s = _socket ?: return null
        return try {
            val input = s.inputStream
            val startTime = System.currentTimeMillis()
            while (input.available() <= 0) {
                if (System.currentTimeMillis() - startTime > 500) return null
                Thread.sleep(10)
            }
            Thread.sleep(50)
            val available = input.available()
            if (available <= 0) return null
            val buf = ByteArray(available)
            val n = input.read(buf)
            if (n <= 0) null else buf.copyOf(n)
        } catch (_: IOException) {
            null
        }
    }
}