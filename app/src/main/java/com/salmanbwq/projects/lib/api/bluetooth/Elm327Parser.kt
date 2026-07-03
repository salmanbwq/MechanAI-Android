package com.salmanbwq.projects.lib.api.bluetooth

import android.util.Log
import com.salmanbwq.projects.lib.utils.LiveVehicleData
import com.salmanbwq.projects.lib.utils.Witnesses

private const val TAG = "Elm327Parser"
private const val NULL_CHAR = "\u0000"

/**
 * Parses raw ELM327 byte streams into structured [ParsedData].
 *
 * Maintains an internal buffer to accumulate bytes across calls, flushing
 * complete frames delimited by the ELM327 prompt character '>'.
 * Strips ISO-TP headers (ATH1), filters ELM327 noise tokens, and decodes
 * Mode 01 (live data) and Mode 03 (DTCs) OBD-II responses.
 *
 * Not thread-safe; external synchronization is expected (see [OBDTransport]).
 */
internal class Elm327Parser {

    private val buffer = StringBuilder()
    private var liveCache: LiveVehicleData = LiveVehicleData.EMPTY
    private fun feed(bytes: ByteArray): List<String> {
        if (bytes.isEmpty()) return emptyList()
        buffer.append(bytes.toString(Charsets.US_ASCII))
        val out = mutableListOf<String>()
        while (true) {
            val idx = buffer.indexOf(">")
            if (idx < 0) break
            out += buffer.substring(0, idx)
            buffer.delete(0, idx + 1)
        }
        return out
    }

    /**
     * Clears the internal accumulation buffer without resetting the live data cache.
     * Use before parsing a fresh response to avoid stale framing state.
     */
    fun resetBuffer() = buffer.clear()


    /**
     * Parses a complete, already-framed response string, bypassing the internal buffer.
     * Use when the caller has already read until the '>' prompt externally.
     *
     * @param raw the raw response string including any ELM327 noise or ISO-TP headers.
     * @return the decoded [ParsedData] extracted from the response.
     */
    fun parseRaw(raw: String): ParsedData = parseResponses(listOf(raw))

    /**
     * Feeds [bytes] into the internal buffer and parses any complete frames found.
     *
     * @param bytes raw bytes received from the socket.
     * @return the decoded [ParsedData] from all complete frames accumulated so far.
     */
    fun consume(bytes: ByteArray): ParsedData = parseResponses(feed(bytes))

    private fun parseResponses(responses: List<String>): ParsedData {
        if (responses.isEmpty()) return ParsedData()

        var liveChanged = false
        var foundMode01 = false  // Detectar si hubo al menos un PID Mode 01
        val witnessesAcc = mutableListOf<Witnesses>()

        for (raw in responses) {
            Log.d(TAG, "RAW: '$raw'")
            for (line in normalize(raw)) {
                Log.d(TAG, "LINE: '$line'")
                val u = line.uppercase().replace(" ", "")
                when {
                    u.startsWith("41") && u.length >= 4 -> {
                        foundMode01 = true  // Marcamos que procesamos un PID Mode 01
                        val pid = u.substring(2, 4).toIntOrNull(16) ?: continue
                        val data = hexToBytes(u.substring(4))
                        if (applyMode01Pid(pid, data)) liveChanged = true
                    }

                    u.startsWith("43") -> {
                        Log.d(TAG, "Decodificando DTCs: '$u'")
                        val dtcs = decodeMode03Dtcs(u)
                        Log.d(TAG, "DTCs decodificados: $dtcs")
                        witnessesAcc += dtcs.map { code -> Witnesses("DTC", code) }
                    }
                }
            }
        }

        return ParsedData(
            witnesses = if (witnessesAcc.isEmpty()) null else witnessesAcc,
            liveData = if (foundMode01) liveCache else null  // Devolver cache si hubo PIDs Mode 01
        )
    }

