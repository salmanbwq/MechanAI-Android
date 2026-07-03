package com.salmanbwq.projects.interfaces.settings.ui

import android.app.LocaleManager
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.salmanbwq.projects.interfaces.settings.SettingsViewModel
import com.salmanbwq.projects.interfaces.settings.SettingsViewModelFactory
import com.salmanbwq.projects.lib.api.firebase.AppBackendFactory

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
fun SettingsRoute(navController: NavController) {
    val context = LocalContext.current
    val backend = remember { AppBackendFactory.get() }
    val localeManager = remember { context.getSystemService(LocaleManager::class.java) }

    val viewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModelFactory(backend, localeManager)
    )

    SettingsScreen(navController, viewModel)
}