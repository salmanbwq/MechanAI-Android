package com.salmanbwq.projects.interfaces.register

import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavController
import com.salmanbwq.projects.interfaces.Routes
import com.salmanbwq.projects.interfaces.register.ui.RegisterScreen
import com.salmanbwq.projects.lib.api.firebase.AppBackendFactory
import kotlinx.coroutines.launch

@Composable
fun RegisterRoute(navController: NavController, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val backend = remember { AppBackendFactory.get() }
    val scrollState = rememberScrollState()

    RegisterScreen(
        modifier = modifier,
        scrollState = scrollState,
        onBackClick = { navController.popBackStack() },
        onLoginClick = { navController.navigate(Routes.Login.route) },
        onRegisterSubmit = { user ->
            scope.launch {
                registerUser(
                    context = context,
                    navController = navController,
                    user = user,
                    backend = backend,
                )
            }
        }
    )
}