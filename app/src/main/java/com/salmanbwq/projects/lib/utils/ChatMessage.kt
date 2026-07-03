package com.salmanbwq.projects.lib.utils

data class ChatMessage(
    val role: Role,
    val content: String
) {
    enum class Role { USER, MECHANIC }
}