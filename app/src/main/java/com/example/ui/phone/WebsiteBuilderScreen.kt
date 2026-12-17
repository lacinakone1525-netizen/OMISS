package com.example.ui.phone

import android.annotation.SuppressLint
import android.content.Intent
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Web
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.web.WebsiteHtmlGenerator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WebsiteBuilderScreen(
    uiState: PhoneUiState,
    onApplyTemplate: (SiteTemplateType) -> Unit,
    onSaveProject: (WebsiteProject) -> Unit,
    onAddHighlight: (title: String, description: String, priceTag: String) -> Unit,
    onRemoveHighlight: (String) -> Unit,
    onSyncWithNeoLifeShop: () -> Unit,
    onPublishLocally: () -> String?,
    onOpenPublishedInWebApp: () -> Unit,
    onOpenExternalPortal: (url: String, title: String) -> Unit,
    onDismissStatus: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddHighlightDialog by remember { mutableStateOf(false) }
    var localExportMessage by remember { mutableStateOf<String?>(null) }

    val project = uiState.websiteProject
    var siteName by remember(project) { mutableStateOf(project.siteName) }
    var headline by remember(project) { mutableStateOf(project.headline) }
    var subheadline by remember(project) { mutableStateOf(project.subheadline) }
    var aboutText by remember(project) { mutableStateOf(project.aboutText) }
    var ctaLabel by remember(project) { mutableStateOf(project.ctaLabel) }
    var whatsappPhone by remember(project) { mutableStateOf(project.whatsappPhone) }
    var contactEmail by remember(project) { mutableStateOf(project.contactEmail) }
    var cityCountry by remember(project) { mutableStateOf(project.cityCountry) }
    var themePreset by remember(project) { mutableStateOf(project.themePreset) }
    var includeCatalog by remember(project) { mutableStateOf(project.includeNeoLifeCatalog) }

    fun currentDraftProject(): WebsiteProject = project.copy(
        siteName = siteName,
        headline = headline,
        subheadline = subheadline,
        aboutText = aboutText,
        ctaLabel = ctaLabel,
        whatsappPhone = whatsappPhone,
        contactEmail = contactEmail,
        cityCountry = cityCountry,
        themePreset = themePreset,
        includeNeoLifeCatalog = includeCatalog,
    )

    val liveHtml = remember(
        siteName,
        headline,
        subheadline,
        aboutText,
        ctaLabel,
        whatsappPhone,
        contactEmail,
        cityCountry,
        themePreset,
        includeCatalog,
        project.templateType,
        project.highlights,
        uiState.shopProfile,
        uiState.shopProducts,
    ) {
        WebsiteHtmlGenerator.buildWebsiteHtml(
            project = currentDraftProject(),
            shopProfile = uiState.shopProfile,
            shopProducts = uiState.shopProducts,
        )
    }

    val htmlExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html"),
    ) { uri ->
        if (uri != null) {
            val res = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(liveHtml.toByteArray(Charsets.UTF_8))
                } ?: error("Flux indisponible")
            }
            localExportMessage = if (res.isSuccess) {
                "Fichier index.html enregistré. Vous pouvez le déposer sur Netlify Drop ou GitHub."
            } else {
                "Impossible d'enregistrer le fichier HTML."
            }
        }
    }

    fun shareHtmlFileAsText() {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "${siteName.ifBlank { "Mon Site Web" }} — Code HTML")
            putExtra(Intent.EXTRA_TEXT, liveHtml)
        }
        runCatching {
            context.startActivity(Intent.createChooser(sendIntent, "Partager le code du site web"))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.secondary,
                                    ),
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = siteName.ifBlank { "Créateur de Site Web" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${project.templateType.label} • ${themePreset.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = {
                            onSaveProject(currentDraftProject())
                            onPublishLocally()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("site_quick_publish_icon"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = "Publier le site localement",
                        )
                    }
                    IconButton(
                        onClick = { htmlExportLauncher.launch("index.html") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("site_quick_export_icon"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = "Exporter index.html",
                        )
                    }
                }

                PrimaryTabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Éditeur") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("site_tab_editor"),
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Aperçu Live") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("site_tab_preview"),
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Publier & Web") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("site_tab_publish"),
                    )
                }
            }
        }

        val bannerMessage = localExportMessage ?: uiState.siteStatusMessage
        if (bannerMessage != null) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = bannerMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = {
                            localExportMessage = null
                            onDismissStatus()
                        },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Fermer",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
        ) {
            when (selectedTab) {
                0 -> SiteEditorTab(
                    project = project,
                    siteName = siteName,
                    onSiteNameChange = { siteName = it },
                    headline = headline,
                    onHeadlineChange = { headline = it },
                    subheadline = subheadline,
                    onSubheadlineChange = { subheadline = it },
                    aboutText = aboutText,
                    onAboutTextChange = { aboutText = it },
                    ctaLabel = ctaLabel,
                    onCtaLabelChange = { ctaLabel = it },
                    whatsappPhone = whatsappPhone,
                    onWhatsappPhoneChange = { whatsappPhone = it },
                    contactEmail = contactEmail,
                    onContactEmailChange = { contactEmail = it },
                    cityCountry = cityCountry,
                    onCityCountryChange = { cityCountry = it },
                    themePreset = themePreset,
                    onThemeSelect = { themePreset = it },
                    includeCatalog = includeCatalog,
                    onIncludeCatalogChange = { includeCatalog = it },
                    onApplyTemplate = onApplyTemplate,
                    onSyncNeoLife = onSyncWithNeoLifeShop,
                    onSave = { onSaveProject(currentDraftProject()) },
                    onOpenPreview = {
                        onSaveProject(currentDraftProject())
                        selectedTab = 1
                    },
                    onAddHighlightClick = { showAddHighlightDialog = true },
                    onRemoveHighlight = onRemoveHighlight,
                )

                1 -> SiteLivePreviewTab(
                    html = liveHtml,
                    siteName = siteName.ifBlank { "Mon Site Web" },
                )

                else -> SitePublishTab(
                    siteName = siteName.ifBlank { "Mon Site Web" },
                    liveUrl = uiState.siteLivePreviewUrl,
                    onPublishLocally = {
                        onSaveProject(currentDraftProject())
                        onPublishLocally()
                    },
                    onOpenInWebApp = {
                        onSaveProject(currentDraftProject())
                        onOpenPublishedInWebApp()
                    },
                    onExportHtml = {
                        onSaveProject(currentDraftProject())
                        htmlExportLauncher.launch("index.html")
                    },
                    onShareHtml = ::shareHtmlFileAsText,
                    onOpenExternalPortal = onOpenExternalPortal,
                )
            }
        }
    }

    if (showAddHighlightDialog) {
        SiteAddHighlightDialog(
            onDismiss = { showAddHighlightDialog = false },
            onAdd = { title, desc, price ->
                onAddHighlight(title, desc, price)
                showAddHighlightDialog = false
            },
        )
    }
}

