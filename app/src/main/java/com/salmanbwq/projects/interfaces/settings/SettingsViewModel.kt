package com.salmanbwq.projects.interfaces.settings

import android.app.LocaleManager
import android.os.Build
import android.os.LocaleList
import androidx.annotation.RequiresApi
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.salmanbwq.projects.lib.api.bluetooth.OBDBluetoothManager
import com.salmanbwq.projects.lib.api.firebase.AppBackend
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal class SettingsViewModel(
    private val backend: AppBackend,
    private val localeManager: LocaleManager?
) : ViewModel(), SettingsContract {

    private val _name = MutableStateFlow("")
    override val name = _name.asStateFlow()

    private val _email = MutableStateFlow("")
    override val email = _email.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    override val isLoading = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    override val error = _error.asStateFlow()

    private val _showLanguageDialog = MutableStateFlow(false)
    override val showLanguageDialog = _showLanguageDialog.asStateFlow()

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    override val currentTags = MutableStateFlow(
        localeManager?.applicationLocales?.toLanguageTags() ?: ""
    )

    override val currentLanguageLabel = MutableStateFlow("Sistema")

    init {
        fetchUserInfo()
    }

    override fun fetchUserInfo() {
        viewModelScope.launch {
            _isLoading.value = true
            backend.getCurrentUserInfo()
                .onSuccess { user ->
                    _name.value = user.name
                    _email.value = user.email
                }
                .onFailure { _error.value = it.message }
            _isLoading.value = false
        }
    }

    override fun logout(onSuccess: () -> Unit) {
        viewModelScope.launch {
            try {
                val bluetooth = OBDBluetoothManager.get()
                if (bluetooth.isConnected) {
                    bluetooth.disconnect()
                }
            } catch (e: Exception) {
            }

            // Logout de Firebase
            backend.logOut()
            onSuccess()
        }
    }
    override fun setLanguageDialogVisible(visible: Boolean) {
        _showLanguageDialog.value = visible
    }

    override fun changeLanguage(tag: String?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val locales = if (tag == null) LocaleList.getEmptyLocaleList()
            else LocaleList.forLanguageTags(tag)

            localeManager?.applicationLocales = locales
            currentTags.value = locales.toLanguageTags()
        }
        _showLanguageDialog.value = false
    }

    override fun consumeError() {
        _error.value = null
    }
}