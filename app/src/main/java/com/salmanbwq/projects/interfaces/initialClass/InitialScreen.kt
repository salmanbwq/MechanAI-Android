package com.salmanbwq.projects.interfaces.initialClass

import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salmanbwq.projects.R
import com.salmanbwq.projects.interfaces.BluetoothScanPermissionWrapper
import com.salmanbwq.projects.interfaces.Routes
import com.salmanbwq.projects.lib.api.bluetooth.OBDBluetoothManager
import com.salmanbwq.projects.lib.viewModals.ScannerUiState


@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun InitialScreen(
    modifier: Modifier = Modifier,
    scannerState: ScannerUiState,
    isLogged: Boolean,
    btInstance: OBDBluetoothManager,
    onNavigate: (String) -> Unit,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onScannerConnected: () -> Unit,
    onScannerDisconnected: () -> Unit,
    buttons: List<Pair<ButtonItem, Boolean>>
) {
    var showBluetoothDialog by remember { mutableStateOf(false) }
    var bluetoothClosedBySuccess by remember { mutableStateOf(false) }



    Scaffold(
        modifier = modifier,
        topBar = {
            AppTopBar(onNavigate = onNavigate, showSettings = isLogged)
        },
        bottomBar = {
            BottomBar(
                state = scannerState,
                onConnectClick = {
                    onConnect()
                    showBluetoothDialog = true
                },
                onDisconnectClick = onDisconnect
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            StatusCard(state = scannerState)

            Text(
                stringResource(R.string.Home_section_functions),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            buttons.forEach { (item, enabled) ->
                ActionCard(
                    item = item,
                    enabled = enabled,
                    onClick = { if (enabled) onNavigate(item.route) }
                )
            }
        }
    }

    if (showBluetoothDialog) {
        BluetoothScanPermissionWrapper(
            core = btInstance,
            onDismissRequest = {
                showBluetoothDialog = false
                if (!bluetoothClosedBySuccess && scannerState == ScannerUiState.CONNECTING)
                    onScannerDisconnected()
                bluetoothClosedBySuccess = false
            },
            onConnectionSuccess = {
                bluetoothClosedBySuccess = true
                showBluetoothDialog = false
                onScannerConnected()
            },
            onDisconnectionSuccess = {
                bluetoothClosedBySuccess = true
                showBluetoothDialog = false
                onScannerDisconnected()
            }
        )
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppTopBar(onNavigate: (String) -> Unit, showSettings: Boolean) {
    TopAppBar(
        title = {
            Text(
                stringResource(R.string.app_name),
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge
            )
        },
        actions = {
            if (showSettings) {
                IconButton(onClick = { onNavigate(Routes.Settings.route) }) {
                    Icon(Icons.Filled.Settings, contentDescription = "Settings")
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    )
}

@Composable
private fun StatusCard(state: ScannerUiState) {
    val isConnected = state == ScannerUiState.CONNECTED
    val isConnecting = state == ScannerUiState.CONNECTING

    val dotColor = when (state) {
        ScannerUiState.CONNECTED -> com.salmanbwq.projects.ui.theme.Success
        ScannerUiState.CONNECTING -> com.salmanbwq.projects.ui.theme.Warning
        ScannerUiState.DISCONNECTED -> MaterialTheme.colorScheme.outline
    }
    val statusText = when (state) {
        ScannerUiState.CONNECTED -> stringResource(R.string.Scanner_ui_State_Connected)
        ScannerUiState.CONNECTING -> stringResource(R.string.Scanner_ui_State_Connecting)
        ScannerUiState.DISCONNECTED -> stringResource(R.string.Scanner_ui_State_Disconnected)
    }
    val subText = when (state) {
        ScannerUiState.CONNECTED -> stringResource(R.string.Scanner_ui_SubState_Connected)
        ScannerUiState.CONNECTING -> stringResource(R.string.Scanner_ui_SubState_Connecting)
        ScannerUiState.DISCONNECTED -> stringResource(R.string.Scanner_ui_SubState_Disconnected)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_pulse"
    )

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(modifier = Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                if (isConnected) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .scale(pulseScale)
                            .clip(CircleShape)
                            .background(dotColor.copy(alpha = 0.15f))
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(dotColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (isConnecting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = dotColor
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    statusText,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    subText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ActionCard(item: ButtonItem, enabled: Boolean, onClick: () -> Unit) {
    ElevatedCard(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.4f),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = item.icon,
                    contentDescription = item.text,
                    modifier = Modifier.size(26.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    item.text,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    item.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 17.sp
                )
            }
        }
    }
}

@Composable
private fun BottomBar(
    state: ScannerUiState,
    onConnectClick: () -> Unit,
    onDisconnectClick: () -> Unit
) {
    Surface(color = Color.Transparent, tonalElevation = 3.dp) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            when (state) {
                ScannerUiState.DISCONNECTED -> {
                    Button(
                        onClick = onConnectClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(R.string.BottomBar_connect),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                    }
                }

                ScannerUiState.CONNECTING -> {
                    FilledTonalButton(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            stringResource(R.string.BottomBar_connecting),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                    }
                }

                ScannerUiState.CONNECTED -> {
                    OutlinedButton(
                        onClick = onDisconnectClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(
                            1.5.dp,
                            MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                        )
                    ) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(R.string.BottomBar_disconnect),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }
    }
}
