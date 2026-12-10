package com.example.data

import android.content.Context
import com.example.util.SketchAndImageUtils
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Locale

class AtelierRepository(
    private val context: Context,
    private val dao: AtelierDao,
    private val cloudSync: CloudSyncService
) {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val abayaListType = Types.newParameterizedType(List::class.java, BespokeAbayaItem::class.java)
    private val abayaListAdapter = moshi.adapter<List<BespokeAbayaItem>>(abayaListType)

    private val cartListType = Types.newParameterizedType(List::class.java, RetailCartItem::class.java)
    private val cartListAdapter = moshi.adapter<List<RetailCartItem>>(cartListType)

    val shopSettings: Flow<ShopSettingsEntity?> = dao.observeShopSettings()
    val staffList: Flow<List<StaffEntity>> = dao.observeStaff()
    val tailors: Flow<List<TailorEntity>> = dao.observeTailors()
    val categories: Flow<List<CategoryEntity>> = dao.observeCategories()
    val products: Flow<List<ProductEntity>> = dao.observeProducts()
    val orders: Flow<List<OrderEntity>> = dao.observeOrders()
    val retailSales: Flow<List<RetailSaleEntity>> = dao.observeRetailSales()
    val expenses: Flow<List<ExpenseEntity>> = dao.observeExpenses()

    fun parseAbayas(json: String): List<BespokeAbayaItem> {
        return runCatching { abayaListAdapter.fromJson(json).orEmpty() }.getOrDefault(emptyList())
    }

    fun serializeAbayas(list: List<BespokeAbayaItem>): String {
        return abayaListAdapter.toJson(list)
    }

    fun parseCartItems(json: String): List<RetailCartItem> {
        return runCatching { cartListAdapter.fromJson(json).orEmpty() }.getOrDefault(emptyList())
    }

    fun serializeCartItems(list: List<RetailCartItem>): String {
        return cartListAdapter.toJson(list)
    }

    suspend fun ensureSeeded() {
        if (dao.getShopSettings() == null) {
            dao.upsertShopSettings(ShopSettingsEntity())
        }
        if (dao.getStaffOnce().isEmpty()) {
            dao.upsertAllStaff(
                listOf(
                    StaffEntity("st1", "Mubarak", "admin", "Owner / Admin", "9988", "M"),
                    StaffEntity("st2", "Fatima", "front_desk", "Front Desk / Sales", "1234", "F"),
                    StaffEntity("st3", "Master Raheem", "cutting_master", "Cutting Master", "4455", "R"),
                    StaffEntity("st4", "Ahmed", "delivery", "Tailor / POS", "7788", "A")
                )
            )
        }
        if (dao.getTailorsOnce().isEmpty()) {
            dao.upsertAllTailors(
                listOf(
                    TailorEntity("t1", "Master Raheem (معلم رحيم)", 45.0),
                    TailorEntity("t2", "Master Bilal (معلم بلال)", 45.0),
                    TailorEntity("t3", "Master Ismail (معلم إسماعيل)", 50.0),
                    TailorEntity("t4", "Master Tariq (معلم طارق)", 45.0)
                )
            )
        }
        if (dao.getCategoriesOnce().isEmpty()) {
            dao.upsertAllCategories(
                listOf(
                    CategoryEntity("cat_abayas", "Abayas", 0xFFB45309),
                    CategoryEntity("cat_clothing", "Clothing", 0xFFBE123C),
                    CategoryEntity("cat_accessories", "Accessories", 0xFF0D9488)
                )
            )
        }
        if (dao.getProductsOnce().isEmpty()) {
            val a1 = SketchAndImageUtils.generateSampleAbayaAssets(context, "bisht", "KFF-101")
            val a2 = SketchAndImageUtils.generateSampleAbayaAssets(context, "pearl", "KFF-102")
            val a3 = SketchAndImageUtils.generateSampleAbayaAssets(context, "linen", "KFF-103")
            val a4 = SketchAndImageUtils.generateSampleAbayaAssets(context, "velvet", "KFF-104")
            dao.upsertAllProducts(
                listOf(
                    ProductEntity("p1", "KFF-101", "890100101", "Royal Nada Bisht", "Japanese Royal Nada", "cat_abayas", 750.0, 340.0, 5.0, 12, true, a1.first, a1.second),
                    ProductEntity("p2", "KFF-102", "890100102", "Pearl Cuff Classic", "Korean Zoom Crepe", "cat_abayas", 680.0, 290.0, 5.0, 10, true, a2.first, a2.second),
                    ProductEntity("p3", "KFF-103", "890100103", "Dubai Linen Open", "Premium Emirati Linen", "cat_abayas", 590.0, 245.0, 5.0, 8, true, a3.first, a3.second),
                    ProductEntity("p4", "KFF-104", "890100104", "Velvet Trim Formal", "Silk Velvet & Crepe", "cat_abayas", 820.0, 390.0, 5.0, 6, true, a4.first, a4.second)
                )
            )
        }
    }

    suspend fun saveShopSettings(settings: ShopSettingsEntity) {
        dao.upsertShopSettings(settings)
    }

    suspend fun setActiveStaff(staffId: String) {
        val current = dao.getShopSettings() ?: ShopSettingsEntity()
        dao.upsertShopSettings(current.copy(activeStaffId = staffId))
    }

    suspend fun saveStaff(staff: StaffEntity) = dao.upsertStaff(staff)

    suspend fun deleteStaff(id: String) = dao.deleteStaffById(id)

    suspend fun saveProduct(product: ProductEntity) = dao.upsertProduct(product)

    suspend fun addExpense(expense: ExpenseEntity, webhookUrl: String) {
        dao.upsertExpense(expense)
        cloudSync.pushPayload(
            webhookUrl,
            mapOf(
                "type" to "EXPENSE",
                "id" to expense.id,
                "date" to expense.dateIso,
                "title" to expense.title,
                "category" to expense.category,
                "amount" to String.format(Locale.US, "%.2f", expense.amount),
                "vatAmount" to String.format(Locale.US, "%.2f", expense.vatAmount),
                "paymentMode" to expense.paymentMode,
                "staff" to expense.staff
            )
        )
    }

    suspend fun deleteExpense(id: String) = dao.deleteExpenseById(id)

    suspend fun recordRetailSale(
        sale: RetailSaleEntity,
        cartItems: List<RetailCartItem>,
        webhookUrl: String
    ) {
        dao.upsertRetailSale(sale)
        val products = dao.getProductsOnce()
        for (item in cartItems) {
            val prod = products.firstOrNull { it.id == item.productId } ?: continue
            dao.upsertProduct(prod.copy(stock = (prod.stock - item.qty).coerceAtLeast(0)))
        }
        cloudSync.pushPayload(
            webhookUrl,
            mapOf(
                "type" to "POS_SALE",
                "receiptNo" to sale.receiptNo,
                "date" to sale.dateIso,
                "staff" to sale.staff,
                "paymentMode" to sale.paymentMode,
                "subtotal" to String.format(Locale.US, "%.2f", sale.subtotal),
                "vat" to String.format(Locale.US, "%.2f", sale.vat),
                "grossTotal" to String.format(Locale.US, "%.2f", sale.grossTotal)
            )
        )
    }

    suspend fun saveBespokeOrder(
        order: OrderEntity,
        abayas: List<BespokeAbayaItem>,
        nextTailorPointer: Int,
        webhookUrl: String
    ) {
        val currentSettings = dao.getShopSettings() ?: ShopSettingsEntity()
        dao.upsertShopSettings(currentSettings.copy(tailorPointer = nextTailorPointer))
        dao.upsertOrder(order)
        cloudSync.pushPayload(
            webhookUrl,
            mapOf(
                "type" to "BESPOKE_ORDER",
                "invoiceNo" to order.invoiceNo,
                "customerName" to order.customerName,
                "mobile" to order.mobile,
                "staff" to order.staff,
                "deliveryDate" to order.deliveryDate,
                "grossTotal" to String.format(Locale.US, "%.2f", order.grossTotal),
                "advancePaid" to String.format(Locale.US, "%.2f", order.advancePaid),
                "balanceDue" to String.format(Locale.US, "%.2f", order.balanceDue),
                "status" to order.status,
                "models" to abayas.joinToString(", ") { it.modelNumber },
                "pieces" to abayas.size
            )
        )
    }

    suspend fun updateOrderStatus(order: OrderEntity, newStatus: String, webhookUrl: String) {
        val updated = order.copy(status = newStatus)
        dao.upsertOrder(updated)
        cloudSync.pushPayload(
            webhookUrl,
            mapOf(
                "type" to "STATUS_UPDATE",
                "invoiceNo" to updated.invoiceNo,
                "status" to newStatus
            )
        )
    }

    suspend fun settleAndDeliverOrder(
        order: OrderEntity,
        settledBalance: Double,
        paymentMode: String,
        deliveredDateIso: String,
        webhookUrl: String
    ): OrderEntity {
        val updated = order.copy(
            status = OrderStatus.DELIVERED,
            deliveredDateIso = deliveredDateIso,
            finalSettlementPaid = settledBalance,
            deliveredPaymentMethod = paymentMode,
            advancePaid = order.grossTotal,
            balanceDue = 0.0
        )
        dao.upsertOrder(updated)
        cloudSync.pushPayload(
            webhookUrl,
            mapOf(
                "type" to "DELIVERY_SETTLED",
                "invoiceNo" to updated.invoiceNo,
                "status" to OrderStatus.DELIVERED,
                "deliveredDate" to deliveredDateIso,
                "balanceDue" to "0.00",
                "paymentMode" to paymentMode
            )
        )
        return updated
    }

    suspend fun syncCloudOrders(webhookUrl: String): Result<Int> {
        val result = cloudSync.pullOrders(webhookUrl)
        return result.map { cloudOrders ->
            if (cloudOrders.isEmpty()) return@map dao.getOrdersOnce().size
            val existing = dao.getOrdersOnce().associateBy { it.invoiceNo.uppercase() }.toMutableMap()
            for (c in cloudOrders) {
                val key = c.invoiceNo.uppercase()
                val ex = existing[key]
                val createdMillis = parseIsoMillis(c.dateIso)
                if (ex == null) {
                    existing[key] = OrderEntity(
                        invoiceNo = c.invoiceNo,
                        customerName = c.customerName,
                        mobile = c.mobile,
                        staff = c.staff,
                        deliveryDate = c.deliveryDate,
                        netTotal = c.netTotal,
                        vat = c.vat,
                        grossTotal = c.grossTotal,
                        advancePaid = c.advancePaid,
                        balanceDue = c.balanceDue,
                        status = c.status,
                        dateIso = c.dateIso.ifEmpty { "2026-01-01T00:00:00" },
                        createdAtMillis = createdMillis,
                        deliveredDateIso = c.deliveredDateIso,
                        deliveredPaymentMethod = c.deliveredPaymentMethod
                    )
                } else {
                    val isDelivered = ex.status == OrderStatus.DELIVERED || c.status == OrderStatus.DELIVERED
                    existing[key] = ex.copy(
                        status = if (isDelivered) OrderStatus.DELIVERED else ex.status,
                        balanceDue = if (isDelivered) 0.0 else ex.balanceDue,
                        deliveredDateIso = ex.deliveredDateIso ?: c.deliveredDateIso,
                        deliveredPaymentMethod = ex.deliveredPaymentMethod ?: c.deliveredPaymentMethod
                    )
                }
            }
            dao.upsertAllOrders(existing.values.toList())
            existing.size
        }
    }

    private fun parseIsoMillis(iso: String): Long {
        if (iso.isBlank()) return System.currentTimeMillis()
        return runCatching {
            val clean = iso.replace("Z", "").take(19)
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).parse(clean)?.time
                ?: System.currentTimeMillis()
        }.getOrDefault(System.currentTimeMillis())
    }
}
