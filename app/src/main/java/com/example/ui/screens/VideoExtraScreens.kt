package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CatalogData
import com.example.data.model.CouponOffer
import com.example.ui.DeliveryUiState
import com.example.ui.components.AsyncDrawableImage
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GreenCouponCard
import com.example.ui.components.VendorCard
import com.example.ui.components.VendorListSkeleton
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.EdaGreen
import com.example.ui.theme.EdaInk
import com.example.ui.theme.EdaYellow
import com.example.ui.theme.MapLand
import com.example.ui.theme.MapPark
import com.example.ui.theme.MapRoadMajor
import kotlinx.coroutines.delay

@Composable
fun PickupScreen(
    state: DeliveryUiState,
    onCopyPromo: (String) -> Unit,
    onVendorClick: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var loading by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(260L)
        loading = false
    }

    val pickupVendors = state.vendors.filter { it.hasPickup }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White),
        contentPadding = PaddingValues(bottom = if (state.cartCount > 0) 110.dp else 28.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(215.dp)
                    .background(Brush.verticalGradient(listOf(Color(0xFFDFD2B8), Color(0xFFCBB894))))
            ) {
                AsyncDrawableImage(
                    resId = R.drawable.img_gourmet_burger,
                    contentDescription = "Olib ketishda chegirma",
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.55f), Color.Black.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.65f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(horizontal = 18.dp, vertical = 22.dp)
                ) {
                    Text(
                        text = strings.pickupTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.pickupSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }

                val pickupPromo = state.promoCodes.firstOrNull { it.active }
                if (pickupPromo != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onCopyPromo(pickupPromo.code) }
                            .testTag("pickup_promo_bar")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(EdaGreen)
                                ) {
                                    Text("%", color = Color.White, fontWeight = FontWeight.ExtraBold)
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Promokod: ${pickupPromo.code}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = EdaInk
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Nusxa olish",
                                tint = EdaInk,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { pickupVendors.firstOrNull()?.let { onVendorClick(it.id) } }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(color = MapLand)
                    drawCircle(color = MapPark, radius = 90f, center = Offset(size.width * 0.15f, size.height * 0.4f))
                    drawLine(color = MapRoadMajor, start = Offset(0f, size.height * 0.6f), end = Offset(size.width, size.height * 0.35f), strokeWidth = 24f, cap = StrokeCap.Round)
                    drawLine(color = MapRoadMajor, start = Offset(size.width * 0.35f, 0f), end = Offset(size.width * 0.5f, size.height), strokeWidth = 20f, cap = StrokeCap.Round)
                    drawCircle(color = EdaInk, radius = 14f, center = Offset(size.width * 0.25f, size.height * 0.48f))
                    drawCircle(color = EdaYellow, radius = 9f, center = Offset(size.width * 0.25f, size.height * 0.48f))
                    drawCircle(color = EdaInk, radius = 14f, center = Offset(size.width * 0.78f, size.height * 0.35f))
                    drawCircle(color = EdaGreen, radius = 9f, center = Offset(size.width * 0.78f, size.height * 0.35f))
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = EdaInk,
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = "Xaritadagi restoranlar",
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "${pickupVendors.size} ta restoran topildi",
                style = MaterialTheme.typography.titleLarge,
                color = EdaInk,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
            )
        }

        if (loading) {
            item { VendorListSkeleton() }
        } else {
            items(pickupVendors, key = { it.id }) { vendor ->
                VendorCard(
                    vendor = vendor,
                    isFavorite = state.favoriteIds.contains(vendor.id),
                    onToggleFavorite = { onToggleFavorite(vendor.id) },
                    onClick = { onVendorClick(vendor.id) },
                    pickupMode = true,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
fun CouponsScreen(
    state: DeliveryUiState,
    onBack: () -> Unit,
    onApplyPromo: (String) -> Unit,
    onCopyPromo: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    var codeInput by remember { mutableStateOf("") }

    val coupons = remember(state.promoCodes) {
        state.promoCodes.filter { it.active }.mapIndexed { idx, p ->
            CouponOffer(
                id = p.id.ifBlank { p.code },
                discountTitle = p.title,
                conditionText = p.description.ifBlank { "Minimal buyurtma: ${p.minOrder} so'm" },
                code = p.code,
                bgStart = if (idx % 2 == 0) Color(0xFF62EB4C) else Color(0xFFFCE000),
                bgEnd = if (idx % 2 == 0) Color(0xFF22BE3A) else Color(0xFFFFB800),
                isDarkText = true
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF6F6F8))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF14A44D), Color(0xFF0C823B))))
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.align(Alignment.TopStart)
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back, tint = Color.White)
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f))
                ) {
                    Icon(Icons.Rounded.ConfirmationNumber, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = strings.couponsTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = { codeInput = it },
                        placeholder = { Text(strings.promoCodes) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedTextColor = EdaInk,
                            unfocusedTextColor = EdaInk,
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = EdaYellow,
                        modifier = Modifier
                            .height(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                if (codeInput.isNotBlank()) {
                                    onApplyPromo(codeInput)
                                    codeInput = ""
                                }
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                            Text(strings.apply, style = MaterialTheme.typography.labelLarge, color = EdaInk, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.appliedPromoCode != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = EdaYellow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LocalOffer, contentDescription = null, tint = EdaInk)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Faol promokod: ${state.appliedPromoCode}",
                                style = MaterialTheme.typography.titleSmall,
                                color = EdaInk,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Mavjud kuponlar",
                    style = MaterialTheme.typography.headlineSmall,
                    color = EdaInk
                )
            }

            if (coupons.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Rounded.ConfirmationNumber,
                        title = "Hozircha promokodlar yo'q",
                        subtitle = "Admin panelidan promokod qo'shilgach, bu yerda ko'rinadi."
                    )
                }
            } else {
                items(coupons.chunked(2)) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { coupon ->
                            GreenCouponCard(
                                coupon = coupon,
                                onCopy = onCopyPromo,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsScreen(
    state: DeliveryUiState,
    onBack: () -> Unit,
    onApplyPromo: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF6F6F8))
            .statusBarsPadding()
    ) {
        Surface(color = Color.White, shadowElevation = 1.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                }
                Text(strings.notificationsTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }

        if (state.broadcastNotifications.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.NotificationsNone,
                title = strings.notificationsTitle,
                subtitle = strings.couponsSubtitle,
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(state.broadcastNotifications, key = { it.id.ifBlank { it.title } }) { notif ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        shadowElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFFFF8D6))
                                ) {
                                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = Color(0xFFC26A00), modifier = Modifier.size(20.dp))
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(notif.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = EdaInk)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(notif.body, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF4A4A55))
                            val code = notif.promoCode
                            if (!code.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = EdaYellow,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onApplyPromo(code) }
                                ) {
                                    Text(
                                        text = "Promokodni qo'llash: $code",
                                        color = EdaInk,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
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
