package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.MenuItem
import com.example.data.model.OrderMode
import com.example.data.model.PaymentMethod
import com.example.data.model.Vendor
import com.example.ui.DeliveryUiState
import com.example.ui.components.AsyncDrawableImage
import com.example.ui.components.FriendlyEmptyBagIllustration
import com.example.ui.components.QuantityStepper
import com.example.ui.components.formatSum
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.EdaGreen
import com.example.ui.theme.EdaGreenSoft
import com.example.ui.theme.EdaInk
import com.example.ui.theme.EdaRed
import com.example.ui.theme.EdaYellow

@Composable
fun CartScreen(
    state: DeliveryUiState,
    onBack: () -> Unit,
    onClearCart: () -> Unit,
    onUpdateQuantity: (String, Int) -> Unit,
    onAddUpsell: (MenuItem) -> Unit,
    onToggleCutlery: (Boolean) -> Unit,
    onApplyPromo: (String) -> Unit,
    onRemovePromo: () -> Unit,
    onProceedToCheckout: () -> Unit,
    onBrowseHome: () -> Unit,
    onOpenMapPicker: () -> Unit = {},
    onOrderModeChange: (OrderMode) -> Unit = {},
    onOpenPickupMap: (Vendor) -> Unit = {},
    onSelectPayment: (PaymentMethod) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current

    var promoInput by remember { mutableStateOf("") }
    val vendor = state.cartVendor
    val upsellItems = remember(vendor, state.cartItems) {
        val inCartIds = state.cartItems.map { it.menuItemId }.toSet()
        vendor?.menu?.filterNot { inCartIds.contains(it.id) }?.take(4).orEmpty()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = strings.back
                            )
                        }
                        Column {
                            Text(
                                text = strings.cartTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (vendor != null) {
                                Text(
                                    text = vendor.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (state.cartItems.isNotEmpty()) {
                        IconButton(onClick = onClearCart) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = strings.clear,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (state.cartItems.isEmpty()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    FriendlyEmptyBagIllustration()
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = strings.cartEmptyTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = strings.cartEmptySubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = EdaYellow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = onBrowseHome)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Asosiy sahifaga qaytish",
                                style = MaterialTheme.typography.labelLarge,
                                color = EdaInk,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 14.dp,
                        bottom = 120.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Delivery vs Self-Pickup Toggle + Address Map Card / Full Pickup Info
                    item(key = "cart_fulfillment_mode") {
                        FulfillmentModeAndAddressCard(
                            state = state,
                            vendor = vendor,
                            onOrderModeChange = onOrderModeChange,
                            onOpenMapPicker = onOpenMapPicker,
                            onOpenPickupMap = onOpenPickupMap
                        )
                    }

                    // Free delivery progress bar (only in delivery mode)
                    if (vendor != null && state.orderMode == OrderMode.ORDER) {
                        item {
                            val remaining = (vendor.freeDeliveryFrom - state.cartSubtotal).coerceAtLeast(0)
                            val freeByPromo = state.promoCodes.any {
                                it.active && it.code.equals(state.appliedPromoCode, ignoreCase = true) && it.discountType == "FREE_DELIVERY"
                            }
                            val targetProgress = if (freeByPromo || vendor.deliveryFee == 0) {
                                1f
                            } else {
                                (state.cartSubtotal.toFloat() / vendor.freeDeliveryFrom.toFloat()).coerceIn(0f, 1f)
                            }
                            val animatedProgress by animateFloatAsState(targetProgress, label = "free_del")

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocalShipping,
                                            contentDescription = null,
                                            tint = if (targetProgress >= 1f) EdaGreen else EdaInk,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (targetProgress >= 1f) {
                                                "Ajoyib! Yetkazib berish bepul"
                                            } else {
                                                "Bepul yetkazishga yana ${formatSum(remaining)} qoldi"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (targetProgress >= 1f) EdaGreen else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    LinearProgressIndicator(
                                        progress = { animatedProgress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(50)),
                                        color = if (targetProgress >= 1f) EdaGreen else EdaYellow,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                        strokeCap = StrokeCap.Round
                                    )
                                }
                            }
                        }
                    }

                    // Cart Items list
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                state.cartItems.forEachIndexed { idx, item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AsyncDrawableImage(
                                            resId = item.imageRes,
                                            contentDescription = item.name,
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (item.selectedOptionsLabel.isNotBlank()) {
                                                Text(
                                                    text = item.selectedOptionsLabel,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = formatSum(item.lineTotal),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        QuantityStepper(
                                            quantity = item.quantity,
                                            onDecrement = { onUpdateQuantity(item.uniqueKey, -1) },
                                            onIncrement = { onUpdateQuantity(item.uniqueKey, 1) },
                                            compact = true
                                        )
                                    }
                                    if (idx < state.cartItems.lastIndex) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    }
                                }
                            }
                        }
                    }

                    // Upsell Rail
                    if (upsellItems.isNotEmpty()) {
                        item {
                            Text(
                                text = "Yana biror narsa qo'shasizmi?",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(upsellItems, key = { it.id }) { dish ->
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.width(138.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(8.dp)) {
                                            AsyncDrawableImage(
                                                resId = dish.imageRes,
                                                contentDescription = dish.name,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(82.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = dish.name,
                                                style = MaterialTheme.typography.labelMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = formatSum(dish.price),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .size(30.dp)
                                                        .clip(CircleShape)
                                                        .background(EdaYellow)
                                                        .clickable { onAddUpsell(dish) }
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Add,
                                                        contentDescription = "Qo'shish",
                                                        tint = EdaInk,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Cutlery row
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Restaurant,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Anjomlar (qoshiq, salfetka)",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = if (state.needCutlery) "Kerak" else "Kerak emas (eko)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = state.needCutlery,
                                    onCheckedChange = onToggleCutlery,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = EdaInk,
                                        checkedTrackColor = EdaYellow
                                    )
                                )
                            }
                        }
                    }

                    // Promo code card
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalOffer,
                                        contentDescription = null,
                                        tint = EdaGreen,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Promokod",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                if (state.appliedPromoCode != null) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = EdaGreenSoft,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "${state.appliedPromoCode} promokodi qo'llandi!",
                                                color = EdaGreen,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            IconButton(onClick = onRemovePromo) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "O'chirish",
                                                    tint = EdaGreen,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = promoInput,
                                            onValueChange = { promoInput = it },
                                            placeholder = { Text("Promokodni kiriting") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = EdaInk,
                                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("promo_input")
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = EdaInk,
                                            modifier = Modifier
                                                .height(54.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable { onApplyPromo(promoInput) }
                                                .testTag("apply_promo_btn")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 18.dp)
                                            ) {
                                                Text(
                                                    text = strings.apply,
                                                    color = Color.White,
                                                    style = MaterialTheme.typography.labelLarge
                                                )
                                            }
                                        }
                                    }
                                    if (state.promoError != null) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = state.promoError,
                                            color = EdaRed,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Payment Method Card (default: Buyurtmani olgandan keyin to'lov)
                    item(key = "cart_payment_method") {
                        PaymentMethodSelectorCard(
                            selectedPayment = state.selectedPayment,
                            onSelectPayment = onSelectPayment
                        )
                    }

                    // Price summary breakdown
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SummaryRow("Taomlar narxi", formatSum(state.cartSubtotal))
                                SummaryRow(
                                    label = "Yetkazish",
                                    value = if (state.deliveryFee == 0) "Bepul" else formatSum(state.deliveryFee),
                                    valueColor = if (state.deliveryFee == 0) EdaGreen else MaterialTheme.colorScheme.onSurface
                                )
                                SummaryRow("Xizmat haqi", formatSum(state.serviceFee))
                                if (state.promoDiscount > 0) {
                                    SummaryRow(
                                        label = "Chegirma (${state.appliedPromoCode})",
                                        value = formatSum(-state.promoDiscount),
                                        valueColor = EdaGreen
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Jami to'lov",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = formatSum(state.cartTotalNoTip),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sticky Bottom Checkout Button
        if (state.cartItems.isNotEmpty()) {
            val blockedByZone = state.orderMode == OrderMode.ORDER && !state.isSelectedAddressServiceable
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (blockedByZone) EdaInk else EdaYellow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                if (blockedByZone) onOpenMapPicker() else onProceedToCheckout()
                            }
                            .testTag("proceed_checkout_btn")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (blockedByZone) "Boshqa manzil tanlang" else strings.proceedCheckout,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (blockedByZone) Color.White else EdaInk
                            )
                            Text(
                                text = formatSum(state.cartTotalNoTip),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (blockedByZone) EdaYellow else EdaInk
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CheckoutScreen(
    state: DeliveryUiState,
    onBack: () -> Unit,
    onOpenAddresses: () -> Unit,
    onToggleLeaveAtDoor: (Boolean) -> Unit,
    onSelectTime: (String) -> Unit,
    onSelectPayment: (PaymentMethod) -> Unit,
    onSelectTip: (Int) -> Unit,
    onCommentChange: (String) -> Unit,
    onConfirmOrder: () -> Unit,
    onOrderModeChange: (OrderMode) -> Unit = {},
    onOpenPickupMap: (Vendor) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current

    val timeOptions = listOf("Tezroq (25–35 daq)", "19:00 – 19:30", "20:00 – 20:30")
    val tipOptions = listOf(0, 5000, 10000, 15000)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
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
                    Text(
                        text = strings.checkoutTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Delivery vs Self-Pickup + Address / Pickup Details
                item {
                    FulfillmentModeAndAddressCard(
                        state = state,
                        vendor = state.cartVendor,
                        onOrderModeChange = onOrderModeChange,
                        onOpenMapPicker = onOpenAddresses,
                        onOpenPickupMap = onOpenPickupMap
                    )
                }

                // Comment & leave at door
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            OutlinedTextField(
                                value = state.orderComment,
                                onValueChange = onCommentChange,
                                placeholder = {
                                    Text(
                                        if (state.orderMode == OrderMode.PICKUP) "Olib ketish bo'yicha izoh (ixtiyoriy)"
                                        else "Kuryer uchun izoh (domofon, pod'ezd...)"
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = EdaInk,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                                )
                            )

                            if (state.orderMode == OrderMode.ORDER) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Eshik oldida qoldiring",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Switch(
                                        checked = state.leaveAtDoor,
                                        onCheckedChange = onToggleLeaveAtDoor,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = EdaInk,
                                            checkedTrackColor = EdaYellow
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Delivery Time Selector
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Yetkazish vaqti",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(timeOptions) { label ->
                                    val selected = state.scheduledTime == label
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) EdaYellow else MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onSelectTime(label) }
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) EdaInk else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Payment Methods (default: Buyurtmani olgandan keyin to'lov)
                item {
                    PaymentMethodSelectorCard(
                        selectedPayment = state.selectedPayment,
                        onSelectPayment = onSelectPayment
                    )
                }

                // Courier Tip selector
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Kuryerga choychaqa",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "100% kuryerga o'tkaziladi",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                tipOptions.forEach { tip ->
                                    val selected = state.courierTip == tip
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) EdaYellow else MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .border(
                                                width = if (selected) 1.5.dp else 0.dp,
                                                color = if (selected) EdaInk else Color.Transparent,
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                            .clickable { onSelectTip(tip) }
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(vertical = 11.dp)
                                        ) {
                                            Text(
                                                text = if (tip == 0) "Yo'q" else "${tip / 1000}k",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (selected) EdaInk else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Final breakdown
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SummaryRow("Taomlar (${state.cartCount} dona)", formatSum(state.cartSubtotal))
                            SummaryRow("Yetkazish", if (state.deliveryFee == 0) "Bepul" else formatSum(state.deliveryFee))
                            SummaryRow("Xizmat haqi", formatSum(state.serviceFee))
                            if (state.courierTip > 0) {
                                SummaryRow("Choychaqa", formatSum(state.courierTip))
                            }
                            if (state.promoDiscount > 0) {
                                SummaryRow("Chegirma", formatSum(-state.promoDiscount), EdaGreen)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            SummaryRow("Jami", formatSum(state.cartGrandTotal), bold = true)
                        }
                    }
                }
            }
        }

        // Confirm Order Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp,
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = EdaYellow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onConfirmOrder)
                        .testTag("confirm_order_btn")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.confirmOrder,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = EdaInk
                        )
                        Text(
                            text = formatSum(state.cartGrandTotal),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = EdaInk
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentMethodSelectorCard(
    selectedPayment: PaymentMethod,
    onSelectPayment: (PaymentMethod) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "To'lov usuli",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (selectedPayment == PaymentMethod.PAY_ON_DELIVERY) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = EdaGreenSoft
                    ) {
                        Text(
                            text = "Avtomatik tanlangan",
                            color = EdaGreen,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PaymentMethod.entries.forEach { method ->
                    val selected = selectedPayment == method
                    val icon = when (method) {
                        PaymentMethod.PAY_ON_DELIVERY -> Icons.Rounded.Payments
                        PaymentMethod.CLICK_PAYME -> Icons.Rounded.AccountBalanceWallet
                        PaymentMethod.CARD -> Icons.Rounded.CreditCard
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) {
                            if (method == PaymentMethod.PAY_ON_DELIVERY) Color(0xFFF3FBF3) else Color(0xFFFFFBEA)
                        } else {
                            Color.Transparent
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) {
                                    if (method == PaymentMethod.PAY_ON_DELIVERY) EdaGreen else EdaYellow
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectPayment(method) }
                            .testTag("payment_option_${method.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected && method == PaymentMethod.PAY_ON_DELIVERY) EdaGreen
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (selected && method == PaymentMethod.PAY_ON_DELIVERY) Color.White
                                        else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = method.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = method.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            RadioButton(
                                selected = selected,
                                onClick = { onSelectPayment(method) },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = if (method == PaymentMethod.PAY_ON_DELIVERY) EdaGreen else EdaInk
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = if (bold) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = valueColor
        )
    }
}

@Composable
private fun FulfillmentModeAndAddressCard(
    state: DeliveryUiState,
    vendor: Vendor?,
    onOrderModeChange: (OrderMode) -> Unit,
    onOpenMapPicker: () -> Unit,
    onOpenPickupMap: (Vendor) -> Unit
) {
    val isPickup = state.orderMode == OrderMode.PICKUP
    val isServiceable = state.isSelectedAddressServiceable

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Segmented toggle: Yetkazib berish / O'zim olib ketaman
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFF2F2F6))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (!isPickup) EdaYellow else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOrderModeChange(OrderMode.ORDER) }
                        .testTag("mode_delivery_btn")
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.LocalShipping,
                            contentDescription = null,
                            tint = EdaInk,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Yetkazib berish",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = EdaInk
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isPickup) EdaInk else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOrderModeChange(OrderMode.PICKUP) }
                        .testTag("mode_pickup_btn")
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.DirectionsWalk,
                            contentDescription = null,
                            tint = if (isPickup) EdaYellow else EdaInk,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "O'zim olib ketaman",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isPickup) Color.White else EdaInk
                        )
                    }
                }
            }

            if (!isPickup) {
                // Delivery Address Picker Card -> opens Interactive Map
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isServiceable) Color(0xFFF6FBF6) else Color(0xFFFFF2F2),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = if (isServiceable) EdaGreen.copy(alpha = 0.35f) else EdaRed.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenMapPicker)
                        .testTag("cart_select_address_map_btn")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(if (isServiceable) EdaYellow else Color(0xFFFFD6D9))
                        ) {
                            Icon(
                                imageVector = if (isServiceable) Icons.Rounded.LocationOn else Icons.Rounded.LocationOff,
                                contentDescription = null,
                                tint = if (isServiceable) EdaInk else EdaRed,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Qaysi manzilga yetkazilsin?",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF6B6B76),
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = state.selectedAddress.label,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = EdaInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = state.selectedAddress.street,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF4A4A55),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!isServiceable) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Siz joylashgan manzilga hali buyurtmalar bormaydi",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = EdaRed
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = EdaInk
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Map, contentDescription = null, tint = EdaYellow, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Xarita", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                // Self-Pickup Full Address Info Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF3F8F3),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, EdaGreen.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(EdaGreen)
                                ) {
                                    Icon(Icons.Rounded.Storefront, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Olib ketish manzili",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EdaGreen,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = vendor?.name ?: "Restoran",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = EdaInk
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = EdaGreenSoft
                            ) {
                                Text(
                                    text = "Yetkazish: Bepul",
                                    color = EdaGreen,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        HorizontalDivider(color = EdaGreen.copy(alpha = 0.18f))

                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = EdaInk, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = vendor?.address ?: "Manzil ko'rsatilmagan",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = EdaInk
                                )
                                Text(
                                    text = "Masofa: ${vendor?.distanceKm ?: "1.4 km"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF5A5A66)
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = Color(0xFF5A5A66), modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Ish vaqti: ${vendor?.workingHours ?: "09:00 – 23:00"} • Tayyor: ${vendor?.etaMin ?: 15}–${vendor?.etaMax ?: 25} daq",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF4A4A55)
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Phone, contentDescription = null, tint = Color(0xFF5A5A66), modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Aloqa: ${state.adminSettings.supportPhone}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF4A4A55)
                            )
                        }

                        if (vendor != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = EdaYellow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onOpenPickupMap(vendor) }
                                    .testTag("pickup_open_map_btn")
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Map, contentDescription = null, tint = EdaInk, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Olib ketish joyini xaritada ko'rish",
                                        color = EdaInk,
                                        fontWeight = FontWeight.ExtraBold,
                                        style = MaterialTheme.typography.labelLarge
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
