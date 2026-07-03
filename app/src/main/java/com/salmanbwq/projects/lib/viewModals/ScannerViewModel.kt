package com.salmanbwq.projects.lib.viewModals

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow


class ScannerViewModel : ViewModel() {

    private val _state = MutableStateFlow(ScannerUiState.DISCONNECTED)
    val state: StateFlow<ScannerUiState> = _state.asStateFlow()

    fun setDisconnected() {
        _state.value = ScannerUiState.DISCONNECTED
    }

    fun setConnecting() {
        _state.value = ScannerUiState.CONNECTING
    }

    fun setConnected() {
        _state.value = ScannerUiState.CONNECTED
    }
}