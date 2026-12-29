package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Vendor
import com.example.data.model.VendorType
import com.example.ui.components.EmptyStateView
import com.example.ui.components.VendorCard
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.EdaGreen

@Composable
fun PharmaciesScreen(
    vendors: List<Vendor> = emptyList(),
    favoriteIds: Set<String> = emptySet(),
    onToggleFavorite: (String) -> Unit = {},
    onBack: () -> Unit,
    onCopyPromo: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenVendor: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val pharmacies = remember(vendors) {
        vendors.filter { v ->
            v.categoryIds.any { it.equals("pharmacy", ignoreCase = true) || it.equals("dorixona", ignoreCase = true) }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = LocalAppStrings.current.back)
                }
                Text(
                    LocalAppStrings.current.pharmaciesTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(onClick = onOpenSearch)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Dorilar va vitaminlarni qidirish", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            if (pharmacies.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Rounded.LocalPharmacy,
                        title = "Hozircha dorixonalar yo'q",
                        subtitle = "Admin panelidan dorixona qo'shilgach, bu yerda ko'rinadi."
                    )
                }
            } else {
                item {
                    Text(
                        "Dorixonalar (${pharmacies.size})",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(pharmacies, key = { it.id }) { vendor ->
                    VendorCard(
                        vendor = vendor,
                        isFavorite = favoriteIds.contains(vendor.id),
                        onToggleFavorite = { onToggleFavorite(vendor.id) },
                        onClick = { onOpenVendor(vendor.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun AllStoresScreen(
    vendors: List<Vendor> = emptyList(),
    favoriteIds: Set<String> = emptySet(),
    onToggleFavorite: (String) -> Unit = {},
    onBack: () -> Unit,
    onOpenPharmacies: () -> Unit,
    onOpenVendor: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val stores = remember(vendors) {
        vendors.filter { v ->
            v.type == VendorType.STORE &&
                v.categoryIds.none { it.equals("pharmacy", ignoreCase = true) || it.equals("dorixona", ignoreCase = true) }
        }
    }
    val pharmacies = remember(vendors) {
        vendors.filter { v ->
            v.categoryIds.any { it.equals("pharmacy", ignoreCase = true) || it.equals("dorixona", ignoreCase = true) }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = LocalAppStrings.current.back)
                }
                Text(
                    LocalAppStrings.current.allStoresTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (stores.isEmpty() && pharmacies.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Rounded.Storefront,
                        title = "Hozircha do'konlar yo'q",
                        subtitle = "Admin panelidan do'kon yoki dorixona qo'shilgach, bu yerda ko'rinadi."
                    )
                }
            } else {
                if (stores.isNotEmpty()) {
                    item {
                        Text(
                            "Do'konlar (${stores.size})",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(stores, key = { it.id }) { vendor ->
                        VendorCard(
                            vendor = vendor,
                            isFavorite = favoriteIds.contains(vendor.id),
                            onToggleFavorite = { onToggleFavorite(vendor.id) },
                            onClick = { onOpenVendor(vendor.id) }
                        )
                    }
                }
                if (pharmacies.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Dorixonalar (${pharmacies.size})",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Hammasi",
                                color = EdaGreen,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onOpenPharmacies)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    items(pharmacies, key = { it.id }) { vendor ->
                        VendorCard(
                            vendor = vendor,
                            isFavorite = favoriteIds.contains(vendor.id),
                            onToggleFavorite = { onToggleFavorite(vendor.id) },
                            onClick = { onOpenVendor(vendor.id) }
                        )
                    }
                }
            }
        }
    }
}
