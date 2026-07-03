package com.salmanbwq.projects.interfaces.livedata.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salmanbwq.projects.R
import com.salmanbwq.projects.lib.utils.LiveVehicleData
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.style.TextAlign


private val BgDark = Color(0xFF0D0F14)
private val BgCard = Color(0xFF161A22)
private val TrackColor = Color(0xFF252B38)
private val AccentBlue = Color(0xFF4FC3F7)
private val AccentGreen = Color(0xFF69F0AE)
private val AccentOrange = Color(0xFFFFB74D)
private val AccentRed = Color(0xFFFF5252)
private val AccentPurple = Color(0xFFCE93D8)
private val AccentCyan = Color(0xFF80DEEA)
private val TextPrimary = Color(0xFFF0F4FF)
private val TextMuted = Color(0xFF6B7A99)


@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LiveDataScreen(
    liveData: LiveVehicleData,
    isConnected: Boolean,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.LiveData_title),
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Volver",
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BgDark),
                actions = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(
                                    if (isConnected) AccentGreen else AccentRed,
                                    shape = CircleShape
                                )
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (isConnected) stringResource(R.string.LiveData_status_connected)
                            else stringResource(R.string.LiveData_status_disconnected),
                            color = if (isConnected) AccentGreen else AccentRed,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            )
        },
        containerColor = BgDark
    ) { padding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GaugeCard(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.LiveData_gauge_speed),
                    value = liveData.velocity.toFloat(),
                    maxValue = 240f,
                    unit = "km/h",
                    accentColor = AccentBlue,
                    gaugeSize = 140.dp
                )
                GaugeCard(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.LiveData_gauge_rpm),
                    value = liveData.rpm.toFloat(),
                    maxValue = 8000f,
                    unit = "rpm",
                    accentColor = AccentOrange,
                    gaugeSize = 140.dp
                )
            }

            SectionLabel(stringResource(R.string.LiveData_section_engine))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GaugeCard(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.LiveData_gauge_fuel),
                    value = liveData.fuel.toFloat(),
                    maxValue = 100f,
                    unit = "%",
                    accentColor = AccentGreen,
                    gaugeSize = 110.dp,
                    alertThreshold = 15f,
                    alertAbove = false,
                    alertColor = AccentRed
                )
                GaugeCard(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.LiveData_gauge_load),
                    value = liveData.engineLoad.toFloat(),
                    maxValue = 100f,
                    unit = "%",
                    accentColor = AccentPurple,
                    gaugeSize = 110.dp,
                    alertThreshold = 90f,
                    alertAbove = true,
                    alertColor = AccentRed
                )
            }

            SectionLabel(stringResource(R.string.LiveData_section_temps))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GaugeCard(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.LiveData_gauge_coolant),
                    value = liveData.coolantTemp.toFloat(),
                    maxValue = 130f,
                    unit = "°C",
                    accentColor = AccentCyan,
                    gaugeSize = 110.dp,
                    alertThreshold = 110f,
                    alertAbove = true,
                    alertColor = AccentRed
                )
                GaugeCard(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.LiveData_gauge_oil),
                    value = liveData.oilTemp.toFloat(),
                    maxValue = 150f,
                    unit = "°C",
                    accentColor = AccentOrange,
                    gaugeSize = 110.dp,
                    alertThreshold = 130f,
                    alertAbove = true,
                    alertColor = AccentRed
                )
            }

            SectionLabel(stringResource(R.string.LiveData_section_intake))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GaugeCard(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.LiveData_gauge_intake_air),
                    value = liveData.intakeAirTemp.toFloat(),
                    maxValue = 80f,
                    unit = "°C",
                    accentColor = AccentCyan,
                    gaugeSize = 110.dp,
                    alertThreshold = 60f,
                    alertAbove = true,
                    alertColor = AccentOrange
                )
                GaugeCard(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.LiveData_gauge_map),
                    value = liveData.mapPressure.toFloat(),
                    maxValue = 255f,
                    unit = "kPa",
                    accentColor = AccentBlue,
                    gaugeSize = 110.dp
                )
            }

            if (!isConnected) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = AccentRed.copy(alpha = 0.1f),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(
                        stringResource(R.string.LiveData_no_connection),
                        modifier = Modifier.padding(12.dp),
                        color = AccentRed,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}


@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        color = TextMuted,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.5.sp,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
    )
}


@Composable
fun GaugeCard(
    modifier: Modifier = Modifier,
    label: String,
    value: Float,
    maxValue: Float,
    unit: String,
    accentColor: Color,
    gaugeSize: Dp = 120.dp,
    alertThreshold: Float? = null,
    alertAbove: Boolean = false,
    alertColor: Color = AccentRed
) {
    val inAlert = alertThreshold != null &&
            if (alertAbove) value >= alertThreshold else value <= alertThreshold

    val activeColor = if (inAlert) alertColor else accentColor

    val animatedValue by animateFloatAsState(
        targetValue = (value / maxValue).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 400, easing = EaseOutCubic),
        label = "gauge_$label"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "alert_$label")
    val alertAlpha by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alert_alpha_$label"
    )

    Surface(
        modifier = modifier,
        color = BgCard,
        shape = MaterialTheme.shapes.large,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                color = TextMuted,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.5.sp
            )

            Box(contentAlignment = Alignment.Center) {
                CircularGauge(
                    progress = animatedValue,
                    color = if (inAlert) activeColor.copy(alpha = alertAlpha) else activeColor,
                    trackColor = TrackColor,
                    size = gaugeSize
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = value.toInt().toString(),
                        color = if (inAlert) activeColor.copy(alpha = alertAlpha) else TextPrimary,
                        fontSize = if (gaugeSize >= 140.dp) 30.sp else 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = unit,
                        color = TextMuted,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}


@Composable
fun CircularGauge(
    progress: Float,
    color: Color,
    trackColor: Color,
    size: Dp,
    strokeWidth: Dp = 9.dp,
    startAngle: Float = 150f,
    sweepRange: Float = 240f
) {
    Canvas(modifier = Modifier.size(size)) {
        val stroke = strokeWidth.toPx()
        val inset = stroke / 2f
        val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
        val topLeft = Offset(inset, inset)

        drawArc(
            color = trackColor,
            startAngle = startAngle,
            sweepAngle = sweepRange,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )

        if (progress > 0f) {
            drawArc(
                color = color,
                startAngle = startAngle,
                sweepAngle = sweepRange * progress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
    }
}