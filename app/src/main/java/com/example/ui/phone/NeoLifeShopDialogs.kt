package com.example.ui.phone

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
        desc: String,
        price: Long,
        unit: String,
        stock: Int,
        inStock: Boolean,
    ) -> Unit,
    onDelete: (String) -> Unit,
) {
    val categories = remember { ShopCategory.entries.filter { it != ShopCategory.ALL }.map { it.label } }
    var name by remember(initialProduct) { mutableStateOf(initialProduct?.name ?: "") }
    var category by remember(initialProduct) {
        mutableStateOf(initialProduct?.category?.takeIf { it in categories } ?: categories.first())
    }
    var description by remember(initialProduct) { mutableStateOf(initialProduct?.description ?: "") }
    var priceText by remember(initialProduct) { mutableStateOf(initialProduct?.priceAmount?.toString() ?: "") }
    var unitLabel by remember(initialProduct) { mutableStateOf(initialProduct?.unitLabel ?: "90 gélules") }
    var stockText by remember(initialProduct) { mutableStateOf((initialProduct?.stockCount ?: 10).toString()) }
    var inStock by remember(initialProduct) { mutableStateOf(initialProduct?.inStock ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (initialProduct == null) "Nouveau produit NeoLife" else "Modifier ${initialProduct.name}")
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
                    label = { Text("Nom du produit *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        )
                    }
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter(Char::isDigit) },
                    label = { Text("Prix ($currency) *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = unitLabel,
                    onValueChange = { unitLabel = it },
                    label = { Text("Format / Contenance") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = stockText,
                    onValueChange = { stockText = it.filter(Char::isDigit) },
                    label = { Text("Quantité en stock") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Disponible à la vente", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = inStock, onCheckedChange = { inStock = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = priceText.toLongOrNull() ?: 0L
                    val stock = stockText.toIntOrNull() ?: 0
                    onSave(initialProduct?.id, name, category, description, price, unitLabel, stock, inStock)
                },
                enabled = name.trim().isNotEmpty(),
                modifier = Modifier.testTag("shop_dialog_save_product"),
            ) {
                Text("Enregistrer")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (initialProduct != null) {
                    TextButton(onClick = { onDelete(initialProduct.id) }) {
                        Text("Supprimer", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Annuler")
                }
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
                    label = { Text("Nom du distributeur") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = distributorId,
                    onValueChange = { distributorId = it },
                    label = { Text("ID Distributeur NeoLife") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = whatsappPhone,
                    onValueChange = { whatsappPhone = it },
                    label = { Text("Téléphone WhatsApp (+225...)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ShopCurrency.entries.forEach { curr ->
                        FilterChip(
                            selected = currency == curr.code,
                            onClick = { currency = curr.code },
                            label = { Text(curr.code) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        )
                    }
                }
                OutlinedTextField(
                    value = tagline,
                    onValueChange = { tagline = it },
                    label = { Text("Slogan boutique") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = portalUrl,
                    onValueChange = { portalUrl = it },
                    label = { Text("Portail officiel") },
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
            ) {
                Text("Enregistrer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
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
        title = { Text("Commande enregistrée !") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${order.customerName} • ${formatShopPrice(order.totalAmount, order.currency)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = order.itemsSummary,
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.size(4.dp))
                if (hasWhatsAppPhone) {
                    Button(
                        onClick = onSendWhatsApp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Envoyer sur WhatsApp")
                    }
                }
                OutlinedButton(
                    onClick = onShareOrder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                ) {
                    Text("Partager le récapitulatif")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Fermer")
            }
        },
    )
}
