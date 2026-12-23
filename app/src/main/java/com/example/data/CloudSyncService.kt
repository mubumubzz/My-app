package com.example.data

import com.example.util.AppAccessLogStore
import com.example.util.CashDrawerStore
import com.example.util.CustomerCallLogStore
import com.example.util.IntercomCallDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class CloudProductDto(
    val id: String,
    val modelNumber: String,
    val barcode: String,
    val name: String,
    val fabric: String,
    val categoryId: String,
    val sellPrice: Double,
    val buyCost: Double,
    val vat: Double = 5.0,
    val stock: Int = 0,
    val active: Boolean = true,
    val imageB64: String = "",
    val sketchB64: String = "",
    val updatedAtMillis: Long = 0L
)

data class CloudCategoryDto(
    val id: String,
    val name: String,
    val colorHex: Long = 0xFF0F766EL,
    val updatedAtMillis: Long = 0L
)

data class CloudStaffDto(
    val id: String,
    val name: String,
    val role: String,
    val roleLabel: String,
    val pin: String,
    val avatar: String,
    val updatedAtMillis: Long = 0L
)

data class CloudTailorDto(
    val id: String,
    val name: String,
    val rate: Double = 45.0,
    val updatedAtMillis: Long = 0L
)

data class CloudShopSettingsDto(
    val name: String = "",
    val nameAr: String = "",
    val trn: String = "",
    val phone: String = "",
    val address: String = "",
    val nextOrderNumber: Int = 1,
    val website: String = "",
    val socialMedia: String = "",
    val updatedAtMillis: Long = 0L
)

data class CloudPullSnapshot(
    val orders: List<CloudOrderDto>,
    val retailSales: List<CloudRetailSaleDto>,
    val expenses: List<CloudExpenseDto>,
    val deletedOrderIds: Set<String>,
    val deletedSaleIds: Set<String>,
    val deletedExpenseIds: Set<String>,
    val deletedOrderTimestamps: Map<String, Long> = emptyMap(),
    val intercomCalls: List<IntercomCallDto> = emptyList(),
    val callLogs: List<CustomerCallRecord> = emptyList(),
    val appAccessLogs: List<AppAccessRecord> = emptyList(),
    val cashSessions: List<CashSessionRecord> = emptyList(),
    val products: List<CloudProductDto> = emptyList(),
    val categories: List<CloudCategoryDto> = emptyList(),
    val staff: List<CloudStaffDto> = emptyList(),
    val tailors: List<CloudTailorDto> = emptyList(),
    val deletedProductIds: Map<String, Long> = emptyMap(),
    val deletedCategoryIds: Map<String, Long> = emptyMap(),
    val deletedStaffIds: Map<String, Long> = emptyMap(),
    val deletedTailorIds: Map<String, Long> = emptyMap(),
    val clothOptions: Map<String, List<String>> = emptyMap(),
    val shopSettings: CloudShopSettingsDto? = null
)

data class CloudRetailSaleDto(
    val receiptNo: String,
    val dateIso: String,
    val createdAtMillis: Long = 0L,
    val staff: String,
    val paymentMode: String,
    val subtotal: Double,
    val vat: Double,
    val grossTotal: Double,
    val status: String,
    val refundAmount: Double,
    val refundReason: String?,
    val refundedDateIso: String?,
    val discountType: String = "",
    val discountValue: Double = 0.0,
    val discountAmount: Double = 0.0,
    val customerName: String = "",
    val customerPhone: String = "",
    val cashAmount: Double = 0.0,
    val cardAmount: Double = 0.0,
    val transferAmount: Double = 0.0,
    val cashTendered: Double = 0.0,
    val changeDue: Double = 0.0,
    val items: List<RetailCartItem>
)

data class CloudExpenseDto(
    val id: String,
    val title: String,
    val category: String,
    val amount: Double,
    val vatAmount: Double,
    val paymentMode: String,
    val notes: String,
    val staff: String,
    val dateIso: String
)

data class CloudAbayaDto(
    val modelNumber: String,
    val barcode: String,
    val selectedModelLabel: String,
    val fabric: String,
    val bottomFabric: String = "",
    val sheilaFabric: String = "",
    val price: Double,
    val assignedTailor: String,
    val tailorPieceRate: Double,
    val sheilaLength: String,
    val sheilaWidth: String,
    val sheilaCustom: String = "",
    val notes: String,
    val drawingNotes: String = "",
    val workTags: List<String> = emptyList(),
    val shawlSadaWork: Boolean = false,
    val shawlWorkSide: Boolean = false,
    val length: String,
    val chest: String,
    val waist: String,
    val hip: String,
    val sleeve: String,
    val armhole: String,
    val sleeveEnd: String = "10",
    val tapClose: String = "",
    val neckShoulder: String,
    val customBox: String = "",
    val customBoxLabel: String = "",
    val pantLength: String = "",
    val pantWaist: String = "",
    val pantHip: String = "",
    val pantBottom: String = "",
    val extraMeasurements: List<CustomMeasurementEntry> = emptyList(),
    val photoB64: String,
    val workPhotoB64: String = "",
    val additionalPhotosB64: List<String> = emptyList(),
    val sketchB64: String,
    val extraB64: String,
    val shawlSketchB64: String = ""
)

data class CloudOrderDto(
    val invoiceNo: String,
    val customerName: String,
    val mobile: String,
    val staff: String,
    val deliveryDate: String,
    val netTotal: Double,
    val vat: Double,
    val grossTotal: Double,
    val advancePaid: Double,
    val balanceDue: Double,
    val status: String,
    val dateIso: String,
    val deliveredDateIso: String?,
    val deliveredPaymentMethod: String?,
    val advancePaymentMode: String = "Cash",
    val refundAmount: Double = 0.0,
    val refundReason: String? = null,
    val refundedDateIso: String? = null,
    val modelsSummary: String = "",
    val createdAtMillis: Long = 0L,
    val discountType: String = "",
    val discountValue: Double = 0.0,
    val discountAmount: Double = 0.0,
    val abayas: List<CloudAbayaDto> = emptyList()
)

