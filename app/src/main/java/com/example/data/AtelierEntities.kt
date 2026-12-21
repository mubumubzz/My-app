package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "shop_settings")
data class ShopSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val name: String = DEFAULT_SHOP_NAME,
    val nameAr: String = DEFAULT_SHOP_NAME_AR,
    val trn: String = "100482910400003",
    val phone: String = "+971 50 123 4567",
    val address: String = "Villa 14, Al Wasl Road, Jumeirah, Dubai, UAE",
    val logoPath: String = "",
    val webhookUrl: String = DEFAULT_WEBHOOK_URL,
    val tailorPointer: Int = 0,
    val activeStaffId: String = "st1",
    val nextOrderNumber: Int = 1,
    val website: String = "",
    val socialMedia: String = ""
) {
    fun onlineLine(): String = listOfNotNull(
        website.trim().takeIf { it.isNotEmpty() },
        socialMedia.trim().takeIf { it.isNotEmpty() }
    ).joinToString("  |  ")

    companion object {
        const val DEFAULT_SHOP_NAME = "AL KAFFAF CLOAKS"
        const val DEFAULT_SHOP_NAME_AR = "الكفاف للعباءات"

        fun isLegacyDefaultName(value: String): Boolean {
            val clean = value.trim().lowercase()
            return clean.isEmpty() || clean == "kifaf couture" || clean == "kifaf couture atelier"
        }

        fun isLegacyDefaultNameAr(value: String): Boolean {
            val clean = value.trim()
            return clean.isEmpty() || clean == "كفاف كوتور" || clean == "كفاف للأزياء الراقية"
        }
    }
}

@Entity(tableName = "staff")
data class StaffEntity(
    @PrimaryKey val id: String,
    val name: String,
    val role: String,
    val roleLabel: String,
    val pin: String,
    val avatar: String
)

@Entity(tableName = "tailors")
data class TailorEntity(
    @PrimaryKey val id: String,
    val name: String,
    val rate: Double
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorHex: Long
)

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val modelNumber: String,
    val barcode: String,
    val name: String,
    val fabric: String,
    val categoryId: String,
    val sellPrice: Double,
    val buyCost: Double,
    val vat: Double = 5.0,
    val stock: Int,
    val active: Boolean = true,
    val imagePath: String = "",
    val sketchPath: String = ""
)

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey val invoiceNo: String,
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
    val createdAtMillis: Long,
    val deliveredDateIso: String? = null,
    val deliveredPaymentMethod: String? = null,
    val finalSettlementPaid: Double = 0.0,
    val abayasJson: String = "[]",
    val refundAmount: Double = 0.0,
    val refundReason: String? = null,
    val refundedDateIso: String? = null,
    val discountType: String = "",
    val discountValue: Double = 0.0,
    val discountAmount: Double = 0.0
)

@Entity(tableName = "retail_sales")
data class RetailSaleEntity(
    @PrimaryKey val receiptNo: String,
    val dateIso: String,
    val createdAtMillis: Long,
    val staff: String,
    val paymentMode: String,
    val itemsJson: String,
    val subtotal: Double,
    val vat: Double,
    val grossTotal: Double,
    val status: String = "Paid",
    val refundAmount: Double = 0.0,
    val refundReason: String? = null,
    val refundedDateIso: String? = null,
    val discountType: String = "",
    val discountValue: Double = 0.0,
    val discountAmount: Double = 0.0,
    val customerName: String = "",
    val customerPhone: String = "",
    val cashAmount: Double = 0.0,
    val cardAmount: Double = 0.0,
    val transferAmount: Double = 0.0,
    val cashTendered: Double = 0.0,
    val changeDue: Double = 0.0
)

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val amount: Double,
    val vatAmount: Double = 0.0,
    val paymentMode: String = "Cash",
    val notes: String = "",
    val staff: String = "",
    val dateIso: String,
    val createdAtMillis: Long
)

@Entity(tableName = "deleted_bills")
data class DeletedBillEntity(
    @PrimaryKey val billId: String,
    val billType: String,
    val deletedAtMillis: Long,
    val syncedToCloud: Boolean = false
)

const val DEFAULT_WEBHOOK_URL =
    "https://script.google.com/macros/s/AKfycbySO0xDMdOHCj7ZCg4J7PTX2WEqzAwg1EQOp4_hO2-lix4YWy1OErchekuoNtpmc1QB/exec"
