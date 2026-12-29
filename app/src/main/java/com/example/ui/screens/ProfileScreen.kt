package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.DeliveryUiState
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LanguagePickerBottomSheet
import com.example.ui.components.VendorCard
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.EdaGreen
import com.example.ui.theme.EdaInk
import com.example.ui.theme.EdaRed
import com.example.ui.theme.EdaYellow

@Composable
fun ProfileScreen(
    state: DeliveryUiState,
    onBack: () -> Unit,
    onOpenAuth: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenOrders: () -> Unit,
    onOpenAddresses: () -> Unit,
    onShowPromoInfo: () -> Unit,
    onOpenNotifications: () -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onDetectLocationClick: () -> Unit,
    onCourierRoadmapClick: () -> Unit,
    onSignOut: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var showLanguageSheet by remember { mutableStateOf(false) }

    val bgColor = if (state.isSignedIn) MaterialTheme.colorScheme.background else Color(0xFFF6F6F8)
    val headerBg = if (state.isSignedIn) MaterialTheme.colorScheme.surface else Color.White
    val headerFg = if (state.isSignedIn) MaterialTheme.colorScheme.onSurface else EdaInk

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .statusBarsPadding()
    ) {
        // Header: Screenshot 2 when signed out, full themed header when signed in
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(headerBg)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = strings.back,
                    tint = headerFg
                )
            }
            Text(
                text = strings.profile,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = headerFg,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        if (!state.isSignedIn) {
            // Unauthenticated Profile View with Language & GPS options
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFF6F6F8))
            ) {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 20.dp)
                    ) {
                        Text(
                            text = strings.signInToAccount,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = EdaInk
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = strings.signInSubtitle,
                            fontSize = 16.sp,
                            lineHeight = 22.sp,
                            color = Color(0xFF4A4A55)
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = EdaYellow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(onClick = onOpenAuth)
                                .testTag("profile_login_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = strings.signIn,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = EdaInk
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        LanguageSelectorRow(
                            currentLanguage = state.appLanguage,
                            contentColor = EdaInk,
                            onClick = { showLanguageSheet = true }
                        )
                        HorizontalDivider(color = Color(0xFFEEEEF2), modifier = Modifier.padding(horizontal = 20.dp))
                        ProfileMenuRow(
                            icon = Icons.Rounded.MyLocation,
                            title = strings.autoDetectLocation,
                            contentColor = EdaInk,
                            onClick = onDetectLocationClick
                        )
                        HorizontalDivider(color = Color(0xFFEEEEF2), modifier = Modifier.padding(horizontal = 20.dp))
                        ProfileMenuRow(
                            icon = Icons.Outlined.ChatBubbleOutline,
                            title = strings.support,
                            contentColor = EdaInk,
                            onClick = { onShowMessage("${strings.support}: +998 71 200 00 00") }
                        )
                        ProfileMenuRow(
                            icon = Icons.Outlined.WorkOutline,
                            title = strings.workWithUs,
                            contentColor = EdaInk,
                            onClick = { onShowMessage("Боррасон • +998 71 200 00 00") }
                        )
                        ProfileMenuRow(
                            icon = Icons.Rounded.DeliveryDining,
                            title = strings.becomeCourier,
                            contentColor = EdaInk,
                            onClick = onCourierRoadmapClick
                        )
                        ProfileMenuRow(
                            icon = Icons.Outlined.Info,
                            title = strings.aboutService,
                            contentColor = EdaInk,
                            onClick = { onShowMessage("Боррасон v2.0") }
                        )
                    }
                }
            }
        } else {
            // Authenticated Profile View
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 1.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .background(EdaYellow)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = EdaInk,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.currentUserName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = state.currentUserPhone.ifBlank { state.currentUserEmail },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (state.isAdmin) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = EdaInk
                                    ) {
                                        Text(
                                            text = "ADMIN",
                                            color = EdaYellow,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Admin Panel shortcut card when user is Admin
                if (state.isAdmin) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = EdaInk,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .clickable(onClick = onOpenAdminPanel)
                                .testTag("open_admin_panel_btn")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(EdaYellow)
                                    ) {
                                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = EdaInk)
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(strings.adminPanel, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                        Text(strings.adminSubtitle, color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = EdaYellow)
                            }
                        }
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ProfileGridTile(
                            icon = Icons.Rounded.Favorite,
                            iconTint = EdaRed,
                            title = strings.favorites,
                            subtitle = "${state.favoriteIds.size} ${strings.itemsCountSuffix}",
                            onClick = onOpenFavorites,
                            modifier = Modifier.weight(1f)
                        )
                        ProfileGridTile(
                            icon = Icons.Rounded.LocationOn,
                            iconTint = EdaGreen,
                            title = strings.addresses,
                            subtitle = "${state.addresses.size} ${strings.savedCountSuffix}",
                            onClick = onOpenAddresses,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ProfileGridTile(
                            icon = Icons.Rounded.ReceiptLong,
                            iconTint = Color(0xFF2B6EF3),
                            title = strings.orders,
                            subtitle = "${state.orders.size} ${strings.itemsCountSuffix}",
                            onClick = onOpenOrders,
                            modifier = Modifier.weight(1f)
                        )
                        ProfileGridTile(
                            icon = Icons.Rounded.LocalOffer,
                            iconTint = Color(0xFFC26A00),
                            title = strings.promoCodes,
                            subtitle = "${state.promoCodes.size.coerceAtLeast(4)} ${strings.activeCountSuffix}",
                            onClick = onShowPromoInfo,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                            LanguageSelectorRow(
                                currentLanguage = state.appLanguage,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                onClick = { showLanguageSheet = true }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            ProfileMenuRow(
                                icon = Icons.Rounded.MyLocation,
                                title = strings.autoDetectLocation,
                                onClick = onDetectLocationClick
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            SettingsToggleRow(
                                icon = Icons.Rounded.DarkMode,
                                title = strings.darkMode,
                                subtitle = if (state.darkTheme) strings.enabled else strings.disabled,
                                checked = state.darkTheme,
                                onCheckedChange = onToggleDarkTheme
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            SettingsToggleRow(
                                icon = Icons.Rounded.Notifications,
                                title = strings.notifications,
                                subtitle = "${state.broadcastNotifications.size} ${strings.itemsCountSuffix}",
                                checked = state.notificationsEnabled,
                                onCheckedChange = onToggleNotifications
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            ProfileMenuRow(
                                icon = Icons.Rounded.Notifications,
                                title = strings.notificationsHistory,
                                onClick = onOpenNotifications
                            )
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = onSignOut)
                            .testTag("profile_sign_out_btn")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = EdaRed)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(strings.signOut, color = EdaRed, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }
                }
            }
        }
    }

    if (showLanguageSheet) {
        LanguagePickerBottomSheet(
            currentLanguage = state.appLanguage,
            onSelectLanguage = { lang ->
                showLanguageSheet = false
                onSelectLanguage(lang)
            },
            onDismiss = { showLanguageSheet = false }
        )
    }
}

