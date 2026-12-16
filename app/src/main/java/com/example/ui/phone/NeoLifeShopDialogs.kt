package com.example.ui.phone

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
internal fun ShopProductEditorDialog(
    initialProduct: ShopSupplement?,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (
        id: String?,
        name: String,
        category: String,
        description: String,
        priceAmount: Long,
        unitLabel: String,
        stockCount: Int,
        inStock: Boolean,
    ) -> Unit,
    onDelete: ((String) -> Unit)? = null,
) {
    val editableCategories = remember {
        ShopCategory.entries.filter { it != ShopCategory.ALL }.map { it.label }
    }
    var name by remember(initialProduct) { mutableStateOf(initialProduct?.name.orEmpty()) }
    var category by remember(initialProduct) {
        mutableStateOf(initialProduct?.category ?: editableCategories.first())
    }
    var priceText by remember(initialProduct) {
        mutableStateOf(initialProduct?.priceAmount?.toString() ?: "25000")
    }
    var unitLabel by remember(initialProduct) {
        mutableStateOf(initialProduct?.unitLabel ?: "90 comprimés")
    }
    var stockText by remember(initialProduct) {
        mutableStateOf(initialProduct?.stockCount?.toString() ?: "10")
    }
    var description by remember(initialProduct) {
        mutableStateOf(initialProduct?.description.orEmpty())
    }
    var inStock by remember(initialProduct) {
        mutableStateOf(initialProduct?.inStock ?: true)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialProduct == null) "Ajouter un complément" else "Modifier le produit",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nom du complément *") },
                    placeholder = { Text("Ex : Tre-en-en, Formula IV Plus") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shop_product_name_input"),
                )

                Text(
                    text = "Catégorie",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    editableCategories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { input -> priceText = input.filter(Char::isDigit).take(8) },
                        label = { Text("Prix ($currency)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("shop_product_price_input"),
                    )
                    OutlinedTextField(
                        value = stockText,
                        onValueChange = { input -> stockText = input.filter(Char::isDigit).take(5) },
                        label = { Text("Stock") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(0.75f)
                            .testTag("shop_product_stock_input"),
                    )
                }

                OutlinedTextField(
                    value = unitLabel,
                    onValueChange = { unitLabel = it },
                    label = { Text("Format / Contenance") },
                    placeholder = { Text("Ex : 90 gélules, 1 Litre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description bien-être") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Afficher comme disponible",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Switch(
                        checked = inStock,
                        onCheckedChange = { inStock = it },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    )
                }

                if (initialProduct != null && onDelete != null) {
                    OutlinedButton(
                        onClick = { onDelete(initialProduct.id) },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("shop_product_delete_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Supprimer ce produit")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = priceText.toLongOrNull() ?: 0L
                    val stock = stockText.toIntOrNull() ?: 0
                    onSave(
                        initialProduct?.id,
                        name,
                        category,
                        description,
                        price,
                        unitLabel,
                        stock,
                        inStock,
                    )
                },
                enabled = name.trim().isNotEmpty(),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("shop_product_save_button"),
            ) {
                Text("Enregistrer")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Text("Annuler")
            }
        },
    )
}

@Composable
internal fun DistributorProfileDialog(
    profile: DistributorProfile,
    onDismiss: () -> Unit,
    onSave: (DistributorProfile) -> Unit,
) {
    var distributorName by remember(profile) { mutableStateOf(profile.distributorName) }
    var distributorId by remember(profile) { mutableStateOf(profile.distributorId) }
    var whatsappPhone by remember(profile) { mutableStateOf(profile.whatsappPhone) }
    var currency by remember(profile) { mutableStateOf(profile.currency) }
    var tagline by remember(profile) { mutableStateOf(profile.shopTagline) }
    var portalUrl by remember(profile) { mutableStateOf(profile.officialPortalUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Profil Distributeur Indépendant") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = distributorName,
                    onValueChange = { distributorName = it },
                    label = { Text("Votre nom / enseigne *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shop_profile_name_input"),
                )
                OutlinedTextField(
                    value = distributorId,
                    onValueChange = { distributorId = it },
                    label = { Text("ID Distributeur NeoLife (optionnel)") },
                    placeholder = { Text("Ex : NL-CI-88412") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = whatsappPhone,
                    onValueChange = { whatsappPhone = it },
                    label = { Text("WhatsApp avec indicatif") },
                    placeholder = { Text("Ex : +2250700000000") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shop_profile_whatsapp_input"),
                )
                Text(
                    text = "Devise affichée",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ShopCurrency.entries.forEach { item ->
                        FilterChip(
                            selected = currency == item.code,
                            onClick = { currency = item.code },
                            label = { Text(item.code) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        )
                    }
                }
                OutlinedTextField(
                    value = tagline,
                    onValueChange = { tagline = it },
                    label = { Text("Slogan de votre boutique") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = portalUrl,
                    onValueChange = { portalUrl = it },
                    label = { Text("Lien boutique officielle NeoLife") },
                    placeholder = { Text("https://shopneolife.com") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        DistributorProfile(
                            distributorName = distributorName,
                            distributorId = distributorId,
                            whatsappPhone = whatsappPhone,
                            currency = currency,
                            shopTagline = tagline,
                            officialPortalUrl = portalUrl,
                        ),
                    )
                },
                enabled = distributorName.trim().isNotEmpty(),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("shop_profile_save_button"),
            ) {
                Text("Enregistrer")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Text("Annuler")
            }
        },
    )
}

@Composable
internal fun OrderSubmittedDialog(
    order: ShopOrder,
    hasWhatsAppPhone: Boolean,
    onDismiss: () -> Unit,
    onSendWhatsApp: () -> Unit,
    onShareOrder: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp),
            )
        },
        title = {
            Text(
                text = "Commande enregistrée",
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Client : ${order.customerName} (${order.customerPhone})",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = order.itemsSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Total : ${formatShopPrice(order.totalAmount, order.currency)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(4.dp))
                if (hasWhatsAppPhone) {
                    Button(
                        onClick = onSendWhatsApp,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("shop_order_whatsapp_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Envoyer sur WhatsApp")
                    }
                }
                OutlinedButton(
                    onClick = onShareOrder,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("shop_order_share_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Partager le récapitulatif")
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Text("Fermer")
            }
        },
    )
}
