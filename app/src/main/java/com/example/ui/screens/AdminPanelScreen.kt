package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ImageStorageHelper
import com.example.data.firebase.BroadcastNotificationDoc
import com.example.data.firebase.CustomerOrderDoc
import com.example.data.firebase.PromoCodeDoc
import com.example.data.firebase.UserProfileDoc
import com.example.data.model.OrderStage
import com.example.data.model.Vendor
import com.example.ui.DeliveryUiState
import com.example.ui.components.AsyncMediaImage
import com.example.ui.components.formatSum
import com.example.ui.theme.EdaGreen
import com.example.ui.theme.EdaInk
import com.example.ui.theme.EdaRed
import com.example.ui.theme.EdaYellow
import kotlinx.coroutines.launch

private enum class AdminSection(val label: String) {
    STATS("Statistika"),
    RESTAURANTS("Restoran paneli"),
    CATALOG("Katalog"),
    PROMOS("Promokodlar"),
    NOTIFS("Bildirishnoma"),
    ORDERS("Buyurtmalar"),
    USERS("Foydalanuvchi"),
    SETTINGS("Sozlamalar")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    state: DeliveryUiState,
    onBack: () -> Unit,
    onCreateRestaurant: (name: String, cuisine: String, etaMin: Int, etaMax: Int, discount: Int?, promoText: String?, imageKey: String, catId: String, imageUri: String?) -> Unit,
    onDeleteRestaurant: (String) -> Unit,
    onAddDish: (restaurantId: String, category: String, name: String, desc: String, price: Int, weight: String, imageKey: String, imageUris: List<String>) -> Unit,
    onDeleteDish: (restaurantId: String, dishId: String) -> Unit,
    onCreatePromo: (code: String, title: String, desc: String, type: String, value: Int, minOrder: Int, showPopup: Boolean, imageUrl: String?) -> Unit,
    onTogglePromo: (promoId: String, active: Boolean) -> Unit,
    onDeletePromo: (String) -> Unit,
    onSendNotification: (title: String, body: String, promoCode: String?) -> Unit,
    onDeleteNotification: (String) -> Unit,
    onUpdateOrderStage: (orderId: String, stage: OrderStage) -> Unit,
    onUpdateUser: (uid: String, displayName: String, phone: String, addressLabel: String, addressStreet: String) -> Unit,
    onUpdateSettings: (com.example.ui.AdminSettings) -> Unit = {},
    onChangeAdminPassword: (String) -> Unit = {},
    onToggleVendorOpen: (String) -> Unit = {},
    onUpdateDeliveryZones: (List<com.example.ui.components.DeliveryZone>) -> Unit = {},
    onSaveTelegramBotToken: (String) -> Unit = {},
    onClearTelegramBotToken: () -> Unit = {},
    onClearTelegramBotMessages: () -> Unit = {},
    onUpdatePrimaryAdminEmail: (String) -> Unit = {},
    onRemoveAdminRecord: (String) -> Unit = {},
    onGoogleSignIn: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var selectedSection by remember { mutableStateOf(AdminSection.STATS) }
    var selectedPanelVendorId by remember { mutableStateOf<String?>(null) }
    var showAddRestaurantSheet by remember { mutableStateOf(false) }
    var showZonesMapDialog by remember { mutableStateOf(false) }
    var showBotSettingsDialog by remember { mutableStateOf(false) }
    var dishTargetVendor by remember { mutableStateOf<Vendor?>(null) }
    var showAddPromoSheet by remember { mutableStateOf(false) }
    var editingUser by remember { mutableStateOf<UserProfileDoc?>(null) }
    val ctx = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F7))
    ) {
        // Admin Dark Charcoal Header
        Surface(
            color = EdaInk,
            shadowElevation = 3.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(bottom = 12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Orqaga", tint = Color.White)
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(EdaYellow)
                        ) {
                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = EdaInk, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Боррасон Admin", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                            Text(
                                text = if (state.isAdmin && !state.currentUserUid.isNullOrBlank()) {
                                    "Admin • ${state.currentUserEmail}"
                                } else if (!state.currentUserUid.isNullOrBlank()) {
                                    "Admin emas • ${state.currentUserEmail}"
                                } else {
                                    "Admin Google kirishi kerak"
                                },
                                color = if (state.isAdmin && !state.currentUserUid.isNullOrBlank()) EdaYellow else Color(0xFFFFB74D),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(AdminSection.entries) { section ->
                        val active = selectedSection == section
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) EdaYellow else Color.White.copy(alpha = 0.14f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { selectedSection = section }
                                .testTag("admin_tab_${section.name.lowercase()}")
                        ) {
                            Text(
                                text = section.label,
                                color = if (active) EdaInk else Color.White,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }
        }

        if (state.currentUserUid.isNullOrBlank() || !state.isAdmin) {
            Surface(
                color = Color(0xFFFFF8E1),
                border = BorderStroke(1.dp, Color(0xFFFFB300)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (state.currentUserUid.isNullOrBlank()) {
                            "Admin hisobi bilan kiring"
                        } else {
                            "Hozirgi hisob admin emas: ${state.currentUserEmail}"
                        },
                        fontWeight = FontWeight.ExtraBold,
                        color = EdaInk,
                        fontSize = 14.sp
                    )
                    Text(
                        text = if (state.currentUserUid.isNullOrBlank()) {
                            "Istalgan Google hisobingizni ulang — ulangan hisob doimiy admin bo'lib saqlanadi. Keyin Sozlamalardan almashtirishingiz mumkin."
                        } else {
                            "Bu hisob admin emas. Admin Google hisobini tanlang yoki amaldagi admin Sozlamalar bo'limidan bu emailni qo'shsin."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF5B5B66)
                    )
                    if (!state.authError.isNullOrBlank()) {
                        Text(
                            text = state.authError,
                            style = MaterialTheme.typography.bodySmall,
                            color = EdaRed
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EdaYellow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = !state.isAuthLoading, onClick = onGoogleSignIn)
                            .testTag("admin_google_signin_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (state.isAuthLoading) {
                                CircularProgressIndicator(
                                    color = EdaInk,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Text(
                                    text = if (state.currentUserUid.isNullOrBlank()) "Google orqali kirish" else "Admin Google hisobini tanlash",
                                    color = EdaInk,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
        }

        when (selectedSection) {
            AdminSection.STATS -> AdminStatsSection(
                state = state,
                onGoogleSignIn = onGoogleSignIn,
                onOpenZonesMap = { showZonesMapDialog = true },
                onOpenBotSettings = { showBotSettingsDialog = true },
                onNavigate = { selectedSection = it }
            )

            AdminSection.CATALOG -> AdminCatalogSection(
                vendors = state.vendors,
                onAddRestaurantClick = { showAddRestaurantSheet = true },
                onDeleteRestaurant = onDeleteRestaurant,
                onAddDishClick = { dishTargetVendor = it },
                onDeleteDish = onDeleteDish
            )

            AdminSection.PROMOS -> AdminPromosSection(
                promos = state.promoCodes,
                onAddPromoClick = { showAddPromoSheet = true },
                onTogglePromo = onTogglePromo,
                onDeletePromo = onDeletePromo
            )

            AdminSection.NOTIFS -> AdminNotificationsSection(
                notifications = state.broadcastNotifications,
                onSendNotification = onSendNotification,
                onDeleteNotification = onDeleteNotification
            )

            AdminSection.ORDERS -> AdminOrdersSection(
                orders = state.adminOrders,
                onUpdateStage = onUpdateOrderStage
            )

            AdminSection.RESTAURANTS -> AdminRestaurantPanelsSection(
                vendors = state.vendors,
                orders = state.adminOrders,
                closedVendorIds = state.closedVendorIds,
                selectedVendorId = selectedPanelVendorId,
                onSelectVendor = { selectedPanelVendorId = it },
                onToggleVendorOpen = onToggleVendorOpen,
                onAcceptOrder = { id -> onUpdateOrderStage(id, OrderStage.PREPARING) },
                onHandToCourier = { id -> onUpdateOrderStage(id, OrderStage.COURIER_ON_WAY) },
                onMarkDelivered = { id -> onUpdateOrderStage(id, OrderStage.DELIVERED) }
            )

            AdminSection.USERS -> AdminUsersSection(
                users = state.adminUsers,
                hasAdminAccess = state.isAdmin && !state.currentUserUid.isNullOrBlank(),
                onEditUser = { editingUser = it }
            )

            AdminSection.SETTINGS -> AdminSettingsSecuritySection(
                settings = state.adminSettings,
                enabledZoneCount = state.deliveryZones.count { it.enabled },
                totalZoneCount = state.deliveryZones.size,
                telegramBotConfigured = state.telegramBotConfigured,
                telegramBotUsername = state.telegramBotUsername,
                hasAdminAccess = state.isAdmin && !state.currentUserUid.isNullOrBlank(),
                currentAdminEmail = state.currentUserEmail,
                primaryAdminEmail = state.primaryAdminEmail,
                adminRecords = state.adminRecords,
                isUpdatingPrimaryAdmin = state.isUpdatingPrimaryAdmin,
                onUpdatePrimaryAdminEmail = onUpdatePrimaryAdminEmail,
                onRemoveAdminRecord = onRemoveAdminRecord,
                onSwitchGoogleAccount = onGoogleSignIn,
                onOpenDeliveryZonesMap = { showZonesMapDialog = true },
                onOpenBotSettings = { showBotSettingsDialog = true },
                onUpdateSettings = onUpdateSettings,
                onChangeAdminPassword = onChangeAdminPassword,
                onExitAdmin = onBack,
                onShowToast = { msg -> android.widget.Toast.makeText(ctx, msg, android.widget.Toast.LENGTH_SHORT).show() }
            )
        }
    }

    if (showZonesMapDialog) {
        com.example.ui.components.AdminDeliveryZonesMapDialog(
            deliveryZones = state.deliveryZones,
            onSave = onUpdateDeliveryZones,
            onDismiss = { showZonesMapDialog = false }
        )
    }

    if (showBotSettingsDialog) {
        com.example.ui.components.AdminBotSettingsDialog(
            isConfigured = state.telegramBotConfigured,
            botUsername = state.telegramBotUsername,
            isSyncedFirebase = state.telegramBotSyncedFirebase,
            isSaving = state.telegramBotIsSaving,
            statusMessage = state.telegramBotStatusMessage,
            errorMessage = state.telegramBotError,
            onSaveToken = onSaveTelegramBotToken,
            onClearToken = onClearTelegramBotToken,
            onClearMessages = onClearTelegramBotMessages,
            onDismiss = { showBotSettingsDialog = false }
        )
    }

    if (showAddRestaurantSheet) {
        AddRestaurantSheet(
            onDismiss = { showAddRestaurantSheet = false },
            onSave = { name, cuisine, etaMin, etaMax, discount, promoText, imgKey, catId, imgUri ->
                onCreateRestaurant(name, cuisine, etaMin, etaMax, discount, promoText, imgKey, catId, imgUri)
                showAddRestaurantSheet = false
            }
        )
    }

    val targetVendor = dishTargetVendor
    if (targetVendor != null) {
        AddDishSheet(
            vendorName = targetVendor.name,
            onDismiss = { dishTargetVendor = null },
            onSave = { category, name, desc, price, weight, imgKey, imgUris ->
                onAddDish(targetVendor.id, category, name, desc, price, weight, imgKey, imgUris)
                dishTargetVendor = null
            }
        )
    }

    if (showAddPromoSheet) {
        AddPromoSheet(
            onDismiss = { showAddPromoSheet = false },
            onSave = { code, title, desc, type, value, minOrder, showPopup, imageUrl ->
                onCreatePromo(code, title, desc, type, value, minOrder, showPopup, imageUrl)
                showAddPromoSheet = false
            }
        )
    }

    val userToEdit = editingUser
    if (userToEdit != null) {
        EditUserSheet(
            user = userToEdit,
            onDismiss = { editingUser = null },
            onSave = { name, phone, addrLabel, addrStreet ->
                onUpdateUser(userToEdit.userId, name, phone, addrLabel, addrStreet)
                editingUser = null
            }
        )
    }
}

@Composable
private fun AdminStatsSection(
    state: DeliveryUiState,
    onGoogleSignIn: () -> Unit,
    onOpenZonesMap: () -> Unit,
    onOpenBotSettings: () -> Unit,
    onNavigate: (AdminSection) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("Restoranlar", "${state.vendors.size}", Icons.Rounded.Restaurant, Color(0xFF2563EB), Modifier.weight(1f)) {
                    onNavigate(AdminSection.CATALOG)
                }
                StatCard("Buyurtmalar", "${state.adminOrders.size}", Icons.Rounded.ReceiptLong, EdaGreen, Modifier.weight(1f)) {
                    onNavigate(AdminSection.ORDERS)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("Promokodlar", "${state.promoCodes.count { it.active }}", Icons.Rounded.LocalOffer, Color(0xFFD97706), Modifier.weight(1f)) {
                    onNavigate(AdminSection.PROMOS)
                }
                StatCard("Foydalanuvchi", "${state.adminUsers.size}", Icons.Rounded.People, Color(0xFF7C3AED), Modifier.weight(1f)) {
                    onNavigate(AdminSection.USERS)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = EdaInk,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onOpenZonesMap)
                    .testTag("admin_stats_zones_map_btn")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(EdaYellow)
                    ) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = EdaInk)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Yetkazish hududlari xaritasi",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Faol: ${state.deliveryZones.count { it.enabled }} / ${state.deliveryZones.size} ta hudud • Butun dunyo xaritasi",
                            color = EdaYellow,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFF26A5E4).copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onOpenBotSettings)
                    .testTag("admin_stats_bot_settings_btn")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    com.example.ui.components.TelegramLogoCircle(size = 40.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Botni sozlash",
                            color = EdaInk,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = if (state.telegramBotConfigured) {
                                if (state.telegramBotUsername.isNotBlank()) "Faol: @${state.telegramBotUsername}" else "Telegram bot ulangan"
                            } else {
                                "Telegram bot tokenini kiritish"
                            },
                            color = if (state.telegramBotConfigured) EdaGreen else Color(0xFF6B6B76),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Tezkor amallar", fontWeight = FontWeight.Bold, color = EdaInk)
                    Text("• Restoran va taomlarni qo'shing yoki o'chiring — mijoz ilovasida darhol yangilanadi.", style = MaterialTheme.typography.bodySmall, color = Color(0xFF5B5B66))
                    Text("• Promokod yarating — savatcha va Kuponlar bo'limida avtomatik ishlaydi.", style = MaterialTheme.typography.bodySmall, color = Color(0xFF5B5B66))
                    Text("• Push xabar yuboring — barcha mijozlarning Bosh sahifasida chiqadi.", style = MaterialTheme.typography.bodySmall, color = Color(0xFF5B5B66))
                }
            }
        }
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 1.dp,
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.14f))
            ) {
                Icon(icon, contentDescription = label, tint = tint)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(value, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = EdaInk)
            Text(label, style = MaterialTheme.typography.bodySmall, color = Color(0xFF6B6B76))
        }
    }
}

