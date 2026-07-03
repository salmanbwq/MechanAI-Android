package com.salmanbwq.projects.interfaces.mechanaai

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.salmanbwq.projects.BuildConfig
import com.salmanbwq.projects.lib.api.firebase.data.DtcRecord
import com.salmanbwq.projects.lib.api.firebase.data.Vehicle
import com.salmanbwq.projects.lib.utils.ChatMessage
import com.salmanbwq.projects.lib.utils.FailureWitness
import com.salmanbwq.projects.lib.utils.LiveVehicleData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

internal class MechanAIViewModel(
    private val apiKey: String
) : ViewModel(), MechanAiData {

    companion object {
        private const val TAG = "MechanAIViewModel"
    }

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    override val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _isThinking = MutableStateFlow(false)
    override val isThinking: StateFlow<Boolean> = _isThinking.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    override val error: StateFlow<String?> = _error.asStateFlow()

    private var currentVehicle: Vehicle? = null
    private var currentLiveData: LiveVehicleData = LiveVehicleData.EMPTY
    private var currentActiveDtcs: List<FailureWitness> = emptyList()
    private var currentDtcHistory: List<DtcRecord> = emptyList()

    private var systemPrompt: String = ""
    private var initialPrompt: String = ""
    private var ackMessage: String = ""

    init {
        Log.d(TAG, "ViewModel initialized - API Key present: ${apiKey.isNotEmpty()}")
        if (apiKey.isEmpty() || apiKey == "YOUR_API_KEY_HERE") {
            Log.e(TAG, "GEMINI API KEY NOT CONFIGURED!")
        }
    }

    override fun updateContext(
        vehicle: Vehicle?,
        liveData: LiveVehicleData,
        activeDtcs: List<FailureWitness>,
        dtcHistory: List<DtcRecord>
    ) {
        currentVehicle = vehicle
        currentLiveData = liveData
        currentActiveDtcs = activeDtcs
        currentDtcHistory = dtcHistory
        Log.d(TAG, "Context updated - Vehicle: ${vehicle?.brand}, LiveData RPM: ${liveData.rpm}, DTCs: ${activeDtcs.size}")
    }

    override fun updateLocalizedStrings(
        systemPrompt: String,
        initialPrompt: String,
        ackMessage: String
    ) {
        this.systemPrompt = systemPrompt
        this.initialPrompt = initialPrompt
        this.ackMessage = ackMessage
        Log.d(TAG, "Localized strings updated")
    }

    override fun sendMessage(text: String) {
        if (text.isBlank()) {
            Log.w(TAG, "Cannot send empty message")
            return
        }

        if (_isThinking.value) {
            Log.w(TAG, "Already thinking, ignoring message")
            return
        }

        if (apiKey.isEmpty() || apiKey == "YOUR_API_KEY_HERE") {
            _error.value = "API Key no configurada. Añade GEMINI_API_KEY en local.properties"
            Log.e(TAG, "Cannot send message - API key not configured")
            return
        }

        Log.d(TAG, "Sending message: ${text.take(50)}...")
        _messages.value += ChatMessage(ChatMessage.Role.USER, text)
        sendToGemini(userMessage = text, isInitial = false)
    }

    private fun sendToGemini(userMessage: String?, isInitial: Boolean) {
        viewModelScope.launch {
            _isThinking.value = true
            _error.value = null

            Log.d(TAG, "Calling Gemini API - isInitial: $isInitial")
            val startTime = System.currentTimeMillis()

            try {
                if (isInitial) {
                    val contextBlock = buildContextBlock()
                    Log.d(TAG, "Initial context size: ${contextBlock.length} chars")
                }

                val response = callGeminiApi(userMessage, isInitial)
                val duration = System.currentTimeMillis() - startTime

                Log.d(TAG, "Gemini response received in ${duration}ms - Length: ${response.length}")
                _messages.value += ChatMessage(ChatMessage.Role.MECHANIC, response)

            } catch (e: Exception) {
                val duration = System.currentTimeMillis() - startTime
                Log.e(TAG, "Gemini API error after ${duration}ms: ${e.message}", e)
                _error.value = "Error de Gemini: ${e.message}"
            } finally {
                _isThinking.value = false
            }
        }
    }

    private fun buildContextBlock(): String {
        val v = currentVehicle
        val d = currentLiveData

        val activeDtcText = if (currentActiveDtcs.isEmpty()) "—"
        else currentActiveDtcs.joinToString("\n") { "  • ${it.code} — ${it.description}" }

        val historyText = if (currentDtcHistory.isEmpty()) "—"
        else currentDtcHistory
            .flatMap { record -> record.codes.map { code -> "  • $code (${record.scanDate})" } }
            .distinct()
            .joinToString("\n")

        return """
            === VEHICLE DATA ===
            Vehicle:  ${v?.let { "${it.brand} ${it.model} (${it.year})" } ?: "Unknown"}
            VIN:      ${v?.vin ?: "Unknown"}
            Fuel:     ${v?.fuel ?: "Unknown"}
            
            === LIVE SENSORS ===
            Speed:          ${d.velocity} km/h
            RPM:            ${d.rpm}
            Coolant temp:   ${d.coolantTemp}°C
            Oil temp:       ${d.oilTemp}°C
            Intake air:     ${d.intakeAirTemp}°C
            MAP pressure:   ${d.mapPressure} kPa
            Engine load:    ${d.engineLoad}%
            Fuel level:     ${d.fuel}%
            
            === ACTIVE DTCs (ELM327) ===
            $activeDtcText
            
            === DTC HISTORY (Firestore) ===
            $historyText
        """.trimIndent()
    }

    private suspend fun callGeminiApi(userMessage: String?, isInitial: Boolean): String {
        Log.d(TAG, "Building request payload...")

        val contextBlock = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            buildContextBlock()
        }

        val url = URL(
            "https://generativelanguage.googleapis.com/v1beta/models/" +
                    "gemini-3.1-flash-lite:generateContent?key=$apiKey"
        )

        val contents = JSONArray()

        contents.put(JSONObject().apply {
            put("role", "user")
            put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
        })
        contents.put(JSONObject().apply {
            put("role", "model")
            put("parts", JSONArray().put(JSONObject().put("text", ackMessage)))
        })

        for (msg in _messages.value) {
            contents.put(JSONObject().apply {
                put("role", if (msg.role == ChatMessage.Role.USER) "user" else "model")
                put("parts", JSONArray().put(JSONObject().put("text", msg.content)))
            })
        }

        val currentText = if (isInitial) {
            "$contextBlock\n\n$initialPrompt"
        } else {
            "$contextBlock\n\n$userMessage"
        }

        contents.put(JSONObject().apply {
            put("role", "user")
            put("parts", JSONArray().put(JSONObject().put("text", currentText)))
        })

        val body = JSONObject().put("contents", contents).toString()
        Log.d(TAG, "Request body size: ${body.length} bytes")

        return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.setRequestProperty("Content-Type", "application/json")
            conn.connectTimeout = 30000
            conn.readTimeout = 30000
            conn.doOutput = true

            Log.d(TAG, "Sending request to Gemini...")
            conn.outputStream.use { it.write(body.toByteArray()) }

            val responseCode = conn.responseCode
            Log.d(TAG, "Response code: $responseCode")

            if (responseCode != 200) {
                val err = conn.errorStream?.bufferedReader()?.readText() ?: "No details"
                Log.e(TAG, "HTTP Error $responseCode: $err")
                throw Exception("HTTP $responseCode: $err")
            }

            val responseText = conn.inputStream.bufferedReader().readText()
            Log.d(TAG, "Response received: ${responseText.length} bytes")

            val jsonResponse = JSONObject(responseText)

            jsonResponse
                .getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")
        }
    }

    override fun consumeError() {
        _error.value = null
    }
}