    private fun applyMode01Pid(pid: Int, data: List<Int>): Boolean {
        var changed = false
        when (pid) {
            0x0D -> {
                val v = data.firstOrNull() ?: return false
                if (v != liveCache.velocity) {
                    liveCache = liveCache.copy(velocity = v); changed = true
                }
            }

            0x0C -> {
                if (data.size < 2) return false
                val rpm = ((data[0] * 256) + data[1]) / 4
                if (rpm != liveCache.rpm) {
                    liveCache = liveCache.copy(rpm = rpm); changed = true
                }
            }

            0x2F -> {
                val a = data.firstOrNull() ?: return false
                val f = (a * 100) / 255
                if (f != liveCache.fuel) {
                    liveCache = liveCache.copy(fuel = f); changed = true
                }
            }

            0x5C -> {
                val a = data.firstOrNull() ?: return false
                val o = a - 40
                if (o != liveCache.oilTemp) {
                    liveCache = liveCache.copy(oilTemp = o); changed = true
                }
            }

            0x05 -> {
                val a = data.firstOrNull() ?: return false
                val t = a - 40
                if (t != liveCache.coolantTemp) {
                    liveCache = liveCache.copy(coolantTemp = t); changed = true
                }
            }

            0x04 -> {
                val a = data.firstOrNull() ?: return false
                val l = (a * 100) / 255
                if (l != liveCache.engineLoad) {
                    liveCache = liveCache.copy(engineLoad = l); changed = true
                }
            }

            0x0B -> {
                val a = data.firstOrNull() ?: return false
                if (a != liveCache.mapPressure) {
                    liveCache = liveCache.copy(mapPressure = a); changed = true
                }
            }

            0x0F -> {
                val a = data.firstOrNull() ?: return false
                val i = a - 40
                if (i != liveCache.intakeAirTemp) {
                    liveCache = liveCache.copy(intakeAirTemp = i); changed = true
                }
            }
        }
        return changed
    }

    private fun normalize(raw: String): List<String> =
        raw.replace(NULL_CHAR, "")
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .filter { !isElmNoise(it) }
            .map { stripIsoTpHeader(it) }
            .filter { it.isNotEmpty() }


    private fun stripIsoTpHeader(line: String): String {
        val parts = line.uppercase().trim().split("\\s+".toRegex())
        return if (parts.size >= 3 && parts[0].matches(Regex("7E[0-9A-F]"))) {
            parts.drop(2).joinToString(" ")
        } else {
            line
        }
    }

    private fun isElmNoise(line: String): Boolean {
        val u = line.uppercase().trim()
        return listOf(
            "OK", "?", "NO DATA", "STOPPED", "BUS INIT: OK",
            "BUS INIT: ERROR", "UNABLE TO CONNECT", "SEARCHING"
        )
            .any { u == it || u.startsWith(it) }
    }

    private fun hexToBytes(hex: String): List<Int> {
        if (hex.length < 2) return emptyList()
        val out = ArrayList<Int>(hex.length / 2)
        var i = 0
        while (i + 1 < hex.length) {
            val b = hex.substring(i, i + 2).toIntOrNull(16) ?: break
            out += b; i += 2
        }
        return out
    }

    private fun decodeMode03Dtcs(uNoSpaces: String): List<String> {
        val bytes = hexToBytes(uNoSpaces.removePrefix("43"))
        if (bytes.isEmpty()) return emptyList()
        val out = mutableListOf<String>()
        var i = 1
        while (i + 1 < bytes.size) {
            val a = bytes[i];
            val b = bytes[i + 1]
            if (a == 0 && b == 0) break
            out += decodeDtc(a, b); i += 2
        }
        return out
    }

    private fun decodeDtc(a: Int, b: Int): String {
        val first = when ((a and 0xC0) shr 6) {
            0 -> 'P'; 1 -> 'C'; 2 -> 'B'; else -> 'U'
        }
        val d1 = ((a and 0x30) shr 4).toString(16).uppercase()
        val d2 = (a and 0x0F).toString(16).uppercase()
        val d3 = ((b and 0xF0) shr 4).toString(16).uppercase()
        val d4 = (b and 0x0F).toString(16).uppercase()
        return "$first$d1$d2$d3$d4"
    }
}