package com.example.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CatalogData
import com.example.data.firebase.BorrasonRepository
import com.example.data.firebase.BroadcastNotificationDoc
import com.example.data.firebase.CustomerOrderDoc
import com.example.data.firebase.GoogleAuthHelper
import com.example.data.firebase.PromoCodeDoc
import com.example.data.firebase.StreamState
import com.example.data.firebase.UserProfileDoc
import com.example.data.firebase.resToImageKey
import com.example.data.firebase.toMenuItem
import com.example.data.firebase.toOrderRecord
import com.example.data.firebase.toVendor
import com.example.data.local.AddressEntity
import com.example.data.local.AppDatabase
import com.example.data.local.AppPrefEntity
import com.example.data.local.CartItemEntity
import com.example.data.local.FavoriteEntity
import com.example.data.local.OrderEntity
import com.example.data.model.AppScreen
import com.example.data.model.CartItem
import com.example.data.model.ChatMessage
import com.example.data.model.DeliveryAddress
import com.example.data.model.FilterTag
import com.example.data.model.MainTab
import com.example.data.model.MenuItem
import com.example.data.model.OrderMode
import com.example.data.model.OrderRecord
import com.example.data.model.OrderStage
import com.example.data.model.PaymentMethod
import com.example.data.model.StoryPromo
import com.example.data.model.Vendor
import com.example.data.model.VendorType
import com.example.notifications.BorrasonNotificationHelper
import com.example.auth.TelegramBotVerifier
import com.example.ui.components.DeliveryZone
import com.example.ui.components.DeliveryZoneCatalog
import com.example.ui.i18n.AppLanguage
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class PendingCartConflict(
    val existingVendorName: String,
    val newVendor: Vendor,
    val menuItem: MenuItem,
    val extraPrice: Int,
    val optionsLabel: String,
    val quantity: Int
)

data class AdminSettings(
    val maintenanceMode: Boolean = false,
    val autoAcceptOrders: Boolean = false,
    val deliveryFee: Int = 10000,
    val freeDeliveryFrom: Int = 80000,
    val maxRadiusKm: Int = 15,
    val supportPhone: String = "+998 71 200 00 00",
    val twoFactorRequired: Boolean = false,
    val autoLockMinutes: Int = 15,
    val adminPassword: String = "admin2009"
)

data class DeliveryUiState(
    val screenStack: List<AppScreen> = listOf(AppScreen.Tabs(MainTab.HOME)),
    val darkTheme: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val orderMode: OrderMode = OrderMode.ORDER,
    val selectedCategoryId: String? = null,
    val activeFilters: Set<FilterTag> = emptySet(),
    val minRatingFilter: Double? = null,
    val isFeedLoading: Boolean = false,
    val searchQuery: String = "",
    val recentSearches: List<String> = emptyList(),
    val vendors: List<Vendor> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val addresses: List<DeliveryAddress> = emptyList(),
    val selectedAddressId: String = "",
    val cartItems: List<CartItem> = emptyList(),
    val appliedPromoCode: String? = null,
    val promoError: String? = null,
    val cutleryCount: Int = 1,
    val needCutlery: Boolean = true,
    val leaveAtDoor: Boolean = false,
    val scheduledTime: String = "Tezroq (20–30 daq)",
    val selectedPayment: PaymentMethod = PaymentMethod.PAY_ON_DELIVERY,
    val courierTip: Int = 0,
    val orderComment: String = "",
    val orders: List<OrderRecord> = emptyList(),
    val activeStory: StoryPromo? = null,
    val pendingConflict: PendingCartConflict? = null,
    // Auth & Firebase Live Data
    val currentUserUid: String? = null,
    val localEmailSignedIn: Boolean = false,
    val currentUserName: String = "Mijoz",
    val currentUserEmail: String = "",
    val currentUserPhone: String = "",
    val pendingVerifiedPhone: String = "",
    val onboardingComplete: Boolean = false,
    val isAdmin: Boolean = false,
    val isAuthLoading: Boolean = false,
    val authError: String? = null,
    val googleSignInFingerprints: GoogleAuthHelper.SigningFingerprints? = null,
    val showPromoCalendar: Boolean = false,
    val popupPromo: PromoCodeDoc? = null,
    val appLanguage: AppLanguage = AppLanguage.UZ,
    val isChangingLanguage: Boolean = false,
    val changingToLanguage: AppLanguage? = null,
    val showFirstLaunchLocationPrompt: Boolean = false,
    val hasAutoDetectedAddress: Boolean = false,
    val promoCodes: List<PromoCodeDoc> = emptyList(),
    val broadcastNotifications: List<BroadcastNotificationDoc> = emptyList(),
    val adminOrders: List<CustomerOrderDoc> = emptyList(),
    val adminUsers: List<UserProfileDoc> = emptyList(),
    val primaryAdminEmail: String = "",
    val adminRecords: List<com.example.data.firebase.AdminRecordDoc> = emptyList(),
    val isUpdatingPrimaryAdmin: Boolean = false,
    val adminSettings: AdminSettings = AdminSettings(),
    val closedVendorIds: Set<String> = emptySet(),
    val deliveryZones: List<DeliveryZone> = emptyList(),
    val selectedAddressLat: Double? = null,
    val selectedAddressLon: Double? = null,
    val telegramBotConfigured: Boolean = TelegramBotVerifier.isTokenConfigured(),
    val telegramBotUsername: String = "",
    val telegramBotSyncedFirebase: Boolean = false,
    val telegramBotIsSaving: Boolean = false,
    val telegramBotStatusMessage: String? = null,
    val telegramBotError: String? = null,
    val deletedVendorIds: Set<String> = emptySet(),
    val deletedDishKeys: Set<String> = emptySet(),
    val chatMessages: List<ChatMessage> = emptyList()
) {
    val isSignedIn: Boolean get() = !currentUserUid.isNullOrBlank() || localEmailSignedIn
    val currentScreen: AppScreen get() = screenStack.lastOrNull() ?: AppScreen.Tabs(MainTab.HOME)

    val selectedAddress: DeliveryAddress
        get() = addresses.firstOrNull { it.id == selectedAddressId }
            ?: addresses.firstOrNull()
            ?: DeliveryAddress(id = "", label = "Manzil tanlang", street = "")

    val isSelectedAddressServiceable: Boolean
        get() = if (deliveryZones.isEmpty()) true
        else DeliveryZoneCatalog.isAddressServiceable(
            label = selectedAddress.label,
            street = selectedAddress.street,
            lat = selectedAddressLat,
            lon = selectedAddressLon,
            zones = deliveryZones
        )

    val cartVendor: Vendor?
        get() = cartItems.firstOrNull()?.vendorId?.let { vid -> vendors.firstOrNull { it.id == vid } }

    val cartCount: Int get() = cartItems.sumOf { it.quantity }
    val cartSubtotal: Int get() = cartItems.sumOf { it.lineTotal }

    private val activePromoDoc: PromoCodeDoc?
        get() = appliedPromoCode?.let { code ->
            promoCodes.firstOrNull { it.code.equals(code, ignoreCase = true) && it.active }
        }

    val deliveryFee: Int
        get() {
            val vendor = cartVendor ?: return 0
            if (orderMode == OrderMode.PICKUP) return 0
            if (activePromoDoc?.discountType == "FREE_DELIVERY") return 0
            if (cartSubtotal >= vendor.freeDeliveryFrom) return 0
            return vendor.deliveryFee
        }

    val serviceFee: Int get() = if (cartItems.isEmpty() || orderMode == OrderMode.PICKUP) 0 else 3000

    val promoDiscount: Int
        get() {
            val remote = activePromoDoc ?: return 0
            if (cartSubtotal < remote.minOrder) return 0
            return when (remote.discountType) {
                "PERCENT" -> (cartSubtotal * (remote.discountValue / 100.0)).toInt()
                "FIXED" -> remote.discountValue
                else -> 0
            }
        }

    val cartGrandTotal: Int
        get() = (cartSubtotal + deliveryFee + serviceFee - promoDiscount + courierTip).coerceAtLeast(0)

    val cartTotalNoTip: Int
        get() = (cartSubtotal + deliveryFee + serviceFee - promoDiscount).coerceAtLeast(0)

    val activeOrder: OrderRecord?
        get() = orders.firstOrNull { it.isActive && it.stage != OrderStage.DELIVERED }

    val activeFilterCount: Int
        get() = activeFilters.size + (if (minRatingFilter != null) 1 else 0) + (if (selectedCategoryId != null) 1 else 0)

    val filteredHomeVendors: List<Vendor>
        get() = vendors.filter { vendor ->
            val typeMatch = vendor.type == VendorType.RESTAURANT
            val catMatch = selectedCategoryId == null || vendor.categoryIds.contains(selectedCategoryId)
            val ratingMatch = minRatingFilter == null || vendor.rating >= minRatingFilter
            val filterMatch = activeFilters.all { tag ->
                when (tag) {
                    FilterTag.TOP -> vendor.rating >= 4.8
                    FilterTag.ULTIMA -> vendor.isUltima || vendor.rating >= 4.9
                    FilterTag.PICKUP -> vendor.hasPickup
                    FilterTag.FREE_DELIVERY -> vendor.deliveryFee == 0
                    FilterTag.PROMO -> vendor.discountPercent != null || vendor.promoBadgeAmount != null
                    FilterTag.OPEN_24_7 -> vendor.isOpen247
                }
            }
            typeMatch && catMatch && ratingMatch && filterMatch
        }
}

class DeliveryViewModel(application: Application) : AndroidViewModel(application) {

    private val dao by lazy { AppDatabase.getInstance(application).dao() }
    private val repository = BorrasonRepository(application)
    private val auth by lazy { FirebaseAuth.getInstance() }

