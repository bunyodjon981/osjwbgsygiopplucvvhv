package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.ShoppingBasket
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppScreen
import com.example.data.model.MainTab
import com.example.notifications.BorrasonNotificationHelper
import com.example.ui.components.AddressManagerSheet
import com.example.ui.components.CartConflictDialog
import com.example.ui.components.FloatingCartPill
import com.example.ui.components.InteractiveAddressMapDialog
import com.example.ui.components.LanguageTransitionOverlay
import com.example.ui.components.LocationPromptDialog
import com.example.ui.components.PickupLocationMapDialog
import com.example.ui.components.PromoCalendarDialog
import com.example.ui.components.StoryViewerDialog
import com.example.data.model.Vendor
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AllStoresScreen
import com.example.ui.screens.BorrasonIdAuthScreen
import com.example.ui.screens.CartScreen
import com.example.ui.screens.CheckoutScreen
import com.example.ui.screens.CouponsScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OnboardingFlowScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.PharmaciesScreen
import com.example.ui.screens.PickupScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RestaurantDetailScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.ShaFingerprintsDialog
import com.example.ui.screens.TrackingScreen
import com.example.ui.screens.VideoHomeScreen
import com.example.ui.theme.EdaInk
import com.example.ui.theme.EdaRed
import com.example.ui.theme.EdaYellow
import com.example.ui.theme.TezEdaTheme

