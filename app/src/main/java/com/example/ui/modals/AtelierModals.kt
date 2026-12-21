package com.example.ui.modals

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BespokeAbayaItem
import com.example.data.CategoryEntity
import com.example.data.DiscountUtils
import com.example.data.OrderEntity
import com.example.data.OrderStatus
import com.example.data.ProductEntity
import com.example.data.ShopSettingsEntity
import com.example.data.StaffEntity
import com.example.sync.BackgroundAlertEngine
import com.example.ui.BarcodePrinterState
import com.example.ui.ProductEditorState
import com.example.ui.components.DueDateStatusPill
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AtelierBlue
import com.example.ui.theme.AtelierBlueSoft
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CrimsonSoft
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldDark
import com.example.ui.theme.IvoryPaper
import com.example.ui.theme.LocalKifafColors
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NavyObsidian
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SandBorder
import com.example.ui.theme.SlateBorder
import com.example.util.AtelierPrintManager
import com.example.util.Code39Barcode
import com.example.util.Code39BarcodeView
import com.example.util.UaeDirhamAmountText
import com.example.util.UaeDirhamSymbolIcon
import com.example.util.DocPrintTab
import com.example.util.DueDateUtils
import com.example.util.QrCodeGenerator
import com.example.util.QrCodeView
import com.example.util.ScannedBillPdfData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

