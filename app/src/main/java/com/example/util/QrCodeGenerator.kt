package com.example.util

import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint as AndroidPaint
import android.util.Base64
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import com.example.data.BespokeAbayaItem
import com.example.data.DEFAULT_WEBHOOK_URL
import com.example.data.OrderEntity
import com.example.data.OrderStatus
import com.example.data.RetailCartItem
import com.example.data.RetailSaleEntity
import com.example.data.ShopSettingsEntity
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.util.Locale
import kotlin.math.abs

data class QrMatrix(val size: Int, val modules: BooleanArray) {
    fun get(x: Int, y: Int): Boolean = modules[y * size + x]
}

data class ScannedBillPdfData(
    val billNo: String,
    val billType: String,
    val customerName: String = "",
    val grossTotal: Double = 0.0,
    val dateTimeDisplay: String = "",
    val shopName: String = "",
    val paymentMode: String = "",
    val statusLabel: String = "",
    val itemsSummary: String = "",
    val isFromQrPayload: Boolean = false
)

object QrCodeGenerator {
    const val HOSTED_APP_URL = DEFAULT_WEBHOOK_URL

    private fun resolveViewerBaseUrl(shop: ShopSettingsEntity): String {
        val candidate = shop.webhookUrl.trim()
        return if (candidate.startsWith("https://", ignoreCase = true) ||
            candidate.startsWith("http://", ignoreCase = true)
        ) {
            candidate.substringBefore("?").substringBefore("#").trimEnd('/')
        } else {
            DEFAULT_WEBHOOK_URL
        }
    }

