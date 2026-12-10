package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.data.BespokeAbayaItem
import com.example.data.OrderEntity
import com.example.data.OrderStatus
import com.example.data.ShopSettingsEntity
import com.example.ui.KotBannerState
import com.example.ui.theme.AmberHighlight
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AtelierBlue
import com.example.ui.theme.AtelierBlueSoft
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldDark
import com.example.ui.theme.IvoryPaper
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NavyObsidian
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SandBorder
import com.example.ui.theme.SlateBorder
import com.example.util.AtelierPrintManager
import com.example.util.DocPrintTab
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrdersAndDeliveryScreen(
    shop: ShopSettingsEntity,
    orders: List<OrderEntity>,
    searchQuery: String,
    statusFilter: String,
    parseAbayas: (OrderEntity) -> List<BespokeAbayaItem>,
    onSearchChange: (String) -> Unit,
    onStatusFilterChange: (String) -> Unit,
    onSyncCloud: () -> Unit,
    onNewOrderClick: () -> Unit,
    onOpenPrint: (OrderEntity, DocPrintTab) -> Unit,
    onOpenSettlement: (OrderEntity) -> Unit
) {
    val context = LocalContext.current
    val uncollected = orders.sumOf { it.balanceDue }
    val readyCount = orders.count { it.status == OrderStatus.READY_FOR_DISPATCH }

    val filtered = remember(orders, searchQuery, statusFilter) {
        val q = searchQuery.trim().lowercase()
        orders.filter { o ->
            val matchStatus = statusFilter == "all" || o.status == statusFilter
            val models = parseAbayas(o).joinToString(" ") { it.modelNumber }
            val matchQ = q.isEmpty() ||
                o.invoiceNo.lowercase().contains(q) ||
                o.customerName.lowercase().contains(q) ||
                o.mobile.lowercase().contains(q) ||
                models.lowercase().contains(q)
            matchStatus && matchQ
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("Total Orders", orders.size.toString(), NavyObsidian, Modifier.weight(1f))
                StatTile("Ready Pickup", readyCount.toString(), EmeraldSuccess, Modifier.weight(1f))
                StatTile("Pending Bal", AtelierPrintManager.formatMoney(uncollected), CrimsonError, Modifier.weight(1.3f))
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, SandBorder)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Orders & Delivery (${filtered.size})",
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            color = NavyObsidian
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = onSyncCloud, contentPadding = PaddingValues(horizontal = 10.dp)) {
                                Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Sync", fontSize = 11.5.sp)
                            }
                            Button(
                                onClick = onNewOrderClick,
                                colors = ButtonDefaults.buttonColors(containerColor = GoldDark),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("New Order", fontSize = 11.5.sp)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text("Search Customer, Mobile, Invoice #...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("all", OrderStatus.IN_CUTTING, OrderStatus.IN_STITCHING, OrderStatus.READY_FOR_DISPATCH, OrderStatus.DELIVERED).forEach { st ->
                            val selected = statusFilter == st
                            OutlinedButton(
                                onClick = { onStatusFilterChange(st) },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (selected) NavyObsidian else PureWhite,
                                    contentColor = if (selected) PureWhite else NavyObsidian
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Text(if (st == "all") "All" else st, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, SandBorder)
                ) {
                    Text(
                        "No bespoke orders found.",
                        color = MutedSlate,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(32.dp)
                    )
                }
            }
        } else {
            items(filtered, key = { it.invoiceNo }) { o ->
                val isDel = o.status == OrderStatus.DELIVERED
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PureWhite,
                    border = BorderStroke(1.5.dp, if (isDel) EmeraldSuccess else SandBorder)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "#${o.invoiceNo} • ${o.customerName} (${o.mobile})",
                                fontWeight = FontWeight.Black,
                                fontSize = 13.5.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isDel) EmeraldSoft else AtelierBlueSoft
                            ) {
                                Text(
                                    o.status,
                                    color = if (isDel) EmeraldSuccess else AtelierBlue,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Text(
                            "Due: ${o.deliveryDate.ifBlank { "-" }} • Gross: ${AtelierPrintManager.formatMoney(o.grossTotal)} • " +
                                "Balance: ${if (o.balanceDue > 0) AtelierPrintManager.formatMoney(o.balanceDue) else "0.00 AED (PAID)"}",
                            fontSize = 11.5.sp,
                            color = if (o.balanceDue > 0) CrimsonError else EmeraldSuccess,
                            fontWeight = FontWeight.SemiBold
                        )

                        if (!o.deliveredDateIso.isNullOrBlank()) {
                            Text(
                                "Delivered: ${AtelierPrintManager.formatDateTime(o.deliveredDateIso)} (${o.deliveredPaymentMethod ?: "Settled"})",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldSuccess
                            )
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { onOpenPrint(o, DocPrintTab.ALL) }) {
                                Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("3-in-1 Print", fontSize = 11.5.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    AtelierPrintManager.shareToWhatsApp(
                                        context,
                                        o.mobile,
                                        AtelierPrintManager.buildReadyWhatsAppMessage(shop, o)
                                    )
                                }
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("WhatsApp", fontSize = 11.5.sp)
                            }
                            if (!isDel) {
                                Button(
                                    onClick = { onOpenSettlement(o) },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                    modifier = Modifier.testTag("settle_deliver_${o.invoiceNo}")
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Settle & Deliver", fontSize = 11.5.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, SandBorder)
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontWeight = FontWeight.Black, fontSize = 15.sp, color = color)
            Text(label.uppercase(), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = MutedSlate)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CuttingKotScreen(
    orders: List<OrderEntity>,
    kotBanner: KotBannerState?,
    parseAbayas: (OrderEntity) -> List<BespokeAbayaItem>,
    onDismissBanner: () -> Unit,
    onTestBell: () -> Unit,
    onAdvanceStatus: (OrderEntity, String) -> Unit,
    onPrintGatePass: (OrderEntity) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        if (kotBanner != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFC2410C)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "NEW ORDER #${kotBanner.invoiceNo} • ${kotBanner.customerName} (${kotBanner.pieces} pc)",
                            color = PureWhite,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.5.sp,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissBanner) {
                            Icon(Icons.Default.Clear, contentDescription = "Dismiss banner", tint = PureWhite)
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, SandBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Cutting Master KOT Desk\n(Zero Customer Prices)",
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp,
                        color = NavyObsidian
                    )
                    OutlinedButton(onClick = onTestBell) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Test Bell", fontSize = 12.sp)
                    }
                }
            }
        }

        if (orders.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, SandBorder)
                ) {
                    Text(
                        "No cutting tickets yet.",
                        color = MutedSlate,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(32.dp)
                    )
                }
            }
        } else {
            items(orders, key = { it.invoiceNo }) { o ->
                val (nextStatus, nextLabel) = when (o.status) {
                    OrderStatus.IN_CUTTING -> OrderStatus.IN_STITCHING to "Start Stitching"
                    OrderStatus.IN_STITCHING -> OrderStatus.READY_FOR_DISPATCH to "Mark Ready"
                    OrderStatus.READY_FOR_DISPATCH -> OrderStatus.DELIVERED to "Deliver"
                    else -> "" to ""
                }
                val abayas = parseAbayas(o)

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PureWhite,
                    border = BorderStroke(
                        2.dp,
                        if (o.status == OrderStatus.READY_FOR_DISPATCH) EmeraldSuccess else SlateBorder
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("TICKET #${o.invoiceNo} • ${o.customerName}", fontWeight = FontWeight.Black, fontSize = 14.sp)
                                Text("Due: ${o.deliveryDate} • Stylist: ${o.staff}", fontSize = 11.sp, color = MutedSlate)
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (o.status == OrderStatus.DELIVERED) EmeraldSoft else AmberSoft
                            ) {
                                Text(
                                    o.status,
                                    color = if (o.status == OrderStatus.DELIVERED) EmeraldSuccess else AmberHighlight,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (o.status != OrderStatus.DELIVERED && nextStatus.isNotEmpty()) {
                                Button(
                                    onClick = { onAdvanceStatus(o, nextStatus) },
                                    colors = ButtonDefaults.buttonColors(containerColor = AtelierBlue)
                                ) {
                                    Text("$nextLabel →", fontSize = 12.sp)
                                }
                            }
                            OutlinedButton(onClick = { onPrintGatePass(o) }) {
                                Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Gate Pass", fontSize = 12.sp)
                            }
                        }

                        abayas.forEachIndexed { idx, ab ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = IvoryPaper,
                                border = BorderStroke(1.dp, SandBorder)
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        "Piece #${idx + 1} • ${ab.modelNumber} (${ab.fabric}) • ${ab.assignedTailor} (${ab.tailorPieceRate.toInt()} AED)",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        "Len: ${ab.m.length} | Chest: ${ab.m.chest} | Waist: ${ab.m.waist} | Hip: ${ab.m.hip} | Sleeve: ${ab.m.sleeve} | Arm: ${ab.m.armhole} | Neck/Sh: ${ab.m.neckShoulder}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = NavyObsidian
                                    )
                                    Text(
                                        "Sheila: ${ab.sheilaLength} × ${ab.sheilaWidth}" +
                                            if (ab.notes.isNotBlank()) " | Notes: ${ab.notes}" else "",
                                        fontSize = 11.sp,
                                        color = MutedSlate
                                    )
                                    val imgs = listOf(ab.photoPath, ab.modelSketchPath, ab.extraChartPath)
                                        .filter { it.isNotBlank() && File(it).exists() }
                                    if (imgs.isNotEmpty()) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            imgs.forEach { path ->
                                                AsyncImage(
                                                    model = File(path),
                                                    contentDescription = "Sketch or Photo",
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier
                                                        .size(72.dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(PureWhite)
                                                        .border(1.dp, SlateBorder, RoundedCornerShape(6.dp))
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
        }
    }
}

@Composable
fun DeliverySettlementDialog(
    order: OrderEntity,
    onDismiss: () -> Unit,
    onConfirm: (OrderEntity, String) -> Unit
) {
    var payMode by remember { mutableStateOf("Cash (نقداً)") }
    var menuOpen by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
            shape = RoundedCornerShape(16.dp),
            color = PureWhite
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF064E3B))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Clear Balance & Mark Delivered", color = PureWhite, fontWeight = FontWeight.Black, fontSize = 14.5.sp)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Clear, contentDescription = "Close", tint = PureWhite) }
                }

                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("#${order.invoiceNo}", fontSize = 18.sp, fontWeight = FontWeight.Black, color = AtelierBlue)
                        Text(order.customerName, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = IvoryPaper,
                        border = BorderStroke(1.dp, SandBorder)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Gross Total:", fontSize = 12.sp)
                                Text(AtelierPrintManager.formatMoney(order.grossTotal), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Advance Paid:", fontSize = 12.sp)
                                Text(AtelierPrintManager.formatMoney(order.advancePaid), fontWeight = FontWeight.Bold, color = EmeraldSuccess, fontSize = 12.sp)
                            }
                            HorizontalDivider()
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Remaining Balance:", fontWeight = FontWeight.Black, color = CrimsonError, fontSize = 14.sp)
                                Text(AtelierPrintManager.formatMoney(order.balanceDue), fontWeight = FontWeight.Black, color = CrimsonError, fontSize = 14.sp)
                            }
                        }
                    }

                    Box {
                        OutlinedTextField(
                            value = payMode,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Payment Mode for Balance") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Box(modifier = Modifier.matchParentSize().clickable { menuOpen = true })
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            listOf("Cash (نقداً)", "Card (بطاقة)", "Bank Transfer (تحويل بنكي)").forEach { m ->
                                DropdownMenuItem(
                                    text = { Text(m) },
                                    onClick = { payMode = m; menuOpen = false }
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = EmeraldSoft,
                        border = BorderStroke(1.dp, Color(0xFFA7F3D0))
                    ) {
                        Text(
                            "Clears balance to 0.00 AED, records delivery timestamp, and opens the 3-in-1 Print Center stamped with PAID / مدفوع بالكامل.",
                            fontSize = 11.5.sp,
                            color = Color(0xFF065F46),
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                HorizontalDivider(color = SandBorder)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(IvoryPaper)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(
                        onClick = { onConfirm(order, payMode) },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                        modifier = Modifier.testTag("confirm_settlement_button")
                    ) {
                        Text("Confirm & Deliver")
                    }
                }
            }
        }
    }
}
