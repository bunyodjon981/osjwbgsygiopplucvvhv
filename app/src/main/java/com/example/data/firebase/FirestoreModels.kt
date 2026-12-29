package com.example.data.firebase

import androidx.annotation.Keep
import com.example.R
import com.example.data.model.MenuItem
import com.example.data.model.OrderRecord
import com.example.data.model.OrderStage
import com.example.data.model.Vendor
import com.example.data.model.VendorType
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

const val ADMIN_OWNER_EMAIL = "bunyodjon888umaraliyev@gmail.com"

@Keep
@IgnoreExtraProperties
data class AdminConfigDoc(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val claimedAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminRecordDoc(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val isPrimary: Boolean = false,
    val addedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val addressLabel: String = "",
    val addressStreet: String = "",
    val addressLat: Double? = null,
    val addressLon: Double? = null,
    val languageCode: String? = null,
    val favoriteIds: List<String> = emptyList(),
    val onboardingComplete: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RestaurantDoc(
    @DocumentId val id: String = "",
    val name: String = "",
    val cuisine: String = "",
    val categoryIds: List<String> = emptyList(),
    val rating: Double = 4.8,
    val reviewCount: Int = 0,
    val etaMin: Int = 20,
    val etaMax: Int = 30,
    val distanceKm: String = "1.0 km",
    val deliveryFee: Int = 0,
    val freeDeliveryFrom: Int = 60000,
    val minOrder: Int = 25000,
    val discountPercent: Int? = null,
    val promoBadgeAmount: String? = null,
    val promoBadgeCode: String? = null,
    val promoText: String? = null,
    val badgeText: String? = null,
    val open247: Boolean = false,
    val hasPickup: Boolean = true,
    val ultima: Boolean = false,
    val address: String = "",
    val workingHours: String = "09:00 – 23:00",
    val imageKey: String = "burger",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DishDoc(
    @DocumentId val id: String = "",
    val restaurantId: String = "",
    val category: String = "Asosiy",
    val name: String = "",
    val description: String = "",
    val price: Int = 0,
    val oldPrice: Int? = null,
    val weight: String = "300 g",
    val calories: String = "450 kkal",
    val imageKey: String = "burger",
    val popular: Boolean = false,
    val likePercent: Int = 95,
    val likeCount: Int = 100,
    val imageUrls: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PromoCodeDoc(
    @DocumentId val id: String = "",
    val code: String = "",
    val title: String = "",
    val description: String = "",
    val discountType: String = "FIXED",
    val discountValue: Int = 0,
    val minOrder: Int = 0,
    val active: Boolean = true,
    val showPopup: Boolean = true,
    val imageUrl: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BroadcastNotificationDoc(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val promoCode: String? = null,
    val targetSegment: String = "ALL",
    val createdBy: String = "",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomerOrderDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userPhone: String = "",
    val restaurantId: String = "",
    val restaurantName: String = "",
    val imageKey: String = "burger",
    val itemsSummary: String = "",
    val itemsCount: Int = 1,
    val totalAmount: Int = 0,
    val addressLabel: String = "",
    val paymentLabel: String = "",
    val stage: String = "CONFIRMED",
    val userRating: Int = 0,
    val active: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BotConfigDoc(
    @DocumentId val id: String = "",
    val botToken: String = "",
    val botUsername: String = "",
    val enabled: Boolean = false,
    val updatedBy: String = "",
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StoreConfigDoc(
    @DocumentId val id: String = "",
    val deliveryZonesJson: String = "[]",
    val closedVendorIds: List<String> = emptyList(),
    val supportPhone: String = "",
    val serviceFeePercent: Int = 0,
    val minOrderDefault: Int = 0,
    val pickupAddress: String = "",
    val pickupHours: String = "",
    val pickupPhone: String = "",
    val pickupInstructions: String = "",
    val updatedBy: String = "",
    val updatedAt: Timestamp? = null
)

fun imageKeyToRes(key: String): Int = 0

fun resToImageKey(resId: Int): String = ""

private fun extractUriOrNull(key: String): String? =
    key.takeIf { it.startsWith("file://") || it.startsWith("content://") || it.startsWith("http://") || it.startsWith("https://") }

fun DishDoc.toMenuItem(): MenuItem {
    val combinedUris = (imageUrls + listOfNotNull(extractUriOrNull(imageKey))).distinct()
    return MenuItem(
        id = id,
        vendorId = restaurantId,
        category = category,
        name = name,
        description = description,
        price = price,
        oldPrice = oldPrice,
        weight = weight,
        calories = calories,
        imageRes = imageKeyToRes(imageKey),
        isPopular = popular,
        likePercent = likePercent,
        likeCount = likeCount,
        imageUris = combinedUris
    )
}

fun RestaurantDoc.toVendor(dishes: List<MenuItem>): Vendor {
    val isStoreType = categoryIds.any {
        val c = it.lowercase()
        c == "store" || c == "grocery" || c == "pharmacy" || c == "market" || c == "dorixona"
    }
    return Vendor(
        id = id,
        name = name,
        type = if (isStoreType) VendorType.STORE else VendorType.RESTAURANT,
        cuisine = cuisine,
        categoryIds = categoryIds,
        rating = rating,
        reviewCount = reviewCount,
    etaMin = etaMin,
    etaMax = etaMax,
    distanceKm = distanceKm,
    deliveryFee = deliveryFee,
    freeDeliveryFrom = freeDeliveryFrom,
    minOrder = minOrder,
    discountPercent = discountPercent,
    promoBadgeAmount = promoBadgeAmount,
    promoBadgeCode = promoBadgeCode,
    promoText = promoText,
    isOpen247 = open247,
    hasPickup = hasPickup,
    address = address,
    workingHours = workingHours,
    heroImageRes = imageKeyToRes(imageKey),
    heroImageUri = extractUriOrNull(imageKey),
    badgeText = badgeText,
    menu = dishes
)
}

fun CustomerOrderDoc.toOrderRecord(): OrderRecord {
    val parsedStage = enumValues<OrderStage>().firstOrNull { it.name == stage } ?: OrderStage.CONFIRMED
    return OrderRecord(
        id = id,
        vendorId = restaurantId,
        vendorName = restaurantName,
        vendorImageRes = imageKeyToRes(imageKey),
        itemsSummary = itemsSummary,
        itemsCount = itemsCount,
        totalAmount = totalAmount,
        addressLabel = addressLabel,
        paymentLabel = paymentLabel,
        stage = parsedStage,
        createdAt = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        userRating = userRating,
        isActive = active && parsedStage != OrderStage.DELIVERED
    )
}
