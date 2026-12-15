package com.example.ui.phone

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val SAMSUNG_BLUE = Color(0xFF0381FE)

private val EDGE_SHORTCUT_APPS = listOf(
    PhoneAppId.CAMERA,
    PhoneAppId.MESSAGES,
    PhoneAppId.GALLERY,
    PhoneAppId.VAULT,
    PhoneAppId.CLOUD,
    PhoneAppId.FILES,
    PhoneAppId.NOTES,
    PhoneAppId.CALCULATOR,
)

@Composable
fun GalaxyEdgeHandle(
    onOpenEdgePanel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .width(32.dp)
            .height(104.dp)
            .pointerInput(Unit) {
                detectHorizontalDragGestures { _, dragAmount ->
                    if (dragAmount < -10f) {
                        onOpenEdgePanel()
                    }
                }
            }
            .clickable(onClick = onOpenEdgePanel)
            .testTag("galaxy_edge_handle"),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Surface(
            modifier = Modifier
                .padding(end = 2.dp)
                .width(6.dp)
                .height(74.dp),
            shape = RoundedCornerShape(50),
            color = Color.White.copy(alpha = 0.56f),
            border = BorderStroke(0.8.dp, Color(0xFF0381FE).copy(alpha = 0.72f)),
            shadowElevation = 6.dp,
        ) {}
    }
}

@Composable
fun GalaxyEdgePanelOverlay(
    uiState: PhoneUiState,
    onOpenApp: (PhoneAppId) -> Unit,
    onToggleFlashlight: () -> Unit,
    onToggleDarkTheme: () -> Unit,
    onOptimizeMemory: () -> Unit,
    onLockScreen: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0x70060912))
            .pointerInput(Unit) {
                detectHorizontalDragGestures { _, dragAmount ->
                    if (dragAmount > 16f) {
                        onDismiss()
                    }
                }
            }
            .clickable(onClick = onDismiss)
            .testTag("galaxy_edge_panel"),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Surface(
            modifier = Modifier
                .padding(top = 24.dp, bottom = 24.dp, end = 10.dp)
                .widthIn(min = 216.dp, max = 246.dp)
                .fillMaxHeight(0.84f)
                .clickable(enabled = false) {},
            shape = RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp, topEnd = 22.dp, bottomEnd = 22.dp),
            color = Color(0xEE111726),
            tonalElevation = 12.dp,
            shadowElevation = 18.dp,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF151E33), Color(0xFF0E1422)),
                        ),
                    )
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Volet Edge",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                        Text(
                            text = "Accès rapide Galaxy",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF7CC4FF),
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("galaxy_edge_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Fermer le volet Edge",
                            tint = Color.White.copy(alpha = 0.85f),
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val rows = EDGE_SHORTCUT_APPS.chunked(2)
                    rows.forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            pair.forEach { app ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            onOpenApp(app)
                                            onDismiss()
                                        }
                                        .padding(vertical = 6.dp, horizontal = 4.dp)
                                        .testTag("edge_app_${app.name.lowercase()}"),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    AppIconArtwork(appId = app, size = 48.dp)
                                    Text(
                                        text = app.title,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                        color = Color.White.copy(alpha = 0.92f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                    Text(
                        text = "Outils Galaxy",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White.copy(alpha = 0.78f),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        EdgeQuickActionButton(
                            icon = Icons.Rounded.FlashlightOn,
                            label = "Torche",
                            active = uiState.isFlashlightOn,
                            onClick = onToggleFlashlight,
                            modifier = Modifier.weight(1f),
                        )
                        EdgeQuickActionButton(
                            icon = Icons.Rounded.DarkMode,
                            label = "Sombre",
                            active = uiState.isDarkTheme,
                            onClick = onToggleDarkTheme,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        EdgeQuickActionButton(
                            icon = Icons.Rounded.Bolt,
                            label = "Optimiser",
                            active = false,
                            onClick = {
                                onOptimizeMemory()
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f),
                        )
                        EdgeQuickActionButton(
                            icon = Icons.Rounded.Lock,
                            label = "Verrou",
                            active = false,
                            onClick = {
                                onDismiss()
                                onLockScreen()
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "OMISSI • One UI Edge",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.56f),
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
        }
    }
}

@Composable
private fun EdgeQuickActionButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (active) SAMSUNG_BLUE else Color.White.copy(alpha = 0.1f),
        border = BorderStroke(
            width = 1.dp,
            color = if (active) Color(0xFF7CC4FF) else Color.White.copy(alpha = 0.14f),
        ),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Medium),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
