package com.example.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import com.example.data.BespokeAbayaItem
import com.example.data.CashSessionRecord
import com.example.data.DiscountUtils
import com.example.data.ExpenseEntity
import com.example.data.OrderEntity
import com.example.data.OrderStatus
import com.example.data.PaymentModeReport
import com.example.data.PosPaymentUtils
import com.example.data.ProductEntity
import com.example.data.RetailCartItem
import com.example.data.RetailSaleEntity
import com.example.data.ShopSettingsEntity
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

enum class DocPrintTab(val title: String) {
    ALL("All 3 Copies"),
    CUSTOMER("Customer Copy"),
    KOT("Cutting Gate Pass"),
    DELIVERY("Delivery Slip")
}

object AtelierPrintManager {
    private var activeWebView: WebView? = null

    fun formatMoney(v: Double): String = String.format(Locale.US, "%.2f AED", v)

    fun formatDateTime(iso: String?, fallbackMillis: Long = 0L): String {
        val raw = iso?.trim().orEmpty()
        var parsedMillis = 0L
        var dateOnly = false
        if (raw.isNotEmpty()) {
            val utcTz = java.util.TimeZone.getTimeZone("UTC")
            if (raw.endsWith("Z", ignoreCase = true) || raw.endsWith("+00:00")) {
                val cleanUtc = raw.removeSuffix("Z").removeSuffix("z").removeSuffix("+00:00")
                for (pattern in listOf("yyyy-MM-dd'T'HH:mm:ss.SSS", "yyyy-MM-dd'T'HH:mm:ss")) {
                    val ms = runCatching {
                        SimpleDateFormat(pattern, Locale.US).apply {
                            timeZone = utcTz
                            isLenient = false
                        }.parse(cleanUtc.take(pattern.replace("'", "").length))?.time
                    }.getOrNull()
                    if (ms != null) {
                        parsedMillis = ms
                        break
                    }
                }
            }
            if (parsedMillis == 0L) {
                for (pattern in listOf("yyyy-MM-dd'T'HH:mm:ss.SSS", "yyyy-MM-dd'T'HH:mm:ss", "yyyy-MM-dd HH:mm:ss")) {
                    val ms = runCatching {
                        SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }
                            .parse(raw.take(pattern.replace("'", "").length))?.time
                    }.getOrNull()
                    if (ms != null) {
                        parsedMillis = ms
                        break
                    }
                }
            }
            if (parsedMillis == 0L && raw.length >= 10) {
                val ms = runCatching {
                    SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
                        .parse(raw.take(10))?.time
                }.getOrNull()
                if (ms != null) {
                    if (fallbackMillis > 0L) {
                        parsedMillis = fallbackMillis
                    } else {
                        parsedMillis = ms
                        dateOnly = true
                    }
                }
            }
        }
        val finalMillis = when {
            parsedMillis > 0L -> parsedMillis
            fallbackMillis > 0L -> fallbackMillis
            else -> return if (raw.isNotEmpty()) raw else "--"
        }
        val pattern = if (dateOnly) "dd/MM/yyyy" else "dd/MM/yyyy, hh:mm a"
        return SimpleDateFormat(pattern, Locale.US).format(Date(finalMillis))
    }

    fun sanitizeUaePhone(raw: String): String {
        val trimmed = raw.trim()
        val hasIntlPrefix = trimmed.startsWith("+") || trimmed.startsWith("00")
        var p = trimmed.filter { it.isDigit() }
        if (p.isEmpty()) return ""
        if (p.startsWith("00")) p = p.drop(2)
        if (p.startsWith("0")) {
            p = "971" + p.drop(1)
        } else if (!hasIntlPrefix && !p.startsWith("971") && p.length <= 9) {
            p = "971$p"
        }
        return p
    }

    fun shareToWhatsApp(context: Context, rawPhone: String, message: String) {
        val phone = sanitizeUaePhone(rawPhone)
        val encoded = URLEncoder.encode(message, "UTF-8")
        val url = if (phone.isNotEmpty()) "https://wa.me/$phone?text=$encoded"
        else "https://wa.me/?text=$encoded"
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun buildOrderStatusWhatsAppMessage(shop: ShopSettingsEntity, order: OrderEntity): String {
        val shopAr = shop.nameAr.ifBlank { shop.name }
        val grossStr = String.format(Locale.US, "%.2f", order.grossTotal)
        val balStr = String.format(Locale.US, "%.2f", order.balanceDue.coerceAtLeast(0.0))
        val dueStr = order.deliveryDate.ifBlank { "-" }
        val contactLine = if (shop.phone.isNotBlank()) " | Tel: ${shop.phone}" else ""
        val addrEn = if (shop.address.isNotBlank()) "\n📍 ${shop.address}$contactLine" else ""
        val paidLineEn = if (order.balanceDue <= 0.01) "Paid in Full ✅" else "$balStr AED"
        val paidLineAr = if (order.balanceDue <= 0.01) "مدفوع بالكامل ✅" else "$balStr درهم"

        return when (order.status) {
            OrderStatus.IN_STITCHING -> {
                "✨ *${shop.name}* ✨\n" +
                    "Dear *${order.customerName}*,\n" +
                    "Your bespoke order *#${order.invoiceNo}* is currently in *Fine Stitching & Tailoring* at *${shop.name}* 🪡\n" +
                    "• Expected Ready Date: $dueStr | Balance: $paidLineEn\n\n" +
                    "──────────\n" +
                    "عزيزتنا *${order.customerName}*، طلبكم رقم *#${order.invoiceNo}* لدى *$shopAr* الآن في مرحلة *الخياطة والتشطيب المتقن* 🪡\n" +
                    "• موعد الاستلام المتوقع: $dueStr | المتبقي: $paidLineAr"
            }
            OrderStatus.READY_FOR_DISPATCH -> {
                "✨ *${shop.name}* ✨\n" +
                    "Dear *${order.customerName}*,\n" +
                    "Wonderful news! Your bespoke order *#${order.invoiceNo}* is *completed and ready for collection* 🛍️\n" +
                    "• Order Total: $grossStr AED\n" +
                    "• Balance Due: $paidLineEn$addrEn\n" +
                    "We look forward to welcoming you!\n\n" +
                    "──────────\n" +
                    "عزيزتنا *${order.customerName}*، نُبشركم بأن طلبكم رقم *#${order.invoiceNo}* لدى *$shopAr* قد *اكتمل وأصبح جاهزاً للاستلام* ✨🛍️\n" +
                    "• الإجمالي: $grossStr درهم\n" +
                    "• المتبقي للدفع: $paidLineAr\n" +
                    "يسعدنا تشريفكم في أي وقت 🤍"
            }
            OrderStatus.DELIVERED -> {
                "✨ *${shop.name}* ✨\n" +
                    "Dear *${order.customerName}*,\n" +
                    "Thank you for collecting your order *#${order.invoiceNo}* from *${shop.name}*! 🤍\n" +
                    "• Total Paid: $grossStr AED (Paid in Full ✅)\n" +
                    "We hope you love your bespoke piece and look forward to serving you again.\n\n" +
                    "──────────\n" +
                    "عزيزتنا *${order.customerName}*، شكراً لتشريفكم واستلام طلبكم رقم *#${order.invoiceNo}* من *$shopAr* ✨🤍\n" +
                    "• المبلغ المدفوع: $grossStr درهم (مدفوع بالكامل ✅)\n" +
                    "نتمنى لكم إطلالة أنيقة ونسعد بخدمتكم دائماً."
            }
            OrderStatus.REFUNDED -> {
                val refStr = String.format(Locale.US, "%.2f", order.refundAmount)
                "✨ *${shop.name}* ✨\n" +
                    "Dear *${order.customerName}*, your order *#${order.invoiceNo}* has been cancelled & refunded ($refStr AED).\n\n" +
                    "──────────\n" +
                    "عزيزتنا *${order.customerName}*، تم إلغاء وإرجاع الطلب رقم *#${order.invoiceNo}* لدى *$shopAr* بمبلغ $refStr درهم."
            }
            OrderStatus.CANCELLED -> {
                val refStr = String.format(Locale.US, "%.2f", order.refundAmount)
                "✨ *${shop.name}* ✨\n" +
                    "Dear *${order.customerName}*, your order *#${order.invoiceNo}* has been cancelled" +
                    (if (order.refundAmount > 0.0) " (Advance refunded: $refStr AED)" else "") +
                    ".\n\n──────────\n" +
                    "عزيزتنا *${order.customerName}*، تم إلغاء الطلب رقم *#${order.invoiceNo}* لدى *$shopAr*" +
                    (if (order.refundAmount > 0.0) " (استرجاع العربون: $refStr درهم)" else "") + "."
            }
            else -> {
                "✨ *${shop.name}* ✨\n" +
                    "Dear *${order.customerName}*,\n" +
                    "Thank you for choosing *${shop.name}*. Your bespoke order *#${order.invoiceNo}* is now in our *Master Cutting Studio* ✂️\n" +
                    "• Total: $grossStr AED | Balance: $paidLineEn\n" +
                    "• Expected Ready Date: $dueStr\n\n" +
                    "──────────\n" +
                    "عزيزتنا *${order.customerName}*، نشكركم لاختياركم *$shopAr* 🤍\n" +
                    "طلبكم التفصيل رقم *#${order.invoiceNo}* قيد *القص والتفصيل* حالياً ✂️\n" +
                    "• الإجمالي: $grossStr درهم | المتبقي: $paidLineAr\n" +
                    "• موعد الاستلام المتوقع: $dueStr"
            }
        }
    }

    fun buildBespokeWhatsAppMessage(shop: ShopSettingsEntity, order: OrderEntity): String =
        buildOrderStatusWhatsAppMessage(shop, order)

    fun buildReadyWhatsAppMessage(shop: ShopSettingsEntity, order: OrderEntity): String =
        buildOrderStatusWhatsAppMessage(shop, order)

    fun buildDueReminderWhatsAppMessage(shop: ShopSettingsEntity, order: OrderEntity): String {
        if (order.status == OrderStatus.READY_FOR_DISPATCH || order.status == OrderStatus.DELIVERED) {
            return buildOrderStatusWhatsAppMessage(shop, order)
        }
        val shopAr = shop.nameAr.ifBlank { shop.name }
        val dueStr = order.deliveryDate.ifBlank { "-" }
        val balStr = String.format(Locale.US, "%.2f", order.balanceDue.coerceAtLeast(0.0))
        val balEn = if (order.balanceDue <= 0.01) "Paid in Full ✅" else "$balStr AED"
        val balAr = if (order.balanceDue <= 0.01) "مدفوع بالكامل ✅" else "$balStr درهم"
        val contactLine = if (shop.phone.isNotBlank()) "\n📞 ${shop.phone}" else ""
        return "⏰ *Delivery Reminder — ${shop.name}* ✨\n" +
            "Dear *${order.customerName}*,\n" +
            "Friendly reminder regarding your bespoke order *#${order.invoiceNo}* (Current Status: *${order.status}*).\n" +
            "• Expected Ready Date: *$dueStr*\n" +
            "• Remaining Balance: *$balEn*$contactLine\n" +
            "We will message you immediately once ready for pickup!\n\n" +
            "──────────\n" +
            "⏰ *تذكير بموعد التسليم — $shopAr* ✨\n" +
            "عزيزتنا *${order.customerName}*، تذكير لطيف بخصوص طلبكم رقم *#${order.invoiceNo}* (الحالة الحالية: *${order.status}*).\n" +
            "• موعد الاستلام المتوقع: *$dueStr*\n" +
            "• المتبقي للدفع: *$balAr*\n" +
            "سنتواصل معكم فور جاهزيته للاستلام 🤍"
    }

    fun buildWeeklyPendingReminderWhatsAppMessage(
        shop: ShopSettingsEntity,
        info: WeeklyPendingOrderInfo
    ): String {
        val order = info.order
        val shopAr = shop.nameAr.ifBlank { shop.name }
        val weekWordEn = if (info.weeksWaiting == 1) "1 week" else "${info.weeksWaiting} weeks"
        val weekWordAr = if (info.weeksWaiting == 1) "أسبوع واحد" else "${info.weeksWaiting} أسابيع"
        val dueStr = info.formattedDueDate
        val balStr = String.format(Locale.US, "%.2f", order.balanceDue.coerceAtLeast(0.0))
        val balEn = if (order.balanceDue <= 0.01) "Paid in Full ✅" else "$balStr AED"
        val balAr = if (order.balanceDue <= 0.01) "مدفوع بالكامل ✅" else "$balStr درهم"
        val contactEn = buildString {
            if (shop.address.isNotBlank()) append("\n📍 ${shop.address}")
            if (shop.phone.isNotBlank()) append("\n📞 ${shop.phone}")
        }
        val readyEn = if (info.isReadyUncollected) {
            "Your bespoke order *#${order.invoiceNo}* has been *completed and waiting for collection* for over *$weekWordEn (${info.daysWaiting} days)*."
        } else {
            "This is a weekly follow-up regarding your uncollected order *#${order.invoiceNo}* (${info.daysWaiting} days / $weekWordEn since scheduled date *$dueStr*)."
        }
        val readyAr = if (info.isReadyUncollected) {
            "طلبكم رقم *#${order.invoiceNo}* جاهز وينتظر استلامكم منذ أكثر من *$weekWordAr (${info.daysWaiting} يوماً)*."
        } else {
            "تذكير أسبوعي بخصوص طلبكم رقم *#${order.invoiceNo}* غير المستلم منذ *$weekWordAr (${info.daysWaiting} يوماً)*."
        }
        return "🔔 *Weekly Collection Reminder — ${shop.name}* ✨\n" +
            "Dear *${order.customerName}*,\n" +
            "$readyEn\n" +
            "• Order Status: *${order.status}*\n" +
            "• Balance Due: *$balEn*$contactEn\n" +
            "Kindly visit us at your convenience or reply here if you would like home delivery.\n\n" +
            "──────────\n" +
            "🔔 *تذكير أسبوعي بالاستلام — $shopAr* ✨\n" +
            "عزيزتنا *${order.customerName}*، $readyAr\n" +
            "• حالة الطلب: *${order.status}*\n" +
            "• المتبقي للدفع: *$balAr*\n" +
            "يسعدنا تشريفكم للاستلام أو تواصلكم معنا لترتيب التوصيل 🤍"
    }

    fun buildPosWhatsAppMessage(shop: ShopSettingsEntity, sale: RetailSaleEntity): String {
        val shopAr = shop.nameAr.ifBlank { shop.name }
        val statusNoteEn = if (sale.status.equals("Refunded", ignoreCase = true)) "\nStatus: CANCELLED & REFUNDED" else ""
        val statusNoteAr = if (sale.status.equals("Refunded", ignoreCase = true)) "\nالحالة: ملغي ومسترد" else ""
        return "✨ *${shop.name}* ($shopAr) ✨\n" +
            "Thank you for shopping with us!\n" +
            "• Tax Receipt: ${sale.receiptNo}\n" +
            "• Date & Time: ${formatDateTime(sale.dateIso, sale.createdAtMillis)}\n" +
            "• Total (Incl. 5% VAT): ${String.format(Locale.US, "%.2f", sale.grossTotal)} AED$statusNoteEn\n\n" +
            "شكراً لتسوقكم من *$shopAr* 🤍\n" +
            "• الفاتورة: ${sale.receiptNo} | الإجمالي مع الضريبة: ${String.format(Locale.US, "%.2f", sale.grossTotal)} درهم$statusNoteAr"
    }

    fun shareBespokePdfToWhatsApp(
        context: Context,
        shop: ShopSettingsEntity,
        order: OrderEntity,
        abayas: List<BespokeAbayaItem>,
        tab: DocPrintTab,
        hidePrivateDetails: Boolean = false
    ) {
        PdfShareGenerator.shareBespokePdfToWhatsApp(context, shop, order, abayas, tab, hidePrivateDetails)
    }

    fun viewBespokePdf(
        context: Context,
        shop: ShopSettingsEntity,
        order: OrderEntity,
        abayas: List<BespokeAbayaItem>,
        tab: DocPrintTab,
        hidePrivateDetails: Boolean = false
    ) {
        PdfShareGenerator.viewBespokePdf(context, shop, order, abayas, tab, hidePrivateDetails)
    }

    fun sharePosReceiptPdfToWhatsApp(
        context: Context,
        shop: ShopSettingsEntity,
        sale: RetailSaleEntity,
        items: List<RetailCartItem>
    ) {
        PdfShareGenerator.sharePosReceiptPdfToWhatsApp(context, shop, sale, items)
    }

    fun viewPosReceiptPdf(
        context: Context,
        shop: ShopSettingsEntity,
        sale: RetailSaleEntity,
        items: List<RetailCartItem>
    ) {
        PdfShareGenerator.viewPosReceiptPdf(context, shop, sale, items)
    }

    suspend fun exportMonthlyVatPdfToUri(
        context: Context,
        shop: ShopSettingsEntity,
        yearMonth: String,
        monthOrders: List<OrderEntity>,
        monthSales: List<RetailSaleEntity>,
        monthExpenses: List<ExpenseEntity>,
        outputUri: Uri
    ): Result<Unit> {
        return PdfShareGenerator.exportMonthlyReportPdfToUri(
            context, shop, yearMonth, monthOrders, monthSales, monthExpenses, outputUri
        )
    }

    fun openSavedPdfUri(context: Context, uri: Uri) {
        runCatching {
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (context !is android.app.Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(Intent.createChooser(viewIntent, "Open Monthly Report PDF"))
        }
    }

    fun printPosReceipt(
        context: Context,
        shop: ShopSettingsEntity,
        sale: RetailSaleEntity,
        items: List<RetailCartItem>
    ) {
        val logoTag = SketchAndImageUtils.shopLogoToDataUri(context, shop.logoPath)
            .takeIf { it.isNotEmpty() }
            ?.let { "<img src=\"$it\" style=\"max-height:132px; max-width:96%; object-fit:contain; margin-bottom:6px;\"><br>" }
            ?: ""
        val rawSum = items.sumOf { it.price * it.qty }
        val itemMult = if (rawSum > 0.0 && kotlin.math.abs(sale.grossTotal - rawSum) <= 0.1) 1.0 else 1.05
        val rows = items.joinToString("") { item ->
            val modelPrefix = if (item.modelNumber.isNotBlank()) "[${item.modelNumber}] " else ""
            "<tr><td>$modelPrefix${escapeHtml(item.name)}</td>" +
                "<td style=\"text-align:center;\">${item.qty}</td>" +
                "<td style=\"text-align:right;\">${String.format(Locale.US, "%.2f", item.price * item.qty * itemMult)}</td></tr>"
        }
        val isSaleRefunded = sale.status.equals("Refunded", ignoreCase = true)
        val payLabelHtml = if (PosPaymentUtils.isSplit(sale)) {
            escapeHtml(PosPaymentUtils.breakdownLabel(sale))
        } else {
            escapeHtml(sale.paymentMode)
        }
        val statusFooter = if (isSaleRefunded) {
            "<b style=\"color:#dc2626;\">CANCELLED &amp; REFUNDED (${UaeDirhamSymbol.htmlMoney(sale.refundAmount.takeIf { it > 0 } ?: sale.grossTotal, "0.88em", "#dc2626")})</b>"
        } else {
            "<b>PAID ($payLabelHtml)</b>"
        }
        val customerLineHtml = PosPaymentUtils.customerDisplayLabel(sale).takeIf { it.isNotEmpty() }
            ?.let { "<div><b>Customer:</b> ${escapeHtml(it)}</div>" }
            .orEmpty()
        val splitDetailHtml = if (PosPaymentUtils.isSplit(sale)) {
            PosPaymentUtils.breakdownParts(sale).joinToString("") { (label, amt) ->
                "<div style=\"display:flex; justify-content:space-between; align-items:baseline; font-size:10px; color:#334155;\"><span>Paid ($label):</span><span>${UaeDirhamSymbol.htmlMoney(amt)}</span></div>"
            }
        } else ""
        val cashChangeHtml = if (sale.cashTendered > 0.0) {
            """
            <div style="display:flex; justify-content:space-between; align-items:baseline; font-size:10px; color:#0f172a; margin-top:2px;"><span>Cash Received:</span><span>${UaeDirhamSymbol.htmlMoney(sale.cashTendered)}</span></div>
            <div style="display:flex; justify-content:space-between; align-items:baseline; font-size:10.5px; font-weight:800; color:#047857;"><span>Change Returned:</span><span>${UaeDirhamSymbol.htmlMoney(sale.changeDue, "0.88em", "#047857")}</span></div>
            """.trimIndent()
        } else ""
        val posSealHtml = if (isSaleRefunded) {
            """
                <div class="luxury-paid-seal" style="right:4%; padding:6px 10px;">
                  <div class="seal-en seal-en-long" style="font-size:12px; letter-spacing:0.8px;">CANCELLED &amp; REFUNDED</div>
                  <div class="seal-ar" style="font-size:11px;">ملغي ومسترد</div>
                  <div class="seal-date">${formatDateTime(sale.refundedDateIso ?: sale.dateIso, sale.createdAtMillis)}</div>
                </div>
            """.trimIndent()
        } else {
            ""
        }
        val posBarcodeSvg = Code39Barcode.generateSvg(sale.receiptNo, 34)
        val posQrUrl = QrCodeGenerator.buildPosBillQrUrl(shop, sale, items)
        val posQrSvg = QrCodeGenerator.generateSvg(posQrUrl, 118)
        val html = wrapPrintHtml(
            title = "${shop.name} - 80mm Receipt",
            pageCss = "@page { size: 80mm auto; margin: 3mm; }",
            body = """
                <div style="position:relative; width:74mm; margin:0 auto; font-family:monospace; font-size:11px; line-height:1.4; color:#000;">
                  $posSealHtml
                  <div style="text-align:center; border-bottom:1px dashed #000; padding-bottom:6px; margin-bottom:6px;">
                    $logoTag
                    <div style="font-size:18px; font-weight:900;">${escapeHtml(shop.name)}</div>
                    <div style="font-size:13.5px; font-weight:700;">${escapeHtml(shop.nameAr)}</div>
                    <div style="font-size:9.5px;">${escapeHtml(shop.address)} | TRN: ${escapeHtml(shop.trn)}</div>
                    ${shop.onlineLine().takeIf { it.isNotEmpty() }?.let { "<div style=\"font-size:9px; color:#334155; margin-top:2px;\">${escapeHtml(it)}</div>" }.orEmpty()}
                    <div style="font-size:10.5px; font-weight:900; margin-top:3px;">TAX INVOICE</div>
                  </div>
                  <div style="font-size:10.5px; margin-bottom:6px;">
                    <div><b>Receipt:</b> ${escapeHtml(sale.receiptNo)}</div>
                    <div><b>Bill Date:</b> ${escapeHtml(formatDateTime(sale.dateIso, sale.createdAtMillis))}</div>
                    $customerLineHtml
                    <div><b>Cashier:</b> ${escapeHtml(sale.staff)} | <b>Pay:</b> $payLabelHtml</div>
                  </div>
                  <table style="width:100%; border-collapse:collapse; font-size:10.5px; border-bottom:1px dashed #000; margin-bottom:6px;">
                    <thead><tr style="border-bottom:1px dashed #000;"><th style="text-align:left;">Item</th><th style="text-align:center;">Qty</th><th style="text-align:right;">Total</th></tr></thead>
                    <tbody>$rows</tbody>
                  </table>
                  <div style="font-size:10.5px;">
                    ${if (sale.discountAmount > 0.0) """
                    <div style="display:flex; justify-content:space-between; align-items:baseline;"><span>Subtotal:</span><span>${UaeDirhamSymbol.htmlMoney(sale.grossTotal + sale.discountAmount)}</span></div>
                    <div style="display:flex; justify-content:space-between; align-items:baseline; color:#dc2626; font-weight:700;"><span>${escapeHtml(DiscountUtils.label(sale.discountType, sale.discountValue))}:</span><span>-${UaeDirhamSymbol.htmlMoney(sale.discountAmount, "0.88em", "#dc2626")}</span></div>
                    """.trimIndent() else ""}
                    <div style="display:flex; justify-content:space-between; align-items:baseline;"><span>Taxable Net (Excl. VAT):</span><span>${UaeDirhamSymbol.htmlMoney(sale.subtotal)}</span></div>
                    <div style="display:flex; justify-content:space-between; align-items:baseline;"><span>Included UAE 5% VAT:</span><span>${UaeDirhamSymbol.htmlMoney(sale.vat)}</span></div>
                    <div style="display:flex; justify-content:space-between; align-items:baseline; font-size:13px; font-weight:900; border-top:1px dashed #000; padding-top:4px; margin-top:4px;"><span>TOTAL (INCL. 5% VAT):</span><span>${UaeDirhamSymbol.htmlMoney(sale.grossTotal)}</span></div>
                    $splitDetailHtml
                    $cashChangeHtml
                  </div>
                  <div style="text-align:center; margin-top:8px; border-top:1px dashed #000; padding-top:6px; font-size:9.5px;">
                    $statusFooter<br>Thank you for visiting ${escapeHtml(shop.name)}!
                    <div style="margin-top:8px; padding-top:6px; border-top:1px dashed #cbd5e1;">
                      <div style="width:58mm; margin:0 auto;">$posBarcodeSvg</div>
                      <div style="font-family:monospace; font-size:9.5px; font-weight:800; letter-spacing:1.2px; margin-top:2px;">${escapeHtml(sale.receiptNo)}</div>
                      <div style="margin-top:6px; display:inline-block; padding:3px; border:1px solid #cbd5e1; background:#fff;">$posQrSvg</div>
                      <div style="font-size:8.5px; font-weight:800; color:#334155; margin-top:2px;">Scan QR for Digital Bill PDF</div>
                    </div>
                  </div>
                </div>
            """.trimIndent()
        )
        printHtml(context, "${shop.name} - ${sale.receiptNo}", html)
    }

    fun printBespokeDocuments(
        context: Context,
        shop: ShopSettingsEntity,
        order: OrderEntity,
        abayas: List<BespokeAbayaItem>,
        tab: DocPrintTab,
        hidePrivateDetails: Boolean = false
    ) {
        val body = when (tab) {
            DocPrintTab.ALL -> "<div class=\"page-break\">${buildCustomerCopy(context, shop, order, abayas)}</div>" +
                "<div class=\"page-break\">${buildCuttingGatePass(shop, order, abayas, hidePrivateDetails)}</div>" +
                "<div class=\"page-break\">${buildDeliverySlip(context, shop, order, abayas)}</div>"
            DocPrintTab.CUSTOMER -> buildCustomerCopy(context, shop, order, abayas)
            DocPrintTab.KOT -> buildCuttingGatePass(shop, order, abayas, hidePrivateDetails)
            DocPrintTab.DELIVERY -> buildDeliverySlip(context, shop, order, abayas)
        }
        val html = wrapPrintHtml(
            title = "${shop.name} - #${order.invoiceNo}",
            pageCss = "@page { size: A4 portrait; margin: 8mm; }",
            body = body
        )
        printHtml(context, "${shop.name} - #${order.invoiceNo}", html)
    }

    fun printBarcodeTags(
        context: Context,
        shop: ShopSettingsEntity,
        product: ProductEntity,
        copies: Int,
        isThermal50x30: Boolean,
        inclVat: Boolean,
        includeLogo: Boolean = true
    ) {
        val base = product.sellPrice
        val price = if (inclVat) base * 1.05 else base
        val code = Code39Barcode.sanitize(product.barcode.ifBlank { product.modelNumber })
        val svgH = if (isThermal50x30) (if (includeLogo) 26 else 31) else (if (includeLogo) 34 else 40)
        val svg = Code39Barcode.generateSvg(code, svgH)
        val sizeClass = if (isThermal50x30) "size-50x30" else "size-a4"
        val titleSize = if (isThermal50x30) "8px" else "9.5px"
        val arSize = if (isThermal50x30) "7px" else "8px"
        val priceSize = if (isThermal50x30) "11.5px" else "14px"
        val logoH = if (isThermal50x30) "17px" else "22px"
        val logoDataUri = if (includeLogo) SketchAndImageUtils.shopTagLogoToDataUri(context, shop.logoPath) else ""
        val headerHtml = if (includeLogo && logoDataUri.isNotEmpty()) {
            """
            <div class="tag-header tag-header-logo">
              <img src="$logoDataUri" alt="" style="height:$logoH; width:auto; object-fit:contain; flex-shrink:0;" />
              <div style="text-align:left; line-height:1.12; min-width:0;">
                <div style="font-size:$titleSize; font-weight:900; letter-spacing:0.8px; color:#0f172a; text-transform:uppercase; white-space:nowrap; overflow:hidden; text-overflow:ellipsis;">${escapeHtml(shop.name)}</div>
                <div style="font-size:$arSize; font-weight:700; color:#8a6721; letter-spacing:0.2px;">${escapeHtml(shop.nameAr)}</div>
              </div>
            </div>
            """.trimIndent()
        } else {
            """
            <div class="tag-header tag-header-text">
              <div style="font-size:$titleSize; font-weight:900; letter-spacing:1.1px; color:#0f172a; text-transform:uppercase; white-space:nowrap; overflow:hidden; text-overflow:ellipsis;">${escapeHtml(shop.name)}</div>
              <div style="font-size:$arSize; font-weight:700; color:#64748b;">${escapeHtml(shop.nameAr)}</div>
            </div>
            """.trimIndent()
        }
        val tagHtml = """
            <div class="barcode-tag $sizeClass">
              <div class="tag-top-accent"></div>
              $headerHtml
              <div class="tag-meta">
                <b class="tag-model-pill">${escapeHtml(product.modelNumber)}</b>
                <span class="tag-prod-name">${escapeHtml(product.name)}</span>
              </div>
              <div class="tag-barcode-zone">
                $svg
                <div class="tag-code-txt">$code</div>
              </div>
              <div class="tag-price-row" style="font-size:$priceSize;">
                ${UaeDirhamSymbol.htmlMoney(price, "0.90em", "#0f172a")}
                <span class="tag-vat-note">${if (inclVat) "Incl. 5% VAT" else "Excl. VAT"}</span>
              </div>
            </div>
        """.trimIndent()
        val sheet = buildString {
            append("<div class=\"barcode-sheet\">")
            repeat(copies.coerceIn(1, 24)) { append(tagHtml) }
            append("</div>")
        }
        val pageCss = if (isThermal50x30) "@page { size: 54mm 34mm; margin: 1.5mm; }"
        else "@page { size: A4 portrait; margin: 8mm; }"
        printHtml(context, "${shop.name} - Barcodes", wrapPrintHtml("${shop.name} - Barcodes", pageCss, sheet))
    }

    private fun buildPaidSeal(order: OrderEntity): String {
        if (OrderStatus.isCancelled(order.status)) {
            return """
                <div class="luxury-paid-seal">
                  <div class="seal-en">CANCELLED</div>
                  <div class="seal-ar">ملغي</div>
                  <div class="seal-date">${formatDateTime(order.refundedDateIso ?: order.dateIso)}</div>
                </div>
            """.trimIndent()
        }
        if (order.status == OrderStatus.REFUNDED) {
            return """
                <div class="luxury-paid-seal">
                  <div class="seal-en seal-en-long">CANCELLED &amp; REFUNDED</div>
                  <div class="seal-ar">ملغي ومسترد</div>
                  <div class="seal-date">${formatDateTime(order.refundedDateIso ?: order.dateIso)}</div>
                </div>
            """.trimIndent()
        }
        val isPaid = order.balanceDue <= 0.0 || order.status == OrderStatus.DELIVERED
        if (!isPaid) return ""
        return """
            <div class="luxury-paid-seal">
              <div class="seal-en">PAID</div>
              <div class="seal-ar">مدفوع بالكامل</div>
              <div class="seal-date">${formatDateTime(order.deliveredDateIso ?: order.dateIso)}</div>
            </div>
        """.trimIndent()
    }

    private fun buildCustomerCopy(
        context: Context,
        shop: ShopSettingsEntity,
        order: OrderEntity,
        abayas: List<BespokeAbayaItem>
    ): String {
        val isRefunded = OrderStatus.isClosedOut(order.status)
        val isPaid = !isRefunded && (order.balanceDue <= 0.0 || order.status == OrderStatus.DELIVERED)
        val logoTag = SketchAndImageUtils.shopLogoToDataUri(context, shop.logoPath)
            .takeIf { it.isNotEmpty() }
            ?.let { "<img src=\"$it\" style=\"max-height:152px; max-width:300px; object-fit:contain; margin-bottom:6px;\"><br>" }
            ?: ""
        val rows = abayas.mapIndexed { idx, ab ->
            val clothParts = buildList {
                if (ab.fabric.isNotBlank()) add(ab.fabric)
                if (ab.bottomFabric.isNotBlank()) add("Bottom: ${ab.bottomFabric}")
                if (ab.sheilaFabric.isNotBlank()) add("Shawl: ${ab.sheilaFabric}")
            }.joinToString(" | ")
            "<tr style=\"border-top:1px solid #cbd5e1;\">" +
                "<td style=\"padding:6px;\"><b>[${escapeHtml(ab.modelNumber)}]</b> Abaya #${idx + 1} — ${escapeHtml(clothParts)}</td>" +
                "<td style=\"padding:6px; text-align:center;\">1</td>" +
                "<td style=\"padding:6px; text-align:right;\">${String.format(Locale.US, "%.2f", ab.price)}</td>" +
                "</tr>"
        }.joinToString("")
        val invBarcodeSvg = Code39Barcode.generateSvg(order.invoiceNo, 34)
        val billQrSvg = QrCodeGenerator.generateSvg(
            QrCodeGenerator.buildBespokeBillQrUrl(shop, order, abayas),
            116
        )
        return """
            <div style="position:relative; padding:4px;">
              ${buildPaidSeal(order)}
              <div style="text-align:center; border-bottom:2px solid #000; padding-bottom:8px; margin-bottom:10px;">
                $logoTag
                <h2 style="font-size:22px; font-weight:900; margin:0;">${escapeHtml(shop.name)} — ${escapeHtml(shop.nameAr)}</h2>
                <div style="font-size:10px; color:#333;">${escapeHtml(shop.address)} | Tel: ${escapeHtml(shop.phone)} | TRN: ${escapeHtml(shop.trn)}</div>
                ${shop.onlineLine().takeIf { it.isNotEmpty() }?.let { "<div style=\"font-size:9.5px; color:#475569; margin-top:2px;\">${escapeHtml(it)}</div>" }.orEmpty()}
                <div style="font-size:12px; font-weight:900; margin-top:4px; background:#000; color:#fff; display:inline-block; padding:2px 12px; border-radius:4px;">TAX INVOICE</div>
              </div>
              <div style="display:flex; justify-content:space-between; font-size:12px; margin-bottom:10px;">
                <div><b>Customer:</b> ${escapeHtml(order.customerName)}<br><b>Mobile:</b> ${escapeHtml(order.mobile)}<br><b>Stylist:</b> ${escapeHtml(order.staff)}</div>
                <div style="text-align:right;"><b>Invoice:</b> #${escapeHtml(order.invoiceNo)}<br><b>Bill Date:</b> ${escapeHtml(formatDateTime(order.dateIso, order.createdAtMillis))}<br><b>Due Date:</b> ${escapeHtml(order.deliveryDate)}<br>${if (!order.deliveredDateIso.isNullOrBlank()) "<b style=\"color:#047857;\">Delivered: ${formatDateTime(order.deliveredDateIso)}</b>" else ""}</div>
              </div>
              <table style="width:100%; border-collapse:collapse; font-size:12px; margin-bottom:10px; border:1px solid #cbd5e1;">
                <thead><tr style="background:#f1f5f9;"><th style="padding:6px; text-align:left;">Model &amp; Description</th><th style="padding:6px; text-align:center;">Qty</th><th style="padding:6px; text-align:right;">Price</th></tr></thead>
                <tbody>$rows</tbody>
              </table>
              <div style="text-align:right; font-size:12px; line-height:1.7;">
                ${if (order.discountAmount > 0.0) """
                <div>Subtotal: <b>${UaeDirhamSymbol.htmlMoney(order.grossTotal + order.discountAmount)}</b></div>
                <div style="color:#dc2626; font-weight:700;">${escapeHtml(DiscountUtils.label(order.discountType, order.discountValue))}: <b>-${UaeDirhamSymbol.htmlMoney(order.discountAmount, "0.88em", "#dc2626")}</b></div>
                """.trimIndent() else ""}
                <div>Order Total (Incl. 5% VAT): <b>${UaeDirhamSymbol.htmlMoney(order.grossTotal)}</b></div>
                <div>Included 5% UAE VAT: <b>${UaeDirhamSymbol.htmlMoney(order.vat)}</b></div>
                <div>Taxable Net (Excl. VAT): <b>${UaeDirhamSymbol.htmlMoney(order.netTotal)}</b></div>
                <div style="font-size:14px; font-weight:900; border-top:1px solid #000; padding-top:4px; margin-top:2px;">Total Payable: ${UaeDirhamSymbol.htmlMoney(order.grossTotal)}</div>
                <div>Advance Paid: <b>${UaeDirhamSymbol.htmlMoney(order.advancePaid)}</b></div>
                <div style="font-size:14px; font-weight:900; color:${if (isPaid) "#047857" else "#dc2626"};">Balance Due: ${when {
                    OrderStatus.isCancelled(order.status) -> "${UaeDirhamSymbol.htmlAmount("0.00", "0.88em", "#dc2626")} (CANCELLED)"
                    isRefunded -> "${UaeDirhamSymbol.htmlAmount("0.00", "0.88em", "#dc2626")} (CANCELLED &amp; REFUNDED)"
                    isPaid -> "${UaeDirhamSymbol.htmlAmount("0.00", "0.88em", "#047857")} (FULLY PAID)"
                    else -> UaeDirhamSymbol.htmlMoney(order.balanceDue, "0.88em", "#dc2626")
                }}</div>
              </div>
              <div style="display:flex; justify-content:space-between; align-items:center; margin-top:14px; padding-top:10px; border-top:1px dashed #94a3b8;">
                <div style="width:220px; text-align:center;">
                  $invBarcodeSvg
                  <div style="font-family:monospace; font-size:10px; font-weight:800; letter-spacing:1.2px; margin-top:2px;">${escapeHtml(order.invoiceNo)}</div>
                </div>
                <div style="text-align:center;">
                  <div style="display:inline-block; padding:3px; border:1px solid #cbd5e1; background:#fff;">$billQrSvg</div>
                  <div style="font-size:9px; font-weight:800; color:#475569;">Scan QR for Bill PDF</div>
                </div>
              </div>
            </div>
        """.trimIndent()
    }

    private fun buildCuttingGatePass(
        shop: ShopSettingsEntity,
        order: OrderEntity,
        abayas: List<BespokeAbayaItem>,
        hidePrivateDetails: Boolean = false
    ): String {
        val piecesHtml = abayas.mapIndexed { idx, ab ->
            val photoUri = SketchAndImageUtils.fileToDataUri(ab.photoPath)
            val sketchUri = SketchAndImageUtils.fileToDataUri(ab.modelSketchPath)
            val chartUri = SketchAndImageUtils.fileToDataUri(ab.extraChartPath)
            val shawlUri = SketchAndImageUtils.fileToDataUri(ab.shawlSketchPath)
            val workPhotoUri = SketchAndImageUtils.fileToDataUri(ab.workPhotoPath)
            val shawlFlags = listOfNotNull(
                if (ab.shawlSadaWork) "Sada Work" else null,
                if (ab.shawlWorkSide) "Work Side" else null
            ).joinToString(" • ")
            val workTicksHtml = if (ab.workTags.isNotEmpty()) {
                "<div style=\"font-size:11.5px; margin-bottom:5px;\"><b>Work Ticks:</b> " +
                    ab.workTags.joinToString(" ") { t ->
                        "<span style=\"display:inline-block; background:#fef3c7; border:1px solid #d97706; border-radius:4px; padding:2px 7px; margin-right:4px; font-weight:800;\">✓ ${escapeHtml(t)}</span>"
                    } + "</div>"
            } else ""
            val drawNotesHtml = if (ab.drawingNotes.isNotBlank()) {
                "<div style=\"font-size:11.5px; margin-bottom:6px;\"><b>Drawing Notes:</b> ${escapeHtml(ab.drawingNotes)}</div>"
            } else ""
            val additionalCards = ab.additionalPhotoPaths.mapIndexedNotNull { pIdx, ap ->
                val uri = SketchAndImageUtils.fileToDataUri(ap)
                if (uri.isNotEmpty()) "Add-On Photo ${pIdx + 1}" to uri else null
            }
            val visualCards = (listOf(
                "1. Model Photo" to photoUri,
                "2. PNG Sketch" to sketchUri,
                "3. Extra Chart" to chartUri,
                "4. Shawl Drawing" to shawlUri,
                "5. Work Photo" to workPhotoUri
            ).filter { it.second.isNotEmpty() }) + additionalCards
            val visualsHtml = if (visualCards.isNotEmpty()) {
                val cols = if (visualCards.size == 1) "1fr" else "repeat(2, 1fr)"
                val imgH = if (visualCards.size == 1) "420px" else "295px"
                "<div style=\"display:grid; grid-template-columns:$cols; gap:12px; margin-top:8px;\">" +
                    visualCards.joinToString("") { (lbl, uri) ->
                        "<div style=\"border:1.5px solid #cbd5e1; border-radius:8px; padding:6px; background:#fff; text-align:center; page-break-inside:avoid;\">" +
                            "<div style=\"font-size:10.5px; font-weight:800; color:#334155; margin-bottom:4px;\">$lbl</div>" +
                            "<img src=\"$uri\" style=\"width:100%; height:$imgH; object-fit:contain; display:block;\">" +
                            "</div>"
                    } + "</div>"
            } else ""
            val pageBreakStyle = if (idx < abayas.lastIndex && visualCards.size >= 2) " page-break-after:always;" else ""
            val pantHtml = ab.m.pantSummary().takeIf { it.isNotEmpty() }?.let {
                "<div style=\"font-size:11.5px; margin-bottom:4px; color:#065f46;\"><b>Pant Sizes:</b> ${escapeHtml(it)}</div>"
            }.orEmpty()
            val extraMeasHtml = ab.m.extraSummary().takeIf { it.isNotEmpty() }?.let {
                "<div style=\"font-size:11.5px; margin-bottom:4px; color:#1e40af;\"><b>Additional Sizes:</b> ${escapeHtml(it)}</div>"
            }.orEmpty()
            """
            <div style="border:1.5px solid #334155; border-radius:8px; padding:12px; margin-bottom:12px; page-break-inside:avoid;$pageBreakStyle">
              <div style="display:flex; justify-content:space-between; font-size:12.5px; font-weight:900; background:#e2e8f0; padding:6px 10px; border-radius:4px; margin-bottom:8px;">
                <span>Piece #${idx + 1} • MODEL: ${escapeHtml(ab.modelNumber)} (${escapeHtml(ab.fabric)})</span>
                <span>🧵 ${escapeHtml(ab.assignedTailor)}${if (hidePrivateDetails) "" else " | Wage: ${UaeDirhamSymbol.htmlAmount(String.format(Locale.US, "%.0f", ab.tailorPieceRate), "0.88em", "#0f172a")}"}</span>
              </div>
              <table style="width:100%; text-align:center; font-size:10.5px; border-collapse:collapse; border:1px solid #94a3b8; margin-bottom:8px;">
                <thead><tr style="background:#f8fafc;"><th>1.Full Length</th><th>2.Sleeve Length</th><th>3.Regal</th><th>4.Sleeve Opening</th><th>5.Chest</th><th>6.Hip</th><th>7.Bottom</th><th>8.Neck</th><th style="min-width:44px;">${escapeHtml(ab.m.ninthHeaderLabel())}</th></tr></thead>
                <tbody><tr style="font-weight:900; font-size:13px;">
                  <td>${escapeHtml(ab.m.length)}</td><td>${escapeHtml(ab.m.sleeve)}</td><td>${escapeHtml(ab.m.armhole)}</td><td>${escapeHtml(ab.m.sleeveEnd)}</td>
                  <td>${escapeHtml(ab.m.chest)}</td><td>${escapeHtml(ab.m.hip)}</td><td>${escapeHtml(ab.m.tapClose.ifBlank { "-" })}</td><td>${escapeHtml(ab.m.neckShoulder)}</td><td>${escapeHtml(ab.m.customBox)}</td>
                </tr></tbody>
              </table>
              $pantHtml
              $extraMeasHtml
              <div style="font-size:11.5px; margin-bottom:4px;"><b>Sheila:</b> ${escapeHtml(ab.sheilaLength)} × ${escapeHtml(ab.sheilaWidth)}${if (ab.sheilaFabric.isNotBlank()) " • <b>Shawl Cloth:</b> ${escapeHtml(ab.sheilaFabric)}" else ""}${if (ab.bottomFabric.isNotBlank()) " • <b>Bottom/Pant Cloth:</b> ${escapeHtml(ab.bottomFabric)}" else ""}${if (ab.sheilaCustom.isNotBlank()) " • <b>Custom:</b> ${escapeHtml(ab.sheilaCustom)}" else ""}${if (shawlFlags.isNotBlank()) " <b>($shawlFlags)</b>" else ""} ${if (ab.notes.isNotBlank()) "| <b>Notes:</b> ${escapeHtml(ab.notes)}" else ""}</div>
              $workTicksHtml
              $drawNotesHtml
              $visualsHtml
            </div>
            """.trimIndent()
        }.joinToString("")

        return """
            <div style="position:relative; padding:4px;">
              <div style="display:flex; justify-content:space-between; border-bottom:2px solid #000; padding-bottom:8px; margin-bottom:10px;">
                <div>
                  <h2 style="font-size:16px; font-weight:900; margin:0;">${escapeHtml(shop.name)} — CUTTING MASTER GATE PASS</h2>
                  <div style="font-size:11px; color:#333;">بطاقة الورشة والقص • ZERO CUSTOMER PRICES</div>
                </div>
                <div style="text-align:right; font-size:12px;">
                  <div><b>Invoice:</b> #${escapeHtml(order.invoiceNo)}</div>
                  <div><b>Ordered:</b> ${escapeHtml(formatDateTime(order.dateIso, order.createdAtMillis))}</div>
                  <div><b>Tailor Due:</b> ${escapeHtml(DueDateUtils.tailorDueDateIso(order.deliveryDate))}</div>
                  <div><b>Stylist:</b> ${escapeHtml(order.staff)}</div>
                </div>
              </div>
              <div style="background:#f1f5f9; padding:7px 10px; border-radius:6px; font-size:12px; font-weight:700; margin-bottom:10px;">
                ${if (hidePrivateDetails) "Assigned Pieces: ${abayas.size} • Tailor Workshop Copy (No Prices / No Phone)" else "Customer: ${escapeHtml(order.customerName)} (${escapeHtml(order.mobile)}) • Total Pieces: ${abayas.size}"}
              </div>
              $piecesHtml
            </div>
        """.trimIndent()
    }

    private fun buildDeliverySlip(
        context: Context,
        shop: ShopSettingsEntity,
        order: OrderEntity,
        abayas: List<BespokeAbayaItem> = emptyList()
    ): String {
        val isRefunded = OrderStatus.isClosedOut(order.status)
        val isPaid = !isRefunded && (order.balanceDue <= 0.0 || order.status == OrderStatus.DELIVERED)
        val logoTag = SketchAndImageUtils.shopLogoToDataUri(context, shop.logoPath)
            .takeIf { it.isNotEmpty() }
            ?.let { "<img src=\"$it\" style=\"max-height:136px; max-width:280px; object-fit:contain; margin-bottom:6px;\"><br>" }
            ?: ""
        val invBarcodeSvg = Code39Barcode.generateSvg(order.invoiceNo, 32)
        val billQrSvg = QrCodeGenerator.generateSvg(
            QrCodeGenerator.buildBespokeBillQrUrl(shop, order, abayas),
            114
        )
        return """
            <div style="position:relative; padding:4px;">
              ${buildPaidSeal(order)}
              <div style="text-align:center; border-bottom:2px solid #000; padding-bottom:8px; margin-bottom:10px;">
                $logoTag
                <h2 style="font-size:20px; font-weight:900; margin:0;">${escapeHtml(shop.name)} — DELIVERY TIME SLIP</h2>
                <div style="font-size:11px; color:#333;">إيصال التسليم وتحصيل المتبقي</div>
                ${shop.onlineLine().takeIf { it.isNotEmpty() }?.let { "<div style=\"font-size:9.5px; color:#475569; margin-top:2px;\">${escapeHtml(it)}</div>" }.orEmpty()}
              </div>
              <div style="display:flex; justify-content:space-between; font-size:12px; margin-bottom:12px;">
                <div><b>Invoice:</b> #${escapeHtml(order.invoiceNo)}<br><b>Bill Date:</b> ${escapeHtml(formatDateTime(order.dateIso, order.createdAtMillis))}<br><b>Customer:</b> ${escapeHtml(order.customerName)}<br><b>Mobile:</b> ${escapeHtml(order.mobile)}</div>
                <div style="text-align:right;"><b>Scheduled Due:</b> ${escapeHtml(order.deliveryDate)}<br><b>Status:</b> ${escapeHtml(order.status)}<br>${if (!order.deliveredDateIso.isNullOrBlank()) "<b style=\"color:#047857;\">Delivered On: ${formatDateTime(order.deliveredDateIso)}</b>" else ""}</div>
              </div>
              <div style="border:2px solid ${if (isPaid) "#059669" else "#dc2626"}; border-radius:10px; padding:12px; background:${if (isPaid) "#ecfdf5" else "#fef2f2"}; margin-bottom:16px;">
                <div style="display:flex; justify-content:space-between; font-size:12px; margin-bottom:4px;"><span>Gross Total (Inc. 5% VAT):</span><b>${UaeDirhamSymbol.htmlMoney(order.grossTotal)}</b></div>
                <div style="display:flex; justify-content:space-between; font-size:12px; margin-bottom:6px;"><span>Advance Collected:</span><b>${UaeDirhamSymbol.htmlMoney(order.advancePaid)}</b></div>
                <div style="display:flex; justify-content:space-between; font-size:16px; font-weight:900; color:${if (isPaid) "#047857" else "#dc2626"}; border-top:1px dashed #64748b; padding-top:6px;">
                  <span>BALANCE TO COLLECT:</span><span>${when {
                      OrderStatus.isCancelled(order.status) -> "${UaeDirhamSymbol.htmlAmount("0.00", "0.88em", "#dc2626")} (CANCELLED)"
                      isRefunded -> "${UaeDirhamSymbol.htmlAmount("0.00", "0.88em", "#dc2626")} (CANCELLED &amp; REFUNDED)"
                      isPaid -> "${UaeDirhamSymbol.htmlAmount("0.00", "0.88em", "#047857")} (PAID)"
                      else -> UaeDirhamSymbol.htmlMoney(order.balanceDue, "0.88em", "#dc2626")
                  }}</span>
                </div>
                ${if (!order.deliveredPaymentMethod.isNullOrBlank()) "<div style=\"font-size:11px; margin-top:4px;\">Payment Mode: <b>${escapeHtml(order.deliveredPaymentMethod)}</b></div>" else ""}
              </div>
              <div style="display:flex; justify-content:space-between; margin-top:24px; font-size:11px;">
                <div style="width:44%; border-top:1px solid #000; padding-top:4px; text-align:center;">Customer Signature / توقيع العميل</div>
                <div style="width:44%; border-top:1px solid #000; padding-top:4px; text-align:center;">Staff Signature / توقيع الموظف</div>
              </div>
              <div style="display:flex; justify-content:space-between; align-items:center; margin-top:14px; padding-top:10px; border-top:1px dashed #94a3b8;">
                <div style="width:220px; text-align:center;">
                  $invBarcodeSvg
                  <div style="font-family:monospace; font-size:10px; font-weight:800; letter-spacing:1.2px; margin-top:2px;">${escapeHtml(order.invoiceNo)}</div>
                </div>
                <div style="text-align:center;">
                  <div style="display:inline-block; padding:3px; border:1px solid #cbd5e1; background:#fff;">$billQrSvg</div>
                  <div style="font-size:9px; font-weight:800; color:#475569;">Scan QR for Bill PDF</div>
                </div>
              </div>
            </div>
        """.trimIndent()
    }

    private fun wrapPrintHtml(title: String, pageCss: String, body: String): String {
        return """<!DOCTYPE html><html><head><meta charset="UTF-8"><title>${escapeHtml(title)}</title><style>
            $pageCss
            * { box-sizing: border-box; -webkit-print-color-adjust: exact !important; print-color-adjust: exact !important; }
            body { margin: 0; padding: 6px; background: #fff; color: #000; font-family: sans-serif; line-height: 1.45; }
            .page-break { page-break-after: always; break-after: page; position: relative; }
            .page-break:last-child { page-break-after: auto; break-after: auto; }
            .luxury-paid-seal { position: absolute; top: 44%; right: 8%; transform: translate(0,-50%) rotate(-15deg); border: 4px double #dc2626; border-radius: 12px; padding: 8px 18px; text-align: center; background: rgba(254,242,242,0.92); box-shadow: 0 0 0 2px #dc2626; z-index: 20; }
            .luxury-paid-seal .seal-en { font-size: 24px; font-weight: 900; color: #dc2626; letter-spacing: 3px; line-height: 1; }
            .luxury-paid-seal .seal-en.seal-en-long { font-size: 14px; letter-spacing: 1.2px; white-space: nowrap; }
            .luxury-paid-seal .seal-ar { font-size: 14px; font-weight: 900; color: #dc2626; margin-top: 2px; }
            .luxury-paid-seal .seal-date { font-size: 9px; font-weight: 800; color: #991b1b; margin-top: 4px; padding-top: 2px; border-top: 1px dashed #dc2626; }
            .barcode-sheet { display: flex; flex-wrap: wrap; gap: 3.5mm; }
            .barcode-tag { position: relative; background: #fff; color: #0f172a; border: 1.2px solid #0f172a; border-radius: 5px; display: flex; flex-direction: column; align-items: center; justify-content: space-between; text-align: center; padding: 3px 6px 3px 6px; overflow: hidden; page-break-inside: avoid; break-inside: avoid; }
            .barcode-tag.size-50x30 { width: 50mm; height: 30mm; }
            .barcode-tag.size-a4 { width: 64mm; height: 38mm; padding: 5px 8px 4px 8px; box-shadow: 0 0 0 1px #fff, 0 0 0 1.5px #cbd5e1; }
            .tag-top-accent { position: absolute; top: 0; left: 0; right: 0; height: 2px; background: linear-gradient(90deg, #0f172a 0%, #a17f3d 50%, #0f172a 100%); }
            .tag-header { width: 100%; border-bottom: 0.8px solid #cbd5e1; padding: 2px 0 2px 0; display: flex; align-items: center; justify-content: center; gap: 5px; }
            .tag-header-text { flex-direction: column; gap: 0; line-height: 1.1; }
            .tag-meta { width: 100%; display: flex; justify-content: space-between; align-items: center; gap: 4px; font-size: 8.5px; margin-top: 1px; }
            .tag-model-pill { background: #0f172a; color: #fff; padding: 1px 4px; border-radius: 2.5px; font-size: 7.5px; letter-spacing: 0.4px; flex-shrink: 0; }
            .tag-prod-name { font-weight: 800; color: #334155; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; text-align: right; flex: 1; }
            .tag-barcode-zone { width: 100%; background: #fff; padding: 1px 4px 0 4px; }
            .tag-code-txt { font-family: monospace; font-size: 8.5px; font-weight: 800; letter-spacing: 1.8px; color: #0f172a; line-height: 1.1; margin-top: 1px; }
            .tag-price-row { width: 100%; border-top: 0.8px dashed #94a3b8; padding-top: 2px; display: flex; align-items: center; justify-content: center; gap: 2px; line-height: 1.05; }
            .tag-vat-note { font-size: 6.5px; font-weight: 700; color: #475569; letter-spacing: 0.2px; margin-left: 3px; text-transform: uppercase; }
        </style></head><body>$body</body></html>"""
    }

    private tailrec fun findActivity(context: Context): Activity? {
        return when (context) {
            is Activity -> context
            is ContextWrapper -> findActivity(context.baseContext)
            else -> null
        }
    }

    private fun printHtml(context: Context, jobName: String, html: String) {
        val hostActivity = findActivity(context)
        val uiContext: Context = hostActivity ?: context
        val runBlock = Runnable {
            runCatching {
                val webView = WebView(uiContext)
                webView.settings.apply {
                    javaScriptEnabled = false
                    allowFileAccess = true
                    allowContentAccess = true
                    loadsImagesAutomatically = true
                }
                // Give WebView an initial viewport so Android PrintManager measures cleanly
                webView.measure(
                    android.view.View.MeasureSpec.makeMeasureSpec(800, android.view.View.MeasureSpec.EXACTLY),
                    android.view.View.MeasureSpec.makeMeasureSpec(1000, android.view.View.MeasureSpec.AT_MOST)
                )
                webView.layout(0, 0, 800, 1000)
                activeWebView = webView
                val printed = AtomicBoolean(false)
                webView.webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        if (!printed.compareAndSet(false, true)) return
                        val targetContext = hostActivity ?: uiContext
                        val printManager = targetContext.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                        if (printManager == null) {
                            Toast.makeText(uiContext, "Print service unavailable on this device", Toast.LENGTH_SHORT).show()
                            return
                        }
                        runCatching {
                            val adapter = webView.createPrintDocumentAdapter(jobName)
                            printManager.print(jobName, adapter, PrintAttributes.Builder().build())
                        }.onFailure { err ->
                            Toast.makeText(uiContext, "Print error: ${err.message ?: "Unable to print"}", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
            }.onFailure { err ->
                Toast.makeText(uiContext, "Print setup error: ${err.message ?: "Unable to open print dialog"}", Toast.LENGTH_SHORT).show()
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            runBlock.run()
        } else {
            Handler(Looper.getMainLooper()).post(runBlock)
        }
    }

    private fun escapeHtml(raw: String?): String {
        return (raw ?: "")
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
    }

    fun currentIsoTimestamp(): String {
        return SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())
    }

    fun defaultDueDateIso(daysAhead: Int = 10): String {
        val millis = System.currentTimeMillis() + daysAhead * 86_400_000L
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
    }

    fun matchesYearMonth(dateIso: String?, createdAtMillis: Long, yearMonth: String): Boolean {
        if (!dateIso.isNullOrBlank() && dateIso.length >= 7 && dateIso[4] == '-') {
            return dateIso.startsWith(yearMonth)
        }
        val ym = SimpleDateFormat("yyyy-MM", Locale.US).format(Date(createdAtMillis))
        return ym == yearMonth
    }

    fun formatMonthLabel(yearMonth: String): String {
        return runCatching {
            val d = SimpleDateFormat("yyyy-MM", Locale.US).parse(yearMonth) ?: return yearMonth
            SimpleDateFormat("MMMM yyyy", Locale.US).format(d)
        }.getOrDefault(yearMonth)
    }

    fun writeTextToUri(context: Context, uri: Uri, content: String): Boolean {
        return runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: return false
            true
        }.getOrDefault(false)
    }

    fun buildMonthlyVatCsv(
        shop: ShopSettingsEntity,
        yearMonth: String,
        monthOrders: List<OrderEntity>,
        monthSales: List<RetailSaleEntity>,
        monthExpenses: List<ExpenseEntity>,
        paymentReport: PaymentModeReport? = null,
        monthCashSessions: List<CashSessionRecord> = emptyList()
    ): String {
        val bespokeNet = monthOrders.sumOf { it.netTotal }
        val bespokeVat = monthOrders.sumOf { it.vat }
        val bespokeGross = monthOrders.sumOf { it.grossTotal }
        val posNet = monthSales.sumOf { it.subtotal }
        val posVat = monthSales.sumOf { it.vat }
        val posGross = monthSales.sumOf { it.grossTotal }

        val totalOutputNet = bespokeNet + posNet
        val totalOutputVat = bespokeVat + posVat
        val totalOutputGross = bespokeGross + posGross

        val totalExpenses = monthExpenses.sumOf { it.amount }
        val inputVat = monthExpenses.sumOf { it.vatAmount }
        val netVatPayable = totalOutputVat - inputVat

        fun csv(v: Any?): String {
            val s = (v?.toString() ?: "").replace("\"", "\"\"")
            return "\"$s\""
        }
        fun num(v: Double): String = String.format(Locale.US, "%.2f", v)

        return buildString {
            append('\uFEFF')
            appendLine("${csv("AL KAFFAF CLOAKS - MONTHLY UAE 5% VAT REPORT")}")
            appendLine("${csv("Shop Name")},${csv(shop.name)},${csv("TRN")},${csv(shop.trn)}")
            appendLine("${csv("Period")},${csv(formatMonthLabel(yearMonth) + " ($yearMonth)")},${csv("Generated On")},${csv(formatDateTime(currentIsoTimestamp()))}")
            appendLine()
            appendLine("${csv("VAT RETURN SUMMARY (AED)")},${csv("Count")},${csv("Net Excl. VAT")},${csv("5% VAT")},${csv("Gross Total")}")
            appendLine("${csv("Bespoke Tailoring Orders")},${monthOrders.size},${num(bespokeNet)},${num(bespokeVat)},${num(bespokeGross)}")
            appendLine("${csv("POS Retail Sales")},${monthSales.size},${num(posNet)},${num(posVat)},${num(posGross)}")
            appendLine("${csv("TOTAL OUTPUT SALES & VAT")},${monthOrders.size + monthSales.size},${num(totalOutputNet)},${num(totalOutputVat)},${num(totalOutputGross)}")
            appendLine("${csv("Business Expenses & Input VAT")},${monthExpenses.size},${num(totalExpenses - inputVat)},${num(inputVat)},${num(totalExpenses)}")
            appendLine("${csv("NET VAT PAYABLE (Output - Input)")},,,,${num(netVatPayable)}")
            if (paymentReport != null) {
                appendLine()
                appendLine("${csv("PAYMENT MODE BREAKDOWN (CASH vs CARD vs BANK)")},${csv("Collected Inflow (AED)")},${csv("Expenses Paid (AED)")},${csv("Net (AED)")}")
                appendLine("${csv("Cash")},${num(paymentReport.cashInflow)},${num(paymentReport.cashExpenses)},${num(paymentReport.netCashInDrawer)}")
                appendLine("${csv("Card / POS Machine")},${num(paymentReport.cardInflow)},${num(paymentReport.cardExpenses)},${num(paymentReport.cardInflow - paymentReport.cardExpenses)}")
                appendLine("${csv("Bank Transfer")},${num(paymentReport.bankInflow)},${num(paymentReport.bankExpenses)},${num(paymentReport.bankInflow - paymentReport.bankExpenses)}")
                appendLine("${csv("TOTAL COLLECTED")},${num(paymentReport.totalSalesInflow)},${num(paymentReport.cashExpenses + paymentReport.cardExpenses + paymentReport.bankExpenses)},${num(paymentReport.totalSalesInflow - (paymentReport.cashExpenses + paymentReport.cardExpenses + paymentReport.bankExpenses))}")
            }
            if (monthCashSessions.isNotEmpty()) {
                appendLine()
                appendLine("${csv("CASH REGISTER SHIFTS (OPENING & CLOSING CASH)")}")
                appendLine("Date,Staff,Device,Status,Opening Cash (AED),Expected Cash (AED),Closing Cash (AED),Difference (AED),Notes")
                monthCashSessions.forEach { cs ->
                    appendLine("${csv(cs.dateIso)},${csv(cs.staffName)},${csv(cs.deviceName)},${csv(cs.status)},${num(cs.openingCash)},${num(cs.expectedCash)},${cs.closingCash?.let { num(it) } ?: "-"},${num(cs.difference)},${csv(cs.notes)}")
                }
            }
            appendLine()
            appendLine("${csv("BESPOKE ORDERS")}")
            appendLine("Invoice #,Date,Customer,Mobile,Net (AED),VAT 5% (AED),Gross (AED),Status")
            monthOrders.forEach { o ->
                appendLine("${csv(o.invoiceNo)},${csv(formatDateTime(o.dateIso, o.createdAtMillis))},${csv(o.customerName)},${csv(o.mobile)},${num(o.netTotal)},${num(o.vat)},${num(o.grossTotal)},${csv(o.status)}")
            }
            appendLine()
            appendLine("${csv("POS RETAIL SALES")}")
            appendLine("Receipt #,Date,Cashier,Payment Mode,Net (AED),VAT 5% (AED),Gross (AED)")
            monthSales.forEach { r ->
                appendLine("${csv(r.receiptNo)},${csv(formatDateTime(r.dateIso, r.createdAtMillis))},${csv(r.staff)},${csv(r.paymentMode)},${num(r.subtotal)},${num(r.vat)},${num(r.grossTotal)}")
            }
            appendLine()
            appendLine("${csv("EXPENSES")}")
            appendLine("Date,Title,Category,Payment Mode,Net (AED),Input VAT 5% (AED),Total (AED),Notes")
            monthExpenses.forEach { e ->
                appendLine("${csv(formatDateTime(e.dateIso, e.createdAtMillis))},${csv(e.title)},${csv(e.category)},${csv(e.paymentMode)},${num(e.amount - e.vatAmount)},${num(e.vatAmount)},${num(e.amount)},${csv(e.notes)}")
            }
        }
    }

    fun printMonthlyVatReport(
        context: Context,
        shop: ShopSettingsEntity,
        yearMonth: String,
        monthOrders: List<OrderEntity>,
        monthSales: List<RetailSaleEntity>,
        monthExpenses: List<ExpenseEntity>
    ) {
        val bespokeNet = monthOrders.sumOf { it.netTotal }
        val bespokeVat = monthOrders.sumOf { it.vat }
        val bespokeGross = monthOrders.sumOf { it.grossTotal }
        val posNet = monthSales.sumOf { it.subtotal }
        val posVat = monthSales.sumOf { it.vat }
        val posGross = monthSales.sumOf { it.grossTotal }
        val totalOutputVat = bespokeVat + posVat
        val totalExpenses = monthExpenses.sumOf { it.amount }
        val inputVat = monthExpenses.sumOf { it.vatAmount }
        val netVatPayable = totalOutputVat - inputVat
        val payReport = PaymentBreakdownCalculator.forMonth(context, yearMonth, monthOrders, monthSales, monthExpenses)
        val monthCashShifts = CashDrawerStore.getAllSessions(context).filter { it.dateIso.startsWith(yearMonth) }
        val cashRows = if (monthCashShifts.isEmpty()) {
            "<tr><td colspan=\"6\" style=\"padding:6px; text-align:center; color:#64748b;\">No cash register shifts logged in this month</td></tr>"
        } else {
            monthCashShifts.joinToString("") { cs ->
                "<tr style=\"border-top:1px solid #cbd5e1;\"><td style=\"padding:5px;\">${escapeHtml(cs.dateIso)}</td><td style=\"padding:5px;\">${escapeHtml(cs.staffName)} (${escapeHtml(cs.status)})</td><td style=\"padding:5px; text-align:right;\">${String.format(Locale.US, "%.2f", cs.openingCash)}</td><td style=\"padding:5px; text-align:right;\">${String.format(Locale.US, "%.2f", cs.expectedCash)}</td><td style=\"padding:5px; text-align:right;\"><b>${cs.closingCash?.let { String.format(Locale.US, "%.2f", it) } ?: "-"}</b></td><td style=\"padding:5px; text-align:right;\">${String.format(Locale.US, "%.2f", cs.difference)}</td></tr>"
            }
        }

        val logoTag = SketchAndImageUtils.shopLogoToDataUri(context, shop.logoPath)
            .takeIf { it.isNotEmpty() }
            ?.let { "<img src=\"$it\" style=\"max-height:92px; max-width:220px; object-fit:contain; margin-bottom:6px;\"><br>" }
            ?: ""

        val orderRows = if (monthOrders.isEmpty()) {
            "<tr><td colspan=\"6\" style=\"padding:6px; text-align:center; color:#64748b;\">No bespoke orders in this month</td></tr>"
        } else {
            monthOrders.joinToString("") { o ->
                "<tr style=\"border-top:1px solid #cbd5e1;\"><td style=\"padding:5px;\">#${escapeHtml(o.invoiceNo)}</td><td style=\"padding:5px;\">${escapeHtml(o.customerName)}</td><td style=\"padding:5px;\">${formatDateTime(o.dateIso, o.createdAtMillis)}</td><td style=\"padding:5px; text-align:right;\">${String.format(Locale.US, "%.2f", o.netTotal)}</td><td style=\"padding:5px; text-align:right;\">${String.format(Locale.US, "%.2f", o.vat)}</td><td style=\"padding:5px; text-align:right;\"><b>${String.format(Locale.US, "%.2f", o.grossTotal)}</b></td></tr>"
            }
        }

        val posRows = if (monthSales.isEmpty()) {
            "<tr><td colspan=\"6\" style=\"padding:6px; text-align:center; color:#64748b;\">No POS sales in this month</td></tr>"
        } else {
            monthSales.joinToString("") { r ->
                "<tr style=\"border-top:1px solid #cbd5e1;\"><td style=\"padding:5px;\">${escapeHtml(r.receiptNo)}</td><td style=\"padding:5px;\">${escapeHtml(r.paymentMode)}</td><td style=\"padding:5px;\">${formatDateTime(r.dateIso, r.createdAtMillis)}</td><td style=\"padding:5px; text-align:right;\">${String.format(Locale.US, "%.2f", r.subtotal)}</td><td style=\"padding:5px; text-align:right;\">${String.format(Locale.US, "%.2f", r.vat)}</td><td style=\"padding:5px; text-align:right;\"><b>${String.format(Locale.US, "%.2f", r.grossTotal)}</b></td></tr>"
            }
        }

        val expenseRows = if (monthExpenses.isEmpty()) {
            "<tr><td colspan=\"5\" style=\"padding:6px; text-align:center; color:#64748b;\">No expenses recorded in this month</td></tr>"
        } else {
            monthExpenses.joinToString("") { e ->
                "<tr style=\"border-top:1px solid #cbd5e1;\"><td style=\"padding:5px;\">${escapeHtml(e.title)}</td><td style=\"padding:5px;\">${escapeHtml(e.category)}</td><td style=\"padding:5px;\">${formatDateTime(e.dateIso, e.createdAtMillis)}</td><td style=\"padding:5px; text-align:right;\">${String.format(Locale.US, "%.2f", e.vatAmount)}</td><td style=\"padding:5px; text-align:right;\"><b>${String.format(Locale.US, "%.2f", e.amount)}</b></td></tr>"
            }
        }

        val html = wrapPrintHtml(
            title = "${shop.name} - VAT Report $yearMonth",
            pageCss = "@page { size: A4 portrait; margin: 10mm; }",
            body = """
                <div style="font-size:11.5px;">
                  <div style="text-align:center; border-bottom:2px solid #0f172a; padding-bottom:8px; margin-bottom:12px;">
                    $logoTag
                    <h2 style="margin:0; font-size:18px; font-weight:900;">${escapeHtml(shop.name)} — ${escapeHtml(shop.nameAr)}</h2>
                    <div style="font-size:10px; color:#475569;">TRN: ${escapeHtml(shop.trn)} | ${escapeHtml(shop.address)} | Tel: ${escapeHtml(shop.phone)}</div>
                    ${shop.onlineLine().takeIf { it.isNotEmpty() }?.let { "<div style=\"font-size:9.5px; color:#475569; margin-top:2px;\">${escapeHtml(it)}</div>" }.orEmpty()}
                    <div style="margin-top:6px; display:inline-block; background:#0f172a; color:#f3e5ab; font-weight:900; padding:3px 12px; border-radius:4px; font-size:12px;">
                      MONTHLY UAE 5% VAT REPORT — ${escapeHtml(formatMonthLabel(yearMonth).uppercase(Locale.US))}
                    </div>
                  </div>

                  <table style="width:100%; border-collapse:collapse; border:1px solid #cbd5e1; margin-bottom:12px;">
                    <thead>
                      <tr style="background:#f1f5f9;">
                        <th style="padding:6px; text-align:left;">Summary Category</th>
                        <th style="padding:6px; text-align:center;">Count</th>
                        <th style="padding:6px; text-align:right;">Net</th>
                        <th style="padding:6px; text-align:right;">VAT 5%</th>
                        <th style="padding:6px; text-align:right;">Total</th>
                      </tr>
                    </thead>
                    <tbody>
                      <tr style="border-top:1px solid #cbd5e1;"><td style="padding:6px;">Bespoke Orders (Output)</td><td style="text-align:center;">${monthOrders.size}</td><td style="text-align:right; padding:6px;">${String.format(Locale.US, "%,.2f", bespokeNet)}</td><td style="text-align:right; padding:6px;">${String.format(Locale.US, "%,.2f", bespokeVat)}</td><td style="text-align:right; padding:6px;"><b>${String.format(Locale.US, "%,.2f", bespokeGross)}</b></td></tr>
                      <tr style="border-top:1px solid #cbd5e1;"><td style="padding:6px;">POS Retail Sales (Output)</td><td style="text-align:center;">${monthSales.size}</td><td style="text-align:right; padding:6px;">${String.format(Locale.US, "%,.2f", posNet)}</td><td style="text-align:right; padding:6px;">${String.format(Locale.US, "%,.2f", posVat)}</td><td style="text-align:right; padding:6px;"><b>${String.format(Locale.US, "%,.2f", posGross)}</b></td></tr>
                      <tr style="border-top:1px solid #cbd5e1; background:#ecfdf5;"><td style="padding:6px;"><b>Total Output VAT Collected</b></td><td style="text-align:center;"><b>${monthOrders.size + monthSales.size}</b></td><td style="text-align:right; padding:6px;"><b>${String.format(Locale.US, "%,.2f", bespokeNet + posNet)}</b></td><td style="text-align:right; padding:6px;"><b>${String.format(Locale.US, "%,.2f", totalOutputVat)}</b></td><td style="text-align:right; padding:6px;"><b>${String.format(Locale.US, "%,.2f", bespokeGross + posGross)}</b></td></tr>
                      <tr style="border-top:1px solid #cbd5e1; background:#fef2f2;"><td style="padding:6px;">Business Expenses (Input VAT)</td><td style="text-align:center;">${monthExpenses.size}</td><td style="text-align:right; padding:6px;">${String.format(Locale.US, "%,.2f", totalExpenses - inputVat)}</td><td style="text-align:right; padding:6px;">${String.format(Locale.US, "%,.2f", inputVat)}</td><td style="text-align:right; padding:6px;">${String.format(Locale.US, "%,.2f", totalExpenses)}</td></tr>
                      <tr style="border-top:2px solid #0f172a; background:#fffbeb;"><td colspan="3" style="padding:8px; font-weight:900; font-size:13px;">NET VAT PAYABLE TO FTA (Output − Input)</td><td colspan="2" style="padding:8px; text-align:right; font-weight:900; font-size:14px; color:#b45309;">${UaeDirhamSymbol.htmlMoney(netVatPayable, "0.88em", "#b45309")}</td></tr>
                    </tbody>
                  </table>

                  <h4 style="margin:10px 0 4px 0;">Monthly Cash vs Card &amp; Bank Collections (${escapeHtml(formatMonthLabel(yearMonth))})</h4>
                  <table style="width:100%; border-collapse:collapse; border:1px solid #cbd5e1; font-size:10.5px; margin-bottom:10px;">
                    <thead><tr style="background:#f8fafc;"><th style="padding:5px; text-align:left;">Payment Mode</th><th style="padding:5px; text-align:right;">Sales Inflow</th><th style="padding:5px; text-align:right;">Expenses Out</th><th style="padding:5px; text-align:right;">Net</th></tr></thead>
                    <tbody>
                      <tr style="border-top:1px solid #cbd5e1;"><td style="padding:5px;">Cash</td><td style="padding:5px; text-align:right;">${String.format(Locale.US, "%,.2f", payReport.cashInflow)}</td><td style="padding:5px; text-align:right;">${String.format(Locale.US, "%,.2f", payReport.cashExpenses)}</td><td style="padding:5px; text-align:right;"><b>${String.format(Locale.US, "%,.2f", payReport.netCashInDrawer)}</b></td></tr>
                      <tr style="border-top:1px solid #cbd5e1;"><td style="padding:5px;">Card / POS Machine</td><td style="padding:5px; text-align:right;">${String.format(Locale.US, "%,.2f", payReport.cardInflow)}</td><td style="padding:5px; text-align:right;">${String.format(Locale.US, "%,.2f", payReport.cardExpenses)}</td><td style="padding:5px; text-align:right;"><b>${String.format(Locale.US, "%,.2f", payReport.cardInflow - payReport.cardExpenses)}</b></td></tr>
                      <tr style="border-top:1px solid #cbd5e1;"><td style="padding:5px;">Bank Transfer</td><td style="padding:5px; text-align:right;">${String.format(Locale.US, "%,.2f", payReport.bankInflow)}</td><td style="padding:5px; text-align:right;">${String.format(Locale.US, "%,.2f", payReport.bankExpenses)}</td><td style="padding:5px; text-align:right;"><b>${String.format(Locale.US, "%,.2f", payReport.bankInflow - payReport.bankExpenses)}</b></td></tr>
                      <tr style="border-top:1.5px solid #0f172a; background:#f8fafc;"><td style="padding:5px;"><b>Total Collections</b></td><td style="padding:5px; text-align:right;"><b>${String.format(Locale.US, "%,.2f", payReport.totalSalesInflow)}</b></td><td style="padding:5px; text-align:right;"><b>${String.format(Locale.US, "%,.2f", payReport.cashExpenses + payReport.cardExpenses + payReport.bankExpenses)}</b></td><td style="padding:5px; text-align:right;"><b>${String.format(Locale.US, "%,.2f", payReport.totalSalesInflow - (payReport.cashExpenses + payReport.cardExpenses + payReport.bankExpenses))}</b></td></tr>
                    </tbody>
                  </table>

                  <h4 style="margin:10px 0 4px 0;">Cash Register Opening &amp; Closing Shifts (${monthCashShifts.size})</h4>
                  <table style="width:100%; border-collapse:collapse; border:1px solid #cbd5e1; font-size:10.5px; margin-bottom:10px;">
                    <thead><tr style="background:#f8fafc;"><th style="padding:5px; text-align:left;">Date</th><th style="padding:5px; text-align:left;">Staff</th><th style="padding:5px; text-align:right;">Opening</th><th style="padding:5px; text-align:right;">Expected</th><th style="padding:5px; text-align:right;">Closing</th><th style="padding:5px; text-align:right;">Diff</th></tr></thead>
                    <tbody>$cashRows</tbody>
                  </table>

                  <h4 style="margin:10px 0 4px 0;">Bespoke Orders (${monthOrders.size})</h4>
                  <table style="width:100%; border-collapse:collapse; border:1px solid #cbd5e1; font-size:10.5px; margin-bottom:10px;">
                    <thead><tr style="background:#f8fafc;"><th style="padding:5px; text-align:left;">Invoice #</th><th style="padding:5px; text-align:left;">Customer</th><th style="padding:5px; text-align:left;">Date</th><th style="padding:5px; text-align:right;">Net</th><th style="padding:5px; text-align:right;">VAT</th><th style="padding:5px; text-align:right;">Gross</th></tr></thead>
                    <tbody>$orderRows</tbody>
                  </table>

                  <h4 style="margin:10px 0 4px 0;">POS Retail Sales (${monthSales.size})</h4>
                  <table style="width:100%; border-collapse:collapse; border:1px solid #cbd5e1; font-size:10.5px; margin-bottom:10px;">
                    <thead><tr style="background:#f8fafc;"><th style="padding:5px; text-align:left;">Receipt #</th><th style="padding:5px; text-align:left;">Pay Mode</th><th style="padding:5px; text-align:left;">Date</th><th style="padding:5px; text-align:right;">Net</th><th style="padding:5px; text-align:right;">VAT</th><th style="padding:5px; text-align:right;">Gross</th></tr></thead>
                    <tbody>$posRows</tbody>
                  </table>

                  <h4 style="margin:10px 0 4px 0;">Recorded Expenses (${monthExpenses.size})</h4>
                  <table style="width:100%; border-collapse:collapse; border:1px solid #cbd5e1; font-size:10.5px;">
                    <thead><tr style="background:#f8fafc;"><th style="padding:5px; text-align:left;">Title</th><th style="padding:5px; text-align:left;">Category</th><th style="padding:5px; text-align:left;">Date</th><th style="padding:5px; text-align:right;">Input VAT</th><th style="padding:5px; text-align:right;">Amount</th></tr></thead>
                    <tbody>$expenseRows</tbody>
                  </table>
                </div>
            """.trimIndent()
        )
        printHtml(context, "${shop.name} - VAT Report $yearMonth", html)
    }

    fun printWeeklyPendingReport(
        context: Context,
        shop: ShopSettingsEntity,
        items: List<WeeklyPendingOrderInfo>
    ) {
        val logoTag = SketchAndImageUtils.shopLogoToDataUri(context, shop.logoPath)
            .takeIf { it.isNotEmpty() }
            ?.let { "<img src=\"$it\" style=\"max-height:92px; max-width:220px; object-fit:contain; margin-bottom:6px;\"><br>" }
            ?: ""
        val totalBalance = items.sumOf { it.order.balanceDue.coerceAtLeast(0.0) }
        val rows = if (items.isEmpty()) {
            "<tr><td colspan=\"7\" style=\"padding:8px; text-align:center; color:#64748b;\">No 7+ days overdue or uncollected pending orders</td></tr>"
        } else {
            items.joinToString("") { info ->
                val o = info.order
                val remLabel = if (info.reminderCount == 0) {
                    "Not Reminded"
                } else {
                    "Sent #${info.reminderCount}"
                }
                "<tr style=\"border-top:1px solid #cbd5e1;\">" +
                    "<td style=\"padding:5px;\"><b>#${escapeHtml(o.invoiceNo)}</b></td>" +
                    "<td style=\"padding:5px;\">${escapeHtml(o.customerName)}<br><span style=\"font-size:9.5px;color:#475569;\">${escapeHtml(o.mobile)}</span></td>" +
                    "<td style=\"padding:5px;\">${escapeHtml(info.formattedDueDate)}</td>" +
                    "<td style=\"padding:5px; color:#b91c1c; font-weight:800;\">${info.weeksWaiting}W+ (${info.daysWaiting}d)</td>" +
                    "<td style=\"padding:5px;\">${escapeHtml(o.status)}</td>" +
                    "<td style=\"padding:5px; text-align:right; font-weight:800;\">${String.format(Locale.US, "%.2f", o.balanceDue.coerceAtLeast(0.0))}</td>" +
                    "<td style=\"padding:5px;\">$remLabel</td>" +
                    "</tr>"
            }
        }
        val html = wrapPrintHtml(
            title = "${shop.name} - 7+ Days Uncollected Report",
            pageCss = "@page { size: A4 portrait; margin: 10mm; }",
            body = """
                <div style="font-size:11.5px;">
                  <div style="text-align:center; border-bottom:2px solid #0f172a; padding-bottom:8px; margin-bottom:12px;">
                    $logoTag
                    <h2 style="margin:0; font-size:18px; font-weight:900;">${escapeHtml(shop.name)} — ${escapeHtml(shop.nameAr)}</h2>
                    <div style="font-size:10px; color:#475569;">${escapeHtml(shop.address)} | Tel: ${escapeHtml(shop.phone)} | TRN: ${escapeHtml(shop.trn)}</div>
                    ${shop.onlineLine().takeIf { it.isNotEmpty() }?.let { "<div style=\"font-size:9.5px; color:#475569; margin-top:2px;\">${escapeHtml(it)}</div>" }.orEmpty()}
                    <div style="margin-top:6px; display:inline-block; background:#991b1b; color:#fff; font-weight:900; padding:3px 12px; border-radius:4px; font-size:12px;">
                      UNCOLLECTED &amp; OVERDUE REPORT (7+ DAYS / 1+ WEEK)
                    </div>
                    <div style="font-size:10px; color:#475569; margin-top:4px;">Generated: ${formatDateTime(currentIsoTimestamp())} • Total Orders: ${items.size} • Outstanding Balance: ${UaeDirhamSymbol.htmlMoney(totalBalance, "0.88em", "#475569")}</div>
                  </div>
                  <table style="width:100%; border-collapse:collapse; border:1px solid #cbd5e1; font-size:10.5px;">
                    <thead>
                      <tr style="background:#f1f5f9;">
                        <th style="padding:5px; text-align:left;">Order #</th>
                        <th style="padding:5px; text-align:left;">Customer &amp; Mobile</th>
                        <th style="padding:5px; text-align:left;">Due Date</th>
                        <th style="padding:5px; text-align:left;">Overdue / Age</th>
                        <th style="padding:5px; text-align:left;">Status</th>
                        <th style="padding:5px; text-align:right;">Balance</th>
                        <th style="padding:5px; text-align:left;">WA Reminder</th>
                      </tr>
                    </thead>
                    <tbody>$rows</tbody>
                  </table>
                </div>
            """.trimIndent()
        )
        printHtml(context, "${shop.name} - 7+ Days Overdue Report", html)
    }

    fun printScannedQrBill(
        context: Context,
        shop: ShopSettingsEntity,
        bill: ScannedBillPdfData
    ) {
        val logoTag = SketchAndImageUtils.shopLogoToDataUri(context, shop.logoPath)
            .takeIf { it.isNotEmpty() }
            ?.let { "<img src=\"$it\" style=\"max-height:136px; max-width:280px; object-fit:contain; margin-bottom:6px;\"><br>" }
            ?: ""
        val badge = "TAX INVOICE"
        val itemsHtml = bill.itemsSummary.lines()
            .filter { it.isNotBlank() }
            .joinToString("") { line -> "<div style=\"padding:3px 0; border-bottom:1px solid #e2e8f0;\">${escapeHtml(line)}</div>" }
        val invBarcodeSvg = Code39Barcode.generateSvg(bill.billNo, 36)
        val statusLower = bill.statusLabel.lowercase(Locale.US)
        val isQrRefunded = statusLower.contains("refund")
        val isQrCancelled = statusLower.contains("cancel")
        val qrSealHtml = when {
            isQrRefunded -> """
                <div class="luxury-paid-seal">
                  <div class="seal-en seal-en-long">CANCELLED &amp; REFUNDED</div>
                  <div class="seal-ar">ملغي ومسترد</div>
                  <div class="seal-date">${escapeHtml(bill.dateTimeDisplay)}</div>
                </div>
            """.trimIndent()
            isQrCancelled -> """
                <div class="luxury-paid-seal">
                  <div class="seal-en">CANCELLED</div>
                  <div class="seal-ar">ملغي</div>
                  <div class="seal-date">${escapeHtml(bill.dateTimeDisplay)}</div>
                </div>
            """.trimIndent()
            else -> ""
        }
        val qrDisplayStatus = when {
            isQrRefunded -> "CANCELLED & REFUNDED (ملغي ومسترد)"
            isQrCancelled -> "CANCELLED (ملغي)"
            else -> bill.statusLabel
        }
        val html = wrapPrintHtml(
            title = "${bill.shopName.ifBlank { shop.name }} - #${bill.billNo}",
            pageCss = "@page { size: A4 portrait; margin: 10mm; }",
            body = """
                <div style="position:relative; max-width:460px; margin:0 auto; padding:8px;">
                  $qrSealHtml
                  <div style="text-align:center; border-bottom:2px solid #000; padding-bottom:8px; margin-bottom:10px;">
                    $logoTag
                    <h2 style="font-size:21px; font-weight:900; margin:0;">${escapeHtml(bill.shopName.ifBlank { shop.name })}</h2>
                    <div style="font-size:11px; font-weight:900; margin-top:4px; background:#000; color:#fff; display:inline-block; padding:2px 10px; border-radius:4px;">$badge #${escapeHtml(bill.billNo)}</div>
                  </div>
                  <div style="font-size:12px; line-height:1.6; margin-bottom:10px;">
                    ${if (bill.dateTimeDisplay.isNotBlank()) "<div><b>Bill Date:</b> ${escapeHtml(bill.dateTimeDisplay)}</div>" else ""}
                    ${if (bill.customerName.isNotBlank()) "<div><b>Customer:</b> ${escapeHtml(bill.customerName)}</div>" else ""}
                    ${if (bill.paymentMode.isNotBlank()) "<div><b>Payment:</b> ${escapeHtml(bill.paymentMode)}</div>" else ""}
                    ${if (qrDisplayStatus.isNotBlank()) "<div><b>Status:</b> ${if (isQrRefunded || isQrCancelled) "<b style=\"color:#dc2626;\">${escapeHtml(qrDisplayStatus)}</b>" else escapeHtml(qrDisplayStatus)}</div>" else ""}
                  </div>
                  ${if (itemsHtml.isNotBlank()) "<div style=\"font-size:12px; margin-bottom:10px;\"><b>Items:</b>$itemsHtml</div>" else ""}
                  <div style="border-top:2px solid #0f172a; padding-top:8px; font-size:15px; font-weight:900; display:flex; justify-content:space-between; align-items:baseline;">
                    <span>Total (Incl. 5% VAT)</span><span>${UaeDirhamSymbol.htmlMoney(bill.grossTotal)}</span>
                  </div>
                  <div style="text-align:center; margin-top:14px;">
                    <div style="max-width:240px; margin:0 auto;">$invBarcodeSvg</div>
                    <div style="font-family:monospace; font-size:10px; font-weight:800; letter-spacing:1.5px; margin-top:2px;">${escapeHtml(bill.billNo)}</div>
                  </div>
                </div>
            """.trimIndent()
        )
        printHtml(context, "AL_KAFFAF_CLOAKS_Bill_${bill.billNo}", html)
    }
}
