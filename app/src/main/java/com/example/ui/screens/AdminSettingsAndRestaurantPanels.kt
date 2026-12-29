package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.firebase.CustomerOrderDoc
import com.example.data.model.OrderStage
import com.example.data.model.Vendor
import com.example.ui.AdminSettings
import com.example.ui.components.AsyncMediaImage
import com.example.ui.components.formatSum
import com.example.ui.theme.EdaGreen
import com.example.ui.theme.EdaInk
import com.example.ui.theme.EdaRed
import com.example.ui.theme.EdaYellow

@Composable
fun AdminSettingsSecuritySection(
    settings: AdminSettings,
    enabledZoneCount: Int,
    totalZoneCount: Int,
    telegramBotConfigured: Boolean,
    telegramBotUsername: String,
    hasAdminAccess: Boolean = false,
    currentAdminEmail: String = "",
    primaryAdminEmail: String = "",
    adminRecords: List<com.example.data.firebase.AdminRecordDoc> = emptyList(),
    isUpdatingPrimaryAdmin: Boolean = false,
    onUpdatePrimaryAdminEmail: (String) -> Unit = {},
    onRemoveAdminRecord: (String) -> Unit = {},
    onSwitchGoogleAccount: () -> Unit = {},
    onOpenDeliveryZonesMap: () -> Unit,
    onOpenBotSettings: () -> Unit,
    onUpdateSettings: (AdminSettings) -> Unit,
    onChangeAdminPassword: (String) -> Unit,
    onExitAdmin: () -> Unit,
    onShowToast: (String) -> Unit
) {
    var deliveryFeeText by remember(settings.deliveryFee) { mutableStateOf(settings.deliveryFee.toString()) }
    var freeFromText by remember(settings.freeDeliveryFrom) { mutableStateOf(settings.freeDeliveryFrom.toString()) }
    var radiusText by remember(settings.maxRadiusKm) { mutableStateOf(settings.maxRadiusKm.toString()) }
    var supportPhone by remember(settings.supportPhone) { mutableStateOf(settings.supportPhone) }
    var newAdminEmail by remember(primaryAdminEmail) { mutableStateOf(primaryAdminEmail) }
    var adminEmailError by remember { mutableStateOf<String?>(null) }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passError by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Delivery Zones Map Window
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = EdaYellow,
                shadowElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(onClick = onOpenDeliveryZonesMap)
                    .testTag("admin_open_zones_map_card")
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(EdaInk)
                    ) {
                        Icon(Icons.Rounded.Map, contentDescription = null, tint = EdaYellow)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Yetkazish hududlari (Xarita)",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = EdaInk
                        )
                        Text(
                            text = "Faol: $enabledZoneCount / $totalZoneCount ta hudud • Butun dunyo xaritasi",
                            style = MaterialTheme.typography.labelSmall,
                            color = EdaInk.copy(alpha = 0.78f),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = EdaInk
                    )
                }
            }
        }

        // Telegram Bot Setup Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFF26A5E4).copy(alpha = 0.35f)),
                shadowElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(onClick = onOpenBotSettings)
                    .testTag("admin_open_bot_settings_card")
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    com.example.ui.components.TelegramLogoCircle(size = 44.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Botni sozlash",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = EdaInk
                        )
                        Text(
                            text = if (telegramBotConfigured) {
                                if (telegramBotUsername.isNotBlank()) "Faol: @$telegramBotUsername • Telegram tasdiqlash" else "Bot ulangan • Telegram tasdiqlash"
                            } else {
                                "Telegram bot tokenini kiritish va tekshirish"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (telegramBotConfigured) EdaGreen else Color(0xFF6B6B76),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = Color(0xFF26A5E4)
                    )
                }
            }
        }

        // Admin Google Account Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                border = BorderStroke(1.dp, if (hasAdminAccess) EdaGreen.copy(alpha = 0.35f) else Color(0xFFFFB300)),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (hasAdminAccess) EdaGreen.copy(alpha = 0.14f) else Color(0xFFFFF8E1))
                        ) {
                            Icon(
                                Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                tint = if (hasAdminAccess) EdaGreen else Color(0xFFE65100)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Admin Google hisobi",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp,
                                color = EdaInk
                            )
                            Text(
                                text = when {
                                    primaryAdminEmail.isNotBlank() -> "Asosiy: $primaryAdminEmail"
                                    hasAdminAccess && currentAdminEmail.isNotBlank() -> "Faol: $currentAdminEmail"
                                    else -> "Hali admin hisobi ulanmagan"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hasAdminAccess) EdaGreen else Color(0xFF6B6B76),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Text(
                        text = "Istalgan Google hisobingizni doimiy admin qilishingiz va bu yerdan yangi Gmail manziliga almashtirishingiz mumkin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF6B6B76)
                    )

                    if (adminRecords.isNotEmpty()) {
                        HorizontalDivider(color = Color(0xFFEEEEF2))
                        Text(
                            text = "Saqlangan adminlar (${adminRecords.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = EdaInk
                        )
                        adminRecords.forEach { rec ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rec.email.ifBlank { rec.displayName },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = EdaInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (rec.displayName.isNotBlank()) {
                                        Text(
                                            text = rec.displayName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF8A8A94)
                                        )
                                    }
                                }
                                if (adminRecords.size > 1 && hasAdminAccess) {
                                    IconButton(onClick = { onRemoveAdminRecord(rec.uid.ifBlank { rec.id }) }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Adminni o'chirish",
                                            tint = EdaRed
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (hasAdminAccess) {
                        OutlinedTextField(
                            value = newAdminEmail,
                            onValueChange = {
                                newAdminEmail = it
                                adminEmailError = null
                            },
                            label = { Text("Yangi admin Google (Gmail)") },
                            placeholder = { Text("example@gmail.com") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (adminEmailError != null) {
                            Text(adminEmailError!!, color = EdaRed, style = MaterialTheme.typography.bodySmall)
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = EdaYellow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = !isUpdatingPrimaryAdmin) {
                                    val clean = newAdminEmail.trim().lowercase()
                                    if (!clean.contains("@") || !clean.contains(".") || clean.length < 5) {
                                        adminEmailError = "To'g'ri Gmail manzilini kiriting"
                                    } else {
                                        onUpdatePrimaryAdminEmail(clean)
                                    }
                                }
                                .testTag("admin_update_google_email_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isUpdatingPrimaryAdmin) {
                                    CircularProgressIndicator(
                                        color = EdaInk,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Text(
                                        text = "Admin hisobini yangilash",
                                        color = EdaInk,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (hasAdminAccess) Color(0xFFF3F3F7) else EdaYellow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onSwitchGoogleAccount)
                            .testTag("admin_switch_google_account_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (hasAdminAccess) "Boshqa Google hisobiga o'tish" else "Google hisobini ulash",
                                color = EdaInk,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // General Settings Window
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(EdaYellow)
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, tint = EdaInk)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Umumiy sozlamalar", fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = EdaInk)
                            Text("Ilova va yetkazib berish parametrlari", style = MaterialTheme.typography.labelSmall, color = Color(0xFF6B6B76))
                        }
                    }

                    HorizontalDivider(color = Color(0xFFEEEEF2))

                    AdminToggleRow(
                        title = "Texnik xizmat rejimi",
                        subtitle = "Yoqilsa, mijozlarga yangilanish xabari ko'rinadi",
                        checked = settings.maintenanceMode,
                        onCheckedChange = {
                            onUpdateSettings(settings.copy(maintenanceMode = it))
                            onShowToast(if (it) "Texnik rejim yoqildi" else "Texnik rejim o'chirildi")
                        }
                    )

                    AdminToggleRow(
                        title = "Buyurtmalarni avtomatik qabul qilish",
                        subtitle = "Yangi zakazlar darhol tayyorlashga o'tadi",
                        checked = settings.autoAcceptOrders,
                        onCheckedChange = {
                            onUpdateSettings(settings.copy(autoAcceptOrders = it))
                            onShowToast(if (it) "Avto-qabul yoqildi" else "Avto-qabul o'chirildi")
                        }
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = deliveryFeeText,
                            onValueChange = { deliveryFeeText = it.filter(Char::isDigit) },
                            label = { Text("Yetkazish (so'm)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = freeFromText,
                            onValueChange = { freeFromText = it.filter(Char::isDigit) },
                            label = { Text("Bepul (dan)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = radiusText,
                            onValueChange = { radiusText = it.filter(Char::isDigit).take(3) },
                            label = { Text("Radius (km)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(0.45f)
                        )
                        OutlinedTextField(
                            value = supportPhone,
                            onValueChange = { supportPhone = it },
                            label = { Text("Aloqa raqami") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(0.55f)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = EdaYellow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onUpdateSettings(
                                    settings.copy(
                                        deliveryFee = deliveryFeeText.toIntOrNull() ?: settings.deliveryFee,
                                        freeDeliveryFrom = freeFromText.toIntOrNull() ?: settings.freeDeliveryFrom,
                                        maxRadiusKm = (radiusText.toIntOrNull() ?: settings.maxRadiusKm).coerceIn(1, 100),
                                        supportPhone = supportPhone.trim().ifBlank { settings.supportPhone }
                                    )
                                )
                                onShowToast("Umumiy sozlamalar saqlandi!")
                            }
                            .testTag("admin_save_general_settings_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("Umumiy sozlamalarni saqlash", color = EdaInk, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }

        // Security Window
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(EdaInk)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = EdaYellow)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Xavfsizlik paneli", fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = EdaInk)
                            Text("Admin paroli va kirish xavfsizligi", style = MaterialTheme.typography.labelSmall, color = Color(0xFF6B6B76))
                        }
                    }

                    HorizontalDivider(color = Color(0xFFEEEEF2))

                    AdminToggleRow(
                        title = "Ikki bosqichli himoya (2FA)",
                        subtitle = "Admin kirishida qo'shimcha tasdiqlash",
                        checked = settings.twoFactorRequired,
                        onCheckedChange = {
                            onUpdateSettings(settings.copy(twoFactorRequired = it))
                            onShowToast(if (it) "2FA himoya yoqildi" else "2FA himoya o'chirildi")
                        }
                    )

                    Text("Admin parolini o'zgartirish", fontWeight = FontWeight.Bold, color = EdaInk, style = MaterialTheme.typography.bodyMedium)
                    Text("Login: admin@admin.com (telefon raqamisiz kirish)", style = MaterialTheme.typography.labelSmall, color = Color(0xFF6B6B76))

                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = {
                            newPassword = it
                            passError = null
                        },
                        label = { Text("Yangi parol") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = {
                            confirmPassword = it
                            passError = null
                        },
                        label = { Text("Yangi parolni tasdiqlang") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (passError != null) {
                        Text(passError!!, color = EdaRed, style = MaterialTheme.typography.bodySmall)
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = EdaInk,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                val cleanNew = newPassword.trim()
                                val cleanConfirm = confirmPassword.trim()
                                when {
                                    cleanNew.length < 4 -> passError = "Parol kamida 4 ta belgidan iborat bo'lsin"
                                    cleanNew != cleanConfirm -> passError = "Parollar bir xil emas"
                                    else -> {
                                        onChangeAdminPassword(cleanNew)
                                        newPassword = ""
                                        confirmPassword = ""
                                        passError = null
                                        onShowToast("Admin paroli yangilandi!")
                                    }
                                }
                            }
                            .testTag("admin_change_password_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("Parolni yangilash", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFFFEBEE),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onExitAdmin)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = EdaRed, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Admin paneldan chiqish", color = EdaRed, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, color = EdaInk, style = MaterialTheme.typography.bodyMedium)
            Text(subtitle, color = Color(0xFF6B6B76), style = MaterialTheme.typography.labelSmall)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = EdaInk, checkedTrackColor = EdaYellow)
        )
    }
}

@Composable
fun AdminRestaurantPanelsSection(
    vendors: List<Vendor>,
    orders: List<CustomerOrderDoc>,
    closedVendorIds: Set<String>,
    selectedVendorId: String?,
    onSelectVendor: (String?) -> Unit,
    onToggleVendorOpen: (String) -> Unit,
    onAcceptOrder: (String) -> Unit,
    onHandToCourier: (String) -> Unit,
    onMarkDelivered: (String) -> Unit
) {
    val activeVendor = vendors.firstOrNull { it.id == selectedVendorId }
    if (activeVendor != null) {
        BackHandler { onSelectVendor(null) }
        RestaurantOrderWorkspace(
            vendor = activeVendor,
            isOpen = activeVendor.id !in closedVendorIds,
            orders = orders.filter { it.restaurantId == activeVendor.id },
            onBack = { onSelectVendor(null) },
            onToggleOpen = { onToggleVendorOpen(activeVendor.id) },
            onAcceptOrder = onAcceptOrder,
            onHandToCourier = onHandToCourier,
            onMarkDelivered = onMarkDelivered
        )
        return
    }

    val panelVendors = vendors.take(6)
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = EdaYellow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Restaurant, contentDescription = null, tint = EdaInk, modifier = Modifier.size(26.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("Restoran panellari (${panelVendors.size} ta)", fontWeight = FontWeight.ExtraBold, color = EdaInk, fontSize = 15.sp)
                        Text("Har bir restoran o'z paneliga kirib zakazni qabul qiladi va kuryerga beradi", style = MaterialTheme.typography.labelSmall, color = EdaInk.copy(alpha = 0.8f))
                    }
                }
            }
        }

        if (panelVendors.isEmpty()) {
            item {
                Surface(shape = RoundedCornerShape(18.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(48.dp).clip(CircleShape).background(Color(0xFFF5F5F7))
                        ) {
                            Icon(Icons.Rounded.Restaurant, contentDescription = null, tint = Color(0xFF8C8C96))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Hozircha restoranlar yo'q", color = Color(0xFF6B6B76), fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        items(panelVendors, key = { it.id }) { vendor ->
            val vOrders = orders.filter { it.restaurantId == vendor.id }
            val newCount = vOrders.count { it.stage == OrderStage.CONFIRMED.name }
            val prepCount = vOrders.count { it.stage == OrderStage.PREPARING.name }
            val handedCount = vOrders.count { it.stage == OrderStage.COURIER_ON_WAY.name || it.stage == OrderStage.ARRIVING.name }
            val isOpen = vendor.id !in closedVendorIds

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                shadowElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onSelectVendor(vendor.id) }
                    .testTag("admin_restaurant_panel_${vendor.id}")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncMediaImage(
                        imageUri = vendor.heroImageUri,
                        fallbackResId = vendor.heroImageRes,
                        contentDescription = vendor.name,
                        modifier = Modifier
                            .size(60.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(vendor.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = EdaInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isOpen) Color(0xFFE6F7EC) else Color(0xFFFFEBEE)
                            ) {
                                Text(
                                    text = if (isOpen) "Ochiq" else "Yopiq",
                                    color = if (isOpen) EdaGreen else EdaRed,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFFFFA000), modifier = Modifier.size(14.dp))
                                Text(" ${vendor.rating}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF4A4A55))
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = Color(0xFF6B6B76), modifier = Modifier.size(13.dp))
                                Text(" ${vendor.etaMin}-${vendor.etaMax} daq", style = MaterialTheme.typography.labelSmall, color = Color(0xFF6B6B76))
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MiniCountChip("Yangi: $newCount", Color(0xFFFEF3C7), Color(0xFFB45309))
                            MiniCountChip("Tayyor: $prepCount", Color(0xFFDBEAFE), Color(0xFF1D4ED8))
                            MiniCountChip("Kuryer: $handedCount", Color(0xFFE6F7EC), EdaGreen)
                        }
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Kirish", tint = Color(0xFF6B6B76))
                }
            }
        }
    }
}

@Composable
private fun MiniCountChip(text: String, bg: Color, fg: Color) {
    Surface(shape = RoundedCornerShape(8.dp), color = bg) {
        Text(
            text = text,
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

private enum class RestOrderFilter(val label: String) {
    NEW("Yangi"),
    PREP("Tayyorlanmoqda"),
    COURIER("Kuryerga berildi"),
    ALL("Barchasi")
}

@Composable
private fun RestaurantOrderWorkspace(
    vendor: Vendor,
    isOpen: Boolean,
    orders: List<CustomerOrderDoc>,
    onBack: () -> Unit,
    onToggleOpen: () -> Unit,
    onAcceptOrder: (String) -> Unit,
    onHandToCourier: (String) -> Unit,
    onMarkDelivered: (String) -> Unit
) {
    var filter by remember { mutableStateOf(RestOrderFilter.ALL) }
    val visibleOrders = remember(orders, filter) {
        when (filter) {
            RestOrderFilter.NEW -> orders.filter { it.stage == OrderStage.CONFIRMED.name }
            RestOrderFilter.PREP -> orders.filter { it.stage == OrderStage.PREPARING.name }
            RestOrderFilter.COURIER -> orders.filter {
                it.stage == OrderStage.COURIER_ON_WAY.name ||
                    it.stage == OrderStage.ARRIVING.name ||
                    it.stage == OrderStage.DELIVERED.name
            }
            RestOrderFilter.ALL -> orders
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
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
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Orqaga", tint = EdaInk)
                            }
                            Column {
                                Text(vendor.name, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = EdaInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Restoran shaxsiy paneli", style = MaterialTheme.typography.labelSmall, color = Color(0xFF6B6B76))
                            }
                        }
                        Switch(
                            checked = isOpen,
                            onCheckedChange = { onToggleOpen() },
                            colors = SwitchDefaults.colors(checkedThumbColor = EdaInk, checkedTrackColor = EdaYellow)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(RestOrderFilter.entries) { f ->
                            val selected = f == filter
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) EdaInk else Color(0xFFF2F2F5),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { filter = f }
                            ) {
                                Text(
                                    text = f.label,
                                    color = if (selected) Color.White else EdaInk,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (visibleOrders.isEmpty()) {
            item {
                Surface(shape = RoundedCornerShape(18.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(48.dp).clip(CircleShape).background(Color(0xFFF5F5F7))
                        ) {
                            Icon(Icons.Rounded.Restaurant, contentDescription = null, tint = Color(0xFF8C8C96))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Bu bo'limda hozircha zakaz yo'q", color = Color(0xFF6B6B76), fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        items(visibleOrders, key = { it.id }) { order ->
            val stage = enumValues<OrderStage>().firstOrNull { it.name == order.stage } ?: OrderStage.CONFIRMED
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("#${order.id.takeLast(6).uppercase()} • ${order.userName}", fontWeight = FontWeight.ExtraBold, color = EdaInk)
                        Text(formatSum(order.totalAmount), fontWeight = FontWeight.ExtraBold, color = EdaGreen)
                    }
                    Text(order.itemsSummary, style = MaterialTheme.typography.bodySmall, color = Color(0xFF3F3F4A))
                    Text("${order.userPhone} • ${order.addressLabel}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF6B6B76))

                    when (stage) {
                        OrderStage.CONFIRMED -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = EdaYellow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onAcceptOrder(order.id) }
                                    .testTag("restaurant_accept_order_${order.id}")
                            ) {
                                Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EdaInk, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Zakazni qabul qilish", color = EdaInk, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }

                        OrderStage.PREPARING -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = EdaInk,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onHandToCourier(order.id) }
                                    .testTag("restaurant_hand_courier_${order.id}")
                            ) {
                                Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.DeliveryDining, contentDescription = null, tint = EdaYellow, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Tayyor • Kuryerga berish", color = Color.White, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }

                        OrderStage.COURIER_ON_WAY, OrderStage.ARRIVING -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(shape = RoundedCornerShape(50), color = Color(0xFFE6F7EC)) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.DeliveryDining, contentDescription = null, tint = EdaGreen, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Kuryerga berildi", color = EdaGreen, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFF2F2F5),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onMarkDelivered(order.id) }
                                ) {
                                    Text("Yetkazildi", color = EdaInk, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                                }
                            }
                        }

                        OrderStage.DELIVERED -> {
                            Surface(shape = RoundedCornerShape(50), color = Color(0xFFE6F7EC)) {
                                Text("Yakunlangan ✓", color = EdaGreen, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
