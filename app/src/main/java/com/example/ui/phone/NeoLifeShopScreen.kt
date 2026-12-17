package com.example.ui.phone

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.shop.NeoLifeShopWebExporter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NeoLifeShopScreen(
    uiState: PhoneUiState,
    onAddToCart: (String) -> Unit,
    onDecrementCart: (String) -> Unit,
    onClearCart: () -> Unit,
    onSubmitOrder: (customerName: String, customerPhone: String, deliveryAddress: String) -> ShopOrder?,
    onUpdateOrderStatus: (orderId: String, nextStatus: String) -> Unit,
    onDeleteOrder: (orderId: String) -> Unit,
    onSaveProduct: (
        id: String?,
        name: String,
        category: String,
        description: String,
        priceAmount: Long,
        unitLabel: String,
        stockCount: Int,
        inStock: Boolean,
    ) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onRestoreDefaults: () -> Unit,
    onSaveProfile: (DistributorProfile) -> Unit,
    onOpenOfficialPortal: (url: String, title: String) -> Unit,
    onOpenWebsiteBuilder: () -> Unit = {},
    onDismissStatus: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(ShopCategory.ALL) }
    var editingProduct by remember { mutableStateOf<ShopSupplement?>(null) }
    var showCreateProduct by remember { mutableStateOf(false) }
    var showProfileEditor by remember { mutableStateOf(false) }
    var lastSubmittedOrder by remember { mutableStateOf<ShopOrder?>(null) }
    var localExportMessage by remember { mutableStateOf<String?>(null) }

    val htmlExporterLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html"),
    ) { uri ->
        if (uri != null) {
            val result = runCatching {
                val html = NeoLifeShopWebExporter.buildStandaloneShopHtml(
                    profile = uiState.shopProfile,
                    products = uiState.shopProducts,
                )
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(html.toByteArray(Charsets.UTF_8))
                } ?: error("Flux de sortie indisponible")
            }
            localExportMessage = if (result.isSuccess) {
                "Boutique en ligne exportée en HTML avec succès."
            } else {
                "Impossible d'exporter le fichier HTML."
            }
        }
    }

    val cartItems = remember(uiState.shopCartQuantities, uiState.shopProducts) {
        uiState.shopCartQuantities.entries.mapNotNull { (productId, qty) ->
            val product = uiState.shopProducts.find { it.id == productId } ?: return@mapNotNull null
            if (qty <= 0) null else product to qty
        }
    }
    val cartCount = cartItems.sumOf { it.second }
    val cartTotal = cartItems.sumOf { (p, qty) -> p.priceAmount * qty }

    val filteredProducts = remember(uiState.shopProducts, searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase()
        uiState.shopProducts.filter { p ->
            val matchesCat = selectedCategory == ShopCategory.ALL || p.category == selectedCategory.label
            val matchesQuery = q.isEmpty() ||
                p.name.lowercase().contains(q) ||
                p.description.lowercase().contains(q) ||
                p.category.lowercase().contains(q)
            matchesCat && matchesQuery
        }
    }

    fun launchWhatsAppForOrder(order: ShopOrder) {
        val text = NeoLifeShopWebExporter.buildOrderText(uiState.shopProfile, order)
        val waUrl = NeoLifeShopWebExporter.buildWhatsAppUrl(uiState.shopProfile.whatsappPhone, text)
        if (waUrl != null) {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, waUrl.toUri()))
            }.onFailure {
                localExportMessage = "Aucune application WhatsApp ou navigateur disponible."
            }
        } else {
            localExportMessage = "Ajoutez votre numéro WhatsApp dans Profil Distributeur."
        }
    }

    fun shareOrderText(order: ShopOrder) {
        val text = NeoLifeShopWebExporter.buildOrderText(uiState.shopProfile, order)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Commande NeoLife — ${order.customerName}")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching {
            context.startActivity(Intent.createChooser(shareIntent, "Partager la commande"))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Storefront Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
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
                                        MaterialTheme.colorScheme.tertiary,
                                    ),
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Storefront,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Boutique Santé • ${uiState.shopProfile.distributorName}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = buildString {
                                    append("Distributeur Indépendant NeoLife")
                                    if (uiState.shopProfile.distributorId.isNotBlank()) {
                                        append(" • ${uiState.shopProfile.distributorId}")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    IconButton(
                        onClick = { showCreateProduct = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("shop_add_product_icon"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Ajouter un complément",
                        )
                    }
                    IconButton(
                        onClick = { htmlExporterLauncher.launch("boutique-neolife.html") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("shop_export_html_icon"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = "Exporter la boutique web HTML",
                        )
                    }
                }

                // Tabs: Catalogue / Panier / Gestion & Web
                PrimaryTabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Catalogue (${uiState.shopProducts.size})") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("shop_tab_catalog"),
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Panier ($cartCount)") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("shop_tab_cart"),
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Gestion (${uiState.shopOrders.size})") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("shop_tab_manage"),
                    )
                }
            }
        }

        val bannerMessage = localExportMessage ?: uiState.shopStatusMessage
        if (bannerMessage != null) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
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
                            contentDescription = "Fermer le message",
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
                0 -> ShopCatalogTab(
                    profile = uiState.shopProfile,
                    products = filteredProducts,
                    cartQuantities = uiState.shopCartQuantities,
                    searchQuery = searchQuery,
                    selectedCategory = selectedCategory,
                    cartCount = cartCount,
                    cartTotal = cartTotal,
                    onSearchChange = { searchQuery = it },
                    onCategorySelect = { selectedCategory = it },
                    onAddToCart = onAddToCart,
                    onDecrementCart = onDecrementCart,
                    onEditProduct = { editingProduct = it },
                    onGoToCart = { selectedTab = 1 },
                    onOpenOfficialPortal = {
                        val url = uiState.shopProfile.officialPortalUrl.trim()
                        if (url.startsWith("https://") || url.startsWith("http://")) {
                            onOpenOfficialPortal(url, "Portail NeoLife International")
                        }
                    },
                )

                1 -> ShopCartTab(
                    profile = uiState.shopProfile,
                    cartItems = cartItems,
                    cartTotal = cartTotal,
                    onIncrement = onAddToCart,
                    onDecrement = onDecrementCart,
                    onClearCart = onClearCart,
                    onSubmitOrder = { name, phone, addr ->
                        val created = onSubmitOrder(name, phone, addr)
                        if (created != null) {
                            lastSubmittedOrder = created
                        }
                    },
                    onBrowseCatalog = { selectedTab = 0 },
                )

                else -> ShopManagementTab(
                    profile = uiState.shopProfile,
                    orders = uiState.shopOrders,
                    onEditProfile = { showProfileEditor = true },
                    onAddProduct = { showCreateProduct = true },
                    onRestoreDefaults = onRestoreDefaults,
                    onExportHtml = { htmlExporterLauncher.launch("boutique-neolife.html") },
                    onOpenOfficialPortal = {
                        val url = uiState.shopProfile.officialPortalUrl.trim()
                        if (url.startsWith("https://") || url.startsWith("http://")) {
                            onOpenOfficialPortal(url, "Portail NeoLife International")
                        }
                    },
                    onUpdateOrderStatus = onUpdateOrderStatus,
                    onDeleteOrder = onDeleteOrder,
                    onSendOrderWhatsApp = ::launchWhatsAppForOrder,
                    onShareOrder = ::shareOrderText,
                    onOpenWebsiteBuilder = onOpenWebsiteBuilder,
                )
            }
        }
    }

    if (showCreateProduct || editingProduct != null) {
        ShopProductEditorDialog(
            initialProduct = editingProduct,
            currency = uiState.shopProfile.currency,
            onDismiss = {
                showCreateProduct = false
                editingProduct = null
            },
            onSave = { id, name, category, desc, price, unit, stock, inStock ->
                onSaveProduct(id, name, category, desc, price, unit, stock, inStock)
                showCreateProduct = false
                editingProduct = null
            },
            onDelete = { id ->
                onDeleteProduct(id)
                editingProduct = null
            },
        )
    }

    if (showProfileEditor) {
        DistributorProfileDialog(
            profile = uiState.shopProfile,
            onDismiss = { showProfileEditor = false },
            onSave = { updated ->
                onSaveProfile(updated)
                showProfileEditor = false
            },
        )
    }

    lastSubmittedOrder?.let { submitted ->
        OrderSubmittedDialog(
            order = submitted,
            hasWhatsAppPhone = uiState.shopProfile.whatsappPhone.filter(Char::isDigit).length >= 6,
            onDismiss = { lastSubmittedOrder = null },
            onSendWhatsApp = { launchWhatsAppForOrder(submitted) },
            onShareOrder = { shareOrderText(submitted) },
        )
    }
}

