package com.salmanbwq.projects.interfaces.login

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavController
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.salmanbwq.projects.BuildConfig
import com.salmanbwq.projects.interfaces.Routes
import com.salmanbwq.projects.lib.api.firebase.AppBackendFactory
import kotlinx.coroutines.launch

@Composable
fun LoginRoute(navController: NavController, modifier: Modifier = Modifier) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val backend = remember { AppBackendFactory.get() }
    val context = LocalContext.current

    val googleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(ApiException::class.java)
            val idToken = account.idToken ?: return@rememberLauncherForActivityResult
            scope.launch {
                isLoading = true
                backend.signInWithGoogle(idToken)
                    .onSuccess {
                        navController.navigate(Routes.Initial.route) {
                            popUpTo(Routes.Login.route) { inclusive = true }
                        }
                    }
                    .onFailure { errorMessage = it.message }
                isLoading = false
            }
        } catch (e: ApiException) {
            errorMessage = "Error Google: ${e.localizedMessage}"
        }
    }

    fun launchGoogleSignIn() {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(BuildConfig.FIREBASE_TOKEN)
            .requestEmail()
            .build()
        val client = GoogleSignIn.getClient(context, gso)
        client.signOut().addOnCompleteListener {
            googleLauncher.launch(client.signInIntent)
        }
    }

    LoginScreen(
        modifier = modifier,
        email = email,
        onEmailChange = { email = it; errorMessage = null },
        password = password,
        onPasswordChange = { password = it; errorMessage = null },
        isLoading = isLoading,
        errorMessage = errorMessage,
        onLoginClick = {
            scope.launch {
                isLoading = true
                errorMessage = null


                val error = performLogin(
                    backend = backend,
                    email = email,
                    password = password,
                    navController = navController,
                    context = context
                )


                if (error != null) {
                    errorMessage = error
                }

                isLoading = false
            }
        },
        onGoogleLoginClick = { launchGoogleSignIn() },
        onRegisterClick = { navController.navigate(Routes.Register.route) },
        onSkipClick = {
            navController.navigate(Routes.Initial.route) {
                popUpTo(Routes.Login.route) { inclusive = true }
            }
        }
    )
}