class CloudSyncService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(18, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    suspend fun pushPayloadDetailed(webhookUrl: String, payload: Map<String, Any?>): Result<Unit> =
        withContext(Dispatchers.IO) {
            val cleanUrl = webhookUrl.trim()
            if (cleanUrl.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Webhook URL is empty"))
            }
            if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
                return@withContext Result.failure(IllegalArgumentException("Invalid Webhook URL"))
            }
            runCatching {
                val json = JSONObject(payload).toString()
                val body = json.toRequestBody("application/json; charset=utf-8".toMediaType())
                val request = Request.Builder()
                    .url(cleanUrl)
                    .post(body)
                    .build()
                client.newCall(request).execute().use { resp ->
                    val respText = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful && resp.code !in 200..399) {
                        throw IllegalStateException("HTTP ${resp.code}")
                    }
                    if (respText.contains("accounts.google.com", ignoreCase = true) ||
                        respText.contains("ServiceLogin", ignoreCase = true)
                    ) {
                        throw IllegalStateException("Apps Script must allow 'Anyone' access")
                    }
                    Unit
                }
            }
        }

    suspend fun pushPayload(webhookUrl: String, payload: Map<String, Any?>): Boolean {
        return pushPayloadDetailed(webhookUrl, payload).isSuccess
    }

    suspend fun pullSnapshot(webhookUrl: String): Result<CloudPullSnapshot> =
        withContext(Dispatchers.IO) {
            val cleanUrl = webhookUrl.trim()
            if (cleanUrl.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Google Sheets Webhook URL is empty"))
            }
            if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
                return@withContext Result.failure(IllegalArgumentException("Invalid Google Sheets Webhook URL"))
            }
            runCatching {
                val request = Request.Builder()
                    .url(cleanUrl)
                    .get()
                    .build()
                client.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("HTTP ${resp.code}")
                    }
                    val raw = resp.body?.string().orEmpty().trim()
                    if (raw.contains("accounts.google.com", ignoreCase = true) ||
                        raw.contains("ServiceLogin", ignoreCase = true)
                    ) {
                        throw IllegalStateException("Google Sheet Script access must be set to 'Anyone'")
                    }
                    if (raw.isEmpty()) {
                        return@use CloudPullSnapshot(
                            orders = emptyList(),
                            retailSales = emptyList(),
                            expenses = emptyList(),
                            deletedOrderIds = emptySet(),
                            deletedSaleIds = emptySet(),
                            deletedExpenseIds = emptySet()
                        )
                    }
                    val rootObj: JSONObject? = if (raw.startsWith("{")) JSONObject(raw) else null
                    val array: JSONArray = when {
                        raw.startsWith("[") -> JSONArray(raw)
                        rootObj != null -> {
                            rootObj.optJSONArray("events")
                                ?: rootObj.optJSONArray("rows")
                                ?: rootObj.optJSONArray("orders")
                                ?: rootObj.optJSONArray("data")
                                ?: JSONArray()
                        }
                        else -> throw IllegalStateException("Webhook did not return JSON")
                    }

                    val byInvoice = linkedMapOf<String, CloudOrderDto>()
                    val byReceipt = linkedMapOf<String, CloudRetailSaleDto>()
                    val byExpense = linkedMapOf<String, CloudExpenseDto>()
                    val byIntercom = linkedMapOf<String, IntercomCallDto>()
                    val byCallLogs = linkedMapOf<String, CustomerCallRecord>()
                    val byAppAccess = linkedMapOf<String, AppAccessRecord>()
                    val byCashSessions = linkedMapOf<String, CashSessionRecord>()
                    val byProduct = linkedMapOf<String, CloudProductDto>()
                    val byCategory = linkedMapOf<String, CloudCategoryDto>()
                    val byStaff = linkedMapOf<String, CloudStaffDto>()
                    val byTailor = linkedMapOf<String, CloudTailorDto>()
                    val deletedOrderIds = linkedSetOf<String>()
                    val deletedSaleIds = linkedSetOf<String>()
                    val deletedExpenseIds = linkedSetOf<String>()
                    val deletedOrderTimestamps = mutableMapOf<String, Long>()
                    val deletedProductIds = mutableMapOf<String, Long>()
                    val deletedCategoryIds = mutableMapOf<String, Long>()
                    val deletedStaffIds = mutableMapOf<String, Long>()
                    val deletedTailorIds = mutableMapOf<String, Long>()
                    val clothOptionsMerged = linkedMapOf<String, LinkedHashSet<String>>()
                    var latestShopSettings: CloudShopSettingsDto? = null

                    // Fold oldest -> newest so status updates, refunds, and deletions merge accurately
                    for (i in array.length() - 1 downTo 0) {
                        val obj = array.optJSONObject(i) ?: continue
                        val rowType = obj.optString("type").trim().uppercase()
                        if (rowType == "PING") continue

                        if (rowType == "PRODUCT_DELETED") {
                            val pid = obj.optString("id").trim().ifEmpty { continue }
                            val key = pid.uppercase()
                            val ts = obj.optLong("deletedAtMillis", 0L).let { if (it > 0L) it else parseIsoMillisSafe(obj.optString("date")) }
                            val prevUpsertTs = byProduct[key]?.updatedAtMillis ?: 0L
                            if (ts >= prevUpsertTs || prevUpsertTs == 0L) {
                                byProduct.remove(key)
                                deletedProductIds[key] = maxOf(deletedProductIds[key] ?: 0L, ts.takeIf { it > 0L } ?: 1L)
                            }
                            continue
                        }

                        if (rowType == "PRODUCT_UPSERT") {
                            val pid = obj.optString("id").trim().ifEmpty { continue }
                            val key = pid.uppercase()
                            val ts = obj.optLong("updatedAtMillis", 0L).let { if (it > 0L) it else parseIsoMillisSafe(obj.optString("date")) }
                            val prevDelTs = deletedProductIds[key] ?: 0L
                            if (prevDelTs > 0L && ts > 0L && ts < prevDelTs) continue
                            if (ts >= prevDelTs) deletedProductIds.remove(key)
                            val prev = byProduct[key]
                            if (prev != null && prev.updatedAtMillis > ts && ts > 0L) continue
                            byProduct[key] = CloudProductDto(
                                id = pid,
                                modelNumber = obj.optString("modelNumber", prev?.modelNumber ?: "").trim(),
                                barcode = obj.optString("barcode", prev?.barcode ?: "").trim(),
                                name = obj.optString("name", prev?.name ?: "Item").trim(),
                                fabric = obj.optString("fabric", prev?.fabric ?: "").trim(),
                                categoryId = obj.optString("categoryId", prev?.categoryId ?: "cat_abayas").ifEmpty { "cat_abayas" },
                                sellPrice = optDoubleSafe(obj, "sellPrice", prev?.sellPrice ?: 0.0),
                                buyCost = optDoubleSafe(obj, "buyCost", prev?.buyCost ?: 0.0),
                                vat = optDoubleSafe(obj, "vat", prev?.vat ?: 5.0),
                                stock = obj.optInt("stock", prev?.stock ?: 0),
                                active = if (obj.has("active")) obj.optBoolean("active", true) else (prev?.active ?: true),
                                imageB64 = obj.optString("imageB64", "").ifEmpty { prev?.imageB64.orEmpty() },
                                sketchB64 = obj.optString("sketchB64", "").ifEmpty { prev?.sketchB64.orEmpty() },
                                updatedAtMillis = ts
                            )
                            continue
                        }

                        if (rowType == "CATEGORY_DELETED") {
                            val cid = obj.optString("id").trim().ifEmpty { continue }
                            val key = cid.uppercase()
                            val ts = obj.optLong("deletedAtMillis", 0L).let { if (it > 0L) it else parseIsoMillisSafe(obj.optString("date")) }
                            val prevTs = byCategory[key]?.updatedAtMillis ?: 0L
                            if (ts >= prevTs || prevTs == 0L) {
                                byCategory.remove(key)
                                deletedCategoryIds[key] = maxOf(deletedCategoryIds[key] ?: 0L, ts.takeIf { it > 0L } ?: 1L)
                            }
                            continue
                        }

                        if (rowType == "CATEGORY_UPSERT") {
                            val cid = obj.optString("id").trim().ifEmpty { continue }
                            val key = cid.uppercase()
                            val ts = obj.optLong("updatedAtMillis", 0L).let { if (it > 0L) it else parseIsoMillisSafe(obj.optString("date")) }
                            val prevDelTs = deletedCategoryIds[key] ?: 0L
                            if (prevDelTs > 0L && ts > 0L && ts < prevDelTs) continue
                            if (ts >= prevDelTs) deletedCategoryIds.remove(key)
                            val prev = byCategory[key]
                            if (prev != null && prev.updatedAtMillis > ts && ts > 0L) continue
                            byCategory[key] = CloudCategoryDto(
                                id = cid,
                                name = obj.optString("name", prev?.name ?: "Category").trim(),
                                colorHex = obj.optLong("colorHex", prev?.colorHex ?: 0xFF0F766EL),
                                updatedAtMillis = ts
                            )
                            continue
                        }

                        if (rowType == "STAFF_DELETED") {
                            val sid = obj.optString("id").trim().ifEmpty { continue }
                            if (sid == "st1") continue
                            val key = sid.uppercase()
                            val ts = obj.optLong("deletedAtMillis", 0L).let { if (it > 0L) it else parseIsoMillisSafe(obj.optString("date")) }
                            val prevTs = byStaff[key]?.updatedAtMillis ?: 0L
                            if (ts >= prevTs || prevTs == 0L) {
                                byStaff.remove(key)
                                deletedStaffIds[key] = maxOf(deletedStaffIds[key] ?: 0L, ts.takeIf { it > 0L } ?: 1L)
                            }
                            continue
                        }

                        if (rowType == "STAFF_UPSERT") {
                            val sid = obj.optString("id").trim().ifEmpty { continue }
                            val key = sid.uppercase()
                            val ts = obj.optLong("updatedAtMillis", 0L).let { if (it > 0L) it else parseIsoMillisSafe(obj.optString("date")) }
                            val prevDelTs = deletedStaffIds[key] ?: 0L
                            if (prevDelTs > 0L && ts > 0L && ts < prevDelTs) continue
                            if (ts >= prevDelTs) deletedStaffIds.remove(key)
                            val prev = byStaff[key]
                            if (prev != null && prev.updatedAtMillis > ts && ts > 0L) continue
                            val sName = obj.optString("name", prev?.name ?: "Staff").trim()
                            byStaff[key] = CloudStaffDto(
                                id = sid,
                                name = sName,
                                role = obj.optString("role", prev?.role ?: "front_desk").trim(),
                                roleLabel = obj.optString("roleLabel", prev?.roleLabel ?: "Front Desk / Sales").trim(),
                                pin = obj.optString("pin", prev?.pin ?: "0000").filter { it.isDigit() }.take(4),
                                avatar = obj.optString("avatar", prev?.avatar ?: sName.take(1).uppercase()).ifEmpty { sName.take(1).uppercase() },
                                updatedAtMillis = ts
                            )
                            continue
                        }

                        if (rowType == "TAILOR_DELETED") {
                            val tid = obj.optString("id").trim().ifEmpty { continue }
                            val key = tid.uppercase()
                            val ts = obj.optLong("deletedAtMillis", 0L).let { if (it > 0L) it else parseIsoMillisSafe(obj.optString("date")) }
                            val prevTs = byTailor[key]?.updatedAtMillis ?: 0L
                            if (ts >= prevTs || prevTs == 0L) {
                                byTailor.remove(key)
                                deletedTailorIds[key] = maxOf(deletedTailorIds[key] ?: 0L, ts.takeIf { it > 0L } ?: 1L)
                            }
                            continue
                        }

                        if (rowType == "TAILOR_UPSERT") {
                            val tid = obj.optString("id").trim().ifEmpty { continue }
                            val key = tid.uppercase()
                            val ts = obj.optLong("updatedAtMillis", 0L).let { if (it > 0L) it else parseIsoMillisSafe(obj.optString("date")) }
                            val prevDelTs = deletedTailorIds[key] ?: 0L
                            if (prevDelTs > 0L && ts > 0L && ts < prevDelTs) continue
                            if (ts >= prevDelTs) deletedTailorIds.remove(key)
                            val prev = byTailor[key]
                            if (prev != null && prev.updatedAtMillis > ts && ts > 0L) continue
                            byTailor[key] = CloudTailorDto(
                                id = tid,
                                name = obj.optString("name", prev?.name ?: "Tailor").trim(),
                                rate = optDoubleSafe(obj, "rate", prev?.rate ?: 45.0),
                                updatedAtMillis = ts
                            )
                            continue
                        }

                        if (rowType == "CLOTH_OPTIONS_SYNC") {
                            listOf("garment", "bottom", "shawl").forEach { slotKey ->
                                val arr = obj.optJSONArray(slotKey) ?: run {
                                    val str = obj.optString(slotKey).trim()
                                    if (str.startsWith("[")) runCatching { JSONArray(str) }.getOrNull() else null
                                } ?: return@forEach
                                val set = clothOptionsMerged.getOrPut(slotKey) { linkedSetOf() }
                                for (k in 0 until arr.length()) {
                                    val v = arr.optString(k).trim()
                                    if (v.isNotEmpty()) set.add(v)
                                }
                            }
                            continue
                        }

                        if (rowType == "SHOP_SETTINGS_SYNC") {
                            val ts = obj.optLong("updatedAtMillis", 0L).let { if (it > 0L) it else parseIsoMillisSafe(obj.optString("date")) }
                            if (latestShopSettings == null || ts >= latestShopSettings!!.updatedAtMillis) {
                                latestShopSettings = CloudShopSettingsDto(
                                    name = obj.optString("name", "").trim(),
                                    nameAr = obj.optString("nameAr", "").trim(),
                                    trn = obj.optString("trn", "").trim(),
                                    phone = obj.optString("phone", "").trim(),
                                    address = obj.optString("address", "").trim(),
                                    nextOrderNumber = obj.optInt("nextOrderNumber", 1).coerceAtLeast(1),
                                    website = obj.optString("website", "").trim(),
                                    socialMedia = obj.optString("socialMedia", "").trim(),
                                    updatedAtMillis = ts
                                )
                            }
                            continue
                        }

                        if (rowType == "CASH_SESSION") {
                            val sessId = obj.optString("id").trim().ifEmpty { continue }
                            val opened = obj.optLong("openedAtMillis", 0L).let {
                                if (it > 0L) it else System.currentTimeMillis()
                            }
                            val closed = obj.optLong("closedAtMillis", 0L)
                            val closingCashVal = if (obj.has("closingCash") && !obj.isNull("closingCash")) {
                                val str = obj.opt("closingCash")?.toString()?.trim().orEmpty()
                                if (str.isEmpty() || str.equals("null", ignoreCase = true)) null
                                else optDoubleSafe(obj, "closingCash", 0.0)
                            } else null
                            val sessStatus = obj.optString("status")
                                .ifEmpty { if (closingCashVal != null) "CLOSED" else "OPEN" }
                            byCashSessions[sessId] = CashSessionRecord(
                                id = sessId,
                                dateIso = obj.optString("dateIso").ifEmpty { CashDrawerStore.todayDateIso(opened) },
                                staffName = obj.optString("staffName", "Staff").ifEmpty { "Staff" },
                                deviceName = obj.optString("deviceName", "Device").ifEmpty { "Device" },
                                openedAtMillis = opened,
                                closedAtMillis = closed,
                                openingCash = optDoubleSafe(obj, "openingCash", 0.0),
                                closingCash = closingCashVal,
                                expectedCash = optDoubleSafe(obj, "expectedCash", 0.0),
                                difference = optDoubleSafe(obj, "difference", 0.0),
                                notes = obj.optString("notes", ""),
                                status = sessStatus
                            )
                            continue
                        }

                        if (rowType == "CUSTOMER_CALL_LOG") {
                            val mobile = obj.optString("mobile").trim()
                            if (mobile.isEmpty()) continue
                            val ts = obj.optLong("calledAtMillis", 0L).let {
                                if (it > 0L) it else System.currentTimeMillis()
                            }
                            val callId = obj.optString("id").trim().ifEmpty { "call_${ts}_$i" }
                            byCallLogs[callId] = CustomerCallRecord(
                                id = callId,
                                customerName = obj.optString("customerName", "Customer").ifEmpty { "Customer" },
                                mobile = mobile,
                                normalizedDigits = obj.optString("normalizedDigits")
                                    .ifEmpty { CustomerCallLogStore.normalizeDigits(mobile) },
                                invoiceNo = obj.optString("invoiceNo", ""),
                                calledBy = obj.optString("calledBy", ""),
                                calledAtMillis = ts,
                                dateTimeDisplay = obj.optString("dateTimeDisplay")
                                    .ifEmpty { CustomerCallLogStore.formatDateTime(ts) }
                            )
                            continue
                        }

                        if (rowType == "APP_OPENED") {
                            val ts = obj.optLong("openedAtMillis", 0L).let {
                                if (it > 0L) it else System.currentTimeMillis()
                            }
                            val openId = obj.optString("id").trim().ifEmpty { "open_${ts}_$i" }
                            byAppAccess[openId] = AppAccessRecord(
                                id = openId,
                                staffName = obj.optString("staffName", "Staff").ifEmpty { "Staff" },
                                roleLabel = obj.optString("roleLabel", ""),
                                deviceName = obj.optString("deviceName", "Device").ifEmpty { "Device" },
                                openedAtMillis = ts,
                                dateTimeDisplay = obj.optString("dateTimeDisplay")
                                    .ifEmpty { AppAccessLogStore.formatDateTime(ts) }
                            )
                            continue
                        }

                        if (rowType == "INTERCOM_CALL" || rowType == "INTERCOM_REPLY") {
                            val callId = obj.optString("id").trim()
                            if (callId.isEmpty()) continue
                            val millis = obj.optLong("createdAtMillis", 0L).let {
                                if (it > 0L) it else System.currentTimeMillis()
                            }
                            byIntercom[callId] = IntercomCallDto(
                                id = callId,
                                senderName = obj.optString("senderName", "Staff").ifEmpty { "Staff" },
                                senderRole = obj.optString("senderRole", "front_desk").ifEmpty { "front_desk" },
                                targetRole = obj.optString("targetRole", "cutting_master").ifEmpty { "cutting_master" },
                                targetName = obj.optString("targetName", "Cutting Master").ifEmpty { "Cutting Master" },
                                message = obj.optString("message", "Calling").ifEmpty { "Calling" },
                                orderRef = obj.optString("orderRef", ""),
                                audioB64 = obj.optString("audioB64", ""),
                                createdAtMillis = millis,
                                dateIso = obj.optString("date").ifEmpty { obj.optString("createdAt") },
                                isReply = rowType == "INTERCOM_REPLY" || obj.optBoolean("isReply", false)
                            )
                            continue
                        }

                        if (rowType == "BILL_DELETED" || rowType == "EXPENSE_DELETED") {
                            val billType = obj.optString("billType")
                                .ifEmpty { if (rowType == "EXPENSE_DELETED") "EXPENSE" else "" }
                                .trim().uppercase()
                            val rawId = obj.optString("billId")
                                .ifEmpty { obj.optString("invoiceNo") }
                                .ifEmpty { obj.optString("receiptNo") }
                                .ifEmpty { obj.optString("id") }
                                .removePrefix("#")
                                .trim()
                            if (rawId.isEmpty()) continue
                            val key = rawId.uppercase()
                            val delTs = obj.optLong("deletedAtMillis", 0L).let { explicitTs ->
                                if (explicitTs > 0L) explicitTs
                                else parseIsoMillisSafe(obj.optString("deletedAt").ifEmpty { obj.optString("date") })
                            }
                            when (billType) {
                                "POS" -> {
                                    byReceipt.remove(key)
                                    deletedSaleIds.add(key)
                                }
                                "EXPENSE" -> {
                                    byExpense.remove(key)
                                    deletedExpenseIds.add(key)
                                }
                                "BESPOKE" -> {
                                    byInvoice.remove(key)
                                    deletedOrderIds.add(key)
                                    if (delTs > (deletedOrderTimestamps[key] ?: 0L)) {
                                        deletedOrderTimestamps[key] = delTs
                                    }
                                }
                                else -> {
                                    when {
                                        key.startsWith("POS-") -> {
                                            byReceipt.remove(key)
                                            deletedSaleIds.add(key)
                                        }
                                        key.startsWith("EXP_") -> {
                                            byExpense.remove(key)
                                            deletedExpenseIds.add(key)
                                        }
                                        else -> {
                                            byInvoice.remove(key)
                                            deletedOrderIds.add(key)
                                            if (delTs > (deletedOrderTimestamps[key] ?: 0L)) {
                                                deletedOrderTimestamps[key] = delTs
                                            }
                                        }
                                    }
                                }
                            }
                            continue
                        }

                        if (rowType == "EXPENSE") {
                            val expId = obj.optString("id").trim()
                            if (expId.isEmpty()) continue
                            val key = expId.uppercase()
                            deletedExpenseIds.remove(key)
                            byExpense[key] = CloudExpenseDto(
                                id = expId,
                                title = obj.optString("title", "Expense").ifEmpty { "Expense" },
                                category = obj.optString("category", "General").ifEmpty { "General" },
                                amount = optDoubleSafe(obj, "amount", 0.0),
                                vatAmount = optDoubleSafe(obj, "vatAmount", 0.0),
                                paymentMode = obj.optString("paymentMode", "Cash").ifEmpty { "Cash" },
                                notes = obj.optString("notes", ""),
                                staff = obj.optString("staff", "Admin").ifEmpty { "Admin" },
                                dateIso = obj.optString("date").ifEmpty { obj.optString("createdAt") }
                            )
                            continue
                        }

                        if (rowType == "POS_REFUNDED") {
                            val rec = obj.optString("receiptNo")
                                .ifEmpty { obj.optString("billId") }
                                .ifEmpty { obj.optString("id") }
                                .trim()
                            if (rec.isEmpty()) continue
                            val key = rec.uppercase()
                            val existingSale = byReceipt[key] ?: continue
                            byReceipt[key] = existingSale.copy(
                                status = "Refunded",
                                refundAmount = optDoubleSafe(obj, "refundAmount", existingSale.grossTotal),
                                refundReason = obj.optString("refundReason").ifEmpty { existingSale.refundReason },
                                refundedDateIso = obj.optString("refundedDate").ifEmpty { existingSale.refundedDateIso }
                            )
                            continue
                        }

                        if (rowType == "POS_SALE" || (rowType.isEmpty() && obj.optString("receiptNo").isNotBlank())) {
                            val rec = obj.optString("receiptNo").ifEmpty { obj.optString("id") }.trim()
                            if (rec.isEmpty()) continue
                            val key = rec.uppercase()
                            deletedSaleIds.remove(key)
                            val existingSale = byReceipt[key]
                            val parsedItems = parseCartItemsFromObj(obj).ifEmpty { existingSale?.items.orEmpty() }
                            val sub = optDoubleSafe(obj, "subtotal", existingSale?.subtotal ?: 0.0)
                            val vat = optDoubleSafe(obj, "vat", existingSale?.vat ?: (sub * 0.05))
                            val gross = optDoubleSafe(obj, "grossTotal", existingSale?.grossTotal ?: (sub + vat))
                            val saleStatus = obj.optString("status", existingSale?.status ?: "Paid").ifEmpty { "Paid" }
                            val parsedSaleMillis = obj.optLong("createdAtMillis", 0L).let {
                                if (it > 0L) it else (obj.optString("createdAtMillis").toDoubleOrNull()?.toLong() ?: 0L)
                            }.takeIf { it > 0L } ?: (existingSale?.createdAtMillis ?: 0L)
                            byReceipt[key] = CloudRetailSaleDto(
                                receiptNo = rec,
                                dateIso = obj.optString("date")
                                    .ifEmpty { obj.optString("createdAt") }
                                    .ifEmpty { existingSale?.dateIso.orEmpty() },
                                createdAtMillis = parsedSaleMillis,
                                staff = obj.optString("staff").ifEmpty { existingSale?.staff ?: "Staff" },
                                paymentMode = obj.optString("paymentMode").ifEmpty { existingSale?.paymentMode ?: "Cash" },
                                subtotal = sub,
                                vat = vat,
                                grossTotal = gross,
                                status = saleStatus,
                                refundAmount = optDoubleSafe(obj, "refundAmount", existingSale?.refundAmount ?: 0.0),
                                refundReason = obj.optString("refundReason").ifEmpty { existingSale?.refundReason },
                                refundedDateIso = obj.optString("refundedDate").ifEmpty { existingSale?.refundedDateIso },
                                discountType = obj.optString("discountType").ifEmpty { existingSale?.discountType.orEmpty() },
                                discountValue = optDoubleSafe(obj, "discountValue", existingSale?.discountValue ?: 0.0),
                                discountAmount = optDoubleSafe(obj, "discountAmount", existingSale?.discountAmount ?: 0.0),
                                customerName = obj.optString("customerName").ifEmpty { existingSale?.customerName.orEmpty() },
                                customerPhone = obj.optString("customerPhone").ifEmpty { existingSale?.customerPhone.orEmpty() },
                                cashAmount = optDoubleSafe(obj, "cashAmount", existingSale?.cashAmount ?: 0.0),
                                cardAmount = optDoubleSafe(obj, "cardAmount", existingSale?.cardAmount ?: 0.0),
                                transferAmount = optDoubleSafe(obj, "transferAmount", existingSale?.transferAmount ?: 0.0),
                                cashTendered = optDoubleSafe(obj, "cashTendered", existingSale?.cashTendered ?: 0.0),
                                changeDue = optDoubleSafe(obj, "changeDue", existingSale?.changeDue ?: 0.0),
                                items = parsedItems
                            )
                            continue
                        }

                        val inv = obj.optString("invoiceNo")
                            .ifEmpty { obj.optString("invoice") }
                            .ifEmpty { obj.optString("id") }
                            .removePrefix("#")
                            .trim()
                        if (inv.isEmpty()) continue
                        val key = inv.uppercase()

                        if (rowType == "STATUS_UPDATE") {
                            val existing = byInvoice[key] ?: continue
                            val nextStatus = normalizeCloudOrderStatus(
                                obj.optString("status", existing.status).ifEmpty { existing.status }
                            )
                            byInvoice[key] = existing.copy(
                                status = nextStatus,
                                balanceDue = if (nextStatus == OrderStatus.DELIVERED || OrderStatus.isClosedOut(nextStatus)) 0.0 else existing.balanceDue
                            )
                            continue
                        }

                        if (rowType == "DELIVERY_SETTLED") {
                            val existing = byInvoice[key] ?: continue
                            byInvoice[key] = existing.copy(
                                status = OrderStatus.DELIVERED,
                                balanceDue = 0.0,
                                advancePaid = existing.grossTotal,
                                deliveredDateIso = obj.optString("deliveredDate").ifEmpty { existing.deliveredDateIso },
                                deliveredPaymentMethod = obj.optString("paymentMode")
                                    .ifEmpty { obj.optString("deliveredPaymentMethod") }
                                    .ifEmpty { existing.deliveredPaymentMethod }
                            )
                            continue
                        }

                        if (rowType == "ORDER_REFUNDED") {
                            val existing = byInvoice[key] ?: continue
                            val rawStatus = obj.optString("status")
                            val rawReason = obj.optString("refundReason")
                            val resolvedStatus = if (
                                rawStatus.equals(OrderStatus.CANCELLED, ignoreCase = true) ||
                                rawReason.startsWith("CANCELLED", ignoreCase = true)
                            ) {
                                OrderStatus.CANCELLED
                            } else {
                                OrderStatus.REFUNDED
                            }
                            byInvoice[key] = existing.copy(
                                status = resolvedStatus,
                                balanceDue = 0.0,
                                refundAmount = optDoubleSafe(obj, "refundAmount", existing.advancePaid),
                                refundReason = rawReason.ifEmpty { existing.refundReason },
                                refundedDateIso = obj.optString("refundedDate").ifEmpty { existing.refundedDateIso }
                            )
                            continue
                        }

                        if (rowType.isNotEmpty() && rowType != "BESPOKE_ORDER") {
                            continue
                        }

                        val parsedCreatedMillis = obj.optLong("createdAtMillis", 0L).let {
                            if (it > 0L) it else parseIsoMillisSafe(obj.optString("date").ifEmpty { obj.optString("createdAt") })
                        }
                        val prevDeletedTs = deletedOrderTimestamps[key] ?: 0L
                        if (key in deletedOrderIds && prevDeletedTs > 0L && parsedCreatedMillis > 0L && parsedCreatedMillis < prevDeletedTs) {
                            continue
                        }
                        deletedOrderIds.remove(key)
                        deletedOrderTimestamps.remove(key)
                        val existing = byInvoice[key]
                        val gross = optDoubleSafe(
                            obj,
                            "grossTotal",
                            optDoubleSafe(obj, "totalAmount", existing?.grossTotal ?: 0.0)
                        )
                        val net = optDoubleSafe(obj, "netTotal", existing?.netTotal ?: (gross / 1.05))
                        val vat = optDoubleSafe(obj, "vat", existing?.vat ?: (gross - net))
                        val adv = optDoubleSafe(obj, "advancePaid", existing?.advancePaid ?: 0.0)
                        val status = normalizeCloudOrderStatus(
                            obj.optString("status", existing?.status ?: OrderStatus.IN_CUTTING)
                                .ifEmpty { existing?.status ?: OrderStatus.IN_CUTTING }
                        )
                        val bal = if (status == OrderStatus.DELIVERED || OrderStatus.isClosedOut(status)) 0.0
                        else if (obj.has("balanceDue")) optDoubleSafe(obj, "balanceDue", (gross - adv).coerceAtLeast(0.0))
                        else (gross - adv).coerceAtLeast(0.0)

                        val parsedAbayas = parseAbayasFromObj(obj).ifEmpty { existing?.abayas.orEmpty() }
                        val modelsSummary = obj.optString("models").ifEmpty { existing?.modelsSummary.orEmpty() }
                        val resolvedCreatedMillis = parsedCreatedMillis.takeIf { it > 0L } ?: (existing?.createdAtMillis ?: 0L)

                        byInvoice[key] = CloudOrderDto(
                            invoiceNo = inv,
                            customerName = obj.optString("customerName")
                                .ifEmpty { obj.optString("customer") }
                                .ifEmpty { existing?.customerName ?: "Customer" },
                            mobile = obj.optString("mobile")
                                .ifEmpty { obj.optString("phone") }
                                .ifEmpty { existing?.mobile.orEmpty() },
                            staff = obj.optString("staff").ifEmpty { existing?.staff ?: "Staff" },
                            deliveryDate = obj.optString("deliveryDate").ifEmpty { existing?.deliveryDate.orEmpty() },
                            netTotal = net,
                            vat = vat,
                            grossTotal = gross,
                            advancePaid = adv,
                            balanceDue = bal,
                            status = status,
                            dateIso = obj.optString("date")
                                .ifEmpty { obj.optString("createdAt") }
                                .ifEmpty { existing?.dateIso.orEmpty() },
                            deliveredDateIso = obj.optString("deliveredDate")
                                .ifEmpty { existing?.deliveredDateIso },
                            deliveredPaymentMethod = obj.optString("deliveredPaymentMethod")
                                .ifEmpty { obj.optString("paymentMode") }
                                .ifEmpty { existing?.deliveredPaymentMethod },
                            advancePaymentMode = obj.optString("advancePaymentMode")
                                .ifEmpty { existing?.advancePaymentMode ?: "Cash" },
                            refundAmount = optDoubleSafe(obj, "refundAmount", existing?.refundAmount ?: 0.0),
                            refundReason = obj.optString("refundReason").ifEmpty { existing?.refundReason },
                            refundedDateIso = obj.optString("refundedDate").ifEmpty { existing?.refundedDateIso },
                            modelsSummary = modelsSummary,
                            createdAtMillis = resolvedCreatedMillis,
                            discountType = obj.optString("discountType").ifEmpty { existing?.discountType.orEmpty() },
                            discountValue = optDoubleSafe(obj, "discountValue", existing?.discountValue ?: 0.0),
                            discountAmount = optDoubleSafe(obj, "discountAmount", existing?.discountAmount ?: 0.0),
                            abayas = parsedAbayas
                        )
                    }

                    // Merge structured v2 top-level tabs if returned directly by Apps Script v2
                    rootObj?.optJSONArray("products")?.let { arr ->
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val pid = obj.optString("id").trim().ifEmpty { continue }
                            val key = pid.uppercase()
                            val ts = obj.optLong("updatedAtMillis", 0L)
                            val delTs = deletedProductIds[key] ?: 0L
                            if (delTs > 0L && ts <= delTs) continue
                            val prev = byProduct[key]
                            if (prev == null || ts >= prev.updatedAtMillis) {
                                byProduct[key] = CloudProductDto(
                                    id = pid,
                                    modelNumber = obj.optString("modelNumber", prev?.modelNumber ?: "").trim(),
                                    barcode = obj.optString("barcode", prev?.barcode ?: "").trim(),
                                    name = obj.optString("name", prev?.name ?: "Item").trim(),
                                    fabric = obj.optString("fabric", prev?.fabric ?: "").trim(),
                                    categoryId = obj.optString("categoryId", prev?.categoryId ?: "cat_abayas").ifEmpty { "cat_abayas" },
                                    sellPrice = optDoubleSafe(obj, "sellPrice", prev?.sellPrice ?: 0.0),
                                    buyCost = optDoubleSafe(obj, "buyCost", prev?.buyCost ?: 0.0),
                                    vat = optDoubleSafe(obj, "vat", prev?.vat ?: 5.0),
                                    stock = obj.optInt("stock", prev?.stock ?: 0),
                                    active = if (obj.has("active")) obj.optBoolean("active", true) else (prev?.active ?: true),
                                    imageB64 = obj.optString("imageB64", "").ifEmpty { prev?.imageB64.orEmpty() },
                                    sketchB64 = obj.optString("sketchB64", "").ifEmpty { prev?.sketchB64.orEmpty() },
                                    updatedAtMillis = maxOf(ts, prev?.updatedAtMillis ?: 0L)
                                )
                            }
                        }
                    }
                    rootObj?.optJSONArray("categories")?.let { arr ->
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val cid = obj.optString("id").trim().ifEmpty { continue }
                            val key = cid.uppercase()
                            val ts = obj.optLong("updatedAtMillis", 0L)
                            val delTs = deletedCategoryIds[key] ?: 0L
                            if (delTs > 0L && ts <= delTs) continue
                            val prev = byCategory[key]
                            if (prev == null || ts >= prev.updatedAtMillis) {
                                byCategory[key] = CloudCategoryDto(
                                    id = cid,
                                    name = obj.optString("name", prev?.name ?: "Category").trim(),
                                    colorHex = obj.optLong("colorHex", prev?.colorHex ?: 0xFF0F766EL),
                                    updatedAtMillis = maxOf(ts, prev?.updatedAtMillis ?: 0L)
                                )
                            }
                        }
                    }
                    rootObj?.optJSONArray("staff")?.let { arr ->
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val sid = obj.optString("id").trim().ifEmpty { continue }
                            val key = sid.uppercase()
                            val ts = obj.optLong("updatedAtMillis", 0L)
                            val delTs = deletedStaffIds[key] ?: 0L
                            if (delTs > 0L && ts <= delTs) continue
                            val prev = byStaff[key]
                            if (prev == null || ts >= prev.updatedAtMillis) {
                                val sName = obj.optString("name", prev?.name ?: "Staff").trim()
                                byStaff[key] = CloudStaffDto(
                                    id = sid,
                                    name = sName,
                                    role = obj.optString("role", prev?.role ?: "front_desk").trim(),
                                    roleLabel = obj.optString("roleLabel", prev?.roleLabel ?: "Front Desk / Sales").trim(),
                                    pin = obj.optString("pin", prev?.pin ?: "0000").filter { it.isDigit() }.take(4),
                                    avatar = obj.optString("avatar", prev?.avatar ?: sName.take(1).uppercase()).ifEmpty { sName.take(1).uppercase() },
                                    updatedAtMillis = maxOf(ts, prev?.updatedAtMillis ?: 0L)
                                )
                            }
                        }
                    }
                    rootObj?.optJSONArray("tailors")?.let { arr ->
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val tid = obj.optString("id").trim().ifEmpty { continue }
                            val key = tid.uppercase()
                            val ts = obj.optLong("updatedAtMillis", 0L)
                            val delTs = deletedTailorIds[key] ?: 0L
                            if (delTs > 0L && ts <= delTs) continue
                            val prev = byTailor[key]
                            if (prev == null || ts >= prev.updatedAtMillis) {
                                byTailor[key] = CloudTailorDto(
                                    id = tid,
                                    name = obj.optString("name", prev?.name ?: "Tailor").trim(),
                                    rate = optDoubleSafe(obj, "rate", prev?.rate ?: 45.0),
                                    updatedAtMillis = maxOf(ts, prev?.updatedAtMillis ?: 0L)
                                )
                            }
                        }
                    }
                    rootObj?.optJSONObject("clothOptions")?.let { coObj ->
                        listOf("garment", "bottom", "shawl").forEach { slotKey ->
                            val arr = coObj.optJSONArray(slotKey) ?: return@forEach
                            val set = clothOptionsMerged.getOrPut(slotKey) { linkedSetOf() }
                            for (k in 0 until arr.length()) {
                                val v = arr.optString(k).trim()
                                if (v.isNotEmpty()) set.add(v)
                            }
                        }
                    }
                    rootObj?.optJSONObject("shopSettings")?.let { ssObj ->
                        val ts = ssObj.optLong("updatedAtMillis", 0L)
                        if (latestShopSettings == null || ts >= latestShopSettings!!.updatedAtMillis) {
                            latestShopSettings = CloudShopSettingsDto(
                                name = ssObj.optString("name", "").trim(),
                                nameAr = ssObj.optString("nameAr", "").trim(),
                                trn = ssObj.optString("trn", "").trim(),
                                phone = ssObj.optString("phone", "").trim(),
                                address = ssObj.optString("address", "").trim(),
                                nextOrderNumber = ssObj.optInt("nextOrderNumber", 1).coerceAtLeast(1),
                                website = ssObj.optString("website", "").trim(),
                                socialMedia = ssObj.optString("socialMedia", "").trim(),
                                updatedAtMillis = ts
                            )
                        }
                    }

                    CloudPullSnapshot(
                        orders = byInvoice.values.toList().reversed(),
                        retailSales = byReceipt.values.toList().reversed(),
                        expenses = byExpense.values.toList().reversed(),
                        deletedOrderIds = deletedOrderIds,
                        deletedSaleIds = deletedSaleIds,
                        deletedExpenseIds = deletedExpenseIds,
                        deletedOrderTimestamps = deletedOrderTimestamps,
                        intercomCalls = byIntercom.values.sortedByDescending { it.createdAtMillis }.take(30),
                        callLogs = byCallLogs.values.sortedByDescending { it.calledAtMillis }.take(300),
                        appAccessLogs = byAppAccess.values.sortedByDescending { it.openedAtMillis }.take(60),
                        cashSessions = byCashSessions.values.sortedByDescending { it.openedAtMillis }.take(200),
                        products = byProduct.values.toList(),
                        categories = byCategory.values.toList(),
                        staff = byStaff.values.toList(),
                        tailors = byTailor.values.toList(),
                        deletedProductIds = deletedProductIds,
                        deletedCategoryIds = deletedCategoryIds,
                        deletedStaffIds = deletedStaffIds,
                        deletedTailorIds = deletedTailorIds,
                        clothOptions = clothOptionsMerged.mapValues { it.value.toList() },
                        shopSettings = latestShopSettings
                    )
                }
            }
        }

    private fun normalizeCloudOrderStatus(raw: String): String {
        val clean = raw.trim()
        return when {
            clean.equals("Ready Pickup", ignoreCase = true) ||
                clean.equals(OrderStatus.READY_FOR_DISPATCH, ignoreCase = true) -> OrderStatus.READY_FOR_DISPATCH
            clean.equals(OrderStatus.IN_CUTTING, ignoreCase = true) -> OrderStatus.IN_CUTTING
            clean.equals(OrderStatus.IN_STITCHING, ignoreCase = true) -> OrderStatus.IN_STITCHING
            clean.equals(OrderStatus.DELIVERED, ignoreCase = true) -> OrderStatus.DELIVERED
            clean.equals(OrderStatus.REFUNDED, ignoreCase = true) -> OrderStatus.REFUNDED
            clean.equals(OrderStatus.CANCELLED, ignoreCase = true) -> OrderStatus.CANCELLED
            else -> clean.ifEmpty { OrderStatus.IN_CUTTING }
        }
    }

    private fun parseIsoMillisSafe(raw: String): Long {
        val clean = raw.trim()
        if (clean.isEmpty()) return 0L
        val formats = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSX",
            "yyyy-MM-dd'T'HH:mm:ssX",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd"
        )
        for (pattern in formats) {
            val parsed = runCatching {
                java.text.SimpleDateFormat(pattern, java.util.Locale.US).parse(clean)?.time
            }.getOrNull()
            if (parsed != null && parsed > 0L) return parsed
        }
        return 0L
    }

    private fun optDoubleSafe(obj: JSONObject, key: String, default: Double): Double {
        if (!obj.has(key) || obj.isNull(key)) return default
        val raw = obj.opt(key)
        return when (raw) {
            is Number -> raw.toDouble()
            is String -> raw.replace(",", "").trim().toDoubleOrNull() ?: default
            else -> default
        }
    }

    private fun parseCartItemsFromObj(obj: JSONObject): List<RetailCartItem> {
        val rawArr: JSONArray? = obj.optJSONArray("items")
            ?: run {
                val str = obj.optString("items").ifEmpty { obj.optString("itemsJson") }.trim()
                if (str.startsWith("[")) runCatching { JSONArray(str) }.getOrNull() else null
            }
        if (rawArr == null || rawArr.length() == 0) return emptyList()
        return buildList {
            for (i in 0 until rawArr.length()) {
                val item = rawArr.optJSONObject(i) ?: continue
                add(
                    RetailCartItem(
                        productId = item.optString("productId", "cloud_${i}"),
                        modelNumber = item.optString("modelNumber", item.optString("model", "")),
                        name = item.optString("name", "Item"),
                        price = optDoubleSafe(item, "price", 0.0),
                        qty = item.optInt("qty", 1).coerceAtLeast(1)
                    )
                )
            }
        }
    }

    private fun parseAbayasFromObj(obj: JSONObject): List<CloudAbayaDto> {
        val rawArr: JSONArray? = obj.optJSONArray("abayasData")
            ?: obj.optJSONArray("abayas")
            ?: run {
                val str = obj.optString("abayasData").ifEmpty { obj.optString("abayasJson") }.trim()
                if (str.startsWith("[")) runCatching { JSONArray(str) }.getOrNull() else null
            }
        if (rawArr == null || rawArr.length() == 0) return emptyList()

        return buildList {
            for (i in 0 until rawArr.length()) {
                val item = rawArr.optJSONObject(i) ?: continue
                val mObj = item.optJSONObject("m") ?: item
                val tagsArr = item.optJSONArray("workTags")
                val parsedTags = buildList {
                    if (tagsArr != null) {
                        for (tIdx in 0 until tagsArr.length()) {
                            val tag = tagsArr.optString(tIdx).trim()
                            if (tag.isNotEmpty()) add(tag)
                        }
                    }
                }
                val extraPhotosArr = item.optJSONArray("additionalPhotosB64") ?: run {
                    val str = item.optString("additionalPhotosB64").trim()
                    if (str.startsWith("[")) runCatching { JSONArray(str) }.getOrNull() else null
                }
                val parsedAdditionalPhotos = buildList {
                    if (extraPhotosArr != null) {
                        for (pIdx in 0 until extraPhotosArr.length()) {
                            val b64 = extraPhotosArr.optString(pIdx).trim()
                            if (b64.isNotEmpty()) add(b64)
                        }
                    }
                }
                val extraMeasArr = mObj.optJSONArray("extraMeasurements") ?: item.optJSONArray("extraMeasurements")
                val parsedExtraMeas = buildList {
                    if (extraMeasArr != null) {
                        for (emIdx in 0 until extraMeasArr.length()) {
                            val em = extraMeasArr.optJSONObject(emIdx) ?: continue
                            val lbl = em.optString("label", "").trim()
                            val v = em.optString("value", "").trim()
                            if (lbl.isNotEmpty() || v.isNotEmpty()) {
                                add(CustomMeasurementEntry(label = lbl, value = v))
                            }
                        }
                    }
                }
                add(
                    CloudAbayaDto(
                        modelNumber = item.optString("modelNumber", item.optString("model", "KFF-101")),
                        barcode = item.optString("barcode", ""),
                        selectedModelLabel = item.optString("selectedModelLabel", ""),
                        fabric = item.optString("fabric", "Japanese Royal Nada"),
                        bottomFabric = item.optString("bottomFabric", ""),
                        sheilaFabric = item.optString("sheilaFabric", ""),
                        price = optDoubleSafe(item, "price", 0.0),
                        assignedTailor = item.optString("assignedTailor", "Master Raheem (معلم رحيم)"),
                        tailorPieceRate = optDoubleSafe(item, "tailorPieceRate", 45.0),
                        sheilaLength = item.optString("sheilaLength", "2.5m"),
                        sheilaWidth = item.optString("sheilaWidth", "24\""),
                        sheilaCustom = item.optString("sheilaCustom", ""),
                        notes = item.optString("notes", ""),
                        drawingNotes = item.optString("drawingNotes", ""),
                        workTags = parsedTags,
                        shawlSadaWork = item.optBoolean("shawlSadaWork", false),
                        shawlWorkSide = item.optBoolean("shawlWorkSide", false),
                        length = mObj.optString("length", mObj.optString("len", "56")),
                        chest = mObj.optString("chest", "22"),
                        waist = mObj.optString("waist", "20"),
                        hip = mObj.optString("hip", "24"),
                        sleeve = mObj.optString("sleeve", "28"),
                        armhole = mObj.optString("armhole", mObj.optString("rigal", "9.5")),
                        sleeveEnd = mObj.optString("sleeveEnd", "10"),
                        tapClose = mObj.optString("tapClose", ""),
                        neckShoulder = mObj.optString("neckShoulder", "15.5"),
                        customBox = mObj.optString("customBox", mObj.optString("blankBox", "")),
                        customBoxLabel = mObj.optString("customBoxLabel", item.optString("customBoxLabel", "")),
                        pantLength = mObj.optString("pantLength", item.optString("pantLength", "")),
                        pantWaist = mObj.optString("pantWaist", item.optString("pantWaist", "")),
                        pantHip = mObj.optString("pantHip", item.optString("pantHip", "")),
                        pantBottom = mObj.optString("pantBottom", item.optString("pantBottom", "")),
                        extraMeasurements = parsedExtraMeas,
                        photoB64 = item.optString("photoB64", ""),
                        workPhotoB64 = item.optString("workPhotoB64", ""),
                        additionalPhotosB64 = parsedAdditionalPhotos,
                        sketchB64 = item.optString("sketchB64", ""),
                        extraB64 = item.optString("extraB64", ""),
                        shawlSketchB64 = item.optString("shawlSketchB64", "").ifEmpty { item.optString("shawlB64", "") }
                    )
                )
            }
        }
    }
}
