package com.example.data

import android.content.Context
import android.util.LruCache
import com.example.util.AppAccessLogStore
import com.example.util.AtelierPrintManager
import com.example.util.BackupSummary
import com.example.util.CashDrawerStore
import com.example.util.ClothOptionStore
import com.example.util.ClothSlot
import com.example.util.CloudEntityMetaStore
import com.example.util.CustomerCallLogStore
import com.example.util.FullBackupManager
import com.example.util.HtmlReplicaExporter
import com.example.util.IntercomCallDto
import com.example.util.OrderAdvancePaymentStore
import com.example.util.ResurrectedBillStore
import com.example.util.SketchAndImageUtils
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

data class CloudSyncOutcome(
    val totalOrders: Int,
    val newActiveOrders: List<OrderEntity>,
    val pushedCount: Int = 0,
    val pulledNewCount: Int = 0,
    val pushFailures: Int = 0,
    val lastPushError: String? = null,
    val intercomCalls: List<IntercomCallDto> = emptyList(),
    val mergedCallLogs: List<CustomerCallRecord> = emptyList(),
    val mergedAppAccessLogs: List<AppAccessRecord> = emptyList(),
    val mergedCashSessions: List<CashSessionRecord> = emptyList(),
    val updatedClothOptions: Boolean = false
)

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

    private val abayaParseCache = object : LruCache<String, List<BespokeAbayaItem>>(256) {}
    private val cartParseCache = object : LruCache<String, List<RetailCartItem>>(256) {}

    fun parseAbayas(json: String): List<BespokeAbayaItem> {
        if (json.isBlank() || json == "[]") return emptyList()
        synchronized(abayaParseCache) {
            abayaParseCache.get(json)?.let { return it }
        }
        val parsed = runCatching { abayaListAdapter.fromJson(json).orEmpty() }.getOrDefault(emptyList())
        synchronized(abayaParseCache) {
            abayaParseCache.put(json, parsed)
        }
        return parsed
    }

    fun serializeAbayas(list: List<BespokeAbayaItem>): String {
        val json = abayaListAdapter.toJson(list)
        synchronized(abayaParseCache) {
            abayaParseCache.put(json, list)
        }
        return json
    }

    fun parseCartItems(json: String): List<RetailCartItem> {
        if (json.isBlank() || json == "[]") return emptyList()
        synchronized(cartParseCache) {
            cartParseCache.get(json)?.let { return it }
        }
        val parsed = runCatching { cartListAdapter.fromJson(json).orEmpty() }.getOrDefault(emptyList())
        synchronized(cartParseCache) {
            cartParseCache.put(json, parsed)
        }
        return parsed
    }

    fun serializeCartItems(list: List<RetailCartItem>): String {
        val json = cartListAdapter.toJson(list)
        synchronized(cartParseCache) {
            cartParseCache.put(json, list)
        }
        return json
    }

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        val existingShop = dao.getShopSettings()
        if (existingShop == null) {
            dao.upsertShopSettings(ShopSettingsEntity())
        } else if (
            ShopSettingsEntity.isLegacyDefaultName(existingShop.name) ||
            ShopSettingsEntity.isLegacyDefaultNameAr(existingShop.nameAr)
        ) {
            val migrated = existingShop.copy(
                name = if (ShopSettingsEntity.isLegacyDefaultName(existingShop.name)) ShopSettingsEntity.DEFAULT_SHOP_NAME else existingShop.name,
                nameAr = if (ShopSettingsEntity.isLegacyDefaultNameAr(existingShop.nameAr)) ShopSettingsEntity.DEFAULT_SHOP_NAME_AR else existingShop.nameAr
            )
            dao.upsertShopSettings(migrated)
            CloudEntityMetaStore.markShopSettingsUpdated(context, System.currentTimeMillis())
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
        val existingCategories = dao.getCategoriesOnce()
        if (existingCategories.isEmpty()) {
            dao.upsertAllCategories(
                listOf(
                    CategoryEntity("cat_abayas", "Bespoke Models", 0xFFB45309),
                    CategoryEntity("cat_readymade", "Sada / Ready-Made", 0xFF047857),
                    CategoryEntity("cat_clothing", "Ready-Made Clothing", 0xFFBE123C),
                    CategoryEntity("cat_accessories", "Sheila & Accessories", 0xFF0D9488)
                )
            )
        } else if (existingCategories.none { it.id == "cat_readymade" }) {
            dao.upsertAllCategories(
                listOf(CategoryEntity("cat_readymade", "Sada / Ready-Made", 0xFF047857))
            )
        }

        val existingProducts = dao.getProductsOnce()
        if (existingProducts.isEmpty()) {
            val a1 = SketchAndImageUtils.generateSampleAbayaAssets(context, "bisht", "KFF-101")
            val a2 = SketchAndImageUtils.generateSampleAbayaAssets(context, "pearl", "KFF-102")
            val a3 = SketchAndImageUtils.generateSampleAbayaAssets(context, "linen", "KFF-103")
            val a4 = SketchAndImageUtils.generateSampleAbayaAssets(context, "velvet", "KFF-104")
            dao.upsertAllProducts(
                listOf(
                    ProductEntity("p1", "KFF-101", "890100101", "Royal Nada Bisht", "Japanese Royal Nada", "cat_abayas", 750.0, 340.0, 5.0, 12, true, a1.first, a1.second),
                    ProductEntity("p2", "KFF-102", "890100102", "Pearl Cuff Classic", "Korean Zoom Crepe", "cat_abayas", 680.0, 290.0, 5.0, 10, true, a2.first, a2.second),
                    ProductEntity("p3", "KFF-103", "890100103", "Dubai Linen Open", "Premium Emirati Linen", "cat_abayas", 590.0, 245.0, 5.0, 8, true, a3.first, a3.second),
                    ProductEntity("p4", "KFF-104", "890100104", "Velvet Trim Formal", "Silk Velvet & Crepe", "cat_abayas", 820.0, 390.0, 5.0, 6, true, a4.first, a4.second),
                    ProductEntity("rm1", "RM-101", "890200101", "Sada Royal Nida Ready-Made", "Japanese Royal Nida", "cat_readymade", 220.0, 110.0, 5.0, 20, true, "", ""),
                    ProductEntity("rm2", "RM-102", "890200102", "Sada Emirati Linen Ready-Made", "Emirati Linen", "cat_readymade", 260.0, 130.0, 5.0, 16, true, "", ""),
                    ProductEntity("rm3", "RM-103", "890200103", "Sada Classic Medina Sheila", "Medina Silk", "cat_accessories", 65.0, 28.0, 5.0, 30, true, "", "")
                )
            )
        } else if (existingProducts.none { it.categoryId != "cat_abayas" }) {
            dao.upsertAllProducts(
                listOf(
                    ProductEntity("rm1", "RM-101", "890200101", "Sada Royal Nida Ready-Made", "Japanese Royal Nida", "cat_readymade", 220.0, 110.0, 5.0, 20, true, "", ""),
                    ProductEntity("rm2", "RM-102", "890200102", "Sada Emirati Linen Ready-Made", "Emirati Linen", "cat_readymade", 260.0, 130.0, 5.0, 16, true, "", ""),
                    ProductEntity("rm3", "RM-103", "890200103", "Sada Classic Medina Sheila", "Medina Silk", "cat_accessories", 65.0, 28.0, 5.0, 30, true, "", "")
                )
            )
        }
    }

    private fun buildProductPayload(product: ProductEntity, updatedAtMillis: Long): Map<String, Any?> {
        val imgB64 = SketchAndImageUtils.encodeForCloudSync(
            path = product.imagePath,
            maxDim = 180,
            jpegQuality = 60,
            maxBase64Chars = 12000
        )
        val skB64 = SketchAndImageUtils.encodeForCloudSync(
            path = product.sketchPath,
            maxDim = 180,
            jpegQuality = 65,
            maxBase64Chars = 12000
        )
        return mapOf(
            "type" to "PRODUCT_UPSERT",
            "id" to product.id,
            "modelNumber" to product.modelNumber,
            "barcode" to product.barcode,
            "name" to product.name,
            "fabric" to product.fabric,
            "categoryId" to product.categoryId,
            "sellPrice" to product.sellPrice,
            "buyCost" to product.buyCost,
            "vat" to product.vat,
            "stock" to product.stock,
            "active" to product.active,
            "imageB64" to imgB64,
            "sketchB64" to skB64,
            "updatedAtMillis" to updatedAtMillis,
            "date" to AtelierPrintManager.currentIsoTimestamp()
        )
    }

    private fun buildCategoryPayload(category: CategoryEntity, updatedAtMillis: Long): Map<String, Any?> = mapOf(
        "type" to "CATEGORY_UPSERT",
        "id" to category.id,
        "name" to category.name,
        "colorHex" to category.colorHex,
        "updatedAtMillis" to updatedAtMillis,
        "date" to AtelierPrintManager.currentIsoTimestamp()
    )

    private fun buildStaffPayload(staff: StaffEntity, updatedAtMillis: Long): Map<String, Any?> = mapOf(
        "type" to "STAFF_UPSERT",
        "id" to staff.id,
        "name" to staff.name,
        "role" to staff.role,
        "roleLabel" to staff.roleLabel,
        "pin" to staff.pin,
        "avatar" to staff.avatar,
        "updatedAtMillis" to updatedAtMillis,
        "date" to AtelierPrintManager.currentIsoTimestamp()
    )

    private fun buildTailorPayload(tailor: TailorEntity, updatedAtMillis: Long): Map<String, Any?> = mapOf(
        "type" to "TAILOR_UPSERT",
        "id" to tailor.id,
        "name" to tailor.name,
        "rate" to tailor.rate,
        "updatedAtMillis" to updatedAtMillis,
        "date" to AtelierPrintManager.currentIsoTimestamp()
    )

    private fun buildShopSettingsPayload(settings: ShopSettingsEntity, updatedAtMillis: Long): Map<String, Any?> = mapOf(
        "type" to "SHOP_SETTINGS_SYNC",
        "name" to settings.name,
        "nameAr" to settings.nameAr,
        "trn" to settings.trn,
        "phone" to settings.phone,
        "address" to settings.address,
        "nextOrderNumber" to settings.nextOrderNumber,
        "website" to settings.website,
        "socialMedia" to settings.socialMedia,
        "updatedAtMillis" to updatedAtMillis,
        "date" to AtelierPrintManager.currentIsoTimestamp()
    )

    private fun buildClothOptionsPayload(updatedAtMillis: Long): Map<String, Any?> = mapOf(
        "type" to "CLOTH_OPTIONS_SYNC",
        "garment" to JSONArray(ClothOptionStore.getCustomOptions(context, ClothSlot.GARMENT)),
        "bottom" to JSONArray(ClothOptionStore.getCustomOptions(context, ClothSlot.BOTTOM)),
        "shawl" to JSONArray(ClothOptionStore.getCustomOptions(context, ClothSlot.SHAWL)),
        "updatedAtMillis" to updatedAtMillis,
        "date" to AtelierPrintManager.currentIsoTimestamp()
    )

    suspend fun pushClothOptions(webhookUrl: String): Result<Unit> = withContext(Dispatchers.IO) {
        val ts = CloudEntityMetaStore.markClothOptionsUpdated(context)
        cloudSync.pushPayloadDetailed(webhookUrl, buildClothOptionsPayload(ts))
    }

    suspend fun saveShopSettings(settings: ShopSettingsEntity, pushToCloud: Boolean = true) = withContext(Dispatchers.IO) {
        dao.upsertShopSettings(settings)
        if (pushToCloud) {
            val ts = CloudEntityMetaStore.markShopSettingsUpdated(context)
            cloudSync.pushPayloadDetailed(settings.webhookUrl, buildShopSettingsPayload(settings, ts))
        }
    }

    suspend fun setActiveStaff(staffId: String) = withContext(Dispatchers.IO) {
        val current = dao.getShopSettings() ?: ShopSettingsEntity()
        dao.upsertShopSettings(current.copy(activeStaffId = staffId))
    }

    suspend fun saveStaff(staff: StaffEntity) = withContext(Dispatchers.IO) {
        dao.deleteDeletedBillById(CloudEntityMetaStore.keyFor("STAFF", staff.id))
        val ts = CloudEntityMetaStore.markUpdated(context, "STAFF", staff.id)
        dao.upsertStaff(staff)
        val url = dao.getShopSettings()?.webhookUrl.orEmpty()
        if (url.isNotBlank()) cloudSync.pushPayloadDetailed(url, buildStaffPayload(staff, ts))
    }

    suspend fun deleteStaff(id: String) = withContext(Dispatchers.IO) {
        if (id == "st1") return@withContext
        dao.deleteStaffById(id)
        val ts = System.currentTimeMillis()
        val entry = DeletedBillEntity(
            billId = CloudEntityMetaStore.keyFor("STAFF", id),
            billType = "STAFF",
            deletedAtMillis = ts,
            syncedToCloud = false
        )
        dao.upsertDeletedBill(entry)
        val url = dao.getShopSettings()?.webhookUrl.orEmpty()
        if (url.isNotBlank()) {
            val res = cloudSync.pushPayloadDetailed(
                url,
                mapOf(
                    "type" to "STAFF_DELETED",
                    "id" to id,
                    "deletedAtMillis" to ts,
                    "date" to AtelierPrintManager.currentIsoTimestamp()
                )
            )
            if (res.isSuccess) dao.upsertDeletedBill(entry.copy(syncedToCloud = true))
        }
    }

    suspend fun saveTailor(tailor: TailorEntity) = withContext(Dispatchers.IO) {
        dao.deleteDeletedBillById(CloudEntityMetaStore.keyFor("TAILOR", tailor.id))
        val ts = CloudEntityMetaStore.markUpdated(context, "TAILOR", tailor.id)
        dao.upsertTailor(tailor)
        val url = dao.getShopSettings()?.webhookUrl.orEmpty()
        if (url.isNotBlank()) cloudSync.pushPayloadDetailed(url, buildTailorPayload(tailor, ts))
    }

    suspend fun deleteTailor(id: String) = withContext(Dispatchers.IO) {
        dao.deleteTailorById(id)
        val ts = System.currentTimeMillis()
        val entry = DeletedBillEntity(
            billId = CloudEntityMetaStore.keyFor("TAILOR", id),
            billType = "TAILOR",
            deletedAtMillis = ts,
            syncedToCloud = false
        )
        dao.upsertDeletedBill(entry)
        val url = dao.getShopSettings()?.webhookUrl.orEmpty()
        if (url.isNotBlank()) {
            val res = cloudSync.pushPayloadDetailed(
                url,
                mapOf(
                    "type" to "TAILOR_DELETED",
                    "id" to id,
                    "deletedAtMillis" to ts,
                    "date" to AtelierPrintManager.currentIsoTimestamp()
                )
            )
            if (res.isSuccess) dao.upsertDeletedBill(entry.copy(syncedToCloud = true))
        }
    }

    suspend fun saveCategory(category: CategoryEntity) = withContext(Dispatchers.IO) {
        dao.deleteDeletedBillById(CloudEntityMetaStore.keyFor("CATEGORY", category.id))
        val ts = CloudEntityMetaStore.markUpdated(context, "CATEGORY", category.id)
        dao.upsertCategory(category)
        val url = dao.getShopSettings()?.webhookUrl.orEmpty()
        if (url.isNotBlank()) cloudSync.pushPayloadDetailed(url, buildCategoryPayload(category, ts))
    }

    suspend fun deleteCategory(id: String) = withContext(Dispatchers.IO) {
        dao.deleteCategoryById(id)
        val ts = System.currentTimeMillis()
        val entry = DeletedBillEntity(
            billId = CloudEntityMetaStore.keyFor("CATEGORY", id),
            billType = "CATEGORY",
            deletedAtMillis = ts,
            syncedToCloud = false
        )
        dao.upsertDeletedBill(entry)
        val url = dao.getShopSettings()?.webhookUrl.orEmpty()
        if (url.isNotBlank()) {
            val res = cloudSync.pushPayloadDetailed(
                url,
                mapOf(
                    "type" to "CATEGORY_DELETED",
                    "id" to id,
                    "deletedAtMillis" to ts,
                    "date" to AtelierPrintManager.currentIsoTimestamp()
                )
            )
            if (res.isSuccess) dao.upsertDeletedBill(entry.copy(syncedToCloud = true))
        }
    }

    suspend fun saveProduct(product: ProductEntity) = withContext(Dispatchers.IO) {
        dao.deleteDeletedBillById(CloudEntityMetaStore.keyFor("PRODUCT", product.id))
        val ts = CloudEntityMetaStore.markUpdated(context, "PRODUCT", product.id)
        dao.upsertProduct(product)
        val url = dao.getShopSettings()?.webhookUrl.orEmpty()
        if (url.isNotBlank()) cloudSync.pushPayloadDetailed(url, buildProductPayload(product, ts))
    }

    suspend fun deleteProduct(id: String) = withContext(Dispatchers.IO) {
        dao.deleteProductById(id)
        val ts = System.currentTimeMillis()
        val entry = DeletedBillEntity(
            billId = CloudEntityMetaStore.keyFor("PRODUCT", id),
            billType = "PRODUCT",
            deletedAtMillis = ts,
            syncedToCloud = false
        )
        dao.upsertDeletedBill(entry)
        val url = dao.getShopSettings()?.webhookUrl.orEmpty()
        if (url.isNotBlank()) {
            val res = cloudSync.pushPayloadDetailed(
                url,
                mapOf(
                    "type" to "PRODUCT_DELETED",
                    "id" to id,
                    "deletedAtMillis" to ts,
                    "date" to AtelierPrintManager.currentIsoTimestamp()
                )
            )
            if (res.isSuccess) dao.upsertDeletedBill(entry.copy(syncedToCloud = true))
        }
    }

    suspend fun buildExportHtml(): String = withContext(Dispatchers.IO) {
        HtmlReplicaExporter.buildExportHtml(context, dao, this@AtelierRepository)
    }

    suspend fun exportFullBackupJson(): String = withContext(Dispatchers.IO) {
        FullBackupManager.exportFullBackupJson(context, dao, this@AtelierRepository)
    }

    fun inspectBackupJson(rawJson: String): Result<BackupSummary> =
        FullBackupManager.inspectBackupJson(rawJson)

    suspend fun restoreFullBackupJson(rawJson: String): Result<BackupSummary> = withContext(Dispatchers.IO) {
        FullBackupManager.restoreFromBackupJson(
            context = context,
            db = AppDatabase.getInstance(context),
            dao = dao,
            repo = this@AtelierRepository,
            rawJson = rawJson
        )
    }

    private fun buildExpensePayload(expense: ExpenseEntity): Map<String, Any?> = mapOf(
        "type" to "EXPENSE",
        "id" to expense.id,
        "date" to expense.dateIso,
        "title" to expense.title,
        "category" to expense.category,
        "amount" to String.format(Locale.US, "%.2f", expense.amount),
        "vatAmount" to String.format(Locale.US, "%.2f", expense.vatAmount),
        "paymentMode" to expense.paymentMode,
        "notes" to expense.notes,
        "staff" to expense.staff
    )

    suspend fun addExpense(expense: ExpenseEntity, webhookUrl: String): Result<Unit> = withContext(Dispatchers.IO) {
        dao.upsertExpense(expense)
        cloudSync.pushPayloadDetailed(webhookUrl, buildExpensePayload(expense))
    }

    suspend fun deleteExpense(id: String, webhookUrl: String) = withContext(Dispatchers.IO) {
        dao.deleteExpenseById(id)
        val entry = DeletedBillEntity(
            billId = id.uppercase(),
            billType = "EXPENSE",
            deletedAtMillis = System.currentTimeMillis(),
            syncedToCloud = false
        )
        dao.upsertDeletedBill(entry)
        val res = cloudSync.pushPayloadDetailed(
            webhookUrl,
            mapOf(
                "type" to "EXPENSE_DELETED",
                "billType" to "EXPENSE",
                "billId" to id,
                "id" to id,
                "expenseId" to id,
                "deletedAtMillis" to entry.deletedAtMillis
            )
        )
        if (res.isSuccess) {
            dao.upsertDeletedBill(entry.copy(syncedToCloud = true))
        }
    }

    private fun buildPosSalePayload(sale: RetailSaleEntity, cartItems: List<RetailCartItem>): Map<String, Any?> {
        val itemsArr = JSONArray().apply {
            cartItems.forEach { item ->
                put(
                    JSONObject().apply {
                        put("productId", item.productId)
                        put("modelNumber", item.modelNumber)
                        put("name", item.name)
                        put("price", item.price)
                        put("qty", item.qty)
                    }
                )
            }
        }
        return mapOf(
            "type" to "POS_SALE",
            "receiptNo" to sale.receiptNo,
            "date" to sale.dateIso,
            "createdAtMillis" to sale.createdAtMillis,
            "staff" to sale.staff,
            "paymentMode" to sale.paymentMode,
            "subtotal" to String.format(Locale.US, "%.2f", sale.subtotal),
            "vat" to String.format(Locale.US, "%.2f", sale.vat),
            "grossTotal" to String.format(Locale.US, "%.2f", sale.grossTotal),
            "status" to sale.status,
            "refundAmount" to String.format(Locale.US, "%.2f", sale.refundAmount),
            "refundReason" to (sale.refundReason ?: ""),
            "refundedDate" to (sale.refundedDateIso ?: ""),
            "discountType" to sale.discountType,
            "discountValue" to String.format(Locale.US, "%.2f", sale.discountValue),
            "discountAmount" to String.format(Locale.US, "%.2f", sale.discountAmount),
            "customerName" to sale.customerName,
            "customerPhone" to sale.customerPhone,
            "cashAmount" to String.format(Locale.US, "%.2f", sale.cashAmount),
            "cardAmount" to String.format(Locale.US, "%.2f", sale.cardAmount),
            "transferAmount" to String.format(Locale.US, "%.2f", sale.transferAmount),
            "cashTendered" to String.format(Locale.US, "%.2f", sale.cashTendered),
            "changeDue" to String.format(Locale.US, "%.2f", sale.changeDue),
            "items" to itemsArr,
            "itemsJson" to sale.itemsJson
        )
    }

    suspend fun saveRetailSaleLocal(
        sale: RetailSaleEntity,
        cartItems: List<RetailCartItem>
    ): List<Pair<ProductEntity, Long>> = withContext(Dispatchers.IO) {
        dao.upsertRetailSale(sale)
        val products = dao.getProductsOnce()
        val updatedProducts = mutableListOf<Pair<ProductEntity, Long>>()
        for (item in cartItems) {
            val prod = products.firstOrNull { it.id == item.productId } ?: continue
            val nextProd = prod.copy(stock = (prod.stock - item.qty).coerceAtLeast(0))
            dao.upsertProduct(nextProd)
            val ts = CloudEntityMetaStore.markUpdated(context, "PRODUCT", nextProd.id)
            updatedProducts.add(nextProd to ts)
        }
        updatedProducts
    }

    suspend fun pushRetailSaleToCloud(
        sale: RetailSaleEntity,
        cartItems: List<RetailCartItem>,
        updatedProducts: List<Pair<ProductEntity, Long>>,
        webhookUrl: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (webhookUrl.isBlank()) return@withContext Result.failure(IllegalStateException("Webhook URL not set"))
        val saleRes = cloudSync.pushPayloadDetailed(webhookUrl, buildPosSalePayload(sale, cartItems))
        updatedProducts.forEach { (p, ts) ->
            cloudSync.pushPayloadDetailed(webhookUrl, buildProductPayload(p, ts))
        }
        saleRes
    }

    suspend fun recordRetailSale(
        sale: RetailSaleEntity,
        cartItems: List<RetailCartItem>,
        webhookUrl: String
    ): Result<Unit> {
        val updatedProducts = saveRetailSaleLocal(sale, cartItems)
        return pushRetailSaleToCloud(sale, cartItems, updatedProducts, webhookUrl)
    }

    suspend fun refundRetailSale(
        sale: RetailSaleEntity,
        reason: String,
        refundedDateIso: String,
        webhookUrl: String
    ): RetailSaleEntity = withContext(Dispatchers.IO) {
        val alreadyRefunded = sale.status == "Refunded"
        val updated = sale.copy(
            status = "Refunded",
            refundAmount = sale.grossTotal,
            refundReason = reason.trim().ifEmpty { "Customer Refund" },
            refundedDateIso = refundedDateIso
        )
        dao.upsertRetailSale(updated)
        val updatedProducts = mutableListOf<Pair<ProductEntity, Long>>()
        if (!alreadyRefunded) {
            val cartItems = parseCartItems(sale.itemsJson)
            val products = dao.getProductsOnce()
            for (item in cartItems) {
                val prod = products.firstOrNull { it.id == item.productId } ?: continue
                val nextProd = prod.copy(stock = prod.stock + item.qty)
                dao.upsertProduct(nextProd)
                val ts = CloudEntityMetaStore.markUpdated(context, "PRODUCT", nextProd.id)
                updatedProducts.add(nextProd to ts)
            }
        }
        cloudSync.pushPayloadDetailed(
            webhookUrl,
            mapOf(
                "type" to "POS_REFUNDED",
                "receiptNo" to updated.receiptNo,
                "status" to "Refunded",
                "refundAmount" to String.format(Locale.US, "%.2f", updated.refundAmount),
                "refundReason" to (updated.refundReason ?: ""),
                "refundedDate" to refundedDateIso
            )
        )
        updatedProducts.forEach { (p, ts) ->
            cloudSync.pushPayloadDetailed(webhookUrl, buildProductPayload(p, ts))
        }
        updated
    }

    suspend fun deleteRetailSale(sale: RetailSaleEntity, webhookUrl: String) = withContext(Dispatchers.IO) {
        val updatedProducts = mutableListOf<Pair<ProductEntity, Long>>()
        if (sale.status != "Refunded") {
            val cartItems = parseCartItems(sale.itemsJson)
            val products = dao.getProductsOnce()
            for (item in cartItems) {
                val prod = products.firstOrNull { it.id == item.productId } ?: continue
                val nextProd = prod.copy(stock = prod.stock + item.qty)
                dao.upsertProduct(nextProd)
                val ts = CloudEntityMetaStore.markUpdated(context, "PRODUCT", nextProd.id)
                updatedProducts.add(nextProd to ts)
            }
        }
        updatedProducts.forEach { (p, ts) ->
            cloudSync.pushPayloadDetailed(webhookUrl, buildProductPayload(p, ts))
        }
        dao.deleteRetailSaleByReceiptNo(sale.receiptNo)
        val entry = DeletedBillEntity(
            billId = sale.receiptNo.uppercase(),
            billType = "POS",
            deletedAtMillis = System.currentTimeMillis(),
            syncedToCloud = false
        )
        dao.upsertDeletedBill(entry)
        val res = cloudSync.pushPayloadDetailed(
            webhookUrl,
            mapOf(
                "type" to "BILL_DELETED",
                "billType" to "POS",
                "billId" to sale.receiptNo,
                "receiptNo" to sale.receiptNo,
                "deletedAtMillis" to entry.deletedAtMillis
            )
        )
        if (res.isSuccess) {
            dao.upsertDeletedBill(entry.copy(syncedToCloud = true))
        }
    }

    private fun buildBespokeOrderPayload(
        order: OrderEntity,
        abayas: List<BespokeAbayaItem>
    ): Map<String, Any?> {
        // Stay comfortably below Google Sheets 50k char cell limit while prioritizing bespoke drawings & work photos
        val perPieceBudget = (38000 / abayas.size.coerceAtLeast(1)).coerceIn(3200, 32000)
        val sketchBudget = (perPieceBudget * 0.25f).toInt().coerceIn(2200, 9500)
        val extraBudget = (perPieceBudget * 0.25f).toInt().coerceIn(2200, 9500)
        val shawlBudget = (perPieceBudget * 0.18f).toInt().coerceIn(1600, 7200)
        val photoBudget = (perPieceBudget * 0.16f).toInt().coerceIn(1400, 6500)
        val workPhotoBudget = (perPieceBudget * 0.16f).toInt().coerceIn(1400, 6500)

        val abayasArray = JSONArray()
        abayas.forEach { ab ->
            val sketchB64 = SketchAndImageUtils.encodeForCloudSync(
                path = ab.modelSketchPath,
                maxDim = 220,
                jpegQuality = 72,
                maxBase64Chars = sketchBudget
            )
            val extraB64 = SketchAndImageUtils.encodeForCloudSync(
                path = ab.extraChartPath,
                maxDim = 220,
                jpegQuality = 72,
                maxBase64Chars = extraBudget
            )
            val shawlSketchB64 = SketchAndImageUtils.encodeForCloudSync(
                path = ab.shawlSketchPath,
                maxDim = 200,
                jpegQuality = 70,
                maxBase64Chars = shawlBudget
            )
            val photoB64 = SketchAndImageUtils.encodeForCloudSync(
                path = ab.photoPath,
                maxDim = 170,
                jpegQuality = 56,
                maxBase64Chars = photoBudget
            )
            val workPhotoB64 = SketchAndImageUtils.encodeForCloudSync(
                path = ab.workPhotoPath,
                maxDim = 190,
                jpegQuality = 60,
                maxBase64Chars = workPhotoBudget
            )
            val extraPhotosArray = JSONArray()
            ab.additionalPhotoPaths.take(4).forEach { addPath ->
                val b64 = SketchAndImageUtils.encodeForCloudSync(
                    path = addPath,
                    maxDim = 160,
                    jpegQuality = 54,
                    maxBase64Chars = (workPhotoBudget * 0.7f).toInt().coerceIn(1100, 3800)
                )
                if (b64.isNotEmpty()) extraPhotosArray.put(b64)
            }
            val mJson = JSONObject().apply {
                put("length", ab.m.length)
                put("sleeve", ab.m.sleeve)
                put("armhole", ab.m.armhole)
                put("sleeveEnd", ab.m.sleeveEnd)
                put("chest", ab.m.chest)
                put("hip", ab.m.hip)
                put("tapClose", ab.m.tapClose)
                put("neckShoulder", ab.m.neckShoulder)
                put("customBox", ab.m.customBox)
                put("customBoxLabel", ab.m.customBoxLabel)
                put("pantLength", ab.m.pantLength)
                put("pantWaist", ab.m.pantWaist)
                put("pantHip", ab.m.pantHip)
                put("pantBottom", ab.m.pantBottom)
                put(
                    "extraMeasurements",
                    JSONArray().apply {
                        ab.m.extraMeasurements.forEach { ex ->
                            put(JSONObject().apply {
                                put("label", ex.label)
                                put("value", ex.value)
                            })
                        }
                    }
                )
                put("waist", ab.m.waist)
            }
            abayasArray.put(
                JSONObject().apply {
                    put("modelNumber", ab.modelNumber)
                    put("barcode", ab.barcode)
                    put("selectedModelLabel", ab.selectedModelLabel)
                    put("fabric", ab.fabric)
                    put("bottomFabric", ab.bottomFabric)
                    put("sheilaFabric", ab.sheilaFabric)
                    put("price", ab.price)
                    put("assignedTailor", ab.assignedTailor)
                    put("tailorPieceRate", ab.tailorPieceRate)
                    put("sheilaLength", ab.sheilaLength)
                    put("sheilaWidth", ab.sheilaWidth)
                    put("sheilaCustom", ab.sheilaCustom)
                    put("notes", ab.notes)
                    put("drawingNotes", ab.drawingNotes)
                    put("workTags", JSONArray(ab.workTags))
                    put("shawlSadaWork", ab.shawlSadaWork)
                    put("shawlWorkSide", ab.shawlWorkSide)
                    put("m", mJson)
                    if (sketchB64.isNotEmpty()) put("sketchB64", sketchB64)
                    if (extraB64.isNotEmpty()) put("extraB64", extraB64)
                    if (shawlSketchB64.isNotEmpty()) {
                        put("shawlSketchB64", shawlSketchB64)
                        put("shawlB64", shawlSketchB64)
                    }
                    if (photoB64.isNotEmpty()) put("photoB64", photoB64)
                    if (workPhotoB64.isNotEmpty()) put("workPhotoB64", workPhotoB64)
                    if (extraPhotosArray.length() > 0) put("additionalPhotosB64", extraPhotosArray)
                }
            )
        }

        return mapOf(
            "type" to "BESPOKE_ORDER",
            "invoiceNo" to order.invoiceNo,
            "customerName" to order.customerName,
            "mobile" to order.mobile,
            "staff" to order.staff,
            "deliveryDate" to order.deliveryDate,
            "date" to order.dateIso,
            "createdAtMillis" to order.createdAtMillis,
            "netTotal" to String.format(Locale.US, "%.2f", order.netTotal),
            "vat" to String.format(Locale.US, "%.2f", order.vat),
            "grossTotal" to String.format(Locale.US, "%.2f", order.grossTotal),
            "advancePaid" to String.format(Locale.US, "%.2f", order.advancePaid),
            "balanceDue" to String.format(Locale.US, "%.2f", order.balanceDue),
            "status" to order.status,
            "deliveredDate" to (order.deliveredDateIso ?: ""),
            "deliveredPaymentMethod" to (order.deliveredPaymentMethod ?: ""),
            "advancePaymentMode" to OrderAdvancePaymentStore.getMode(context, order.invoiceNo),
            "refundAmount" to String.format(Locale.US, "%.2f", order.refundAmount),
            "refundReason" to (order.refundReason ?: ""),
            "refundedDate" to (order.refundedDateIso ?: ""),
            "discountType" to order.discountType,
            "discountValue" to String.format(Locale.US, "%.2f", order.discountValue),
            "discountAmount" to String.format(Locale.US, "%.2f", order.discountAmount),
            "models" to abayas.joinToString(", ") { it.modelNumber },
            "pieces" to abayas.size,
            "abayasData" to abayasArray.toString()
        )
    }

    suspend fun saveBespokeOrderLocal(
        order: OrderEntity,
        nextTailorPointer: Int,
        nextOrderNumber: Int? = null
    ) = withContext(Dispatchers.IO) {
        val currentSettings = dao.getShopSettings() ?: ShopSettingsEntity()
        dao.upsertShopSettings(
            currentSettings.copy(
                tailorPointer = nextTailorPointer,
                nextOrderNumber = nextOrderNumber ?: currentSettings.nextOrderNumber
            )
        )
        dao.deleteDeletedBillById(order.invoiceNo)
        ResurrectedBillStore.markCreated(context, order.invoiceNo, order.createdAtMillis)
        dao.upsertOrder(order)
    }

    suspend fun pushBespokeOrderToCloud(
        order: OrderEntity,
        abayas: List<BespokeAbayaItem>,
        webhookUrl: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        cloudSync.pushPayloadDetailed(webhookUrl, buildBespokeOrderPayload(order, abayas))
    }

    suspend fun saveBespokeOrder(
        order: OrderEntity,
        abayas: List<BespokeAbayaItem>,
        nextTailorPointer: Int,
        webhookUrl: String,
        nextOrderNumber: Int? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        saveBespokeOrderLocal(order, nextTailorPointer, nextOrderNumber)
        pushBespokeOrderToCloud(order, abayas, webhookUrl)
    }

    suspend fun updateOrderStatus(order: OrderEntity, newStatus: String, webhookUrl: String) = withContext(Dispatchers.IO) {
        val updated = order.copy(status = newStatus)
        dao.upsertOrder(updated)
        cloudSync.pushPayloadDetailed(
            webhookUrl,
            mapOf(
                "type" to "STATUS_UPDATE",
                "invoiceNo" to updated.invoiceNo,
                "status" to newStatus
            )
        )
    }

    suspend fun updateOrderAbayas(
        order: OrderEntity,
        updatedAbayas: List<BespokeAbayaItem>,
        webhookUrl: String
    ): OrderEntity = withContext(Dispatchers.IO) {
        val updated = order.copy(abayasJson = serializeAbayas(updatedAbayas))
        dao.upsertOrder(updated)
        cloudSync.pushPayloadDetailed(webhookUrl, buildBespokeOrderPayload(updated, updatedAbayas))
        updated
    }

    suspend fun settleAndDeliverOrder(
        order: OrderEntity,
        settledBalance: Double,
        paymentMode: String,
        deliveredDateIso: String,
        webhookUrl: String
    ): OrderEntity = withContext(Dispatchers.IO) {
        val updated = order.copy(
            status = OrderStatus.DELIVERED,
            deliveredDateIso = deliveredDateIso,
            finalSettlementPaid = settledBalance,
            deliveredPaymentMethod = paymentMode,
            advancePaid = order.grossTotal,
            balanceDue = 0.0
        )
        dao.upsertOrder(updated)
        cloudSync.pushPayloadDetailed(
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
        updated
    }

    suspend fun refundBespokeOrder(
        order: OrderEntity,
        refundAmount: Double,
        reason: String,
        refundedDateIso: String,
        webhookUrl: String
    ): OrderEntity = withContext(Dispatchers.IO) {
        val updated = order.copy(
            status = OrderStatus.REFUNDED,
            balanceDue = 0.0,
            refundAmount = refundAmount.coerceAtLeast(0.0),
            refundReason = reason.trim().ifEmpty { "Customer Refund" },
            refundedDateIso = refundedDateIso
        )
        dao.upsertOrder(updated)
        cloudSync.pushPayloadDetailed(
            webhookUrl,
            mapOf(
                "type" to "ORDER_REFUNDED",
                "invoiceNo" to updated.invoiceNo,
                "status" to OrderStatus.REFUNDED,
                "refundAmount" to String.format(Locale.US, "%.2f", updated.refundAmount),
                "refundReason" to (updated.refundReason ?: ""),
                "refundedDate" to refundedDateIso
            )
        )
        updated
    }

    suspend fun cancelBespokeOrder(
        order: OrderEntity,
        refundAmount: Double,
        reason: String,
        approvedBy: String,
        cancelledDateIso: String,
        webhookUrl: String
    ): OrderEntity = withContext(Dispatchers.IO) {
        val fullReason = buildString {
            append("CANCELLED")
            val cleanReason = reason.trim()
            if (cleanReason.isNotEmpty()) append(" • $cleanReason")
            append(" • Approved by ${approvedBy.trim().ifEmpty { "Owner" }}")
        }
        val updated = order.copy(
            status = OrderStatus.CANCELLED,
            balanceDue = 0.0,
            refundAmount = refundAmount.coerceAtLeast(0.0),
            refundReason = fullReason,
            refundedDateIso = cancelledDateIso
        )
        dao.upsertOrder(updated)
        cloudSync.pushPayloadDetailed(
            webhookUrl,
            mapOf(
                "type" to "ORDER_REFUNDED",
                "invoiceNo" to updated.invoiceNo,
                "status" to OrderStatus.CANCELLED,
                "refundAmount" to String.format(Locale.US, "%.2f", updated.refundAmount),
                "refundReason" to fullReason,
                "refundedDate" to cancelledDateIso
            )
        )
        updated
    }

    suspend fun deleteBespokeOrder(order: OrderEntity, webhookUrl: String) = withContext(Dispatchers.IO) {
        dao.deleteOrderByInvoiceNo(order.invoiceNo)
        ResurrectedBillStore.clear(context, order.invoiceNo)
        val entry = DeletedBillEntity(
            billId = order.invoiceNo.uppercase(),
            billType = "BESPOKE",
            deletedAtMillis = System.currentTimeMillis(),
            syncedToCloud = false
        )
        dao.upsertDeletedBill(entry)
        val res = cloudSync.pushPayloadDetailed(
            webhookUrl,
            mapOf(
                "type" to "BILL_DELETED",
                "billType" to "BESPOKE",
                "billId" to order.invoiceNo,
                "invoiceNo" to order.invoiceNo,
                "deletedAtMillis" to entry.deletedAtMillis
            )
        )
        if (res.isSuccess) {
            dao.upsertDeletedBill(entry.copy(syncedToCloud = true))
        }
    }

    private fun statusRank(status: String): Int {
        val clean = status.trim()
        return when {
            clean.equals(OrderStatus.IN_CUTTING, ignoreCase = true) -> 1
            clean.equals(OrderStatus.IN_STITCHING, ignoreCase = true) -> 2
            clean.equals(OrderStatus.READY_FOR_DISPATCH, ignoreCase = true) ||
                clean.equals("Ready Pickup", ignoreCase = true) -> 3
            clean.equals(OrderStatus.DELIVERED, ignoreCase = true) -> 4
            clean.equals(OrderStatus.REFUNDED, ignoreCase = true) -> 5
            clean.equals(OrderStatus.CANCELLED, ignoreCase = true) -> 6
            else -> 0
        }
    }

    private fun fileExistsNonEmpty(path: String): Boolean {
        if (path.isBlank()) return false
        val f = File(path)
        return f.exists() && f.length() > 0L
    }

    private fun materializeCloudAbayas(c: CloudOrderDto): List<BespokeAbayaItem> {
        val safeInv = c.invoiceNo.replace(Regex("[^A-Za-z0-9_-]"), "_")
        if (c.abayas.isNotEmpty()) {
            return c.abayas.mapIndexed { idx, ab ->
                val photoPath = SketchAndImageUtils.saveCloudBase64Image(
                    context,
                    ab.photoB64,
                    "cloud_${safeInv}_p_$idx.jpg",
                    overwrite = true
                )
                val workPhotoPath = SketchAndImageUtils.saveCloudBase64Image(
                    context,
                    ab.workPhotoB64,
                    "cloud_${safeInv}_wp_$idx.jpg",
                    overwrite = true
                )
                val sketchPath = SketchAndImageUtils.saveCloudBase64Image(
                    context,
                    ab.sketchB64,
                    "cloud_${safeInv}_s_$idx.jpg",
                    overwrite = true
                )
                val chartPath = SketchAndImageUtils.saveCloudBase64Image(
                    context,
                    ab.extraB64,
                    "cloud_${safeInv}_c_$idx.jpg",
                    overwrite = true
                )
                val shawlPath = SketchAndImageUtils.saveCloudBase64Image(
                    context,
                    ab.shawlSketchB64,
                    "cloud_${safeInv}_sh_$idx.jpg",
                    overwrite = true
                )
                val additionalPaths = ab.additionalPhotosB64.mapIndexedNotNull { pIdx, b64 ->
                    SketchAndImageUtils.saveCloudBase64Image(
                        context,
                        b64,
                        "cloud_${safeInv}_add_${idx}_$pIdx.jpg",
                        overwrite = true
                    ).takeIf { it.isNotBlank() }
                }
                BespokeAbayaItem(
                    modelNumber = ab.modelNumber,
                    barcode = ab.barcode,
                    selectedModelLabel = ab.selectedModelLabel,
                    fabric = ab.fabric,
                    bottomFabric = ab.bottomFabric,
                    sheilaFabric = ab.sheilaFabric,
                    price = ab.price,
                    assignedTailor = ab.assignedTailor,
                    tailorPieceRate = ab.tailorPieceRate,
                    sheilaLength = ab.sheilaLength,
                    sheilaWidth = ab.sheilaWidth,
                    sheilaCustom = ab.sheilaCustom,
                    notes = ab.notes,
                    drawingNotes = ab.drawingNotes,
                    workTags = ab.workTags,
                    shawlSketchPath = shawlPath,
                    shawlSadaWork = ab.shawlSadaWork,
                    shawlWorkSide = ab.shawlWorkSide,
                    m = UaeMeasurements(
                        length = ab.length,
                        sleeve = ab.sleeve,
                        armhole = ab.armhole,
                        sleeveEnd = ab.sleeveEnd,
                        chest = ab.chest,
                        hip = ab.hip,
                        tapClose = ab.tapClose,
                        neckShoulder = ab.neckShoulder,
                        customBox = ab.customBox,
                        customBoxLabel = ab.customBoxLabel,
                        pantLength = ab.pantLength,
                        pantWaist = ab.pantWaist,
                        pantHip = ab.pantHip,
                        pantBottom = ab.pantBottom,
                        extraMeasurements = ab.extraMeasurements,
                        waist = ab.waist
                    ),
                    photoPath = photoPath,
                    workPhotoPath = workPhotoPath,
                    additionalPhotoPaths = additionalPaths,
                    modelSketchPath = sketchPath,
                    extraChartPath = chartPath
                )
            }
        }
        val models = c.modelsSummary.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        if (models.isEmpty()) return emptyList()
        val grossBase = if (c.grossTotal > 0.0) c.grossTotal else c.netTotal
        val eachPrice = if (grossBase > 0.0) grossBase / models.size else 0.0
        return models.map { model ->
            BespokeAbayaItem(
                modelNumber = model,
                fabric = "Synced Order ($model)",
                price = eachPrice
            )
        }
    }

    private fun hydrateExistingAbayas(
        invoiceNo: String,
        localItems: List<BespokeAbayaItem>,
        cloudDto: CloudOrderDto
    ): List<BespokeAbayaItem>? {
        if (cloudDto.abayas.isEmpty()) return null
        if (localItems.isEmpty() || localItems.all { it.fabric.startsWith("Synced Order") }) {
            return materializeCloudAbayas(cloudDto)
        }
        val safeInv = invoiceNo.replace(Regex("[^A-Za-z0-9_-]"), "_")
        var changed = false
        val updated = localItems.mapIndexed { idx, local ->
            val cloudAb = cloudDto.abayas.getOrNull(idx) ?: return@mapIndexed local
            val nextPhoto = if (!fileExistsNonEmpty(local.photoPath) && cloudAb.photoB64.isNotBlank()) {
                SketchAndImageUtils.saveCloudBase64Image(context, cloudAb.photoB64, "cloud_${safeInv}_p_$idx.jpg", overwrite = true)
                    .also { if (it.isNotBlank()) changed = true }
            } else local.photoPath

            val nextWorkPhoto = if (!fileExistsNonEmpty(local.workPhotoPath) && cloudAb.workPhotoB64.isNotBlank()) {
                SketchAndImageUtils.saveCloudBase64Image(context, cloudAb.workPhotoB64, "cloud_${safeInv}_wp_$idx.jpg", overwrite = true)
                    .also { if (it.isNotBlank()) changed = true }
            } else local.workPhotoPath

            val nextAdditionalPhotos = if (local.additionalPhotoPaths.none { fileExistsNonEmpty(it) } && cloudAb.additionalPhotosB64.isNotEmpty()) {
                cloudAb.additionalPhotosB64.mapIndexedNotNull { pIdx, b64 ->
                    SketchAndImageUtils.saveCloudBase64Image(
                        context,
                        b64,
                        "cloud_${safeInv}_add_${idx}_$pIdx.jpg",
                        overwrite = true
                    ).takeIf { it.isNotBlank() }
                }.also { if (it.isNotEmpty()) changed = true }
            } else local.additionalPhotoPaths

            val nextSketch = if (!fileExistsNonEmpty(local.modelSketchPath) && cloudAb.sketchB64.isNotBlank()) {
                SketchAndImageUtils.saveCloudBase64Image(context, cloudAb.sketchB64, "cloud_${safeInv}_s_$idx.jpg", overwrite = true)
                    .also { if (it.isNotBlank()) changed = true }
            } else local.modelSketchPath

            val nextChart = if (!fileExistsNonEmpty(local.extraChartPath) && cloudAb.extraB64.isNotBlank()) {
                SketchAndImageUtils.saveCloudBase64Image(context, cloudAb.extraB64, "cloud_${safeInv}_c_$idx.jpg", overwrite = true)
                    .also { if (it.isNotBlank()) changed = true }
            } else local.extraChartPath

            val nextShawl = if (!fileExistsNonEmpty(local.shawlSketchPath) && cloudAb.shawlSketchB64.isNotBlank()) {
                SketchAndImageUtils.saveCloudBase64Image(context, cloudAb.shawlSketchB64, "cloud_${safeInv}_sh_$idx.jpg", overwrite = true)
                    .also { if (it.isNotBlank()) changed = true }
            } else local.shawlSketchPath

            val nextSheilaCustom = local.sheilaCustom.ifBlank { cloudAb.sheilaCustom }
                .also { if (it != local.sheilaCustom) changed = true }

            local.copy(
                sheilaCustom = nextSheilaCustom,
                photoPath = nextPhoto,
                workPhotoPath = nextWorkPhoto,
                additionalPhotoPaths = nextAdditionalPhotos,
                modelSketchPath = nextSketch,
                extraChartPath = nextChart,
                shawlSketchPath = nextShawl
            )
        }
        return if (changed) updated else null
    }

    suspend fun syncCloudOrders(
        webhookUrl: String,
        pushLocalBackup: Boolean = true
    ): Result<CloudSyncOutcome> = withContext(Dispatchers.IO) {
        val result = cloudSync.pullSnapshot(webhookUrl)
        result.map { snapshot ->
            val deletedEntries = dao.getDeletedBillsOnce().associateBy { it.billId.uppercase() }.toMutableMap()

            // 1. Apply remote deletions locally (skipping if local order was created/resurrected more recently)
            val localOrdersMap = dao.getOrdersOnce().associateBy { it.invoiceNo.uppercase() }
            for (delInv in snapshot.deletedOrderIds) {
                val localOrd = localOrdersMap[delInv]
                val remoteDelTs = snapshot.deletedOrderTimestamps[delInv] ?: 0L
                val localTs = maxOf(
                    localOrd?.createdAtMillis ?: 0L,
                    ResurrectedBillStore.getCreatedAt(context, delInv)
                )
                if (localOrd != null && localTs > remoteDelTs &&
                    (remoteDelTs > 0L || (System.currentTimeMillis() - localTs) < 3_600_000L)
                ) {
                    continue
                }
                dao.deleteOrderByInvoiceNo(delInv)
                val existingDel = deletedEntries[delInv]
                if (existingDel == null || !existingDel.syncedToCloud || remoteDelTs > existingDel.deletedAtMillis) {
                    val entry = DeletedBillEntity(delInv, "BESPOKE", remoteDelTs, syncedToCloud = true)
                    dao.upsertDeletedBill(entry)
                    deletedEntries[delInv] = entry
                }
            }
            for (delSale in snapshot.deletedSaleIds) {
                dao.deleteRetailSaleByReceiptNo(delSale)
                val existingDel = deletedEntries[delSale]
                if (existingDel == null || !existingDel.syncedToCloud) {
                    val entry = DeletedBillEntity(delSale, "POS", 0L, syncedToCloud = true)
                    dao.upsertDeletedBill(entry)
                    deletedEntries[delSale] = entry
                }
            }
            for (delExp in snapshot.deletedExpenseIds) {
                dao.deleteExpenseById(delExp)
                val existingDel = deletedEntries[delExp]
                if (existingDel == null || !existingDel.syncedToCloud) {
                    val entry = DeletedBillEntity(delExp, "EXPENSE", 0L, syncedToCloud = true)
                    dao.upsertDeletedBill(entry)
                    deletedEntries[delExp] = entry
                }
            }

            // 2. Push any unsynced local deletions to Google Sheets
            var pushedCount = 0
            var pushFailures = 0
            var lastPushError: String? = null

            if (pushLocalBackup) {
                deletedEntries.values.filter { !it.syncedToCloud }.forEach { del ->
                    val payload = when (del.billType) {
                        "PRODUCT" -> mapOf(
                            "type" to "PRODUCT_DELETED",
                            "id" to del.billId.substringAfter("::"),
                            "deletedAtMillis" to del.deletedAtMillis
                        )
                        "CATEGORY" -> mapOf(
                            "type" to "CATEGORY_DELETED",
                            "id" to del.billId.substringAfter("::"),
                            "deletedAtMillis" to del.deletedAtMillis
                        )
                        "STAFF" -> mapOf(
                            "type" to "STAFF_DELETED",
                            "id" to del.billId.substringAfter("::"),
                            "deletedAtMillis" to del.deletedAtMillis
                        )
                        "TAILOR" -> mapOf(
                            "type" to "TAILOR_DELETED",
                            "id" to del.billId.substringAfter("::"),
                            "deletedAtMillis" to del.deletedAtMillis
                        )
                        "EXPENSE" -> mapOf(
                            "type" to "EXPENSE_DELETED",
                            "billType" to "EXPENSE",
                            "billId" to del.billId,
                            "id" to del.billId,
                            "expenseId" to del.billId,
                            "deletedAtMillis" to del.deletedAtMillis
                        )
                        "POS" -> mapOf(
                            "type" to "BILL_DELETED",
                            "billType" to "POS",
                            "billId" to del.billId,
                            "receiptNo" to del.billId,
                            "deletedAtMillis" to del.deletedAtMillis
                        )
                        else -> mapOf(
                            "type" to "BILL_DELETED",
                            "billType" to del.billType,
                            "billId" to del.billId,
                            "invoiceNo" to del.billId,
                            "deletedAtMillis" to del.deletedAtMillis
                        )
                    }
                    val res = cloudSync.pushPayloadDetailed(webhookUrl, payload)
                    if (res.isSuccess) {
                        dao.upsertDeletedBill(del.copy(syncedToCloud = true))
                        pushedCount++
                    } else {
                        pushFailures++
                        lastPushError = res.exceptionOrNull()?.message
                    }
                }
            }

            // 3. Merge cloud bespoke orders into local DB (only upsert actually new/changed rows)
            val currentOrders = dao.getOrdersOnce()
            val existingOrders = currentOrders.associateBy { it.invoiceNo.uppercase() }.toMutableMap()
            val ordersToUpsert = mutableListOf<OrderEntity>()
            val newActiveOrders = mutableListOf<OrderEntity>()
            var pulledNewCount = 0

            val cloudOrdersByKey = snapshot.orders.associateBy { it.invoiceNo.uppercase() }
            for (c in snapshot.orders) {
                val key = c.invoiceNo.uppercase()
                val createdMillis = c.createdAtMillis.takeIf { it > 0L } ?: parseIsoMillis(c.dateIso)
                val localDel = deletedEntries[key]
                if (localDel != null) {
                    if (localDel.syncedToCloud && createdMillis > localDel.deletedAtMillis) {
                        dao.deleteDeletedBillById(localDel.billId)
                        dao.deleteDeletedBillById(c.invoiceNo)
                        deletedEntries.remove(key)
                        ResurrectedBillStore.markCreated(context, c.invoiceNo, createdMillis)
                    } else {
                        existingOrders.remove(key)
                        dao.deleteOrderByInvoiceNo(c.invoiceNo)
                        continue
                    }
                }
                if (c.advancePaymentMode.isNotBlank()) {
                    OrderAdvancePaymentStore.setMode(context, c.invoiceNo, c.advancePaymentMode)
                }
                val ex = existingOrders[key]
                if (ex == null) {
                    val items = materializeCloudAbayas(c)
                    val newOrder = OrderEntity(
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
                        deliveredPaymentMethod = c.deliveredPaymentMethod,
                        abayasJson = serializeAbayas(items),
                        refundAmount = c.refundAmount,
                        refundReason = c.refundReason,
                        refundedDateIso = c.refundedDateIso,
                        discountType = c.discountType,
                        discountValue = c.discountValue,
                        discountAmount = c.discountAmount
                    )
                    existingOrders[key] = newOrder
                    ordersToUpsert.add(newOrder)
                    pulledNewCount++
                    if (newOrder.status == OrderStatus.IN_CUTTING || newOrder.status == OrderStatus.IN_STITCHING) {
                        newActiveOrders.add(newOrder)
                    }
                } else if (c.createdAtMillis > 0L && ex.createdAtMillis > 0L && c.createdAtMillis > ex.createdAtMillis + 2_000L) {
                    // Brand-new recreated order from cloud reusing same invoice #: replace cleanly (never keep old Refunded/Delivered!)
                    val items = materializeCloudAbayas(c)
                    val freshOrder = OrderEntity(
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
                        createdAtMillis = c.createdAtMillis,
                        deliveredDateIso = c.deliveredDateIso,
                        deliveredPaymentMethod = c.deliveredPaymentMethod,
                        abayasJson = serializeAbayas(items),
                        refundAmount = c.refundAmount,
                        refundReason = c.refundReason,
                        refundedDateIso = c.refundedDateIso,
                        discountType = c.discountType,
                        discountValue = c.discountValue,
                        discountAmount = c.discountAmount
                    )
                    existingOrders[key] = freshOrder
                    ordersToUpsert.add(freshOrder)
                } else if (c.createdAtMillis > 0L && ex.createdAtMillis > c.createdAtMillis + 2_000L) {
                    // Local order is strictly newer than the older cloud row (reused invoice #): keep local untouched
                } else {
                    val useCloudStatus = statusRank(c.status) > statusRank(ex.status)
                    val mergedStatus = if (useCloudStatus) c.status else ex.status
                    val isDelivered = mergedStatus == OrderStatus.DELIVERED
                    val isRefunded = OrderStatus.isClosedOut(mergedStatus)
                    val existingAbayas = parseAbayas(ex.abayasJson)
                    val hydratedAbayas = hydrateExistingAbayas(ex.invoiceNo, existingAbayas, c)
                    val mergedAbayasJson = if (hydratedAbayas != null) {
                        serializeAbayas(hydratedAbayas)
                    } else {
                        ex.abayasJson
                    }
                    val resolvedCreatedMillis = when {
                        c.createdAtMillis > 0L -> c.createdAtMillis
                        ex.createdAtMillis > 0L -> ex.createdAtMillis
                        else -> createdMillis
                    }
                    val mergedOrder = ex.copy(
                        status = mergedStatus,
                        createdAtMillis = resolvedCreatedMillis,
                        advancePaid = if (isDelivered) ex.grossTotal else ex.advancePaid,
                        balanceDue = if (isDelivered || isRefunded) 0.0 else ex.balanceDue,
                        deliveredDateIso = ex.deliveredDateIso ?: c.deliveredDateIso,
                        deliveredPaymentMethod = ex.deliveredPaymentMethod ?: c.deliveredPaymentMethod,
                        refundAmount = if (ex.refundAmount > 0.0) ex.refundAmount else c.refundAmount,
                        refundReason = ex.refundReason ?: c.refundReason,
                        refundedDateIso = ex.refundedDateIso ?: c.refundedDateIso,
                        discountType = ex.discountType.ifBlank { c.discountType },
                        discountValue = if (ex.discountAmount > 0.0) ex.discountValue else c.discountValue,
                        discountAmount = if (ex.discountAmount > 0.0) ex.discountAmount else c.discountAmount,
                        abayasJson = mergedAbayasJson
                    )
                    if (mergedOrder != ex) {
                        existingOrders[key] = mergedOrder
                        ordersToUpsert.add(mergedOrder)
                    }
                }
            }
            if (ordersToUpsert.isNotEmpty()) {
                dao.upsertAllOrders(ordersToUpsert)
            }

            // 4. Merge cloud POS sales into local DB (only upsert new/changed rows)
            val existingSales = dao.getRetailSalesOnce().associateBy { it.receiptNo.uppercase() }.toMutableMap()
            val salesToUpsert = mutableListOf<RetailSaleEntity>()
            val cloudSalesByKey = snapshot.retailSales.associateBy { it.receiptNo.uppercase() }
            for (cs in snapshot.retailSales) {
                val key = cs.receiptNo.uppercase()
                if (key in deletedEntries) {
                    existingSales.remove(key)
                    dao.deleteRetailSaleByReceiptNo(cs.receiptNo)
                    continue
                }
                val ex = existingSales[key]
                if (ex == null) {
                    val newSale = RetailSaleEntity(
                        receiptNo = cs.receiptNo,
                        dateIso = cs.dateIso.ifEmpty { "2026-01-01T00:00:00" },
                        createdAtMillis = cs.createdAtMillis.takeIf { it > 0L }
                            ?: parseIsoMillis(cs.dateIso),
                        staff = cs.staff,
                        paymentMode = cs.paymentMode,
                        itemsJson = serializeCartItems(cs.items),
                        subtotal = cs.subtotal,
                        vat = cs.vat,
                        grossTotal = cs.grossTotal,
                        status = cs.status,
                        refundAmount = cs.refundAmount,
                        refundReason = cs.refundReason,
                        refundedDateIso = cs.refundedDateIso,
                        discountType = cs.discountType,
                        discountValue = cs.discountValue,
                        discountAmount = cs.discountAmount,
                        customerName = cs.customerName,
                        customerPhone = cs.customerPhone,
                        cashAmount = cs.cashAmount,
                        cardAmount = cs.cardAmount,
                        transferAmount = cs.transferAmount,
                        cashTendered = cs.cashTendered,
                        changeDue = cs.changeDue
                    )
                    existingSales[key] = newSale
                    salesToUpsert.add(newSale)
                    pulledNewCount++
                } else if (cs.status == "Refunded" && ex.status != "Refunded") {
                    val refundedSale = ex.copy(
                        status = "Refunded",
                        refundAmount = if (cs.refundAmount > 0.0) cs.refundAmount else ex.grossTotal,
                        refundReason = cs.refundReason ?: ex.refundReason,
                        refundedDateIso = cs.refundedDateIso ?: ex.refundedDateIso
                    )
                    existingSales[key] = refundedSale
                    salesToUpsert.add(refundedSale)
                }
            }
            if (salesToUpsert.isNotEmpty()) {
                dao.upsertAllRetailSales(salesToUpsert)
            }

            // 5. Merge cloud Expenses into local DB (only upsert new rows)
            val existingExpenses = dao.getExpensesOnce().associateBy { it.id.uppercase() }.toMutableMap()
            val expensesToUpsert = mutableListOf<ExpenseEntity>()
            val cloudExpensesByKey = snapshot.expenses.associateBy { it.id.uppercase() }
            for (ce in snapshot.expenses) {
                val key = ce.id.uppercase()
                if (key in deletedEntries) {
                    existingExpenses.remove(key)
                    dao.deleteExpenseById(ce.id)
                    continue
                }
                if (existingExpenses[key] == null) {
                    val newExp = ExpenseEntity(
                        id = ce.id,
                        title = ce.title,
                        category = ce.category,
                        amount = ce.amount,
                        vatAmount = ce.vatAmount,
                        paymentMode = ce.paymentMode,
                        notes = ce.notes,
                        staff = ce.staff,
                        dateIso = ce.dateIso.ifEmpty { "2026-01-01T00:00:00" },
                        createdAtMillis = parseIsoMillis(ce.dateIso).takeIf { it > 0L } ?: System.currentTimeMillis()
                    )
                    existingExpenses[key] = newExp
                    expensesToUpsert.add(newExp)
                    pulledNewCount++
                }
            }
            if (expensesToUpsert.isNotEmpty()) {
                dao.upsertAllExpenses(expensesToUpsert)
            }

            // 6. Auto-backup local orders (and drawings), POS sales, and expenses missing from Google Sheets
            if (pushLocalBackup) {
                for ((key, localOrder) in existingOrders) {
                    if (key in deletedEntries) continue
                    val cloudOrder = cloudOrdersByKey[key]
                    val localAbayas = parseAbayas(localOrder.abayasJson)
                    val localHasAnyImages = localAbayas.any {
                        fileExistsNonEmpty(it.photoPath) ||
                            fileExistsNonEmpty(it.workPhotoPath) ||
                            it.additionalPhotoPaths.any { ap -> fileExistsNonEmpty(ap) } ||
                            fileExistsNonEmpty(it.modelSketchPath) ||
                            fileExistsNonEmpty(it.extraChartPath) ||
                            fileExistsNonEmpty(it.shawlSketchPath)
                    }
                    val cloudHasAnyImages = cloudOrder?.abayas?.any {
                        it.photoB64.isNotBlank() ||
                            it.workPhotoB64.isNotBlank() ||
                            it.additionalPhotosB64.isNotEmpty() ||
                            it.sketchB64.isNotBlank() ||
                            it.extraB64.isNotBlank() ||
                            it.shawlSketchB64.isNotBlank()
                    } == true

                    val localIsNewerOrder = cloudOrder != null &&
                        localOrder.createdAtMillis > 0L &&
                        cloudOrder.createdAtMillis > 0L &&
                        localOrder.createdAtMillis > cloudOrder.createdAtMillis + 2_000L

                    if (cloudOrder == null || localIsNewerOrder || (localHasAnyImages && !cloudHasAnyImages)) {
                        val pushRes = cloudSync.pushPayloadDetailed(
                            webhookUrl,
                            buildBespokeOrderPayload(localOrder, localAbayas)
                        )
                        if (pushRes.isSuccess) pushedCount++
                        else {
                            pushFailures++
                            lastPushError = pushRes.exceptionOrNull()?.message
                        }
                    } else if (statusRank(localOrder.status) > statusRank(cloudOrder.status)) {
                        val pushRes = when (localOrder.status) {
                            OrderStatus.REFUNDED, OrderStatus.CANCELLED -> cloudSync.pushPayloadDetailed(
                                webhookUrl,
                                mapOf(
                                    "type" to "ORDER_REFUNDED",
                                    "invoiceNo" to localOrder.invoiceNo,
                                    "status" to localOrder.status,
                                    "refundAmount" to String.format(Locale.US, "%.2f", localOrder.refundAmount),
                                    "refundReason" to (localOrder.refundReason ?: ""),
                                    "refundedDate" to (localOrder.refundedDateIso ?: "")
                                )
                            )
                            OrderStatus.DELIVERED -> cloudSync.pushPayloadDetailed(
                                webhookUrl,
                                mapOf(
                                    "type" to "DELIVERY_SETTLED",
                                    "invoiceNo" to localOrder.invoiceNo,
                                    "status" to OrderStatus.DELIVERED,
                                    "deliveredDate" to (localOrder.deliveredDateIso ?: ""),
                                    "balanceDue" to "0.00",
                                    "paymentMode" to (localOrder.deliveredPaymentMethod ?: "Settled")
                                )
                            )
                            else -> cloudSync.pushPayloadDetailed(
                                webhookUrl,
                                mapOf(
                                    "type" to "STATUS_UPDATE",
                                    "invoiceNo" to localOrder.invoiceNo,
                                    "status" to localOrder.status
                                )
                            )
                        }
                        if (pushRes.isSuccess) pushedCount++
                        else {
                            pushFailures++
                            lastPushError = pushRes.exceptionOrNull()?.message
                        }
                    }
                }

                for ((key, localSale) in existingSales) {
                    if (key in deletedEntries) continue
                    val cloudSale = cloudSalesByKey[key]
                    if (cloudSale == null) {
                        val res = cloudSync.pushPayloadDetailed(
                            webhookUrl,
                            buildPosSalePayload(localSale, parseCartItems(localSale.itemsJson))
                        )
                        if (res.isSuccess) pushedCount++
                        else {
                            pushFailures++
                            lastPushError = res.exceptionOrNull()?.message
                        }
                    } else if (localSale.status == "Refunded" && cloudSale.status != "Refunded") {
                        val res = cloudSync.pushPayloadDetailed(
                            webhookUrl,
                            mapOf(
                                "type" to "POS_REFUNDED",
                                "receiptNo" to localSale.receiptNo,
                                "status" to "Refunded",
                                "refundAmount" to String.format(Locale.US, "%.2f", localSale.refundAmount),
                                "refundReason" to (localSale.refundReason ?: ""),
                                "refundedDate" to (localSale.refundedDateIso ?: "")
                            )
                        )
                        if (res.isSuccess) pushedCount++
                        else {
                            pushFailures++
                            lastPushError = res.exceptionOrNull()?.message
                        }
                    }
                }

                for ((key, localExpense) in existingExpenses) {
                    if (key in deletedEntries) continue
                    if (cloudExpensesByKey[key] == null) {
                        val res = cloudSync.pushPayloadDetailed(webhookUrl, buildExpensePayload(localExpense))
                        if (res.isSuccess) pushedCount++
                        else {
                            pushFailures++
                            lastPushError = res.exceptionOrNull()?.message
                        }
                    }
                }
            }

            // 7. Merge & sync Products (Models/Items), Categories, Staff, Tailors, Cloth Options, and Shop Settings
            // 7a. Categories
            val localCategories = dao.getCategoriesOnce().associateBy { it.id.uppercase() }.toMutableMap()
            snapshot.deletedCategoryIds.forEach { (key, delTs) ->
                val localTs = CloudEntityMetaStore.getUpdatedAt(context, "CATEGORY", key)
                if (localTs <= delTs) {
                    val removed = localCategories.remove(key)
                    if (removed != null) dao.deleteCategoryById(removed.id)
                    val tKey = CloudEntityMetaStore.keyFor("CATEGORY", key)
                    if (deletedEntries[tKey] == null) {
                        val entry = DeletedBillEntity(tKey, "CATEGORY", delTs, syncedToCloud = true)
                        dao.upsertDeletedBill(entry)
                        deletedEntries[tKey] = entry
                    }
                }
            }
            val cloudCategoriesByKey = snapshot.categories.associateBy { it.id.uppercase() }
            val catsToUpsert = mutableListOf<CategoryEntity>()
            for (cc in snapshot.categories) {
                val key = cc.id.uppercase()
                val localDel = deletedEntries[CloudEntityMetaStore.keyFor("CATEGORY", key)]
                if (localDel != null && cc.updatedAtMillis <= localDel.deletedAtMillis) continue
                if (localDel != null && cc.updatedAtMillis > localDel.deletedAtMillis) {
                    dao.deleteDeletedBillById(localDel.billId)
                    deletedEntries.remove(localDel.billId)
                }
                val ex = localCategories[key]
                val localTs = CloudEntityMetaStore.getUpdatedAt(context, "CATEGORY", key)
                if (ex == null || cc.updatedAtMillis > localTs) {
                    val next = CategoryEntity(cc.id, cc.name, cc.colorHex)
                    if (next != ex) {
                        catsToUpsert.add(next)
                        localCategories[key] = next
                        pulledNewCount++
                    }
                    CloudEntityMetaStore.markUpdated(context, "CATEGORY", cc.id, cc.updatedAtMillis.coerceAtLeast(1L))
                }
            }
            if (catsToUpsert.isNotEmpty()) dao.upsertAllCategories(catsToUpsert)

            // 7b. Staff & 4-Digit PINs
            val localStaff = dao.getStaffOnce().associateBy { it.id.uppercase() }.toMutableMap()
            snapshot.deletedStaffIds.forEach { (key, delTs) ->
                if (key == "ST1") return@forEach
                val localTs = CloudEntityMetaStore.getUpdatedAt(context, "STAFF", key)
                if (localTs <= delTs) {
                    val removed = localStaff.remove(key)
                    if (removed != null) dao.deleteStaffById(removed.id)
                    val tKey = CloudEntityMetaStore.keyFor("STAFF", key)
                    if (deletedEntries[tKey] == null) {
                        val entry = DeletedBillEntity(tKey, "STAFF", delTs, syncedToCloud = true)
                        dao.upsertDeletedBill(entry)
                        deletedEntries[tKey] = entry
                    }
                }
            }
            val cloudStaffByKey = snapshot.staff.associateBy { it.id.uppercase() }
            val staffToUpsert = mutableListOf<StaffEntity>()
            for (cs in snapshot.staff) {
                val key = cs.id.uppercase()
                val localDel = deletedEntries[CloudEntityMetaStore.keyFor("STAFF", key)]
                if (localDel != null && cs.updatedAtMillis <= localDel.deletedAtMillis) continue
                if (localDel != null && cs.updatedAtMillis > localDel.deletedAtMillis) {
                    dao.deleteDeletedBillById(localDel.billId)
                    deletedEntries.remove(localDel.billId)
                }
                val ex = localStaff[key]
                val localTs = CloudEntityMetaStore.getUpdatedAt(context, "STAFF", key)
                if (ex == null || cs.updatedAtMillis > localTs) {
                    val next = StaffEntity(cs.id, cs.name, cs.role, cs.roleLabel, cs.pin, cs.avatar)
                    if (next != ex) {
                        staffToUpsert.add(next)
                        localStaff[key] = next
                        pulledNewCount++
                    }
                    CloudEntityMetaStore.markUpdated(context, "STAFF", cs.id, cs.updatedAtMillis.coerceAtLeast(1L))
                }
            }
            if (staffToUpsert.isNotEmpty()) dao.upsertAllStaff(staffToUpsert)

            // 7c. Tailors
            val localTailors = dao.getTailorsOnce().associateBy { it.id.uppercase() }.toMutableMap()
            snapshot.deletedTailorIds.forEach { (key, delTs) ->
                val localTs = CloudEntityMetaStore.getUpdatedAt(context, "TAILOR", key)
                if (localTs <= delTs) {
                    val removed = localTailors.remove(key)
                    if (removed != null) dao.deleteTailorById(removed.id)
                    val tKey = CloudEntityMetaStore.keyFor("TAILOR", key)
                    if (deletedEntries[tKey] == null) {
                        val entry = DeletedBillEntity(tKey, "TAILOR", delTs, syncedToCloud = true)
                        dao.upsertDeletedBill(entry)
                        deletedEntries[tKey] = entry
                    }
                }
            }
            val cloudTailorsByKey = snapshot.tailors.associateBy { it.id.uppercase() }
            val tailorsToUpsert = mutableListOf<TailorEntity>()
            for (ct in snapshot.tailors) {
                val key = ct.id.uppercase()
                val localDel = deletedEntries[CloudEntityMetaStore.keyFor("TAILOR", key)]
                if (localDel != null && ct.updatedAtMillis <= localDel.deletedAtMillis) continue
                if (localDel != null && ct.updatedAtMillis > localDel.deletedAtMillis) {
                    dao.deleteDeletedBillById(localDel.billId)
                    deletedEntries.remove(localDel.billId)
                }
                val ex = localTailors[key]
                val localTs = CloudEntityMetaStore.getUpdatedAt(context, "TAILOR", key)
                if (ex == null || ct.updatedAtMillis > localTs) {
                    val next = TailorEntity(ct.id, ct.name, ct.rate)
                    if (next != ex) {
                        tailorsToUpsert.add(next)
                        localTailors[key] = next
                        pulledNewCount++
                    }
                    CloudEntityMetaStore.markUpdated(context, "TAILOR", ct.id, ct.updatedAtMillis.coerceAtLeast(1L))
                }
            }
            if (tailorsToUpsert.isNotEmpty()) dao.upsertAllTailors(tailorsToUpsert)

            // 7d. Products / Items / Models (including images/sketches & stock)
            val localProducts = dao.getProductsOnce().associateBy { it.id.uppercase() }.toMutableMap()
            snapshot.deletedProductIds.forEach { (key, delTs) ->
                val localTs = CloudEntityMetaStore.getUpdatedAt(context, "PRODUCT", key)
                if (localTs <= delTs) {
                    val removed = localProducts.remove(key)
                    if (removed != null) dao.deleteProductById(removed.id)
                    val tKey = CloudEntityMetaStore.keyFor("PRODUCT", key)
                    if (deletedEntries[tKey] == null) {
                        val entry = DeletedBillEntity(tKey, "PRODUCT", delTs, syncedToCloud = true)
                        dao.upsertDeletedBill(entry)
                        deletedEntries[tKey] = entry
                    }
                }
            }
            val cloudProductsByKey = snapshot.products.associateBy { it.id.uppercase() }
            val productsToUpsert = mutableListOf<ProductEntity>()
            for (cp in snapshot.products) {
                val key = cp.id.uppercase()
                val localDel = deletedEntries[CloudEntityMetaStore.keyFor("PRODUCT", key)]
                if (localDel != null && cp.updatedAtMillis <= localDel.deletedAtMillis) continue
                if (localDel != null && cp.updatedAtMillis > localDel.deletedAtMillis) {
                    dao.deleteDeletedBillById(localDel.billId)
                    deletedEntries.remove(localDel.billId)
                }
                val ex = localProducts[key]
                val localTs = CloudEntityMetaStore.getUpdatedAt(context, "PRODUCT", key)
                val safePid = cp.id.replace(Regex("[^A-Za-z0-9_-]"), "_")
                val shouldUpdateFields = ex == null || cp.updatedAtMillis > localTs
                val missingImg = (ex == null || !fileExistsNonEmpty(ex.imagePath)) && cp.imageB64.isNotBlank()
                val missingSk = (ex == null || !fileExistsNonEmpty(ex.sketchPath)) && cp.sketchB64.isNotBlank()
                if (shouldUpdateFields || missingImg || missingSk) {
                    val imgPath = if (missingImg) {
                        SketchAndImageUtils.saveCloudBase64Image(context, cp.imageB64, "cloud_prod_img_$safePid.jpg", overwrite = true)
                    } else ex?.imagePath.orEmpty()
                    val skPath = if (missingSk) {
                        SketchAndImageUtils.saveCloudBase64Image(context, cp.sketchB64, "cloud_prod_sk_$safePid.jpg", overwrite = true)
                    } else ex?.sketchPath.orEmpty()
                    val next = if (shouldUpdateFields) {
                        ProductEntity(
                            id = cp.id,
                            modelNumber = cp.modelNumber,
                            barcode = cp.barcode,
                            name = cp.name,
                            fabric = cp.fabric,
                            categoryId = cp.categoryId,
                            sellPrice = cp.sellPrice,
                            buyCost = cp.buyCost,
                            vat = cp.vat,
                            stock = cp.stock,
                            active = cp.active,
                            imagePath = imgPath.ifBlank { ex?.imagePath.orEmpty() },
                            sketchPath = skPath.ifBlank { ex?.sketchPath.orEmpty() }
                        )
                    } else {
                        ex!!.copy(
                            imagePath = imgPath.ifBlank { ex.imagePath },
                            sketchPath = skPath.ifBlank { ex.sketchPath }
                        )
                    }
                    if (next != ex) {
                        productsToUpsert.add(next)
                        localProducts[key] = next
                        pulledNewCount++
                    }
                    if (shouldUpdateFields) {
                        CloudEntityMetaStore.markUpdated(context, "PRODUCT", cp.id, cp.updatedAtMillis.coerceAtLeast(1L))
                    }
                }
            }
            if (productsToUpsert.isNotEmpty()) dao.upsertAllProducts(productsToUpsert)

            // 7e. Cloth Options (union merge)
            var updatedClothOptions = false
            if (snapshot.clothOptions.isNotEmpty()) {
                val coJson = JSONObject()
                ClothSlot.entries.forEach { slot ->
                    val list = snapshot.clothOptions[slot.jsonKey].orEmpty()
                    if (list.isNotEmpty()) coJson.put(slot.jsonKey, JSONArray(list))
                }
                if (coJson.length() > 0) {
                    val before = ClothOptionStore.exportJsonObject(context).toString()
                    ClothOptionStore.importJsonObject(context, coJson)
                    val after = ClothOptionStore.exportJsonObject(context).toString()
                    updatedClothOptions = before != after
                }
            }

            // 7f. Shop Settings (preserve webhookUrl/logoPath/activeStaffId locally, merge shop profile & max nextOrderNumber)
            snapshot.shopSettings?.let { remoteShop ->
                val curShop = dao.getShopSettings() ?: ShopSettingsEntity()
                val localTs = CloudEntityMetaStore.getShopSettingsUpdatedAt(context)
                val maxOrderNum = maxOf(curShop.nextOrderNumber, remoteShop.nextOrderNumber)
                val mergedShop = if (remoteShop.updatedAtMillis > localTs && remoteShop.name.isNotBlank()) {
                    val safeName = if (ShopSettingsEntity.isLegacyDefaultName(remoteShop.name)) {
                        curShop.name.ifBlank { ShopSettingsEntity.DEFAULT_SHOP_NAME }
                    } else {
                        remoteShop.name
                    }
                    val safeNameAr = if (ShopSettingsEntity.isLegacyDefaultNameAr(remoteShop.nameAr)) {
                        curShop.nameAr.ifBlank { ShopSettingsEntity.DEFAULT_SHOP_NAME_AR }
                    } else {
                        remoteShop.nameAr
                    }
                    curShop.copy(
                        name = safeName,
                        nameAr = safeNameAr,
                        trn = remoteShop.trn.ifBlank { curShop.trn },
                        phone = remoteShop.phone.ifBlank { curShop.phone },
                        address = remoteShop.address.ifBlank { curShop.address },
                        website = remoteShop.website,
                        socialMedia = remoteShop.socialMedia,
                        nextOrderNumber = maxOrderNum
                    )
                } else {
                    curShop.copy(nextOrderNumber = maxOrderNum)
                }
                if (mergedShop != curShop) {
                    dao.upsertShopSettings(mergedShop)
                    if (remoteShop.updatedAtMillis > localTs) {
                        CloudEntityMetaStore.markShopSettingsUpdated(context, remoteShop.updatedAtMillis)
                    }
                }
            }

            // Push missing or locally-newer Categories, Staff, Tailors, Products, Cloth Options & Shop Settings
            if (pushLocalBackup) {
                localCategories.forEach { (key, cat) ->
                    if (CloudEntityMetaStore.keyFor("CATEGORY", key) in deletedEntries) return@forEach
                    val remote = cloudCategoriesByKey[key]
                    val localTs = CloudEntityMetaStore.getUpdatedAt(context, "CATEGORY", key)
                    if (remote == null || localTs > remote.updatedAtMillis) {
                        val res = cloudSync.pushPayloadDetailed(webhookUrl, buildCategoryPayload(cat, localTs.coerceAtLeast(1L)))
                        if (res.isSuccess) pushedCount++ else { pushFailures++; lastPushError = res.exceptionOrNull()?.message }
                    }
                }
                localStaff.forEach { (key, st) ->
                    if (CloudEntityMetaStore.keyFor("STAFF", key) in deletedEntries) return@forEach
                    val remote = cloudStaffByKey[key]
                    val localTs = CloudEntityMetaStore.getUpdatedAt(context, "STAFF", key)
                    if (remote == null || localTs > remote.updatedAtMillis) {
                        val res = cloudSync.pushPayloadDetailed(webhookUrl, buildStaffPayload(st, localTs.coerceAtLeast(1L)))
                        if (res.isSuccess) pushedCount++ else { pushFailures++; lastPushError = res.exceptionOrNull()?.message }
                    }
                }
                localTailors.forEach { (key, t) ->
                    if (CloudEntityMetaStore.keyFor("TAILOR", key) in deletedEntries) return@forEach
                    val remote = cloudTailorsByKey[key]
                    val localTs = CloudEntityMetaStore.getUpdatedAt(context, "TAILOR", key)
                    if (remote == null || localTs > remote.updatedAtMillis) {
                        val res = cloudSync.pushPayloadDetailed(webhookUrl, buildTailorPayload(t, localTs.coerceAtLeast(1L)))
                        if (res.isSuccess) pushedCount++ else { pushFailures++; lastPushError = res.exceptionOrNull()?.message }
                    }
                }
                localProducts.forEach { (key, prod) ->
                    if (CloudEntityMetaStore.keyFor("PRODUCT", key) in deletedEntries) return@forEach
                    val remote = cloudProductsByKey[key]
                    val localTs = CloudEntityMetaStore.getUpdatedAt(context, "PRODUCT", key)
                    val localHasImg = fileExistsNonEmpty(prod.imagePath) || fileExistsNonEmpty(prod.sketchPath)
                    val remoteHasImg = remote != null && (remote.imageB64.isNotBlank() || remote.sketchB64.isNotBlank())
                    if (remote == null || localTs > remote.updatedAtMillis || (localHasImg && !remoteHasImg)) {
                        val res = cloudSync.pushPayloadDetailed(webhookUrl, buildProductPayload(prod, localTs.coerceAtLeast(1L)))
                        if (res.isSuccess) pushedCount++ else { pushFailures++; lastPushError = res.exceptionOrNull()?.message }
                    }
                }
                // Push custom cloth options if any local option isn't in remote snapshot
                val hasNewLocalCloth = ClothSlot.entries.any { slot ->
                    val localSet = ClothOptionStore.getCustomOptions(context, slot)
                    val remoteSet = snapshot.clothOptions[slot.jsonKey].orEmpty().map { it.lowercase() }.toSet()
                    localSet.any { it.lowercase() !in remoteSet }
                }
                if (hasNewLocalCloth) {
                    val res = cloudSync.pushPayloadDetailed(webhookUrl, buildClothOptionsPayload(System.currentTimeMillis()))
                    if (res.isSuccess) pushedCount++
                }
                val curShop = dao.getShopSettings()
                if (curShop != null) {
                    val localShopTs = CloudEntityMetaStore.getShopSettingsUpdatedAt(context)
                    if (snapshot.shopSettings == null || localShopTs > snapshot.shopSettings.updatedAtMillis) {
                        val res = cloudSync.pushPayloadDetailed(webhookUrl, buildShopSettingsPayload(curShop, localShopTs.coerceAtLeast(1L)))
                        if (res.isSuccess) pushedCount++
                    }
                }
            }

            // 8. Merge & sync Customer Call History, Last App Opened logs, and Cash Drawer sessions globally across devices
            val mergedCallLogs = CustomerCallLogStore.mergeRemoteCalls(context, snapshot.callLogs)
            val mergedAppAccessLogs = AppAccessLogStore.mergeRemoteLogs(context, snapshot.appAccessLogs)
            val mergedCashSessions = CashDrawerStore.mergeRemoteSessions(context, snapshot.cashSessions)

            if (pushLocalBackup) {
                val remoteCallIds = snapshot.callLogs.map { it.id }.toSet()
                val weekAgo = System.currentTimeMillis() - 7L * 86_400_000L
                mergedCallLogs.filter { it.id !in remoteCallIds && it.calledAtMillis >= weekAgo }
                    .take(8)
                    .forEach { call ->
                        pushCustomerCall(webhookUrl, call)
                    }

                val remoteAccessIds = snapshot.appAccessLogs.map { it.id }.toSet()
                mergedAppAccessLogs.firstOrNull { it.id !in remoteAccessIds && it.openedAtMillis >= weekAgo }
                    ?.let { access ->
                        pushAppOpened(webhookUrl, access)
                    }

                val remoteSessionMap = snapshot.cashSessions.associateBy { it.id }
                mergedCashSessions.filter { sess ->
                    val rem = remoteSessionMap[sess.id]
                    rem == null || (sess.status == "CLOSED" && rem.status != "CLOSED")
                }.take(8).forEach { sess ->
                    pushCashSession(webhookUrl, sess)
                }
            }

            CloudSyncOutcome(
                totalOrders = existingOrders.size,
                newActiveOrders = newActiveOrders,
                pushedCount = pushedCount,
                pulledNewCount = pulledNewCount,
                pushFailures = pushFailures,
                lastPushError = lastPushError,
                intercomCalls = snapshot.intercomCalls,
                mergedCallLogs = mergedCallLogs,
                mergedAppAccessLogs = mergedAppAccessLogs,
                mergedCashSessions = mergedCashSessions,
                updatedClothOptions = updatedClothOptions
            )
        }
    }

    suspend fun pushCashSession(webhookUrl: String, session: CashSessionRecord): Result<Unit> = withContext(Dispatchers.IO) {
        val payload = mapOf(
            "type" to "CASH_SESSION",
            "id" to session.id,
            "dateIso" to session.dateIso,
            "staffName" to session.staffName,
            "deviceName" to session.deviceName,
            "openedAtMillis" to session.openedAtMillis,
            "closedAtMillis" to session.closedAtMillis,
            "openingCash" to session.openingCash,
            "closingCash" to session.closingCash,
            "expectedCash" to session.expectedCash,
            "difference" to session.difference,
            "notes" to session.notes,
            "status" to session.status,
            "date" to AtelierPrintManager.currentIsoTimestamp()
        )
        cloudSync.pushPayloadDetailed(webhookUrl, payload)
    }

    suspend fun pushCustomerCall(webhookUrl: String, call: CustomerCallRecord): Result<Unit> = withContext(Dispatchers.IO) {
        val payload = mapOf(
            "type" to "CUSTOMER_CALL_LOG",
            "id" to call.id,
            "customerName" to call.customerName,
            "mobile" to call.mobile,
            "normalizedDigits" to call.normalizedDigits,
            "invoiceNo" to call.invoiceNo,
            "calledBy" to call.calledBy,
            "calledAtMillis" to call.calledAtMillis,
            "dateTimeDisplay" to call.dateTimeDisplay,
            "date" to AtelierPrintManager.currentIsoTimestamp()
        )
        cloudSync.pushPayloadDetailed(webhookUrl, payload)
    }

    suspend fun pushAppOpened(webhookUrl: String, access: AppAccessRecord): Result<Unit> = withContext(Dispatchers.IO) {
        val payload = mapOf(
            "type" to "APP_OPENED",
            "id" to access.id,
            "staffName" to access.staffName,
            "roleLabel" to access.roleLabel,
            "deviceName" to access.deviceName,
            "openedAtMillis" to access.openedAtMillis,
            "dateTimeDisplay" to access.dateTimeDisplay,
            "date" to AtelierPrintManager.currentIsoTimestamp()
        )
        cloudSync.pushPayloadDetailed(webhookUrl, payload)
    }

    suspend fun pushIntercomCall(webhookUrl: String, call: IntercomCallDto): Result<Unit> = withContext(Dispatchers.IO) {
        val payload = mapOf(
            "type" to if (call.isReply) "INTERCOM_REPLY" else "INTERCOM_CALL",
            "id" to call.id,
            "senderName" to call.senderName,
            "senderRole" to call.senderRole,
            "targetRole" to call.targetRole,
            "targetName" to call.targetName,
            "message" to call.message,
            "orderRef" to call.orderRef,
            "audioB64" to call.audioB64,
            "createdAtMillis" to call.createdAtMillis,
            "date" to call.dateIso,
            "isReply" to call.isReply
        )
        cloudSync.pushPayloadDetailed(webhookUrl, payload)
    }

    private fun parseIsoMillis(iso: String): Long {
        val raw = iso.trim()
        if (raw.isEmpty()) return 0L
        val utcTz = java.util.TimeZone.getTimeZone("UTC")
        if (raw.endsWith("Z", ignoreCase = true) || raw.endsWith("+00:00")) {
            val cleanUtc = raw.removeSuffix("Z").removeSuffix("z").removeSuffix("+00:00")
            val utcPatterns = listOf("yyyy-MM-dd'T'HH:mm:ss.SSS", "yyyy-MM-dd'T'HH:mm:ss")
            for (pattern in utcPatterns) {
                val parsed = runCatching {
                    SimpleDateFormat(pattern, Locale.US).apply {
                        timeZone = utcTz
                        isLenient = false
                    }.parse(cleanUtc.take(pattern.replace("'", "").length))?.time
                }.getOrNull()
                if (parsed != null) return parsed
            }
        }
        val tzPatterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd HH:mm:ssXXX"
        )
        for (pattern in tzPatterns) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }.parse(raw)?.time
            }.getOrNull()
            if (parsed != null) return parsed
        }
        val localPatterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy/MM/dd HH:mm:ss",
            "dd/MM/yyyy HH:mm:ss",
            "yyyy-MM-dd",
            "yyyy/MM/dd",
            "dd/MM/yyyy"
        )
        for (pattern in localPatterns) {
            val clean = if (pattern.length <= 10) raw.take(10) else raw.take(pattern.replace("'", "").length)
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }.parse(clean)?.time
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return 0L
    }
}
