package com.salmanbwq.projects.interfaces.witnesses.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salmanbwq.projects.lib.utils.FailureWitness
import com.salmanbwq.projects.lib.utils.WitnessesStatus
private data class DtcDetail(
    val cause: String,
    val symptoms: List<String>,
    val severity: String,
    val wikiUrl: String
)

private fun dtcDetail(code: String): DtcDetail = when (code) {
    "P0300" -> DtcDetail(
        cause     = "Fallo de encendido en múltiples cilindros. Puede ser causado por bujías defectuosas, bobinas de encendido dañadas, inyectores sucios o problemas de compresión.",
        symptoms  = listOf("Vibración del motor", "Pérdida de potencia", "Consumo elevado", "Luz de avería parpadeando"),
        severity  = "Alta",
        wikiUrl   = "https://www.obd-codes.com/p0300"
    )
    "P0420" -> DtcDetail(
        cause     = "La eficiencia del catalizador está por debajo del umbral requerido en el banco 1. Puede indicar catalizador deteriorado, sonda lambda defectuosa o fugas de escape.",
        symptoms  = listOf("Luz de avería encendida", "Olor a huevo podrido", "Posible pérdida de potencia"),
        severity  = "Media",
        wikiUrl   = "https://www.obd-codes.com/p0420"
    )
    "P0171" -> DtcDetail(
        cause     = "La mezcla aire/combustible en el banco 1 es demasiado pobre. Causas habituales: sensor MAF sucio, fugas de vacío, presión de combustible baja.",
        symptoms  = listOf("Arranque difícil en frío", "Ralentí inestable", "Tirones en aceleración"),
        severity  = "Media",
        wikiUrl   = "https://www.obd-codes.com/p0171"
    )
    "C0110" -> DtcDetail(
        cause     = "El motor de la bomba ABS no responde correctamente. Puede ser el motor de la bomba dañado o el módulo ABS con fallo interno.",
        symptoms  = listOf("Luz ABS encendida", "ABS desactivado", "Posible pérdida de frenos asistidos"),
        severity  = "Alta",
        wikiUrl   = "https://www.obd-codes.com/c0110"
    )
    "B0001" -> DtcDetail(
        cause     = "Fallo en el circuito del airbag del conductor. Puede ser el conector del volante suelto, el espiral del airbag dañado o el inflador defectuoso.",
        symptoms  = listOf("Luz airbag encendida", "Airbag desactivado"),
        severity  = "Muy alta",
        wikiUrl   = "https://www.obd-codes.com/b0001"
    )
    "U0100" -> DtcDetail(
        cause     = "Pérdida de comunicación con la ECU del motor a través del bus CAN. Puede ser un fallo en el cableado, terminaciones CAN defectuosas o ECU dañada.",
        symptoms  = listOf("Múltiples luces de avería", "Motor puede no arrancar", "Instrumentos sin respuesta"),
        severity  = "Muy alta",
        wikiUrl   = "https://www.obd-codes.com/u0100"
    )
    else -> DtcDetail(
        cause     = "Código de diagnóstico detectado por el sistema OBD2. Consulta la wiki para información detallada sobre este fallo específico.",
        symptoms  = listOf("Consulta la documentación del fabricante"),
        severity  = "Desconocida",
        wikiUrl   = "https://www.obd-codes.com/${code.lowercase()}"
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WitnessDetailSheet(
    witness: FailureWitness,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val color   = when (witness.status) {
        WitnessesStatus.OK      -> GreenColor
        WitnessesStatus.WARNING -> YellowColor
        WitnessesStatus.ERROR   -> RedColor
    }
    val detail = dtcDetail(witness.code)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState       = rememberModalBottomSheetState(),
        containerColor   = MaterialTheme.colorScheme.surface,
        shape            = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {

            Row(
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier         = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(color.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        witness.code.take(1),
                        color      = color,
                        fontWeight = FontWeight.Bold,
                        fontSize   = 22.sp
                    )
                }
                Column {
                    Text(
                        witness.code,
                        style      = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        witness.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.weight(1f))

                // Badge severidad
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = color.copy(alpha = 0.12f)
                ) {
                    Text(
                        detail.severity,
                        modifier   = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        color      = color,
                        fontWeight = FontWeight.Bold,
                        fontSize   = 12.sp
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            DetailSection(
                icon  = Icons.Default.Info,
                title = "Causa probable",
                color = MaterialTheme.colorScheme.primary
            ) {
                Text(
                    detail.cause,
                    style     = MaterialTheme.typography.bodyMedium,
                    color     = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 22.sp
                )
            }

            DetailSection(
                icon  = Icons.Default.Warning,
                title = "Síntomas habituales",
                color = YellowColor
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    detail.symptoms.forEach { symptom ->
                        Row(
                            verticalAlignment     = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(YellowColor)
                            )
                            Text(
                                symptom,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(detail.wikiUrl))
                    context.startActivity(intent)
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape    = RoundedCornerShape(14.dp),
                colors   = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor   = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Icon(
                    Icons.Default.Search,
                    contentDescription = null,
                    modifier           = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Ver en OBD-Codes Wiki",
                    fontWeight = FontWeight.SemiBold,
                    fontSize   = 15.sp
                )
            }

            // Disclaimer
            Text(
                "obd-codes.com · Base de datos técnica OBD2",
                style  = MaterialTheme.typography.labelSmall,
                color  = MaterialTheme.colorScheme.outline,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}


@Composable
private fun DetailSection(
    icon: ImageVector,
    title: String,
    color: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), content = content)
        }
    }
}