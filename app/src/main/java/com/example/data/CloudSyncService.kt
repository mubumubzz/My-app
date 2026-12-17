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
    val cashSessions: List<CashSessionRecord> = emptyList()
)

data class CloudRetailSaleDto(
    val receiptNo: String,
    val dateIso: String,
    val staff: String,
    val paymentMode: String,
    val subtotal: Double,
    val vat: Double,
    val grossTotal: Double,
    val status: String,
    val refundAmount: Double,
    val refundReason: String?,
    val refundedDateIso: String?,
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
                    val array: JSONArray = when {
                        raw.startsWith("[") -> JSONArray(raw)
                        raw.startsWith("{") -> {
                            val obj = JSONObject(raw)
                            obj.optJSONArray("orders")
                                ?: obj.optJSONArray("rows")
                                ?: obj.optJSONArray("data")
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
                    val deletedOrderIds = linkedSetOf<String>()
                    val deletedSaleIds = linkedSetOf<String>()
                    val deletedExpenseIds = linkedSetOf<String>()
                    val deletedOrderTimestamps = mutableMapOf<String, Long>()

                    // Fold oldest -> newest so status updates, refunds, and deletions merge accurately
                    for (i in array.length() - 1 downTo 0) {
                        val obj = array.optJSONObject(i) ?: continue
                        val rowType = obj.optString("type").trim().uppercase()
                        if (rowType == "PING") continue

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
                            byReceipt[key] = CloudRetailSaleDto(
                                receiptNo = rec,
                                dateIso = obj.optString("date")
                                    .ifEmpty { obj.optString("createdAt") }
                                    .ifEmpty { existingSale?.dateIso.orEmpty() },
                                staff = obj.optString("staff").ifEmpty { existingSale?.staff ?: "Staff" },
                                paymentMode = obj.optString("paymentMode").ifEmpty { existingSale?.paymentMode ?: "Cash" },
                                subtotal = sub,
                                vat = vat,
                                grossTotal = gross,
                                status = saleStatus,
                                refundAmount = optDoubleSafe(obj, "refundAmount", existingSale?.refundAmount ?: 0.0),
                                refundReason = obj.optString("refundReason").ifEmpty { existingSale?.refundReason },
                                refundedDateIso = obj.optString("refundedDate").ifEmpty { existingSale?.refundedDateIso },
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
                                balanceDue = if (nextStatus == OrderStatus.DELIVERED || nextStatus == OrderStatus.REFUNDED) 0.0 else existing.balanceDue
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
                            byInvoice[key] = existing.copy(
                                status = OrderStatus.REFUNDED,
                                balanceDue = 0.0,
                                refundAmount = optDoubleSafe(obj, "refundAmount", existing.advancePaid),
                                refundReason = obj.optString("refundReason").ifEmpty { existing.refundReason },
                                refundedDateIso = obj.optString("refundedDate").ifEmpty { existing.refundedDateIso }
                            )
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
                        val bal = if (status == OrderStatus.DELIVERED || status == OrderStatus.REFUNDED) 0.0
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
                            abayas = parsedAbayas
                        )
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
                        cashSessions = byCashSessions.values.sortedByDescending { it.openedAtMillis }.take(200)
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
