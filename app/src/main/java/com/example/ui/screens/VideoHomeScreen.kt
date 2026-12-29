package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CatalogData
import com.example.data.model.BannerPromo
import com.example.data.model.FilterTag
import com.example.data.model.OrderMode
import com.example.data.model.OrderRecord
import com.example.ui.DeliveryUiState
import com.example.ui.components.AsyncDrawableImage
import com.example.ui.components.BrandedStoreTileCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ScrollToTopFab
import com.example.ui.components.VendorCard
import com.example.ui.components.VendorListSkeleton
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.EdaGreen
import com.example.ui.theme.EdaInk
import com.example.ui.theme.EdaYellow
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoHomeScreen(
    state: DeliveryUiState,
    onAddressClick: () -> Unit,
    onSearchBarClick: () -> Unit,
    onProfileClick: () -> Unit,
    onAdminClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onPickupModeClick: () -> Unit,
    onOpenPharmacies: () -> Unit,
    onOpenAllStores: () -> Unit,
    onCopyPromo: (String) -> Unit,
    onCategoryClick: (String) -> Unit,
    onFilterToggle: (FilterTag) -> Unit,
    onMinRatingApply: (Double?) -> Unit,
    onClearFilters: () -> Unit,
    onVendorClick: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onActiveOrderClick: (OrderRecord) -> Unit,
    onOpenMapPicker: () -> Unit = onAddressClick,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val showScrollTop by remember { derivedStateOf { listState.firstVisibleItemIndex >= 2 } }
    var showRatingSheet by remember { mutableStateOf(false) }

    val filtered = state.filteredHomeVendors
    val activeOrder = state.activeOrder
    val latestNotif = state.broadcastNotifications.firstOrNull()
    val activePromos = remember(state.promoCodes) { state.promoCodes.filter { it.active } }
    val storeVendors = remember(state.vendors) { state.vendors.filter { it.type == com.example.data.model.VendorType.STORE } }
    val banners = remember(activePromos) {
        activePromos.mapIndexed { idx, p ->
            BannerPromo(
                id = p.id.ifBlank { p.code },
                badgeText = p.code,
                title = p.title,
                subtitle = p.description.ifBlank { "Minimal buyurtma: ${p.minOrder} so'm" },
                promoCode = p.code,
                bgColor = if (idx % 2 == 0) EdaYellow else Color(0xFF14A44D),
                badgeColor = if (idx % 2 == 0) EdaInk else Color.White,
                badgeTextColor = if (idx % 2 == 0) EdaYellow else Color(0xFF14A44D),
                titleColor = if (idx % 2 == 0) EdaInk else Color.White,
                subtitleColor = if (idx % 2 == 0) EdaInk.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.9f),
                targetVendorId = ""
            )
        }
    }
    val pagerState = rememberPagerState(pageCount = { banners.size.coerceAtLeast(1) })

    val greenBannerBrush = remember {
        Brush.horizontalGradient(listOf(Color(0xFF14A44D), Color(0xFF22C55E)))
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(bottom = if (state.cartCount > 0) 110.dp else 28.dp)
        ) {
            // 1. Video Top Bar: Profile | @ Uy > | Notifications (+ Admin if admin)
            item(key = "v_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = onProfileClick,
                            modifier = Modifier.testTag("home_profile_btn")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(EdaYellow)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = "Profil",
                                    tint = EdaInk,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onAddressClick)
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("address_selector_button")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(EdaYellow)
                            ) {
                                Text("@", color = EdaInk, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (state.hasAutoDetectedAddress || state.selectedAddressId.isNotBlank()) state.selectedAddress.label else strings.selectAddress,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (state.isAdmin) {
                                IconButton(onClick = onAdminClick) {
                                    Icon(
                                        imageVector = Icons.Rounded.AdminPanelSettings,
                                        contentDescription = "Admin panel",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            IconButton(
                                onClick = onNotificationsClick,
                                modifier = Modifier.testTag("home_notifications_btn")
                            ) {
                                Box {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = "Bildirishnomalar",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (state.broadcastNotifications.isNotEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFFE53935))
                                                .align(Alignment.TopEnd)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // BUYURTMA · BORISH Toggle (ЗАКАЗАТЬ · СХОДИТЬ)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.modeOrder,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                            color = if (state.orderMode == OrderMode.ORDER) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onClearFilters() }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                        Text(
                            text = "·",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = strings.modePickup,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                            color = if (state.orderMode == OrderMode.PICKUP) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onPickupModeClick)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Search Pill
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(25.dp))
                            .clickable(onClick = onSearchBarClick)
                            .testTag("home_search_bar"),
                        shape = RoundedCornerShape(25.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = strings.search,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.search,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Live admin broadcast strip if present
            if (latestNotif != null && state.notificationsEnabled) {
                item(key = "v_notif_strip") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFFFF8D6),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onNotificationsClick)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = Color(0xFFC26A00),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = latestNotif.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = EdaInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = latestNotif.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF4A4A55),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Active Order Tracker Banner
            if (activeOrder != null) {
                item(key = "v_active_order") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onActiveOrderClick(activeOrder) },
                        shape = RoundedCornerShape(18.dp),
                        color = EdaInk
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(EdaYellow)
                            ) {
                                Icon(Icons.Rounded.DeliveryDining, contentDescription = null, tint = EdaInk)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(activeOrder.stage.title, color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                Text("${activeOrder.vendorName} • ${activeOrder.stage.etaMinutes} daq", color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.bodySmall)
                            }
                            Surface(shape = RoundedCornerShape(50), color = EdaYellow) {
                                Text(strings.track, color = EdaInk, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                            }
                        }
                    }
                }
            }

            // 2. Service Grid
            item(key = "v_services") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LargeServiceCard(
                            title = strings.restaurants,
                            icon = Icons.Rounded.Restaurant,
                            iconTint = Color(0xFFC2410C),
                            bgColor = Color(0xFFFFF7ED),
                            onClick = { onClearFilters() },
                            modifier = Modifier.weight(1f)
                        )
                        LargeServiceCard(
                            title = strings.products,
                            icon = Icons.Rounded.Storefront,
                            iconTint = Color(0xFF15803D),
                            bgColor = Color(0xFFF0FDF4),
                            onClick = onOpenAllStores,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SmallServiceTile(
                            title = strings.pharmacy,
                            icon = Icons.Rounded.LocalPharmacy,
                            bgColor = Color(0xFFE0F7F4),
                            iconTint = Color(0xFF0D9488),
                            onClick = onOpenPharmacies,
                            modifier = Modifier.weight(1f)
                        )
                        SmallServiceTile(
                            title = strings.flowers,
                            icon = Icons.Rounded.LocalFlorist,
                            bgColor = Color(0xFFECFCCB),
                            iconTint = Color(0xFF4D7C0F),
                            badge = "%",
                            onClick = onOpenAllStores,
                            modifier = Modifier.weight(1f)
                        )
                        SmallServiceTile(
                            title = strings.beauty,
                            icon = Icons.Rounded.Spa,
                            bgColor = Color(0xFFFEF3C7),
                            iconTint = Color(0xFFB45309),
                            onClick = onOpenPharmacies,
                            modifier = Modifier.weight(1f)
                        )
                        SmallServiceTile(
                            title = strings.hypermarket,
                            icon = Icons.Rounded.ShoppingBasket,
                            bgColor = Color(0xFFE0F2FE),
                            iconTint = Color(0xFF0369A1),
                            onClick = onOpenAllStores,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 3. Swipeable Promo Carousel (only real active Firebase promos)
            if (banners.isNotEmpty()) {
                item(key = "v_carousel") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            pageSpacing = 10.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) { page ->
                            val banner = banners[page]
                            HeroCarouselBannerCard(
                                banner = banner,
                                onCopy = { onCopyPromo(banner.promoCode) },
                                onOpen = {
                                    if (banner.targetVendorId.isNotBlank()) onVendorClick(banner.targetVendorId)
                                    else onCopyPromo(banner.promoCode)
                                }
                            )
                        }
                        if (banners.size > 1) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                repeat(banners.size) { idx ->
                                    val active = pagerState.currentPage == idx
                                    Box(
                                        modifier = Modifier
                                            .width(if (active) 16.dp else 6.dp)
                                            .height(6.dp)
                                            .clip(CircleShape)
                                            .background(if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. "Do'konlar" Section (only real Firebase store vendors)
            if (storeVendors.isNotEmpty()) {
                item(key = "v_stores") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 18.dp, start = 16.dp, end = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = strings.stores,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(onClick = onOpenAllStores)
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = strings.all,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        storeVendors.take(4).forEach { store ->
                            VendorCard(
                                vendor = store,
                                isFavorite = state.favoriteIds.contains(store.id),
                                onToggleFavorite = { onToggleFavorite(store.id) },
                                onClick = { onVendorClick(store.id) },
                                modifier = Modifier.padding(vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // 5. Green Promo Strip (only real active Firebase promo)
            val stripPromo = activePromos.firstOrNull()
            if (stripPromo != null) {
                item(key = "v_green_rest_banner") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(greenBannerBrush)
                            .clickable { onCopyPromo(stripPromo.code) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stripPromo.title,
                                    fontSize = 20.sp,
                                    lineHeight = 24.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stripPromo.description.ifBlank { "Promokod: ${stripPromo.code}" },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.22f))
                            ) {
                                Text("%", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                            }
                        }
                    }
                }
            }

            // 6. Food Categories Row matching video
            item(key = "v_food_cats") {
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(CatalogData.categories, key = { it.id }) { cat ->
                        val selected = state.selectedCategoryId == cat.id
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(72.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onCategoryClick(cat.id) }
                                .padding(vertical = 4.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) EdaYellow else cat.bgColor)
                            ) {
                                if (cat.imageRes != null) {
                                    AsyncDrawableImage(
                                        resId = cat.imageRes,
                                        contentDescription = cat.name,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                    )
                                } else {
                                    Icon(
                                        imageVector = cat.icon,
                                        contentDescription = cat.name,
                                        tint = if (selected) EdaInk else cat.iconTint,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = strings.categoryName(cat.id, cat.name),
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 7. Filter Chips Row matching video
            item(key = "v_filters") {
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { showRatingSheet = true }
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)) {
                                Icon(Icons.Rounded.Tune, contentDescription = "Filtr", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    item {
                        val hasRating = state.minRatingFilter != null
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (hasRating) EdaInk else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { showRatingSheet = true }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = if (hasRating) EdaYellow else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (hasRating) "${state.minRatingFilter}+" else strings.rating,
                                    color = if (hasRating) Color.White else MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = if (hasRating) Color.White else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    items(FilterTag.entries) { tag ->
                        val selected = state.activeFilters.contains(tag)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) EdaInk else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onFilterToggle(tag) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = strings.filterLabel(tag),
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.labelLarge
                                )
                                if (selected) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(Icons.Rounded.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            }

            // 8. Restaurants Section Header + Active Filter Count Bar
            item(key = "v_rest_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (state.activeFilterCount > 0) "${filtered.size} ${strings.activeOrderFound}" else strings.restaurants,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (state.activeFilterCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onClearFilters)
                        ) {
                            Text(
                                text = strings.clear,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            // 9. Restaurant Feed
            if (!state.isSelectedAddressServiceable && state.orderMode != com.example.data.model.OrderMode.PICKUP) {
                item(key = "v_zone_unavailable") {
                    com.example.ui.components.ServiceUnavailableBannerCard(
                        currentAddressLabel = state.selectedAddress.label,
                        currentAddressStreet = state.selectedAddress.street,
                        onChangeAddressClick = onOpenMapPicker,
                        onSwitchToPickupClick = onPickupModeClick
                    )
                }
            } else if (state.isFeedLoading) {
                item(key = "v_skeleton") { VendorListSkeleton() }
            } else if (filtered.isEmpty()) {
                item(key = "v_empty") {
                    if (state.activeFilterCount == 0 && state.vendors.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Rounded.Storefront,
                            title = "Hozircha restoranlar yo'q",
                            subtitle = "Admin panelidan restoran qo'shilgach, bu yerda ko'rinadi."
                        )
                    } else {
                        EmptyStateView(
                            icon = Icons.Rounded.SearchOff,
                            title = strings.noRestaurantsFound,
                            subtitle = strings.noRestaurantsHint,
                            actionLabel = strings.clearFilters,
                            onAction = onClearFilters
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { vendor ->
                    VendorCard(
                        vendor = vendor,
                        isFavorite = state.favoriteIds.contains(vendor.id),
                        onToggleFavorite = { onToggleFavorite(vendor.id) },
                        onClick = { onVendorClick(vendor.id) },
                        modifier = Modifier
                            .animateItem()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }

        ScrollToTopFab(
            visible = showScrollTop,
            onClick = { scope.launch { listState.animateScrollToItem(0) } },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = if (state.cartCount > 0) 94.dp else 18.dp)
        )
    }

    if (showRatingSheet) {
        VideoRatingSheet(
            selectedMin = state.minRatingFilter,
            onDismiss = { showRatingSheet = false },
            onApply = { rating ->
                onMinRatingApply(rating)
                showRatingSheet = false
            }
        )
    }
}

@Composable
private fun LargeServiceCard(
    title: String,
    icon: ImageVector,
    iconTint: Color,
    bgColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = bgColor,
        modifier = modifier
            .height(92.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconTint.copy(alpha = 0.14f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = EdaInk,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SmallServiceTile(
    title: String,
    icon: ImageVector,
    bgColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(bgColor)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(30.dp)
            )
            if (badge != null) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFE53935),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(18.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(badge, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = title,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HeroCarouselBannerCard(
    banner: BannerPromo,
    onCopy: () -> Unit,
    onOpen: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = banner.bgColor,
        modifier = Modifier
            .fillMaxWidth()
            .height(128.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onOpen)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(shape = RoundedCornerShape(12.dp), color = banner.badgeColor) {
                    Text(
                        text = banner.badgeText,
                        color = banner.badgeTextColor,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${banner.title} • ${banner.subtitle}",
                    color = banner.subtitleColor,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = EdaInk,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onCopy)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = banner.promoCode,
                        color = EdaYellow,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = LocalAppStrings.current.copy,
                        color = Color.White,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VideoRatingSheet(
    selectedMin: Double?,
    onDismiss: () -> Unit,
    onApply: (Double?) -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = strings.sortByRating,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(14.dp))
            listOf(
                null to strings.ratingAll,
                4.5 to strings.rating45,
                4.7 to strings.rating47,
                4.9 to strings.rating49
            ).forEach { (value, label) ->
                val isSelected = selectedMin == value
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) EdaYellow else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onApply(value) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(label, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium, color = if (isSelected) EdaInk else MaterialTheme.colorScheme.onSurface)
                        if (isSelected) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = EdaInk, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