@Composable
private fun ShopCatalogTab(
    profile: DistributorProfile,
    products: List<ShopSupplement>,
    cartQuantities: Map<String, Int>,
    searchQuery: String,
    selectedCategory: ShopCategory,
    cartCount: Int,
    cartTotal: Long,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (ShopCategory) -> Unit,
    onAddToCart: (String) -> Unit,
    onDecrementCart: (String) -> Unit,
    onEditProduct: (ShopSupplement) -> Unit,
    onGoToCart: () -> Unit,
    onOpenOfficialPortal: () -> Unit,
) {
    Column(
        modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Rechercher un complément NeoLife…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchChange("") },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Effacer")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shop_search_input"),
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ShopCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { onCategorySelect(cat) },
                            label = { Text(cat.label) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        )
                    }
                }
            }

            if (products.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "Aucun complément trouvé",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Modifiez votre recherche ou ajoutez un nouveau produit avec le bouton +.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(products, key = { it.id }) { product ->
                    val inCartQty = cartQuantities[product.id] ?: 0
                    SupplementProductCard(
                        product = product,
                        currency = profile.currency,
                        inCartQty = inCartQty,
                        onAdd = { onAddToCart(product.id) },
                        onDecrement = { onDecrementCart(product.id) },
                        onEdit = { onEditProduct(product) },
                    )
                }
            }

            item {
                ComplianceFooterCard(
                    tagline = profile.shopTagline,
                    hasPortalUrl = profile.officialPortalUrl.startsWith("http"),
                    onOpenOfficialPortal = onOpenOfficialPortal,
                )
            }
        }

        if (cartCount > 0) {
            Surface(
                tonalElevation = 6.dp,
                shadowElevation = 4.dp,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = "$cartCount article(s) dans le panier",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = formatShopPrice(cartTotal, profile.currency),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    Button(
                        onClick = onGoToCart,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("shop_view_cart_bar_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ShoppingCart,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Commander")
                    }
                }
            }
        }
    }
}

