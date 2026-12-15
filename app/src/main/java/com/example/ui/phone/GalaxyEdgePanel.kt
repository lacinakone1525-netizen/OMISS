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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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

private val EDGE_SPLIT_PAIRS = listOf(
    Triple("Notes + Calculatrice", PhoneAppId.NOTES, PhoneAppId.CALCULATOR),
    Triple("Messages + Fichiers", PhoneAppId.MESSAGES, PhoneAppId.FILES),
    Triple("Galerie + Caméra", PhoneAppId.GALLERY, PhoneAppId.CAMERA),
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
    onOpenSplitScreen: (PhoneAppId, PhoneAppId) -> Unit = { a, _ -> onOpenApp(a) },
    onCallContact: (ContactPerson) -> Unit = {},
    onMessageContact: (ContactPerson) -> Unit = {},
    onToggleFlashlight: () -> Unit,
    onToggleDarkTheme: () -> Unit,
    onTogglePowerSaving: () -> Unit = {},
    onToggleAutoRotate: () -> Unit = {},
    onToggleAod: () -> Unit = {},
    onOptimizeMemory: () -> Unit,
    onLockScreen: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Applis, 1: Contacts, 2: Outils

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
                .padding(top = 20.dp, bottom = 20.dp, end = 10.dp)
                .widthIn(min = 232.dp, max = 264.dp)
                .fillMaxHeight(0.86f)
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
                    .padding(horizontal = 14.dp, vertical = 12.dp),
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
                            text = when (selectedTab) {
                                0 -> "Applis & Paires scindées"
                                1 -> "Contacts favoris (People)"
                                else -> "Outils rapides Galaxy"
                            },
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

                // Samsung Edge Panel Tabs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("Applis", "Contacts", "Outils").forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) SAMSUNG_BLUE else Color.White.copy(alpha = 0.1f),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .clickable { selectedTab = idx }
                                .testTag("edge_tab_$idx"),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 11.sp,
                                ),
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 7.dp),
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    when (selectedTab) {
                        0 -> {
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
                                            AppIconArtwork(appId = app, size = 46.dp)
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
                                text = "Paires Multi-Fenêtre",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFF7CC4FF),
                            )

                            EDGE_SPLIT_PAIRS.forEach { (title, appA, appB) ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color.White.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, Color(0xFF0381FE).copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            onOpenSplitScreen(appA, appB)
                                            onDismiss()
                                        },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Splitscreen,
                                            contentDescription = null,
                                            tint = Color(0xFF7CC4FF),
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }

                        1 -> {
                            uiState.contacts.forEach { contact ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color.White.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(contact.color),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(contact.initials, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = contact.name,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = contact.role,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = Color.White.copy(alpha = 0.65f),
                                                maxLines = 1,
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                onCallContact(contact)
                                                onDismiss()
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize(),
                                        ) {
                                            Icon(Icons.Rounded.Call, contentDescription = "Appeler", tint = Color(0xFF34D399), modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            onClick = {
                                                onMessageContact(contact)
                                                onDismiss()
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize(),
                                        ) {
                                            Icon(Icons.Rounded.Sms, contentDescription = "Message", tint = Color(0xFF60A5FA), modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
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
                                    icon = Icons.Rounded.BatterySaver,
                                    label = "Éco. batt.",
                                    active = uiState.isPowerSaving,
                                    onClick = onTogglePowerSaving,
                                    modifier = Modifier.weight(1f),
                                )
                                EdgeQuickActionButton(
                                    icon = Icons.Rounded.ScreenRotation,
                                    label = "Rotation",
                                    active = uiState.isAutoRotate,
                                    onClick = onToggleAutoRotate,
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                EdgeQuickActionButton(
                                    icon = Icons.Rounded.Visibility,
                                    label = "Always On",
                                    active = uiState.isAodEnabled,
                                    onClick = onToggleAod,
                                    modifier = Modifier.weight(1f),
                                )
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
                            }

                            EdgeQuickActionButton(
                                icon = Icons.Rounded.Lock,
                                label = "Verrouiller l'écran",
                                active = false,
                                onClick = {
                                    onDismiss()
                                    onLockScreen()
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "OMISSI • One UI 7 Edge",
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
