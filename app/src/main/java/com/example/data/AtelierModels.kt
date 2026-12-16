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
    val waist: String = "20"
)

@JsonClass(generateAdapter = true)
data class BespokeAbayaItem(
    val modelNumber: String = "KFF-101",
    val barcode: String = "890100101",
    val selectedModelLabel: String = "",
    val fabric: String = "Japanese Royal Nada",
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
    val orders: List<OrderEntity>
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
}