@Composable
private fun AdminCatalogSection(
    vendors: List<Vendor>,
    onAddRestaurantClick: () -> Unit,
    onDeleteRestaurant: (String) -> Unit,
    onAddDishClick: (Vendor) -> Unit,
    onDeleteDish: (restaurantId: String, dishId: String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = EdaYellow,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onAddRestaurantClick)
                    .testTag("admin_add_restaurant_btn")
            ) {
                Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = EdaInk)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Yangi restoran qo'shish", color = EdaInk, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                }
            }
        }

        items(vendors, key = { it.id }) { vendor ->
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(vendor.name, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = EdaInk)
                            Text("${vendor.cuisine} • ${vendor.etaMin}–${vendor.etaMax} daq", style = MaterialTheme.typography.bodySmall, color = Color(0xFF6B6B76))
                        }
                        Row {
                            IconButton(onClick = { onAddDishClick(vendor) }) {
                                Icon(Icons.Rounded.Fastfood, contentDescription = "Taom qo'shish", tint = EdaGreen)
                            }
                            IconButton(onClick = { onDeleteRestaurant(vendor.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Restoranni o'chirish", tint = EdaRed)
                            }
                        }
                    }

                    if (vendor.menu.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        vendor.menu.forEach { dish ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFFF6F6F8))
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(dish.name, fontWeight = FontWeight.SemiBold, color = EdaInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${formatSum(dish.price)} • ${dish.category}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF6B6B76))
                                }
                                IconButton(onClick = { onDeleteDish(vendor.id, dish.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Taomni o'chirish", tint = EdaRed, modifier = Modifier.size(18.dp))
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
private fun AdminPromosSection(
    promos: List<PromoCodeDoc>,
    onAddPromoClick: () -> Unit,
    onTogglePromo: (promoId: String, active: Boolean) -> Unit,
    onDeletePromo: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = EdaYellow,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onAddPromoClick)
                    .testTag("admin_add_promo_btn")
            ) {
                Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = EdaInk)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Yangi promokod yaratish", color = EdaInk, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                }
            }
        }

        items(promos, key = { it.id.ifBlank { it.code } }) { promo ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(promo.code, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = EdaInk)
                        Text(promo.title, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF4A4A55))
                        Text("Min: ${formatSum(promo.minOrder)} • ${promo.discountType}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF6B6B76))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(
                            checked = promo.active,
                            onCheckedChange = { onTogglePromo(promo.id, it) },
                            colors = SwitchDefaults.colors(checkedThumbColor = EdaInk, checkedTrackColor = EdaYellow)
                        )
                        IconButton(onClick = { onDeletePromo(promo.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "O'chirish", tint = EdaRed)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminNotificationsSection(
    notifications: List<BroadcastNotificationDoc>,
    onSendNotification: (title: String, body: String, promoCode: String?) -> Unit,
    onDeleteNotification: (String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var promo by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = Color(0xFFC26A00))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Push bildirishnoma yuborish", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = EdaInk)
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Sarlavha") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Xabar matni") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = promo,
                        onValueChange = { promo = it },
                        label = { Text("Promokod (ixtiyoriy)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = EdaInk,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                if (title.isNotBlank() && body.isNotBlank()) {
                                    onSendNotification(title, body, promo.takeIf { it.isNotBlank() })
                                    title = ""
                                    body = ""
                                    promo = ""
                                }
                            }
                            .testTag("admin_send_notif_btn")
                    ) {
                        Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Send, contentDescription = null, tint = EdaYellow, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Barcha mijozlarga yuborish", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        items(notifications, key = { it.id.ifBlank { it.title } }) { notif ->
            Surface(shape = RoundedCornerShape(18.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(notif.title, fontWeight = FontWeight.Bold, color = EdaInk)
                        Text(notif.body, style = MaterialTheme.typography.bodySmall, color = Color(0xFF5B5B66))
                    }
                    IconButton(onClick = { onDeleteNotification(notif.id) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "O'chirish", tint = EdaRed)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminOrdersSection(
    orders: List<CustomerOrderDoc>,
    onUpdateStage: (orderId: String, stage: OrderStage) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (orders.isEmpty()) {
            item {
                Text("Hozircha buyurtmalar yo'q", color = Color(0xFF6B6B76), modifier = Modifier.padding(16.dp))
            }
        }
        items(orders, key = { it.id }) { order ->
            val currentStage = enumValues<OrderStage>().firstOrNull { it.name == order.stage } ?: OrderStage.CONFIRMED
            Surface(shape = RoundedCornerShape(18.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(order.restaurantName, fontWeight = FontWeight.Bold, color = EdaInk)
                        Text(formatSum(order.totalAmount), fontWeight = FontWeight.ExtraBold, color = EdaGreen)
                    }
                    Text("${order.userName} • ${order.userPhone}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF4A4A55))
                    Text(order.itemsSummary, style = MaterialTheme.typography.bodySmall, color = Color(0xFF6B6B76))
                    Text("Holat: ${currentStage.title}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = EdaInk)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(OrderStage.entries) { st ->
                            val selected = st == currentStage
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) EdaYellow else Color(0xFFF2F2F5),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onUpdateStage(order.id, st) }
                            ) {
                                Text(
                                    text = st.title.substringBefore(" "),
                                    color = EdaInk,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminUsersSection(
    users: List<UserProfileDoc>,
    hasAdminAccess: Boolean,
    onEditUser: (UserProfileDoc) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (users.isEmpty()) {
            item {
                Text(
                    text = if (hasAdminAccess) {
                        "Hozircha ro'yxatdan o'tgan foydalanuvchilar yo'q."
                    } else {
                        "Foydalanuvchilarni ko'rish uchun yuqoridagi tugma orqali admin Google hisobingiz bilan kiring."
                    },
                    color = Color(0xFF6B6B76),
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
        items(users, key = { it.userId.ifBlank { it.id } }) { user ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onEditUser(user) }
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(EdaYellow)
                    ) {
                        Text(user.displayName.take(1).uppercase(), fontWeight = FontWeight.ExtraBold, color = EdaInk)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(user.displayName, fontWeight = FontWeight.Bold, color = EdaInk)
                        Text(user.email, style = MaterialTheme.typography.bodySmall, color = Color(0xFF6B6B76))
                        Text("${user.phone.ifBlank { "Telefon yo'q" }} • ${user.addressLabel}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF4A4A55))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddRestaurantSheet(
    onDismiss: () -> Unit,
    onSave: (name: String, cuisine: String, etaMin: Int, etaMax: Int, discount: Int?, promoText: String?, imgKey: String, catId: String, imageUri: String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var cuisine by remember { mutableStateOf("Fastfud, Halol") }
    var etaMin by remember { mutableStateOf("20") }
    var etaMax by remember { mutableStateOf("30") }
    var discount by remember { mutableStateOf("20") }
    var promoText by remember { mutableStateOf("Bepul yetkazish") }
    var imgKey by remember { mutableStateOf("burger") }
    var catId by remember { mutableStateOf("burger") }
    var pickedImageUri by remember { mutableStateOf<String?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                pickedImageUri = ImageStorageHelper.persistPickedImage(context, uri)
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Color.White) {
        Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Yangi restoran", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nomi (masalan: KFC)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = cuisine, onValueChange = { cuisine = it }, label = { Text("Oshxona turi") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = etaMin, onValueChange = { etaMin = it.filter(Char::isDigit) }, label = { Text("Min daq") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = etaMax, onValueChange = { etaMax = it.filter(Char::isDigit) }, label = { Text("Max daq") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = discount, onValueChange = { discount = it.filter(Char::isDigit) }, label = { Text("Chegirma %") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(value = promoText, onValueChange = { promoText = it }, label = { Text("Aksiya matni") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            Text("Restoran rasmi (telefon xotirasidan)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = EdaInk)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFFF5F5F7),
                border = BorderStroke(1.dp, Color(0xFFE0E0E6)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    .testTag("admin_restaurant_pick_image")
            ) {
                if (pickedImageUri != null) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AsyncMediaImage(
                            imageUri = pickedImageUri,
                            fallbackResId = R.drawable.img_gourmet_burger,
                            contentDescription = "Tanlangan rasm",
                            modifier = Modifier.fillMaxSize()
                        )
                        IconButton(
                            onClick = { pickedImageUri = null },
                            modifier = Modifier.align(Alignment.TopEnd)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(28.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.65f))
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "O'chirish", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = EdaInk)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Galereyadan rasm tanlash", color = EdaInk, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Text("Yoki tayyor rasm turi", style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("burger" to "Burger", "plov" to "Palov", "sushi" to "Sushi").forEach { (key, label) ->
                    Surface(shape = RoundedCornerShape(50), color = if (imgKey == key) EdaYellow else Color(0xFFF2F2F5), modifier = Modifier.clip(RoundedCornerShape(50)).clickable { imgKey = key; catId = if (key == "plov") "osh" else key }) {
                        Text(label, color = EdaInk, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                    }
                }
            }
            Surface(shape = RoundedCornerShape(16.dp), color = EdaYellow, modifier = Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(16.dp)).clickable {
                if (name.isNotBlank()) onSave(name, cuisine, etaMin.toIntOrNull() ?: 20, etaMax.toIntOrNull() ?: 30, discount.toIntOrNull(), promoText.takeIf { it.isNotBlank() }, imgKey, catId, pickedImageUri)
            }) {
                Box(contentAlignment = Alignment.Center) { Text("Saqlash", color = EdaInk, fontWeight = FontWeight.ExtraBold) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddDishSheet(
    vendorName: String,
    onDismiss: () -> Unit,
    onSave: (category: String, name: String, desc: String, price: Int, weight: String, imgKey: String, imageUris: List<String>) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Mashhur") }
    var desc by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("35000") }
    var weight by remember { mutableStateOf("300 g") }
    var imgKey by remember { mutableStateOf("burger") }
    val pickedImages = remember { mutableStateListOf<String>() }

    val multiPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 6)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val remaining = (6 - pickedImages.size).coerceAtLeast(0)
            if (remaining > 0) {
                scope.launch {
                    val saved = ImageStorageHelper.persistPickedImages(context, uris, maxCount = remaining)
                    pickedImages.addAll(saved)
                }
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Color.White) {
        Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("$vendorName — yangi mahsulot", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Mahsulot / taom nomi") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Kategoriya") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Tavsif") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = price, onValueChange = { price = it.filter(Char::isDigit) }, label = { Text("Narx (so'm)") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = weight, onValueChange = { weight = it }, label = { Text("Vazni") }, singleLine = true, modifier = Modifier.weight(1f))
            }

            // Multi-image upload (up to 6 images from phone storage!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Rasmlar (${pickedImages.size}/6)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = EdaInk
                )
                if (pickedImages.size < 6) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = EdaYellow,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                multiPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                            .testTag("admin_dish_pick_images")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = EdaInk, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Yuklash", color = EdaInk, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            if (pickedImages.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF5F5F7),
                    border = BorderStroke(1.dp, Color(0xFFE0E0E6)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            multiPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                ) {
                    Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = Color(0xFF6B6B76))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Telefon xotirasidan 1–6 ta rasm tanlang", color = Color(0xFF6B6B76), style = MaterialTheme.typography.bodySmall)
                    }
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(pickedImages) { idx, uriStr ->
                        Box(
                            modifier = Modifier
                                .size(82.dp)
                                .clip(RoundedCornerShape(14.dp))
                        ) {
                            AsyncMediaImage(
                                imageUri = uriStr,
                                fallbackResId = R.drawable.img_gourmet_burger,
                                contentDescription = "Rasm ${idx + 1}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.68f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .clickable { pickedImages.removeAt(idx) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Close, contentDescription = "O'chirish", tint = Color.White, modifier = Modifier.size(13.dp))
                                }
                            }
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("burger" to "Burger", "plov" to "Palov", "sushi" to "Sushi", "market" to "Market").forEach { (key, label) ->
                    Surface(shape = RoundedCornerShape(50), color = if (imgKey == key) EdaYellow else Color(0xFFF2F2F5), modifier = Modifier.clip(RoundedCornerShape(50)).clickable { imgKey = key }) {
                        Text(label, color = EdaInk, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                    }
                }
            }
            Surface(shape = RoundedCornerShape(16.dp), color = EdaYellow, modifier = Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(16.dp)).clickable {
                if (name.isNotBlank()) onSave(category, name, desc, price.toIntOrNull() ?: 25000, weight, imgKey, pickedImages.toList())
            }) {
                Box(contentAlignment = Alignment.Center) { Text("Mahsulotni qo'shish", color = EdaInk, fontWeight = FontWeight.ExtraBold) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddPromoSheet(
    onDismiss: () -> Unit,
    onSave: (code: String, title: String, desc: String, type: String, value: Int, minOrder: Int, showPopup: Boolean, imageUrl: String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("FIXED") }
    var value by remember { mutableStateOf("25000") }
    var minOrder by remember { mutableStateOf("50000") }
    var showPopup by remember { mutableStateOf(true) }
    var pickedImageUri by remember { mutableStateOf<String?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                pickedImageUri = ImageStorageHelper.persistPickedImage(context, uri)
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Color.White) {
        Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Yangi promokod va chegirma", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            OutlinedTextField(value = code, onValueChange = { code = it.uppercase() }, label = { Text("Kod (masalan: BAHOR25)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Sarlavha (-25 000 so'm)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Shartlar") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("FIXED" to "So'm", "PERCENT" to "Foiz %", "FREE_DELIVERY" to "Bepul").forEach { (t, label) ->
                    Surface(shape = RoundedCornerShape(50), color = if (type == t) EdaInk else Color(0xFFF2F2F5), modifier = Modifier.clip(RoundedCornerShape(50)).clickable { type = t }) {
                        Text(label, color = if (type == t) Color.White else EdaInk, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = value, onValueChange = { value = it.filter(Char::isDigit) }, label = { Text("Qiymat") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = minOrder, onValueChange = { minOrder = it.filter(Char::isDigit) }, label = { Text("Min summa") }, singleLine = true, modifier = Modifier.weight(1f))
            }

            // Promo popup banner image preview / upload
            Text("Banner rasmi (ixtiyoriy — bo'sh qolsa professional rasm chiqadi)", style = MaterialTheme.typography.labelSmall, color = Color(0xFF5B5B66))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    .testTag("admin_promo_pick_image")
            ) {
                AsyncMediaImage(
                    imageUri = pickedImageUri,
                    fallbackResId = R.drawable.img_promo_celebration,
                    contentDescription = "Promo banner rasmi",
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.62f),
                    modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Rasmni o'zgartirish", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Kirishda animatsiyali banner", fontWeight = FontWeight.Bold, color = EdaInk, style = MaterialTheme.typography.bodyMedium)
                    Text("Barcha foydalanuvchilar ilovaga kirganda ekranda chiqadi", color = Color(0xFF6B6B76), style = MaterialTheme.typography.labelSmall)
                }
                Switch(
                    checked = showPopup,
                    onCheckedChange = { showPopup = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = EdaInk, checkedTrackColor = EdaYellow)
                )
            }

            Surface(shape = RoundedCornerShape(16.dp), color = EdaYellow, modifier = Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(16.dp)).clickable {
                if (code.isNotBlank() && title.isNotBlank()) onSave(code, title, desc, type, value.toIntOrNull() ?: 0, minOrder.toIntOrNull() ?: 0, showPopup, pickedImageUri)
            }) {
                Box(contentAlignment = Alignment.Center) { Text("Yaratish va hammaga ko'rsatish", color = EdaInk, fontWeight = FontWeight.ExtraBold) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditUserSheet(
    user: UserProfileDoc,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, addrLabel: String, addrStreet: String) -> Unit
) {
    var name by remember(user.userId) { mutableStateOf(user.displayName) }
    var phone by remember(user.userId) { mutableStateOf(user.phone) }
    var addrLabel by remember(user.userId) { mutableStateOf(user.addressLabel) }
    var addrStreet by remember(user.userId) { mutableStateOf(user.addressStreet) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Color.White) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Foydalanuvchini tahrirlash", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Ism") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Telefon") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = addrLabel, onValueChange = { addrLabel = it }, label = { Text("Manzil nomi") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = addrStreet, onValueChange = { addrStreet = it }, label = { Text("Ko'cha") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Surface(shape = RoundedCornerShape(16.dp), color = EdaYellow, modifier = Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(16.dp)).clickable {
                onSave(name, phone, addrLabel, addrStreet)
            }) {
                Box(contentAlignment = Alignment.Center) { Text("Saqlash", color = EdaInk, fontWeight = FontWeight.ExtraBold) }
            }
        }
    }
}