@Composable
private fun LanguageSelectorRow(
    currentLanguage: AppLanguage,
    contentColor: Color,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .testTag("profile_language_selector_btn"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Language,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = strings.languageLabel,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor
                )
                Text(
                    text = "${currentLanguage.flagEmoji} ${currentLanguage.nativeName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = EdaYellow.copy(alpha = 0.4f)
        ) {
            Text(
                text = currentLanguage.code.uppercase(),
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = EdaInk,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    title: String,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = title,
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium,
            color = contentColor,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ProfileGridTile(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconTint.copy(alpha = 0.14f))
            ) {
                Icon(icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = EdaInk, checkedTrackColor = EdaYellow)
        )
    }
}

@Composable
fun FavoritesScreen(
    state: DeliveryUiState,
    onBack: () -> Unit,
    onVendorClick: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val favoriteVendors = state.vendors.filter { state.favoriteIds.contains(it.id) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF6F6F8))
    ) {
        Surface(color = Color.White, shadowElevation = 1.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                }
                Text(strings.favorites, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }

        if (favoriteVendors.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.FavoriteBorder,
                title = strings.noFavoritesTitle,
                subtitle = strings.noFavoritesSubtitle,
                actionLabel = strings.goHome,
                onAction = onBack,
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(favoriteVendors, key = { it.id }) { vendor ->
                    VendorCard(
                        vendor = vendor,
                        isFavorite = true,
                        onToggleFavorite = { onToggleFavorite(vendor.id) },
                        onClick = { onVendorClick(vendor.id) }
                    )
                }
            }
        }
    }
}
