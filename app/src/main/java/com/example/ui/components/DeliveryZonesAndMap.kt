package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.Vendor
import com.example.location.LocationHelper
import com.example.location.WorldGeocoder
import com.example.location.WorldPlaceResult
import com.example.ui.theme.EdaGreen
import com.example.ui.theme.EdaGreenSoft
import com.example.ui.theme.EdaInk
import com.example.ui.theme.EdaRed
import com.example.ui.theme.EdaYellow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class DeliveryZone(
    val id: String,
    val name: String,
    val fullAddress: String,
    val lat: Double,
    val lon: Double,
    val radiusKm: Int = 35,
    val enabled: Boolean = true
)

object DeliveryZoneCatalog {

    val defaultZones: List<DeliveryZone> = listOf(
        DeliveryZone(
            id = "zone_tashkent",
            name = "Toshkent",
            fullAddress = "O'zbekiston, Toshkent shahri va tumanlari",
            lat = 41.2995,
            lon = 69.2401,
            radiusKm = 35,
            enabled = true
        )
    )

    val radiusOptionsKm: List<Int> = listOf(10, 25, 50, 150, 500, 1000)

    private fun normalize(text: String): String {
        return text.lowercase()
            .replace("ʻ", "'")
            .replace("ʼ", "'")
            .replace("’", "'")
            .replace("‘", "'")
            .replace("`", "'")
            .replace("'", "")
    }

    fun isAddressServiceable(
        label: String,
        street: String,
        lat: Double?,
        lon: Double?,
        zones: List<DeliveryZone>
    ): Boolean {
        val activeZones = zones.filter { it.enabled }
        if (activeZones.isEmpty()) return false

        // 1. Exact geographic radius check when real GPS/map coordinates are present
        if (lat != null && lon != null) {
            return activeZones.any { z ->
                WorldGeocoder.haversineKm(lat, lon, z.lat, z.lon) <= z.radiusKm.toDouble()
            }
        }

        // 2. Name matching fallback when only text address is available
        val combined = normalize("$label $street")
        if (combined.isBlank()) return false
        return activeZones.any { z ->
            val zoneName = normalize(z.name)
            val zoneFull = normalize(z.fullAddress)
            (zoneName.isNotBlank() && combined.contains(zoneName)) ||
                (zoneName.contains("toshkent") && (combined.contains("tashkent") || combined.contains("ташкент") || combined.contains("chilonzor") || combined.contains("yunusobod") || combined.contains("mirzo ulugbek") || combined.contains("yakkasaroy") || combined.contains("shayxontohur") || combined.contains("sergeli") || combined.contains("olmazor") || combined.contains("mirobod") || combined.contains("uchtepa") || combined.contains("yashnobod") || combined.contains("bektemir") || combined.contains("yangihayot"))) ||
                (zoneFull.contains("samarqand") && combined.contains("samarkand"))
        }
    }

    fun serializeZones(zones: List<DeliveryZone>): String {
        val arr = JSONArray()
        zones.forEach { z ->
            arr.put(
                JSONObject()
                    .put("id", z.id)
                    .put("name", z.name)
                    .put("fullAddress", z.fullAddress)
                    .put("lat", z.lat)
                    .put("lon", z.lon)
                    .put("radiusKm", z.radiusKm)
                    .put("enabled", z.enabled)
            )
        }
        return arr.toString()
    }