    fun encodeMatrix(content: String): QrMatrix? {
        if (content.isBlank()) return null
        return runCatching {
            val hints = mapOf(
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.L,
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.MARGIN to 2
            )
            val bitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 0, 0, hints)
            val w = bitMatrix.width
            val h = bitMatrix.height
            val n = maxOf(w, h)
            val modules = BooleanArray(n * n)
            for (y in 0 until h) {
                for (x in 0 until w) {
                    modules[y * n + x] = bitMatrix.get(x, y)
                }
            }
            QrMatrix(n, modules)
        }.getOrNull()
    }

    fun generateSvg(content: String, sizePx: Int = 110): String {
        val matrix = encodeMatrix(content) ?: return ""
        val n = matrix.size
        val sb = StringBuilder()
        sb.append("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 $n $n\" width=\"$sizePx\" height=\"$sizePx\" shape-rendering=\"crispEdges\">")
        sb.append("<rect x=\"0\" y=\"0\" width=\"$n\" height=\"$n\" fill=\"#FFFFFF\"/>")
        for (y in 0 until n) {
            var x = 0
            while (x < n) {
                if (matrix.get(x, y)) {
                    var run = 1
                    while (x + run < n && matrix.get(x + run, y)) {
                        run++
                    }
                    sb.append("<rect x=\"$x\" y=\"$y\" width=\"$run\" height=\"1\" fill=\"#000000\"/>")
                    x += run
                } else {
                    x++
                }
            }
        }
        sb.append("</svg>")
        return sb.toString()
    }

    fun drawOnCanvas(
        canvas: AndroidCanvas,
        content: String,
        left: Float,
        top: Float,
        sizePx: Float
    ) {
        val matrix = encodeMatrix(content) ?: return
        val bgPaint = AndroidPaint().apply {
            color = AndroidColor.WHITE
            style = AndroidPaint.Style.FILL
        }
        canvas.drawRect(left, top, left + sizePx, top + sizePx, bgPaint)

        val fgPaint = AndroidPaint().apply {
            color = AndroidColor.BLACK
            style = AndroidPaint.Style.FILL
            isAntiAlias = false
        }
        val cell = sizePx / matrix.size.toFloat().coerceAtLeast(1f)
        for (y in 0 until matrix.size) {
            for (x in 0 until matrix.size) {
                if (matrix.get(x, y)) {
                    canvas.drawRect(
                        left + x * cell,
                        top + y * cell,
                        left + (x + 1) * cell + 0.15f,
                        top + (y + 1) * cell + 0.15f,
                        fgPaint
                    )
                }
            }
        }
    }

    private fun encodeUrlSafeBase64(bytes: ByteArray): String {
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    private fun decodeUrlSafeBase64(token: String): ByteArray {
        return Base64.decode(token, Base64.URL_SAFE or Base64.NO_WRAP)
    }

    fun buildPosBillQrUrl(
        shop: ShopSettingsEntity,
        sale: RetailSaleEntity,
        @Suppress("UNUSED_PARAMETER") items: List<RetailCartItem>
    ): String {
        val code = java.net.URLEncoder.encode(sale.receiptNo.trim(), "UTF-8")
        return "${resolveViewerBaseUrl(shop)}?bill=$code"
    }

    fun buildBespokeBillQrUrl(
        shop: ShopSettingsEntity,
        order: OrderEntity,
        @Suppress("UNUSED_PARAMETER") abayas: List<BespokeAbayaItem>
    ): String {
        val code = java.net.URLEncoder.encode(order.invoiceNo.trim(), "UTF-8")
        return "${resolveViewerBaseUrl(shop)}?bill=$code"
    }

    fun parseBillScan(raw: String): ScannedBillPdfData? {
        val clean = raw.trim().trim('*').trim()
        if (clean.isEmpty()) return null

        val marker = listOf("#billpdf=", "?billpdf=", "&billpdf=").firstOrNull { clean.contains(it) }
        if (marker != null) {
            val token = clean.substring(clean.indexOf(marker) + marker.length)
                .substringBefore("&")
                .substringBefore("#")
                .trim()
            if (token.startsWith("j.")) {
                val decoded = runCatching {
                    val bytes = decodeUrlSafeBase64(token.removePrefix("j."))
                    val obj = JSONObject(String(bytes, StandardCharsets.UTF_8))
                    val no = obj.optString("no").trim()
                    if (no.isBlank()) null
                    else {
                        val itArr = obj.optJSONArray("it")
                        val itemsStr = buildList {
                            if (itArr != null) {
                                for (idx in 0 until itArr.length()) {
                                    val row = itArr.optJSONArray(idx) ?: continue
                                    val label = row.optString(0).trim()
                                    val qty = row.optInt(1, 1)
                                    val amt = row.optDouble(2, 0.0)
                                    if (label.isNotEmpty()) {
                                        add("• $label ×$qty — ${String.format(Locale.US, "%.2f", amt)} AED")
                                    }
                                }
                            }
                        }.joinToString("\n")
                        ScannedBillPdfData(
                            billNo = no,
                            billType = obj.optString("t", if (no.uppercase().startsWith("POS")) "POS" else "BESPOKE"),
                            customerName = obj.optString("cu", ""),
                            grossTotal = obj.optString("gt", "0").toDoubleOrNull() ?: 0.0,
                            dateTimeDisplay = obj.optString("dt", ""),
                            shopName = obj.optString("sh", "AL KAFFAF CLOAKS"),
                            paymentMode = obj.optString("pm", ""),
                            statusLabel = obj.optString("ss", ""),
                            itemsSummary = itemsStr,
                            isFromQrPayload = true
                        )
                    }
                }.getOrNull()
                if (decoded != null) return decoded
            }
        }

        val billParamMarker = listOf("?bill=", "&bill=").firstOrNull { clean.contains(it) }
        val extractedBill = if (billParamMarker != null) {
            runCatching {
                java.net.URLDecoder.decode(
                    clean.substring(clean.indexOf(billParamMarker) + billParamMarker.length)
                        .substringBefore("&")
                        .substringBefore("#"),
                    "UTF-8"
                ).trim()
            }.getOrDefault(clean)
        } else {
            clean
        }

        val upper = extractedBill.removePrefix("#").trim().uppercase()
        if (upper.startsWith("POS-") || upper.startsWith("POS")) {
            val normalized = if (upper.startsWith("POS-")) upper else "POS-${upper.removePrefix("POS")}"
            return ScannedBillPdfData(billNo = normalized, billType = "POS", isFromQrPayload = false)
        }
        if (upper.startsWith("FF-")) {
            return ScannedBillPdfData(billNo = upper, billType = "BESPOKE", isFromQrPayload = false)
        }
        return null
    }
}

@Composable
fun QrCodeView(
    content: String,
    modifier: Modifier = Modifier
) {
    val matrix = remember(content) { QrCodeGenerator.encodeMatrix(content) }
    Canvas(modifier = modifier) {
        drawRect(color = Color.White, size = size)
        if (matrix != null) {
            val cell = minOf(size.width, size.height) / matrix.size.toFloat().coerceAtLeast(1f)
            val ox = (size.width - cell * matrix.size) / 2f
            val oy = (size.height - cell * matrix.size) / 2f
            for (y in 0 until matrix.size) {
                for (x in 0 until matrix.size) {
                    if (matrix.get(x, y)) {
                        drawRect(
                            color = Color.Black,
                            topLeft = Offset(ox + x * cell, oy + y * cell),
                            size = Size(cell + 0.3f, cell + 0.3f)
                        )
                    }
                }
            }
        }
    }
}
