package com.salmanbwq.projects.lib.api.bluetooth

import android.util.Log
import com.salmanbwq.projects.lib.utils.LiveVehicleData
import com.salmanbwq.projects.lib.utils.Witnesses
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

private const val TAG = "OBDTransport"

/**
 * Handles OBD-II communication over an active [ConnectionManager] socket.
 *
 * Responsible for ELM327 initialization, live data polling, and individual
 * OBD-II queries (witnesses, VIN). Only one operation runs at a time,
 * enforced by a [Mutex].
 *
 * ## Lifecycle
 * Call [onConnected] after the socket is established and [onDisconnected]
 * before closing it. Both reset internal state. getWitnesses() and getVin()
 * automatically pause polling via Mutex during queries.
 */
internal class OBDTransport(
    private val connection: ConnectionManager,
    private val parser: Elm327Parser
) {
    @Volatile
    private var liveCache: LiveVehicleData = LiveVehicleData.EMPTY

    @Volatile
    private var initialized = false

    private val lock = ReentrantLock()
    private val pollingRunning = AtomicBoolean(false)
    private var pollingThread: Thread? = null

    /**
     * Resets initialization state and clears polling flags.
     * Must be called after a socket is established.
     */
    fun onConnected() {
        Log.d(TAG, "onConnected")
        initialized = false
        pollingRunning.set(false)
    }

    /**
     * Stops polling, resets initialization state, clears the live cache,
     * and flushes the parser buffer. Must be called before the socket is closed.
     */
    fun onDisconnected() {
        Log.d(TAG, "onDisconnected")
        stopPolling()
        initialized = false
        liveCache = LiveVehicleData.EMPTY
        parser.resetBuffer()
    }

    /**
     * Returns the most recently polled [LiveVehicleData], or [LiveVehicleData.EMPTY]
     * if polling has not produced any data yet.
     */
    fun getLiveData(): LiveVehicleData = liveCache

    /**
     * Starts live data polling if the socket is connected.
     * No-op if the connection is not ready.
     */
    fun startLivePolling() {
        val connected = connection.isConnected()
        Log.d(TAG, "startLivePolling() called - connection.isConnected() = $connected")
        if (!connected) {
            Log.w(TAG, "Cannot start polling - connection not ready")
            return
        }
        startPolling()
    }

    /**
     * Stops the polling thread completely.
     * Called by [OBDBluetoothManager] when leaving a live-data screen,
     * so the next [startLivePolling] starts clean.
     */
    fun stopLivePolling() {
        Log.d(TAG, "stopLivePolling() called")
        stopPolling()
    }

    /**
     * Sends OBD-II Mode 03 and returns the active DTCs as [Witnesses].
     * Lock ensures exclusive access (polling paused automatically).
     *
     * @return list of active fault codes, or empty list if none found or
     * the device returns NO DATA.
     */
    suspend fun getWitnesses(): List<Witnesses> = withContext(Dispatchers.IO) {
        delay(100)
        lock.withLock {
            try {
                Log.d(TAG, ">>> Solicitando DTCs (Mode 03)")
                parser.resetBuffer()
                connection.read()  // vaciar buffer antes de escribir

                connection.write("03\r".toByteArray())
                val response = StringBuilder()
                val start = System.currentTimeMillis()
                while (System.currentTimeMillis() - start < 3000) {
                    Thread.sleep(80)
                    val data = connection.read()
                    if (data != null) {
                        response.append(String(data))
                        if (response.contains(">")) break
                    }
                }

                val responseStr = response.toString().trim()
                Log.d(TAG, "<<< DTCs respuesta: $responseStr")

                if (responseStr.isEmpty() || responseStr.contains("NO DATA")) {
                    return@withLock emptyList()
                }

                val decoded = parser.parseRaw(responseStr)
                val witnesses = decoded.witnesses ?: emptyList()
                Log.d(TAG, "DTCs encontrados: ${witnesses.size}")
                witnesses

            } catch (e: Exception) {
                Log.e(TAG, "Error leyendo DTCs: ${e.message}", e)
                emptyList()
            }
        }
    }

    /**
     * Requests the Vehicle Identification Number via OBD-II service 09 PID 02.
     * Lock ensures exclusive access (polling paused automatically).
     *
     * @return the 17-character VIN string, or null if the vehicle does not
     * support the query or the response cannot be parsed.
     */
    suspend fun getVin(): String? = withContext(Dispatchers.IO) {
        delay(100)
        lock.withLock {
            try {
                Log.d(TAG, ">>> Solicitando VIN")
                parser.resetBuffer()
                connection.read()

                connection.write("0902\r".toByteArray())
                val response = StringBuilder()
                val start = System.currentTimeMillis()
                while (System.currentTimeMillis() - start < 3000) {
                    Thread.sleep(100)
                    val data = connection.read()
                    if (data != null) {
                        Log.d(TAG, "RAW: ${data.joinToString(" ") { "%02X".format(it) }}")
                        response.append(String(data))
                        if (response.contains(">")) break
                    }
                }

                val responseStr = response.toString().trim()
                Log.d(TAG, "<<< VIN: '$responseStr'")
                if (responseStr.isEmpty()) return@withLock null
                parseVin(responseStr)

            } catch (e: Exception) {
                Log.e(TAG, "Error VIN: ${e.message}", e)
                null
            }
        }
    }

    private fun startPolling() {
        stopPolling()
        Log.d(TAG, "Iniciando polling limpio...")
        pollingRunning.set(true)

        pollingThread = Thread {
            try {
                Thread.sleep(1000)
                if (!initialized) initialized = initializeElm327()

                Log.d(TAG, "Polling loop activo")
                while (pollingRunning.get() && connection.isConnected()) {
                    Log.d(TAG, "Enviando batch de ${LIVE_DATA_BATCH.size} PIDs")
                    for (pid in LIVE_DATA_BATCH) {
                        if (!pollingRunning.get()) break

                        try {
                            lock.lock()
                            try {
                                val response = sendCommandSync(pid)
                                Log.d(TAG, "PID $pid -> response: ${response?.take(50) ?: "null"}")

                                if (!response.isNullOrEmpty() && !response.contains("NO DATA")) {
                                    parser.resetBuffer()
                                    val parsed = parser.consume(response.toByteArray())

                                    parsed.liveData?.let {
                                        liveCache = it
                                        Log.d(
                                            TAG,
                                            "  Cache updated: RPM=${it.rpm}, Speed=${it.velocity}, Coolant=${it.coolantTemp}"
                                        )
                                    }
                                } else {
                                    Log.w(TAG, "  Skipped: empty or NO DATA")
                                }
                            } finally {
                                lock.unlock()
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Error en PID $pid: ${e.message}")
                        }
                    }
                    Thread.sleep(200)
                }
                Log.d(TAG, "Polling loop terminado")
            } catch (_: InterruptedException) {
                Log.d(TAG, "Polling interrumpido")
            } catch (e: Exception) {
                Log.e(TAG, "Error en polling: ${e.message}", e)
            } finally {
                pollingRunning.set(false)
                Log.d(TAG, "Polling detenido")
            }
        }.apply { isDaemon = true; start() }
    }

    private fun stopPolling() {
        if (pollingThread == null) return

        Log.d(TAG, "Destruyendo polling thread...")
        pollingRunning.set(false)
        pollingThread?.interrupt()
        pollingThread?.join(500)
        pollingThread = null
        Log.d(TAG, "Thread destruido")
    }

    private fun initializeElm327(): Boolean {
        Log.d(TAG, "═══ Inicializando ELM327 ═══")
        Thread.sleep(500)

        for (cmd in INIT_COMMANDS) {
            Log.d(TAG, "$cmd -> ${sendCommandSync(cmd) ?: "null"}")
            Thread.sleep(100)
        }

        val verify = sendCommandSync("ATE0")
        if (verify?.contains("OK") != true) {
            Log.w(TAG, "Init fallido, reintentando...")
            Thread.sleep(500)
            for (cmd in INIT_COMMANDS) {
                sendCommandSync(cmd)
                Thread.sleep(100)
            }
        }

        Log.d(TAG, "═══ ELM327 inicializado ═══")
        return true
    }

    private fun sendCommandSync(cmd: String): String? {
        parser.resetBuffer()
        if (!connection.write("$cmd\r".toByteArray())) return null

        Thread.sleep(100)
        val response = StringBuilder()
        val start = System.currentTimeMillis()
        val timeout = if (cmd.startsWith("01")) 2000 else 1500
        var lastDataTime = start

        while (System.currentTimeMillis() - start < timeout) {
            val data = connection.read()
            if (data != null) {
                response.append(String(data))
                lastDataTime = System.currentTimeMillis()
                if (response.contains(">")) break
            } else {
                Thread.sleep(30)
                if (System.currentTimeMillis() - lastDataTime > 500 && response.isNotEmpty()) {
                    break
                }
            }
        }
        return response.toString().trim()
    }

    private fun parseVin(response: String): String? {
        val cleaned = response.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith(">") }
            .joinToString(" ") { line ->
                val parts = line.uppercase().split("\\s+".toRegex())
                if (parts.size >= 3 && parts[0].matches(Regex("7E[0-9A-F]"))) {
                    parts.drop(2).joinToString(" ")
                } else line
            }

        Log.d(TAG, "parseVin() cleaned: '$cleaned'")

        val hexPattern = Regex("[0-9A-F]{2}")
        val allHex = hexPattern.findAll(cleaned.uppercase()).map { it.value }.toList()

        Log.d(TAG, "parseVin() hex bytes: $allHex")

        val vinBytes = mutableListOf<String>()
        for (i in allHex.indices) {
            if (i + 2 < allHex.size &&
                allHex[i] == "49" && allHex[i + 1] == "02" && allHex[i + 2] == "01"
            ) {
                vinBytes.addAll(allHex.subList(i + 3, minOf(i + 20, allHex.size)))
                break
            }
        }

        if (vinBytes.size < 17) {
            Log.w(TAG, "parseVin: insuficientes bytes (${vinBytes.size})")
            return null
        }

        return try {
            buildString {
                for (i in 0 until 17) {
                    val b = vinBytes[i].toInt(16)
                    if (b in 32..126) append(b.toChar())
                }
            }.takeIf { it.length == 17 }
        } catch (e: Exception) {
            Log.e(TAG, "parseVin error: ${e.message}")
            null
        }
    }

    companion object {
        private val INIT_COMMANDS = listOf("ATZ", "ATE0", "ATL1", "ATS1", "ATH1", "ATSP0")
        private val LIVE_DATA_BATCH =
            listOf("010C", "010D", "0105", "0104", "012F", "015C", "010B", "010F")
    }
}