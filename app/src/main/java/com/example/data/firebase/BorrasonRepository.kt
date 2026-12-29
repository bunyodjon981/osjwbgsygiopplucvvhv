package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.OrderStage
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

sealed interface StreamState<out T> {
    data object Loading : StreamState<Nothing>
    data class Success<T>(val data: T) : StreamState<T>
    data class Error(val message: String) : StreamState<Nothing>
}

class BorrasonRepository(private val appContext: Context) {

    private val db: FirebaseFirestore by lazy {
        val dbId = appContext.getString(R.string.firestore_database_id)
        FirebaseFirestore.getInstance(dbId)
    }

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    private fun extractFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    fun isVerifiedOwnerAdmin(user: FirebaseUser?): Boolean {
        if (user == null) return false
        return user.isEmailVerified && user.email.equals(ADMIN_OWNER_EMAIL, ignoreCase = true)
    }

    suspend fun checkIsAdmin(user: FirebaseUser?): Boolean {
        if (user == null) return false
        if (isVerifiedOwnerAdmin(user)) return true
        val uidDocExists = try {
            db.collection("admins").document(user.uid).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
        if (uidDocExists) return true
        val emailLower = user.email?.trim()?.lowercase().orEmpty()
        if (user.isEmailVerified && emailLower.isNotBlank()) {
            val matchesPrimary = try {
                val cfg = db.collection("admin_config").document("primary").get().await()
                cfg.exists() && cfg.getString("email")?.trim()?.lowercase() == emailLower
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                false
            }
            if (matchesPrimary) {
                ensureOwnAdminRecord(user, isPrimary = true)
                return true
            }
        }
        return false
    }

    private suspend fun ensureOwnAdminRecord(user: FirebaseUser, isPrimary: Boolean) {
        val emailLower = user.email?.trim()?.lowercase().orEmpty()
        if (emailLower.isBlank()) return
        val displayName = (user.displayName?.takeIf { it.isNotBlank() } ?: "Admin").take(100)
        try {
            val adminRef = db.collection("admins").document(user.uid)
            val snap = adminRef.get().await()
            if (!snap.exists()) {
                val record = hashMapOf<String, Any>(
                    "uid" to user.uid,
                    "email" to emailLower.take(200),
                    "displayName" to displayName,
                    "isPrimary" to isPrimary,
                    "addedAt" to FieldValue.serverTimestamp()
                )
                adminRef.set(record).await()
            }
            val cfgRef = db.collection("admin_config").document("primary")
            val cfgSnap = cfgRef.get().await()
            if (cfgSnap.exists() &&
                cfgSnap.getString("email")?.trim()?.lowercase() == emailLower &&
                cfgSnap.getString("uid").isNullOrBlank()
            ) {
                cfgRef.update(
                    mapOf(
                        "uid" to user.uid,
                        "displayName" to displayName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Best-effort permanent record sync
        }
    }

    /**
     * Called when signing in with Google from the Admin Panel.
     * - If the user is already an admin, ensures their /admins/{uid} doc is saved permanently.
     * - If no primary admin has been claimed yet in Firestore, atomically claims
     *   /admin_config/primary and /admins/{uid} so this Google account becomes the permanent admin.
     * - Otherwise returns Result.success(false).
     */
    suspend fun claimPrimaryAdminOrEnsureRecord(user: FirebaseUser): Result<Boolean> {
        return try {
            if (checkIsAdmin(user)) {
                ensureOwnAdminRecord(user, isPrimary = true)
                return Result.success(true)
            }
            val emailLower = user.email?.trim()?.lowercase().orEmpty()
            if (!user.isEmailVerified || emailLower.length < 3) {
                return Result.success(false)
            }
            val cfgRef = db.collection("admin_config").document("primary")
            val cfgSnap = try {
                cfgRef.get().await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Non-admin trying to read an already-claimed /admin_config/primary gets PERMISSION_DENIED
                return Result.success(false)
            }
            if (cfgSnap.exists()) {
                return Result.success(false)
            }
            val displayName = (user.displayName?.takeIf { it.isNotBlank() } ?: "Admin").take(100)
            val batch = db.batch()
            batch.set(
                cfgRef,
                hashMapOf<String, Any>(
                    "uid" to user.uid,
                    "email" to emailLower.take(200),
                    "displayName" to displayName,
                    "claimedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("admins").document(user.uid),
                hashMapOf<String, Any>(
                    "uid" to user.uid,
                    "email" to emailLower.take(200),
                    "displayName" to displayName,
                    "isPrimary" to true,
                    "addedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                Result.success(false)
            } else {
                handleFirestoreError(e, OperationType.WRITE, "admin_config/primary")
                Result.failure(e)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observePrimaryAdminConfig(): Flow<StreamState<AdminConfigDoc?>> =
        db.collection("admin_config").document("primary")
            .snapshots()
            .map<DocumentSnapshot, StreamState<AdminConfigDoc?>> { snap ->
                val cfg = if (snap.exists()) {
                    snap.toObject(AdminConfigDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
                StreamState.Success(cfg)
            }
            .catch { err ->
                val fsErr = extractFirestoreError(err)
                if (fsErr != null) {
                    emit(StreamState.Error(fsErr.message ?: "Admin ma'lumoti yuklanmadi"))
                } else if (err is CancellationException) {
                    throw err
                } else {
                    emit(StreamState.Error(err.message ?: "Xatolik yuz berdi"))
                }
            }

    fun observeAdmins(): Flow<StreamState<List<AdminRecordDoc>>> =
        db.collection("admins")
            .snapshots()
            .map<com.google.firebase.firestore.QuerySnapshot, StreamState<List<AdminRecordDoc>>> { snap ->
                val list = snap.documents.mapNotNull {
                    it.toObject(AdminRecordDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                StreamState.Success(list)
            }
            .catch { err ->
                val fsErr = extractFirestoreError(err)
                if (fsErr != null) {
                    emit(StreamState.Error(fsErr.message ?: "Adminlar ro'yxati yuklanmadi"))
                } else if (err is CancellationException) {
                    throw err
                } else {
                    emit(StreamState.Error(err.message ?: "Xatolik yuz berdi"))
                }
            }

    suspend fun updatePrimaryAdminEmail(newEmail: String, newDisplayName: String = "Admin"): Result<Unit> {
        val cleanEmail = newEmail.trim().lowercase().take(200)
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".") || cleanEmail.length < 5) {
            return Result.failure(IllegalArgumentException("To'g'ri Google (Gmail) manzilini kiriting"))
        }
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("Avval Admin Google hisobi bilan kiring"))
        return try {
            val cfgRef = db.collection("admin_config").document("primary")
            val snap = cfgRef.get().await()
            val cleanName = newDisplayName.trim().ifBlank { "Admin" }.take(100)
            if (!snap.exists()) {
                val initBatch = db.batch()
                val ownerEmail = currentUser.email?.trim()?.lowercase().orEmpty().take(200)
                val ownerName = (currentUser.displayName?.takeIf { it.isNotBlank() } ?: "Admin").take(100)
                initBatch.set(
                    cfgRef,
                    hashMapOf<String, Any>(
                        "uid" to currentUser.uid,
                        "email" to ownerEmail,
                        "displayName" to ownerName,
                        "claimedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                initBatch.set(
                    db.collection("admins").document(currentUser.uid),
                    hashMapOf<String, Any>(
                        "uid" to currentUser.uid,
                        "email" to ownerEmail,
                        "displayName" to ownerName,
                        "isPrimary" to true,
                        "addedAt" to FieldValue.serverTimestamp()
                    )
                )
                initBatch.commit().await()
            }
            cfgRef.update(
                mapOf(
                    "uid" to "",
                    "email" to cleanEmail,
                    "displayName" to cleanName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, OperationType.UPDATE, "admin_config/primary")
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun removeAdminRecord(uid: String): Result<Unit> {
        return try {
            db.collection("admins").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, OperationType.DELETE, "admins/$uid")
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- User Profile ---
    fun observeUserProfile(uid: String): Flow<StreamState<UserProfileDoc?>> =
        db.collection("users").document(uid)
            .snapshots()
            .map<DocumentSnapshot, StreamState<UserProfileDoc?>> { snap ->
                val profile = if (snap.exists()) {
                    snap.toObject(UserProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
                StreamState.Success(profile)
            }
            .catch { err ->
                val fsErr = extractFirestoreError(err)
                if (fsErr != null) {
                    handleFirestoreError(fsErr, OperationType.GET, "users/$uid")
                    emit(StreamState.Error(fsErr.message ?: "Profil yuklanmadi"))
                } else if (err is CancellationException) {
                    throw err
                } else {
                    emit(StreamState.Error(err.message ?: "Xatolik yuz berdi"))
                }
            }

    fun observeAllUsers(): Flow<StreamState<List<UserProfileDoc>>> =
        db.collection("users")
            .snapshots()
            .map<com.google.firebase.firestore.QuerySnapshot, StreamState<List<UserProfileDoc>>> { snap ->
                val list = snap.documents.mapNotNull {
                    it.toObject(UserProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                StreamState.Success(list)
            }
            .catch { err ->
                val fsErr = extractFirestoreError(err)
                if (fsErr != null) {
                    handleFirestoreError(fsErr, OperationType.LIST, "users")
                    emit(StreamState.Error(fsErr.message ?: "Foydalanuvchilar yuklanmadi"))
                } else if (err is CancellationException) {
                    throw err
                } else {
                    emit(StreamState.Error(err.message ?: "Xatolik yuz berdi"))
                }
            }

    suspend fun ensureUserProfile(
        user: FirebaseUser,
        languageCode: String? = null
    ): Result<UserProfileDoc> {
        val path = "users/${user.uid}"
        return try {
            val ref = db.collection("users").document(user.uid)
            val snap = ref.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (existing != null) return Result.success(existing)
            }
            val payload = hashMapOf<String, Any?>(
                "userId" to user.uid,
                "displayName" to (user.displayName?.takeIf { it.isNotBlank() } ?: "Mijoz").take(100),
                "email" to (user.email ?: "").take(200),
                "phone" to (user.phoneNumber ?: "").take(30),
                "addressLabel" to "",
                "addressStreet" to "",
                "languageCode" to languageCode?.take(10),
                "favoriteIds" to emptyList<String>(),
                "onboardingComplete" to false,
                "notificationsEnabled" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            val created = ref.get().await().toObject(UserProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: UserProfileDoc(
                    id = user.uid,
                    userId = user.uid,
                    displayName = user.displayName ?: "Mijoz",
                    email = user.email ?: "",
                    onboardingComplete = false,
                    notificationsEnabled = true
                )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun completeOnboarding(
        uid: String,
        displayName: String,
        phone: String,
        addressLabel: String,
        addressStreet: String
    ): Result<Unit> = updateUserFields(
        uid = uid,
        updates = mapOf(
            "displayName" to displayName.trim().ifBlank { "Mijoz" }.take(100),
            "phone" to phone.trim().take(30),
            "addressLabel" to addressLabel.trim().ifBlank { "Uy" }.take(60),
            "addressStreet" to addressStreet.trim().take(200),
            "onboardingComplete" to true,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    )

    suspend fun updateUserFields(uid: String, updates: Map<String, Any>): Result<Unit> {
        val path = "users/$uid"
        return try {
            val ref = db.collection("users").document(uid)
            val currentUser = auth.currentUser
            if (currentUser != null && currentUser.uid == uid) {
                val snap = ref.get().await()
                if (!snap.exists()) {
                    ensureUserProfile(currentUser)
                }
            }
            val safeUpdates = updates.toMutableMap()
            safeUpdates["updatedAt"] = FieldValue.serverTimestamp()
            ref.update(safeUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Restaurants & Dishes ---
    fun observeRestaurants(): Flow<StreamState<List<RestaurantDoc>>> =
        db.collection("restaurants")
            .snapshots()
            .map<com.google.firebase.firestore.QuerySnapshot, StreamState<List<RestaurantDoc>>> { snap ->
                val list = snap.documents.mapNotNull {
                    it.toObject(RestaurantDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                StreamState.Success(list)
            }
            .catch { err ->
                val fsErr = extractFirestoreError(err)
                if (fsErr != null) {
                    handleFirestoreError(fsErr, OperationType.LIST, "restaurants")
                    emit(StreamState.Error(fsErr.message ?: "Restoranlar yuklanmadi"))
                } else if (err is CancellationException) {
                    throw err
                } else {
                    emit(StreamState.Error(err.message ?: "Xatolik yuz berdi"))
                }
            }

    fun observeDishes(restaurantId: String): Flow<StreamState<List<DishDoc>>> =
        db.collection("restaurants").document(restaurantId).collection("dishes")
            .snapshots()
            .map<com.google.firebase.firestore.QuerySnapshot, StreamState<List<DishDoc>>> { snap ->
                val list = snap.documents.mapNotNull {
                    it.toObject(DishDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                StreamState.Success(list)
            }
            .catch { err ->
                val fsErr = extractFirestoreError(err)
                if (fsErr != null) {
                    handleFirestoreError(fsErr, OperationType.LIST, "restaurants/$restaurantId/dishes")
                    emit(StreamState.Error(fsErr.message ?: "Taomlar yuklanmadi"))
                } else if (err is CancellationException) {
                    throw err
                } else {
                    emit(StreamState.Error(err.message ?: "Xatolik yuz berdi"))
                }
            }

    suspend fun fetchDishesOnce(restaurantId: String): List<DishDoc> = try {
        val snap = db.collection("restaurants").document(restaurantId).collection("dishes").get().await()
        snap.documents.mapNotNull {
            it.toObject(DishDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.LIST, "restaurants/$restaurantId/dishes")
        emptyList()
    }

    suspend fun upsertRestaurant(
        restaurantId: String? = null,
        name: String,
        cuisine: String,
        categoryIds: List<String>,
        etaMin: Int,
        etaMax: Int,
        deliveryFee: Int,
        discountPercent: Int?,
        promoText: String?,
        address: String,
        workingHours: String,
        imageKey: String,
        rating: Double = 4.8,
        ultima: Boolean = false,
        open247: Boolean = false
    ): Result<String> {
        val docId = (restaurantId?.takeIf { it.isNotBlank() } ?: "rest_${UUID.randomUUID().toString().take(8)}")
        val path = "restaurants/$docId"
        return try {
            val safeMin = etaMin.coerceIn(1, 240)
            val safeMax = etaMax.coerceIn(safeMin, 300)
            val ref = db.collection("restaurants").document(docId)
            if (restaurantId.isNullOrBlank()) {
                val payload = hashMapOf<String, Any?>(
                    "name" to name.trim().take(100),
                    "cuisine" to cuisine.trim().take(140),
                    "categoryIds" to categoryIds.take(10),
                    "rating" to rating.coerceIn(0.0, 5.0),
                    "reviewCount" to 0,
                    "etaMin" to safeMin,
                    "etaMax" to safeMax,
                    "distanceKm" to "",
                    "deliveryFee" to deliveryFee.coerceAtLeast(0),
                    "freeDeliveryFrom" to 60000,
                    "minOrder" to 25000,
                    "discountPercent" to discountPercent?.coerceIn(0, 90),
                    "promoBadgeAmount" to discountPercent?.takeIf { it > 0 }?.let { "-$it%" },
                    "promoText" to promoText?.trim()?.takeIf { it.isNotEmpty() }?.take(140),
                    "open247" to open247,
                    "hasPickup" to true,
                    "ultima" to ultima,
                    "address" to address.trim().ifBlank { "Toshkent" }.take(200),
                    "workingHours" to workingHours.trim().ifBlank { "09:00 – 23:00" }.take(60),
                    "imageKey" to imageKey.take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            } else {
                val updates = hashMapOf<String, Any?>(
                    "name" to name.trim().take(100),
                    "cuisine" to cuisine.trim().take(140),
                    "categoryIds" to categoryIds.take(10),
                    "etaMin" to safeMin,
                    "etaMax" to safeMax,
                    "deliveryFee" to deliveryFee.coerceAtLeast(0),
                    "discountPercent" to discountPercent?.coerceIn(0, 90),
                    "promoBadgeAmount" to discountPercent?.takeIf { it > 0 }?.let { "-$it%" },
                    "promoText" to promoText?.trim()?.takeIf { it.isNotEmpty() }?.take(140),
                    "ultima" to ultima,
                    "open247" to open247,
                    "address" to address.trim().ifBlank { "Toshkent" }.take(200),
                    "workingHours" to workingHours.trim().ifBlank { "09:00 – 23:00" }.take(60),
                    "imageKey" to imageKey.take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.update(updates).await()
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRestaurant(restaurantId: String): Result<Unit> {
        val path = "restaurants/$restaurantId"
        return try {
            val dishes = db.collection("restaurants").document(restaurantId).collection("dishes").get().await()
            for (d in dishes.documents) {
                d.reference.delete().await()
            }
            db.collection("restaurants").document(restaurantId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertDish(
        restaurantId: String,
        dishId: String? = null,
        category: String,
        name: String,
        description: String,
        price: Int,
        oldPrice: Int?,
        weight: String,
        imageKey: String,
        popular: Boolean,
        imageUrls: List<String> = emptyList()
    ): Result<String> {
        val docId = dishId?.takeIf { it.isNotBlank() } ?: "dish_${UUID.randomUUID().toString().take(8)}"
        val path = "restaurants/$restaurantId/dishes/$docId"
        val cleanUrls = imageUrls.filter { it.isNotBlank() }.take(6)
        return try {
            val ref = db.collection("restaurants").document(restaurantId).collection("dishes").document(docId)
            if (dishId.isNullOrBlank()) {
                val payload = hashMapOf<String, Any?>(
                    "restaurantId" to restaurantId,
                    "category" to category.trim().ifBlank { "Asosiy" }.take(60),
                    "name" to name.trim().take(120),
                    "description" to description.trim().take(500),
                    "price" to price.coerceAtLeast(0),
                    "oldPrice" to oldPrice?.takeIf { it > price },
                    "weight" to weight.trim().ifBlank { "300 g" }.take(40),
                    "calories" to "450 kkal",
                    "imageKey" to imageKey.take(500),
                    "imageUrls" to cleanUrls.takeIf { it.isNotEmpty() },
                    "popular" to popular,
                    "likePercent" to 0,
                    "likeCount" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            } else {
                val updates = hashMapOf<String, Any?>(
                    "category" to category.trim().ifBlank { "Asosiy" }.take(60),
                    "name" to name.trim().take(120),
                    "description" to description.trim().take(500),
                    "price" to price.coerceAtLeast(0),
                    "oldPrice" to oldPrice?.takeIf { it > price },
                    "weight" to weight.trim().ifBlank { "300 g" }.take(40),
                    "imageKey" to imageKey.take(500),
                    "imageUrls" to cleanUrls.takeIf { it.isNotEmpty() },
                    "popular" to popular,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.update(updates).await()
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDish(restaurantId: String, dishId: String): Result<Unit> {
        val path = "restaurants/$restaurantId/dishes/$dishId"
        return try {
            db.collection("restaurants").document(restaurantId).collection("dishes").document(dishId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Promo Codes ---
    fun observePromos(): Flow<StreamState<List<PromoCodeDoc>>> =
        db.collection("promos")
            .snapshots()
            .map<com.google.firebase.firestore.QuerySnapshot, StreamState<List<PromoCodeDoc>>> { snap ->
                val list = snap.documents.mapNotNull {
                    it.toObject(PromoCodeDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                StreamState.Success(list)
            }
            .catch { err ->
                val fsErr = extractFirestoreError(err)
                if (fsErr != null) {
                    handleFirestoreError(fsErr, OperationType.LIST, "promos")
                    emit(StreamState.Error(fsErr.message ?: "Promokodlar yuklanmadi"))
                } else if (err is CancellationException) {
                    throw err
                } else {
                    emit(StreamState.Error(err.message ?: "Xatolik yuz berdi"))
                }
            }

    suspend fun createPromo(
        code: String,
        title: String,
        description: String,
        discountType: String,
        discountValue: Int,
        minOrder: Int,
        showPopup: Boolean = true,
        imageUrl: String? = null
    ): Result<Unit> {
        val cleanCode = code.trim().uppercase().replace(Regex("[^A-Z0-9_-]"), "")
        if (cleanCode.length < 2) return Result.failure(IllegalArgumentException("Promokod kamida 2 belgi bo'lsin"))
        val docId = "promo_${cleanCode.lowercase()}"
        val path = "promos/$docId"
        return try {
            val payload = hashMapOf<String, Any?>(
                "code" to cleanCode.take(30),
                "title" to title.trim().ifBlank { cleanCode }.take(100),
                "description" to description.trim().take(240),
                "discountType" to discountType.takeIf { it in listOf("PERCENT", "FIXED", "FREE_DELIVERY") }.orEmpty().ifEmpty { "FIXED" },
                "discountValue" to discountValue.coerceIn(0, 5_000_000),
                "minOrder" to minOrder.coerceIn(0, 10_000_000),
                "active" to true,
                "showPopup" to showPopup,
                "imageUrl" to imageUrl?.takeIf { it.isNotBlank() }?.take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("promos").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePromoActive(promoId: String, active: Boolean): Result<Unit> = try {
        db.collection("promos").document(promoId).update(
            mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "promos/$promoId")
        Result.failure(e)
    }

    suspend fun deletePromo(promoId: String): Result<Unit> = try {
        db.collection("promos").document(promoId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "promos/$promoId")
        Result.failure(e)
    }

    // --- Broadcast Notifications ---
    fun observeNotifications(): Flow<StreamState<List<BroadcastNotificationDoc>>> =
        db.collection("notifications")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(30)
            .snapshots()
            .map<com.google.firebase.firestore.QuerySnapshot, StreamState<List<BroadcastNotificationDoc>>> { snap ->
                val list = snap.documents.mapNotNull {
                    it.toObject(BroadcastNotificationDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                StreamState.Success(list)
            }
            .catch { err ->
                val fsErr = extractFirestoreError(err)
                if (fsErr != null) {
                    handleFirestoreError(fsErr, OperationType.LIST, "notifications")
                    emit(StreamState.Error(fsErr.message ?: "Bildirishnomalar yuklanmadi"))
                } else if (err is CancellationException) {
                    throw err
                } else {
                    emit(StreamState.Error(err.message ?: "Xatolik yuz berdi"))
                }
            }

    suspend fun sendNotification(
        title: String,
        body: String,
        promoCode: String?,
        targetSegment: String = "ALL"
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Tizimga kirmagansiz"))
        val docId = "notif_${UUID.randomUUID().toString().take(8)}"
        val path = "notifications/$docId"
        return try {
            val payload = hashMapOf<String, Any?>(
                "title" to title.trim().take(120),
                "body" to body.trim().take(500),
                "promoCode" to promoCode?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }?.take(30),
                "targetSegment" to if (targetSegment == "ACTIVE") "ACTIVE" else "ALL",
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("notifications").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNotification(notifId: String): Result<Unit> = try {
        db.collection("notifications").document(notifId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "notifications/$notifId")
        Result.failure(e)
    }

    // --- Orders ---
    fun observeMyOrders(uid: String): Flow<StreamState<List<CustomerOrderDoc>>> =
        db.collection("orders")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map<com.google.firebase.firestore.QuerySnapshot, StreamState<List<CustomerOrderDoc>>> { snap ->
                val list = snap.documents.mapNotNull {
                    it.toObject(CustomerOrderDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                StreamState.Success(list)
            }
            .catch { err ->
                val fsErr = extractFirestoreError(err)
                if (fsErr != null) {
                    handleFirestoreError(fsErr, OperationType.LIST, "orders")
                    emit(StreamState.Error(fsErr.message ?: "Buyurtmalar yuklanmadi"))
                } else if (err is CancellationException) {
                    throw err
                } else {
                    emit(StreamState.Error(err.message ?: "Xatolik yuz berdi"))
                }
            }

    fun observeAllOrders(): Flow<StreamState<List<CustomerOrderDoc>>> =
        db.collection("orders")
            .snapshots()
            .map<com.google.firebase.firestore.QuerySnapshot, StreamState<List<CustomerOrderDoc>>> { snap ->
                val list = snap.documents.mapNotNull {
                    it.toObject(CustomerOrderDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                StreamState.Success(list)
            }
            .catch { err ->
                val fsErr = extractFirestoreError(err)
                if (fsErr != null) {
                    handleFirestoreError(fsErr, OperationType.LIST, "orders")
                    emit(StreamState.Error(fsErr.message ?: "Buyurtmalar yuklanmadi"))
                } else if (err is CancellationException) {
                    throw err
                } else {
                    emit(StreamState.Error(err.message ?: "Xatolik yuz berdi"))
                }
            }

    suspend fun createOrder(
        orderId: String,
        userName: String,
        userPhone: String,
        restaurantId: String,
        restaurantName: String,
        imageKey: String,
        itemsSummary: String,
        itemsCount: Int,
        totalAmount: Int,
        addressLabel: String,
        paymentLabel: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Tizimga kirmagansiz"))
        val path = "orders/$orderId"
        return try {
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "userName" to userName.trim().ifBlank { "Mijoz" }.take(100),
                "userPhone" to userPhone.trim().take(30),
                "restaurantId" to restaurantId.take(128),
                "restaurantName" to restaurantName.take(100),
                "imageKey" to imageKey.take(500),
                "itemsSummary" to itemsSummary.take(800),
                "itemsCount" to itemsCount.coerceIn(1, 500),
                "totalAmount" to totalAmount.coerceIn(0, 100_000_000),
                "addressLabel" to addressLabel.take(240),
                "paymentLabel" to paymentLabel.take(60),
                "stage" to "CONFIRMED",
                "userRating" to 0,
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("orders").document(orderId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStageAdmin(orderId: String, stage: OrderStage): Result<Unit> = try {
        db.collection("orders").document(orderId).update(
            mapOf(
                "stage" to stage.name,
                "active" to (stage != OrderStage.DELIVERED),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "orders/$orderId")
        Result.failure(e)
    }

    suspend fun rateOrderCustomer(orderId: String, stars: Int): Result<Unit> = try {
        db.collection("orders").document(orderId).update(
            mapOf(
                "userRating" to stars.coerceIn(0, 5),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "orders/$orderId")
        Result.failure(e)
    }

    // --- Store Config (public signed-in readable, admin-only writable) ---
    fun observeStoreConfig(): Flow<StreamState<StoreConfigDoc?>> =
        db.collection("store_config").document("public_config")
            .snapshots()
            .map<DocumentSnapshot, StreamState<StoreConfigDoc?>> { snap ->
                val cfg = if (snap.exists()) {
                    snap.toObject(StoreConfigDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
                StreamState.Success(cfg)
            }
            .catch { err ->
                val fsErr = extractFirestoreError(err)
                if (fsErr != null) {
                    handleFirestoreError(fsErr, OperationType.GET, "store_config/public_config")
                    emit(StreamState.Error(fsErr.message ?: "Sozlamalar yuklanmadi"))
                } else if (err is CancellationException) {
                    throw err
                } else {
                    emit(StreamState.Error(err.message ?: "Xatolik yuz berdi"))
                }
            }

    suspend fun saveStoreConfig(
        deliveryZonesJson: String,
        closedVendorIds: List<String>,
        supportPhone: String,
        serviceFeePercent: Int,
        minOrderDefault: Int,
        pickupAddress: String,
        pickupHours: String,
        pickupPhone: String,
        pickupInstructions: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Admin hisobingiz bilan kiring"))
        val path = "store_config/public_config"
        return try {
            val payload = hashMapOf<String, Any>(
                "deliveryZonesJson" to deliveryZonesJson.take(20_000),
                "closedVendorIds" to closedVendorIds.distinct().take(500),
                "supportPhone" to supportPhone.trim().take(40),
                "serviceFeePercent" to serviceFeePercent.coerceIn(0, 50),
                "minOrderDefault" to minOrderDefault.coerceIn(0, 5_000_000),
                "pickupAddress" to pickupAddress.trim().take(300),
                "pickupHours" to pickupHours.trim().take(100),
                "pickupPhone" to pickupPhone.trim().take(40),
                "pickupInstructions" to pickupInstructions.trim().take(500),
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("store_config").document("public_config").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Admin-Only Telegram Bot Configuration ---
    fun observeBotConfig(): Flow<StreamState<BotConfigDoc?>> =
        db.collection("app_settings").document("telegram_bot")
            .snapshots()
            .map<DocumentSnapshot, StreamState<BotConfigDoc?>> { snap ->
                val cfg = if (snap.exists()) {
                    snap.toObject(BotConfigDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
                StreamState.Success(cfg)
            }
            .catch { err ->
                val fsErr = extractFirestoreError(err)
                if (fsErr != null) {
                    handleFirestoreError(fsErr, OperationType.GET, "app_settings/telegram_bot")
                    emit(StreamState.Error(fsErr.message ?: "Bot sozlamalari yuklanmadi"))
                } else if (err is CancellationException) {
                    throw err
                } else {
                    emit(StreamState.Error(err.message ?: "Xatolik yuz berdi"))
                }
            }

    suspend fun saveBotConfig(
        botToken: String,
        botUsername: String,
        enabled: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Admin hisobingiz bilan kirmagansiz"))
        val path = "app_settings/telegram_bot"
        return try {
            val payload = hashMapOf<String, Any>(
                "botToken" to botToken.trim().take(200),
                "botUsername" to botUsername.trim().removePrefix("@").take(64),
                "enabled" to enabled,
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("app_settings").document("telegram_bot").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // Convenience combined flow for Home admin/catalog sync
    fun observeCatalogSummary(): Flow<Pair<Int, Int>> = combine(
        observeRestaurants(),
        observePromos()
    ) { r, p ->
        val rc = (r as? StreamState.Success)?.data?.size ?: 0
        val pc = (p as? StreamState.Success)?.data?.count { it.active } ?: 0
        rc to pc
    }
}
