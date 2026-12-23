package com.example.data

import com.squareup.moshi.JsonClass

val DEFAULT_WORK_TICK_OPTIONS = listOf(
    "TT",
    "HW",
    "Hand Work Only",
    "Front Work Only",
    "Back Work Only",
    "Front & Back"
)

val DEFAULT_GARMENT_CLOTHS = listOf(
    "Japanese Royal Nada",
    "Korean Nida",
    "Lexington",
    "Ceylon",
    "Zoom",
    "Crepe",
    "Silk",
    "Linen",
    "Cotton",
    "Rayon",
    "Suiting"
)

val DEFAULT_BOTTOM_CLOTHS = listOf(
    "Japanese Royal Nada",
    "Korean Nida",
    "Crepe",
    "Cotton",
    "Twill",
    "Linen",
    "Satin",
    "Same as Top",
    "None"
)

val DEFAULT_SHAWL_CLOTHS = listOf(
    "Japanese Laser",
    "Dubai Chiffon",
    "Korean Nida",
    "Georgette",
    "Crepe Silk",
    "Organza",
    "Same as Abaya"
)

@JsonClass(generateAdapter = true)
data class CustomMeasurementEntry(
    val label: String = "",
    val value: String = ""
)

@JsonClass(generateAdapter = true)
data class UaeMeasurements(
    val length: String = "56",
    val sleeve: String = "28",
    val armhole: String = "9.5",
    val sleeveEnd: String = "10",
    val chest: String = "22",
    val hip: String = "24",
    val tapClose: String = "",
    val neckShoulder: String = "15.5",
    val customBox: String = "",
    val customBoxLabel: String = "",
    val pantLength: String = "",
    val pantWaist: String = "",
    val pantHip: String = "",
    val pantBottom: String = "",
    val extraMeasurements: List<CustomMeasurementEntry> = emptyList(),
    val waist: String = "20"
) {
    fun ninthHeaderLabel(): String {
        val clean = customBoxLabel.trim()
        return if (clean.isBlank()) "9." else if (clean.startsWith("9.")) clean else "9. $clean"
    }

    fun missingCoreMeasurements(): List<String> = buildList {
        if (length.trim().isEmpty()) add("1. Full Length")
        if (sleeve.trim().isEmpty()) add("2. Sleeve Length")
        if (armhole.trim().isEmpty()) add("3. Regal")
        if (sleeveEnd.trim().isEmpty()) add("4. Sleeve Opening")
        if (chest.trim().isEmpty()) add("5. Chest")
        if (hip.trim().isEmpty()) add("6. Hip")
        if (tapClose.trim().isEmpty()) add("7. Bottom")
        if (neckShoulder.trim().isEmpty()) add("8. Neck")
    }

    fun hasPantMeasurements(): Boolean =
        pantLength.isNotBlank() || pantWaist.isNotBlank() || pantHip.isNotBlank() || pantBottom.isNotBlank()

    fun pantSummary(): String = listOfNotNull(
        pantLength.trim().takeIf { it.isNotEmpty() }?.let { "Pant Len: $it" },
        pantWaist.trim().takeIf { it.isNotEmpty() }?.let { "Waist: $it" },
        pantHip.trim().takeIf { it.isNotEmpty() }?.let { "Hip: $it" },
        pantBottom.trim().takeIf { it.isNotEmpty() }?.let { "Pant Bottom: $it" }
    ).joinToString(" | ")

    fun extraSummary(): String = extraMeasurements.mapNotNull { e ->
        val lbl = e.label.trim()
        val valStr = e.value.trim()
        if (lbl.isEmpty() && valStr.isEmpty()) null
        else "${lbl.ifBlank { "Extra" }}: ${valStr.ifBlank { "-" }}"
    }.joinToString(" | ")
}

object CustomerPhoneValidator {
    fun inlineError(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val digits = trimmed.filter { it.isDigit() }
        return when {
            digits.length == 9 -> "Incorrect number (10 digits required)"
            digits.startsWith("971") && digits.length == 11 -> "Incorrect number (enter 9 digits after +971)"
            digits.startsWith("00971") && digits.length == 13 -> "Incorrect number (enter 9 digits after 00971)"
            digits.length > 15 -> "Incorrect number (too many digits)"
            else -> null
        }
    }

