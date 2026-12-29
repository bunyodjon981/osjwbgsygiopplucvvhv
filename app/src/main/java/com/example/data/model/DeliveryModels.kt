package com.example.data.model

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class VendorType {
    RESTAURANT,
    STORE
}

enum class OrderMode {
    ORDER,
    PICKUP
}

enum class FilterTag(val label: String) {
    PROMO("Aksiyalar"),
    ULTIMA("Ultima"),
    TOP("Top"),
    PICKUP("Olib ketish"),
    FREE_DELIVERY("Bepul yetkazish"),
    OPEN_24_7("24/7")
}

enum class OrderStage(
    val stepIndex: Int,
    val title: String,
    val subtitle: String,
    val etaMinutes: Int
) {
    CONFIRMED(
        stepIndex = 0,
        title = "Buyurtma qabul qilindi",
        subtitle = "Restoran buyurtmangizni tasdiqladi",
        etaMinutes = 28
    ),
    PREPARING(
        stepIndex = 1,
        title = "Tayyorlanmoqda",
        subtitle = "Oshpazlar taomlaringizni issiq holda tayyorlamoqda",
        etaMinutes = 21
    ),
    COURIER_ON_WAY(
        stepIndex = 2,
        title = "Kuryer yo'lga chiqdi",
        subtitle = "Sardor M. buyurtmangizni olib siz tomon kelmoqda",
        etaMinutes = 11
    ),
    ARRIVING(
        stepIndex = 3,
        title = "Kuryer eshik oldida",
        subtitle = "Buyurtmangiz deyarli yetib keldi",
        etaMinutes = 2
    ),
    DELIVERED(
        stepIndex = 4,
        title = "Yetkazib berildi!",
        subtitle = "Yoqimli ishtaha! Боррасон xizmatidan foydalanganingiz uchun rahmat",
        etaMinutes = 0
    )
}

enum class PaymentMethod(val id: String, val label: String, val subtitle: String) {
    PAY_ON_DELIVERY("pay_on_delivery", "Buyurtmani olgandan keyin to'lov", "Naqd yoki karta orqali qabul qilishda to'lanadi"),
    CLICK_PAYME("click_payme", "Click / Payme", "Tezkor onlayn to'lov"),
    CARD("card", "Uzcard •••• 4512", "Bog'langan karta")
}

data class FoodCategory(
    val id: String,
    val name: String,
    val icon: ImageVector,
    val bgColor: Color,
    val iconTint: Color,
    @DrawableRes val imageRes: Int? = null
)

data class StoryPromo(
    val id: String,
    val title: String,
    val badge: String,
    val description: String,
    val promoCode: String?,
    @DrawableRes val imageRes: Int,
    val accentStart: Color,
    val accentEnd: Color,
    val targetVendorId: String? = null
)

data class BannerPromo(
    val id: String,
    val badgeText: String,
    val title: String,
    val subtitle: String,
    val promoCode: String,
    val bgColor: Color,
    val badgeColor: Color,
    val badgeTextColor: Color,
    val titleColor: Color,
    val subtitleColor: Color,
    val targetVendorId: String
)

data class CouponOffer(
    val id: String,
    val discountTitle: String,
    val conditionText: String,
    val code: String,
    val bgStart: Color,
    val bgEnd: Color,
    val isDarkText: Boolean = false
)

data class BrandedStoreTile(
    val id: String,
    val name: String,
    val etaLabel: String,
    val badgeText: String?,
    val bgColor: Color,
    val textColor: Color,
    val vendorId: String,
    val isPharmacy: Boolean = false
)

data class MenuOption(
    val id: String,
    val name: String,
    val extraPrice: Int
)

data class MenuOptionGroup(
    val id: String,
    val title: String,
    val isRequired: Boolean,
    val isMultiSelect: Boolean,
    val options: List<MenuOption>
)

data class MenuItem(
    val id: String,
    val vendorId: String,
    val category: String,
    val name: String,
    val description: String,
    val price: Int,
    val oldPrice: Int? = null,
    val weight: String,
    val calories: String,
    @DrawableRes val imageRes: Int,
    val isPopular: Boolean = false,
    val likePercent: Int = 94,
    val likeCount: Int = 128,
    val imageUris: List<String> = emptyList(),
    val optionGroups: List<MenuOptionGroup> = emptyList()
)

data class Vendor(
    val id: String,
    val name: String,
    val type: VendorType = VendorType.RESTAURANT,
    val cuisine: String,
    val categoryIds: List<String>,
    val rating: Double,
    val reviewCount: Int,
    val etaMin: Int,
    val etaMax: Int,
    val distanceKm: String = "1.4 km",
    val deliveryFee: Int,
    val freeDeliveryFrom: Int,
    val minOrder: Int,
    val discountPercent: Int? = null,
    val promoBadgeAmount: String? = null,
    val promoBadgeCode: String? = null,
    val promoText: String? = null,
    val closingSoonLabel: String? = null,
    val isOpen247: Boolean = false,
    val hasPickup: Boolean = true,
    val isUltima: Boolean = false,
    val address: String,
    val workingHours: String,
    @DrawableRes val heroImageRes: Int,
    val heroImageUri: String? = null,
    val badgeText: String? = null,
    val menu: List<MenuItem>
)

data class CartItem(
    val uniqueKey: String,
    val vendorId: String,
    val vendorName: String,
    val menuItemId: String,
    val name: String,
    val unitPrice: Int,
    val extraPrice: Int,
    val quantity: Int,
    val weight: String,
    val selectedOptionsLabel: String,
    @DrawableRes val imageRes: Int
) {
    val lineTotal: Int get() = (unitPrice + extraPrice) * quantity
}

data class DeliveryAddress(
    val id: String,
    val label: String,
    val street: String,
    val entrance: String = "",
    val floor: String = "",
    val apartment: String = "",
    val comment: String = ""
)

data class OrderRecord(
    val id: String,
    val vendorId: String,
    val vendorName: String,
    @DrawableRes val vendorImageRes: Int,
    val itemsSummary: String,
    val itemsCount: Int,
    val totalAmount: Int,
    val addressLabel: String,
    val paymentLabel: String,
    val stage: OrderStage,
    val createdAt: Long,
    val userRating: Int = 0,
    val isActive: Boolean = false,
    val courierName: String = "Sardor Mirzayev",
    val courierRating: Double = 4.98,
    val courierTransport: String = "Elektroskuter • Боррасон sumka",
    val rawCartSnapshot: List<CartItem> = emptyList()
)

data class ChatMessage(
    val id: String,
    val fromCourier: Boolean,
    val text: String,
    val timeLabel: String
)

enum class MainTab(val route: String) {
    HOME("home"),
    PICKUP("pickup"),
    COUPONS("coupons"),
    CART("cart")
}

sealed interface AppScreen {
    data class Tabs(val tab: MainTab = MainTab.HOME) : AppScreen
    data object Search : AppScreen
    data object Orders : AppScreen
    data object Profile : AppScreen
    data object Auth : AppScreen
    data object Onboarding : AppScreen
    data object AdminPanel : AppScreen
    data object Coupons : AppScreen
    data object Notifications : AppScreen
    data object Pharmacies : AppScreen
    data object Stores : AppScreen
    data class Restaurant(val vendorId: String) : AppScreen
    data object Checkout : AppScreen
    data class Tracking(val orderId: String) : AppScreen
    data object Favorites : AppScreen
}
