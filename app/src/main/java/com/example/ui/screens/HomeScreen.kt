package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CatalogData
import com.example.data.model.FilterTag
import com.example.data.model.OrderRecord
import com.example.ui.DeliveryUiState
import com.example.ui.components.AsyncDrawableImage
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
fun HomeScreen(
    state: DeliveryUiState,
    onAddressClick: () -> Unit,
    onSearchBarClick: () -> Unit,
    onProfileClick: () -> Unit,
    onCouponsClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onCategoryClick: (String) -> Unit,
    onFilterToggle: (FilterTag) -> Unit,
    onMinRatingApply: (Double?) -> Unit,
    onClearFilters: () -> Unit,
    onVendorClick: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onActiveOrderClick: (OrderRecord) -> Unit,
    onOpenMapPicker: () -> Unit = onAddressClick,
    onSwitchToPickup: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val showScrollTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex >= 2 }
    }
    var showRatingSheet by remember { mutableStateOf(false) }

    val filtered = state.filteredHomeVendors
    val activeOrder = state.activeOrder
    val latestNotif = state.broadcastNotifications.firstOrNull()
    val plusBrush = remember {
        Brush.horizontalGradient(
            listOf(Color(0xFF3E63F5), Color(0xFF8C45F7), Color(0xFFD645D8))
        )
    }
    val heroBrush = remember {
        Brush.horizontalGradient(
            listOf(Color(0xFF040A18), Color(0xFF091B3A), Color(0xFF050D22))
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White),
            contentPadding = PaddingValues(bottom = if (state.cartCount > 0) 110.dp else 28.dp)
        ) {
            // 1. Top Bar matching Screenshot 1: Avatar | Pin Toshkent > | Plus pill
            item(key = "header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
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
                                    .background(if (state.isSignedIn) EdaYellow else Color(0xFFEEEEF1))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = strings.profile,
                                    tint = if (state.isSignedIn) EdaInk else Color(0xFFB5B5BD),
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
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = EdaInk,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (state.hasAutoDetectedAddress || state.selectedAddressId.isNotBlank()) state.selectedAddress.label else strings.selectAddress,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = EdaInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = EdaInk,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Plus Pill matching Screenshot 1
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Transparent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(plusBrush)
                                .clickable(onClick = onCouponsClick)
                                .testTag("home_plus_badge")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                ) {
                                    Text(
                                        text = "+",
                                        color = Color(0xFF8C45F7),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp
                                    )
                                }
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Plus",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Rounded "Qidiruv" pill matching Screenshot 1
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .clickable(onClick = onSearchBarClick)
                            .testTag("home_search_bar"),
                        shape = RoundedCornerShape(26.dp),
                        color = Color(0xFFF3F3F5)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = strings.search,
                                tint = EdaInk,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.search,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium,
                                color = EdaInk
                            )
                        }
                    }
                }
            }

            // Live admin broadcast notification strip (when present)
            if (latestNotif != null && state.notificationsEnabled) {
                item(key = "broadcast_notif") {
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

            // 2. Dark Navy "30 daqiqada" Hero Banner matching Screenshot 1 (NO Do'konlar!)
            item(key = "fast_hero") {
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .background(heroBrush)
                        .clickable { onFilterToggle(FilterTag.TOP) }
                        .padding(horizontal = 18.dp, vertical = 18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1.15f)) {
                            Text(
                                text = strings.hero30Title,
                                fontSize = 27.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = strings.hero30Subtitle,
                                fontSize = 14.sp,
                                lineHeight = 19.sp,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        YellowScooterArt(modifier = Modifier.size(width = 132.dp, height = 108.dp))
                    }
                }
            }

            // Active Order Banner if running
            if (activeOrder != null) {
                item(key = "active_order_banner") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onActiveOrderClick(activeOrder) }
                            .testTag("active_order_banner"),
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
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(EdaYellow)
                            ) {
                                Icon(Icons.Rounded.DeliveryDining, contentDescription = null, tint = EdaInk)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeOrder.stage.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${activeOrder.vendorName} • ${activeOrder.stage.etaMinutes} daq",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.78f),
                                    maxLines = 1
                                )
                            }
                            Surface(shape = RoundedCornerShape(50), color = EdaYellow) {
                                Text(
                                    text = strings.track,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EdaInk,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 3. Bold Restaurants Header
            item(key = "restoranlar_title") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                        .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 10.dp)
                ) {
                    Text(
                        text = if (state.activeFilterCount > 0) "${strings.restaurants} (${filtered.size})" else strings.restaurants,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = EdaInk
                    )
                }
            }

            // 4. Horizontal Food Categories Row (Burgerlar, Tovuq, Pitsa, Palov, Lavash...) matching Screenshot 1
            item(key = "food_categories") {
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
                                .testTag("category_tile_${cat.id}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) EdaYellow else cat.bgColor)
                            ) {
                                if (cat.imageRes != null) {
                                    AsyncDrawableImage(
                                        resId = cat.imageRes,
                                        contentDescription = cat.name,
                                        modifier = Modifier
                                            .size(58.dp)
                                            .clip(CircleShape)
                                    )
                                } else {
                                    Icon(
                                        imageVector = cat.icon,
                                        contentDescription = cat.name,
                                        tint = if (selected) EdaInk else cat.iconTint,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = strings.categoryName(cat.id, cat.name),
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = EdaInk,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 5. Filter Chips matching Screenshot 1: Tune | Reyting ▾ | Aksiyalar | Ultima
            item(key = "filters") {
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFFF3F3F5),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { showRatingSheet = true }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = "Filtrlar",
                                    tint = EdaInk,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    item {
                        val hasRating = state.minRatingFilter != null
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (hasRating) EdaInk else Color(0xFFF3F3F5),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { showRatingSheet = true }
                                .testTag("rating_filter_chip")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = if (hasRating) EdaYellow else EdaInk,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (hasRating) "${state.minRatingFilter}+" else strings.rating,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (hasRating) Color.White else EdaInk
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = if (hasRating) Color.White else EdaInk,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    items(FilterTag.entries) { tag ->
                        val selected = state.activeFilters.contains(tag)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) EdaInk else Color(0xFFF3F3F5),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onFilterToggle(tag) }
                                .testTag("filter_chip_${tag.name.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp)
                            ) {
                                Text(
                                    text = strings.filterLabel(tag),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (selected) Color.White else EdaInk
                                )
                                if (selected) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // 6. Restaurant Feed
            if (!state.isSelectedAddressServiceable && state.orderMode != com.example.data.model.OrderMode.PICKUP) {
                item(key = "zone_unavailable") {
                    com.example.ui.components.ServiceUnavailableBannerCard(
                        currentAddressLabel = state.selectedAddress.label,
                        currentAddressStreet = state.selectedAddress.street,
                        onChangeAddressClick = onOpenMapPicker,
                        onSwitchToPickupClick = onSwitchToPickup
                    )
                }
            } else if (state.isFeedLoading) {
                item(key = "skeleton") { VendorListSkeleton() }
            } else if (filtered.isEmpty()) {
                item(key = "empty") {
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
        RatingFilterBottomSheet(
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
private fun YellowScooterArt(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val yellow = Color(0xFFFCE000)
        val yellowDark = Color(0xFFD9B800)
        val tire = Color(0xFF141821)
        val rim = Color(0xFF3E4554)

        // Speed glow
        drawRoundRect(
            color = yellow.copy(alpha = 0.2f),
            topLeft = Offset(w * 0.05f, h * 0.72f),
            size = Size(w * 0.9f, h * 0.14f),
            cornerRadius = CornerRadius(20f, 20f)
        )
        // Rear wheel
        drawCircle(tire, radius = h * 0.16f, center = Offset(w * 0.74f, h * 0.77f))
        drawCircle(rim, radius = h * 0.07f, center = Offset(w * 0.74f, h * 0.77f))
        // Front wheel
        drawCircle(tire, radius = h * 0.16f, center = Offset(w * 0.24f, h * 0.77f))
        drawCircle(rim, radius = h * 0.07f, center = Offset(w * 0.24f, h * 0.77f))
        // Deck
        drawRoundRect(
            color = yellow,
            topLeft = Offset(w * 0.26f, h * 0.65f),
            size = Size(w * 0.48f, h * 0.13f),
            cornerRadius = CornerRadius(14f, 14f)
        )
        // Front steering column
        drawLine(
            color = yellow,
            start = Offset(w * 0.26f, h * 0.70f),
            end = Offset(w * 0.34f, h * 0.24f),
            strokeWidth = 14f,
            cap = StrokeCap.Round
        )
        // Handlebar
        drawLine(
            color = tire,
            start = Offset(w * 0.29f, h * 0.22f),
            end = Offset(w * 0.43f, h * 0.25f),
            strokeWidth = 10f,
            cap = StrokeCap.Round
        )
        // Seat post
        drawRoundRect(
            color = yellowDark,
            topLeft = Offset(w * 0.50f, h * 0.49f),
            size = Size(w * 0.12f, h * 0.22f),
            cornerRadius = CornerRadius(12f, 12f)
        )
        drawRoundRect(
            color = tire,
            topLeft = Offset(w * 0.44f, h * 0.44f),
            size = Size(w * 0.20f, h * 0.07f),
            cornerRadius = CornerRadius(10f, 10f)
        )
        // Rear delivery box (Borrason yellow bag!)
        drawRoundRect(
            color = yellow,
            topLeft = Offset(w * 0.64f, h * 0.26f),
            size = Size(w * 0.28f, h * 0.34f),
            cornerRadius = CornerRadius(16f, 16f)
        )
        // Front basket
        drawRoundRect(
            color = Color(0xFF2B3242),
            topLeft = Offset(w * 0.10f, h * 0.38f),
            size = Size(w * 0.18f, h * 0.18f),
            cornerRadius = CornerRadius(10f, 10f)
        )
        // Headlight glow
        drawCircle(Color(0xFFFFF59D), radius = 9f, center = Offset(w * 0.29f, h * 0.36f))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RatingFilterBottomSheet(
    selectedMin: Double?,
    onDismiss: () -> Unit,
    onApply: (Double?) -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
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
                color = EdaInk
            )
            Spacer(modifier = Modifier.height(14.dp))
            listOf(null to strings.ratingAll, 4.5 to strings.rating45, 4.7 to strings.rating47, 4.9 to strings.rating49).forEach { (value, label) ->
                val isSelected = selectedMin == value
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) EdaYellow else Color(0xFFF3F3F5),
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
                        Text(label, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium, color = EdaInk)
                        if (isSelected) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = EdaInk, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
