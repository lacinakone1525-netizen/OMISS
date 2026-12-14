package com.example.ui.phone

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

fun LazyListScope.reliableCloudProvidersSection(
    providers: List<CloudStorageProvider>,
    activeProviderIds: Set<String>,
    selectedCategory: CloudStorageCategory,
    onSelectCategory: (CloudStorageCategory) -> Unit,
    onToggleProvider: (String) -> Unit,
    onOpenInOmissi: (CloudStorageProvider) -> Unit,
) {
    val totalFreeGb = SamplePhoneData.reliableCloudProviders.sumOf { it.freeGb }
    val activatedProviders = SamplePhoneData.reliableCloudProviders.filter { it.id in activeProviderIds }
    val activatedGb = activatedProviders.sumOf { it.freeGb }

    item(key = "cloud_providers_header") {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF15192B),
            border = BorderStroke(1.dp, Color(0x4438BDF8)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
                .testTag("cloud_providers_summary_card"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF161D33), Color(0xFF10232E)),
                        ),
                    )
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(22.dp),
                        )
                        Column {
                            Text(
                                text = "Sites Cloud Fiables (+$totalFreeGb Go)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                            Text(
                                text = "${SamplePhoneData.reliableCloudProviders.size} services vérifiés • Sans pub invasive",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFBAE6FD),
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0x2A10B981),
                        border = BorderStroke(1.dp, Color(0x6610B981)),
                    ) {
                        Text(
                            text = "$activatedGb Go activés",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF6EE7B7),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }

                Text(
                    text = "Ouvrez chaque stockage fiable directement dans OMISSI pour sauvegarder vos fichiers hors du téléphone physique, et activez vos comptes actifs ci-dessous (${activatedProviders.size}/${SamplePhoneData.reliableCloudProviders.size}).",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.78f),
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(top = 2.dp),
                ) {
                    items(CloudStorageCategory.entries) { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { onSelectCategory(category) },
                            label = { Text(category.label) },
                        )
                    }
                }
            }
        }
    }

    items(providers, key = { "cloud_provider_${it.id}" }) { provider ->
        val context = LocalContext.current
        val isEnabled = provider.id in activeProviderIds

        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f),
            ),
            border = if (isEnabled) BorderStroke(1.dp, provider.accentColor.copy(alpha = 0.6f)) else null,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cloud_provider_card_${provider.id}"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = provider.accentColor.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, provider.accentColor.copy(alpha = 0.45f)),
                            modifier = Modifier.size(46.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${provider.freeGb}G",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                    ),
                                    color = provider.accentColor,
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = provider.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = provider.badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = provider.accentColor,
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (isEnabled) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = "Compte activé",
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Switch(
                            checked = isEnabled,
                            onCheckedChange = { onToggleProvider(provider.id) },
                            modifier = Modifier.testTag("cloud_provider_switch_${provider.id}"),
                        )
                    }
                }

                Text(
                    text = provider.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = { onOpenInOmissi(provider) },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = provider.accentColor.copy(alpha = 0.18f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("cloud_open_omissi_${provider.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.size(6.dp))
                        Text(
                            text = "Ouvrir dans OMISSI",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(provider.url)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            try {
                                context.startActivity(intent)
                            } catch (_: ActivityNotFoundException) {
                                Toast.makeText(context, "Aucun navigateur externe disponible", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("cloud_open_external_${provider.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInBrowser,
                            contentDescription = "Ouvrir ${provider.name} dans le navigateur",
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}
