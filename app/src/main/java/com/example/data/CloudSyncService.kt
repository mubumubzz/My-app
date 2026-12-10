package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class CloudSyncService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    suspend fun pushPayload(webhookUrl: String, payload: Map<String, Any?>): Boolean =
        withContext(Dispatchers.IO) {
            val cleanUrl = webhookUrl.trim()
            if (cleanUrl.isEmpty()) return@withContext false
            runCatching {
                val json = JSONObject(payload).toString()
                val body = json.toRequestBody("application/json; charset=utf-8".toMediaType())
                val request = Request.Builder()
                    .url(cleanUrl)
                    .post(body)
                    .build()
                client.newCall(request).execute().use { resp ->
                    resp.isSuccessful || resp.code in 200..399
                }
            }.getOrDefault(false)
        }

    suspend fun pullOrders(webhookUrl: String): Result<List<CloudOrderDto>> =
        withContext(Dispatchers.IO) {
            val cleanUrl = webhookUrl.trim()
            if (cleanUrl.isEmpty()) return@withContext Result.success(emptyList())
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
                    if (raw.isEmpty()) return@use emptyList()
                    val array: JSONArray = when {
                        raw.startsWith("[") -> JSONArray(raw)
                        raw.startsWith("{") -> {
                            val obj = JSONObject(raw)
                            obj.optJSONArray("orders") ?: JSONArray()
                        }
                        else -> JSONArray()
                    }

                    // Google Sheets webhook returns newest row first; fold oldest -> newest so status updates merge cleanly
                    val byInvoice = linkedMapOf<String, CloudOrderDto>()
                    for (i in array.length() - 1 downTo 0) {
                        val obj = array.optJSONObject(i) ?: continue
                        val rowType = obj.optString("type").trim().uppercase()
                        if (rowType == "POS_SALE" || rowType == "EXPENSE" || rowType == "PING") continue

                        val inv = obj.optString("invoiceNo")
                            .ifEmpty { obj.optString("invoice") }
                            .ifEmpty { obj.optString("id") }
                            .removePrefix("#")
                            .trim()
                        if (inv.isEmpty()) continue
                        val key = inv.uppercase()

                        if (rowType == "STATUS_UPDATE") {
                            val existing = byInvoice[key] ?: continue
                            val nextStatus = obj.optString("status", existing.status).ifEmpty { existing.status }
                            byInvoice[key] = existing.copy(
                                status = nextStatus,
                                balanceDue = if (nextStatus == OrderStatus.DELIVERED) 0.0 else existing.balanceDue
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

                        val existing = byInvoice[key]
                        val gross = obj.optDouble("grossTotal", obj.optDouble("totalAmount", existing?.grossTotal ?: 0.0))
                        val net = obj.optDouble("netTotal", existing?.netTotal ?: (gross / 1.05))
                        val vat = obj.optDouble("vat", existing?.vat ?: (gross - net))
                        val adv = obj.optDouble("advancePaid", existing?.advancePaid ?: 0.0)
                        val status = obj.optString("status", existing?.status ?: OrderStatus.IN_CUTTING)
                            .ifEmpty { existing?.status ?: OrderStatus.IN_CUTTING }
                        val bal = if (status == OrderStatus.DELIVERED) 0.0
                        else if (obj.has("balanceDue")) obj.optDouble("balanceDue", (gross - adv).coerceAtLeast(0.0))
                        else (gross - adv).coerceAtLeast(0.0)

                        val parsedAbayas = parseAbayasFromObj(obj).ifEmpty { existing?.abayas.orEmpty() }
                        val modelsSummary = obj.optString("models").ifEmpty { existing?.modelsSummary.orEmpty() }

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
                            modelsSummary = modelsSummary,
                            abayas = parsedAbayas
                        )
                    }
                    byInvoice.values.toList().reversed()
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
                add(
                    CloudAbayaDto(
                        modelNumber = item.optString("modelNumber", item.optString("model", "KFF-101")),
                        barcode = item.optString("barcode", ""),
                        selectedModelLabel = item.optString("selectedModelLabel", ""),
                        fabric = item.optString("fabric", "Japanese Royal Nada"),
                        price = item.optDouble("price", 0.0),
                        assignedTailor = item.optString("assignedTailor", "Master Raheem (معلم رحيم)"),
                        tailorPieceRate = item.optDouble("tailorPieceRate", 45.0),
                        sheilaLength = item.optString("sheilaLength", "2.5m"),
                        sheilaWidth = item.optString("sheilaWidth", "28\""),
                        notes = item.optString("notes", ""),
                        length = mObj.optString("length", mObj.optString("len", "56")),
                        chest = mObj.optString("chest", "22"),
                        waist = mObj.optString("waist", "20"),
                        hip = mObj.optString("hip", "24"),
                        sleeve = mObj.optString("sleeve", "28"),
                        armhole = mObj.optString("armhole", "9.5"),
                        neckShoulder = mObj.optString("neckShoulder", "15.5"),
                        photoB64 = item.optString("photoB64", ""),
                        sketchB64 = item.optString("sketchB64", ""),
                        extraB64 = item.optString("extraB64", "")
                    )
                )
            }
        }
    }
}

data class CloudAbayaDto(
    val modelNumber: String,
    val barcode: String,
    val selectedModelLabel: String,
    val fabric: String,
    val price: Double,
    val assignedTailor: String,
    val tailorPieceRate: Double,
    val sheilaLength: String,
    val sheilaWidth: String,
    val notes: String,
    val length: String,
    val chest: String,
    val waist: String,
    val hip: String,
    val sleeve: String,
    val armhole: String,
    val neckShoulder: String,
    val photoB64: String,
    val sketchB64: String,
    val extraB64: String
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
    val modelsSummary: String = "",
    val abayas: List<CloudAbayaDto> = emptyList()
)