    fun submitError(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return "Please enter WhatsApp / Mobile Number"
        inlineError(trimmed)?.let { return it }
        val digits = trimmed.filter { it.isDigit() }
        return when {
            digits.length < 10 -> "Incorrect number (enter at least 10 digits)"
            digits.startsWith("971") && digits.length < 12 -> "Incorrect number (enter full +971 number)"
            digits.startsWith("00971") && digits.length < 14 -> "Incorrect number (enter full 00971 number)"
            else -> null
        }
    }
}

@JsonClass(generateAdapter = true)
data class BespokeAbayaItem(
    val modelNumber: String = "KFF-101",
    val barcode: String = "890100101",
    val selectedModelLabel: String = "",
    val fabric: String = "Japanese Royal Nada",
    val bottomFabric: String = "",
    val sheilaFabric: String = "",
    val price: Double = 750.0,
    val assignedTailor: String = "Master Raheem (معلم رحيم)",
    val tailorPieceRate: Double = 45.0,
    val sheilaLength: String = "2.5m",
    val sheilaWidth: String = "24\"",
    val sheilaCustom: String = "",
    val notes: String = "",
    val drawingNotes: String = "",
    val workTags: List<String> = emptyList(),
    val shawlSketchPath: String = "",
    val shawlSadaWork: Boolean = false,
    val shawlWorkSide: Boolean = false,
    val m: UaeMeasurements = UaeMeasurements(),
    val photoPath: String = "",
    val workPhotoPath: String = "",
    val additionalPhotoPaths: List<String> = emptyList(),
    val modelSketchPath: String = "",
    val extraChartPath: String = ""
)

@JsonClass(generateAdapter = true)
data class RetailCartItem(
    val productId: String,
    val modelNumber: String,
    val name: String,
    val price: Double,
    val qty: Int
)

object DiscountUtils {
    const val TYPE_PCT = "PCT"
    const val TYPE_AMT = "AMT"

    fun computeDiscount(rawSubtotal: Double, discountType: String, discountValue: Double): Double {
        if (rawSubtotal <= 0.0 || discountValue <= 0.0 || discountValue.isNaN()) return 0.0
        val raw = when (discountType.trim().uppercase()) {
            TYPE_PCT -> rawSubtotal * (discountValue.coerceIn(0.0, 100.0) / 100.0)
            TYPE_AMT -> discountValue.coerceIn(0.0, rawSubtotal)
            else -> 0.0
        }
        return kotlin.math.round(raw.coerceIn(0.0, rawSubtotal) * 100.0) / 100.0
    }

    fun formatValue(value: Double): String {
        val rounded = kotlin.math.round(value * 100.0) / 100.0
        return if (rounded % 1.0 == 0.0) rounded.toLong().toString()
        else java.lang.String.format(java.util.Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
    }

    fun label(discountType: String, discountValue: Double): String {
        return if (discountType.equals(TYPE_PCT, ignoreCase = true) && discountValue > 0.0) {
            "Discount (${formatValue(discountValue)}%)"
        } else {
            "Discount"
        }
    }
}

object PosPaymentUtils {
    const val MODE_CASH = "Cash"
    const val MODE_CARD = "Card"
    const val MODE_TRANSFER = "Transfer"
    const val MODE_SPLIT = "Split"

    fun isSplit(sale: RetailSaleEntity): Boolean {
        if (sale.paymentMode.equals(MODE_SPLIT, ignoreCase = true)) return true
        val activeParts = listOf(sale.cashAmount, sale.cardAmount, sale.transferAmount).count { it > 0.009 }
        return activeParts >= 2
    }

    fun breakdownParts(sale: RetailSaleEntity): List<Pair<String, Double>> {
        if (!isSplit(sale)) return emptyList()
        return buildList {
            if (sale.cashAmount > 0.009) add(MODE_CASH to sale.cashAmount)
            if (sale.cardAmount > 0.009) add(MODE_CARD to sale.cardAmount)
            if (sale.transferAmount > 0.009) add(MODE_TRANSFER to sale.transferAmount)
        }
    }

    fun breakdownLabel(sale: RetailSaleEntity): String {
        val parts = breakdownParts(sale)
        if (parts.isEmpty()) return sale.paymentMode
        return parts.joinToString(" + ") { (label, amt) ->
            "$label ${java.lang.String.format(java.util.Locale.US, "%.2f", amt)}"
        }
    }

    fun shortModeBadge(sale: RetailSaleEntity): String {
        val parts = breakdownParts(sale)
        if (parts.isEmpty()) return sale.paymentMode
        return "Split: " + parts.joinToString(" / ") { (label, amt) ->
            "$label ${DiscountUtils.formatValue(amt)}"
        }
    }

