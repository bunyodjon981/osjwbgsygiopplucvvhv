package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "addresses")
data class AddressEntity(
    @PrimaryKey val id: String,
    val label: String,
    val street: String,
    val entrance: String,
    val floor: String,
    val apartment: String,
    val comment: String
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val vendorId: String
)

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey val id: String,
    val vendorId: String,
    val vendorName: String,
    val vendorImageRes: Int,
    val itemsSummary: String,
    val itemsCount: Int,
    val totalAmount: Int,
    val addressLabel: String,
    val paymentLabel: String,
    val stageName: String,
    val createdAt: Long,
    val userRating: Int,
    val isActive: Boolean
)

@Entity(tableName = "cart_items")
data class CartItemEntity(
    @PrimaryKey val uniqueKey: String,
    val vendorId: String,
    val vendorName: String,
    val menuItemId: String,
    val name: String,
    val unitPrice: Int,
    val extraPrice: Int,
    val quantity: Int,
    val weight: String,
    val selectedOptionsLabel: String,
    val imageRes: Int
)

@Entity(tableName = "app_prefs")
data class AppPrefEntity(
    @PrimaryKey val key: String,
    val value: String
)

@Dao
interface TezEdaDao {
    @Query("SELECT * FROM addresses ORDER BY id ASC")
    fun observeAddresses(): Flow<List<AddressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAddress(address: AddressEntity)

    @Query("DELETE FROM addresses WHERE id = :id")
    suspend fun deleteAddress(id: String)

    @Query("SELECT vendorId FROM favorites")
    fun observeFavoriteIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(entity: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE vendorId = :vendorId")
    suspend fun removeFavorite(vendorId: String)

    @Query("SELECT * FROM orders ORDER BY createdAt DESC")
    fun observeOrders(): Flow<List<OrderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOrder(order: OrderEntity)

    @Query("SELECT * FROM cart_items")
    fun observeCart(): Flow<List<CartItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCartItem(item: CartItemEntity)

    @Query("DELETE FROM cart_items WHERE uniqueKey = :uniqueKey")
    suspend fun deleteCartItem(uniqueKey: String)

    @Query("DELETE FROM cart_items")
    suspend fun clearCart()

    @Query("SELECT value FROM app_prefs WHERE key = :key LIMIT 1")
    suspend fun getPref(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setPref(pref: AppPrefEntity)
}

@Database(
    entities = [
        AddressEntity::class,
        FavoriteEntity::class,
        OrderEntity::class,
        CartItemEntity::class,
        AppPrefEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): TezEdaDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "tez_eda_customer.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
