package com.salmanbwq.projects.lib.api.firebase

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

object AppBackendFactory {

    private val instance: AppBackend by lazy {
        AppBackendImpl(
            auth = FirebaseAuth.getInstance(),
            firestore = FirebaseFirestore.getInstance()
        )
    }

    fun get(): AppBackend = instance
}