package com.salmanbwq.projects.interfaces.initialClass

import androidx.compose.ui.graphics.painter.Painter

data class ButtonItem(
    val text: String,
    val description: String,
    val route: String,
    val icon: Painter
)
