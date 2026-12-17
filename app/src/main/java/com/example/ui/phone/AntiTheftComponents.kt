package com.example.ui.phone

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.antitheft.DeviceLocationPing
import com.example.antitheft.ProtectedDevice
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

@Composable
fun AntiTheftRadarMap(
    device: ProtectedDevice,
    pings: List<DeviceLocationPing>,
    onMapClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val hasValidCoords = abs(device.latitude) > 0.0001 || abs(device.longitude) > 0.0001
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF07131D),
        contentColor = Color.White,
        border = BorderStroke(1.dp, Color(0x4410B981)),
        modifier = modifier
            .fillMaxWidth()
            .height(216.dp)
            .clip(RoundedCornerShape(22.dp))
            .then(if (onMapClick != null && hasValidCoords) Modifier.clickable(onClick = onMapClick) else Modifier),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val cx = w / 2f
                val cy = h / 2f

                // Grid lines
                val gridColor = Color(0xFF10B981).copy(alpha = 0.12f)
                val stepX = w / 6f
                val stepY = h / 4f
                for (i in 1..5) {
                    drawLine(gridColor, Offset(stepX * i, 0f), Offset(stepX * i, h), strokeWidth = 1.dp.toPx())
                }
                for (j in 1..3) {
                    drawLine(gridColor, Offset(0f, stepY * j), Offset(w, stepY * j), strokeWidth = 1.dp.toPx())
                }

                // Concentric radar rings
                listOf(0.44f, 0.30f, 0.16f).forEach { factor ->
                    drawCircle(
                        color = Color(0xFF34D399).copy(alpha = 0.22f),
                        radius = minOf(w, h) * factor,
                        center = Offset(cx, cy),
                        style = Stroke(
                            width = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                        ),
                    )
                }

                if (hasValidCoords) {
                    val trailPoints = pings.take(10).reversed().map { it.latitude to it.longitude } +
                        listOf(device.latitude to device.longitude)
                    val lats = trailPoints.map { it.first }
                    val lngs = trailPoints.map { it.second }
                    val spanLat = max((lats.maxOrNull() ?: device.latitude) - (lats.minOrNull() ?: device.latitude), 0.0025)
                    val spanLng = max((lngs.maxOrNull() ?: device.longitude) - (lngs.minOrNull() ?: device.longitude), 0.0025)

                    fun mapPoint(lat: Double, lng: Double): Offset {
                        val normX = ((lng - device.longitude) / spanLng).toFloat().coerceIn(-0.42f, 0.42f)
                        val normY = ((device.latitude - lat) / spanLat).toFloat().coerceIn(-0.42f, 0.42f)
                        return Offset(cx + normX * w * 0.8f, cy + normY * h * 0.72f)
                    }

                    if (trailPoints.size > 1) {
                        val trailPath = Path()
                        trailPoints.forEachIndexed { idx, (lat, lng) ->
                            val pt = mapPoint(lat, lng)
                            if (idx == 0) trailPath.moveTo(pt.x, pt.y) else trailPath.lineTo(pt.x, pt.y)
                            drawCircle(
                                color = Color(0xFF38BDF8).copy(alpha = 0.65f),
                                radius = 4.dp.toPx(),
                                center = pt,
                            )
                        }
                        drawPath(
                            path = trailPath,
                            color = Color(0xFF38BDF8).copy(alpha = 0.7f),
                            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }

                    val centerColor = if (device.lostMode || device.ringAlarm) Color(0xFFEF4444) else Color(0xFF10B981)
                    drawCircle(
                        color = centerColor.copy(alpha = 0.18f),
                        radius = 34.dp.toPx(),
                        center = Offset(cx, cy),
                    )
                    drawCircle(
                        color = centerColor,
                        radius = 10.dp.toPx(),
                        center = Offset(cx, cy),
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 4.dp.toPx(),
                        center = Offset(cx, cy),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xCC0F172A),
                    border = BorderStroke(1.dp, Color(0x5534D399)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GpsFixed,
                            contentDescription = null,
                            tint = Color(0xFF34D399),
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = if (hasValidCoords) {
                                "${String.format(Locale.US, "%.5f", device.latitude)}, ${String.format(Locale.US, "%.5f", device.longitude)}"
                            } else {
                                "En attente du 1er point GPS"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                        )
                    }
                }

                if (hasValidCoords) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xCC0F172A),
                    ) {
                        Text(
                            text = "±${device.accuracyMeters.toInt().coerceAtLeast(1)} m",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFA7F3D0),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xCC0F172A),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp),
            ) {
                Text(
                    text = if (hasValidCoords) {
                        "${device.deviceName} • ${device.lastSeenLabel}"
                    } else {
                        "Appuyez sur « Localiser cet appareil » pour enregistrer la position"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.88f),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
fun RemoteAntiTheftAlarmBanner(
    onStopAlarm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF991B1B),
        border = BorderStroke(1.5.dp, Color(0xFFFCA5A5)),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .testTag("antitheft_alarm_banner"),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = stringResource(R.string.antitheft_alarm_banner),
                tint = Color.White,
                modifier = Modifier.size(26.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.antitheft_alarm_banner),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
                Text(
                    text = "Déclenchée depuis votre compte OMISSI",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFFECACA),
                )
            }
            Button(
                onClick = onStopAlarm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFF991B1B),
                ),
                modifier = Modifier.testTag("antitheft_stop_alarm_button"),
            ) {
                Icon(Icons.Rounded.NotificationsOff, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text("Arrêter", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun LostModeFullScreenOverlay(
    deviceName: String,
    lostMessage: String,
    emergencyPhone: String,
    isPinConfigured: Boolean,
    expectedPin: String,
    isAlarmActive: Boolean,
    onCallOwner: (String) -> Unit,
    onStopAlarm: () -> Unit,
    onUnlockSuccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showPinPrompt by remember { mutableStateOf(false) }
    var enteredPin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1F0910), Color(0xFF0B0F1A), Color(0xFF050811)),
                ),
            )
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 460.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFEF4444).copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = stringResource(R.string.antitheft_lost_mode_banner),
                    tint = Color(0xFFFCA5A5),
                    modifier = Modifier.size(38.dp),
                )
            }

            Text(
                text = stringResource(R.string.antitheft_lost_mode_banner),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                textAlign = TextAlign.Center,
            )

            Text(
                text = deviceName,
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFFFCA5A5),
            )

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = lostMessage,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(18.dp),
                )
            }

            if (emergencyPhone.isNotBlank()) {
                Button(
                    onClick = { onCallOwner(emergencyPhone) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF10B981),
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lost_mode_call_owner_button"),
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text("Appeler le propriétaire ($emergencyPhone)", fontWeight = FontWeight.Bold)
                }
            }

            if (isAlarmActive) {
                FilledTonalButton(
                    onClick = onStopAlarm,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lost_mode_stop_alarm_button"),
                ) {
                    Icon(Icons.Rounded.NotificationsOff, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text("Couper la sonnerie d'alerte")
                }
            }

            if (!showPinPrompt) {
                OutlinedButton(
                    onClick = {
                        if (isPinConfigured && expectedPin.length == 4) {
                            showPinPrompt = true
                            enteredPin = ""
                            pinError = null
                        } else {
                            onUnlockSuccess()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lost_mode_unlock_trigger_button"),
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = if (isPinConfigured) "Déverrouiller (Propriétaire • PIN)" else "Désactiver le Mode Perdu",
                        color = Color.White,
                    )
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Code PIN OMISSI (${enteredPin.length}/4)",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                        )
                        if (pinError != null) {
                            Text(
                                text = pinError.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFCA5A5),
                            )
                        }
                        val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("C", "0", "OK"))
                        rows.forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                row.forEach { key ->
                                    FilledTonalButton(
                                        onClick = {
                                            when (key) {
                                                "C" -> {
                                                    enteredPin = ""
                                                    pinError = null
                                                }
                                                "OK" -> {
                                                    if (enteredPin == expectedPin) {
                                                        onUnlockSuccess()
                                                    } else {
                                                        pinError = "Code PIN incorrect"
                                                        enteredPin = ""
                                                    }
                                                }
                                                else -> if (enteredPin.length < 4) {
                                                    enteredPin += key
                                                    if (enteredPin.length == 4 && enteredPin == expectedPin) {
                                                        onUnlockSuccess()
                                                    }
                                                }
                                            }
                                        },
                                        modifier = Modifier.testTag("lost_pin_key_$key"),
                                    ) {
                                        Text(key)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(16.dp))
                Text(
                    text = "Protégé par votre compte Google OMISSI",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.7f),
                )
            }
        }
    }
}