private data class NavTabMeta(
    val tab: MainTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

// 3-tab bottom bar matching Screenshot 1 (when signed out)
private val guestBottomTabs = listOf(
    NavTabMeta(MainTab.HOME, "Bosh sahifa", Icons.Rounded.Home, Icons.Outlined.Home),
    NavTabMeta(MainTab.PICKUP, "Olib ketishga", Icons.Rounded.ShoppingBag, Icons.Outlined.ShoppingBag),
    NavTabMeta(MainTab.CART, "Savat", Icons.Rounded.ShoppingBasket, Icons.Outlined.ShoppingBasket)
)

// 4-tab bottom bar matching the Video (when signed in!)
private val signedInBottomTabs = listOf(
    NavTabMeta(MainTab.HOME, "Asosiy", Icons.Rounded.Home, Icons.Outlined.Home),
    NavTabMeta(MainTab.PICKUP, "Olib ketish", Icons.Rounded.ShoppingBag, Icons.Outlined.ShoppingBag),
    NavTabMeta(MainTab.COUPONS, "Kuponlar", Icons.Rounded.ConfirmationNumber, Icons.Outlined.ConfirmationNumber),
    NavTabMeta(MainTab.CART, "Savat", Icons.Rounded.ShoppingBasket, Icons.Outlined.ShoppingBasket)
)

@Composable
fun TezEdaApp(viewModel: DeliveryViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showAddressSheet by remember { mutableStateOf(false) }
    var showMapAddressPicker by remember { mutableStateOf(false) }
    var pickupMapVendor by remember { mutableStateOf<Vendor?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* handled gracefully */ }

    LaunchedEffect(state.isSignedIn) {
        if (state.isSignedIn && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (!BorrasonNotificationHelper.hasNotificationPermission(context)) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    val currentScreen = state.currentScreen
    val showBottomBar = currentScreen is AppScreen.Tabs
    val showFloatingCart = state.cartCount > 0 && (
        currentScreen is AppScreen.Restaurant ||
            (currentScreen is AppScreen.Tabs && currentScreen.tab != MainTab.CART)
        )

    val appStrings = remember(state.appLanguage) { AppStrings.forLanguage(state.appLanguage) }
    val guestBottomTabsLocalized = remember(appStrings) {
        listOf(
            NavTabMeta(MainTab.HOME, appStrings.navHomeGuest, Icons.Rounded.Home, Icons.Outlined.Home),
            NavTabMeta(MainTab.PICKUP, appStrings.navPickupGuest, Icons.Rounded.ShoppingBag, Icons.Outlined.ShoppingBag),
            NavTabMeta(MainTab.CART, appStrings.navCart, Icons.Rounded.ShoppingBasket, Icons.Outlined.ShoppingBasket)
        )
    }
    val signedInBottomTabsLocalized = remember(appStrings) {
        listOf(
            NavTabMeta(MainTab.HOME, appStrings.navHomeSignedIn, Icons.Rounded.Home, Icons.Outlined.Home),
            NavTabMeta(MainTab.PICKUP, appStrings.navPickupSignedIn, Icons.Rounded.ShoppingBag, Icons.Outlined.ShoppingBag),
            NavTabMeta(MainTab.COUPONS, appStrings.navCoupons, Icons.Rounded.ConfirmationNumber, Icons.Outlined.ConfirmationNumber),
            NavTabMeta(MainTab.CART, appStrings.navCart, Icons.Rounded.ShoppingBasket, Icons.Outlined.ShoppingBasket)
        )
    }

    CompositionLocalProvider(LocalAppStrings provides appStrings) {
    TezEdaTheme(darkTheme = state.darkTheme) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = if (showFloatingCart) 82.dp else 8.dp)
                ) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(16.dp),
                        containerColor = EdaInk,
                        contentColor = Color.White
                    )
                }
            },
            bottomBar = {
                if (showBottomBar) {
                    val activeTab = (currentScreen as AppScreen.Tabs).tab
                    val activeTabs = if (state.isSignedIn) signedInBottomTabsLocalized else guestBottomTabsLocalized
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        activeTabs.forEach { meta ->
                            val selected = activeTab == meta.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(meta.tab) },
                                icon = {
                                    if (meta.tab == MainTab.CART && state.cartCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(containerColor = EdaRed, contentColor = Color.White) {
                                                    Text("${state.cartCount}")
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (selected) meta.selectedIcon else meta.unselectedIcon,
                                                contentDescription = meta.label
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) meta.selectedIcon else meta.unselectedIcon,
                                            contentDescription = meta.label
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = meta.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = EdaInk,
                                    selectedTextColor = EdaInk,
                                    indicatorColor = EdaYellow.copy(alpha = 0.35f),
                                    unselectedIconColor = Color(0xFFA0A0AA),
                                    unselectedTextColor = Color(0xFFA0A0AA)
                                ),
                                modifier = Modifier.testTag("nav_tab_${meta.tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                AnimatedContent(
                    targetState = currentScreen,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "screen_nav"
                ) { screen ->
                    when (screen) {
                        is AppScreen.Tabs -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .windowInsetsPadding(WindowInsets.statusBars)
                            ) {
                                when (screen.tab) {
                                    MainTab.HOME -> if (state.isSignedIn) {
                                        VideoHomeScreen(
                                            state = state,
                                            onAddressClick = { showAddressSheet = true },
                                            onSearchBarClick = { viewModel.navigateTo(AppScreen.Search) },
                                            onProfileClick = { viewModel.navigateTo(AppScreen.Profile) },
                                            onAdminClick = { viewModel.navigateTo(AppScreen.AdminPanel) },
                                            onNotificationsClick = { viewModel.navigateTo(AppScreen.Notifications) },
                                            onPickupModeClick = { viewModel.selectTab(MainTab.PICKUP) },
                                            onOpenPharmacies = { viewModel.navigateTo(AppScreen.Pharmacies) },
                                            onOpenAllStores = { viewModel.navigateTo(AppScreen.Stores) },
                                            onCopyPromo = viewModel::copyAndApplyPromo,
                                            onCategoryClick = viewModel::toggleCategory,
                                            onFilterToggle = viewModel::toggleFilter,
                                            onMinRatingApply = viewModel::setMinRatingFilter,
                                            onClearFilters = viewModel::clearAllFilters,
                                            onVendorClick = { id -> viewModel.navigateTo(AppScreen.Restaurant(id)) },
                                            onToggleFavorite = viewModel::toggleFavorite,
                                            onActiveOrderClick = { order -> viewModel.navigateTo(AppScreen.Tracking(order.id)) },
                                            onOpenMapPicker = { showMapAddressPicker = true }
                                        )
                                    } else {
                                        HomeScreen(
                                            state = state,
                                            onAddressClick = { showAddressSheet = true },
                                            onSearchBarClick = { viewModel.navigateTo(AppScreen.Search) },
                                            onProfileClick = { viewModel.navigateTo(AppScreen.Profile) },
                                            onCouponsClick = { viewModel.navigateTo(AppScreen.Coupons) },
                                            onNotificationsClick = { viewModel.navigateTo(AppScreen.Notifications) },
                                            onCategoryClick = viewModel::toggleCategory,
                                            onFilterToggle = viewModel::toggleFilter,
                                            onMinRatingApply = viewModel::setMinRatingFilter,
                                            onClearFilters = viewModel::clearAllFilters,
                                            onVendorClick = { id -> viewModel.navigateTo(AppScreen.Restaurant(id)) },
                                            onToggleFavorite = viewModel::toggleFavorite,
                                            onActiveOrderClick = { order -> viewModel.navigateTo(AppScreen.Tracking(order.id)) },
                                            onOpenMapPicker = { showMapAddressPicker = true },
                                            onSwitchToPickup = { viewModel.selectTab(MainTab.PICKUP) }
                                        )
                                    }

                                    MainTab.PICKUP -> PickupScreen(
                                        state = state,
                                        onCopyPromo = viewModel::copyAndApplyPromo,
                                        onVendorClick = { id -> viewModel.navigateTo(AppScreen.Restaurant(id)) },
                                        onToggleFavorite = viewModel::toggleFavorite
                                    )

                                    MainTab.COUPONS -> CouponsScreen(
                                        state = state,
                                        onBack = { viewModel.selectTab(MainTab.HOME) },
                                        onApplyPromo = viewModel::applyPromoCode,
                                        onCopyPromo = viewModel::copyAndApplyPromo
                                    )

                                    MainTab.CART -> CartScreen(
                                        state = state,
                                        onBack = { viewModel.selectTab(MainTab.HOME) },
                                        onClearCart = viewModel::clearCart,
                                        onUpdateQuantity = viewModel::updateCartItemQuantity,
                                        onAddUpsell = { dish ->
                                            state.cartVendor?.let { viewModel.addToCart(it, dish) }
                                        },
                                        onToggleCutlery = viewModel::toggleNeedCutlery,
                                        onApplyPromo = viewModel::applyPromoCode,
                                        onRemovePromo = viewModel::removePromoCode,
                                        onProceedToCheckout = { viewModel.navigateTo(AppScreen.Checkout) },
                                        onBrowseHome = { viewModel.selectTab(MainTab.HOME) },
                                        onOpenMapPicker = { showMapAddressPicker = true },
                                        onOrderModeChange = viewModel::setOrderModeInline,
                                        onOpenPickupMap = { v -> pickupMapVendor = v },
                                        onSelectPayment = viewModel::setPaymentMethod
                                    )
                                }
                            }
                        }

                        AppScreen.Search -> {
                            BackHandler { viewModel.navigateBack() }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .windowInsetsPadding(WindowInsets.statusBars)
                            ) {
                                SearchScreen(
                                    state = state,
                                    onQueryChange = viewModel::updateSearchQuery,
                                    onSearchSubmit = viewModel::submitSearch,
                                    onRemoveRecent = viewModel::removeRecentSearch,
                                    onVendorClick = { id -> viewModel.navigateTo(AppScreen.Restaurant(id)) },
                                    onQuickAddDish = { vendor, dish -> viewModel.addToCart(vendor, dish) }
                                )
                            }
                        }

                        AppScreen.Orders -> {
                            BackHandler { viewModel.navigateBack() }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .windowInsetsPadding(WindowInsets.statusBars)
                            ) {
                                OrdersScreen(
                                    state = state,
                                    onOpenTracking = { id -> viewModel.navigateTo(AppScreen.Tracking(id)) },
                                    onReorder = viewModel::reorderFromHistory,
                                    onRateOrder = viewModel::rateOrder,
                                    onExploreMenu = { viewModel.selectTab(MainTab.HOME) }
                                )
                            }
                        }

                        AppScreen.Profile -> {
                            BackHandler { viewModel.navigateBack() }
                            ProfileScreen(
                                state = state,
                                onBack = { viewModel.navigateBack() },
                                onOpenAuth = { viewModel.navigateTo(AppScreen.Auth) },
                                onOpenAdminPanel = { viewModel.navigateTo(AppScreen.AdminPanel) },
                                onOpenFavorites = { viewModel.navigateTo(AppScreen.Favorites) },
                                onOpenOrders = { viewModel.navigateTo(AppScreen.Orders) },
                                onOpenAddresses = { showAddressSheet = true },
                                onShowPromoInfo = { viewModel.navigateTo(AppScreen.Coupons) },
                                onOpenNotifications = { viewModel.navigateTo(AppScreen.Notifications) },
                                onToggleDarkTheme = viewModel::toggleDarkTheme,
                                onToggleNotifications = viewModel::toggleNotifications,
                                onSelectLanguage = viewModel::changeLanguage,
                                onDetectLocationClick = viewModel::openLocationPrompt,
                                onCourierRoadmapClick = {
                                    viewModel.showToast("Keyingi bosqichda Боррасон Kuryer ilovasini yaratamiz!")
                                },
                                onSignOut = { viewModel.signOut(context) },
                                onShowMessage = viewModel::showToast
                            )
                        }

                        AppScreen.Auth -> BorrasonIdAuthScreen(
                            isLoading = state.isAuthLoading,
                            authError = state.authError,
                            onBack = { viewModel.navigateBack() },
                            onGoogleSignIn = { viewModel.signInWithGoogle(context) },
                            onPhoneAuthSuccess = viewModel::signInWithPhoneDemo,
                            onEmailAuthSubmit = viewModel::signInOrRegisterWithEmail,
                            onAdminAccessVerified = viewModel::openAdminPanelFromEmail,
                            shaFingerprints = state.googleSignInFingerprints,
                            onDismissShaDialog = viewModel::dismissGoogleSignInFingerprints,
                            onShowShaFingerprints = { viewModel.openGoogleSignInFingerprints(context) },
                            adminPassword = state.adminSettings.adminPassword,
                            isCloudSignedIn = !state.currentUserUid.isNullOrBlank(),
                            pendingVerifiedPhone = state.pendingVerifiedPhone,
                            onQuickSwitchLanguage = viewModel::setAuthLanguageInstant
                        )

                        AppScreen.Onboarding -> OnboardingFlowScreen(
                            displayName = state.currentUserName,
                            initialPhone = state.currentUserPhone,
                            onComplete = viewModel::completeOnboarding,
                            onBack = { viewModel.selectTab(MainTab.HOME) }
                        )

                        AppScreen.AdminPanel -> AdminPanelScreen(
                            state = state,
                            onBack = { viewModel.navigateBack() },
                            onCreateRestaurant = viewModel::createRestaurantAdmin,
                            onDeleteRestaurant = viewModel::deleteRestaurantAdmin,
                            onAddDish = viewModel::addDishAdmin,
                            onDeleteDish = viewModel::deleteDishAdmin,
                            onCreatePromo = viewModel::createPromoAdmin,
                            onTogglePromo = viewModel::togglePromoAdmin,
                            onDeletePromo = viewModel::deletePromoAdmin,
                            onSendNotification = viewModel::sendNotificationAdmin,
                            onDeleteNotification = viewModel::deleteNotificationAdmin,
                            onUpdateOrderStage = viewModel::updateOrderStageAdmin,
                            onUpdateUser = viewModel::updateUserAdmin,
                            onUpdateSettings = viewModel::updateAdminSettings,
                            onChangeAdminPassword = viewModel::changeAdminPassword,
                            onToggleVendorOpen = viewModel::toggleVendorOpenAdmin,
                            onUpdateDeliveryZones = viewModel::updateDeliveryZones,
                            onSaveTelegramBotToken = viewModel::saveTelegramBotToken,
                            onClearTelegramBotToken = viewModel::clearTelegramBotToken,
                            onClearTelegramBotMessages = viewModel::clearTelegramBotMessages,
                            onUpdatePrimaryAdminEmail = viewModel::updatePrimaryAdminEmail,
                            onRemoveAdminRecord = viewModel::removeAdminRecord,
                            onGoogleSignIn = {
                                viewModel.signInWithGoogle(
                                    context = context,
                                    stayInAdminPanel = true,
                                    forceAccountSwitch = !state.currentUserUid.isNullOrBlank()
                                )
                            }
                        )

                        AppScreen.Coupons -> CouponsScreen(
                            state = state,
                            onBack = { viewModel.navigateBack() },
                            onApplyPromo = viewModel::applyPromoCode,
                            onCopyPromo = viewModel::copyAndApplyPromo
                        )

                        AppScreen.Notifications -> NotificationsScreen(
                            state = state,
                            onBack = { viewModel.navigateBack() },
                            onApplyPromo = { code ->
                                viewModel.applyPromoCode(code)
                                viewModel.selectTab(MainTab.CART)
                            }
                        )

                        AppScreen.Pharmacies -> PharmaciesScreen(
                            vendors = state.vendors,
                            favoriteIds = state.favoriteIds,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onBack = { viewModel.navigateBack() },
                            onCopyPromo = viewModel::copyAndApplyPromo,
                            onOpenSearch = { viewModel.navigateTo(AppScreen.Search) },
                            onOpenVendor = { id -> viewModel.navigateTo(AppScreen.Restaurant(id)) }
                        )

                        AppScreen.Stores -> AllStoresScreen(
                            vendors = state.vendors,
                            favoriteIds = state.favoriteIds,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onBack = { viewModel.navigateBack() },
                            onOpenPharmacies = { viewModel.navigateTo(AppScreen.Pharmacies) },
                            onOpenVendor = { id -> viewModel.navigateTo(AppScreen.Restaurant(id)) }
                        )

                        is AppScreen.Restaurant -> {
                            val vendor = state.vendors.firstOrNull { it.id == screen.vendorId }
                            if (vendor != null) {
                                RestaurantDetailScreen(
                                    vendor = vendor,
                                    isFavorite = state.favoriteIds.contains(vendor.id),
                                    cartItems = state.cartItems,
                                    onBack = { viewModel.navigateBack() },
                                    onToggleFavorite = { viewModel.toggleFavorite(vendor.id) },
                                    onAddDish = { dish, extra, opts, qty ->
                                        viewModel.addToCart(vendor, dish, extra, opts, qty)
                                    },
                                    onDecrementDish = viewModel::decrementMenuItemSimple,
                                    onCopyPromo = viewModel::copyAndApplyPromo,
                                    onOpenPharmacies = { viewModel.navigateTo(AppScreen.Pharmacies) }
                                )
                            }
                        }

                        AppScreen.Checkout -> CheckoutScreen(
                            state = state,
                            onBack = { viewModel.navigateBack() },
                            onOpenAddresses = { showMapAddressPicker = true },
                            onToggleLeaveAtDoor = viewModel::toggleLeaveAtDoor,
                            onSelectTime = viewModel::setScheduledTime,
                            onSelectPayment = viewModel::setPaymentMethod,
                            onSelectTip = viewModel::setCourierTip,
                            onCommentChange = viewModel::setOrderComment,
                            onConfirmOrder = viewModel::placeOrder,
                            onOrderModeChange = viewModel::setOrderModeInline,
                            onOpenPickupMap = { v -> pickupMapVendor = v }
                        )

                        is AppScreen.Tracking -> {
                            val order = state.orders.firstOrNull { it.id == screen.orderId }
                                ?: state.activeOrder
                                ?: state.orders.firstOrNull()
                            if (order != null) {
                                TrackingScreen(
                                    order = order,
                                    darkTheme = state.darkTheme,
                                    chatMessages = state.chatMessages,
                                    onBack = { viewModel.navigateTo(AppScreen.Orders) },
                                    onAdvanceStage = { viewModel.advanceOrderStageDemo(order.id) },
                                    onCallCourier = {
                                        viewModel.showToast("${order.courierName} ga qo'ng'iroq qilinmoqda: +998 90 *** 45 12")
                                    },
                                    onSendMessage = viewModel::sendCourierMessage
                                )
                            }
                        }

                        AppScreen.Favorites -> FavoritesScreen(
                            state = state,
                            onBack = { viewModel.navigateBack() },
                            onVendorClick = { id -> viewModel.navigateTo(AppScreen.Restaurant(id)) },
                            onToggleFavorite = viewModel::toggleFavorite
                        )
                    }
                }

                AnimatedVisibility(
                    visible = showFloatingCart,
                    enter = slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                    ) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .then(
                            if (!showBottomBar) Modifier.windowInsetsPadding(WindowInsets.navigationBars) else Modifier
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    val vendor = state.cartVendor
                    FloatingCartPill(
                        itemCount = state.cartCount,
                        vendorName = vendor?.name ?: "",
                        totalPrice = state.cartTotalNoTip,
                        etaRange = vendor?.let { "${it.etaMin}–${it.etaMax} daq" } ?: "20–30 daq",
                        onClick = { viewModel.selectTab(MainTab.CART) }
                    )
                }
            }
        }

        if (showAddressSheet) {
            AddressManagerSheet(
                addresses = state.addresses,
                selectedAddressId = state.selectedAddressId,
                onSelect = viewModel::selectAddress,
                onAddNew = viewModel::saveNewAddress,
                onDelete = viewModel::deleteAddress,
                onOpenMapPicker = {
                    showAddressSheet = false
                    showMapAddressPicker = true
                },
                onDismiss = { showAddressSheet = false }
            )
        }

        if (showMapAddressPicker) {
            InteractiveAddressMapDialog(
                currentLabel = state.selectedAddress.label,
                currentStreet = state.selectedAddress.street,
                currentLat = state.selectedAddressLat,
                currentLon = state.selectedAddressLon,
                deliveryZones = state.deliveryZones,
                onConfirmAddress = { label, street, lat, lon ->
                    viewModel.applyDetectedAddress(label, street, lat, lon)
                },
                onDismiss = { showMapAddressPicker = false }
            )
        }

        val targetPickupVendor = pickupMapVendor
        if (targetPickupVendor != null) {
            PickupLocationMapDialog(
                vendor = targetPickupVendor,
                supportPhone = state.adminSettings.supportPhone,
                onDismiss = { pickupMapVendor = null }
            )
        }

        val story = state.activeStory
        if (story != null) {
            StoryViewerDialog(
                story = story,
                onDismiss = viewModel::closeStory,
                onOpenVendor = { id -> viewModel.navigateTo(AppScreen.Restaurant(id)) },
                onApplyPromo = { code ->
                    viewModel.applyPromoCode(code)
                    viewModel.closeStory()
                }
            )
        }

        val conflict = state.pendingConflict
        if (conflict != null) {
            CartConflictDialog(
                conflict = conflict,
                onConfirmReplace = viewModel::confirmReplaceCart,
                onDismiss = viewModel::dismissCartConflict
            )
        }

        if (state.showPromoCalendar && state.isSignedIn && state.currentScreen !is AppScreen.AdminPanel && !state.isChangingLanguage && !state.showFirstLaunchLocationPrompt) {
            PromoCalendarDialog(
                promo = state.popupPromo,
                onDismiss = viewModel::dismissPromoCalendar,
                onApplyAndShop = { code ->
                    viewModel.dismissPromoCalendar()
                    viewModel.copyAndApplyPromo(code)
                }
            )
        }

        if (state.showFirstLaunchLocationPrompt && !state.isChangingLanguage) {
            LocationPromptDialog(
                onAddressDetected = { label, street ->
                    viewModel.applyDetectedAddress(label, street)
                },
                onDismiss = viewModel::dismissFirstLaunchLocationPrompt
            )
        }

        val shaFps = state.googleSignInFingerprints
        if (shaFps != null && state.currentScreen !is AppScreen.AdminPanel) {
            ShaFingerprintsDialog(
                shaFingerprints = shaFps,
                onDismiss = viewModel::dismissGoogleSignInFingerprints
            )
        }

        AnimatedVisibility(
            visible = state.isChangingLanguage,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            LanguageTransitionOverlay(
                targetLanguage = state.changingToLanguage ?: state.appLanguage
            )
        }
    }
    }
}
