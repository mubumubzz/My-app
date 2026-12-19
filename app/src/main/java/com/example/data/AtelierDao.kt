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
    suspend fun upsertTailor(tailor: TailorEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllTailors(list: List<TailorEntity>)

    @Query("DELETE FROM tailors WHERE id = :id")
    suspend fun deleteTailorById(id: String)

    @Query("SELECT * FROM categories ORDER BY id ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY id ASC")
    suspend fun getCategoriesOnce(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategory(category: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllCategories(list: List<CategoryEntity>)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategoryById(id: String)

    @Query("SELECT * FROM products ORDER BY modelNumber ASC")
    fun observeProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products ORDER BY modelNumber ASC")
    suspend fun getProductsOnce(): List<ProductEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProduct(product: ProductEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllProducts(list: List<ProductEntity>)

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteProductById(id: String)

    @Query("SELECT * FROM orders ORDER BY createdAtMillis DESC")
    fun observeOrders(): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders ORDER BY createdAtMillis DESC")
    suspend fun getOrdersOnce(): List<OrderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOrder(order: OrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllOrders(list: List<OrderEntity>)

    @Query("DELETE FROM orders WHERE UPPER(invoiceNo) = UPPER(:invoiceNo)")
    suspend fun deleteOrderByInvoiceNo(invoiceNo: String)

    @Query("SELECT * FROM retail_sales ORDER BY createdAtMillis DESC")
    fun observeRetailSales(): Flow<List<RetailSaleEntity>>

    @Query("SELECT * FROM retail_sales ORDER BY createdAtMillis DESC")
    suspend fun getRetailSalesOnce(): List<RetailSaleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRetailSale(sale: RetailSaleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllRetailSales(list: List<RetailSaleEntity>)

    @Query("DELETE FROM retail_sales WHERE receiptNo = :receiptNo")
    suspend fun deleteRetailSaleByReceiptNo(receiptNo: String)

    @Query("SELECT * FROM expenses ORDER BY createdAtMillis DESC")
    fun observeExpenses(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses ORDER BY createdAtMillis DESC")
    suspend fun getExpensesOnce(): List<ExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpense(expense: ExpenseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllExpenses(list: List<ExpenseEntity>)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteExpenseById(id: String)

    @Query("SELECT * FROM deleted_bills")
    suspend fun getDeletedBillsOnce(): List<DeletedBillEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDeletedBill(entry: DeletedBillEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllDeletedBills(list: List<DeletedBillEntity>)

    @Query("DELETE FROM deleted_bills WHERE UPPER(billId) = UPPER(:billId)")
    suspend fun deleteDeletedBillById(billId: String)

    @Query("DELETE FROM staff")
    suspend fun clearStaff()

    @Query("DELETE FROM tailors")
    suspend fun clearTailors()

    @Query("DELETE FROM categories")
    suspend fun clearCategories()

    @Query("DELETE FROM products")
    suspend fun clearProducts()

    @Query("DELETE FROM orders")
    suspend fun clearOrders()

    @Query("DELETE FROM retail_sales")
    suspend fun clearRetailSales()

    @Query("DELETE FROM expenses")
    suspend fun clearExpenses()

    @Query("DELETE FROM deleted_bills")
    suspend fun clearDeletedBills()
}
