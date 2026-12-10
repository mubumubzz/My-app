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
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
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
                    buildList {
                        for (i in 0 until array.length()) {
                            val obj = array.optJSONObject(i) ?: continue
                            val inv = obj.optString("invoiceNo")
                                .ifEmpty { obj.optString("invoice") }
                                .ifEmpty { obj.optString("id") }
                                .removePrefix("#")
                                .trim()
                            if (inv.isEmpty()) continue
                            val gross = obj.optDouble("grossTotal", obj.optDouble("totalAmount", 0.0))
                            val net = obj.optDouble("netTotal", gross / 1.05)
                            val vat = obj.optDouble("vat", gross - net)
                            val adv = obj.optDouble("advancePaid", 0.0)
                            val status = obj.optString("status", OrderStatus.IN_CUTTING)
                                .ifEmpty { OrderStatus.IN_CUTTING }
                            val bal = if (status == OrderStatus.DELIVERED) 0.0
                            else if (obj.has("balanceDue")) obj.optDouble("balanceDue", (gross - adv).coerceAtLeast(0.0))
                            else (gross - adv).coerceAtLeast(0.0)

                            add(
                                CloudOrderDto(
                                    invoiceNo = inv,
                                    customerName = obj.optString("customerName")
                                        .ifEmpty { obj.optString("customer", "Customer") },
                                    mobile = obj.optString("mobile").ifEmpty { obj.optString("phone") },
                                    staff = obj.optString("staff", "Staff"),
                                    deliveryDate = obj.optString("deliveryDate", ""),
                                    netTotal = net,
                                    vat = vat,
                                    grossTotal = gross,
                                    advancePaid = adv,
                                    balanceDue = bal,
                                    status = status,
                                    dateIso = obj.optString("date").ifEmpty { obj.optString("createdAt") },
                                    deliveredDateIso = obj.optString("deliveredDate").ifEmpty { null },
                                    deliveredPaymentMethod = obj.optString("deliveredPaymentMethod")
                                        .ifEmpty { obj.optString("paymentMode") }
                                        .ifEmpty { null }
                                )
                            )
                        }
                    }
                }
            }
        }
}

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
    val deliveredPaymentMethod: String?
)
