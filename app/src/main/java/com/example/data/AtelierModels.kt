package com.example.data

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class UaeMeasurements(
    val length: String = "56",
    val chest: String = "22",
    val waist: String = "20",
    val hip: String = "24",
    val sleeve: String = "28",
    val armhole: String = "9.5",
    val neckShoulder: String = "15.5"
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
    val sheilaWidth: String = "28\"",
    val notes: String = "",
    val m: UaeMeasurements = UaeMeasurements(),
    val photoPath: String = "",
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
}