@Composable
private fun SupplementProductCard(
    product: ShopSupplement,
    currency: String,
    inCartQty: Int,
    onAdd: () -> Unit,
    onDecrement: () -> Unit,
    onEdit: () -> Unit,
) {
    val accent = Color(product.accentArgb)
    val available = product.inStock && product.stockCount > 0
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("shop_product_card_${product.id}"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accent.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = product.category,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (available) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.errorContainer
                        },
                    ) {
                        Text(
                            text = if (available) "Stock : ${product.stockCount}" else "Rupture",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (available) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onErrorContainer
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("shop_edit_${product.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Modifier ${product.name}",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Text(
                text = product.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            if (product.description.isNotBlank()) {
                Text(
                    text = product.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = formatShopPrice(product.priceAmount, currency),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = product.unitLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (inCartQty > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        IconButton(
                            onClick = onDecrement,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("shop_dec_${product.id}"),
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Diminuer quantité")
                        }
                        Text(
                            text = inCartQty.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        IconButton(
                            onClick = onAdd,
                            enabled = inCartQty < product.stockCount,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("shop_inc_${product.id}"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Augmenter quantité")
                        }
                    }
                } else {
                    Button(
                        onClick = onAdd,
                        enabled = available,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("shop_add_${product.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(if (available) "Panier" else "Indisponible")
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopCartTab(
    profile: DistributorProfile,
    cartItems: List<Pair<ShopSupplement, Int>>,
    cartTotal: Long,
    onIncrement: (String) -> Unit,
    onDecrement: (String) -> Unit,
    onClearCart: () -> Unit,
    onSubmitOrder: (customerName: String, customerPhone: String, deliveryAddress: String) -> Unit,
    onBrowseCatalog: () -> Unit,
) {
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var deliveryAddress by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (cartItems.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ShoppingCart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp),
                        )
                        Text(
                            text = "Votre panier est vide",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Sélectionnez vos compléments nutritionnels depuis le catalogue pour créer une commande.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = onBrowseCatalog,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Text("Parcourir le catalogue")
                        }
                    }
                }
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Articles sélectionnés",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    TextButton(
                        onClick = onClearCart,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text("Vider le panier")
                    }
                }
            }

            items(cartItems, key = { it.first.id }) { (product, qty) ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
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
                                text = product.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "${formatShopPrice(product.priceAmount, profile.currency)} × $qty = ${formatShopPrice(product.priceAmount * qty, profile.currency)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onDecrement(product.id) },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Retirer 1")
                            }
                            Text(qty.toString(), fontWeight = FontWeight.Bold)
                            IconButton(
                                onClick = { onIncrement(product.id) },
                                enabled = qty < product.stockCount,
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Ajouter 1")
                            }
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
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Total commande",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = formatShopPrice(cartTotal, profile.currency),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }

                        OutlinedTextField(
                            value = customerName,
                            onValueChange = { customerName = it },
                            label = { Text("Nom complet du client *") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shop_checkout_name_input"),
                        )
                        OutlinedTextField(
                            value = customerPhone,
                            onValueChange = { customerPhone = it },
                            label = { Text("Téléphone / WhatsApp client *") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shop_checkout_phone_input"),
                        )
                        OutlinedTextField(
                            value = deliveryAddress,
                            onValueChange = { deliveryAddress = it },
                            label = { Text("Adresse / Point de livraison") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shop_checkout_address_input"),
                        )

                        Button(
                            onClick = {
                                onSubmitOrder(customerName, customerPhone, deliveryAddress)
                                if (customerName.trim().isNotEmpty() && customerPhone.trim().isNotEmpty()) {
                                    customerName = ""
                                    customerPhone = ""
                                    deliveryAddress = ""
                                }
                            },
                            enabled = customerName.trim().isNotEmpty() && customerPhone.trim().isNotEmpty(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("shop_submit_order_button"),
                        ) {
                            Text("Enregistrer & Finaliser la commande")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopManagementTab(
    profile: DistributorProfile,
    orders: List<ShopOrder>,
    onEditProfile: () -> Unit,
    onAddProduct: () -> Unit,
    onRestoreDefaults: () -> Unit,
    onExportHtml: () -> Unit,
    onOpenOfficialPortal: () -> Unit,
    onUpdateOrderStatus: (orderId: String, nextStatus: String) -> Unit,
    onDeleteOrder: (orderId: String) -> Unit,
    onSendOrderWhatsApp: (ShopOrder) -> Unit,
    onShareOrder: (ShopOrder) -> Unit,
    onOpenWebsiteBuilder: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Boutique Web & Outils Distributeur
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Votre Boutique en Ligne & Profil",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${profile.distributorName} • Devise : ${profile.currency}" +
                            if (profile.whatsappPhone.isNotBlank()) " • WhatsApp : ${profile.whatsappPhone}" else " • WhatsApp non configuré",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onEditProfile,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("shop_edit_profile_button"),
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Profil")
                        }
                        OutlinedButton(
                            onClick = onAddProduct,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("shop_manage_add_product_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Produit")
                        }
                    }

                    Button(
                        onClick = onExportHtml,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("shop_export_web_button"),
                    ) {
                        Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Exporter ma boutique web (boutique-neolife.html)")
                    }

                    OutlinedButton(
                        onClick = onOpenWebsiteBuilder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("shop_open_website_builder_button"),
                    ) {
                        Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Personnaliser mon Site Web complet")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (profile.officialPortalUrl.startsWith("http")) {
                            OutlinedButton(
                                onClick = onOpenOfficialPortal,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Portail NeoLife")
                            }
                        }
                        OutlinedButton(
                            onClick = onRestoreDefaults,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("shop_restore_defaults_button"),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Catalogue base")
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Commandes enregistrées (${orders.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }

        if (orders.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(Icons.Rounded.Inventory2, contentDescription = null)
                        Text(
                            text = "Aucune commande client pour le moment. Ajoutez des produits au panier pour enregistrer votre première vente.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        } else {
            items(orders, key = { it.id }) { order ->
                val statusEnum = enumValues<ShopOrderStatus>()
                    .firstOrNull { it.code == order.status } ?: ShopOrderStatus.PENDING
                val nextStatus = when (statusEnum) {
                    ShopOrderStatus.PENDING -> ShopOrderStatus.CONFIRMED
                    ShopOrderStatus.CONFIRMED -> ShopOrderStatus.DELIVERED
                    ShopOrderStatus.DELIVERED -> ShopOrderStatus.PENDING
                }
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shop_order_card_${order.id}"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = order.customerName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "${order.customerPhone} • ${order.dateLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = when (statusEnum) {
                                    ShopOrderStatus.DELIVERED -> MaterialTheme.colorScheme.primaryContainer
                                    ShopOrderStatus.CONFIRMED -> MaterialTheme.colorScheme.secondaryContainer
                                    ShopOrderStatus.PENDING -> MaterialTheme.colorScheme.tertiaryContainer
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onUpdateOrderStatus(order.id, nextStatus.code) }
                                    .testTag("shop_order_status_${order.id}"),
                            ) {
                                Text(
                                    text = statusEnum.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }

                        Text(
                            text = order.itemsSummary,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        if (order.deliveryAddress.isNotBlank()) {
                            Text(
                                text = "Livraison : ${order.deliveryAddress}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = formatShopPrice(order.totalAmount, order.currency),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Row {
                                IconButton(
                                    onClick = { onSendOrderWhatsApp(order) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = "Envoyer via WhatsApp",
                                    )
                                }
                                IconButton(
                                    onClick = { onShareOrder(order) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = "Partager",
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteOrder(order.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Supprimer commande",
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ComplianceFooterCard(
    tagline: String,
    hasPortalUrl: Boolean,
    onOpenOfficialPortal: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "Mentions Distributeur Indépendant",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            if (tagline.isNotBlank()) {
                Text(
                    text = tagline,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Text(
                text = "Boutique gérée par un Distributeur Indépendant NeoLife International. Les compléments alimentaires ne sont pas des médicaments et ne remplacent pas un avis médical.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (hasPortalUrl) {
                TextButton(
                    onClick = onOpenOfficialPortal,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Text("Ouvrir le portail officiel NeoLife")
                    Spacer(modifier = Modifier.size(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}