    fun deserializeZones(raw: String?): List<DeliveryZone> {
        if (raw == null) return defaultZones
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val id = o.optString("id").ifBlank { "z_$i" }
                    val name = o.optString("name").ifBlank { "Hudud" }
                    val full = o.optString("fullAddress").ifBlank { name }
                    val lat = o.optDouble("lat", Double.NaN)
                    val lon = o.optDouble("lon", Double.NaN)
                    if (!lat.isNaN() && !lon.isNaN()) {
                        add(
                            DeliveryZone(
                                id = id,
                                name = name,
                                fullAddress = full,
                                lat = lat,
                                lon = lon,
                                radiusKm = o.optInt("radiusKm", 35).coerceIn(5, 2500),
                                enabled = o.optBoolean("enabled", true)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(defaultZones)
    }
}

@Composable
fun InteractiveAddressMapDialog(
    currentLabel: String,
    currentStreet: String,
    currentLat: Double?,
    currentLon: Double?,
    deliveryZones: List<DeliveryZone>,
    onConfirmAddress: (label: String, street: String, lat: Double, lon: Double) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current

    val initialZone = remember(deliveryZones) { deliveryZones.firstOrNull { it.enabled } ?: deliveryZones.firstOrNull() }
    var pinLat by remember { mutableDoubleStateOf(currentLat ?: initialZone?.lat ?: 41.2995) }
    var pinLon by remember { mutableDoubleStateOf(currentLon ?: initialZone?.lon ?: 69.2401) }
    var centerLat by remember { mutableDoubleStateOf(pinLat) }
    var centerLon by remember { mutableDoubleStateOf(pinLon) }
    var mapZoom by remember { mutableIntStateOf(if (currentLat != null) 12 else 5) }
    var flyKey by remember { mutableIntStateOf(0) }

    var selectedLabel by remember { mutableStateOf(currentLabel.ifBlank { initialZone?.name ?: "Manzil" }) }
    var selectedStreet by remember { mutableStateOf(currentStreet.ifBlank { initialZone?.fullAddress ?: "Xaritadan joy tanlang" }) }

    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<WorldPlaceResult>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var isResolving by remember { mutableStateOf(false) }
    var isLocating by remember { mutableStateOf(false) }
    var gpsHint by remember { mutableStateOf<String?>(null) }

    val isServiceable = remember(selectedLabel, selectedStreet, pinLat, pinLon, deliveryZones) {
        DeliveryZoneCatalog.isAddressServiceable(selectedLabel, selectedStreet, pinLat, pinLon, deliveryZones)
    }

    val runSearch = {
        val q = searchQuery.trim()
        if (q.length >= 2) {
            keyboard?.hide()
            isSearching = true
            gpsHint = null
            scope.launch {
                val res = WorldGeocoder.searchPlaces(context, q)
                isSearching = false
                searchResults = res
                if (res.isEmpty()) gpsHint = "Hech narsa topilmadi — boshqa nom yozing"
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 14.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(EdaYellow)
                        ) {
                            Icon(Icons.Rounded.Public, contentDescription = null, tint = EdaInk)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Dunyo xaritasidan manzil tanlang", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = EdaInk)
                            Text("Istalgan davlat, shahar yoki ko'chani tanlang", style = MaterialTheme.typography.labelSmall, color = Color(0xFF6B6B76))
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Yopish", tint = EdaInk)
                    }
                }

                // Worldwide search box
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = {
                            searchQuery = it
                            if (it.isBlank()) searchResults = emptyList()
                        },
                        placeholder = { Text("Davlat, shahar, tuman yoki ko'cha...", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = EdaInk) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { runSearch() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EdaInk,
                            unfocusedBorderColor = Color(0xFFDCDCE2)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("world_map_search_input")
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = EdaInk,
                        modifier = Modifier
                            .height(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { runSearch() }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                            if (isSearching) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = EdaYellow)
                            } else {
                                Text("Qidirish", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                // Search results dropdown
                if (searchResults.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFF7F7FA),
                        border = BorderStroke(1.dp, Color(0xFFE0E0E8)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .heightIn(max = 170.dp)
                    ) {
                        LazyColumn {
                            items(searchResults) { place ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            pinLat = place.lat
                                            pinLon = place.lon
                                            centerLat = place.lat
                                            centerLon = place.lon
                                            mapZoom = 12
                                            flyKey++
                                            selectedLabel = place.shortName
                                            selectedStreet = place.displayName
                                            searchResults = emptyList()
                                            gpsHint = null
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Text(place.shortName, fontWeight = FontWeight.Bold, color = EdaInk, style = MaterialTheme.typography.bodyMedium)
                                    Text(place.displayName, style = MaterialTheme.typography.labelSmall, color = Color(0xFF6B6B76), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                HorizontalDivider(color = Color(0xFFE8E8EE))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Real Full-World Interactive OpenStreetMap
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, Color(0xFFD5DCE2), RoundedCornerShape(18.dp))
                ) {
                    WorldSlippyMapView(
                        centerLat = centerLat,
                        centerLon = centerLon,
                        zoom = mapZoom,
                        pinLat = pinLat,
                        pinLon = pinLon,
                        pinColorHex = if (isServiceable) "#16A34A" else "#E53935",
                        zones = deliveryZones,
                        flyToRequestKey = flyKey,
                        onMapTap = { lat, lon ->
                            pinLat = lat
                            pinLon = lon
                            isResolving = true
                            gpsHint = null
                            scope.launch {
                                val (lbl, full) = WorldGeocoder.reverseGeocode(context, lat, lon)
                                selectedLabel = lbl
                                selectedStreet = full
                                isResolving = false
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    // GPS Button
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp)
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(enabled = !isLocating) {
                                if (!LocationHelper.isLocationEnabled(context)) {
                                    gpsHint = "GPS o'chirilgan — iltimos joylashuvni yoqing"
                                    LocationHelper.openLocationSettings(context)
                                    return@clickable
                                }
                                if (!LocationHelper.hasLocationPermission(context)) {
                                    gpsHint = "GPS ruxsati berilmagan — xaritadan tanlang"
                                    return@clickable
                                }
                                isLocating = true
                                gpsHint = null
                                scope.launch {
                                    val detected = LocationHelper.fetchCurrentLocationWithCoords(context)
                                    isLocating = false
                                    if (detected != null) {
                                        pinLat = detected.lat
                                        pinLon = detected.lon
                                        centerLat = detected.lat
                                        centerLon = detected.lon
                                        mapZoom = 14
                                        flyKey++
                                        selectedLabel = detected.label
                                        selectedStreet = detected.street
                                    } else {
                                        gpsHint = "Joylashuvni aniqlab bo'lmadi — xaritadan bosing"
                                    }
                                }
                            }
                            .testTag("map_picker_gps_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isLocating) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = EdaInk)
                            } else {
                                Icon(Icons.Rounded.MyLocation, contentDescription = "GPS orqali aniqlash", tint = EdaInk)
                            }
                        }
                    }
                }

                // Bottom selected address card + Confirm
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (gpsHint != null) {
                        Text(gpsHint!!, style = MaterialTheme.typography.labelSmall, color = EdaRed)
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isServiceable) EdaGreenSoft else Color(0xFFFFEBEE),
                        border = BorderStroke(1.dp, if (isServiceable) EdaGreen.copy(alpha = 0.4f) else EdaRed.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isResolving) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = EdaInk)
                            } else {
                                Icon(
                                    imageVector = if (isServiceable) Icons.Rounded.CheckCircle else Icons.Rounded.LocationOff,
                                    contentDescription = null,
                                    tint = if (isServiceable) EdaGreen else EdaRed,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isResolving) "Manzil aniqlanmoqda..." else selectedLabel,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = EdaInk,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = selectedStreet,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF4A4A55),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isServiceable) "Bu manzilga yetkazib berish mavjud"
                                    else "Siz joylashgan manzilga hali buyurtmalar bormaydi",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isServiceable) EdaGreen else EdaRed
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = EdaYellow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                onConfirmAddress(selectedLabel, selectedStreet, pinLat, pinLon)
                                onDismiss()
                            }
                            .testTag("map_picker_confirm_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("Manzilni tasdiqlash", color = EdaInk, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminDeliveryZonesMapDialog(
    deliveryZones: List<DeliveryZone>,
    onSave: (List<DeliveryZone>) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current

    var draftZones by remember(deliveryZones) { mutableStateOf(deliveryZones) }
    val firstZone = remember { deliveryZones.firstOrNull() }
    var centerLat by remember { mutableDoubleStateOf(firstZone?.lat ?: 40.0) }
    var centerLon by remember { mutableDoubleStateOf(firstZone?.lon ?: 64.0) }
    var mapZoom by remember { mutableIntStateOf(if (firstZone != null) 4 else 2) }
    var flyKey by remember { mutableIntStateOf(0) }

    var pinLat by remember { mutableDoubleStateOf(firstZone?.lat ?: 41.2995) }
    var pinLon by remember { mutableDoubleStateOf(firstZone?.lon ?: 69.2401) }
    var pickedName by remember { mutableStateOf(firstZone?.name ?: "Toshkent") }
    var pickedFull by remember { mutableStateOf(firstZone?.fullAddress ?: "Xaritaga bosing yoki davlat/shahar qidiring") }
    var selectedRadius by remember { mutableIntStateOf(50) }

    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<WorldPlaceResult>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var isResolving by remember { mutableStateOf(false) }

    val runSearch = {
        val q = searchQuery.trim()
        if (q.length >= 2) {
            keyboard?.hide()
            isSearching = true
            scope.launch {
                searchResults = WorldGeocoder.searchPlaces(context, q)
                isSearching = false
            }
        }
    }

    val activeCount = draftZones.count { it.enabled }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 14.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Yetkazish hududlari (Butun dunyo)", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = EdaInk)
                        Text(
                            text = "Faol: $activeCount / ${draftZones.size} ta hudud • Istalgan davlat yoki shaharni qo'shing",
                            style = MaterialTheme.typography.labelSmall,
                            color = EdaGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Yopish", tint = EdaInk)
                    }
                }

                // Search bar for any country/city/district in the world
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = {
                            searchQuery = it
                            if (it.isBlank()) searchResults = emptyList()
                        },
                        placeholder = { Text("Istalgan davlat, shahar, tuman qidiring...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = EdaInk) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { runSearch() }),
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = EdaInk,
                        modifier = Modifier
                            .height(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { runSearch() }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                            if (isSearching) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = EdaYellow)
                            } else {
                                Text("Topish", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                if (searchResults.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFF7F7FA),
                        border = BorderStroke(1.dp, Color(0xFFE0E0E8)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .heightIn(max = 145.dp)
                    ) {
                        LazyColumn {
                            items(searchResults) { place ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            pinLat = place.lat
                                            pinLon = place.lon
                                            centerLat = place.lat
                                            centerLon = place.lon
                                            mapZoom = 7
                                            flyKey++
                                            pickedName = place.shortName
                                            pickedFull = place.displayName
                                            searchResults = emptyList()
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(place.shortName, fontWeight = FontWeight.Bold, color = EdaInk, style = MaterialTheme.typography.bodyMedium)
                                    Text(place.displayName, style = MaterialTheme.typography.labelSmall, color = Color(0xFF6B6B76), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                HorizontalDivider(color = Color(0xFFE8E8EE))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Real Full-World Map
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, Color(0xFFD5DCE2), RoundedCornerShape(18.dp))
                ) {
                    WorldSlippyMapView(
                        centerLat = centerLat,
                        centerLon = centerLon,
                        zoom = mapZoom,
                        pinLat = pinLat,
                        pinLon = pinLon,
                        pinColorHex = "#1D1D22",
                        zones = draftZones,
                        flyToRequestKey = flyKey,
                        onMapTap = { lat, lon ->
                            pinLat = lat
                            pinLon = lon
                            isResolving = true
                            scope.launch {
                                val (lbl, full) = WorldGeocoder.reverseGeocode(context, lat, lon)
                                pickedName = lbl
                                pickedFull = full
                                isResolving = false
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Add Selected Map Point as Delivery Zone
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isResolving) "Aniqlanmoqda..." else "Tanlangan joy: $pickedName",
                                fontWeight = FontWeight.Bold,
                                color = EdaInk,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Radiusni tanlang (km):",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF6B6B76)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = EdaGreen,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    val newZone = DeliveryZone(
                                        id = "z_${UUID.randomUUID().toString().take(8)}",
                                        name = pickedName.ifBlank { "Hudud" },
                                        fullAddress = pickedFull.ifBlank { pickedName },
                                        lat = pinLat,
                                        lon = pinLon,
                                        radiusKm = selectedRadius,
                                        enabled = true
                                    )
                                    draftZones = listOf(newZone) + draftZones.filterNot {
                                        WorldGeocoder.haversineKm(it.lat, it.lon, pinLat, pinLon) < 2.0
                                    }
                                }
                                .testTag("admin_add_zone_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.AddLocationAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Qo'shish", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(DeliveryZoneCatalog.radiusOptionsKm) { r ->
                            val active = selectedRadius == r
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (active) EdaInk else Color(0xFFF0F0F5),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { selectedRadius = r }
                            ) {
                                Text(
                                    text = "$r km",
                                    color = if (active) Color.White else EdaInk,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    // Active & Saved World Zones Checklist (pitichka)
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        if (draftZones.isEmpty()) {
                            item {
                                Text(
                                    text = "Hali birorta hudud qo'shilmagan. Xaritadan bosing yoki qidiring.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF777782),
                                    modifier = Modifier.padding(vertical = 10.dp)
                                )
                            }
                        }
                        items(draftZones, key = { it.id }) { zone ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        centerLat = zone.lat
                                        centerLon = zone.lon
                                        pinLat = zone.lat
                                        pinLon = zone.lon
                                        mapZoom = if (zone.radiusKm >= 300) 4 else if (zone.radiusKm >= 100) 6 else 9
                                        flyKey++
                                    }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = zone.enabled,
                                    onCheckedChange = { checked ->
                                        draftZones = draftZones.map { if (it.id == zone.id) it.copy(enabled = checked) else it }
                                    },
                                    colors = CheckboxDefaults.colors(checkedColor = EdaGreen, checkmarkColor = Color.White)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${zone.name} (${zone.radiusKm} km)",
                                        fontWeight = FontWeight.Bold,
                                        color = EdaInk,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (zone.enabled) "Buyurtma boradi • ${zone.fullAddress}" else "Vaqtincha o'chirilgan",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (zone.enabled) EdaGreen else Color(0xFF8A8A95),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { draftZones = draftZones.filterNot { it.id == zone.id } }
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "O'chirish", tint = EdaRed, modifier = Modifier.size(18.dp))
                                }
                            }
                            HorizontalDivider(color = Color(0xFFF0F0F4))
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = EdaYellow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                onSave(draftZones)
                                onDismiss()
                            }
                            .testTag("admin_save_zones_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("Hududlarni saqlash", color = EdaInk, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ServiceUnavailableBannerCard(
    currentAddressLabel: String,
    currentAddressStreet: String,
    onChangeAddressClick: () -> Unit,
    onSwitchToPickupClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFFFFF5F5),
        border = BorderStroke(1.dp, EdaRed.copy(alpha = 0.25f)),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFFE4E6))
            ) {
                Icon(Icons.Rounded.LocationOff, contentDescription = null, tint = EdaRed, modifier = Modifier.size(34.dp))
            }
            Text(
                text = "Siz joylashgan manzilga hali buyurtmalar bormaydi",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = EdaInk,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Tanlangan manzil: $currentAddressLabel\n$currentAddressStreet\n\nIltimos, yetkazib berish mavjud bo'lgan boshqa manzilni xaritadan tanlang yoki o'zingiz borib oling.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF5A5A66),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = EdaYellow,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onChangeAddressClick)
                    .testTag("service_unavailable_change_address_btn")
            ) {
                Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Map, contentDescription = null, tint = EdaInk, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Xaritadan manzil tanlash", color = EdaInk, fontWeight = FontWeight.ExtraBold)
                }
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = EdaInk,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onSwitchToPickupClick)
                    .testTag("service_unavailable_pickup_btn")
            ) {
                Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.DirectionsWalk, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("O'zim olib ketaman", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun PickupLocationMapDialog(
    vendor: Vendor,
    supportPhone: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var lat by remember { mutableDoubleStateOf(41.3111) }
    var lon by remember { mutableDoubleStateOf(69.2797) }
    var flyKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(vendor.address) {
        val found = WorldGeocoder.searchPlaces(context, vendor.address, limit = 1).firstOrNull()
        if (found != null) {
            lat = found.lat
            lon = found.lon
            flyKey++
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(EdaYellow)
                        ) {
                            Icon(Icons.Rounded.Storefront, contentDescription = null, tint = EdaInk)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Olib ketish manzili", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = EdaInk)
                            Text(vendor.name, style = MaterialTheme.typography.labelSmall, color = Color(0xFF6B6B76))
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Yopish", tint = EdaInk)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(270.dp)
                        .padding(horizontal = 14.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, Color(0xFFD5DCE2), RoundedCornerShape(18.dp))
                ) {
                    WorldSlippyMapView(
                        centerLat = lat,
                        centerLon = lon,
                        zoom = 14,
                        pinLat = lat,
                        pinLon = lon,
                        pinColorHex = "#E53935",
                        flyToRequestKey = flyKey,
                        onMapTap = { _, _ -> },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = EdaGreen, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(vendor.address, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = EdaInk)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = Color(0xFF6B6B76), modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Ish vaqti: ${vendor.workingHours} • Tayyor bo'ladi: ${vendor.etaMin}–${vendor.etaMax} daq", style = MaterialTheme.typography.bodySmall, color = Color(0xFF4A4A55))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Phone, contentDescription = null, tint = Color(0xFF6B6B76), modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Aloqa: $supportPhone", style = MaterialTheme.typography.bodySmall, color = Color(0xFF4A4A55))
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = EdaYellow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onDismiss)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("Tushunarli", color = EdaInk, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}
