package com.salmanbwq.projects.interfaces.mechanaai.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.salmanbwq.projects.R
import com.salmanbwq.projects.lib.utils.ChatMessage
import com.salmanbwq.projects.lib.utils.LiveVehicleData
import kotlinx.coroutines.Job

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MechanAIScreen(
    navController: NavController,
    messages: List<ChatMessage>,
    isThinking: Boolean,
    liveData: LiveVehicleData,
    isConnected: Boolean,
    isScanning: Boolean,
    onAction: (MechanAction) -> Job
) {
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, isThinking) {
        if (messages.isNotEmpty()) {
            listState.scrollToItem(listState.layoutInfo.totalItemsCount - 1)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Build,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                stringResource(R.string.MechanAI_title),
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                when {
                                    isScanning -> stringResource(R.string.MechanAI_status_scanning)
                                    isConnected -> stringResource(R.string.MechanAI_status_connected)
                                    else -> stringResource(R.string.MechanAI_status_disconnected)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    isScanning -> MaterialTheme.colorScheme.primary
                                    isConnected -> Color(0xFF34C759)
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            item { SensorDashboard(liveData = liveData, isConnected = isConnected) }
            item { MechanicGreeting() }
            items(messages) { message -> ChatBubble(message = message) }
            if (isThinking) {
                item { ThinkingIndicator() }
            }
            item {
                ActionButtons(
                    isEnabled = !isThinking && !isScanning,
                    onAction = onAction
                )
            }
        }
    }
}