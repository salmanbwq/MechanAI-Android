package com.salmanbwq.projects.lib.api.firebase.data

data class UserInfo(
    val name: String = "",
    val email: String = "",
    val age: Int? = null,
    val vehicles: List<Vehicle>? = null,
    val language: String? = null
)