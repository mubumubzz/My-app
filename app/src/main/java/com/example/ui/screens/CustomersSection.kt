package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.data.BespokeAbayaItem
import com.example.data.CustomerSummary
import com.example.data.CustomerVipTier
import com.example.data.OrderEntity
import com.example.data.OrderStatus
import com.example.data.ShopSettingsEntity
import com.example.ui.theme.AmberHighlight
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AtelierBlue
import com.example.ui.theme.AtelierBlueSoft
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CrimsonSoft
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.IvoryPaper
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NavyObsidian
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SandBorder
import com.example.ui.theme.SlateBorder
import com.example.util.AtelierPrintManager
import com.example.util.DocPrintTab
import java.io.File

enum class CustomerFilterMode(val label: String) {
    ALL("All Clients"),
    READY("Ready Pickup"),
    VIP_ONLY("VIP & Gold"),
    TOP_PAID("Top Paying")
}

fun LazyListScope.customersDirectoryItems(
    allCustomers: List<CustomerSummary>,
    filteredCustomers: List<CustomerSummary>,
    filterMode: CustomerFilterMode,
    onChangeFilter: (CustomerFilterMode) -> Unit,
    onSelectCustomer: (CustomerSummary) -> Unit
) {
    item(key = "vip_summary_banner") {
        val goldCount = allCustomers.count { it.vipTier == CustomerVipTier.GOLD_VIP }
        val vipCount = allCustomers.count { it.vipTier == CustomerVipTier.VIP }
        val readyClients = allCustomers.count { it.readyCount > 0 }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = NavyObsidian,
            border = BorderStroke(1.5.dp, BurnishedGold)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(18.dp))
                        Text("VIP & Client Lookup", color = BurnishedGold, fontWeight = FontWeight.Black, fontSize = 13.5.sp)
                    }
                    Surface(shape = RoundedCornerShape(999.dp), color = BurnishedGold.copy(alpha = 0.2f)) {
                        Text(
                            text = "Gold: $goldCount • VIP: $vipCount • Ready: $readyClients",
                            color = GoldLight,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = "Auto-VIP: 2+ orders or 1,500+ AED = VIP • 5+ orders or 3,000+ AED = Gold VIP",
                    color = GoldLight.copy(alpha = 0.9f),
                    fontSize = 10.5.sp
                )
            }
        }
    }

    item(key = "customer_filter_row") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CustomerFilterMode.entries.forEach { mode ->
                val selected = filterMode == mode
                OutlinedButton(
                    onClick = { onChangeFilter(mode) },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (selected) NavyObsidian else PureWhite,
                        contentColor = if (selected) PureWhite else NavyObsidian
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(34.dp).testTag("cust_filter_${mode.name.lowercase()}")
                ) {
                    Text(mode.label, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }
            }
        }
    }

    if (filteredCustomers.isEmpty()) {
        item(key = "no_customers") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, SandBorder)
            ) {
                Text(
                    text = "No matching clients found. Try searching by mobile digits, name, or invoice #.",
                    color = MutedSlate,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(28.dp)
                )
            }
        }
    } else {
        items(filteredCustomers, key = { it.key }) { customer ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectCustomer(customer) }
                    .testTag("customer_card_${customer.key}"),
                shape = RoundedCornerShape(12.dp),
                color = PureWhite,
                border = BorderStroke(
                    width = if (customer.readyCount > 0 || customer.vipTier == CustomerVipTier.GOLD_VIP) 1.5.dp else 1.dp,
                    color = when {
                        customer.readyCount > 0 -> EmeraldSuccess
                        customer.vipTier == CustomerVipTier.GOLD_VIP -> BurnishedGold
                        else -> SandBorder
                    }
                )
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = customer.name,
                                fontWeight = FontWeight.Black,
                                fontSize = 14.5.sp,
                                color = NavyObsidian,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = customer.mobile.ifBlank { "No mobile recorded" },
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AtelierBlue
                            )
                        }
                        VipTierBadge(tier = customer.vipTier)
                    }

                    // Status strip: Instantly answers "Is my abaya ready?"
                    val (statusText, statusBg, statusFg) = when {
                        customer.readyCount > 0 -> Triple(
                            "${customer.readyCount} Abaya Ready for Pickup!",
                            EmeraldSoft,
                            EmeraldSuccess
                        )
                        customer.inProgressCount > 0 -> Triple(
                            "${customer.inProgressCount} In Stitching / Cutting (Inv #${customer.lastInvoiceNo})",
                            AtelierBlueSoft,
                            AtelierBlue
                        )
                        else -> Triple(
                            "All ${customer.deliveredCount} Order(s) Delivered",
                            IvoryPaper,
                            MutedSlate
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = statusBg
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(statusText, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = statusFg)
                            Text("All Orders & Drawings →", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = statusFg)
                        }
                    }

                    // Financial breakdown: Paid / Balance / Orders
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CustomerStatPill(
                            label = "Paid",
                            value = AtelierPrintManager.formatMoney(customer.totalPaid),
                            color = EmeraldSuccess,
                            modifier = Modifier.weight(1f)
                        )
                        CustomerStatPill(
                            label = "Balance Due",
                            value = AtelierPrintManager.formatMoney(customer.totalBalanceDue),
                            color = if (customer.totalBalanceDue > 0.0) CrimsonError else EmeraldSuccess,
                            modifier = Modifier.weight(1f)
                        )
                        CustomerStatPill(
                            label = "${customer.orderCount} Orders",
                            value = AtelierPrintManager.formatMoney(customer.totalSpend),
                            color = GoldDark,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (customer.vipTier == CustomerVipTier.REGULAR) {
                        val toVip = (1500.0 - customer.totalSpend).coerceAtLeast(0.0)
                        Text(
                            text = if (toVip > 0) "Spend ${AtelierPrintManager.formatMoney(toVip)} or 1 more order to reach VIP"
                            else "1 more order to reach VIP",
                            fontSize = 10.sp,
                            color = MutedSlate,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VipTierBadge(tier: CustomerVipTier) {
    val (bg, fg, border) = when (tier) {
        CustomerVipTier.GOLD_VIP -> Triple(NavyObsidian, BurnishedGold, BurnishedGold)
        CustomerVipTier.VIP -> Triple(AmberSoft, Color(0xFF92400E), BurnishedGold)
        CustomerVipTier.REGULAR -> Triple(IvoryPaper, MutedSlate, SlateBorder)
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (tier != CustomerVipTier.REGULAR) {
                Icon(
                    imageVector = if (tier == CustomerVipTier.GOLD_VIP) Icons.Default.WorkspacePremium else Icons.Default.Star,
                    contentDescription = null,
                    tint = if (tier == CustomerVipTier.GOLD_VIP) BurnishedGold else AmberHighlight,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = tier.label,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Black,
                color = fg
            )
        }
    }
}

@Composable
private fun CustomerStatPill(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = IvoryPaper,
        border = BorderStroke(1.dp, SandBorder)
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Text(label, fontSize = 9.5.sp, color = MutedSlate, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(value, fontSize = 11.5.sp, color = color, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomerDetailsDialog(
    shop: ShopSettingsEntity,
    customer: CustomerSummary,
    parseAbayas: (OrderEntity) -> List<BespokeAbayaItem>,
    onDismiss: () -> Unit,
    onNewOrderForCustomer: (CustomerSummary) -> Unit,
    onApplyPieceToOrder: ((CustomerSummary, BespokeAbayaItem, Boolean) -> Unit)? = null,
    onOpenPrint: (OrderEntity, DocPrintTab) -> Unit,
    onShareOrderPdf: (OrderEntity, DocPrintTab) -> Unit = { _, _ -> },
    onOpenSettlement: (OrderEntity) -> Unit,
    isFromBespokeDraft: Boolean = false
) {
    val context = LocalContext.current
    var zoomedImagePath by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 540.dp)
                .heightIn(max = 700.dp),
            shape = RoundedCornerShape(16.dp),
            color = PureWhite
        ) {
            Column {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NavyObsidian)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = customer.name,
                                color = PureWhite,
                                fontWeight = FontWeight.Black,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            VipTierBadge(tier = customer.vipTier)
                        }
                        Text(
                            text = "${customer.mobile} • ${customer.orders.size} Total Separate Order(s)",
                            color = GoldLight,
                            fontSize = 11.5.sp
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Clear, contentDescription = "Close", tint = PureWhite)
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Totals Row
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CustomerStatPill("Total Paid", AtelierPrintManager.formatMoney(customer.totalPaid), EmeraldSuccess, Modifier.weight(1f))
                        CustomerStatPill("Balance Due", AtelierPrintManager.formatMoney(customer.totalBalanceDue), if (customer.totalBalanceDue > 0) CrimsonError else EmeraldSuccess, Modifier.weight(1f))
                        CustomerStatPill("${customer.orderCount} Active", AtelierPrintManager.formatMoney(customer.totalSpend), GoldDark, Modifier.weight(1f))
                    }

                    // Quick Customer Actions
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                AtelierPrintManager.shareToWhatsApp(
                                    context,
                                    customer.mobile,
                                    "✨ *${shop.name}* ✨\nDear *${customer.name}*, warm greetings from *${shop.name}*!\n──────────\nعزيزتنا *${customer.name}*، تحية طيبة من *${shop.nameAr.ifBlank { shop.name }}* ✨🤍"
                                )
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("WhatsApp", fontSize = 11.5.sp, maxLines = 1, softWrap = false)
                        }
                        if (!isFromBespokeDraft) {
                            Button(
                                onClick = {
                                    onDismiss()
                                    onNewOrderForCustomer(customer)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldDark, contentColor = PureWhite),
                                modifier = Modifier.weight(1.3f).testTag("customer_new_order_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("New Clean Order", fontSize = 11.5.sp, maxLines = 1, softWrap = false)
                            }
                        }
                    }

                    Text(
                        text = "All Separate Orders (${customer.orders.size}) — Models, Sizes & Drawings",
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp,
                        color = NavyObsidian
                    )

                    customer.orders.forEachIndexed { orderIdx, o ->
                        val isDelivered = o.status == OrderStatus.DELIVERED
                        val isReady = o.status == OrderStatus.READY_FOR_DISPATCH
                        val isRefunded = o.status == OrderStatus.REFUNDED
                        val pieces = remember(o.invoiceNo, o.abayasJson) { parseAbayas(o) }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = PureWhite,
                            border = BorderStroke(
                                width = if (isReady || isRefunded) 1.5.dp else 1.2.dp,
                                color = when {
                                    isRefunded -> CrimsonError.copy(alpha = 0.6f)
                                    isReady -> EmeraldSuccess
                                    isDelivered -> SandBorder
                                    else -> SlateBorder
                                }
                            )
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Order ${orderIdx + 1}: #${o.invoiceNo}",
                                            fontWeight = FontWeight.Black,
                                            fontSize = 13.sp,
                                            color = NavyObsidian
                                        )
                                        Text(
                                            text = "Ordered: ${AtelierPrintManager.formatDateTime(o.dateIso)} • Due: ${o.deliveryDate.ifBlank { "-" }}",
                                            fontSize = 10.5.sp,
                                            color = MutedSlate
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = when {
                                            isRefunded -> CrimsonSoft
                                            isReady || isDelivered -> EmeraldSoft
                                            else -> AmberSoft
                                        }
                                    ) {
                                        Text(
                                            text = when {
                                                isRefunded -> "REFUNDED"
                                                isReady -> "READY PICKUP"
                                                else -> o.status
                                            },
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black,
                                            color = when {
                                                isRefunded -> CrimsonError
                                                isReady || isDelivered -> EmeraldSuccess
                                                else -> GoldDark
                                            },
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = if (isRefunded) {
                                        "Refunded: ${AtelierPrintManager.formatMoney(o.refundAmount)}" +
                                            (o.refundReason?.takeIf { it.isNotBlank() }?.let { " • $it" } ?: "")
                                    } else {
                                        "Total: ${AtelierPrintManager.formatMoney(o.grossTotal)} • Paid: ${AtelierPrintManager.formatMoney(o.advancePaid)} • Balance: ${AtelierPrintManager.formatMoney(o.balanceDue)}"
                                    },
                                    fontSize = 11.sp,
                                    color = if (isRefunded || o.balanceDue > 0) CrimsonError else EmeraldSuccess,
                                    fontWeight = FontWeight.SemiBold
                                )

                                pieces.forEachIndexed { pieceIdx, ab ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = IvoryPaper,
                                        border = BorderStroke(1.dp, SandBorder)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(9.dp),
                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Piece #${pieceIdx + 1} • Model ${ab.modelNumber} (${ab.fabric})",
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 11.5.sp,
                                                    color = AtelierBlue,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = AtelierPrintManager.formatMoney(ab.price),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                    color = NavyObsidian
                                                )
                                            }
                                            Text(
                                                text = "Tailor: ${ab.assignedTailor}",
                                                fontSize = 10.5.sp,
                                                color = MutedSlate
                                            )
                                            Text(
                                                text = "Sizes: Len ${ab.m.length} | Chest ${ab.m.chest} | Waist ${ab.m.waist} | Hip ${ab.m.hip} | Sleeve ${ab.m.sleeve} | Arm ${ab.m.armhole} | Neck ${ab.m.neckShoulder}",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = NavyObsidian
                                            )
                                            Text(
                                                text = "Sheila: ${ab.sheilaLength} × ${ab.sheilaWidth}" +
                                                    if (ab.notes.isNotBlank()) " | Notes: ${ab.notes}" else "",
                                                fontSize = 10.5.sp,
                                                color = MutedSlate
                                            )

                                            val pieceVisuals = listOf(
                                                "Photo" to ab.photoPath,
                                                "Model Sketch" to ab.modelSketchPath,
                                                "Extra Drawing" to ab.extraChartPath
                                            ).filter { (_, p) -> p.isNotBlank() && File(p).exists() }

                                            if (pieceVisuals.isNotEmpty()) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .horizontalScroll(rememberScrollState()),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    pieceVisuals.forEach { (lbl, path) ->
                                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                            AsyncImage(
                                                                model = File(path),
                                                                contentDescription = "$lbl (tap to zoom)",
                                                                contentScale = ContentScale.Fit,
                                                                modifier = Modifier
                                                                    .size(72.dp)
                                                                    .clip(RoundedCornerShape(8.dp))
                                                                    .background(PureWhite)
                                                                    .border(1.dp, SlateBorder, RoundedCornerShape(8.dp))
                                                                    .clickable { zoomedImagePath = path }
                                                            )
                                                            Text(lbl, fontSize = 9.sp, color = MutedSlate, fontWeight = FontWeight.SemiBold)
                                                        }
                                                    }
                                                }
                                            }

                                            if (onApplyPieceToOrder != null) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            onDismiss()
                                                            onApplyPieceToOrder(customer, ab, false)
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                        modifier = Modifier.weight(1f).height(32.dp)
                                                    ) {
                                                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(13.dp))
                                                        Spacer(modifier = Modifier.width(3.dp))
                                                        Text("Sizes Only", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                                    }
                                                    Button(
                                                        onClick = {
                                                            onDismiss()
                                                            onApplyPieceToOrder(customer, ab, true)
                                                        },
                                                        colors = ButtonDefaults.buttonColors(containerColor = GoldDark, contentColor = PureWhite),
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                        modifier = Modifier.weight(1f).height(32.dp)
                                                    ) {
                                                        Text("Reorder Model", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                if (!isFromBespokeDraft) {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(
                                            onClick = { onOpenPrint(o, DocPrintTab.ALL) },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.height(34.dp)
                                        ) {
                                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Print", fontSize = 11.sp)
                                        }
                                        Button(
                                            onClick = { onShareOrderPdf(o, DocPrintTab.CUSTOMER) },
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.height(34.dp)
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Customer PDF", fontSize = 11.sp)
                                        }
                                        OutlinedButton(
                                            onClick = { onShareOrderPdf(o, DocPrintTab.KOT) },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.height(34.dp)
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Master PDF", fontSize = 11.sp)
                                        }
                                        if (!isDelivered && !isRefunded) {
                                            OutlinedButton(
                                                onClick = {
                                                    AtelierPrintManager.shareToWhatsApp(
                                                        context = context,
                                                        rawPhone = o.mobile,
                                                        message = AtelierPrintManager.buildDueReminderWhatsAppMessage(shop, o)
                                                    )
                                                },
                                                border = BorderStroke(1.dp, GoldDark),
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    containerColor = AmberSoft,
                                                    contentColor = GoldDark
                                                ),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier.height(34.dp)
                                            ) {
                                                Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("WA Reminder", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                            Button(
                                                onClick = {
                                                    onDismiss()
                                                    onOpenSettlement(o)
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = AtelierBlue),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier.height(34.dp)
                                            ) {
                                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Settle & Deliver", fontSize = 11.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    zoomedImagePath?.let { path ->
        Dialog(onDismissRequest = { zoomedImagePath = null }) {
            Surface(
                modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp),
                shape = RoundedCornerShape(16.dp),
                color = PureWhite
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Customer Saved Drawing / Photo", fontWeight = FontWeight.Black, fontSize = 14.sp, color = NavyObsidian)
                        IconButton(onClick = { zoomedImagePath = null }) {
                            Icon(Icons.Default.Clear, contentDescription = "Close preview")
                        }
                    }
                    AsyncImage(
                        model = File(path),
                        contentDescription = "Zoomed saved drawing",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(PureWhite)
                            .border(1.dp, SlateBorder, RoundedCornerShape(10.dp))
                    )
                }
            }
        }
    }
}
