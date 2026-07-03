package com.salmanbwq.projects.interfaces.mechanaai.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.salmanbwq.projects.R

data class MechanAction(
    val label: String,
    val icon: ImageVector,
    val prompt: String
)

@Composable
fun rememberActions(): List<MechanAction> = listOf(
    MechanAction(
        label  = stringResource(R.string.MechanAI_action_analyze_label),
        icon   = Icons.Default.Search,
        prompt = stringResource(R.string.MechanAI_action_analyze_prompt)
    ),
    MechanAction(
        label  = stringResource(R.string.MechanAI_action_dtcs_label),
        icon   = Icons.Default.Warning,
        prompt = stringResource(R.string.MechanAI_action_dtcs_prompt)
    ),
    MechanAction(
        label  = stringResource(R.string.MechanAI_action_care_label),
        icon   = Icons.Default.Build,
        prompt = stringResource(R.string.MechanAI_action_care_prompt)
    ),
    MechanAction(
        label  = stringResource(R.string.MechanAI_action_efficient_label),
        icon   = Icons.Default.Build,
        prompt = stringResource(R.string.MechanAI_action_efficient_prompt)
    )
)