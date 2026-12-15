package com.example.ui.phone

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.device.openGooglePlayStore

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OmissiStoreScreen(
    uiState: PhoneUiState,
    onInstallCatalogApp: (StoreCatalogApp) -> Unit,
    onInstallCustomApp: (name: String, url: String, category: String) -> Boolean,
    onUninstallApp: (String) -> Unit,
    onOpenVirtualApp: (VirtualInstalledApp) -> Unit,
    onDismissStatus: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Toutes") }
    var showCustomDialog by remember { mutableStateOf(false) }

    var customName by remember { mutableStateOf("") }
    var customUrl by remember { mutableStateOf("") }
    var customCategory by remember { mutableStateOf("Web") }
    var customError by remember { mutableStateOf<String?>(null) }

    var playSearchQuery by remember { mutableStateOf("") }

    val installedById = remember(uiState.installedVirtualApps) {
        uiState.installedVirtualApps.associateBy { it.id }
    }

    val categories = listOf("Toutes", "Installées", "Social", "Productivité", "Médias", "IA & Dev")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Surface(tonalElevation = 3.dp, color = MaterialTheme.colorScheme.surface) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0x2610B981),
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Shop,
                                    contentDescription = null,
                                    tint = Color(0xFF10B981),
                                )
                            }
                        }
                        Column {
                            Text("Play Store • OMISSI", style = MaterialTheme.typography.headlineSmall)
                            Text(
                                text = "Espace virtuel indépendant • ${uiState.installedVirtualApps.size} app(s) installée(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF10B981),
                            )
                        }
                    }
                }

                PrimaryTabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Apps Virtuelles") },
                        modifier = Modifier.testTag("store_tab_virtual"),
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Google Play Store") },
                        modifier = Modifier.testTag("store_tab_play"),
                    )
                }
            }
        }

        if (uiState.virtualStatusMessage != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0x1F10B981),
                border = BorderStroke(1.dp, Color(0x5510B981)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(18.dp))
                    Text(
                        text = uiState.virtualStatusMessage,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismissStatus) {
                        Icon(Icons.Rounded.Close, contentDescription = "Fermer", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        if (selectedTab == 0) {
            Column(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Rechercher (WhatsApp, TikTok, YouTube…)") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("store_search_input"),
                        )
                        FilledTonalButton(
                            onClick = {
                                customError = null
                                showCustomDialog = true
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("store_add_custom_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("URL")
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(categories) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat) },
                            )
                        }
                    }
                }

                val catalogIds = remember { SamplePhoneData.storeCatalog.mapTo(mutableSetOf()) { it.id } }
                val customInstalled = uiState.installedVirtualApps.filter { app ->
                    app.id !in catalogIds &&
                        (searchQuery.isBlank() || app.name.contains(searchQuery, ignoreCase = true) || app.url.contains(searchQuery, ignoreCase = true)) &&
                        (selectedCategory == "Toutes" || selectedCategory == "Installées" || app.category.equals(selectedCategory, ignoreCase = true))
                }

                val filteredCatalog = SamplePhoneData.storeCatalog.filter { app ->
                    val isInstalled = installedById.containsKey(app.id)
                    val matchesSearch = searchQuery.isBlank() ||
                        app.name.contains(searchQuery, ignoreCase = true) ||
                        app.description.contains(searchQuery, ignoreCase = true)
                    val matchesCat = when (selectedCategory) {
                        "Toutes" -> true
                        "Installées" -> isInstalled
                        else -> app.category == selectedCategory
                    }
                    matchesSearch && matchesCat
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (customInstalled.isNotEmpty()) {
                        items(customInstalled, key = { it.id }) { app ->
                            StoreInstalledAppCard(
                                name = app.name,
                                category = app.category,
                                subtitle = app.url,
                                accentColor = Color(app.accentColorArgb),
                                iconLetter = app.iconLetter,
                                isInstalled = true,
                                testTagId = app.id,
                                onInstall = {},
                                onOpen = { onOpenVirtualApp(app) },
                                onUninstall = { onUninstallApp(app.id) },
                            )
                        }
                    }

                    items(filteredCatalog, key = { it.id }) { catalogApp ->
                        val installed = installedById[catalogApp.id]
                        StoreInstalledAppCard(
                            name = catalogApp.name,
                            category = catalogApp.category,
                            subtitle = catalogApp.description,
                            accentColor = Color(catalogApp.accentColorArgb),
                            iconLetter = catalogApp.iconLetter,
                            isInstalled = installed != null,
                            testTagId = catalogApp.id,
                            onInstall = { onInstallCatalogApp(catalogApp) },
                            onOpen = { if (installed != null) onOpenVirtualApp(installed) },
                            onUninstall = { onUninstallApp(catalogApp.id) },
                        )
                    }

                    if (filteredCatalog.isEmpty() && customInstalled.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text("Aucune application trouvée dans ce filtre", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Ajoutez n'importe quel site ou application web via le bouton + URL, ou recherchez-la sur Google Play Store.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val popularPlayQueries = listOf("WhatsApp", "TikTok", "Instagram", "Spotify", "ChatGPT", "YouTube", "Telegram", "Facebook")
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0x1F10B981)),
                        border = BorderStroke(1.dp, Color(0x5510B981)),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Rounded.Shop, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(30.dp))
                                Column {
                                    Text("Google Play Store officiel", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Recherchez et téléchargez n'importe quelle application Android officielle directement depuis le Play Store.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = playSearchQuery,
                                onValueChange = { playSearchQuery = it },
                                label = { Text("Nom de l'application à télécharger") },
                                placeholder = { Text("Ex : WhatsApp, Canva, CapCut…") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("play_store_query_input"),
                            )

                            Button(
                                onClick = { openGooglePlayStore(context, playSearchQuery) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981), contentColor = Color(0xFF041C14)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("store_open_google_play_button"),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(8.dp))
                                Text(
                                    if (playSearchQuery.isBlank()) "Ouvrir Google Play Store"
                                    else "Chercher « ${playSearchQuery.trim()} » sur Play Store",
                                )
                            }
                        }
                    }
                }

                item {
                    Text("Recherches populaires sur Google Play", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(popularPlayQueries) { suggestion ->
                            FilterChip(
                                selected = playSearchQuery.equals(suggestion, ignoreCase = true),
                                onClick = {
                                    playSearchQuery = suggestion
                                    openGooglePlayStore(context, suggestion)
                                },
                                label = { Text(suggestion) },
                            )
                        }
                    }
                }

                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text("Astuce espace virtuel indépendant", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "Pour utiliser un service (WhatsApp Web, TikTok, YouTube, Gmail, ChatGPT…) isolé à l'intérieur d'OMISSI sans l'installer sur votre téléphone physique, utilisez l'onglet « Apps Virtuelles ».",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCustomDialog) {
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            title = { Text("Installer une App dans OMISSI") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Ajoutez n'importe quelle application web ou portail directement sur l'écran d'accueil virtuel OMISSI.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it; customError = null },
                        label = { Text("Nom de l'application") },
                        placeholder = { Text("Ex : Mon Site / Twitch") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("custom_app_name_input"),
                    )
                    OutlinedTextField(
                        value = customUrl,
                        onValueChange = { customUrl = it; customError = null },
                        label = { Text("Adresse Web (URL)") },
                        placeholder = { Text("Ex : https://twitch.tv") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("custom_app_url_input"),
                    )
                    OutlinedTextField(
                        value = customCategory,
                        onValueChange = { customCategory = it },
                        label = { Text("Catégorie") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (customError != null) {
                        Text(customError.orEmpty(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val ok = onInstallCustomApp(customName, customUrl, customCategory)
                        if (ok) {
                            customName = ""
                            customUrl = ""
                            customError = null
                            showCustomDialog = false
                        } else {
                            customError = "Indiquez un nom et une adresse web valide (ex : exemple.com)."
                        }
                    },
                    modifier = Modifier.testTag("custom_app_install_confirm"),
                ) {
                    Text("Installer")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDialog = false }) { Text("Annuler") }
            },
        )
    }
}

@Composable
private fun StoreInstalledAppCard(
    name: String,
    category: String,
    subtitle: String,
    accentColor: Color,
    iconLetter: String,
    isInstalled: Boolean,
    testTagId: String,
    onInstall: () -> Unit,
    onOpen: () -> Unit,
    onUninstall: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = { if (isInstalled) onOpen() else onInstall() }),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accentColor),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = iconLetter,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accentColor.copy(alpha = 0.18f),
                    ) {
                        Text(
                            text = category,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (isInstalled) {
                FilledTonalButton(
                    onClick = onOpen,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("store_open_$testTagId"),
                ) {
                    Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Ouvrir")
                }
                IconButton(
                    onClick = onUninstall,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("store_uninstall_$testTagId"),
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Désinstaller $name", tint = Color(0xFFFCA5A5))
                }
            } else {
                Button(
                    onClick = onInstall,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("store_install_$testTagId"),
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Installer")
                }
            }
        }
    }
}
