package com.salmanbwq.projects.interfaces.dataanalys.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.salmanbwq.projects.interfaces.dataanalys.AnalysisPeriod
import com.salmanbwq.projects.interfaces.dataanalys.PeriodSummary
import java.text.SimpleDateFormat
import java.util.*


@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DataAnalysisScreen(
    navController: NavController,
    period: AnalysisPeriod,
    selectedDate: Calendar,
    summary: PeriodSummary,
    isLoading: Boolean,
    onPeriodChange: (AnalysisPeriod) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Análisis", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(4.dp))
            PeriodSelector(selected = period, onSelect = onPeriodChange)
            DateNavigator(
                period = period,
                selectedDate = selectedDate,
                onPrevious = onPrevious,
                onNext = onNext
            )
            if (isLoading) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }
            } else {
                SummarySection(summary = summary)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PeriodSelector(selected: AnalysisPeriod, onSelect: (AnalysisPeriod) -> Unit) {
    val periods = listOf(
        AnalysisPeriod.DAY to "Día",
        AnalysisPeriod.WEEK to "Semana",
        AnalysisPeriod.MONTH to "Mes",
        AnalysisPeriod.YEAR to "Año"
    )
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(4.dp)) {
            periods.forEach { (period, label) ->
                val isSelected = period == selected
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(
                        alpha = 0f
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelect(period) }) {
                    Text(
                        label,
                        modifier = Modifier.padding(vertical = 10.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun DateNavigator(
    period: AnalysisPeriod,
    selectedDate: Calendar,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    val label = when (period) {
        AnalysisPeriod.DAY -> SimpleDateFormat("dd MMMM yyyy", Locale.getDefault()).format(
            selectedDate.time
        )

        AnalysisPeriod.WEEK -> {
            val start = selectedDate.clone() as Calendar
            start.set(Calendar.DAY_OF_WEEK, start.firstDayOfWeek)
            val end = (start.clone() as Calendar).apply { add(Calendar.DAY_OF_WEEK, 6) }
            val fmt = SimpleDateFormat("dd MMM", Locale.getDefault())
            "${fmt.format(start.time)} — ${fmt.format(end.time)}"
        }

        AnalysisPeriod.MONTH -> SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(
            selectedDate.time
        ).replaceFirstChar { it.uppercase() }

        AnalysisPeriod.YEAR -> SimpleDateFormat(
            "yyyy",
            Locale.getDefault()
        ).format(selectedDate.time)
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onPrevious) {
            Icon(
                Icons.Default.Info,
                contentDescription = "Anterior"
            )
        }
        Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        IconButton(onClick = onNext) { Icon(Icons.Default.Info, contentDescription = "Siguiente") }
    }
}

@Composable
private fun SummarySection(summary: PeriodSummary) {
    if (summary.sessionCount == 0) {
        EmptyPeriod(); return
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "RESUMEN DEL PERIODO",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            letterSpacing = 1.5.sp,
            modifier = Modifier.padding(start = 4.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SummaryCard(
                Icons.Default.Info,
                "%.1f km".format(summary.totalKm),
                "Recorridos",
                Modifier.weight(1f)
            )
            SummaryCard(
                Icons.Default.Info,
                "%.0f km/h".format(summary.avgSpeed),
                "Vel. media",
                Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SummaryCard(
                Icons.Default.Info,
                "%.1f%%".format(summary.fuelConsumed),
                "Combustible",
                Modifier.weight(1f)
            )
            SummaryCard(
                Icons.Default.Info,
                "${summary.sessionCount}",
                "Sesiones",
                Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SummaryCard(
    icon: ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EmptyPeriod() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(32.dp)
            )
        }
        Text(
            "Sin datos en este periodo",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            "Graba una sesión de conducción para ver el análisis.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}