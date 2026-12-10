package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AtelierDao {
    @Query("SELECT * FROM shop_settings WHERE id = 1")
    fun observeShopSettings(): Flow<ShopSettingsEntity?>

    @Query("SELECT * FROM shop_settings WHERE id = 1")
    suspend fun getShopSettings(): ShopSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShopSettings(settings: ShopSettingsEntity)

    @Query("SELECT * FROM staff ORDER BY id ASC")
    fun observeStaff(): Flow<List<StaffEntity>>

    @Query("SELECT * FROM staff ORDER BY id ASC")
    suspend fun getStaffOnce(): List<StaffEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStaff(staff: StaffEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllStaff(list: List<StaffEntity>)

    @Query("DELETE FROM staff WHERE id = :id")
    suspend fun deleteStaffById(id: String)

    @Query("SELECT * FROM tailors ORDER BY id ASC")
    fun observeTailors(): Flow<List<TailorEntity>>

    @Query("SELECT * FROM tailors ORDER BY id ASC")
    suspend fun getTailorsOnce(): List<TailorEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllTailors(list: List<TailorEntity>)

    @Query("SELECT * FROM categories ORDER BY id ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY id ASC")
    suspend fun getCategoriesOnce(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllCategories(list: List<CategoryEntity>)

    @Query("SELECT * FROM products ORDER BY modelNumber ASC")
    fun observeProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products ORDER BY modelNumber ASC")
    suspend fun getProductsOnce(): List<ProductEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProduct(product: ProductEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllProducts(list: List<ProductEntity>)

    @Query("SELECT * FROM orders ORDER BY createdAtMillis DESC")
    fun observeOrders(): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders ORDER BY createdAtMillis DESC")
    suspend fun getOrdersOnce(): List<OrderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOrder(order: OrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllOrders(list: List<OrderEntity>)

    @Query("SELECT * FROM retail_sales ORDER BY createdAtMillis DESC")
    fun observeRetailSales(): Flow<List<RetailSaleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRetailSale(sale: RetailSaleEntity)

    @Query("SELECT * FROM expenses ORDER BY createdAtMillis DESC")
    fun observeExpenses(): Flow<List<ExpenseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpense(expense: ExpenseEntity)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteExpenseById(id: String)
}