    private val _uiState = MutableStateFlow(DeliveryUiState())
    val uiState: StateFlow<DeliveryUiState> = _uiState.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private var shimmerJob: Job? = null
    private var trackingJob: Job? = null
    private val firebaseJobs = mutableListOf<Job>()
    private val adminJobs = mutableListOf<Job>()
    private var hasSeenPromoCalendarThisSession = false
    private val seenPopupPromoCodes = mutableSetOf<String>()
    private var hasInitializedNotifBaseline = false
    private val seenNotifIds = mutableSetOf<String>()
    private val permanentDeletedVendorIds = mutableSetOf<String>()
    private val permanentDeletedDishKeys = mutableSetOf<String>()

    private fun filterDeletedCatalog(list: List<Vendor>): List<Vendor> {
        return list
            .filterNot { it.id in permanentDeletedVendorIds }
            .map { vendor ->
                vendor.copy(
                    menu = vendor.menu.filterNot { dish ->
                        "${vendor.id}::${dish.id}" in permanentDeletedDishKeys
                    }
                )
            }
    }

    @Volatile
    private var authListenerAttached = false

    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        handleAuthStateChanged(firebaseAuth.currentUser)
    }

    init {
        // Defer Room SQLite and FirebaseAuth initialization until after the first UI frame
        // so MainActivity commits its initial SurfaceSyncGroup frame well within 1000ms.
        viewModelScope.launch {
            delay(16L)
            withContext(Dispatchers.IO) {
                TelegramBotVerifier.init(getApplication())
                seedLocalRoomIfNeeded()
            }
            observeRoomData()
        }
        viewModelScope.launch {
            delay(32L)
            val firebaseAuth = withContext(Dispatchers.IO) { auth }
            firebaseAuth.addAuthStateListener(authListener)
            authListenerAttached = true
        }
    }

    override fun onCleared() {
        if (authListenerAttached) {
            auth.removeAuthStateListener(authListener)
            authListenerAttached = false
        }
        cancelFirebaseJobs()
        super.onCleared()
    }

    private fun cancelFirebaseJobs() {
        firebaseJobs.forEach { it.cancel() }
        firebaseJobs.clear()
        adminJobs.forEach { it.cancel() }
        adminJobs.clear()
    }

    private fun handleAuthStateChanged(user: FirebaseUser?) {
        cancelFirebaseJobs()
        if (user == null) {
            _uiState.update { state ->
                if (state.localEmailSignedIn || state.currentScreen is AppScreen.AdminPanel) {
                    state.copy(
                        currentUserUid = null
                    )
                } else {
                    state.copy(
                        currentUserUid = null,
                        currentUserName = "Mijoz",
                        currentUserEmail = "",
                        currentUserPhone = "",
                        onboardingComplete = false,
                        isAdmin = false,
                        vendors = emptyList(),
                        promoCodes = emptyList(),
                        broadcastNotifications = emptyList(),
                        orders = emptyList(),
                        favoriteIds = emptySet(),
                        adminOrders = emptyList(),
                        adminUsers = emptyList(),
                        primaryAdminEmail = "",
                        adminRecords = emptyList()
                    )
                }
            }
            return
        }

        _uiState.update {
            it.copy(
                currentUserUid = user.uid,
                currentUserName = user.displayName ?: "Mijoz",
                currentUserEmail = user.email ?: "",
                currentUserPhone = user.phoneNumber ?: "",
                authError = null
            )
        }

        viewModelScope.launch {
            val isAdmin = repository.checkIsAdmin(user)
            _uiState.update { it.copy(isAdmin = isAdmin) }
            if (isAdmin) {
                startAdminStreams()
            }

            val profileRes = repository.ensureUserProfile(user, _uiState.value.appLanguage.code)
            profileRes.getOrNull()?.let { profile ->
                val langFromCloud = profile.languageCode?.let { AppLanguage.fromCode(it) }
                _uiState.update {
                    it.copy(
                        currentUserName = profile.displayName.ifBlank { it.currentUserName },
                        currentUserEmail = profile.email.ifBlank { it.currentUserEmail },
                        currentUserPhone = profile.phone,
                        onboardingComplete = profile.onboardingComplete,
                        notificationsEnabled = profile.notificationsEnabled,
                        favoriteIds = profile.favoriteIds.toSet(),
                        selectedAddressLat = profile.addressLat ?: it.selectedAddressLat,
                        selectedAddressLon = profile.addressLon ?: it.selectedAddressLon,
                        appLanguage = langFromCloud ?: it.appLanguage
                    )
                }
                if (profile.addressStreet.isNotBlank()) {
                    upsertLocalAddressIfNew(profile.addressLabel.ifBlank { "Manzil" }, profile.addressStreet)
                }
            }
            profileRes.onFailure { err ->
                _toastMessage.tryEmit("Profil saqlanmadi: ${formatFriendlyError(err)}")
            }
            startUserFirestoreStreams(user.uid)
        }
    }

    private fun startUserFirestoreStreams(uid: String) {
        // User Profile (live full sync across devices & reinstalls)
        firebaseJobs += viewModelScope.launch {
            repository.observeUserProfile(uid).collect { st ->
                if (st is StreamState.Success && st.data != null) {
                    val p = st.data
                    val langFromCloud = p.languageCode?.let { AppLanguage.fromCode(it) }
                    _uiState.update {
                        it.copy(
                            currentUserName = p.displayName.ifBlank { it.currentUserName },
                            currentUserEmail = p.email.ifBlank { it.currentUserEmail },
                            currentUserPhone = p.phone,
                            onboardingComplete = p.onboardingComplete,
                            notificationsEnabled = p.notificationsEnabled,
                            favoriteIds = p.favoriteIds.toSet(),
                            selectedAddressLat = p.addressLat ?: it.selectedAddressLat,
                            selectedAddressLon = p.addressLon ?: it.selectedAddressLon,
                            appLanguage = langFromCloud ?: it.appLanguage
                        )
                    }
                    if (p.addressStreet.isNotBlank()) {
                        upsertLocalAddressIfNew(p.addressLabel.ifBlank { "Manzil" }, p.addressStreet)
                    }
                }
            }
        }

        // Restaurants & Stores live feed (always mirrors Firestore, including empty state)
        firebaseJobs += viewModelScope.launch(Dispatchers.IO) {
            repository.observeRestaurants().collect { st ->
                if (st is StreamState.Success) {
                    val mapped = coroutineScope {
                        st.data.map { doc ->
                            async {
                                val dishes = repository.fetchDishesOnce(doc.id).map { it.toMenuItem() }
                                doc.toVendor(dishes)
                            }
                        }.awaitAll()
                    }
                    val filtered = filterDeletedCatalog(mapped)
                    _uiState.update { it.copy(vendors = filtered) }
                }
            }
        }

        // Store Config live feed (delivery zones, closed vendors, pickup & support info)
        firebaseJobs += viewModelScope.launch {
            repository.observeStoreConfig().collect { st ->
                if (st is StreamState.Success && st.data != null) {
                    val cfg = st.data
                    val zones = DeliveryZoneCatalog.deserializeZones(cfg.deliveryZonesJson)
                    withContext(Dispatchers.IO) {
                        dao.setPref(AppPrefEntity("admin_world_delivery_zones_json", cfg.deliveryZonesJson))
                        dao.setPref(AppPrefEntity("admin_support_phone", cfg.supportPhone))
                        dao.setPref(AppPrefEntity("admin_free_from", cfg.minOrderDefault.toString()))
                    }
                    _uiState.update { state ->
                        state.copy(
                            deliveryZones = zones,
                            closedVendorIds = cfg.closedVendorIds.toSet(),
                            adminSettings = state.adminSettings.copy(
                                supportPhone = cfg.supportPhone.ifBlank { state.adminSettings.supportPhone },
                                freeDeliveryFrom = if (cfg.minOrderDefault > 0) cfg.minOrderDefault else state.adminSettings.freeDeliveryFrom
                            )
                        )
                    }
                }
            }
        }

        // Promo Codes live feed (100% from Firestore)
        firebaseJobs += viewModelScope.launch {
            repository.observePromos().collect { st ->
                if (st is StreamState.Success) {
                    val incoming = st.data
                    val popupCandidate = incoming.firstOrNull {
                        it.active && it.showPopup && !seenPopupPromoCodes.contains(it.code.uppercase())
                    } ?: incoming.firstOrNull { it.active && it.showPopup }
                    val shouldShowPopup = _uiState.value.isSignedIn && popupCandidate != null &&
                        (seenPopupPromoCodes.add(popupCandidate.code.uppercase()) || !hasSeenPromoCalendarThisSession)
                    if (shouldShowPopup) {
                        hasSeenPromoCalendarThisSession = true
                    }
                    _uiState.update {
                        it.copy(
                            promoCodes = incoming,
                            popupPromo = popupCandidate,
                            showPromoCalendar = if (shouldShowPopup) true else it.showPromoCalendar
                        )
                    }
                }
            }
        }

        // Broadcast Notifications live feed (100% from Firestore)
        firebaseJobs += viewModelScope.launch {
            repository.observeNotifications().collect { st ->
                if (st is StreamState.Success) {
                    val incoming = st.data
                    _uiState.update { it.copy(broadcastNotifications = incoming) }
                    if (!hasInitializedNotifBaseline) {
                        incoming.forEach { if (it.id.isNotBlank()) seenNotifIds += it.id }
                        hasInitializedNotifBaseline = true
                        persistSeenNotifIds()
                    } else if (_uiState.value.notificationsEnabled) {
                        var addedNew = false
                        incoming.forEach { notif ->
                            val key = notif.id.ifBlank { "${notif.title}_${notif.body}" }
                            if (seenNotifIds.add(key)) {
                                addedNew = true
                                BorrasonNotificationHelper.showBroadcastNotification(
                                    context = getApplication(),
                                    notificationKey = key,
                                    title = notif.title,
                                    body = notif.body,
                                    promoCode = notif.promoCode
                                )
                            }
                        }
                        if (addedNew) persistSeenNotifIds()
                    }
                }
            }
        }

        // Customer's own Orders live feed (always mirrors Firestore, including empty state)
        firebaseJobs += viewModelScope.launch {
            repository.observeMyOrders(uid).collect { st ->
                if (st is StreamState.Success) {
                    _uiState.update { it.copy(orders = st.data.map { o -> o.toOrderRecord() }) }
                }
            }
        }
    }

    private fun startAdminStreams() {
        adminJobs.forEach { it.cancel() }
        adminJobs.clear()
        adminJobs += viewModelScope.launch {
            repository.observeAllOrders().collect { st ->
                if (st is StreamState.Success) {
                    _uiState.update { it.copy(adminOrders = st.data) }
                }
            }
        }
        adminJobs += viewModelScope.launch {
            repository.observeAllUsers().collect { st ->
                if (st is StreamState.Success) {
                    _uiState.update { it.copy(adminUsers = st.data) }
                }
            }
        }
        adminJobs += viewModelScope.launch {
            repository.observeBotConfig().collect { st ->
                if (st is StreamState.Success) {
                    val cfg = st.data
                    if (cfg != null && cfg.enabled && cfg.botToken.isNotBlank()) {
                        TelegramBotVerifier.setRuntimeConfig(cfg.botToken, cfg.botUsername)
                        withContext(Dispatchers.IO) {
                            dao.setPref(AppPrefEntity("admin_telegram_bot_token", cfg.botToken))
                            dao.setPref(AppPrefEntity("admin_telegram_bot_username", cfg.botUsername))
                        }
                        _uiState.update {
                            it.copy(
                                telegramBotConfigured = TelegramBotVerifier.isTokenConfigured(),
                                telegramBotUsername = cfg.botUsername,
                                telegramBotSyncedFirebase = true
                            )
                        }
                    } else if (cfg != null && !cfg.enabled) {
                        _uiState.update { it.copy(telegramBotSyncedFirebase = true) }
                    }
                }
            }
        }
        adminJobs += viewModelScope.launch {
            repository.observePrimaryAdminConfig().collect { st ->
                if (st is StreamState.Success) {
                    _uiState.update { it.copy(primaryAdminEmail = st.data?.email.orEmpty()) }
                }
            }
        }
        adminJobs += viewModelScope.launch {
            repository.observeAdmins().collect { st ->
                if (st is StreamState.Success) {
                    _uiState.update { it.copy(adminRecords = st.data) }
                }
            }
        }
    }

    private suspend fun upsertLocalAddressIfNew(label: String, street: String) {
        val current = _uiState.value.addresses
        if (current.none { it.street.equals(street, ignoreCase = true) }) {
            val addr = DeliveryAddress(
                id = "addr_gps",
                label = label,
                street = street
            )
            dao.upsertAddress(addr.toEntity())
            _uiState.update { it.copy(selectedAddressId = addr.id) }
        }
    }

    // --- Auth Actions ---
    fun signInWithGoogle(
        context: Context,
        stayInAdminPanel: Boolean = false,
        forceAccountSwitch: Boolean = false
    ) {
        if (_uiState.value.isAuthLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthLoading = true, authError = null) }
            if (forceAccountSwitch) {
                withContext(NonCancellable) {
                    GoogleAuthHelper.signOut(context)
                }
            }
            val result = GoogleAuthHelper.signInWithGoogle(context)
            _uiState.update { it.copy(isAuthLoading = false) }
            result.onSuccess { user ->
                val isAdminUser = if (stayInAdminPanel) {
                    repository.claimPrimaryAdminOrEnsureRecord(user).getOrDefault(false)
                } else {
                    repository.checkIsAdmin(user)
                }
                val profileRes = repository.ensureUserProfile(user, _uiState.value.appLanguage.code)
                val profile = profileRes.getOrNull()
                val pendingPhone = _uiState.value.pendingVerifiedPhone.trim()
                var doneOnboarding = profile?.onboardingComplete ?: false
                if (pendingPhone.isNotBlank()) {
                    val savedPhoneRes = repository.updateUserFields(
                        user.uid,
                        mapOf(
                            "phone" to pendingPhone,
                            "onboardingComplete" to true
                        )
                    )
                    if (savedPhoneRes.isSuccess) {
                        doneOnboarding = true
                        _uiState.update {
                            it.copy(
                                currentUserPhone = pendingPhone,
                                pendingVerifiedPhone = "",
                                onboardingComplete = true
                            )
                        }
                    }
                }
                _uiState.update { it.copy(isAdmin = isAdminUser, authError = null) }
                if (isAdminUser) {
                    startAdminStreams()
                }
                if (profileRes.isFailure) {
                    _toastMessage.tryEmit("Profil saqlanmadi: ${formatFriendlyError(profileRes.exceptionOrNull())}")
                }
                if (stayInAdminPanel) {
                    if (isAdminUser) {
                        _toastMessage.tryEmit("Admin hisobi ulandi: ${user.email.orEmpty()}")
                        _uiState.update {
                            it.copy(
                                isAdmin = true,
                                onboardingComplete = true,
                                authError = null,
                                screenStack = listOf(AppScreen.Tabs(MainTab.HOME), AppScreen.AdminPanel)
                            )
                        }
                    } else {
                        val signedEmail = user.email.orEmpty().ifBlank { "bu hisob" }
                        val msg = "Boshqa admin hisobi allaqachon ulangan. Hozirgi hisob ($signedEmail) admin emas."
                        _uiState.update {
                            it.copy(
                                isAdmin = false,
                                authError = msg
                            )
                        }
                        _toastMessage.tryEmit(msg)
                    }
                } else {
                    _toastMessage.tryEmit("Xush kelibsiz, ${user.displayName ?: "Mijoz"}!")
                    if (!doneOnboarding) {
                        _uiState.update { it.copy(screenStack = listOf(AppScreen.Tabs(MainTab.HOME), AppScreen.Onboarding)) }
                    } else {
                        _uiState.update { it.copy(screenStack = listOf(AppScreen.Tabs(MainTab.HOME))) }
                    }
                }
            }.onFailure { err ->
                val shaFps = (err as? GoogleAuthHelper.GoogleSignInFailure)?.fingerprints
                _uiState.update {
                    it.copy(
                        authError = err.message ?: "Google orqali kirishda xatolik",
                        googleSignInFingerprints = shaFps
                    )
                }
            }
        }
    }

    fun dismissGoogleSignInFingerprints() {
        _uiState.update { it.copy(googleSignInFingerprints = null) }
    }

    fun openGoogleSignInFingerprints(context: Context) {
        val fps = GoogleAuthHelper.getSigningFingerprints(context)
        if (fps != null) {
            _uiState.update { it.copy(googleSignInFingerprints = fps) }
        }
    }

    fun openAdminPanelFromEmail() {
        _uiState.update {
            it.copy(
                isAdmin = true,
                onboardingComplete = true,
                currentUserEmail = it.currentUserEmail.ifBlank { "admin@admin.com" },
                currentUserName = it.currentUserName.ifBlank { "Admin" },
                showFirstLaunchLocationPrompt = false,
                showPromoCalendar = false,
                authError = null,
                googleSignInFingerprints = null,
                screenStack = listOf(AppScreen.Tabs(MainTab.HOME), AppScreen.AdminPanel)
            )
        }
        _toastMessage.tryEmit("Admin paneli ochildi!")
    }

    fun signInWithPhoneDemo(phone: String) {
        val cleanPhone = phone.trim()
        viewModelScope.launch {
            val uid = _uiState.value.currentUserUid
            if (uid.isNullOrBlank()) {
                _uiState.update {
                    it.copy(
                        pendingVerifiedPhone = cleanPhone,
                        currentUserPhone = cleanPhone,
                        authError = null
                    )
                }
                _toastMessage.tryEmit("Raqamingiz tasdiqlandi! Hisobni saqlash uchun Google orqali kiring.")
                return@launch
            }
            val res = repository.updateUserFields(
                uid,
                mapOf(
                    "phone" to cleanPhone,
                    "onboardingComplete" to true
                )
            )
            if (res.isFailure) {
                _toastMessage.tryEmit("Raqam saqlanmadi: ${formatFriendlyError(res.exceptionOrNull())}")
                return@launch
            }
            withContext(Dispatchers.IO) {
                dao.setPref(AppPrefEntity("local_user_phone", cleanPhone))
                dao.setPref(AppPrefEntity("local_onboarding_complete", "true"))
            }
            _uiState.update { state ->
                val latestPopup = state.promoCodes.firstOrNull { it.active && it.showPopup }
                val showCal = latestPopup != null && !hasSeenPromoCalendarThisSession
                if (showCal) {
                    hasSeenPromoCalendarThisSession = true
                    seenPopupPromoCodes.add(latestPopup!!.code.uppercase())
                }
                state.copy(
                    currentUserPhone = cleanPhone,
                    pendingVerifiedPhone = "",
                    onboardingComplete = true,
                    popupPromo = latestPopup,
                    showPromoCalendar = showCal,
                    authError = null,
                    screenStack = listOf(AppScreen.Tabs(MainTab.HOME))
                )
            }
            _toastMessage.tryEmit("Xush kelibsiz! Raqamingiz tasdiqlandi")
        }
    }

    fun signInOrRegisterWithEmail(email: String, displayName: String, isRegister: Boolean) {
        val cleanEmail = email.trim()
        if (cleanEmail.equals("admin@admin.com", ignoreCase = true)) {
            _toastMessage.tryEmit("Parol noto'g'ri")
            return
        }
        _toastMessage.tryEmit("Hisobingiz saqlanishi uchun Google orqali kiring.")
    }

    fun dismissPromoCalendar() {
        _uiState.update { it.copy(showPromoCalendar = false) }
    }

    private fun persistSeenNotifIds() {
        val snapshot = seenNotifIds.toList().takeLast(60).joinToString(",")
        viewModelScope.launch(Dispatchers.IO) {
            dao.setPref(AppPrefEntity("seen_notif_ids", snapshot))
        }
    }

    fun completeOnboarding(phone: String, addressLabel: String, addressStreet: String) {
        val uid = _uiState.value.currentUserUid
        viewModelScope.launch {
            var firestoreOk = true
            if (!uid.isNullOrBlank()) {
                val res = repository.completeOnboarding(
                    uid = uid,
                    displayName = _uiState.value.currentUserName,
                    phone = phone,
                    addressLabel = addressLabel,
                    addressStreet = addressStreet
                )
                firestoreOk = res.isSuccess
            }
            withContext(Dispatchers.IO) {
                dao.setPref(AppPrefEntity("local_user_phone", phone))
                dao.setPref(AppPrefEntity("local_onboarding_complete", "true"))
            }
            upsertLocalAddressIfNew(addressLabel, addressStreet)
            _uiState.update {
                val showCal = !hasSeenPromoCalendarThisSession
                if (showCal) hasSeenPromoCalendarThisSession = true
                it.copy(
                    currentUserPhone = phone,
                    onboardingComplete = true,
                    showPromoCalendar = showCal,
                    screenStack = listOf(AppScreen.Tabs(MainTab.HOME))
                )
            }
            _toastMessage.tryEmit(
                if (firestoreOk) "Ro'yxatdan o'tish yakunlandi!"
                else "Ro'yxatdan o'tish saqlandi"
            )
        }
    }

    fun signOut(context: Context) {
        viewModelScope.launch {
            withContext(NonCancellable) {
                cancelFirebaseJobs()
                withContext(Dispatchers.IO) {
                    dao.setPref(AppPrefEntity("local_email_signed_in", "false"))
                    dao.setPref(AppPrefEntity("local_onboarding_complete", "false"))
                    dao.setPref(AppPrefEntity("local_user_name", ""))
                    dao.setPref(AppPrefEntity("local_user_email", ""))
                    dao.setPref(AppPrefEntity("local_user_phone", ""))
                }
                GoogleAuthHelper.signOut(context)
            }
            _toastMessage.tryEmit("Hisobdan chiqildi")
            _uiState.update {
                it.copy(
                    currentUserUid = null,
                    localEmailSignedIn = false,
                    currentUserName = "Mijoz",
                    currentUserEmail = "",
                    currentUserPhone = "",
                    onboardingComplete = false,
                    isAdmin = false,
                    screenStack = listOf(AppScreen.Tabs(MainTab.HOME))
                )
            }
        }
    }

    private fun formatFriendlyError(err: Throwable?): String {
        val raw = err?.message.orEmpty()
        return when {
            raw.contains("PERMISSION_DENIED", ignoreCase = true) ||
                raw.contains("Missing or insufficient permissions", ignoreCase = true) ->
                "Ruxsat yo'q. Ulangan admin Google hisobi bilan kiring."
            raw.isBlank() -> "Internet aloqasi yoki ruxsatni tekshiring."
            else -> raw
        }
    }

    // --- Admin Actions (100% real server writes) ---
    private fun requireFirebaseAdmin(actionName: String): Boolean {
        val state = _uiState.value
        if (state.currentUserUid.isNullOrBlank()) {
            _toastMessage.tryEmit("$actionName uchun avval Google orqali admin hisobingizni ulang.")
            return false
        }
        if (!state.isAdmin) {
            val email = state.currentUserEmail.ifBlank { "bu hisob" }
            _toastMessage.tryEmit("Hozirgi hisob ($email) admin emas. Admin Google hisobi bilan kiring.")
            return false
        }
        return true
    }

    fun updatePrimaryAdminEmail(newEmail: String) {
        if (!requireFirebaseAdmin("Admin hisobini yangilash")) return
        val clean = newEmail.trim().lowercase()
        if (!clean.contains("@") || !clean.contains(".") || clean.length < 5) {
            _toastMessage.tryEmit("To'g'ri Gmail manzilini kiriting")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingPrimaryAdmin = true) }
            repository.updatePrimaryAdminEmail(clean)
                .onSuccess {
                    _uiState.update { it.copy(primaryAdminEmail = clean, isUpdatingPrimaryAdmin = false) }
                    _toastMessage.tryEmit("Admin hisobi yangilandi: $clean")
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isUpdatingPrimaryAdmin = false) }
                    _toastMessage.tryEmit("Xatolik: ${formatFriendlyError(err)}")
                }
        }
    }

    fun removeAdminRecord(uid: String) {
        if (!requireFirebaseAdmin("Adminni o'chirish")) return
        val currentAdmins = _uiState.value.adminRecords
        if (currentAdmins.size <= 1) {
            _toastMessage.tryEmit("Kamida bitta admin hisobi qolishi kerak")
            return
        }
        viewModelScope.launch {
            repository.removeAdminRecord(uid)
                .onSuccess { _toastMessage.tryEmit("Admin hisobi o'chirildi") }
                .onFailure { err -> _toastMessage.tryEmit("Xatolik: ${formatFriendlyError(err)}") }
        }
    }

    fun createRestaurantAdmin(
        name: String,
        cuisine: String,
        etaMin: Int,
        etaMax: Int,
        discount: Int?,
        promoText: String?,
        imageKey: String,
        catId: String,
        imageUri: String? = null
    ) {
        if (!requireFirebaseAdmin("Restoran qo'shish")) return
        val safeMin = etaMin.coerceIn(1, 240)
        val safeMax = etaMax.coerceIn(safeMin, 300)
        val resolvedKey = imageUri?.takeIf { it.isNotBlank() } ?: ""

        viewModelScope.launch {
            val res = repository.upsertRestaurant(
                name = name,
                cuisine = cuisine,
                categoryIds = listOf(catId),
                etaMin = safeMin,
                etaMax = safeMax,
                deliveryFee = 0,
                discountPercent = discount,
                promoText = promoText,
                address = "",
                workingHours = "09:00 – 23:00",
                imageKey = resolvedKey
            )
            res.onSuccess {
                refreshRestaurantsSnapshot()
                _toastMessage.tryEmit("\"$name\" restorani saqlandi!")
            }.onFailure { err ->
                _toastMessage.tryEmit("Xatolik: ${formatFriendlyError(err)}")
            }
        }
    }

    fun deleteRestaurantAdmin(restaurantId: String) {
        if (!requireFirebaseAdmin("Restoranni o'chirish")) return
        viewModelScope.launch {
            repository.deleteRestaurant(restaurantId)
                .onSuccess {
                    permanentDeletedVendorIds.add(restaurantId)
                    val snapshot = permanentDeletedVendorIds.toSet()
                    withContext(Dispatchers.IO) {
                        dao.setPref(AppPrefEntity("admin_deleted_vendor_ids", snapshot.joinToString(",")))
                        dao.removeFavorite(restaurantId)
                        val stale = dao.observeCart().first().filter { it.vendorId == restaurantId }
                        stale.forEach { dao.deleteCartItem(it.uniqueKey) }
                    }
                    _uiState.update { state ->
                        state.copy(
                            vendors = state.vendors.filterNot { it.id == restaurantId },
                            deletedVendorIds = snapshot,
                            favoriteIds = state.favoriteIds - restaurantId
                        )
                    }
                    _toastMessage.tryEmit("Restoran abadiy o'chirildi")
                }
                .onFailure { err ->
                    _toastMessage.tryEmit("O'chirib bo'lmadi: ${formatFriendlyError(err)}")
                }
        }
    }

    fun addDishAdmin(
        restaurantId: String,
        category: String,
        name: String,
        desc: String,
        price: Int,
        weight: String,
        imageKey: String,
        imageUris: List<String> = emptyList()
    ) {
        if (!requireFirebaseAdmin("Mahsulot qo'shish")) return
        val primaryKey = imageUris.firstOrNull() ?: ""
        viewModelScope.launch {
            repository.upsertDish(
                restaurantId = restaurantId,
                category = category,
                name = name,
                description = desc,
                price = price,
                oldPrice = null,
                weight = weight,
                imageKey = primaryKey,
                popular = true,
                imageUrls = imageUris
            ).onSuccess {
                refreshRestaurantsSnapshot()
                _toastMessage.tryEmit("\"$name\" mahsuloti saqlandi!")
            }.onFailure { err ->
                _toastMessage.tryEmit("Xatolik: ${formatFriendlyError(err)}")
            }
        }
    }

    fun deleteDishAdmin(restaurantId: String, dishId: String) {
        if (!requireFirebaseAdmin("Mahsulotni o'chirish")) return
        viewModelScope.launch {
            repository.deleteDish(restaurantId, dishId)
                .onSuccess {
                    val key = "$restaurantId::$dishId"
                    permanentDeletedDishKeys.add(key)
                    val snapshot = permanentDeletedDishKeys.toSet()
                    withContext(Dispatchers.IO) {
                        dao.setPref(AppPrefEntity("admin_deleted_dish_keys", snapshot.joinToString(",")))
                        val stale = dao.observeCart().first().filter { it.vendorId == restaurantId && it.menuItemId == dishId }
                        stale.forEach { dao.deleteCartItem(it.uniqueKey) }
                    }
                    _uiState.update { state ->
                        state.copy(
                            deletedDishKeys = snapshot,
                            vendors = state.vendors.map { v ->
                                if (v.id == restaurantId) v.copy(menu = v.menu.filterNot { it.id == dishId }) else v
                            }
                        )
                    }
                    _toastMessage.tryEmit("Mahsulot abadiy o'chirildi")
                }
                .onFailure { err ->
                    _toastMessage.tryEmit("O'chirib bo'lmadi: ${formatFriendlyError(err)}")
                }
        }
    }

    private suspend fun refreshRestaurantsSnapshot() = withContext(Dispatchers.IO) {
        val current = _uiState.value.vendors
        if (current.isEmpty()) return@withContext
        val refreshed = coroutineScope {
            current.map { v ->
                async {
                    val dishes = repository.fetchDishesOnce(v.id).map { it.toMenuItem() }
                    v.copy(menu = dishes)
                }
            }.awaitAll()
        }
        val filtered = filterDeletedCatalog(refreshed)
        _uiState.update { it.copy(vendors = filtered) }
    }

    fun createPromoAdmin(
        code: String,
        title: String,
        desc: String,
        type: String,
        value: Int,
        minOrder: Int,
        showPopup: Boolean = true,
        imageUrl: String? = null
    ) {
        if (!requireFirebaseAdmin("Promokod yaratish")) return
        val cleanCode = code.trim().uppercase().replace(Regex("[^A-Z0-9_-]"), "")
        if (cleanCode.length < 2) {
            _toastMessage.tryEmit("Promokod kamida 2 ta belgidan iborat bo'lsin")
            return
        }
        viewModelScope.launch {
            repository.createPromo(cleanCode, title, desc, type, value, minOrder, showPopup, imageUrl)
                .onSuccess {
                    hasSeenPromoCalendarThisSession = false
                    seenPopupPromoCodes.remove(cleanCode)
                    _toastMessage.tryEmit("Promokod saqlandi: $cleanCode")
                }
                .onFailure { err ->
                    _toastMessage.tryEmit("Xatolik: ${formatFriendlyError(err)}")
                }
        }
    }

    fun togglePromoAdmin(promoId: String, active: Boolean) {
        if (!requireFirebaseAdmin("Promokodni yangilash")) return
        viewModelScope.launch {
            repository.togglePromoActive(promoId, active)
                .onFailure { err ->
                    _toastMessage.tryEmit("Xatolik: ${formatFriendlyError(err)}")
                }
        }
    }

    fun deletePromoAdmin(promoId: String) {
        if (!requireFirebaseAdmin("Promokodni o'chirish")) return
        viewModelScope.launch {
            repository.deletePromo(promoId)
                .onSuccess { _toastMessage.tryEmit("Promokod o'chirildi") }
                .onFailure { err ->
                    _toastMessage.tryEmit("Xatolik: ${formatFriendlyError(err)}")
                }
        }
    }

    fun sendNotificationAdmin(title: String, body: String, promoCode: String?) {
        if (!requireFirebaseAdmin("Bildirishnoma yuborish")) return
        val cleanTitle = title.trim()
        val cleanBody = body.trim()
        val cleanPromo = promoCode?.trim()?.uppercase()?.takeIf { it.isNotBlank() }
        viewModelScope.launch {
            repository.sendNotification(cleanTitle, cleanBody, cleanPromo)
                .onSuccess {
                    if (_uiState.value.notificationsEnabled) {
                        BorrasonNotificationHelper.showBroadcastNotification(
                            context = getApplication(),
                            notificationKey = "sent_${System.currentTimeMillis()}",
                            title = cleanTitle,
                            body = cleanBody,
                            promoCode = cleanPromo
                        )
                    }
                    _toastMessage.tryEmit("Bildirishnoma barchaga yuborildi!")
                }
                .onFailure { err ->
                    _toastMessage.tryEmit("Xatolik: ${formatFriendlyError(err)}")
                }
        }
    }

    fun deleteNotificationAdmin(notifId: String) {
        if (!requireFirebaseAdmin("Bildirishnomani o'chirish")) return
        viewModelScope.launch {
            repository.deleteNotification(notifId)
                .onSuccess { _toastMessage.tryEmit("Bildirishnoma o'chirildi") }
                .onFailure { err ->
                    _toastMessage.tryEmit("Xatolik: ${formatFriendlyError(err)}")
                }
        }
    }

    fun updateOrderStageAdmin(orderId: String, stage: OrderStage) {
        if (!requireFirebaseAdmin("Buyurtma holatini yangilash")) return
        viewModelScope.launch {
            repository.updateOrderStageAdmin(orderId, stage)
                .onSuccess { _toastMessage.tryEmit("Buyurtma holati yangilandi") }
                .onFailure { err ->
                    _toastMessage.tryEmit("Xatolik: ${formatFriendlyError(err)}")
                }
        }
    }

    fun updateUserAdmin(uid: String, displayName: String, phone: String, addressLabel: String, addressStreet: String) {
        if (!requireFirebaseAdmin("Foydalanuvchini yangilash")) return
        val cleanName = displayName.trim().take(100)
        val cleanPhone = phone.trim().take(30)
        val cleanAddrLabel = addressLabel.trim().take(60)
        val cleanAddrStreet = addressStreet.trim().take(200)
        viewModelScope.launch {
            repository.updateUserFields(
                uid = uid,
                updates = mapOf(
                    "displayName" to cleanName,
                    "phone" to cleanPhone,
                    "addressLabel" to cleanAddrLabel,
                    "addressStreet" to cleanAddrStreet
                )
            ).onSuccess { _toastMessage.tryEmit("Foydalanuvchi yangilandi") }
                .onFailure { err ->
                    _toastMessage.tryEmit("Xatolik: ${formatFriendlyError(err)}")
                }
        }
    }

    // --- Local Room Init (preferences & offline cart/GPS cache only, ZERO demo data) ---
    private suspend fun seedLocalRoomIfNeeded() {
        val savedSeen = dao.getPref("seen_notif_ids").orEmpty()
        if (savedSeen.isNotBlank()) {
            savedSeen.split(",").filter { it.isNotBlank() }.forEach { seenNotifIds.add(it) }
            hasInitializedNotifBaseline = true
        }
        val darkPref = dao.getPref("dark_theme")?.toBooleanStrictOrNull() ?: false
        val notifPref = dao.getPref("notifications")?.toBooleanStrictOrNull() ?: true
        val savedAddrId = dao.getPref("selected_address_id")
        val savedLang = AppLanguage.fromCode(dao.getPref("app_language"))
        val hasDetectedLoc = dao.getPref("has_detected_location")?.toBooleanStrictOrNull() ?: false
        val detectedLabel = dao.getPref("detected_address_label").orEmpty()
        val detectedStreet = dao.getPref("detected_address_street").orEmpty()
        if (detectedLabel.isNotBlank() && detectedStreet.isNotBlank()) {
            val gpsAddr = DeliveryAddress(id = "addr_gps", label = detectedLabel, street = detectedStreet)
            dao.upsertAddress(gpsAddr.toEntity())
        }
        val localEmailSignedIn = dao.getPref("local_email_signed_in")?.toBooleanStrictOrNull() ?: false
        val localName = dao.getPref("local_user_name").orEmpty()
        val localEmail = dao.getPref("local_user_email").orEmpty()
        val localPhone = dao.getPref("local_user_phone").orEmpty()
        val localOnboarding = dao.getPref("local_onboarding_complete")?.toBooleanStrictOrNull() ?: false

        val savedAdminPassword = dao.getPref("admin_panel_password")?.takeIf { it.isNotBlank() } ?: "admin2009"
        val savedMaintenance = dao.getPref("admin_maintenance")?.toBooleanStrictOrNull() ?: false
        val savedAutoAccept = dao.getPref("admin_auto_accept")?.toBooleanStrictOrNull() ?: false
        val savedDeliveryFee = dao.getPref("admin_delivery_fee")?.toIntOrNull() ?: 10000
        val savedFreeFrom = dao.getPref("admin_free_from")?.toIntOrNull() ?: 80000
        val savedRadius = dao.getPref("admin_max_radius")?.toIntOrNull() ?: 15
        val savedSupportPhone = dao.getPref("admin_support_phone")?.takeIf { it.isNotBlank() } ?: "+998 71 200 00 00"
        val saved2fa = dao.getPref("admin_2fa")?.toBooleanStrictOrNull() ?: false
        val savedDeletedVendors = dao.getPref("admin_deleted_vendor_ids")
            .orEmpty().split(",").filter { it.isNotBlank() }.toSet()
        val savedDeletedDishes = dao.getPref("admin_deleted_dish_keys")
            .orEmpty().split(",").filter { it.isNotBlank() }.toSet()
        permanentDeletedVendorIds.clear()
        permanentDeletedVendorIds.addAll(savedDeletedVendors)
        permanentDeletedDishKeys.clear()
        permanentDeletedDishKeys.addAll(savedDeletedDishes)

        val savedZonesRaw = dao.getPref("admin_world_delivery_zones_json")
        val savedZones = if (savedZonesRaw.isNullOrBlank()) emptyList() else DeliveryZoneCatalog.deserializeZones(savedZonesRaw)
        val savedLat = dao.getPref("selected_address_lat")?.toDoubleOrNull()
        val savedLon = dao.getPref("selected_address_lon")?.toDoubleOrNull()
        val savedBotToken = dao.getPref("admin_telegram_bot_token").orEmpty()
        val savedBotUsername = dao.getPref("admin_telegram_bot_username").orEmpty()
        if (savedBotToken.isNotBlank()) {
            TelegramBotVerifier.setRuntimeConfig(savedBotToken, savedBotUsername)
        }

        _uiState.update { state ->
            state.copy(
                darkTheme = darkPref,
                notificationsEnabled = notifPref,
                appLanguage = savedLang,
                deletedVendorIds = savedDeletedVendors,
                deletedDishKeys = savedDeletedDishes,
                deliveryZones = savedZones,
                selectedAddressLat = savedLat,
                selectedAddressLon = savedLon,
                telegramBotConfigured = TelegramBotVerifier.isTokenConfigured(),
                telegramBotUsername = savedBotUsername.ifBlank { TelegramBotVerifier.activeBotUsername().orEmpty() },
                adminSettings = AdminSettings(
                    maintenanceMode = savedMaintenance,
                    autoAcceptOrders = savedAutoAccept,
                    deliveryFee = savedDeliveryFee,
                    freeDeliveryFrom = savedFreeFrom,
                    maxRadiusKm = savedRadius,
                    supportPhone = savedSupportPhone,
                    twoFactorRequired = saved2fa,
                    adminPassword = savedAdminPassword
                ),
                hasAutoDetectedAddress = hasDetectedLoc,
                showFirstLaunchLocationPrompt = !hasDetectedLoc,
                selectedAddressId = if (detectedLabel.isNotBlank()) "addr_gps" else (savedAddrId ?: state.selectedAddressId),
                localEmailSignedIn = localEmailSignedIn,
                currentUserName = if (state.currentUserUid == null && localEmailSignedIn && localName.isNotBlank()) localName else state.currentUserName,
                currentUserEmail = if (state.currentUserUid == null && localEmailSignedIn && localEmail.isNotBlank()) localEmail else state.currentUserEmail,
                currentUserPhone = if (state.currentUserUid == null && localEmailSignedIn && localPhone.isNotBlank()) localPhone else state.currentUserPhone,
                onboardingComplete = if (state.currentUserUid == null && localEmailSignedIn) localOnboarding else state.onboardingComplete
            )
        }
    }

    private fun observeRoomData() {
        viewModelScope.launch {
            dao.observeAddresses().collect { list ->
                if (list.isNotEmpty()) {
                    _uiState.update { state ->
                        val mapped = list.map { it.toModel() }
                        val validId = if (mapped.any { it.id == state.selectedAddressId }) state.selectedAddressId else mapped.first().id
                        state.copy(addresses = mapped, selectedAddressId = validId)
                    }
                }
            }
        }
        viewModelScope.launch {
            dao.observeFavoriteIds().collect { list ->
                if (_uiState.value.currentUserUid.isNullOrBlank()) {
                    _uiState.update { it.copy(favoriteIds = list.toSet()) }
                }
            }
        }
        viewModelScope.launch {
            dao.observeCart().collect { list ->
                _uiState.update { it.copy(cartItems = list.map { e -> e.toModel() }) }
            }
        }
    }

    private fun triggerBriefShimmer() {
        shimmerJob?.cancel()
        shimmerJob = viewModelScope.launch {
            _uiState.update { it.copy(isFeedLoading = true) }
            delay(280L)
            _uiState.update { it.copy(isFeedLoading = false) }
        }
    }

    // Navigation
    fun selectTab(tab: MainTab) {
        val mode = when (tab) {
            MainTab.PICKUP -> OrderMode.PICKUP
            MainTab.CART -> _uiState.value.orderMode
            else -> OrderMode.ORDER
        }
        _uiState.update { it.copy(orderMode = mode, screenStack = listOf(AppScreen.Tabs(tab))) }
    }

    fun setOrderModeInline(mode: OrderMode) {
        _uiState.update { it.copy(orderMode = mode) }
    }

    private fun syncStoreConfigToFirebase(
        zones: List<DeliveryZone> = _uiState.value.deliveryZones,
        closedVendorIds: Set<String> = _uiState.value.closedVendorIds,
        settings: AdminSettings = _uiState.value.adminSettings
    ) {
        if (_uiState.value.currentUserUid.isNullOrBlank() || !_uiState.value.isAdmin) return
        val zonesJson = DeliveryZoneCatalog.serializeZones(zones)
        viewModelScope.launch {
            repository.saveStoreConfig(
                deliveryZonesJson = zonesJson,
                closedVendorIds = closedVendorIds.toList(),
                supportPhone = settings.supportPhone,
                serviceFeePercent = 0,
                minOrderDefault = settings.freeDeliveryFrom,
                pickupAddress = "",
                pickupHours = "09:00 – 22:00",
                pickupPhone = settings.supportPhone,
                pickupInstructions = ""
            ).onFailure { err ->
                _toastMessage.tryEmit("Sozlamalar saqlanmadi: ${formatFriendlyError(err)}")
            }
        }
    }

    fun updateDeliveryZones(zones: List<DeliveryZone>) {
        if (!requireFirebaseAdmin("Yetkazish hududlarini saqlash")) return
        _uiState.update { it.copy(deliveryZones = zones) }
        val json = DeliveryZoneCatalog.serializeZones(zones)
        viewModelScope.launch(Dispatchers.IO) {
            dao.setPref(AppPrefEntity("admin_world_delivery_zones_json", json))
        }
        syncStoreConfigToFirebase(zones = zones)
        val activeCount = zones.count { it.enabled }
        _toastMessage.tryEmit("Yetkazish hududlari saqlandi (faol: $activeCount ta)")
    }

    fun navigateTo(screen: AppScreen) {
        _uiState.update { it.copy(screenStack = it.screenStack + screen) }
    }

    fun navigateBack(): Boolean {
        val current = _uiState.value.screenStack
        if (current.size <= 1) return false
        _uiState.update { it.copy(screenStack = it.screenStack.dropLast(1)) }
        return true
    }

    // Filters
    fun toggleCategory(categoryId: String) {
        _uiState.update { it.copy(selectedCategoryId = if (it.selectedCategoryId == categoryId) null else categoryId) }
        triggerBriefShimmer()
    }

    fun toggleFilter(tag: FilterTag) {
        _uiState.update { state ->
            val updated = if (state.activeFilters.contains(tag)) state.activeFilters - tag else state.activeFilters + tag
            state.copy(activeFilters = updated)
        }
        triggerBriefShimmer()
    }

    fun setMinRatingFilter(rating: Double?) {
        _uiState.update { it.copy(minRatingFilter = rating) }
        triggerBriefShimmer()
    }

    fun clearAllFilters() {
        _uiState.update { it.copy(selectedCategoryId = null, activeFilters = emptySet(), minRatingFilter = null) }
        triggerBriefShimmer()
    }

    // Promos
    fun copyAndApplyPromo(code: String) {
        runCatching {
            val clipboard = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Promokod", code))
        }
        applyPromoCode(code)
    }

    fun applyPromoCode(rawCode: String) {
        val code = rawCode.trim().uppercase()
        val remoteMatch = _uiState.value.promoCodes.firstOrNull { it.code.equals(code, ignoreCase = true) && it.active }
        if (remoteMatch != null) {
            _uiState.update { it.copy(appliedPromoCode = remoteMatch.code, promoError = null) }
            _toastMessage.tryEmit("${remoteMatch.code} qo'llandi: ${remoteMatch.title}")
        } else {
            _uiState.update { it.copy(promoError = "Promokod topilmadi") }
        }
    }

    fun removePromoCode() {
        _uiState.update { it.copy(appliedPromoCode = null, promoError = null) }
    }

    // Stories
    fun closeStory() { _uiState.update { it.copy(activeStory = null) } }

    // Search
    fun updateSearchQuery(query: String) { _uiState.update { it.copy(searchQuery = query) } }
    fun submitSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        _uiState.update { state ->
            val updated = (listOf(trimmed) + state.recentSearches.filterNot { it.equals(trimmed, ignoreCase = true) }).take(6)
            state.copy(searchQuery = trimmed, recentSearches = updated)
        }
    }
    fun removeRecentSearch(query: String) {
        _uiState.update { state -> state.copy(recentSearches = state.recentSearches.filterNot { it == query }) }
    }

    // Favorites (synced to Firebase /users/{uid})
    fun toggleFavorite(vendorId: String) {
        viewModelScope.launch {
            val currentFavs = _uiState.value.favoriteIds
            val isFav = currentFavs.contains(vendorId)
            val nextFavs = if (isFav) currentFavs - vendorId else currentFavs + vendorId
            _uiState.update { it.copy(favoriteIds = nextFavs) }
            if (isFav) {
                dao.removeFavorite(vendorId)
                _toastMessage.tryEmit("Sevimlilardan olib tashlandi")
            } else {
                dao.addFavorite(FavoriteEntity(vendorId))
                _toastMessage.tryEmit("Sevimlilarga qo'shildi")
            }
            _uiState.value.currentUserUid?.let { uid ->
                repository.updateUserFields(uid, mapOf("favoriteIds" to nextFavs.toList().take(200)))
            }
        }
    }

    // Addresses
    fun selectAddress(addressId: String) {
        _uiState.update { it.copy(selectedAddressId = addressId) }
        viewModelScope.launch { dao.setPref(AppPrefEntity("selected_address_id", addressId)) }
    }

    fun saveNewAddress(label: String, street: String, entrance: String, floor: String, apartment: String, comment: String) {
        if (street.isBlank()) return
        val newAddr = DeliveryAddress(
            id = "addr_${UUID.randomUUID().toString().take(8)}",
            label = label.ifBlank { "Manzil" },
            street = street.trim(),
            entrance = entrance.trim(),
            floor = floor.trim(),
            apartment = apartment.trim(),
            comment = comment.trim()
        )
        viewModelScope.launch {
            dao.upsertAddress(newAddr.toEntity())
            selectAddress(newAddr.id)
            _toastMessage.tryEmit("Yangi manzil saqlandi")
        }
    }

    fun deleteAddress(addressId: String) {
        if (_uiState.value.addresses.size <= 1) {
            _toastMessage.tryEmit("Kamida bitta manzil qolishi kerak")
            return
        }
        viewModelScope.launch {
            dao.deleteAddress(addressId)
            _toastMessage.tryEmit("Manzil o'chirildi")
        }
    }

    // Cart
    fun addToCart(vendor: Vendor, item: MenuItem, extraPrice: Int = 0, optionsLabel: String = "", quantity: Int = 1) {
        val currentVendorId = _uiState.value.cartItems.firstOrNull()?.vendorId
        if (currentVendorId != null && currentVendorId != vendor.id) {
            val currentName = _uiState.value.cartItems.firstOrNull()?.vendorName ?: ""
            _uiState.update {
                it.copy(pendingConflict = PendingCartConflict(currentName, vendor, item, extraPrice, optionsLabel, quantity))
            }
            return
        }
        insertOrIncrementCartItem(vendor, item, extraPrice, optionsLabel, quantity)
    }

    fun confirmReplaceCart() {
        val conflict = _uiState.value.pendingConflict ?: return
        viewModelScope.launch {
            dao.clearCart()
            _uiState.update { it.copy(pendingConflict = null, appliedPromoCode = null) }
            insertOrIncrementCartItem(conflict.newVendor, conflict.menuItem, conflict.extraPrice, conflict.optionsLabel, conflict.quantity)
        }
    }

    fun dismissCartConflict() { _uiState.update { it.copy(pendingConflict = null) } }

    private fun insertOrIncrementCartItem(vendor: Vendor, item: MenuItem, extraPrice: Int, optionsLabel: String, quantity: Int) {
        val key = "${item.id}|$optionsLabel"
        viewModelScope.launch {
            val existing = _uiState.value.cartItems.firstOrNull { it.uniqueKey == key }
            val newQty = (existing?.quantity ?: 0) + quantity
            val cartItem = CartItem(key, vendor.id, vendor.name, item.id, item.name, item.price, extraPrice, newQty, item.weight, optionsLabel, item.imageRes)
            dao.upsertCartItem(cartItem.toEntity())
            _toastMessage.tryEmit("${item.name} savatchaga qo'shildi")
        }
    }

    fun updateCartItemQuantity(uniqueKey: String, delta: Int) {
        val existing = _uiState.value.cartItems.firstOrNull { it.uniqueKey == uniqueKey } ?: return
        val nextQty = existing.quantity + delta
        viewModelScope.launch {
            if (nextQty <= 0) dao.deleteCartItem(uniqueKey)
            else dao.upsertCartItem(existing.copy(quantity = nextQty).toEntity())
        }
    }

    fun decrementMenuItemSimple(menuItemId: String) {
        val match = _uiState.value.cartItems.lastOrNull { it.menuItemId == menuItemId } ?: return
        updateCartItemQuantity(match.uniqueKey, -1)
    }

    fun clearCart() {
        viewModelScope.launch {
            dao.clearCart()
            _uiState.update {
                it.copy(
                    appliedPromoCode = null,
                    promoError = null,
                    selectedPayment = PaymentMethod.PAY_ON_DELIVERY
                )
            }
            _toastMessage.tryEmit("Savatcha tozalandi")
        }
    }

    // Checkout options
    fun toggleNeedCutlery(needed: Boolean) { _uiState.update { it.copy(needCutlery = needed) } }
    fun toggleLeaveAtDoor(value: Boolean) { _uiState.update { it.copy(leaveAtDoor = value) } }
    fun setScheduledTime(label: String) { _uiState.update { it.copy(scheduledTime = label) } }
    fun setPaymentMethod(method: PaymentMethod) { _uiState.update { it.copy(selectedPayment = method) } }
    fun setCourierTip(amount: Int) { _uiState.update { it.copy(courierTip = amount) } }
    fun setOrderComment(comment: String) { _uiState.update { it.copy(orderComment = comment) } }

    // Place order (writes directly to Firebase Firestore!)
    fun placeOrder() {
        val state = _uiState.value
        val uid = state.currentUserUid
        if (uid.isNullOrBlank()) {
            _toastMessage.tryEmit("Buyurtma berish uchun avval Google orqali hisobingizga kiring")
            navigateTo(AppScreen.Auth)
            return
        }
        val vendor = state.cartVendor ?: return
        if (state.cartItems.isEmpty()) return
        if (state.orderMode == OrderMode.ORDER && !state.isSelectedAddressServiceable) {
            _toastMessage.tryEmit("Siz joylashgan manzilga hali buyurtmalar bormaydi. Manzilni o'zgartiring yoki \"O'zim olib ketaman\" ni tanlang.")
            return
        }

        val orderId = "ord_${UUID.randomUUID().toString().take(8)}"
        val summary = state.cartItems.joinToString(", ") { "${it.quantity}× ${it.name}" }
        val addressText = if (state.orderMode == OrderMode.PICKUP) {
            "Olib ketish • ${vendor.address}"
        } else {
            "${state.selectedAddress.label} • ${state.selectedAddress.street}"
        }

        viewModelScope.launch {
            val res = repository.createOrder(
                orderId = orderId,
                userName = state.currentUserName,
                userPhone = state.currentUserPhone,
                restaurantId = vendor.id,
                restaurantName = vendor.name,
                imageKey = vendor.heroImageUri.orEmpty(),
                itemsSummary = summary,
                itemsCount = state.cartCount,
                totalAmount = state.cartGrandTotal,
                addressLabel = addressText,
                paymentLabel = state.selectedPayment.label
            )
            res.onSuccess {
                dao.clearCart()
                _uiState.update {
                    it.copy(
                        appliedPromoCode = null,
                        promoError = null,
                        courierTip = 0,
                        orderComment = "",
                        selectedPayment = PaymentMethod.PAY_ON_DELIVERY,
                        screenStack = listOf(AppScreen.Tabs(MainTab.HOME), AppScreen.Tracking(orderId))
                    )
                }
                _toastMessage.tryEmit("Buyurtma muvaffaqiyatli qabul qilindi!")
            }.onFailure { err ->
                _toastMessage.tryEmit("Buyurtma yuborilmadi: ${formatFriendlyError(err)}")
            }
        }
    }

    fun advanceOrderStageDemo(orderId: String) {
        val order = _uiState.value.orders.firstOrNull { it.id == orderId } ?: return
        val next = when (order.stage) {
            OrderStage.CONFIRMED -> OrderStage.PREPARING
            OrderStage.PREPARING -> OrderStage.COURIER_ON_WAY
            OrderStage.COURIER_ON_WAY -> OrderStage.ARRIVING
            OrderStage.ARRIVING -> OrderStage.DELIVERED
            OrderStage.DELIVERED -> return
        }
        if (_uiState.value.isAdmin) {
            updateOrderStageAdmin(orderId, next)
        } else {
            _toastMessage.tryEmit("Buyurtma holatini Admin panelidan yangilash mumkin")
        }
    }

    fun sendCourierMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val userMsg = ChatMessage("u_${System.currentTimeMillis()}", false, trimmed, "Hozir")
        _uiState.update { it.copy(chatMessages = it.chatMessages + userMsg) }
    }

    fun rateOrder(orderId: String, stars: Int) {
        val order = _uiState.value.orders.firstOrNull { it.id == orderId } ?: return
        viewModelScope.launch {
            if (!_uiState.value.currentUserUid.isNullOrBlank()) {
                repository.rateOrderCustomer(orderId, stars)
            }
            dao.upsertOrder(order.copy(userRating = stars).toEntity())
            _toastMessage.tryEmit("Bahoyingiz uchun rahmat ($stars ★)!")
        }
    }

    fun reorderFromHistory(order: OrderRecord) {
        val vendor = _uiState.value.vendors.firstOrNull { it.id == order.vendorId } ?: return
        val firstPopular = vendor.menu.firstOrNull() ?: return
        viewModelScope.launch {
            dao.clearCart()
            insertOrIncrementCartItem(vendor, firstPopular, 0, "", 1)
            selectTab(MainTab.CART)
        }
    }

    // Settings
    fun toggleDarkTheme(enabled: Boolean) {
        _uiState.update { it.copy(darkTheme = enabled) }
        viewModelScope.launch { dao.setPref(AppPrefEntity("dark_theme", enabled.toString())) }
    }

    fun toggleNotifications(enabled: Boolean) {
        _uiState.update { it.copy(notificationsEnabled = enabled) }
        viewModelScope.launch {
            dao.setPref(AppPrefEntity("notifications", enabled.toString()))
            _uiState.value.currentUserUid?.let { uid ->
                repository.updateUserFields(uid, mapOf("notificationsEnabled" to enabled))
            }
        }
    }

    fun setAuthLanguageInstant(lang: AppLanguage) {
        if (lang == _uiState.value.appLanguage) return
        _uiState.update { it.copy(appLanguage = lang) }
        viewModelScope.launch(Dispatchers.IO) {
            dao.setPref(AppPrefEntity("app_language", lang.code))
        }
        _uiState.value.currentUserUid?.let { uid ->
            viewModelScope.launch {
                repository.updateUserFields(uid, mapOf("languageCode" to lang.code))
            }
        }
    }

    fun updateAdminSettings(settings: AdminSettings) {
        _uiState.update { it.copy(adminSettings = settings) }
        viewModelScope.launch(Dispatchers.IO) {
            dao.setPref(AppPrefEntity("admin_maintenance", settings.maintenanceMode.toString()))
            dao.setPref(AppPrefEntity("admin_auto_accept", settings.autoAcceptOrders.toString()))
            dao.setPref(AppPrefEntity("admin_delivery_fee", settings.deliveryFee.toString()))
            dao.setPref(AppPrefEntity("admin_free_from", settings.freeDeliveryFrom.toString()))
            dao.setPref(AppPrefEntity("admin_max_radius", settings.maxRadiusKm.toString()))
            dao.setPref(AppPrefEntity("admin_support_phone", settings.supportPhone))
            dao.setPref(AppPrefEntity("admin_2fa", settings.twoFactorRequired.toString()))
            dao.setPref(AppPrefEntity("admin_panel_password", settings.adminPassword))
        }
        syncStoreConfigToFirebase(settings = settings)
    }

    fun changeAdminPassword(newPassword: String) {
        val clean = newPassword.trim()
        if (clean.length < 4) return
        val updated = _uiState.value.adminSettings.copy(adminPassword = clean)
        _uiState.update { it.copy(adminSettings = updated) }
        viewModelScope.launch(Dispatchers.IO) {
            dao.setPref(AppPrefEntity("admin_panel_password", clean))
        }
    }

    fun saveTelegramBotToken(rawToken: String) {
        val clean = rawToken.trim()
        if (_uiState.value.telegramBotIsSaving) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    telegramBotIsSaving = true,
                    telegramBotError = null,
                    telegramBotStatusMessage = null
                )
            }
            val verifyRes = TelegramBotVerifier.verifyToken(clean)
            verifyRes.onSuccess { username ->
                TelegramBotVerifier.setRuntimeConfig(clean, username)
                withContext(Dispatchers.IO) {
                    dao.setPref(AppPrefEntity("admin_telegram_bot_token", clean))
                    dao.setPref(AppPrefEntity("admin_telegram_bot_username", username))
                }
                val hasFirebaseAdmin = _uiState.value.currentUserUid != null
                var syncedFirebase = false
                var statusMsg = "@$username ulandi va saqlandi. Barcha ilovalarda ishlashi uchun Admin hisobingiz bilan kiring."
                if (hasFirebaseAdmin) {
                    val fbRes = repository.saveBotConfig(
                        botToken = clean,
                        botUsername = username,
                        enabled = true
                    )
                    if (fbRes.isSuccess) {
                        syncedFirebase = true
                        statusMsg = "@$username ulandi va saqlandi!"
                    } else {
                        statusMsg = "@$username ulandi (shu qurilmada saqlandi)."
                    }
                }
                _uiState.update {
                    it.copy(
                        telegramBotIsSaving = false,
                        telegramBotConfigured = true,
                        telegramBotUsername = username,
                        telegramBotSyncedFirebase = syncedFirebase,
                        telegramBotStatusMessage = statusMsg,
                        telegramBotError = null
                    )
                }
                _toastMessage.tryEmit("@$username ulandi!")
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        telegramBotIsSaving = false,
                        telegramBotError = err.message ?: "Token noto'g'ri",
                        telegramBotStatusMessage = null
                    )
                }
            }
        }
    }

    fun clearTelegramBotToken() {
        viewModelScope.launch {
            TelegramBotVerifier.setRuntimeConfig(null, null)
            withContext(Dispatchers.IO) {
                dao.setPref(AppPrefEntity("admin_telegram_bot_token", ""))
                dao.setPref(AppPrefEntity("admin_telegram_bot_username", ""))
            }
            val clearedFb = if (_uiState.value.currentUserUid != null) {
                repository.saveBotConfig(botToken = "", botUsername = "", enabled = false).isSuccess
            } else false
            _uiState.update {
                it.copy(
                    telegramBotConfigured = TelegramBotVerifier.isTokenConfigured(),
                    telegramBotUsername = "",
                    telegramBotSyncedFirebase = clearedFb && it.telegramBotSyncedFirebase,
                    telegramBotStatusMessage = "Bot tokeni o'chirildi",
                    telegramBotError = null
                )
            }
            _toastMessage.tryEmit("Bot tokeni o'chirildi")
        }
    }

    fun clearTelegramBotMessages() {
        _uiState.update { it.copy(telegramBotError = null, telegramBotStatusMessage = null) }
    }

    fun toggleVendorOpenAdmin(vendorId: String) {
        if (!requireFirebaseAdmin("Restoran holatini o'zgartirish")) return
        val next = if (vendorId in _uiState.value.closedVendorIds) {
            _uiState.value.closedVendorIds - vendorId
        } else {
            _uiState.value.closedVendorIds + vendorId
        }
        _uiState.update { it.copy(closedVendorIds = next) }
        syncStoreConfigToFirebase(closedVendorIds = next)
        val isNowClosed = vendorId in next
        _toastMessage.tryEmit(if (isNowClosed) "Restoran vaqtincha yopildi" else "Restoran ochildi")
    }

    fun changeLanguage(lang: AppLanguage) {
        if (lang == _uiState.value.appLanguage && !_uiState.value.isChangingLanguage) {
            _uiState.update { it.copy(screenStack = listOf(AppScreen.Tabs(MainTab.HOME))) }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isChangingLanguage = true,
                    changingToLanguage = lang
                )
            }
            // Persist selected language immediately on IO and sync to Firebase user profile
            withContext(Dispatchers.IO) {
                dao.setPref(AppPrefEntity("app_language", lang.code))
            }
            _uiState.value.currentUserUid?.let { uid ->
                repository.updateUserFields(uid, mapOf("languageCode" to lang.code))
            }
            // Allow spinning orbital language transition animation to play smoothly
            delay(950L)
            // Switch active app language AND automatically route straight to Home screen
            _uiState.update {
                it.copy(
                    appLanguage = lang,
                    screenStack = listOf(AppScreen.Tabs(MainTab.HOME))
                )
            }
            delay(280L)
            _uiState.update {
                it.copy(
                    isChangingLanguage = false,
                    changingToLanguage = null
                )
            }
        }
    }

    fun applyDetectedAddress(
        label: String,
        street: String,
        lat: Double? = null,
        lon: Double? = null
    ) {
        val cleanLabel = label.trim().ifBlank { "Manzil" }
        val cleanStreet = street.trim().ifBlank { cleanLabel }
        val gpsAddr = DeliveryAddress(
            id = "addr_gps",
            label = cleanLabel,
            street = cleanStreet
        )
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                dao.upsertAddress(gpsAddr.toEntity())
                dao.setPref(AppPrefEntity("selected_address_id", gpsAddr.id))
                dao.setPref(AppPrefEntity("has_detected_location", "true"))
                dao.setPref(AppPrefEntity("detected_address_label", cleanLabel))
                dao.setPref(AppPrefEntity("detected_address_street", cleanStreet))
                dao.setPref(AppPrefEntity("selected_address_lat", lat?.toString().orEmpty()))
                dao.setPref(AppPrefEntity("selected_address_lon", lon?.toString().orEmpty()))
            }
            _uiState.update { state ->
                val updated = listOf(gpsAddr) + state.addresses.filterNot { it.id == gpsAddr.id }
                state.copy(
                    addresses = updated,
                    selectedAddressId = gpsAddr.id,
                    selectedAddressLat = lat,
                    selectedAddressLon = lon,
                    hasAutoDetectedAddress = true,
                    showFirstLaunchLocationPrompt = false
                )
            }
            _uiState.value.currentUserUid?.let { uid ->
                val updates = mutableMapOf<String, Any>(
                    "addressLabel" to cleanLabel,
                    "addressStreet" to cleanStreet
                )
                if (lat != null) updates["addressLat"] = lat
                if (lon != null) updates["addressLon"] = lon
                repository.updateUserFields(uid, updates)
            }
            _toastMessage.tryEmit("$cleanLabel")
        }
    }

    fun dismissFirstLaunchLocationPrompt() {
        _uiState.update { it.copy(showFirstLaunchLocationPrompt = false) }
        viewModelScope.launch(Dispatchers.IO) {
            dao.setPref(AppPrefEntity("has_detected_location", "true"))
        }
    }

    fun openLocationPrompt() {
        _uiState.update { it.copy(showFirstLaunchLocationPrompt = true) }
    }

    fun showToast(message: String) { _toastMessage.tryEmit(message) }

    // Room mappers
    private fun DeliveryAddress.toEntity() = AddressEntity(id, label, street, entrance, floor, apartment, comment)
    private fun AddressEntity.toModel() = DeliveryAddress(id, label, street, entrance, floor, apartment, comment)

    private fun CartItem.toEntity() = CartItemEntity(
        uniqueKey, vendorId, vendorName, menuItemId, name, unitPrice, extraPrice, quantity, weight, selectedOptionsLabel, imageRes
    )
    private fun CartItemEntity.toModel() = CartItem(
        uniqueKey, vendorId, vendorName, menuItemId, name, unitPrice, extraPrice, quantity, weight, selectedOptionsLabel, imageRes
    )

    private fun OrderRecord.toEntity() = OrderEntity(
        id, vendorId, vendorName, vendorImageRes, itemsSummary, itemsCount, totalAmount,
        addressLabel, paymentLabel, stage.name, createdAt, userRating, isActive
    )
    private fun OrderEntity.toModel() = OrderRecord(
        id, vendorId, vendorName, vendorImageRes, itemsSummary, itemsCount, totalAmount,
        addressLabel, paymentLabel, enumValues<OrderStage>().firstOrNull { it.name == stageName } ?: OrderStage.DELIVERED,
        createdAt, userRating, isActive
    )
}
