package com.salmanbwq.projects.interfaces.mechanaai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.salmanbwq.projects.BuildConfig

class MechanAIViewModelFactory : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(MechanAIViewModel::class.java))
        val geminiKey = BuildConfig.GEMINI_API_KEY
        return MechanAIViewModel(geminiKey) as T
    }
}