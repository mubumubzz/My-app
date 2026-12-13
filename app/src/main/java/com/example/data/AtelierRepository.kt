package com.example.data

import android.content.Context
import com.example.util.BackupSummary
import com.example.util.FullBackupManager
import com.example.util.HtmlReplicaExporter
import com.example.util.IntercomCallDto
import com.example.util.SketchAndImageUtils
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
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
    val intercomCalls: List<IntercomCallDto> = emptyList()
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

    suspend fun buildExportHtml(): String = HtmlReplicaExporter.buildExportHtml(context, dao, this)

    suspend fun exportFullBackupJson(): String =
        FullBackupManager.exportFullBackupJson(context, dao, this)

    fun inspectBackupJson(rawJson: String): Result<BackupSummary> =
        FullBackupManager.inspectBackupJson(rawJson)

    suspend fun restoreFullBackupJson(rawJson: String): Result<BackupSummary> =
        FullBackupManager.restoreFromBackupJson(
            context = context,
            db = AppDatabase.getInstance(context),
            dao = dao,
            repo = this,
            rawJson = rawJson
        )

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

    suspend fun addExpense(expense: ExpenseEntity, webhookUrl: String): Result<Unit> {
        dao.upsertExpense(expense)
        return cloudSync.pushPayloadDetailed(webhookUrl, buildExpensePayload(expense))
    }

    suspend fun deleteExpense(id: String, webhookUrl: String) {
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
                "id" to id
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
            "staff" to sale.staff,
            "paymentMode" to sale.paymentMode,
            "subtotal" to String.format(Locale.US, "%.2f", sale.subtotal),
            "vat" to String.format(Locale.US, "%.2f", sale.vat),
            "grossTotal" to String.format(Locale.US, "%.2f", sale.grossTotal),
            "status" to sale.status,
            "refundAmount" to String.format(Locale.US, "%.2f", sale.refundAmount),
            "refundReason" to (sale.refundReason ?: ""),
            "refundedDate" to (sale.refundedDateIso ?: ""),
            "items" to itemsArr,
            "itemsJson" to sale.itemsJson
        )
    }

    suspend fun recordRetailSale(
        sale: RetailSaleEntity,
        cartItems: List<RetailCartItem>,
        webhookUrl: String
    ): Result<Unit> {
        dao.upsertRetailSale(sale)
        val products = dao.getProductsOnce()
        for (item in cartItems) {
            val prod = products.firstOrNull { it.id == item.productId } ?: continue
            dao.upsertProduct(prod.copy(stock = (prod.stock - item.qty).coerceAtLeast(0)))
        }
        return cloudSync.pushPayloadDetailed(webhookUrl, buildPosSalePayload(sale, cartItems))
    }

    suspend fun refundRetailSale(
        sale: RetailSaleEntity,
        reason: String,
        refundedDateIso: String,
        webhookUrl: String
    ): RetailSaleEntity {
        val alreadyRefunded = sale.status == "Refunded"
        val updated = sale.copy(
            status = "Refunded",
            refundAmount = sale.grossTotal,
            refundReason = reason.trim().ifEmpty { "Customer Refund" },
            refundedDateIso = refundedDateIso
        )
        dao.upsertRetailSale(updated)
        if (!alreadyRefunded) {
            val cartItems = parseCartItems(sale.itemsJson)
            val products = dao.getProductsOnce()
            for (item in cartItems) {
                val prod = products.firstOrNull { it.id == item.productId } ?: continue
                dao.upsertProduct(prod.copy(stock = prod.stock + item.qty))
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
        return updated
    }

    suspend fun deleteRetailSale(sale: RetailSaleEntity, webhookUrl: String) {
        if (sale.status != "Refunded") {
            val cartItems = parseCartItems(sale.itemsJson)
            val products = dao.getProductsOnce()
            for (item in cartItems) {
                val prod = products.firstOrNull { it.id == item.productId } ?: continue
                dao.upsertProduct(prod.copy(stock = prod.stock + item.qty))
            }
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
                "receiptNo" to sale.receiptNo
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
        // Stay comfortably below Google Sheets 50k char cell limit while prioritizing bespoke drawings
        val perPieceBudget = (38000 / abayas.size.coerceAtLeast(1)).coerceIn(3200, 32000)
        val sketchBudget = (perPieceBudget * 0.38f).toInt().coerceIn(2800, 13000)
        val extraBudget = (perPieceBudget * 0.38f).toInt().coerceIn(2800, 13000)
        val photoBudget = (perPieceBudget * 0.24f).toInt().coerceIn(1800, 9000)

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
            val photoB64 = SketchAndImageUtils.encodeForCloudSync(
                path = ab.photoPath,
                maxDim = 170,
                jpegQuality = 56,
                maxBase64Chars = photoBudget
            )
            val mJson = JSONObject().apply {
                put("length", ab.m.length)
                put("chest", ab.m.chest)
                put("waist", ab.m.waist)
                put("hip", ab.m.hip)
                put("sleeve", ab.m.sleeve)
                put("armhole", ab.m.armhole)
                put("neckShoulder", ab.m.neckShoulder)
            }
            abayasArray.put(
                JSONObject().apply {
                    put("modelNumber", ab.modelNumber)
                    put("barcode", ab.barcode)
                    put("selectedModelLabel", ab.selectedModelLabel)
                    put("fabric", ab.fabric)
                    put("price", ab.price)
                    put("assignedTailor", ab.assignedTailor)
                    put("tailorPieceRate", ab.tailorPieceRate)
                    put("sheilaLength", ab.sheilaLength)
                    put("sheilaWidth", ab.sheilaWidth)
                    put("notes", ab.notes)
                    put("m", mJson)
                    if (sketchB64.isNotEmpty()) put("sketchB64", sketchB64)
                    if (extraB64.isNotEmpty()) put("extraB64", extraB64)
                    if (photoB64.isNotEmpty()) put("photoB64", photoB64)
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
            "netTotal" to String.format(Locale.US, "%.2f", order.netTotal),
            "vat" to String.format(Locale.US, "%.2f", order.vat),
            "grossTotal" to String.format(Locale.US, "%.2f", order.grossTotal),
            "advancePaid" to String.format(Locale.US, "%.2f", order.advancePaid),
            "balanceDue" to String.format(Locale.US, "%.2f", order.balanceDue),
            "status" to order.status,
            "deliveredDate" to (order.deliveredDateIso ?: ""),
            "deliveredPaymentMethod" to (order.deliveredPaymentMethod ?: ""),
            "refundAmount" to String.format(Locale.US, "%.2f", order.refundAmount),
            "refundReason" to (order.refundReason ?: ""),
            "refundedDate" to (order.refundedDateIso ?: ""),
            "models" to abayas.joinToString(", ") { it.modelNumber },
            "pieces" to abayas.size,
            "abayasData" to abayasArray.toString()
        )
    }

    suspend fun saveBespokeOrder(
        order: OrderEntity,
        abayas: List<BespokeAbayaItem>,
        nextTailorPointer: Int,
        webhookUrl: String
    ): Result<Unit> {
        val currentSettings = dao.getShopSettings() ?: ShopSettingsEntity()
        dao.upsertShopSettings(currentSettings.copy(tailorPointer = nextTailorPointer))
        dao.upsertOrder(order)
        return cloudSync.pushPayloadDetailed(webhookUrl, buildBespokeOrderPayload(order, abayas))
    }

    suspend fun updateOrderStatus(order: OrderEntity, newStatus: String, webhookUrl: String) {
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
        return updated
    }

    suspend fun refundBespokeOrder(
        order: OrderEntity,
        refundAmount: Double,
        reason: String,
        refundedDateIso: String,
        webhookUrl: String
    ): OrderEntity {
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
        return updated
    }

    suspend fun deleteBespokeOrder(order: OrderEntity, webhookUrl: String) {
        dao.deleteOrderByInvoiceNo(order.invoiceNo)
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
                "invoiceNo" to order.invoiceNo
            )
        )
        if (res.isSuccess) {
            dao.upsertDeletedBill(entry.copy(syncedToCloud = true))
        }
    }

    private fun statusRank(status: String): Int = when (status) {
        OrderStatus.IN_CUTTING -> 1
        OrderStatus.IN_STITCHING -> 2
        OrderStatus.READY_FOR_DISPATCH -> 3
        OrderStatus.DELIVERED -> 4
        OrderStatus.REFUNDED -> 5
        else -> 0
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
                BespokeAbayaItem(
                    modelNumber = ab.modelNumber,
                    barcode = ab.barcode,
                    selectedModelLabel = ab.selectedModelLabel,
                    fabric = ab.fabric,
                    price = ab.price,
                    assignedTailor = ab.assignedTailor,
                    tailorPieceRate = ab.tailorPieceRate,
                    sheilaLength = ab.sheilaLength,
                    sheilaWidth = ab.sheilaWidth,
                    notes = ab.notes,
                    m = UaeMeasurements(
                        length = ab.length,
                        chest = ab.chest,
                        waist = ab.waist,
                        hip = ab.hip,
                        sleeve = ab.sleeve,
                        armhole = ab.armhole,
                        neckShoulder = ab.neckShoulder
                    ),
                    photoPath = photoPath,
                    modelSketchPath = sketchPath,
                    extraChartPath = chartPath
                )
            }
        }
        val models = c.modelsSummary.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        if (models.isEmpty()) return emptyList()
        val eachPrice = if (c.netTotal > 0.0) c.netTotal / models.size else 0.0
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

            val nextSketch = if (!fileExistsNonEmpty(local.modelSketchPath) && cloudAb.sketchB64.isNotBlank()) {
                SketchAndImageUtils.saveCloudBase64Image(context, cloudAb.sketchB64, "cloud_${safeInv}_s_$idx.jpg", overwrite = true)
                    .also { if (it.isNotBlank()) changed = true }
            } else local.modelSketchPath

            val nextChart = if (!fileExistsNonEmpty(local.extraChartPath) && cloudAb.extraB64.isNotBlank()) {
                SketchAndImageUtils.saveCloudBase64Image(context, cloudAb.extraB64, "cloud_${safeInv}_c_$idx.jpg", overwrite = true)
                    .also { if (it.isNotBlank()) changed = true }
            } else local.extraChartPath

            local.copy(
                photoPath = nextPhoto,
                modelSketchPath = nextSketch,
                extraChartPath = nextChart
            )
        }
        return if (changed) updated else null
    }

    suspend fun syncCloudOrders(
        webhookUrl: String,
        pushLocalBackup: Boolean = true
    ): Result<CloudSyncOutcome> {
        val result = cloudSync.pullSnapshot(webhookUrl)
        return result.map { snapshot ->
            val deletedEntries = dao.getDeletedBillsOnce().associateBy { it.billId.uppercase() }.toMutableMap()

            // 1. Apply remote deletions locally
            for (delInv in snapshot.deletedOrderIds) {
                dao.deleteOrderByInvoiceNo(delInv)
                val existingDel = deletedEntries[delInv]
                if (existingDel == null || !existingDel.syncedToCloud) {
                    val entry = DeletedBillEntity(delInv, "BESPOKE", System.currentTimeMillis(), syncedToCloud = true)
                    dao.upsertDeletedBill(entry)
                    deletedEntries[delInv] = entry
                }
            }
            for (delSale in snapshot.deletedSaleIds) {
                dao.deleteRetailSaleByReceiptNo(delSale)
                val existingDel = deletedEntries[delSale]
                if (existingDel == null || !existingDel.syncedToCloud) {
                    val entry = DeletedBillEntity(delSale, "POS", System.currentTimeMillis(), syncedToCloud = true)
                    dao.upsertDeletedBill(entry)
                    deletedEntries[delSale] = entry
                }
            }
            for (delExp in snapshot.deletedExpenseIds) {
                dao.deleteExpenseById(delExp)
                val existingDel = deletedEntries[delExp]
                if (existingDel == null || !existingDel.syncedToCloud) {
                    val entry = DeletedBillEntity(delExp, "EXPENSE", System.currentTimeMillis(), syncedToCloud = true)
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
                    val payloadType = if (del.billType == "EXPENSE") "EXPENSE_DELETED" else "BILL_DELETED"
                    val res = cloudSync.pushPayloadDetailed(
                        webhookUrl,
                        mapOf(
                            "type" to payloadType,
                            "billType" to del.billType,
                            "billId" to del.billId
                        )
                    )
                    if (res.isSuccess) {
                        dao.upsertDeletedBill(del.copy(syncedToCloud = true))
                        pushedCount++
                    } else {
                        pushFailures++
                        lastPushError = res.exceptionOrNull()?.message
                    }
                }
            }

            // 3. Merge cloud bespoke orders into local DB
            val currentOrders = dao.getOrdersOnce()
            val existingOrders = currentOrders.associateBy { it.invoiceNo.uppercase() }.toMutableMap()
            val newActiveOrders = mutableListOf<OrderEntity>()
            var pulledNewCount = 0

            val cloudOrdersByKey = snapshot.orders.associateBy { it.invoiceNo.uppercase() }
            for (c in snapshot.orders) {
                val key = c.invoiceNo.uppercase()
                if (key in deletedEntries) {
                    existingOrders.remove(key)
                    dao.deleteOrderByInvoiceNo(c.invoiceNo)
                    continue
                }
                val ex = existingOrders[key]
                val createdMillis = parseIsoMillis(c.dateIso)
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
                        refundedDateIso = c.refundedDateIso
                    )
                    existingOrders[key] = newOrder
                    pulledNewCount++
                    if (newOrder.status == OrderStatus.IN_CUTTING || newOrder.status == OrderStatus.IN_STITCHING) {
                        newActiveOrders.add(newOrder)
                    }
                } else {
                    val useCloudStatus = statusRank(c.status) > statusRank(ex.status)
                    val mergedStatus = if (useCloudStatus) c.status else ex.status
                    val isDelivered = mergedStatus == OrderStatus.DELIVERED
                    val isRefunded = mergedStatus == OrderStatus.REFUNDED
                    val existingAbayas = parseAbayas(ex.abayasJson)
                    val hydratedAbayas = hydrateExistingAbayas(ex.invoiceNo, existingAbayas, c)
                    val mergedAbayasJson = if (hydratedAbayas != null) {
                        serializeAbayas(hydratedAbayas)
                    } else {
                        ex.abayasJson
                    }
                    existingOrders[key] = ex.copy(
                        status = mergedStatus,
                        advancePaid = if (isDelivered) ex.grossTotal else ex.advancePaid,
                        balanceDue = if (isDelivered || isRefunded) 0.0 else ex.balanceDue,
                        deliveredDateIso = ex.deliveredDateIso ?: c.deliveredDateIso,
                        deliveredPaymentMethod = ex.deliveredPaymentMethod ?: c.deliveredPaymentMethod,
                        refundAmount = if (ex.refundAmount > 0.0) ex.refundAmount else c.refundAmount,
                        refundReason = ex.refundReason ?: c.refundReason,
                        refundedDateIso = ex.refundedDateIso ?: c.refundedDateIso,
                        abayasJson = mergedAbayasJson
                    )
                }
            }
            if (existingOrders.isNotEmpty()) {
                dao.upsertAllOrders(existingOrders.values.toList())
            }

            // 4. Merge cloud POS sales into local DB
            val existingSales = dao.getRetailSalesOnce().associateBy { it.receiptNo.uppercase() }.toMutableMap()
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
                        createdAtMillis = parseIsoMillis(cs.dateIso),
                        staff = cs.staff,
                        paymentMode = cs.paymentMode,
                        itemsJson = serializeCartItems(cs.items),
                        subtotal = cs.subtotal,
                        vat = cs.vat,
                        grossTotal = cs.grossTotal,
                        status = cs.status,
                        refundAmount = cs.refundAmount,
                        refundReason = cs.refundReason,
                        refundedDateIso = cs.refundedDateIso
                    )
                    existingSales[key] = newSale
                    pulledNewCount++
                } else if (cs.status == "Refunded" && ex.status != "Refunded") {
                    existingSales[key] = ex.copy(
                        status = "Refunded",
                        refundAmount = if (cs.refundAmount > 0.0) cs.refundAmount else ex.grossTotal,
                        refundReason = cs.refundReason ?: ex.refundReason,
                        refundedDateIso = cs.refundedDateIso ?: ex.refundedDateIso
                    )
                }
            }
            if (existingSales.isNotEmpty()) {
                dao.upsertAllRetailSales(existingSales.values.toList())
            }

            // 5. Merge cloud Expenses into local DB
            val existingExpenses = dao.getExpensesOnce().associateBy { it.id.uppercase() }.toMutableMap()
            val cloudExpensesByKey = snapshot.expenses.associateBy { it.id.uppercase() }
            for (ce in snapshot.expenses) {
                val key = ce.id.uppercase()
                if (key in deletedEntries) {
                    existingExpenses.remove(key)
                    dao.deleteExpenseById(ce.id)
                    continue
                }
                if (existingExpenses[key] == null) {
                    existingExpenses[key] = ExpenseEntity(
                        id = ce.id,
                        title = ce.title,
                        category = ce.category,
                        amount = ce.amount,
                        vatAmount = ce.vatAmount,
                        paymentMode = ce.paymentMode,
                        notes = ce.notes,
                        staff = ce.staff,
                        dateIso = ce.dateIso.ifEmpty { "2026-01-01T00:00:00" },
                        createdAtMillis = parseIsoMillis(ce.dateIso)
                    )
                    pulledNewCount++
                }
            }
            if (existingExpenses.isNotEmpty()) {
                dao.upsertAllExpenses(existingExpenses.values.toList())
            }

            // 6. Auto-backup local orders (and drawings), POS sales, and expenses missing from Google Sheets
            if (pushLocalBackup) {
                for ((key, localOrder) in existingOrders) {
                    if (key in deletedEntries) continue
                    val cloudOrder = cloudOrdersByKey[key]
                    val localAbayas = parseAbayas(localOrder.abayasJson)
                    val localHasAnyImages = localAbayas.any {
                        fileExistsNonEmpty(it.photoPath) ||
                            fileExistsNonEmpty(it.modelSketchPath) ||
                            fileExistsNonEmpty(it.extraChartPath)
                    }
                    val cloudHasAnyImages = cloudOrder?.abayas?.any {
                        it.photoB64.isNotBlank() || it.sketchB64.isNotBlank() || it.extraB64.isNotBlank()
                    } == true

                    if (cloudOrder == null || (localHasAnyImages && !cloudHasAnyImages)) {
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
                            OrderStatus.REFUNDED -> cloudSync.pushPayloadDetailed(
                                webhookUrl,
                                mapOf(
                                    "type" to "ORDER_REFUNDED",
                                    "invoiceNo" to localOrder.invoiceNo,
                                    "status" to OrderStatus.REFUNDED,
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

            CloudSyncOutcome(
                totalOrders = existingOrders.size,
                newActiveOrders = newActiveOrders,
                pushedCount = pushedCount,
                pulledNewCount = pulledNewCount,
                pushFailures = pushFailures,
                lastPushError = lastPushError,
                intercomCalls = snapshot.intercomCalls
            )
        }
    }

    suspend fun pushIntercomCall(webhookUrl: String, call: IntercomCallDto): Result<Unit> {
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
        return cloudSync.pushPayloadDetailed(webhookUrl, payload)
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