    fun customerDisplayLabel(sale: RetailSaleEntity): String {
        val n = sale.customerName.trim()
        val p = sale.customerPhone.trim()
        return when {
            n.isNotEmpty() && p.isNotEmpty() -> "$n ($p)"
            n.isNotEmpty() -> n
            p.isNotEmpty() -> p
            else -> ""
        }
    }
}

data class CustomerCallRecord(
    val id: String,
    val customerName: String,
    val mobile: String,
    val normalizedDigits: String,
    val invoiceNo: String = "",
    val calledBy: String = "",
    val calledAtMillis: Long = System.currentTimeMillis(),
    val dateTimeDisplay: String = ""
)

data class AppAccessRecord(
    val id: String,
    val staffName: String,
    val roleLabel: String = "",
    val deviceName: String = "",
    val openedAtMillis: Long = System.currentTimeMillis(),
    val dateTimeDisplay: String = ""
)

data class CashSessionRecord(
    val id: String,
    val dateIso: String,
    val staffName: String,
    val deviceName: String = "",
    val openedAtMillis: Long,
    val closedAtMillis: Long = 0L,
    val openingCash: Double = 0.0,
    val closingCash: Double? = null,
    val expectedCash: Double = 0.0,
    val difference: Double = 0.0,
    val notes: String = "",
    val status: String = "OPEN"
)

data class PaymentModeReport(
    val periodLabel: String,
    val cashInflow: Double = 0.0,
    val cardInflow: Double = 0.0,
    val bankInflow: Double = 0.0,
    val cashExpenses: Double = 0.0,
    val cardExpenses: Double = 0.0,
    val bankExpenses: Double = 0.0,
    val refundsTotal: Double = 0.0,
    val bespokeCount: Int = 0,
    val posCount: Int = 0,
    val expenseCount: Int = 0
) {
    val totalSalesInflow: Double get() = cashInflow + cardInflow + bankInflow
    val netCashInDrawer: Double get() = cashInflow - cashExpenses
}

data class CustomerProfile(
    val name: String,
    val mobile: String,
    val orderCount: Int,
    val totalSpend: Double,
    val lastInvoiceNo: String,
    val lastMeasurements: UaeMeasurements,
    val lastSheilaLength: String,
    val lastSheilaWidth: String
)

enum class CustomerVipTier(val label: String) {
    GOLD_VIP("Gold VIP"),
    VIP("VIP"),
    REGULAR("Regular")
}

data class CustomerSummary(
    val key: String,
    val name: String,
    val mobile: String,
    val normalizedDigits: String,
    val orderCount: Int,
    val totalSpend: Double,
    val totalPaid: Double,
    val totalBalanceDue: Double,
    val readyCount: Int,
    val inProgressCount: Int,
    val deliveredCount: Int,
    val lastInvoiceNo: String,
    val lastOrderDateIso: String,
    val lastMeasurements: UaeMeasurements,
    val lastSheilaLength: String,
    val lastSheilaWidth: String,
    val vipTier: CustomerVipTier,
    val orders: List<OrderEntity>,
    val cancelledCount: Int = 0,
    val refundedCount: Int = 0,
    val posSales: List<RetailSaleEntity> = emptyList()
)

enum class AtelierWorkspace(val label: String) {
    POS("POS"),
    BESPOKE("Bespoke"),
    ORDERS("Orders"),
    KOT("KOT"),
    DASHBOARD("Dashboard"),
    SETTINGS("Settings")
}

object OrderStatus {
    const val IN_CUTTING = "In Cutting"
    const val IN_STITCHING = "In Stitching"
    const val READY_FOR_DISPATCH = "Ready for Dispatch"
    const val DELIVERED = "Delivered"
    const val REFUNDED = "Refunded"
    const val CANCELLED = "Cancelled"

    fun isCancelled(status: String?): Boolean =
        status.orEmpty().trim().equals(CANCELLED, ignoreCase = true)

    fun isRefunded(status: String?): Boolean =
        status.orEmpty().trim().equals(REFUNDED, ignoreCase = true)

    fun isClosedOut(status: String?): Boolean =
        isRefunded(status) || isCancelled(status)
}

data class OrderCancelRequest(
    val id: String,
    val invoiceNo: String,
    val requestedBy: String,
    val reason: String,
    val refundAmount: Double,
    val createdAtMillis: Long,
    val dateIso: String
)
