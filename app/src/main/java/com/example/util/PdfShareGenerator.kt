package com.example.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.BespokeAbayaItem
import com.example.data.DiscountUtils
import com.example.data.ExpenseEntity
import com.example.data.OrderEntity
import com.example.data.OrderStatus
import com.example.data.RetailCartItem
import com.example.data.RetailSaleEntity
import com.example.data.ShopSettingsEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.min

object PdfShareGenerator {
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 32f
    private const val CONTENT_W = PAGE_W - MARGIN * 2

    private fun sharedPdfDir(context: Context): File {
        val dir = File(context.cacheDir, "shared_pdfs").apply { mkdirs() }
        // Clean up files older than 24h to keep app cache lean
        val cutoff = System.currentTimeMillis() - 86_400_000L
        dir.listFiles()?.forEach { f ->
            if (f.lastModified() < cutoff) {
                runCatching { f.delete() }
            }
        }
        return dir
    }

    private fun safeFilePart(raw: String): String {
        return raw.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "Order" }
    }

    private fun loadLogoBitmap(context: Context, logoPath: String): Bitmap? {
        if (logoPath.isNotBlank()) {
            val f = File(logoPath)
            if (f.exists()) {
                BitmapFactory.decodeFile(f.absolutePath)?.let { return it }
            }
        }
        return runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.al_kaffaf_bill_logo)
        }.getOrNull()
    }

    private fun loadBitmapSafely(path: String): Bitmap? {
        if (path.isBlank()) return null
        val f = File(path)
        if (!f.exists()) return null
        return runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull()
    }

    private fun textPaint(
        size: Float,
        color: Int = Color.parseColor("#0F172A"),
        bold: Boolean = false,
        align: Paint.Align = Paint.Align.LEFT
    ): TextPaint {
        return TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
            textAlign = align
        }
    }

    /** Draws `[label] [DirhamSymbol] [amount]` right-aligned at [rightX] per official UAE guidelines. */
    private fun drawDirhamRightAligned(
        canvas: Canvas,
        labelPrefix: String,
        amount: Double,
        rightX: Float,
        topY: Float,
        paint: TextPaint,
        suffix: String = ""
    ): Float {
        val prevAlign = paint.textAlign
        paint.textAlign = Paint.Align.LEFT
        val amountStr = String.format(Locale.US, "%,.2f", amount) + suffix
        val fm = paint.fontMetrics
        val baseline = topY - fm.ascent
        val symSize = paint.textSize * 0.90f
        val symGap = symSize * 0.28f
        val amtW = paint.measureText(amountStr)
        val lblW = if (labelPrefix.isNotEmpty()) paint.measureText(labelPrefix) else 0f
        val amtX = rightX - amtW
        val symX = amtX - symGap - symSize
        val symTop = baseline - symSize * 0.88f
        if (labelPrefix.isNotEmpty()) {
            canvas.drawText(labelPrefix, symX - lblW, baseline, paint)
        }
        UaeDirhamSymbol.drawOnCanvas(canvas, symX, symTop, symSize, paint.color)
        canvas.drawText(amountStr, amtX, baseline, paint)
        paint.textAlign = prevAlign
        return (fm.descent - fm.ascent)
    }

    private fun drawMultilineText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        maxWidth: Int,
        paint: TextPaint,
        alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
    ): Float {
        if (text.isBlank() || maxWidth <= 0) return 0f
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, paint, maxWidth)
            .setAlignment(alignment)
            .setIncludePad(false)
            .setLineSpacing(2f, 1.05f)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return layout.height.toFloat()
    }

    private fun measureTextHeight(text: String, maxWidth: Int, paint: TextPaint): Float {
        if (text.isBlank() || maxWidth <= 0) return 0f
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, paint, maxWidth)
            .setIncludePad(false)
            .setLineSpacing(2f, 1.05f)
            .build()
        return layout.height.toFloat()
    }

    private fun drawPaidSeal(
        canvas: Canvas,
        stampDate: String,
        cx: Float,
        cy: Float,
        titleEn: String = "PAID",
        titleAr: String = "مدفوع بالكامل"
    ) {
        val isLong = titleEn.length > 12
        val halfW = if (isLong) 104f else 72f
        val halfH = 29f
        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(-15f)
        val rect = RectF(-halfW, -halfH, halfW, halfH)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(232, 254, 242, 242)
            style = Paint.Style.FILL
        }
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DC2626")
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        val innerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DC2626")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRoundRect(rect, 8f, 8f, fill)
        canvas.drawRoundRect(rect, 8f, 8f, border)
        canvas.drawRoundRect(RectF(-(halfW - 4f), -(halfH - 4f), halfW - 4f, halfH - 4f), 6f, 6f, innerBorder)

        val enPaint = textPaint(if (isLong) 11.5f else 15f, Color.parseColor("#DC2626"), bold = true, align = Paint.Align.CENTER)
        val arPaint = textPaint(if (isLong) 9.5f else 10.5f, Color.parseColor("#DC2626"), bold = true, align = Paint.Align.CENTER)
        val dtPaint = textPaint(7.5f, Color.parseColor("#991B1B"), bold = true, align = Paint.Align.CENTER)
        canvas.drawText(titleEn, 0f, -6f, enPaint)
        canvas.drawText(titleAr, 0f, 8f, arPaint)
        canvas.drawText(stampDate, 0f, 19f, dtPaint)
        canvas.restore()
    }

    private class PdfPageCursor(private val doc: PdfDocument) {
        private var pageNumber = 0
        private var currentPage: PdfDocument.Page? = null
        var canvas: Canvas = Canvas()
            private set
        var y: Float = MARGIN

        fun startNewPage() {
            finishCurrent()
            pageNumber++
            val info = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber).create()
            val page = doc.startPage(info)
            currentPage = page
            canvas = page.canvas
            canvas.drawColor(Color.WHITE)
            y = MARGIN
        }

        fun ensureSpace(neededHeight: Float, onNewPageHeader: (() -> Unit)? = null) {
            if (currentPage == null) {
                startNewPage()
                return
            }
            if (y + neededHeight > PAGE_H - MARGIN) {
                startNewPage()
                onNewPageHeader?.invoke()
            }
        }

        fun finishCurrent() {
            currentPage?.let { doc.finishPage(it) }
            currentPage = null
        }
    }

    private fun buildBespokePdfFile(
        appContext: Context,
        shop: ShopSettingsEntity,
        order: OrderEntity,
        abayas: List<BespokeAbayaItem>,
        tab: DocPrintTab,
        hidePrivateDetails: Boolean = false
    ): File {
        val doc = PdfDocument()
        val cursor = PdfPageCursor(doc)
        val logo = loadLogoBitmap(appContext, shop.logoPath)

        when (tab) {
            DocPrintTab.ALL -> {
                renderCustomerCopy(cursor, logo, shop, order, abayas)
                renderCuttingGatePass(cursor, logo, shop, order, abayas, hidePrivateDetails)
                renderDeliverySlip(cursor, logo, shop, order, abayas)
            }
            DocPrintTab.CUSTOMER -> renderCustomerCopy(cursor, logo, shop, order, abayas)
            DocPrintTab.KOT -> renderCuttingGatePass(cursor, logo, shop, order, abayas, hidePrivateDetails)
            DocPrintTab.DELIVERY -> renderDeliverySlip(cursor, logo, shop, order, abayas)
        }
        cursor.finishCurrent()

        val safeInv = safeFilePart(order.invoiceNo)
        val prefix = when (tab) {
            DocPrintTab.CUSTOMER -> "AL_KAFFAF_CLOAKS_Invoice"
            DocPrintTab.KOT -> "AL_KAFFAF_CLOAKS_CuttingMaster"
            DocPrintTab.DELIVERY -> "AL_KAFFAF_CLOAKS_DeliverySlip"
            DocPrintTab.ALL -> "AL_KAFFAF_CLOAKS_OrderPack"
        }
        val file = File(sharedPdfDir(appContext), "${prefix}_$safeInv.pdf")
        FileOutputStream(file).use { out ->
            doc.writeTo(out)
        }
        doc.close()
        logo?.recycle()
        return file
    }

    private fun buildPosPdfFile(
        appContext: Context,
        shop: ShopSettingsEntity,
        sale: RetailSaleEntity,
        items: List<RetailCartItem>
    ): File {
        val doc = PdfDocument()
        val cursor = PdfPageCursor(doc)
        val logo = loadLogoBitmap(appContext, shop.logoPath)
        renderPosReceipt(cursor, logo, shop, sale, items)
        cursor.finishCurrent()

        val file = File(sharedPdfDir(appContext), "AL_KAFFAF_CLOAKS_Receipt_${safeFilePart(sale.receiptNo)}.pdf")
        FileOutputStream(file).use { out ->
            doc.writeTo(out)
        }
        doc.close()
        logo?.recycle()
        return file
    }

    fun shareBespokePdfToWhatsApp(
        context: Context,
        shop: ShopSettingsEntity,
        order: OrderEntity,
        abayas: List<BespokeAbayaItem>,
        tab: DocPrintTab,
        hidePrivateDetails: Boolean = false
    ) {
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            val result = runCatching { buildBespokePdfFile(appContext, shop, order, abayas, tab, hidePrivateDetails) }
            withContext(Dispatchers.Main) {
                result.onSuccess { pdfFile ->
                    val caption = if (tab == DocPrintTab.KOT) {
                        if (hidePrivateDetails) {
                            "✂️ *${shop.name} — Tailor Workshop Gate Pass*\n" +
                                "Ticket: #${order.invoiceNo}\n" +
                                "Tailor Due: ${DueDateUtils.tailorDueDateIso(order.deliveryDate)}\n" +
                                "Assigned Pieces: ${abayas.size}"
                        } else {
                            "✂️ *${shop.name} — Cutting Master Gate Pass*\n" +
                                "Ticket: #${order.invoiceNo}\n" +
                                "Customer: ${order.customerName}\n" +
                                "Tailor Due: ${DueDateUtils.tailorDueDateIso(order.deliveryDate)}\n" +
                                "Pieces: ${abayas.size}"
                        }
                    } else {
                        AtelierPrintManager.buildBespokeWhatsAppMessage(shop, order)
                    }
                    launchWhatsAppPdfShare(context, pdfFile, caption)
                }.onFailure { err ->
                    Toast.makeText(
                        context,
                        "Could not generate PDF: ${err.message ?: "Error"}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    fun viewBespokePdf(
        context: Context,
        shop: ShopSettingsEntity,
        order: OrderEntity,
        abayas: List<BespokeAbayaItem>,
        tab: DocPrintTab,
        hidePrivateDetails: Boolean = false
    ) {
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            val result = runCatching { buildBespokePdfFile(appContext, shop, order, abayas, tab, hidePrivateDetails) }
            withContext(Dispatchers.Main) {
                result.onSuccess { pdfFile ->
                    launchPdfViewer(context, pdfFile, "Open Invoice #${order.invoiceNo} PDF")
                }.onFailure { err ->
                    Toast.makeText(
                        context,
                        "Could not generate PDF: ${err.message ?: "Error"}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    fun sharePosReceiptPdfToWhatsApp(
        context: Context,
        shop: ShopSettingsEntity,
        sale: RetailSaleEntity,
        items: List<RetailCartItem>
    ) {
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            val result = runCatching { buildPosPdfFile(appContext, shop, sale, items) }
            withContext(Dispatchers.Main) {
                result.onSuccess { pdfFile ->
                    launchWhatsAppPdfShare(
                        context,
                        pdfFile,
                        AtelierPrintManager.buildPosWhatsAppMessage(shop, sale)
                    )
                }.onFailure { err ->
                    Toast.makeText(
                        context,
                        "Could not generate Receipt PDF: ${err.message ?: "Error"}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    fun viewPosReceiptPdf(
        context: Context,
        shop: ShopSettingsEntity,
        sale: RetailSaleEntity,
        items: List<RetailCartItem>
    ) {
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            val result = runCatching { buildPosPdfFile(appContext, shop, sale, items) }
            withContext(Dispatchers.Main) {
                result.onSuccess { pdfFile ->
                    launchPdfViewer(context, pdfFile, "Open Receipt ${sale.receiptNo} PDF")
                }.onFailure { err ->
                    Toast.makeText(
                        context,
                        "Could not generate Receipt PDF: ${err.message ?: "Error"}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun launchPdfViewer(context: Context, pdfFile: File, title: String) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            clipData = ClipData.newRawUri(pdfFile.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        runCatching {
            val chooser = Intent.createChooser(viewIntent, title).apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (context !is android.app.Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(chooser)
        }.onFailure {
            Toast.makeText(context, "No PDF viewer app found to open this file.", Toast.LENGTH_LONG).show()
        }
    }

    private fun launchWhatsAppPdfShare(context: Context, pdfFile: File, caption: String) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )

        val baseIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            clipData = ClipData.newRawUri(pdfFile.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        val pm = context.packageManager
        val resolvedPackages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                baseIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(baseIntent, PackageManager.MATCH_DEFAULT_ONLY)
        }.mapNotNull { it.activityInfo?.packageName }.distinct()

        resolvedPackages.forEach { pkg ->
            runCatching {
                context.grantUriPermission(pkg, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }

        val whatsappPackages = resolvedPackages.filter {
            it == "com.whatsapp" || it == "com.whatsapp.w4b"
        }

        runCatching {
            if (whatsappPackages.size == 1) {
                baseIntent.setPackage(whatsappPackages.first())
                context.startActivity(baseIntent)
            } else {
                val chooser = Intent.createChooser(baseIntent, "Share PDF via WhatsApp").apply {
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    if (context !is android.app.Activity) {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                }
                context.startActivity(chooser)
            }
        }.onFailure {
            Toast.makeText(context, "Unable to open WhatsApp share sheet.", Toast.LENGTH_LONG).show()
        }
    }

    private fun drawShopHeader(
        cursor: PdfPageCursor,
        logo: Bitmap?,
        shop: ShopSettingsEntity,
        badgeText: String,
        badgeBgHex: String = "#0F172A",
        badgeTextHex: String = "#FFFFFF"
    ) {
        val c = cursor.canvas
        if (logo != null) {
            val maxH = 144f
            val ratio = (logo.width.toFloat() / logo.height.toFloat().coerceAtLeast(1f)).coerceIn(0.35f, 3.0f)
            val drawW = (maxH * ratio).coerceAtMost(260f)
            val drawH = drawW / ratio
            val left = (PAGE_W - drawW) / 2f
            c.drawBitmap(logo, null, RectF(left, cursor.y, left + drawW, cursor.y + drawH), Paint(Paint.FILTER_BITMAP_FLAG))
            cursor.y += drawH + 8f
        }
        val title = "${shop.name} — ${shop.nameAr}"
        cursor.y += drawMultilineText(
            c,
            title,
            MARGIN,
            cursor.y,
            CONTENT_W.toInt(),
            textPaint(19.5f, Color.parseColor("#0F172A"), bold = true),
            Layout.Alignment.ALIGN_CENTER
        ) + 2f
        val sub = "${shop.address} | Tel: ${shop.phone} | TRN: ${shop.trn}"
        cursor.y += drawMultilineText(
            c,
            sub,
            MARGIN,
            cursor.y,
            CONTENT_W.toInt(),
            textPaint(9.5f, Color.parseColor("#475569")),
            Layout.Alignment.ALIGN_CENTER
        ) + 2f
        val online = shop.onlineLine()
        if (online.isNotEmpty()) {
            cursor.y += drawMultilineText(
                c,
                online,
                MARGIN,
                cursor.y,
                CONTENT_W.toInt(),
                textPaint(9f, Color.parseColor("#334155"), bold = true),
                Layout.Alignment.ALIGN_CENTER
            ) + 4f
        } else {
            cursor.y += 4f
        }

        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(badgeBgHex) }
        val badgeW = 280f
        val badgeLeft = (PAGE_W - badgeW) / 2f
        c.drawRoundRect(RectF(badgeLeft, cursor.y, badgeLeft + badgeW, cursor.y + 20f), 4f, 4f, badgePaint)
        cursor.y += 4f
        drawMultilineText(
            c,
            badgeText,
            badgeLeft,
            cursor.y,
            badgeW.toInt(),
            textPaint(10f, Color.parseColor(badgeTextHex), bold = true),
            Layout.Alignment.ALIGN_CENTER
        )
        cursor.y += 22f

        val linePaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            strokeWidth = 1.6f
        }
        c.drawLine(MARGIN, cursor.y, PAGE_W - MARGIN, cursor.y, linePaint)
        cursor.y += 10f
    }

    private fun renderCustomerCopy(
        cursor: PdfPageCursor,
        logo: Bitmap?,
        shop: ShopSettingsEntity,
        order: OrderEntity,
        abayas: List<BespokeAbayaItem>
    ) {
        cursor.startNewPage()
        drawShopHeader(cursor, logo, shop, "TAX INVOICE")
        val isRefunded = OrderStatus.isClosedOut(order.status)
        val isPaid = !isRefunded && (order.balanceDue <= 0.0 || order.status == OrderStatus.DELIVERED)

        val c = cursor.canvas
        val leftText = "Customer: ${order.customerName}\nMobile: ${order.mobile}\nStylist: ${order.staff}"
        val rightText = "Invoice: #${order.invoiceNo}\nBill Date: ${AtelierPrintManager.formatDateTime(order.dateIso, order.createdAtMillis)}\nDue Date: ${order.deliveryDate}" +
            if (!order.deliveredDateIso.isNullOrBlank()) "\nDelivered: ${AtelierPrintManager.formatDateTime(order.deliveredDateIso)}" else ""

        val hL = drawMultilineText(c, leftText, MARGIN, cursor.y, (CONTENT_W * 0.50f).toInt(), textPaint(11f, bold = false))
        val hR = drawMultilineText(
            c,
            rightText,
            MARGIN + CONTENT_W * 0.50f,
            cursor.y,
            (CONTENT_W * 0.50f).toInt(),
            textPaint(10.5f, bold = true),
            Layout.Alignment.ALIGN_OPPOSITE
        )
        cursor.y += maxOf(hL, hR) + 12f

        // Table Header
        val headerBg = Paint().apply { color = Color.parseColor("#F1F5F9") }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        c.drawRect(MARGIN, cursor.y, PAGE_W - MARGIN, cursor.y + 22f, headerBg)
        c.drawRect(MARGIN, cursor.y, PAGE_W - MARGIN, cursor.y + 22f, borderPaint)
        val thPaint = textPaint(10.5f, Color.parseColor("#0F172A"), bold = true)
        drawMultilineText(c, "Model & Description", MARGIN + 8f, cursor.y + 5f, 340, thPaint)
        drawMultilineText(c, "Qty", MARGIN + 355f, cursor.y + 5f, 55, thPaint, Layout.Alignment.ALIGN_CENTER)
        drawMultilineText(c, "Price", MARGIN + 415f, cursor.y + 5f, 108, thPaint, Layout.Alignment.ALIGN_OPPOSITE)
        cursor.y += 22f

        val cellPaint = textPaint(10.5f, Color.parseColor("#0F172A"))
        val pricePaint = textPaint(10.5f, Color.parseColor("#0F172A"), bold = true)
        abayas.forEachIndexed { idx, ab ->
            val clothSummary = buildList {
                if (ab.fabric.isNotBlank()) add(ab.fabric)
                if (ab.bottomFabric.isNotBlank()) add("Bottom: ${ab.bottomFabric}")
                if (ab.sheilaFabric.isNotBlank()) add("Shawl: ${ab.sheilaFabric}")
            }.joinToString(" | ")
            val desc = "[${ab.modelNumber}] Abaya #${idx + 1} — $clothSummary"
            val rowH = maxOf(22f, measureTextHeight(desc, 336, cellPaint) + 10f)
            cursor.ensureSpace(rowH + 60f) {
                drawShopHeader(cursor, logo, shop, "TAX INVOICE — #${order.invoiceNo} (CONT.)")
            }
            val pageC = cursor.canvas
            pageC.drawRect(MARGIN, cursor.y, PAGE_W - MARGIN, cursor.y + rowH, borderPaint)
            drawMultilineText(pageC, desc, MARGIN + 8f, cursor.y + 5f, 336, cellPaint)
            drawMultilineText(pageC, "1", MARGIN + 355f, cursor.y + 5f, 55, cellPaint, Layout.Alignment.ALIGN_CENTER)
            drawMultilineText(
                pageC,
                String.format(Locale.US, "%.2f", ab.price),
                MARGIN + 415f,
                cursor.y + 5f,
                108,
                pricePaint,
                Layout.Alignment.ALIGN_OPPOSITE
            )
            cursor.y += rowH
        }

        cursor.y += 14f
        cursor.ensureSpace(120f)
        val totCanvas = cursor.canvas
        val rightEdge = PAGE_W - MARGIN
        val rightColX = MARGIN + CONTENT_W * 0.45f
        val normalTot = textPaint(11f, Color.parseColor("#334155"))
        if (order.discountAmount > 0.0) {
            val discPaint = textPaint(11f, Color.parseColor("#DC2626"), bold = true)
            cursor.y += drawDirhamRightAligned(totCanvas, "Subtotal: ", order.grossTotal + order.discountAmount, rightEdge, cursor.y, normalTot) + 3f
            cursor.y += drawDirhamRightAligned(totCanvas, "${DiscountUtils.label(order.discountType, order.discountValue)}: -", order.discountAmount, rightEdge, cursor.y, discPaint) + 3f
        }
        cursor.y += drawDirhamRightAligned(totCanvas, "Order Total (Incl. 5% VAT): ", order.grossTotal, rightEdge, cursor.y, normalTot) + 3f
        cursor.y += drawDirhamRightAligned(totCanvas, "Included 5% UAE VAT: ", order.vat, rightEdge, cursor.y, normalTot) + 3f
        cursor.y += drawDirhamRightAligned(totCanvas, "Taxable Net (Excl. VAT): ", order.netTotal, rightEdge, cursor.y, normalTot) + 7f
        totCanvas.drawLine(rightColX + 40f, cursor.y, rightEdge, cursor.y, Paint().apply {
            color = Color.parseColor("#0F172A")
            strokeWidth = 1.2f
        })
        cursor.y += 6f
        cursor.y += drawDirhamRightAligned(
            totCanvas,
            "Total Payable: ",
            order.grossTotal,
            rightEdge,
            cursor.y,
            textPaint(13f, Color.parseColor("#0F172A"), bold = true)
        ) + 4f
        cursor.y += drawDirhamRightAligned(totCanvas, "Advance Paid: ", order.advancePaid, rightEdge, cursor.y, normalTot) + 4f
        val balPaintPdf = textPaint(13f, Color.parseColor(if (isPaid) "#047857" else "#DC2626"), bold = true)
        val isCancelled = OrderStatus.isCancelled(order.status)
        val balSuffix = when {
            isCancelled -> " (CANCELLED)"
            isRefunded -> " (CANCELLED & REFUNDED)"
            isPaid -> " (FULLY PAID)"
            else -> ""
        }
        val balVal = if (isRefunded || isPaid) 0.0 else order.balanceDue
        cursor.y += drawDirhamRightAligned(totCanvas, "Balance Due: ", balVal, rightEdge, cursor.y, balPaintPdf, suffix = balSuffix) + 12f

        if (isCancelled) {
            drawPaidSeal(
                totCanvas,
                AtelierPrintManager.formatDateTime(order.refundedDateIso ?: order.dateIso, order.createdAtMillis),
                MARGIN + 110f,
                cursor.y - 45f,
                titleEn = "CANCELLED",
                titleAr = "ملغي"
            )
        } else if (isRefunded) {
            drawPaidSeal(
                totCanvas,
                AtelierPrintManager.formatDateTime(order.refundedDateIso ?: order.dateIso, order.createdAtMillis),
                MARGIN + 115f,
                cursor.y - 45f,
                titleEn = "CANCELLED & REFUNDED",
                titleAr = "ملغي ومسترد"
            )
        } else if (isPaid) {
            drawPaidSeal(
                totCanvas,
                AtelierPrintManager.formatDateTime(order.deliveredDateIso ?: order.dateIso, order.createdAtMillis),
                MARGIN + 100f,
                cursor.y - 45f
            )
        }

        cursor.y += 10f
        cursor.ensureSpace(120f)
        val fc = cursor.canvas
        val dashPaint = Paint().apply {
            color = Color.parseColor("#94A3B8")
            strokeWidth = 1f
            pathEffect = DashPathEffect(floatArrayOf(5f, 5f), 0f)
        }
        fc.drawLine(MARGIN, cursor.y, PAGE_W - MARGIN, cursor.y, dashPaint)
        cursor.y += 12f
        val footerTop = cursor.y
        Code39Barcode.drawOnCanvas(
            canvas = fc,
            raw = order.invoiceNo,
            left = MARGIN,
            top = footerTop + 8f,
            width = 200f,
            height = 36f
        )
        drawMultilineText(
            fc,
            order.invoiceNo,
            MARGIN,
            footerTop + 48f,
            200,
            textPaint(10f, Color.parseColor("#0F172A"), bold = true),
            Layout.Alignment.ALIGN_CENTER
        )
        val qrSize = 108f
        val qrLeft = PAGE_W - MARGIN - qrSize
        val bespokeQrUrl = QrCodeGenerator.buildBespokeBillQrUrl(shop, order, abayas)
        QrCodeGenerator.drawOnCanvas(fc, bespokeQrUrl, qrLeft, footerTop, qrSize)
        drawMultilineText(
            fc,
            "Scan QR for Bill PDF",
            qrLeft - 12f,
            footerTop + qrSize + 4f,
            (qrSize + 24f).toInt(),
            textPaint(8.5f, Color.parseColor("#475569"), bold = true),
            Layout.Alignment.ALIGN_CENTER
        )
        cursor.y = footerTop + qrSize + 20f
    }

    private fun renderCuttingGatePass(
        cursor: PdfPageCursor,
        logo: Bitmap?,
        shop: ShopSettingsEntity,
        order: OrderEntity,
        abayas: List<BespokeAbayaItem>,
        hidePrivateDetails: Boolean = false
    ) {
        cursor.startNewPage()
        fun drawKotHeader() {
            val c = cursor.canvas
            val titleX = if (logo != null) {
                val maxH = 60f
                val ratio = (logo.width.toFloat() / logo.height.toFloat().coerceAtLeast(1f)).coerceIn(0.35f, 2.5f)
                val drawW = (maxH * ratio).coerceAtMost(100f)
                val drawH = drawW / ratio
                c.drawBitmap(logo, null, RectF(MARGIN, cursor.y, MARGIN + drawW, cursor.y + drawH), Paint(Paint.FILTER_BITMAP_FLAG))
                MARGIN + drawW + 10f
            } else MARGIN
            drawMultilineText(
                c,
                "${shop.name} — CUTTING MASTER GATE PASS",
                titleX,
                cursor.y + 2f,
                310,
                textPaint(13.5f, Color.parseColor("#0F172A"), bold = true)
            )
            drawMultilineText(
                c,
                "بطاقة الورشة والقص • ZERO CUSTOMER PRICES",
                titleX,
                cursor.y + 20f,
                310,
                textPaint(10f, Color.parseColor("#475569"), bold = true)
            )
            drawMultilineText(
                c,
                "Invoice: #${order.invoiceNo}\nOrdered: ${AtelierPrintManager.formatDateTime(order.dateIso, order.createdAtMillis)}\nTailor Due: ${DueDateUtils.tailorDueDateIso(order.deliveryDate)}\nStylist: ${order.staff}",
                PAGE_W - MARGIN - 195f,
                cursor.y,
                195,
                textPaint(9.5f, Color.parseColor("#0F172A"), bold = true),
                Layout.Alignment.ALIGN_OPPOSITE
            )
            cursor.y += 56f
            c.drawLine(MARGIN, cursor.y, PAGE_W - MARGIN, cursor.y, Paint().apply {
                color = Color.parseColor("#0F172A")
                strokeWidth = 1.6f
            })
            cursor.y += 8f

            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F1F5F9") }
            c.drawRoundRect(RectF(MARGIN, cursor.y, PAGE_W - MARGIN, cursor.y + 24f), 5f, 5f, barPaint)
            drawMultilineText(
                c,
                if (hidePrivateDetails) {
                    "Assigned Pieces: ${abayas.size} • Tailor Workshop Copy (No Prices / No Phone)"
                } else {
                    "Customer: ${order.customerName} (${order.mobile}) • Total Pieces: ${abayas.size}"
                },
                MARGIN + 10f,
                cursor.y + 6f,
                (CONTENT_W - 20f).toInt(),
                textPaint(11f, Color.parseColor("#0F172A"), bold = true)
            )
            cursor.y += 34f
        }

        drawKotHeader()

        if (abayas.isEmpty()) {
            drawMultilineText(
                cursor.canvas,
                "No individual piece details available on this legacy cloud entry.",
                MARGIN,
                cursor.y,
                CONTENT_W.toInt(),
                textPaint(11f, Color.parseColor("#64748B"))
            )
            return
        }

        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            style = Paint.Style.STROKE
            strokeWidth = 1.3f
        }
        val pillBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E2E8F0") }
        val cellHeaderBg = Paint().apply { color = Color.parseColor("#F8FAFC") }
        val gridBorder = Paint().apply {
            color = Color.parseColor("#94A3B8")
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        val imgBorder = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val innerW = (CONTENT_W - 20f).toInt()
        val notesPaint = textPaint(10f, Color.parseColor("#1E293B"))

        abayas.forEachIndexed { idx, ab ->
            val shawlFlags = listOfNotNull(
                if (ab.shawlSadaWork) "Sada Work" else null,
                if (ab.shawlWorkSide) "Work Side" else null
            ).joinToString(" • ")
            val infoLine = buildString {
                val pantTxt = ab.m.pantSummary()
                if (pantTxt.isNotEmpty()) append("Pant Sizes: $pantTxt\n")
                val extraTxt = ab.m.extraSummary()
                if (extraTxt.isNotEmpty()) append("Additional Sizes: $extraTxt\n")
                if (ab.bottomFabric.isNotBlank()) append("Bottom/Pant Cloth: ${ab.bottomFabric}\n")
                append("Sheila: ${ab.sheilaLength} × ${ab.sheilaWidth}")
                if (ab.sheilaFabric.isNotBlank()) append(" • Shawl Cloth: ${ab.sheilaFabric}")
                if (ab.sheilaCustom.isNotBlank()) append(" • Custom: ${ab.sheilaCustom}")
                if (shawlFlags.isNotBlank()) append(" ($shawlFlags)")
                if (ab.workTags.isNotEmpty()) append("\nWork Ticks: ${ab.workTags.joinToString(", ")}")
                if (ab.drawingNotes.isNotBlank()) append("\nDrawing Notes: ${ab.drawingNotes}")
                if (ab.notes.isNotBlank()) append("\nNotes: ${ab.notes}")
            }
            val notesH = measureTextHeight(infoLine, innerW, notesPaint)

            val additionalImgs = ab.additionalPhotoPaths.mapIndexedNotNull { pIdx, ap ->
                val bmp = loadBitmapSafely(ap)
                if (bmp != null) "Add-On Photo ${pIdx + 1}" to bmp else null
            }
            val imgs = (listOf(
                "1. Model Photo" to loadBitmapSafely(ab.photoPath),
                "2. PNG Sketch" to loadBitmapSafely(ab.modelSketchPath),
                "3. Extra Chart" to loadBitmapSafely(ab.extraChartPath),
                "4. Shawl Drawing" to loadBitmapSafely(ab.shawlSketchPath),
                "5. Work Photo" to loadBitmapSafely(ab.workPhotoPath)
            ).filter { it.second != null }) + additionalImgs

            val headerBlockH = 24f + 8f + 40f + 8f + notesH + 14f
            cursor.ensureSpace(headerBlockH) { drawKotHeader() }

            val c = cursor.canvas
            val top = cursor.y
            val headerRect = RectF(MARGIN, top, PAGE_W - MARGIN, top + headerBlockH)
            c.drawRoundRect(headerRect, 8f, 8f, cardBgPaint)
            c.drawRoundRect(headerRect, 8f, 8f, cardBorderPaint)

            var cy = top + 8f
            val pillRect = RectF(MARGIN + 8f, cy, PAGE_W - MARGIN - 8f, cy + 22f)
            c.drawRoundRect(pillRect, 4f, 4f, pillBgPaint)
            drawMultilineText(
                c,
                "Piece #${idx + 1} • MODEL: ${ab.modelNumber} (${ab.fabric})",
                MARGIN + 14f,
                cy + 5f,
                (innerW * 0.60f).toInt(),
                textPaint(10.5f, Color.parseColor("#0F172A"), bold = true)
            )
            val wagePaint = textPaint(10.5f, Color.parseColor("#0F172A"), bold = true)
            val rightWageX = PAGE_W - MARGIN - 14f
            if (hidePrivateDetails) {
                val tTxt = ab.assignedTailor.ifBlank { "Tailor" }
                val tw = wagePaint.measureText(tTxt)
                c.drawText(tTxt, rightWageX - tw, cy + 5f - wagePaint.ascent(), wagePaint)
            } else {
                val wageAmt = "${ab.tailorPieceRate.toInt()}"
                val wagePrefix = "${ab.assignedTailor} | Wage: "
                val wageAmtW = wagePaint.measureText(wageAmt)
                val wageSymSize = wagePaint.textSize * 0.90f
                val wageGap = wageSymSize * 0.28f
                val wagePrefixW = wagePaint.measureText(wagePrefix)
                val wageAmtX = rightWageX - wageAmtW
                val wageSymX = wageAmtX - wageGap - wageSymSize
                val wageBaseY = cy + 5f - wagePaint.ascent()
                c.drawText(wagePrefix, wageSymX - wagePrefixW, wageBaseY, wagePaint)
                UaeDirhamSymbol.drawOnCanvas(c, wageSymX, cy + 5f + wagePaint.textSize * 0.10f, wageSymSize, Color.parseColor("#0F172A"))
                c.drawText(wageAmt, wageAmtX, wageBaseY, wagePaint)
            }
            cy += 28f

            // Exact 9-Column UAE Measurement Grid (1-8 + Blank Box)
            val headers = listOf("1.FullLen", "2.SlvLen", "3.Regal", "4.SlvOpen", "5.Chest", "6.Hip", "7.Bottom", "8.Neck", ab.m.ninthHeaderLabel())
            val values = listOf(
                ab.m.length,
                ab.m.sleeve,
                ab.m.armhole,
                ab.m.sleeveEnd,
                ab.m.chest,
                ab.m.hip,
                ab.m.tapClose.ifBlank { "-" },
                ab.m.neckShoulder,
                ab.m.customBox
            )
            val tableLeft = MARGIN + 10f
            val colW = (CONTENT_W - 20f) / 9f
            c.drawRect(tableLeft, cy, tableLeft + colW * 9f, cy + 16f, cellHeaderBg)
            headers.forEachIndexed { colIdx, hTitle ->
                val x0 = tableLeft + colIdx * colW
                c.drawRect(x0, cy, x0 + colW, cy + 16f, gridBorder)
                c.drawRect(x0, cy + 16f, x0 + colW, cy + 36f, gridBorder)
                drawMultilineText(
                    c,
                    hTitle,
                    x0 + 2f,
                    cy + 3f,
                    (colW - 4f).toInt(),
                    textPaint(7.5f, Color.parseColor("#475569"), bold = true),
                    Layout.Alignment.ALIGN_CENTER
                )
                drawMultilineText(
                    c,
                    values[colIdx],
                    x0 + 2f,
                    cy + 20f,
                    (colW - 4f).toInt(),
                    textPaint(10.5f, Color.parseColor("#0F172A"), bold = true),
                    Layout.Alignment.ALIGN_CENTER
                )
            }
            cy += 42f

            drawMultilineText(c, infoLine, MARGIN + 10f, cy, innerW, notesPaint)
            cursor.y = top + headerBlockH + 8f

            if (imgs.isNotEmpty()) {
                val isSingle = imgs.size == 1
                val boxW = if (isSingle) CONTENT_W else (CONTENT_W - 12f) / 2f
                val boxH = if (isSingle) 340f else 245f
                val rowBlockH = boxH + 22f
                imgs.chunked(2).forEach { rowImgs ->
                    cursor.ensureSpace(rowBlockH + 8f) { drawKotHeader() }
                    val rc = cursor.canvas
                    val ry = cursor.y
                    rowImgs.forEachIndexed { colIdx, (label, bmp) ->
                        val bx = if (isSingle) MARGIN else MARGIN + colIdx * (boxW + 12f)
                        drawMultilineText(
                            rc,
                            "Piece #${idx + 1} • $label",
                            bx + 4f,
                            ry,
                            (boxW - 8f).toInt(),
                            textPaint(10f, Color.parseColor("#1E293B"), bold = true)
                        )
                        val imgTop = ry + 15f
                        val dstRect = RectF(bx, imgTop, bx + boxW, imgTop + boxH)
                        rc.drawRect(dstRect, Paint().apply { color = Color.WHITE })
                        bmp?.let { b ->
                            val scale = min((boxW - 8f) / b.width.coerceAtLeast(1), (boxH - 8f) / b.height.coerceAtLeast(1))
                            val dw = b.width * scale
                            val dh = b.height * scale
                            val ox = bx + (boxW - dw) / 2f
                            val oy = imgTop + (boxH - dh) / 2f
                            rc.drawBitmap(b, null, RectF(ox, oy, ox + dw, oy + dh), Paint(Paint.FILTER_BITMAP_FLAG))
                            b.recycle()
                        }
                        rc.drawRect(dstRect, imgBorder)
                    }
                    cursor.y = ry + rowBlockH + 8f
                }
            }

            cursor.y += 6f
        }
    }

    private fun renderDeliverySlip(
        cursor: PdfPageCursor,
        logo: Bitmap?,
        shop: ShopSettingsEntity,
        order: OrderEntity,
        abayas: List<BespokeAbayaItem> = emptyList()
    ) {
        cursor.startNewPage()
        drawShopHeader(cursor, logo, shop, "DELIVERY TIME SLIP • إيصال التسليم")
        val isRefunded = OrderStatus.isClosedOut(order.status)
        val isPaid = !isRefunded && (order.balanceDue <= 0.0 || order.status == OrderStatus.DELIVERED)
        val c = cursor.canvas

        val hL = drawMultilineText(
            c,
            "Invoice: #${order.invoiceNo}\nBill Date: ${AtelierPrintManager.formatDateTime(order.dateIso, order.createdAtMillis)}\nCustomer: ${order.customerName}\nMobile: ${order.mobile}",
            MARGIN,
            cursor.y,
            (CONTENT_W * 0.54f).toInt(),
            textPaint(11f, bold = false)
        )
        val hR = drawMultilineText(
            c,
            "Scheduled Due: ${order.deliveryDate}\nStatus: ${order.status}" +
                if (!order.deliveredDateIso.isNullOrBlank()) "\nDelivered: ${AtelierPrintManager.formatDateTime(order.deliveredDateIso)}" else "",
            MARGIN + CONTENT_W * 0.54f,
            cursor.y,
            (CONTENT_W * 0.46f).toInt(),
            textPaint(11f, bold = true),
            Layout.Alignment.ALIGN_OPPOSITE
        )
        cursor.y += maxOf(hL, hR) + 16f

        val boxColor = Color.parseColor(if (isPaid) "#ECFDF5" else "#FEF2F2")
        val strokeColor = Color.parseColor(if (isPaid) "#059669" else "#DC2626")
        val boxRect = RectF(MARGIN, cursor.y, PAGE_W - MARGIN, cursor.y + 104f)
        c.drawRoundRect(boxRect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = boxColor })
        c.drawRoundRect(boxRect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = strokeColor
            style = Paint.Style.STROKE
            strokeWidth = 2f
        })

        var by = cursor.y + 12f
        val lblPaint = textPaint(11.5f, Color.parseColor("#1E293B"))
        val valPaint = textPaint(11.5f, Color.parseColor("#0F172A"), bold = true)
        drawMultilineText(c, "Gross Total (Inc. 5% VAT):", MARGIN + 14f, by, 260, lblPaint)
        drawDirhamRightAligned(c, "", order.grossTotal, PAGE_W - MARGIN - 15f, by, valPaint)
        by += 20f
        drawMultilineText(c, "Advance Collected:", MARGIN + 14f, by, 260, lblPaint)
        drawDirhamRightAligned(c, "", order.advancePaid, PAGE_W - MARGIN - 15f, by, valPaint)
        by += 20f
        val dash = Paint().apply {
            color = Color.parseColor("#64748B")
            strokeWidth = 1f
            pathEffect = DashPathEffect(floatArrayOf(5f, 5f), 0f)
        }
        c.drawLine(MARGIN + 14f, by, PAGE_W - MARGIN - 14f, by, dash)
        by += 10f
        val balPaint = textPaint(14f, strokeColor, bold = true)
        drawMultilineText(c, "BALANCE TO COLLECT:", MARGIN + 14f, by, 240, balPaint)
        val isCancelled = OrderStatus.isCancelled(order.status)
        drawDirhamRightAligned(
            c,
            "",
            if (isRefunded || isPaid) 0.0 else order.balanceDue,
            PAGE_W - MARGIN - 15f,
            by,
            balPaint,
            suffix = when {
                isCancelled -> " (CANCELLED)"
                isRefunded -> " (CANCELLED & REFUNDED)"
                isPaid -> " (PAID)"
                else -> ""
            }
        )

        cursor.y += 140f
        val sigLine = Paint().apply {
            color = Color.parseColor("#0F172A")
            strokeWidth = 1f
        }
        c.drawLine(MARGIN, cursor.y, MARGIN + CONTENT_W * 0.42f, cursor.y, sigLine)
        c.drawLine(PAGE_W - MARGIN - CONTENT_W * 0.42f, cursor.y, PAGE_W - MARGIN, cursor.y, sigLine)
        drawMultilineText(c, "Customer Signature / توقيع العميل", MARGIN, cursor.y + 6f, (CONTENT_W * 0.42f).toInt(), textPaint(10f), Layout.Alignment.ALIGN_CENTER)
        drawMultilineText(c, "Staff Signature / توقيع الموظف", PAGE_W - MARGIN - CONTENT_W * 0.42f, cursor.y + 6f, (CONTENT_W * 0.42f).toInt(), textPaint(10f), Layout.Alignment.ALIGN_CENTER)

        if (isCancelled) {
            drawPaidSeal(
                c,
                AtelierPrintManager.formatDateTime(order.refundedDateIso ?: order.dateIso, order.createdAtMillis),
                PAGE_W - MARGIN - 105f,
                cursor.y - 60f,
                titleEn = "CANCELLED",
                titleAr = "ملغي"
            )
        } else if (isRefunded) {
            drawPaidSeal(
                c,
                AtelierPrintManager.formatDateTime(order.refundedDateIso ?: order.dateIso, order.createdAtMillis),
                PAGE_W - MARGIN - 115f,
                cursor.y - 60f,
                titleEn = "CANCELLED & REFUNDED",
                titleAr = "ملغي ومسترد"
            )
        } else if (isPaid) {
            drawPaidSeal(
                c,
                AtelierPrintManager.formatDateTime(order.deliveredDateIso ?: order.dateIso, order.createdAtMillis),
                PAGE_W - MARGIN - 95f,
                cursor.y - 60f
            )
        }

        cursor.y += 32f
        cursor.ensureSpace(120f)
        val fc = cursor.canvas
        fc.drawLine(MARGIN, cursor.y, PAGE_W - MARGIN, cursor.y, dash)
        cursor.y += 12f
        val footerTop = cursor.y
        Code39Barcode.drawOnCanvas(
            canvas = fc,
            raw = order.invoiceNo,
            left = MARGIN,
            top = footerTop + 8f,
            width = 200f,
            height = 36f
        )
        drawMultilineText(
            fc,
            order.invoiceNo,
            MARGIN,
            footerTop + 48f,
            200,
            textPaint(10f, Color.parseColor("#0F172A"), bold = true),
            Layout.Alignment.ALIGN_CENTER
        )
        val qrSize = 108f
        val qrLeft = PAGE_W - MARGIN - qrSize
        val bespokeQrUrl = QrCodeGenerator.buildBespokeBillQrUrl(shop, order, abayas)
        QrCodeGenerator.drawOnCanvas(fc, bespokeQrUrl, qrLeft, footerTop, qrSize)
        drawMultilineText(
            fc,
            "Scan QR for Bill PDF",
            qrLeft - 12f,
            footerTop + qrSize + 4f,
            (qrSize + 24f).toInt(),
            textPaint(8.5f, Color.parseColor("#475569"), bold = true),
            Layout.Alignment.ALIGN_CENTER
        )
        cursor.y = footerTop + qrSize + 20f
    }

    private fun renderPosReceipt(
        cursor: PdfPageCursor,
        logo: Bitmap?,
        shop: ShopSettingsEntity,
        sale: RetailSaleEntity,
        items: List<RetailCartItem>
    ) {
        cursor.startNewPage()
        val isHeaderRefunded = sale.status.equals("Refunded", ignoreCase = true)
        drawShopHeader(
            cursor,
            logo,
            shop,
            if (isHeaderRefunded) "TAX INVOICE [CANCELLED & REFUNDED]" else "TAX INVOICE"
        )
        val c = cursor.canvas
        val infoPaint = textPaint(11f, Color.parseColor("#0F172A"))
        val custLine = com.example.data.PosPaymentUtils.customerDisplayLabel(sale).takeIf { it.isNotEmpty() }
            ?.let { "\nCustomer: $it" }
            .orEmpty()
        val payInfoLabel = if (com.example.data.PosPaymentUtils.isSplit(sale)) {
            com.example.data.PosPaymentUtils.breakdownLabel(sale)
        } else {
            sale.paymentMode
        }
        cursor.y += drawMultilineText(
            c,
            "Receipt: ${sale.receiptNo}   |   Bill Date: ${AtelierPrintManager.formatDateTime(sale.dateIso, sale.createdAtMillis)}\n" +
                "Cashier: ${sale.staff}   |   Payment: $payInfoLabel$custLine",
            MARGIN,
            cursor.y,
            CONTENT_W.toInt(),
            infoPaint
        ) + 12f

        val headerBg = Paint().apply { color = Color.parseColor("#F1F5F9") }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        c.drawRect(MARGIN, cursor.y, PAGE_W - MARGIN, cursor.y + 22f, headerBg)
        c.drawRect(MARGIN, cursor.y, PAGE_W - MARGIN, cursor.y + 22f, borderPaint)
        val th = textPaint(10.5f, Color.parseColor("#0F172A"), bold = true)
        drawMultilineText(c, "Item", MARGIN + 8f, cursor.y + 5f, 340, th)
        drawMultilineText(c, "Qty", MARGIN + 355f, cursor.y + 5f, 55, th, Layout.Alignment.ALIGN_CENTER)
        drawMultilineText(c, "Total", MARGIN + 415f, cursor.y + 5f, 108, th, Layout.Alignment.ALIGN_OPPOSITE)
        cursor.y += 22f

        val rowPaint = textPaint(10.5f, Color.parseColor("#0F172A"))
        val totPaint = textPaint(10.5f, Color.parseColor("#0F172A"), bold = true)
        val rawSum = items.sumOf { it.price * it.qty }
        val itemMult = if (rawSum > 0.0 && kotlin.math.abs(sale.grossTotal - rawSum) <= 0.1) 1.0 else 1.05
        items.forEach { it ->
            val modelPrefix = if (it.modelNumber.isNotBlank()) "[${it.modelNumber}] " else ""
            val title = "$modelPrefix${it.name}"
            val rowH = maxOf(22f, measureTextHeight(title, 336, rowPaint) + 10f)
            cursor.ensureSpace(rowH + 80f) {
                drawShopHeader(cursor, logo, shop, "TAX INVOICE (CONT.)")
            }
            val rc = cursor.canvas
            rc.drawRect(MARGIN, cursor.y, PAGE_W - MARGIN, cursor.y + rowH, borderPaint)
            drawMultilineText(rc, title, MARGIN + 8f, cursor.y + 5f, 336, rowPaint)
            drawMultilineText(rc, "x${it.qty}", MARGIN + 355f, cursor.y + 5f, 55, rowPaint, Layout.Alignment.ALIGN_CENTER)
            drawMultilineText(rc, String.format(Locale.US, "%.2f", it.price * it.qty * itemMult), MARGIN + 415f, cursor.y + 5f, 108, totPaint, Layout.Alignment.ALIGN_OPPOSITE)
            cursor.y += rowH
        }

        cursor.y += 14f
        cursor.ensureSpace(190f)
        val rc = cursor.canvas
        val rcRightEdge = PAGE_W - MARGIN
        val posSubPaint = textPaint(11f, Color.parseColor("#334155"))
        if (sale.discountAmount > 0.0) {
            val posDiscPaint = textPaint(11f, Color.parseColor("#DC2626"), bold = true)
            cursor.y += drawDirhamRightAligned(rc, "Subtotal: ", sale.grossTotal + sale.discountAmount, rcRightEdge, cursor.y, posSubPaint) + 3f
            cursor.y += drawDirhamRightAligned(rc, "${DiscountUtils.label(sale.discountType, sale.discountValue)}: -", sale.discountAmount, rcRightEdge, cursor.y, posDiscPaint) + 3f
        }
        cursor.y += drawDirhamRightAligned(rc, "Taxable Net (Excl. VAT): ", sale.subtotal, rcRightEdge, cursor.y, posSubPaint) + 3f
        cursor.y += drawDirhamRightAligned(rc, "Included UAE 5% VAT: ", sale.vat, rcRightEdge, cursor.y, posSubPaint) + 7f
        val isSaleRefunded = sale.status.equals("Refunded", ignoreCase = true)
        cursor.y += drawDirhamRightAligned(
            rc,
            if (isSaleRefunded) "TOTAL (CANCELLED & REFUNDED): " else "TOTAL (INCL. 5% VAT): ",
            sale.grossTotal,
            rcRightEdge,
            cursor.y,
            textPaint(14f, Color.parseColor(if (isSaleRefunded) "#DC2626" else "#047857"), bold = true)
        ) + 6f
        if (com.example.data.PosPaymentUtils.isSplit(sale)) {
            com.example.data.PosPaymentUtils.breakdownParts(sale).forEach { (lbl, amt) ->
                cursor.y += drawDirhamRightAligned(rc, "Paid ($lbl): ", amt, rcRightEdge, cursor.y, posSubPaint) + 2f
            }
        }
        if (sale.cashTendered > 0.0) {
            cursor.y += drawDirhamRightAligned(rc, "Cash Received: ", sale.cashTendered, rcRightEdge, cursor.y, posSubPaint) + 2f
            cursor.y += drawDirhamRightAligned(
                rc,
                "Change Returned: ",
                sale.changeDue,
                rcRightEdge,
                cursor.y,
                textPaint(11.5f, Color.parseColor("#047857"), bold = true)
            ) + 2f
        }
        cursor.y += 8f
        if (isSaleRefunded) {
            drawPaidSeal(
                rc,
                AtelierPrintManager.formatDateTime(sale.refundedDateIso ?: sale.dateIso, sale.createdAtMillis),
                MARGIN + 115f,
                cursor.y - 36f,
                titleEn = "CANCELLED & REFUNDED",
                titleAr = "ملغي ومسترد"
            )
        }
        cursor.y += drawMultilineText(
            rc,
            "Thank you for visiting ${shop.name}!",
            MARGIN,
            cursor.y,
            CONTENT_W.toInt(),
            textPaint(10f, Color.parseColor("#64748B"), bold = true),
            Layout.Alignment.ALIGN_CENTER
        ) + 12f

        val dash = Paint().apply {
            color = Color.parseColor("#94A3B8")
            strokeWidth = 1f
            pathEffect = DashPathEffect(floatArrayOf(5f, 5f), 0f)
        }
        rc.drawLine(MARGIN, cursor.y, PAGE_W - MARGIN, cursor.y, dash)
        cursor.y += 12f
        val barcodeW = 210f
        val barcodeLeft = (PAGE_W - barcodeW) / 2f
        Code39Barcode.drawOnCanvas(
            canvas = rc,
            raw = sale.receiptNo,
            left = barcodeLeft,
            top = cursor.y,
            width = barcodeW,
            height = 36f
        )
        cursor.y += 40f
        cursor.y += drawMultilineText(
            rc,
            sale.receiptNo,
            MARGIN,
            cursor.y,
            CONTENT_W.toInt(),
            textPaint(10f, Color.parseColor("#0F172A"), bold = true),
            Layout.Alignment.ALIGN_CENTER
        ) + 10f
        val qrSize = 112f
        val qrLeft = (PAGE_W - qrSize) / 2f
        val posQrUrl = QrCodeGenerator.buildPosBillQrUrl(shop, sale, items)
        QrCodeGenerator.drawOnCanvas(rc, posQrUrl, qrLeft, cursor.y, qrSize)
        cursor.y += qrSize + 4f
        drawMultilineText(
            rc,
            "Scan QR for Digital Bill PDF",
            MARGIN,
            cursor.y,
            CONTENT_W.toInt(),
            textPaint(8.5f, Color.parseColor("#475569"), bold = true),
            Layout.Alignment.ALIGN_CENTER
        )
    }

    suspend fun exportMonthlyReportPdfToUri(
        context: Context,
        shop: ShopSettingsEntity,
        yearMonth: String,
        monthOrders: List<OrderEntity>,
        monthSales: List<RetailSaleEntity>,
        monthExpenses: List<ExpenseEntity>,
        outputUri: Uri
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val doc = PdfDocument()
            val cursor = PdfPageCursor(doc)
            val logo = loadLogoBitmap(context.applicationContext, shop.logoPath)
            renderMonthlyReport(cursor, context, logo, shop, yearMonth, monthOrders, monthSales, monthExpenses)
            cursor.finishCurrent()
            context.contentResolver.openOutputStream(outputUri)?.use { out ->
                doc.writeTo(out)
                out.flush()
            } ?: throw IllegalStateException("Could not open file output stream")
            doc.close()
            logo?.recycle()
            Unit
        }
    }

    private fun renderMonthlyReport(
        cursor: PdfPageCursor,
        context: Context,
        logo: Bitmap?,
        shop: ShopSettingsEntity,
        yearMonth: String,
        monthOrders: List<OrderEntity>,
        monthSales: List<RetailSaleEntity>,
        monthExpenses: List<ExpenseEntity>
    ) {
        val monthLabel = AtelierPrintManager.formatMonthLabel(yearMonth).uppercase(Locale.US)
        cursor.startNewPage()
        drawShopHeader(cursor, logo, shop, "MONTHLY VAT & SALES REPORT — $monthLabel")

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
        val expensesNet = totalExpenses - inputVat
        val netVatPayable = totalOutputVat - inputVat
        val netProfit = totalOutputNet - expensesNet

        val borderPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val headerBg = Paint().apply { color = Color.parseColor("#F1F5F9") }
        val greenBg = Paint().apply { color = Color.parseColor("#ECFDF5") }
        val redBg = Paint().apply { color = Color.parseColor("#FEF2F2") }
        val goldBg = Paint().apply { color = Color.parseColor("#FFFBEB") }

        fun drawSummaryRow(
            title: String,
            countText: String,
            netText: String,
            vatText: String,
            totText: String,
            bgPaint: Paint? = null,
            bold: Boolean = false,
            textColor: Int = Color.parseColor("#0F172A")
        ) {
            cursor.ensureSpace(24f) {
                drawShopHeader(cursor, logo, shop, "MONTHLY REPORT — $monthLabel (CONT.)")
            }
            val c = cursor.canvas
            if (bgPaint != null) {
                c.drawRect(MARGIN, cursor.y, PAGE_W - MARGIN, cursor.y + 22f, bgPaint)
            }
            c.drawRect(MARGIN, cursor.y, PAGE_W - MARGIN, cursor.y + 22f, borderPaint)
            val p = textPaint(9.5f, textColor, bold = bold)
            drawMultilineText(c, title, MARGIN + 6f, cursor.y + 5f, 200, p)
            drawMultilineText(c, countText, MARGIN + 208f, cursor.y + 5f, 52, p, Layout.Alignment.ALIGN_CENTER)
            drawMultilineText(c, netText, MARGIN + 264f, cursor.y + 5f, 84, p, Layout.Alignment.ALIGN_OPPOSITE)
            drawMultilineText(c, vatText, MARGIN + 352f, cursor.y + 5f, 80, p, Layout.Alignment.ALIGN_OPPOSITE)
            drawMultilineText(c, totText, MARGIN + 436f, cursor.y + 5f, 89, p, Layout.Alignment.ALIGN_OPPOSITE)
            cursor.y += 22f
        }

        drawSummaryRow("Summary Category", "Count", "Net", "5% VAT", "Total", headerBg, bold = true)
        drawSummaryRow(
            "Bespoke Tailoring Orders",
            monthOrders.size.toString(),
            String.format(Locale.US, "%.2f", bespokeNet),
            String.format(Locale.US, "%.2f", bespokeVat),
            String.format(Locale.US, "%.2f", bespokeGross)
        )
        drawSummaryRow(
            "POS Retail Sales",
            monthSales.size.toString(),
            String.format(Locale.US, "%.2f", posNet),
            String.format(Locale.US, "%.2f", posVat),
            String.format(Locale.US, "%.2f", posGross)
        )
        drawSummaryRow(
            "Total Output Sales & VAT",
            (monthOrders.size + monthSales.size).toString(),
            String.format(Locale.US, "%.2f", totalOutputNet),
            String.format(Locale.US, "%.2f", totalOutputVat),
            String.format(Locale.US, "%.2f", totalOutputGross),
            greenBg,
            bold = true,
            textColor = Color.parseColor("#047857")
        )
        drawSummaryRow(
            "Expenses & Input VAT",
            monthExpenses.size.toString(),
            String.format(Locale.US, "%.2f", expensesNet),
            String.format(Locale.US, "%.2f", inputVat),
            String.format(Locale.US, "%.2f", totalExpenses),
            redBg,
            bold = true,
            textColor = Color.parseColor("#DC2626")
        )
        drawSummaryRow(
            "NET VAT PAYABLE TO FTA",
            "",
            "",
            "",
            String.format(Locale.US, "%,.2f", netVatPayable),
            goldBg,
            bold = true,
            textColor = Color.parseColor("#9A742E")
        )
        drawSummaryRow(
            "ESTIMATED NET PROFIT (Excl. VAT)",
            "",
            "",
            "",
            String.format(Locale.US, "%,.2f", netProfit),
            headerBg,
            bold = true,
            textColor = Color.parseColor(if (netProfit >= 0) "#047857" else "#DC2626")
        )

        cursor.y += 14f

        fun drawSectionTitle(label: String) {
            cursor.ensureSpace(44f) {
                drawShopHeader(cursor, logo, shop, "MONTHLY REPORT — $monthLabel (CONT.)")
            }
            drawMultilineText(
                cursor.canvas,
                label,
                MARGIN,
                cursor.y,
                CONTENT_W.toInt(),
                textPaint(12f, Color.parseColor("#0F172A"), bold = true)
            )
            cursor.y += 18f
        }

        // Bespoke Orders Section
        drawSectionTitle("Bespoke Orders (${monthOrders.size})")
        drawSummaryRow("Invoice # • Customer", "Status", "Net", "5% VAT", "Gross", headerBg, bold = true)
        if (monthOrders.isEmpty()) {
            drawSummaryRow("No bespoke orders in this month", "-", "-", "-", "-")
        } else {
            monthOrders.forEach { o ->
                drawSummaryRow(
                    "#${o.invoiceNo} • ${o.customerName}",
                    o.status.take(10),
                    String.format(Locale.US, "%,.2f", o.netTotal),
                    String.format(Locale.US, "%,.2f", o.vat),
                    String.format(Locale.US, "%,.2f", o.grossTotal)
                )
            }
        }
        cursor.y += 12f

        // POS Retail Sales Section
        drawSectionTitle("POS Retail Sales (${monthSales.size})")
        drawSummaryRow("Receipt # • Cashier", "Pay", "Net", "5% VAT", "Gross", headerBg, bold = true)
        if (monthSales.isEmpty()) {
            drawSummaryRow("No POS retail sales in this month", "-", "-", "-", "-")
        } else {
            monthSales.forEach { r ->
                drawSummaryRow(
                    "${r.receiptNo} • ${r.staff}",
                    r.paymentMode.take(10),
                    String.format(Locale.US, "%,.2f", r.subtotal),
                    String.format(Locale.US, "%,.2f", r.vat),
                    String.format(Locale.US, "%,.2f", r.grossTotal)
                )
            }
        }
        cursor.y += 12f

        // Expenses Section
        drawSectionTitle("Recorded Expenses (${monthExpenses.size})")
        drawSummaryRow("Title • Category", "Pay", "Net", "In VAT", "Total", headerBg, bold = true)
        if (monthExpenses.isEmpty()) {
            drawSummaryRow("No expenses recorded in this month", "-", "-", "-", "-")
        } else {
            monthExpenses.forEach { e ->
                drawSummaryRow(
                    "${e.title} (${e.category})",
                    e.paymentMode.take(10),
                    String.format(Locale.US, "%,.2f", e.amount - e.vatAmount),
                    String.format(Locale.US, "%,.2f", e.vatAmount),
                    String.format(Locale.US, "%,.2f", e.amount)
                )
            }
        }
        cursor.y += 12f

        // Cash vs Card & Bank Transfer Section
        val payReport = PaymentBreakdownCalculator.forMonth(context, yearMonth, monthOrders, monthSales, monthExpenses)
        drawSectionTitle("Monthly Cash vs Card & Bank Collections")
        drawSummaryRow("Payment Mode", "Records", "Inflow", "Expenses", "Net", headerBg, bold = true)
        drawSummaryRow(
            "Cash",
            "-",
            String.format(Locale.US, "%.2f", payReport.cashInflow),
            String.format(Locale.US, "%.2f", payReport.cashExpenses),
            String.format(Locale.US, "%.2f", payReport.netCashInDrawer)
        )
        drawSummaryRow(
            "Card / POS Machine",
            "-",
            String.format(Locale.US, "%.2f", payReport.cardInflow),
            String.format(Locale.US, "%.2f", payReport.cardExpenses),
            String.format(Locale.US, "%.2f", payReport.cardInflow - payReport.cardExpenses)
        )
        drawSummaryRow(
            "Bank Transfer",
            "-",
            String.format(Locale.US, "%.2f", payReport.bankInflow),
            String.format(Locale.US, "%.2f", payReport.bankExpenses),
            String.format(Locale.US, "%.2f", payReport.bankInflow - payReport.bankExpenses)
        )
        cursor.y += 12f

        // Cash Register Opening / Closing Shifts Section
        val monthShifts = CashDrawerStore.getAllSessions(context).filter { it.dateIso.startsWith(yearMonth) }
        drawSectionTitle("Cash Register Shifts (${monthShifts.size})")
        drawSummaryRow("Date • Staff", "Status", "Opening", "Expected", "Closing", headerBg, bold = true)
        if (monthShifts.isEmpty()) {
            drawSummaryRow("No cash register shifts recorded in this month", "-", "-", "-", "-")
        } else {
            monthShifts.forEach { cs ->
                drawSummaryRow(
                    "${cs.dateIso} • ${cs.staffName}",
                    cs.status,
                    String.format(Locale.US, "%.2f", cs.openingCash),
                    String.format(Locale.US, "%.2f", cs.expectedCash),
                    cs.closingCash?.let { String.format(Locale.US, "%.2f", it) } ?: "-"
                )
            }
        }
    }
}
