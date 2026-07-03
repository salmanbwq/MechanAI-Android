package com.salmanbwq.projects.interfaces.register

import android.content.Context
import android.widget.Toast
import androidx.navigation.NavController
import com.salmanbwq.projects.R
import com.salmanbwq.projects.interfaces.Routes
import com.salmanbwq.projects.lib.utils.User
import com.salmanbwq.projects.lib.api.firebase.AppBackend
import com.salmanbwq.projects.lib.api.firebase.data.UserInfo

suspend fun registerUser(
    user: User,
    context: Context,
    navController: NavController,
    backend: AppBackend
) {
    if (user.password != user.verificationPass) {
        Toast.makeText(
            context,
            context.getString(R.string.Register_error_passwords),
            Toast.LENGTH_SHORT
        ).show()
        return
    }

    val cleanEmail = user.email.trim()

    val registerResult = backend.register(cleanEmail, user.password)
    if (registerResult.isFailure) {
        val e = registerResult.exceptionOrNull()
        Toast.makeText(
            context,
            context.getString(R.string.Register_error_generic, e?.message ?: ""),
            Toast.LENGTH_LONG
        ).show()
        return
    }

    val loginResult = backend.logIn(cleanEmail, user.password)
    if (loginResult.isFailure) {
        val e = loginResult.exceptionOrNull()
        Toast.makeText(
            context,
            context.getString(R.string.Register_error_login, e?.message ?: ""),
            Toast.LENGTH_LONG
        ).show()
        return
    }

    val uid = backend.currentUserId()
    if (uid == null) {
        Toast.makeText(
            context,
            context.getString(R.string.Register_error_uid),
            Toast.LENGTH_LONG
        ).show()
        return
    }

    val user = UserInfo(
        name = user.name,
        email = cleanEmail,
        age = null,
        vehicles = null,
        language = null,
    )

    backend.addUser(user)

    Toast.makeText(
        context,
        context.getString(R.string.Register_success),
        Toast.LENGTH_SHORT
    ).show()
    navController.navigate(Routes.Initial.route)
}