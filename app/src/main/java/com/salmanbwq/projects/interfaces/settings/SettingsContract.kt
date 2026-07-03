package com.salmanbwq.projects.interfaces.settings

import kotlinx.coroutines.flow.StateFlow

interface SettingsContract {
    val name: StateFlow<String>
    val email: StateFlow<String>
    val isLoading: StateFlow<Boolean>
    val error: StateFlow<String?>
    val currentLanguageLabel: StateFlow<String>
    val showLanguageDialog: StateFlow<Boolean>
    val currentTags: StateFlow<String>

    fun fetchUserInfo()
    fun logout(onSuccess: () -> Unit)
    fun setLanguageDialogVisible(visible: Boolean)
    fun changeLanguage(tag: String?)
    fun consumeError()
}