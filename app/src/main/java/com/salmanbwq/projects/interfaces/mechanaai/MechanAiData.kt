package com.salmanbwq.projects.interfaces.mechanaai

import com.salmanbwq.projects.lib.api.firebase.data.DtcRecord
import com.salmanbwq.projects.lib.api.firebase.data.Vehicle
import com.salmanbwq.projects.lib.utils.ChatMessage
import com.salmanbwq.projects.lib.utils.FailureWitness
import com.salmanbwq.projects.lib.utils.LiveVehicleData
import kotlinx.coroutines.flow.StateFlow

interface MechanAiData {
    val messages: StateFlow<List<ChatMessage>>
    val isThinking: StateFlow<Boolean>
    val error: StateFlow<String?>

    fun sendMessage(text: String)
    fun updateContext(
        vehicle: Vehicle?,
        liveData: LiveVehicleData,
        activeDtcs: List<FailureWitness>,
        dtcHistory: List<DtcRecord>
    )
    fun updateLocalizedStrings(systemPrompt: String, initialPrompt: String, ackMessage: String)
    fun consumeError()
}