@Composable
fun DocPrintCenterDialog(
    shop: ShopSettingsEntity,
    order: OrderEntity,
    abayas: List<BespokeAbayaItem>,
    activeTab: DocPrintTab,
    onSwitchTab: (DocPrintTab) -> Unit,
    onDismiss: () -> Unit,
    canViewPrices: Boolean = true,
    isTailorOnly: Boolean = false,
    activeTailorName: String = ""
) {
    val context = LocalContext.current
    val kc = LocalKifafColors.current
    val isCancelled = OrderStatus.isCancelled(order.status)
    val isRefunded = order.status == OrderStatus.REFUNDED
    val isClosedOut = OrderStatus.isClosedOut(order.status)
    val isPaid = !isClosedOut && (order.balanceDue <= 0.01 || order.status == OrderStatus.DELIVERED)
    val sealTitleEn = when {
        isCancelled -> "CANCELLED"
        isRefunded -> "CANCELLED & REFUNDED"
        isPaid -> "PAID"
        else -> ""
    }
    val sealTitleAr = when {
        isCancelled -> "ملغي"
        isRefunded -> "ملغي ومسترد"
        isPaid -> "مدفوع بالكامل"
        else -> ""
    }
    val sealDate = if (isClosedOut) (order.refundedDateIso ?: order.dateIso) else (order.deliveredDateIso ?: order.dateIso)
    val sealFallbackMillis = if (isClosedOut) {
        if (order.refundedDateIso.isNullOrBlank()) order.createdAtMillis else 0L
    } else {
        if (order.deliveredDateIso.isNullOrBlank()) order.createdAtMillis else 0L
    }
    val hidePrivate = isTailorOnly
    val displayAbayas = remember(abayas, isTailorOnly, activeTailorName) {
        if (isTailorOnly && activeTailorName.isNotBlank()) {
            abayas.filter { BackgroundAlertEngine.matchesTailorName(it.assignedTailor, activeTailorName) }
                .ifEmpty { abayas }
        } else {
            abayas
        }
    }
    val visibleTabs = if (canViewPrices && !isTailorOnly) DocPrintTab.entries else listOf(DocPrintTab.KOT)
    val effectiveTab = if (canViewPrices && !isTailorOnly) activeTab else DocPrintTab.KOT

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 760.dp)
                .heightIn(max = 680.dp),
            shape = RoundedCornerShape(16.dp),
            color = kc.modalBg,
            border = if (kc.isGlassStyle) BorderStroke(1.2.dp, kc.sandBorder) else null
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(kc.subtleBg)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        when {
                            isTailorOnly -> "Tailor Gate Pass (Zero Prices / No Phone)"
                            canViewPrices -> "3-in-1 Print Center (Customer • KOT • Delivery)"
                            else -> "Cutting Master Gate Pass"
                        },
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp,
                        color = kc.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Clear, contentDescription = "Close Print Center", tint = kc.textPrimary)
                    }
                }
                HorizontalDivider(color = kc.sandBorder)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(kc.chipNeutralBg)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    visibleTabs.forEach { tab ->
                        val selected = tab == effectiveTab
                        OutlinedButton(
                            onClick = { onSwitchTab(tab) },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (selected) AtelierBlue else kc.cardBg,
                                contentColor = if (selected) PureWhite else kc.textPrimary
                            ),
                            border = BorderStroke(1.dp, if (selected) AtelierBlue else kc.slateBorder),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text(tab.title, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .background(kc.elevatedSlateBg)
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (effectiveTab == DocPrintTab.ALL || effectiveTab == DocPrintTab.CUSTOMER) {
                        PrintPreviewCard(
                            tag = "Page 1 • Customer Copy (5% UAE VAT)",
                            sealTitleEn = sealTitleEn,
                            sealTitleAr = sealTitleAr,
                            stampDate = sealDate,
                            stampFallbackMillis = sealFallbackMillis
                        ) {
                            val previewLogoFile = shop.logoPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (previewLogoFile != null) {
                                    AsyncImage(
                                        model = previewLogoFile,
                                        contentDescription = shop.name,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.height(132.dp).widthIn(max = 280.dp)
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = R.drawable.al_kaffaf_bill_logo),
                                        contentDescription = shop.name,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.height(132.dp).widthIn(max = 280.dp)
                                    )
                                }
                            }
                            Text(
                                "${shop.name} — ${shop.nameAr}",
                                fontWeight = FontWeight.Black,
                                fontSize = 19.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                "${shop.address} | TRN: ${shop.trn}",
                                fontSize = 10.sp,
                                color = MutedSlate,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            val onlineLine = shop.onlineLine()
                            if (onlineLine.isNotEmpty()) {
                                Text(
                                    onlineLine,
                                    fontSize = 9.5.sp,
                                    color = MutedSlate,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Surface(color = NavyObsidian, shape = RoundedCornerShape(4.dp)) {
                                    Text(
                                        "TAX INVOICE",
                                        color = PureWhite,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "Customer: ${order.customerName} (${order.mobile}) • Invoice #${order.invoiceNo}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Bill Date: ${AtelierPrintManager.formatDateTime(order.dateIso, order.createdAtMillis)} • Due: ${DueDateUtils.formatShortDate(order.deliveryDate)}",
                                fontSize = 10.5.sp,
                                color = MutedSlate
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            abayas.forEachIndexed { idx, ab ->
                                val clothParts = buildList {
                                    if (ab.fabric.isNotBlank()) add(ab.fabric)
                                    if (ab.bottomFabric.isNotBlank()) add("Bottom: ${ab.bottomFabric}")
                                    if (ab.sheilaFabric.isNotBlank()) add("Shawl: ${ab.sheilaFabric}")
                                }.joinToString(" | ")
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "[${ab.modelNumber}] Abaya #${idx + 1} — $clothParts",
                                        fontSize = 11.5.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    UaeDirhamAmountText(
                                        amount = ab.price,
                                        color = NavyObsidian,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                            if (order.discountAmount > 0.0) {
                                UaeDirhamAmountText(
                                    amount = order.grossTotal + order.discountAmount,
                                    prefix = "Subtotal: ",
                                    color = MutedSlate,
                                    fontSize = 11.5.sp
                                )
                                UaeDirhamAmountText(
                                    amount = order.discountAmount,
                                    prefix = "${DiscountUtils.label(order.discountType, order.discountValue)}: -",
                                    color = CrimsonError,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp
                                )
                            }
                            UaeDirhamAmountText(
                                amount = order.grossTotal,
                                prefix = "Order Total (Incl. 5% VAT): ",
                                color = NavyObsidian,
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                UaeDirhamAmountText(
                                    amount = order.vat,
                                    prefix = "Incl. 5% VAT: ",
                                    color = NavyObsidian,
                                    fontSize = 11.sp
                                )
                                Text("|", fontSize = 11.sp, color = MutedSlate)
                                UaeDirhamAmountText(
                                    amount = order.netTotal,
                                    prefix = "Net: ",
                                    color = NavyObsidian,
                                    fontSize = 11.sp
                                )
                            }
                            UaeDirhamAmountText(
                                amount = if (isClosedOut || isPaid) 0.0 else order.balanceDue,
                                prefix = "Balance Due: ",
                                suffix = when {
                                    isCancelled -> " (CANCELLED)"
                                    isRefunded -> " (CANCELLED & REFUNDED)"
                                    isPaid -> " (FULLY PAID)"
                                    else -> ""
                                },
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp,
                                color = if (isPaid) EmeraldSuccess else CrimsonError
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                            val customerQrUrl = remember(order.invoiceNo, order.grossTotal, order.balanceDue, order.status, shop.name) {
                                QrCodeGenerator.buildBespokeBillQrUrl(shop, order, abayas)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Code39BarcodeView(
                                        code = order.invoiceNo,
                                        modifier = Modifier.fillMaxWidth().height(32.dp)
                                    )
                                    Text(
                                        order.invoiceNo,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.2.sp
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    QrCodeView(
                                        content = customerQrUrl,
                                        modifier = Modifier
                                            .size(68.dp)
                                            .border(1.dp, SlateBorder, RoundedCornerShape(4.dp))
                                            .padding(3.dp)
                                    )
                                    Text("Scan QR for Bill PDF", fontSize = 8.5.sp, color = MutedSlate, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    if (effectiveTab == DocPrintTab.ALL || effectiveTab == DocPrintTab.KOT) {
                        PrintPreviewCard(
                            tag = if (hidePrivate) {
                                "Tailor Gate Pass • Assigned Pieces (No Prices / No Phone)"
                            } else {
                                "Page 2 • Cutting Master Gate Pass (Zero Prices)"
                            },
                            sealTitleEn = "",
                            sealTitleAr = "",
                            stampDate = ""
                        ) {
                            Text(
                                if (hidePrivate) "${shop.name} — TAILOR GATE PASS" else "${shop.name} — CUTTING MASTER GATE PASS",
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp
                            )
                            Text(
                                "Invoice #${order.invoiceNo} • Ordered: ${AtelierPrintManager.formatDateTime(order.dateIso, order.createdAtMillis)}",
                                fontSize = 11.sp,
                                color = MutedSlate
                            )
                            Text(
                                if (hidePrivate) {
                                    "Tailor Due (-2d): ${DueDateUtils.formatTailorDueDate(order.deliveryDate)} • Assigned Pieces: ${displayAbayas.size}"
                                } else {
                                    "Due Date: ${DueDateUtils.formatShortDate(order.deliveryDate)} • Tailor Due (-2d): ${DueDateUtils.formatTailorDueDate(order.deliveryDate)} • Customer: ${order.customerName}"
                                },
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            DueDateStatusPill(order = order, forTailor = hidePrivate)
                            Spacer(modifier = Modifier.height(6.dp))
                            if (displayAbayas.isEmpty()) {
                                Text(
                                    "No piece details available on this legacy cloud entry.",
                                    fontSize = 11.5.sp,
                                    color = MutedSlate
                                )
                            }
                            displayAbayas.forEachIndexed { idx, ab ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = IvoryPaper,
                                    contentColor = NavyObsidian,
                                    border = BorderStroke(1.dp, SlateBorder),
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (hidePrivate) {
                                            Text(
                                                "Piece #${idx + 1} • ${ab.modelNumber} (${ab.fabric}) • ${ab.assignedTailor}",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.5.sp
                                            )
                                        } else {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    "Piece #${idx + 1} • ${ab.modelNumber} (${ab.fabric}) • ${ab.assignedTailor}",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.5.sp,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                UaeDirhamAmountText(
                                                    amount = ab.tailorPieceRate,
                                                    prefix = "Wage: ",
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MutedSlate
                                                )
                                            }
                                        }
                                        val ninthVal = if (ab.m.customBox.isNotBlank() || ab.m.customBoxLabel.isNotBlank()) {
                                            " | ${ab.m.ninthHeaderLabel()} ${ab.m.customBox.ifBlank { "-" }}"
                                        } else ""
                                        val pantLine = ab.m.pantSummary().takeIf { it.isNotEmpty() }?.let { "\nPant: $it" }.orEmpty()
                                        val extraLine = ab.m.extraSummary().takeIf { it.isNotEmpty() }?.let { "\nExtra: $it" }.orEmpty()
                                        Text(
                                            "1. Full Len ${ab.m.length} | 2. Sleeve Len ${ab.m.sleeve} | 3. Regal ${ab.m.armhole} | 4. Slv Open ${ab.m.sleeveEnd}\n" +
                                                "5. Chest ${ab.m.chest} | 6. Hip ${ab.m.hip} | 7. Bottom ${ab.m.tapClose.ifBlank { "-" }} | 8. Neck ${ab.m.neckShoulder}" +
                                                ninthVal + pantLine + extraLine,
                                            fontSize = 10.8.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        val shawlFlags = buildList {
                                            if (ab.shawlSadaWork) add("✓ Sada Work")
                                            if (ab.shawlWorkSide) add("✓ Work Side")
                                        }.joinToString(" • ")
                                        Text(
                                            "Sheila: ${ab.sheilaLength} × ${ab.sheilaWidth}" +
                                                (if (ab.sheilaFabric.isNotBlank()) " • Shawl Cloth: ${ab.sheilaFabric}" else "") +
                                                (if (ab.bottomFabric.isNotBlank()) " • Bottom/Pant Cloth: ${ab.bottomFabric}" else "") +
                                                (if (ab.sheilaCustom.isNotBlank()) " • Custom: ${ab.sheilaCustom}" else "") +
                                                (if (shawlFlags.isNotBlank()) " ($shawlFlags)" else "") +
                                                if (ab.notes.isNotBlank()) " | Notes: ${ab.notes}" else "",
                                            fontSize = 11.sp,
                                            color = MutedSlate
                                        )
                                        if (ab.workTags.isNotEmpty()) {
                                            Text(
                                                "Work Marks: ${ab.workTags.joinToString(", ")}",
                                                fontSize = 10.8.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF1D4ED8)
                                            )
                                        }
                                        if (ab.drawingNotes.isNotBlank()) {
                                            Text(
                                                "Drawing Notes: ${ab.drawingNotes}",
                                                fontSize = 10.8.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = NavyObsidian
                                            )
                                        }
                                        val imgs = (listOf(
                                            "Photo" to ab.photoPath,
                                            "Sketch" to ab.modelSketchPath,
                                            "Chart" to ab.extraChartPath,
                                            "Shawl" to ab.shawlSketchPath,
                                            "Work Photo" to ab.workPhotoPath
                                        ) + ab.additionalPhotoPaths.mapIndexed { pIdx, p ->
                                            "Add-On ${pIdx + 1}" to p
                                        }).filter { (_, p) -> p.isNotBlank() && File(p).exists() }
                                        if (imgs.isNotEmpty()) {
                                            Row(
                                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                imgs.forEach { (lbl, path) ->
                                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                        AsyncImage(
                                                            model = File(path),
                                                            contentDescription = lbl,
                                                            contentScale = ContentScale.Fit,
                                                            modifier = Modifier
                                                                .size(76.dp)
                                                                .clip(RoundedCornerShape(6.dp))
                                                                .background(PureWhite)
                                                                .border(1.dp, SlateBorder, RoundedCornerShape(6.dp))
                                                        )
                                                        Text(lbl, fontSize = 9.5.sp, color = MutedSlate, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (effectiveTab == DocPrintTab.ALL || effectiveTab == DocPrintTab.DELIVERY) {
                        PrintPreviewCard(
                            tag = "Page 3 • Delivery Time Slip",
                            sealTitleEn = sealTitleEn,
                            sealTitleAr = sealTitleAr,
                            stampDate = sealDate,
                            stampFallbackMillis = sealFallbackMillis
                        ) {
                            val delLogoFile = shop.logoPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (delLogoFile != null) {
                                    AsyncImage(
                                        model = delLogoFile,
                                        contentDescription = shop.name,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.height(112.dp).widthIn(max = 250.dp)
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = R.drawable.al_kaffaf_bill_logo),
                                        contentDescription = shop.name,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.height(112.dp).widthIn(max = 250.dp)
                                    )
                                }
                            }
                            Text(
                                "${shop.name} — DELIVERY TIME SLIP",
                                fontWeight = FontWeight.Black,
                                fontSize = 18.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "Invoice #${order.invoiceNo} • ${order.customerName} (${order.mobile})",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Bill Date: ${AtelierPrintManager.formatDateTime(order.dateIso, order.createdAtMillis)} • Due Date: ${order.deliveryDate} • Status: ${order.status}",
                                fontSize = 11.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isPaid) EmeraldSoft else CrimsonSoft,
                                border = BorderStroke(1.5.dp, if (isPaid) EmeraldSuccess else CrimsonError)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                    UaeDirhamAmountText(
                                        amount = order.grossTotal,
                                        prefix = "Gross Total: ",
                                        color = NavyObsidian,
                                        fontSize = 11.5.sp
                                    )
                                    UaeDirhamAmountText(
                                        amount = order.advancePaid,
                                        prefix = "Advance Collected: ",
                                        color = NavyObsidian,
                                        fontSize = 11.5.sp
                                    )
                                    UaeDirhamAmountText(
                                        amount = if (isClosedOut || isPaid) 0.0 else order.balanceDue,
                                        prefix = "BALANCE TO COLLECT: ",
                                        suffix = when {
                                            isCancelled -> " (CANCELLED)"
                                            isRefunded -> " (CANCELLED & REFUNDED)"
                                            isPaid -> " (PAID)"
                                            else -> ""
                                        },
                                        fontWeight = FontWeight.Black,
                                        fontSize = 13.5.sp,
                                        color = if (isPaid) EmeraldSuccess else CrimsonError
                                    )
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                            val deliveryQrUrl = remember(order.invoiceNo, order.grossTotal, order.balanceDue, order.status, shop.name) {
                                QrCodeGenerator.buildBespokeBillQrUrl(shop, order, abayas)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Code39BarcodeView(
                                        code = order.invoiceNo,
                                        modifier = Modifier.fillMaxWidth().height(30.dp)
                                    )
                                    Text(
                                        order.invoiceNo,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.2.sp
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    QrCodeView(
                                        content = deliveryQrUrl,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .border(1.dp, SlateBorder, RoundedCornerShape(4.dp))
                                            .padding(3.dp)
                                    )
                                    Text("Scan QR for Bill PDF", fontSize = 8.5.sp, color = MutedSlate, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = kc.sandBorder)
                val waPdfLabel = when (effectiveTab) {
                    DocPrintTab.KOT -> "KOT PDF"
                    DocPrintTab.CUSTOMER -> "Customer PDF"
                    DocPrintTab.DELIVERY -> "Delivery PDF"
                    DocPrintTab.ALL -> "WhatsApp PDF"
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(kc.subtleBg)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                AtelierPrintManager.printBespokeDocuments(
                                    context = context,
                                    shop = shop,
                                    order = order,
                                    abayas = if (hidePrivate) displayAbayas else abayas,
                                    tab = effectiveTab,
                                    hidePrivateDetails = hidePrivate
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AtelierBlue),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("doc_print_button")
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Print", fontSize = 13.sp, fontWeight = FontWeight.Black, maxLines = 1)
                        }
                        Button(
                            onClick = {
                                AtelierPrintManager.shareBespokePdfToWhatsApp(
                                    context = context,
                                    shop = shop,
                                    order = order,
                                    abayas = if (hidePrivate) displayAbayas else abayas,
                                    tab = effectiveTab,
                                    hidePrivateDetails = hidePrivate
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("doc_whatsapp_pdf_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(if (hidePrivate) "Share PDF" else waPdfLabel, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                AtelierPrintManager.viewBespokePdf(
                                    context = context,
                                    shop = shop,
                                    order = order,
                                    abayas = if (hidePrivate) displayAbayas else abayas,
                                    tab = effectiveTab,
                                    hidePrivateDetails = hidePrivate
                                )
                            },
                            border = BorderStroke(1.2.dp, AtelierBlue),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = kc.blueSoft,
                                contentColor = kc.blue
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("doc_view_pdf_button")
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("View PDF", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        if (DocPrintTab.CUSTOMER in visibleTabs) {
                            OutlinedButton(
                                onClick = {
                                    AtelierPrintManager.shareToWhatsApp(
                                        context = context,
                                        rawPhone = order.mobile,
                                        message = AtelierPrintManager.buildOrderStatusWhatsAppMessage(shop, order)
                                    )
                                },
                                border = BorderStroke(1.2.dp, GoldDark),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = kc.amberSoft,
                                    contentColor = kc.amberOnSoft
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .testTag("doc_whatsapp_status_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    if (order.status == OrderStatus.READY_FOR_DISPATCH) "WA Ready" else "WA Msg",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onDismiss,
                            border = BorderStroke(1.dp, kc.slateBorder),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .weight(0.75f)
                                .height(42.dp)
                                .testTag("doc_close_button")
                        ) {
                            Text("Close", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ManagerApprovalPinDialog(
    title: String,
    subtitle: String,
    onVerifyPin: (String) -> StaffEntity?,
    onApproved: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val kc = LocalKifafColors.current
    var pin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Default.Lock,
                contentDescription = null,
                tint = BurnishedGold,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(title, fontWeight = FontWeight.Black, fontSize = 16.sp, color = kc.textPrimary)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(subtitle, fontSize = 12.sp, color = kc.textMuted)
                OutlinedTextField(
                    value = pin,
                    onValueChange = { next ->
                        pin = next.filter { it.isDigit() }.take(8)
                        errorMsg = null
                    },
                    label = { Text("Owner / Manager PIN") },
                    placeholder = { Text("Enter admin PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    isError = errorMsg != null,
                    supportingText = errorMsg?.let { msg -> { Text(msg, color = CrimsonError, fontSize = 11.5.sp) } },
                    modifier = Modifier.fillMaxWidth().testTag("manager_approval_pin_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = pin.trim()
                    if (clean.isEmpty()) {
                        errorMsg = "Please enter an Owner / Manager PIN."
                        return@Button
                    }
                    val manager = onVerifyPin(clean)
                    if (manager == null) {
                        errorMsg = "Invalid Owner / Manager PIN. Approval denied."
                    } else {
                        onApproved(manager.name)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NavyObsidian, contentColor = BurnishedGold),
                modifier = Modifier.heightIn(min = 48.dp).testTag("manager_approval_confirm_btn")
            ) {
                Text("Approve", fontWeight = FontWeight.Black)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp).testTag("manager_approval_cancel_btn")
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun PrintPreviewCard(
    tag: String,
    sealTitleEn: String = "",
    sealTitleAr: String = "",
    stampDate: String,
    stampFallbackMillis: Long = 0L,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = PureWhite,
        contentColor = NavyObsidian,
        border = BorderStroke(1.dp, SlateBorder)
    ) {
        Box(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(shape = RoundedCornerShape(999.dp), color = Color(0xFFE2E8F0)) {
                    Text(
                        tag,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = NavyObsidian,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                content()
            }

            if (sealTitleEn.isNotBlank()) {
                val isLong = sealTitleEn.length > 12
                Surface(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 10.dp)
                        .rotate(-14f),
                    shape = RoundedCornerShape(10.dp),
                    color = CrimsonSoft.copy(alpha = 0.92f),
                    border = BorderStroke(3.dp, CrimsonError)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            sealTitleEn,
                            color = CrimsonError,
                            fontWeight = FontWeight.Black,
                            fontSize = if (isLong) 13.sp else 20.sp,
                            letterSpacing = if (isLong) 1.sp else 2.sp,
                            textAlign = TextAlign.Center
                        )
                        if (sealTitleAr.isNotBlank()) {
                            Text(
                                sealTitleAr,
                                color = CrimsonError,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (isLong) 11.sp else 12.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                        Text(
                            AtelierPrintManager.formatDateTime(stampDate, stampFallbackMillis),
                            color = Color(0xFF991B1B),
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ProductEditorDialog(
    state: ProductEditorState,
    categories: List<CategoryEntity>,
    nextModelNumber: () -> String,
    nextBarcodeNumber: () -> String,
    onUpdateState: ((ProductEditorState) -> ProductEditorState) -> Unit,
    onAddCategory: (String) -> Unit = {},
    onPickPhoto: (Uri) -> Unit,
    onPickCustomPng: (Uri) -> Unit,
    onSliderChange: (Int) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val kc = LocalKifafColors.current
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickPhoto(uri)
    }
    val pngPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickCustomPng(uri)
    }
    var catMenuOpen by remember { mutableStateOf(false) }
    var showAddCatDialog by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }

    val isAbayaCategory = state.categoryId == "cat_abayas"
    val previewPhotoBmp by produceState<Bitmap?>(initialValue = state.photoBitmap, state.photoBitmap, state.photoPath) {
        value = state.photoBitmap ?: withContext(Dispatchers.IO) {
            state.photoPath.takeIf { it.isNotBlank() && File(it).exists() }?.let {
                BitmapFactory.decodeFile(it)
            }
        }
    }
    val previewSketchBmp by produceState<Bitmap?>(initialValue = state.sketchBitmap, state.sketchBitmap, state.sketchPath, isAbayaCategory) {
        value = if (!isAbayaCategory) null
        else state.sketchBitmap ?: withContext(Dispatchers.IO) {
            state.sketchPath.takeIf { it.isNotBlank() && File(it).exists() }?.let {
                BitmapFactory.decodeFile(it)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 680.dp)
                .heightIn(max = 660.dp),
            shape = RoundedCornerShape(16.dp),
            color = kc.modalBg,
            border = if (kc.isGlassStyle) BorderStroke(1.2.dp, kc.sandBorder) else null
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(kc.subtleBg)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        when {
                            state.editId != null -> "Edit ${state.modelNumber}"
                            isAbayaCategory -> "Add Abaya Model"
                            else -> "Add Accessory / Product"
                        },
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        color = kc.textPrimary
                    )
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Clear, contentDescription = "Close", tint = kc.textPrimary) }
                }
                HorizontalDivider(color = kc.sandBorder)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Prominent Category Selector (Abayas vs Clothing vs Accessories)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Category *", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = kc.textPrimary)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            categories.forEach { cat ->
                                val selected = cat.id == state.categoryId
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { onUpdateState { it.copy(categoryId = cat.id) } }
                                        .testTag("product_cat_${cat.id}"),
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) NavyObsidian else kc.subtleBg,
                                    border = BorderStroke(1.5.dp, if (selected) BurnishedGold else kc.slateBorder)
                                ) {
                                    Text(
                                        text = cat.name,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) PureWhite else kc.textPrimary,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        newCategoryName = ""
                                        showAddCatDialog = true
                                    }
                                    .testTag("product_editor_add_category_btn"),
                                shape = RoundedCornerShape(999.dp),
                                color = kc.blueSoft,
                                border = BorderStroke(1.5.dp, kc.blue)
                            ) {
                                Text(
                                    text = "+ New Category",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = kc.blue,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                if (isAbayaCategory) "1. Abaya Photo" else "Product Photo",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = kc.textPrimary
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(130.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(kc.subtleBg)
                                    .border(1.5.dp, kc.slateBorder, RoundedCornerShape(10.dp))
                                    .clickable {
                                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                val localPhotoBmp = previewPhotoBmp
                                if (localPhotoBmp != null) {
                                    Image(
                                        bitmap = localPhotoBmp.asImageBitmap(),
                                        contentDescription = "Product Photo",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = kc.textMuted)
                                        Text(
                                            if (isAbayaCategory) "Upload Abaya Photo" else "Upload Accessory Photo",
                                            fontSize = 11.sp,
                                            color = kc.textMuted
                                        )
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Pick Photo", fontSize = 11.5.sp)
                            }
                        }

                        if (isAbayaCategory) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("2. PNG Line-Art Sketch", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = kc.textPrimary)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(130.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(PureWhite)
                                        .border(1.5.dp, kc.slateBorder, RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val localSketchBmp = previewSketchBmp
                                    if (localSketchBmp != null) {
                                        Image(
                                            bitmap = localSketchBmp.asImageBitmap(),
                                            contentDescription = "PNG Sketch",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = BurnishedGold)
                                            Text("Auto-converts", fontSize = 11.sp, color = MutedSlate)
                                        }
                                    }
                                }
                                OutlinedButton(
                                    onClick = { pngPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Custom PNG", fontSize = 11.5.sp)
                                }
                            }
                        }
                    }

                    if (isAbayaCategory) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = kc.blueSoft,
                            border = BorderStroke(1.dp, kc.blue.copy(alpha = 0.35f))
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Sketch Darkness / Detail Slider", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = kc.blue)
                                    Text("${state.detailLevel}%", fontWeight = FontWeight.Black, fontSize = 11.5.sp, color = kc.blue)
                                }
                                Slider(
                                    value = state.detailLevel.toFloat(),
                                    onValueChange = { onSliderChange(it.toInt()) },
                                    valueRange = 15f..85f,
                                    colors = SliderDefaults.colors(thumbColor = AtelierBlue, activeTrackColor = AtelierBlue)
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = state.modelNumber,
                            onValueChange = { v -> onUpdateState { it.copy(modelNumber = v) } },
                            label = { Text("Model # *") },
                            singleLine = true,
                            trailingIcon = {
                                IconButton(onClick = { onUpdateState { it.copy(modelNumber = nextModelNumber()) } }) {
                                    Icon(Icons.Default.Bolt, contentDescription = "Auto Model #")
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = state.barcode,
                            onValueChange = { v -> onUpdateState { it.copy(barcode = v) } },
                            label = { Text("Barcode *") },
                            singleLine = true,
                            trailingIcon = {
                                IconButton(onClick = { onUpdateState { it.copy(barcode = nextBarcodeNumber()) } }) {
                                    Icon(Icons.Default.QrCode2, contentDescription = "Auto Barcode")
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = state.name,
                        onValueChange = { v -> onUpdateState { it.copy(name = v) } },
                        label = { Text(if (isAbayaCategory) "Abaya Model Name *" else "Accessory / Product Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("product_name_input")
                    )

                    // Price VAT Mode Selector (Without VAT vs With 5% VAT)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "Price VAT Mode * (With or Without 5% UAE VAT)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = kc.textPrimary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val exclSelected = !state.sellPriceIncludesVat
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onUpdateState { it.copy(sellPriceIncludesVat = false) } }
                                    .testTag("prod_price_excl_vat"),
                                shape = RoundedCornerShape(10.dp),
                                color = if (exclSelected) NavyObsidian else kc.subtleBg,
                                border = BorderStroke(1.5.dp, if (exclSelected) BurnishedGold else kc.slateBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        "Without VAT (Excl.)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (exclSelected) PureWhite else kc.textPrimary
                                    )
                                    Text(
                                        "+5% VAT added at bill",
                                        fontSize = 10.sp,
                                        color = if (exclSelected) Color(0xFFCBD5E1) else kc.textMuted
                                    )
                                }
                            }
                            val inclSelected = state.sellPriceIncludesVat
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onUpdateState { it.copy(sellPriceIncludesVat = true) } }
                                    .testTag("prod_price_incl_vat"),
                                shape = RoundedCornerShape(10.dp),
                                color = if (inclSelected) EmeraldSuccess else kc.subtleBg,
                                border = BorderStroke(1.5.dp, if (inclSelected) EmeraldSuccess else kc.slateBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        "With 5% VAT (Incl.)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (inclSelected) PureWhite else kc.textPrimary
                                    )
                                    Text(
                                        "5% VAT already inside",
                                        fontSize = 10.sp,
                                        color = if (inclSelected) Color(0xFFDCFCE7) else kc.textMuted
                                    )
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.weight(1f)) {
                            val catName = categories.firstOrNull { it.id == state.categoryId }?.name ?: "Abayas"
                            OutlinedTextField(value = catName, onValueChange = {}, readOnly = true, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Box(modifier = Modifier.matchParentSize().clickable { catMenuOpen = true })
                            DropdownMenu(expanded = catMenuOpen, onDismissRequest = { catMenuOpen = false }) {
                                categories.forEach { cat ->
                                    DropdownMenuItem(text = { Text(cat.name) }, onClick = {
                                        onUpdateState { it.copy(categoryId = cat.id) }
                                        catMenuOpen = false
                                    })
                                }
                            }
                        }
                        OutlinedTextField(
                            value = state.sellPrice,
                            onValueChange = { v -> onUpdateState { it.copy(sellPrice = v) } },
                            label = {
                                Text(
                                    if (state.sellPriceIncludesVat) "Sell Price (AED • Incl. 5% VAT)"
                                    else "Sell Price (AED • Excl. VAT)"
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("product_sell_price_input")
                        )
                    }

                    val rawSellVal = state.sellPrice.toDoubleOrNull() ?: 0.0
                    if (rawSellVal > 0.0) {
                        val netPreview = if (state.sellPriceIncludesVat) rawSellVal / 1.05 else rawSellVal
                        val vatPreview = if (state.sellPriceIncludesVat) rawSellVal - netPreview else rawSellVal * 0.05
                        val grossPreview = if (state.sellPriceIncludesVat) rawSellVal else rawSellVal + vatPreview
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (state.sellPriceIncludesVat) kc.emeraldSoft else kc.subtleBg,
                            border = BorderStroke(1.dp, if (state.sellPriceIncludesVat) kc.emerald else kc.sandBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Base Net (Excl. VAT)", fontSize = 10.sp, color = kc.textMuted)
                                    Text(
                                        String.format(Locale.US, "AED %.2f", netPreview),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = kc.textPrimary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("5% UAE VAT", fontSize = 10.sp, color = kc.textMuted)
                                    Text(
                                        String.format(Locale.US, "AED %.2f", vatPreview),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = kc.textPrimary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Final Bill Total", fontSize = 10.sp, color = kc.textMuted)
                                    Text(
                                        String.format(Locale.US, "AED %.2f", grossPreview),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (state.sellPriceIncludesVat) kc.emerald else kc.blue
                                    )
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = state.buyCost,
                            onValueChange = { v -> onUpdateState { it.copy(buyCost = v) } },
                            label = {
                                Text(
                                    if (state.buyCostIncludesVat) "Buy Cost (AED • Incl. 5% VAT)"
                                    else "Buy Cost (AED • Excl. VAT)"
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("product_buy_cost_input")
                        )
                        OutlinedTextField(
                            value = state.stock,
                            onValueChange = { v -> onUpdateState { it.copy(stock = v) } },
                            label = { Text("Stock Qty") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onUpdateState { it.copy(buyCostIncludesVat = !it.buyCostIncludesVat) } }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = state.buyCostIncludesVat,
                            onCheckedChange = { checked -> onUpdateState { it.copy(buyCostIncludesVat = checked) } },
                            modifier = Modifier.testTag("product_buy_cost_vat_checkbox")
                        )
                        val rawBuyVal = state.buyCost.toDoubleOrNull() ?: 0.0
                        Text(
                            text = if (state.buyCostIncludesVat && rawBuyVal > 0.0) {
                                "Buy Cost includes 5% VAT (Net Cost saved: AED ${String.format(Locale.US, "%.2f", rawBuyVal / 1.05)})"
                            } else {
                                "Buy Cost already includes 5% VAT"
                            },
                            fontSize = 11.5.sp,
                            color = kc.textPrimary
                        )
                    }

                    OutlinedTextField(
                        value = state.fabric,
                        onValueChange = { v -> onUpdateState { it.copy(fabric = v) } },
                        label = { Text(if (isAbayaCategory) "Fabric / Details" else "Details / Material") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                HorizontalDivider(color = kc.sandBorder)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(kc.subtleBg)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(
                        onClick = onSave,
                        colors = ButtonDefaults.buttonColors(containerColor = AtelierBlue),
                        modifier = Modifier.testTag("save_product_model_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isAbayaCategory) "Save Model & Sketch" else "Save Product")
                    }
                }
            }
        }
    }

    if (showAddCatDialog) {
        AlertDialog(
            onDismissRequest = { showAddCatDialog = false },
            title = { Text("Add New Category", fontWeight = FontWeight.Black) },
            text = {
                OutlinedTextField(
                    value = newCategoryName,
                    onValueChange = { newCategoryName = it },
                    label = { Text("Category Name") },
                    placeholder = { Text("e.g. Sheila, Bisht, Gift Box...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("editor_new_category_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = newCategoryName.trim()
                        if (trimmed.isNotEmpty()) {
                            onAddCategory(trimmed)
                            showAddCatDialog = false
                            newCategoryName = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldDark, contentColor = PureWhite),
                    modifier = Modifier.testTag("editor_confirm_add_category_btn")
                ) {
                    Text("Add Category", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCatDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BarcodePrinterDialog(
    shop: ShopSettingsEntity,
    state: BarcodePrinterState,
    products: List<ProductEntity>,
    onUpdate: ((BarcodePrinterState) -> BarcodePrinterState) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val kc = LocalKifafColors.current
    val selectedProd = products.firstOrNull { it.id == state.selectedProductId } ?: products.firstOrNull()
    var modelMenuOpen by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 640.dp)
                .heightIn(max = 640.dp),
            shape = RoundedCornerShape(16.dp),
            color = kc.modalBg,
            border = if (kc.isGlassStyle) BorderStroke(1.2.dp, kc.sandBorder) else null
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(kc.subtleBg)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Barcode & Price Tag Printer", fontWeight = FontWeight.Black, fontSize = 15.sp, color = kc.textPrimary)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Clear, contentDescription = "Close", tint = kc.textPrimary) }
                }
                HorizontalDivider(color = kc.sandBorder)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box {
                        OutlinedTextField(
                            value = selectedProd?.let { "${it.modelNumber} — ${it.name}" } ?: "Select Model",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Select Abaya Model") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Box(modifier = Modifier.matchParentSize().clickable { modelMenuOpen = true })
                        DropdownMenu(expanded = modelMenuOpen, onDismissRequest = { modelMenuOpen = false }) {
                            products.forEach { p ->
                                val inclRate = kotlin.math.round(p.sellPrice * 1.05 * 100.0) / 100.0
                                DropdownMenuItem(
                                    text = { Text("${p.modelNumber} — ${p.name} (AED ${String.format(Locale.US, "%.0f", inclRate)} Incl. VAT)") },
                                    onClick = {
                                        onUpdate { it.copy(selectedProductId = p.id) }
                                        modelMenuOpen = false
                                    }
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = { onUpdate { it.copy(isThermal50x30 = true) } },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (state.isThermal50x30) AtelierBlue else kc.cardBg,
                                contentColor = if (state.isThermal50x30) PureWhite else kc.textPrimary
                            ),
                            border = BorderStroke(1.dp, if (state.isThermal50x30) AtelierBlue else kc.slateBorder),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("tag_size_50x30_button")
                        ) {
                            Text("50×30mm Sticker", fontSize = 11.5.sp)
                        }
                        OutlinedButton(
                            onClick = { onUpdate { it.copy(isThermal50x30 = false) } },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (!state.isThermal50x30) AtelierBlue else kc.cardBg,
                                contentColor = if (!state.isThermal50x30) PureWhite else kc.textPrimary
                            ),
                            border = BorderStroke(1.dp, if (!state.isThermal50x30) AtelierBlue else kc.slateBorder),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("tag_size_a4_button")
                        ) {
                            Text("A4 Multi-Tag", fontSize = 11.5.sp)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = { onUpdate { it.copy(includeLogo = true) } },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (state.includeLogo) NavyObsidian else kc.cardBg,
                                contentColor = if (state.includeLogo) PureWhite else kc.textPrimary
                            ),
                            border = BorderStroke(1.dp, if (state.includeLogo) BurnishedGold else kc.slateBorder),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("tag_with_logo_button")
                        ) {
                            Text("With Logo", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onUpdate { it.copy(includeLogo = false) } },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (!state.includeLogo) NavyObsidian else kc.cardBg,
                                contentColor = if (!state.includeLogo) PureWhite else kc.textPrimary
                            ),
                            border = BorderStroke(1.dp, if (!state.includeLogo) BurnishedGold else kc.slateBorder),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("tag_without_logo_button")
                        ) {
                            Text("Without Logo", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        var qtyText by remember(state.copies) { mutableStateOf(state.copies.toString()) }
                        OutlinedTextField(
                            value = qtyText,
                            onValueChange = { v ->
                                qtyText = v.filter { it.isDigit() }
                                val n = qtyText.toIntOrNull()?.coerceIn(1, 24)
                                if (n != null) onUpdate { it.copy(copies = n) }
                            },
                            label = { Text("Copies (1-24)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.width(120.dp)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { onUpdate { it.copy(inclVat = !it.inclVat) } }
                        ) {
                            Checkbox(checked = state.inclVat, onCheckedChange = { c -> onUpdate { it.copy(inclVat = c) } })
                            Text("Incl. 5% UAE VAT", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = kc.textPrimary)
                        }
                    }

                    if (selectedProd != null) {
                        val price = if (state.inclVat) selectedProd.sellPrice * 1.05 else selectedProd.sellPrice
                        val code = Code39Barcode.sanitize(selectedProd.barcode.ifBlank { selectedProd.modelNumber })
                        val customLogoFile = remember(shop.logoPath) {
                            shop.logoPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = kc.chipNeutralBg,
                            border = BorderStroke(1.dp, kc.sandBorder)
                        ) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                repeat(state.copies.coerceIn(1, 24)) {
                                    Surface(
                                        modifier = Modifier.width(if (state.isThermal50x30) 190.dp else 212.dp),
                                        shape = RoundedCornerShape(6.dp),
                                        color = PureWhite,
                                        contentColor = NavyObsidian,
                                        border = BorderStroke(1.2.dp, NavyObsidian)
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(2.5.dp)
                                                    .background(
                                                        Brush.horizontalGradient(
                                                            listOf(NavyObsidian, BurnishedGold, NavyObsidian)
                                                        )
                                                    )
                                            )
                                            Column(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                if (state.includeLogo) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.Center,
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        if (customLogoFile != null) {
                                                            AsyncImage(
                                                                model = customLogoFile,
                                                                contentDescription = shop.name,
                                                                contentScale = ContentScale.Fit,
                                                                modifier = Modifier.height(20.dp).widthIn(max = 26.dp)
                                                            )
                                                        } else {
                                                            Image(
                                                                painter = painterResource(id = R.drawable.kifaf_logo_mark),
                                                                contentDescription = shop.name,
                                                                contentScale = ContentScale.Fit,
                                                                modifier = Modifier.height(20.dp).widthIn(max = 26.dp)
                                                            )
                                                        }
                                                        Spacer(modifier = Modifier.width(5.dp))
                                                        Column(horizontalAlignment = Alignment.Start) {
                                                            Text(
                                                                shop.name.uppercase(Locale.US),
                                                                fontSize = 8.5.sp,
                                                                fontWeight = FontWeight.Black,
                                                                letterSpacing = 0.8.sp,
                                                                lineHeight = 9.5.sp,
                                                                color = NavyObsidian,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Text(
                                                                shop.nameAr,
                                                                fontSize = 7.5.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                lineHeight = 8.5.sp,
                                                                color = GoldDark,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                } else {
                                                    Text(
                                                        shop.name.uppercase(Locale.US),
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Black,
                                                        letterSpacing = 1.1.sp,
                                                        lineHeight = 10.sp,
                                                        color = NavyObsidian,
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        shop.nameAr,
                                                        fontSize = 7.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        lineHeight = 8.5.sp,
                                                        color = MutedSlate,
                                                        maxLines = 1
                                                    )
                                                }
                                                HorizontalDivider(
                                                    modifier = Modifier.padding(vertical = 3.dp),
                                                    thickness = 0.75.dp,
                                                    color = SlateBorder
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Surface(color = NavyObsidian, shape = RoundedCornerShape(3.dp)) {
                                                        Text(
                                                            selectedProd.modelNumber,
                                                            color = PureWhite,
                                                            fontSize = 7.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            letterSpacing = 0.4.sp,
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                    Text(
                                                        selectedProd.name,
                                                        fontSize = 8.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = NavyObsidian,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        textAlign = TextAlign.End,
                                                        modifier = Modifier.weight(1f).padding(start = 5.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(3.dp))
                                                Code39BarcodeView(
                                                    code = code,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 4.dp)
                                                        .height(if (state.includeLogo) 28.dp else 33.dp)
                                                )
                                                Text(
                                                    code,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = 1.6.sp,
                                                    color = NavyObsidian
                                                )
                                                HorizontalDivider(
                                                    modifier = Modifier.padding(vertical = 3.dp),
                                                    thickness = 0.75.dp,
                                                    color = SlateBorder
                                                )
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.Center
                                                ) {
                                                    UaeDirhamSymbolIcon(
                                                        modifier = Modifier.size(12.dp),
                                                        color = NavyObsidian
                                                    )
                                                    Spacer(modifier = Modifier.width(2.dp))
                                                    Text(
                                                        String.format(Locale.US, "%.2f", price),
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Black,
                                                        color = NavyObsidian
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        if (state.inclVat) "INCL. 5% VAT" else "EXCL. VAT",
                                                        fontSize = 6.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MutedSlate,
                                                        letterSpacing = 0.2.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = kc.sandBorder)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(kc.subtleBg)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    TextButton(onClick = onDismiss) { Text("Close") }
                    Button(
                        onClick = {
                            if (selectedProd != null) {
                                AtelierPrintManager.printBarcodeTags(
                                    context = context,
                                    shop = shop,
                                    product = selectedProd,
                                    copies = state.copies,
                                    isThermal50x30 = state.isThermal50x30,
                                    inclVat = state.inclVat,
                                    includeLogo = state.includeLogo
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AtelierBlue),
                        modifier = Modifier.testTag("print_barcode_tags_button")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (state.includeLogo) "Print (With Logo)" else "Print (No Logo)")
                    }
                }
            }
        }
    }
}

@Composable
fun ScannedQrBillPdfDialog(
    shop: ShopSettingsEntity,
    bill: ScannedBillPdfData,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val kc = LocalKifafColors.current
    val customLogoFile = remember(shop.logoPath) {
        shop.logoPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
    }
    val billTitle = if (bill.billType.equals("POS", ignoreCase = true)) {
        "POS Digital Tax Receipt"
    } else {
        "Bespoke Order Tax Invoice"
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 460.dp),
            shape = RoundedCornerShape(16.dp),
            color = kc.modalBg,
            border = if (kc.isGlassStyle) BorderStroke(1.2.dp, kc.sandBorder) else null
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NavyObsidian)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(billTitle, fontWeight = FontWeight.Black, fontSize = 15.sp, color = BurnishedGold)
                        Text("Scanned QR Bill Record", fontSize = 11.sp, color = PureWhite)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Clear, contentDescription = "Close scanned bill", tint = PureWhite)
                    }
                }
                val statusLower = bill.statusLabel.lowercase(Locale.US)
                val isStatusRefunded = statusLower.contains("refund")
                val isStatusCancelled = !isStatusRefunded && statusLower.contains("cancel")
                Box(modifier = Modifier.fillMaxWidth().background(PureWhite)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        if (customLogoFile != null) {
                            AsyncImage(
                                model = customLogoFile,
                                contentDescription = shop.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.height(126.dp).widthIn(max = 270.dp)
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.al_kaffaf_bill_logo),
                                contentDescription = shop.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.height(126.dp).widthIn(max = 270.dp)
                            )
                        }
                    }
                    Text(
                        bill.shopName.ifBlank { shop.name.ifBlank { "AL KAFFAF CLOAKS" } },
                        fontWeight = FontWeight.Black,
                        fontSize = 19.sp,
                        color = NavyObsidian,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Surface(color = NavyObsidian, shape = RoundedCornerShape(4.dp)) {
                            Text(
                                "TAX INVOICE",
                                color = PureWhite,
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                            )
                        }
                    }
                    HorizontalDivider()
                    Text("Bill No: ${bill.billNo}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = NavyObsidian)
                    if (bill.dateTimeDisplay.isNotBlank()) {
                        Text("Date & Time: ${bill.dateTimeDisplay}", fontSize = 12.sp, color = MutedSlate)
                    }
                    if (bill.customerName.isNotBlank()) {
                        Text("Customer: ${bill.customerName}", fontSize = 12.sp, color = NavyObsidian)
                    }
                    if (bill.paymentMode.isNotBlank()) {
                        Text("Payment: ${bill.paymentMode}", fontSize = 12.sp, color = NavyObsidian)
                    }
                    if (bill.statusLabel.isNotBlank()) {
                        val displayStatus = when {
                            isStatusRefunded -> "CANCELLED & REFUNDED (ملغي ومسترد)"
                            isStatusCancelled -> "CANCELLED (ملغي)"
                            else -> bill.statusLabel
                        }
                        Text(
                            "Status: $displayStatus",
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            color = if (isStatusRefunded || isStatusCancelled) CrimsonError else EmeraldSuccess
                        )
                    }
                    if (bill.itemsSummary.isNotBlank()) {
                        HorizontalDivider()
                        Text("Items:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = NavyObsidian)
                        Text(bill.itemsSummary, fontSize = 11.5.sp, color = NavyObsidian)
                    }
                    HorizontalDivider()
                    UaeDirhamAmountText(
                        amount = bill.grossTotal,
                        prefix = "Gross Total (Incl. 5% VAT): ",
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        color = NavyObsidian
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Code39BarcodeView(
                        code = bill.billNo,
                        modifier = Modifier.fillMaxWidth().height(34.dp)
                    )
                    Text(
                        bill.billNo,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = NavyObsidian,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (isStatusRefunded || isStatusCancelled) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .rotate(-14f),
                        shape = RoundedCornerShape(10.dp),
                        color = CrimsonSoft.copy(alpha = 0.93f),
                        border = BorderStroke(3.dp, CrimsonError)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                if (isStatusRefunded) "CANCELLED & REFUNDED" else "CANCELLED",
                                color = CrimsonError,
                                fontWeight = FontWeight.Black,
                                fontSize = if (isStatusRefunded) 13.sp else 20.sp,
                                letterSpacing = if (isStatusRefunded) 1.sp else 2.sp,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                if (isStatusRefunded) "ملغي ومسترد" else "ملغي",
                                color = CrimsonError,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                textAlign = TextAlign.Center
                            )
                            if (bill.dateTimeDisplay.isNotBlank()) {
                                Text(
                                    bill.dateTimeDisplay,
                                    color = Color(0xFF991B1B),
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                }
                HorizontalDivider(color = kc.sandBorder)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(kc.subtleBg)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("scanned_qr_bill_close_btn")
                    ) {
                        Text("Close", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { AtelierPrintManager.printScannedQrBill(context, shop, bill) },
                        colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = NavyObsidian),
                        modifier = Modifier.weight(1.3f).heightIn(min = 48.dp).testTag("scanned_qr_bill_print_btn")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Print / Save PDF", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
