package com.salmanbwq.projects.interfaces.login

import android.content.Context
import android.util.Log
import androidx.navigation.NavController
import com.google.firebase.auth.FirebaseAuthException
import com.salmanbwq.projects.R
import com.salmanbwq.projects.interfaces.Routes
import com.salmanbwq.projects.lib.api.firebase.AppBackend

suspend fun performLogin(
    backend: AppBackend,
    email: String,
    password: String,
    navController: NavController,
    context: Context
): String? {

    val result = backend.logIn(email.trim(), password)

    return result.fold(
        onSuccess = {
            Log.d("Login", "Successfully logged")
            navController.navigate(Routes.Initial.route) {
                popUpTo(Routes.Login.route) { inclusive = true }
            }
            null
        },
        onFailure = { e ->
            Log.e("Login", "Login error: ${e.message}", e)
            val code = (e as? FirebaseAuthException)?.errorCode
            when (code) {
                "ERROR_INVALID_EMAIL" -> context.getString(R.string.Login_error_invalid_email)
                "ERROR_WRONG_PASSWORD" -> context.getString(R.string.Login_error_wrong_password)
                "ERROR_USER_NOT_FOUND" -> context.getString(R.string.Login_error_user_not_found)
                else -> context.getString(R.string.Login_error_generic)
            }
        }
    )
}

