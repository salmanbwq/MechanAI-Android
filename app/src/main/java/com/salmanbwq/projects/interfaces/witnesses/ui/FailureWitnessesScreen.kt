package com.salmanbwq.projects.interfaces.witnesses.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.salmanbwq.projects.lib.utils.FailureWitness
import com.salmanbwq.projects.lib.utils.WitnessesStatus

internal val GreenColor = Color(0xFF34C759)
internal val YellowColor = Color(0xFFFF9500)
internal val RedColor = Color(0xFFFF3B30)

private fun WitnessesStatus.toColor(): Color = when (this) {
    WitnessesStatus.OK -> GreenColor
    WitnessesStatus.WARNING -> YellowColor
    WitnessesStatus.ERROR -> RedColor
}

private fun WitnessesStatus.toLabel(): String = when (this) {
    WitnessesStatus.OK -> "OK"
    WitnessesStatus.WARNING -> "Aviso"
    WitnessesStatus.ERROR -> "Fallo"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FailureWitnessesScreen(
    navController: NavController,
    modifier: Modifier = Modifier,
    failureIcons: List<FailureWitness>,
    isLoading: Boolean = false,
    isConnected: Boolean = false,
    onScanClick: () -> Unit
) {
    var selectedWitness by remember { mutableStateOf<FailureWitness?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Failure Witnesses", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            if (!isConnected) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = YellowColor.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Warning,
                            null,
                            tint = YellowColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            "Sin conexión — mostrando datos de ejemplo",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(failureIcons, key = { it.id }) { icon ->
                    WitnessCard(
                        icon = icon,
                        onClick = { selectedWitness = icon }
                    )
                }
            }

            Button(
                onClick = onScanClick,
                enabled = !isLoading && isConnected,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .padding(bottom = 2.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                )
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = when {
                        isLoading -> "Escaneando…"
                        isConnected -> "Escanear ahora"
                        else -> "Conecta el escáner"
                    },
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
            }

            Spacer(Modifier.height(4.dp))
        }
    }

    selectedWitness?.let { witness ->
        WitnessDetailSheet(
            witness = witness,
            onDismiss = { selectedWitness = null }
        )
    }
}


@Composable
private fun WitnessCard(icon: FailureWitness, onClick: () -> Unit) {
    val color = icon.status.toColor()
    val label = icon.status.toLabel()

    ElevatedCard(
        onClick = onClick,
        modifier = Modifier.aspectRatio(1f),
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(color)
                    .align(Alignment.End)
            )
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(50))
                    .background(color.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    icon.description.take(1).uppercase(),
                    color = color,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                icon.description,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2
            )
            Spacer(Modifier.height(3.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.Medium,
                fontSize = 10.sp
            )
        }
    }
}