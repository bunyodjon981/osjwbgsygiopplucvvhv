package com.example.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.LocalPizza
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.material.icons.rounded.RamenDining
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.RiceBowl
import androidx.compose.material.icons.rounded.SetMeal
import androidx.compose.ui.graphics.Color
import com.example.data.model.BannerPromo
import com.example.data.model.BrandedStoreTile
import com.example.data.model.CouponOffer
import com.example.data.model.DeliveryAddress
import com.example.data.model.FoodCategory
import com.example.data.model.OrderRecord
import com.example.data.model.Vendor
import com.example.ui.theme.EdaGreen
import com.example.ui.theme.EdaGreenSoft
import com.example.ui.theme.EdaLavenderSoft
import com.example.ui.theme.EdaPeachSoft
import com.example.ui.theme.EdaPinkSoft
import com.example.ui.theme.EdaRed
import com.example.ui.theme.EdaRedSoft
import com.example.ui.theme.EdaYellowSoft

/**
 * Clean catalog definitions without demo restaurants, demo orders, demo photos, or fake promos.
 * All operational data is created in the Admin Panel and stored in Firebase Firestore.
 */
object CatalogData {

    val categories: List<FoodCategory> = listOf(
        FoodCategory("burger", "Burgerlar", Icons.Rounded.LunchDining, EdaPeachSoft, Color(0xFFC8531E)),
        FoodCategory("chicken", "Tovuq", Icons.Rounded.Restaurant, Color(0xFFFFF3E0), Color(0xFFD97706)),
        FoodCategory("pizza", "Pitsa", Icons.Rounded.LocalPizza, Color(0xFFFFF0D9), Color(0xFFC26A00)),
        FoodCategory("osh", "Palov", Icons.Rounded.RiceBowl, EdaYellowSoft, Color(0xFF9C7B00)),
        FoodCategory("lavash", "Lavash", Icons.Rounded.Fastfood, EdaGreenSoft, EdaGreen),
        FoodCategory("sushi", "Sushi", Icons.Rounded.SetMeal, EdaRedSoft, EdaRed),
        FoodCategory("asian", "Osiyo", Icons.Rounded.RamenDining, EdaLavenderSoft, Color(0xFF6B3FD6)),
        FoodCategory("coffee", "Kofe", Icons.Rounded.Coffee, Color(0xFFF3ECE6), Color(0xFF6B4226)),
        FoodCategory("bakery", "Shirinlik", Icons.Rounded.BakeryDining, EdaPinkSoft, Color(0xFFC2306E))
    )

    val defaultCoupons: List<CouponOffer> = emptyList()
    val defaultRestaurants: List<Vendor> = emptyList()
    val defaultAddresses: List<DeliveryAddress> = emptyList()
    val defaultPastOrders: List<OrderRecord> = emptyList()
    val popularSearches: List<String> = emptyList()
    val heroBanners: List<BannerPromo> = emptyList()
    val storeCoupons: List<CouponOffer> = emptyList()
    val brandedStores: List<BrandedStoreTile> = emptyList()
    val brandedPharmacies: List<BrandedStoreTile> = emptyList()
    val defaultStores: List<Vendor> = emptyList()
}