@Composable
private fun SiteEditorTab(
    project: WebsiteProject,
    siteName: String,
    onSiteNameChange: (String) -> Unit,
    headline: String,
    onHeadlineChange: (String) -> Unit,
    subheadline: String,
    onSubheadlineChange: (String) -> Unit,
    aboutText: String,
    onAboutTextChange: (String) -> Unit,
    ctaLabel: String,
    onCtaLabelChange: (String) -> Unit,
    whatsappPhone: String,
    onWhatsappPhoneChange: (String) -> Unit,
    contactEmail: String,
    onContactEmailChange: (String) -> Unit,
    cityCountry: String,
    onCityCountryChange: (String) -> Unit,
    themePreset: SiteThemePreset,
    onThemeSelect: (SiteThemePreset) -> Unit,
    includeCatalog: Boolean,
    onIncludeCatalogChange: (Boolean) -> Unit,
    onApplyTemplate: (SiteTemplateType) -> Unit,
    onSyncNeoLife: () -> Unit,
    onSave: () -> Unit,
    onOpenPreview: () -> Unit,
    onAddHighlightClick: () -> Unit,
    onRemoveHighlight: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "1. Choisir un modèle de site",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SiteTemplateType.entries.forEach { tpl ->
                    FilterChip(
                        selected = project.templateType == tpl,
                        onClick = { onApplyTemplate(tpl) },
                        label = { Text(tpl.label) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("site_template_${tpl.name.lowercase()}"),
                    )
                }
            }
            Text(
                text = project.templateType.summary,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        item {
            Text(
                text = "2. Couleurs & Thème visuel",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SiteThemePreset.entries.forEach { preset ->
                    val selected = themePreset == preset
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onThemeSelect(preset) }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("site_theme_${preset.name.lowercase()}"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(preset.primaryColor)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = preset.label,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = preset.label.substringBefore(' '),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "3. Contenu principal du site",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    OutlinedTextField(
                        value = siteName,
                        onValueChange = onSiteNameChange,
                        label = { Text("Nom du site / Entreprise *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("site_name_input"),
                    )
                    OutlinedTextField(
                        value = headline,
                        onValueChange = onHeadlineChange,
                        label = { Text("Grand titre (Hero) *") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("site_headline_input"),
                    )
                    OutlinedTextField(
                        value = subheadline,
                        onValueChange = onSubheadlineChange,
                        label = { Text("Sous-titre / Promesse client") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = aboutText,
                        onValueChange = onAboutTextChange,
                        label = { Text("Section À propos") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = ctaLabel,
                        onValueChange = onCtaLabelChange,
                        label = { Text("Texte du bouton principal") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = whatsappPhone,
                        onValueChange = onWhatsappPhoneChange,
                        label = { Text("Téléphone WhatsApp (ex: +22507...)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = contactEmail,
                        onValueChange = onContactEmailChange,
                        label = { Text("Email de contact") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = cityCountry,
                        onValueChange = onCityCountryChange,
                        label = { Text("Ville / Pays") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Intégrer ma Boutique NeoLife",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Affiche vos compléments et le panier WhatsApp sur le site",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = includeCatalog,
                            onCheckedChange = onIncludeCatalogChange,
                            modifier = Modifier.testTag("site_include_neolife_switch"),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onSyncNeoLife,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("site_sync_neolife_button"),
                        ) {
                            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Synchro Boutique")
                        }
                        Button(
                            onClick = onSave,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("site_save_button"),
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Enregistrer")
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenPreview,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("site_goto_preview_button"),
                    ) {
                        Icon(Icons.Rounded.Web, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Voir le rendu en direct")
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "4. Blocs Services / Offres (${project.highlights.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                OutlinedButton(
                    onClick = onAddHighlightClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("site_add_highlight_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("Ajouter")
                }
            }
        }

        items(project.highlights, key = { it.id }) { item ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (item.description.isNotBlank()) {
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (item.priceTag.isNotBlank()) {
                            Text(
                                text = item.priceTag,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    IconButton(
                        onClick = { onRemoveHighlight(item.id) },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Supprimer le bloc ${item.title}",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun SiteLivePreviewTab(
    html: String,
    siteName: String,
) {
    val context = LocalContext.current
    var mobileFrame by remember { mutableStateOf(true) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    LaunchedEffect(html, reloadNonce) {
        webViewRef?.loadDataWithBaseURL(
            "https://omissi.local/",
            html,
            "text/html",
            "UTF-8",
            null,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = mobileFrame,
                    onClick = { mobileFrame = true },
                    leadingIcon = { Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Mobile") },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                )
                FilterChip(
                    selected = !mobileFrame,
                    onClick = { mobileFrame = false },
                    leadingIcon = { Icon(Icons.Rounded.Web, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Large") },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                )
            }
            IconButton(
                onClick = { reloadNonce++ },
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Actualiser l'aperçu de $siteName")
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 2.dp,
            modifier = Modifier
                .weight(1f)
                .then(
                    if (mobileFrame) Modifier.widthIn(max = 390.dp) else Modifier.fillMaxWidth(),
                )
                .fillMaxWidth(),
        ) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?,
                            ): Boolean {
                                val target = request?.url?.toString().orEmpty()
                                if (target.startsWith("https://omissi.local/")) {
                                    return false
                                }
                                if (target.startsWith("https://") || target.startsWith("http://") || target.startsWith("mailto:")) {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, request?.url))
                                    }
                                    return true
                                }
                                return false
                            }
                        }
                        loadDataWithBaseURL("https://omissi.local/", html, "text/html", "UTF-8", null)
                        webViewRef = this
                    }
                },
                update = { view ->
                    webViewRef = view
                },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("site_preview_webview"),
            )
        }
    }
}
