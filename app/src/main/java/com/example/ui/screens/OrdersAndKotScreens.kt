package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Undo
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.data.BespokeAbayaItem
import com.example.data.CustomerCallRecord
import com.example.data.CustomerSummary
import com.example.data.CustomerVipTier
import com.example.data.OrderCancelRequest
import com.example.data.OrderEntity
import com.example.data.OrderStatus
import com.example.data.ShopSettingsEntity
import com.example.data.StaffEntity
import com.example.data.TailorEntity
import com.example.ui.KotBannerState
import com.example.ui.components.DueDateColumnCard
import com.example.ui.components.DueDateNotificationBanner
import com.example.ui.components.DueDateStatusPill
import com.example.ui.components.OrderProgressSummaryRow
import com.example.ui.components.WorkshopProgressSummaryRow
import com.example.ui.components.liquidGlassRim
import com.example.ui.modals.BarcodeScannerDialog
import com.example.ui.modals.ManagerApprovalPinDialog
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
import com.example.ui.theme.IvoryPaper
import com.example.ui.theme.LocalKifafColors
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NavyObsidian
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SandBorder
import com.example.ui.theme.SlateBorder
import com.example.util.AtelierPrintManager
import com.example.util.CustomerCallLogStore
import com.example.util.DocPrintTab
import com.example.util.DueDateUtils
import com.example.util.QrCodeGenerator
import com.example.util.WeeklyPendingOrderInfo
import com.example.util.WeeklyReminderRecord
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun isReadyStatus(status: String): Boolean {
    val clean = status.trim()
    return clean.equals(OrderStatus.READY_FOR_DISPATCH, ignoreCase = true) ||
        clean.equals("Ready Pickup", ignoreCase = true)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrdersAndDeliveryScreen(
    shop: ShopSettingsEntity,
    orders: List<OrderEntity>,
    customers: List<CustomerSummary>,
    callLogs: List<CustomerCallRecord> = emptyList(),
    weeklyReminders: Map<String, WeeklyReminderRecord> = emptyMap(),
    searchQuery: String,
    statusFilter: String,
    canManageBills: Boolean,
    parseAbayas: (OrderEntity) -> List<BespokeAbayaItem>,
    onSearchChange: (String) -> Unit,
    onStatusFilterChange: (String) -> Unit,
    onRecordWeeklyReminder: (String) -> Unit = {},
    onCallCustomer: (String, String, String) -> Unit = { _, _, _ -> },
    onSyncCloud: () -> Unit,
    onNewOrderClick: () -> Unit,
    onStartOrderForCustomer: (CustomerSummary) -> Unit,
    onStartOrderWithPiece: (CustomerSummary, BespokeAbayaItem, Boolean) -> Unit,
    onOpenPrint: (OrderEntity, DocPrintTab) -> Unit,
    onOpenSettlement: (OrderEntity) -> Unit,
    onRefundOrder: (OrderEntity, Double, String) -> Unit,
    onDeleteOrder: (OrderEntity) -> Unit,
    onLookupBill: (String) -> Boolean = { false },
    cancelRequests: List<OrderCancelRequest> = emptyList(),
    onVerifyManagerPin: (String) -> StaffEntity? = { null },
    onRequestCancelOrder: (OrderEntity, Double, String) -> Unit = { _, _, _ -> },
    onCancelOrder: (OrderEntity, Double, String, String?) -> Unit = { _, _, _, _ -> },
    onRejectCancelRequest: (OrderCancelRequest) -> Unit = {}
) {
    val context = LocalContext.current
    val kc = LocalKifafColors.current
    var activeTab by remember { mutableStateOf(0) } // 0 = Orders, 1 = VIP & Clients
    var customerFilter by remember { mutableStateOf(CustomerFilterMode.ALL) }
    var selectedCustomer by remember { mutableStateOf<CustomerSummary?>(null) }
    var phoneKeypadMode by remember { mutableStateOf(false) }
    var showBillScanner by remember { mutableStateOf(false) }
    var orderToRefund by remember { mutableStateOf<OrderEntity?>(null) }
    var orderToCancel by remember { mutableStateOf<OrderEntity?>(null) }
    var orderToDelete by remember { mutableStateOf<OrderEntity?>(null) }
    var pendingCancelPinData by remember { mutableStateOf<Triple<OrderEntity, Double, String>?>(null) }

    val pendingCancelInvSet = remember(cancelRequests) {
        cancelRequests.map { it.invoiceNo.trim().uppercase() }.toSet()
    }
    val orderStats = remember(orders) { DueDateUtils.computeOrderProgressStats(orders) }
    val weeklyPendingOrders = remember(orders, weeklyReminders) {
        DueDateUtils.findWeeklyPendingOrders(orders, weeklyReminders)
    }
    val weeklyPendingSet = remember(weeklyPendingOrders) {
        weeklyPendingOrders.map { it.order.invoiceNo }.toSet()
    }
    val uncollected = orders.filter { !OrderStatus.isClosedOut(it.status) }.sumOf { it.balanceDue }

    val filtered = remember(orders, searchQuery, statusFilter, weeklyPendingSet) {
        val q = searchQuery.trim().lowercase()
        val qDigits = q.filter { it.isDigit() }
        orders.filter { o ->
            val matchStatus = when (statusFilter) {
                "all" -> true
                "pending" -> o.status != OrderStatus.DELIVERED && !OrderStatus.isClosedOut(o.status)
                "due_soon" -> {
                    val info = DueDateUtils.evaluateOrderDue(o)
                    info != null && info.daysRemaining <= 3
                }
                "weekly_overdue" -> o.invoiceNo in weeklyPendingSet
                OrderStatus.READY_FOR_DISPATCH -> isReadyStatus(o.status)
                else -> o.status == statusFilter
            }
            val models = parseAbayas(o).joinToString(" ") { it.modelNumber }
            val mobileDigits = o.mobile.filter { it.isDigit() }
            val matchQ = q.isEmpty() ||
                o.invoiceNo.lowercase().contains(q) ||
                o.customerName.lowercase().contains(q) ||
                o.mobile.lowercase().contains(q) ||
                (qDigits.length >= 2 && mobileDigits.contains(qDigits)) ||
                models.lowercase().contains(q)
            matchStatus && matchQ
        }.sortedWith(DueDateUtils.orderNewestFirstComparator)
    }

    val filteredCustomers = remember(customers, searchQuery, customerFilter) {
        val q = searchQuery.trim().lowercase()
        val qDigits = q.filter { it.isDigit() }
        val base = customers.filter { c ->
            val matchQ = q.isEmpty() ||
                c.name.lowercase().contains(q) ||
                c.mobile.lowercase().contains(q) ||
                (qDigits.length >= 2 && c.normalizedDigits.contains(qDigits)) ||
                c.orders.any { it.invoiceNo.lowercase().contains(q) }
            val matchMode = when (customerFilter) {
                CustomerFilterMode.ALL -> true
                CustomerFilterMode.READY -> c.readyCount > 0
                CustomerFilterMode.VIP_ONLY -> c.vipTier != CustomerVipTier.REGULAR
                CustomerFilterMode.TOP_PAID -> c.totalPaid > 0.0
            }
            matchQ && matchMode
        }
        if (customerFilter == CustomerFilterMode.TOP_PAID) base.sortedByDescending { it.totalPaid } else base
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val sidePad = if (maxWidth > 1120.dp) ((maxWidth - 1120.dp) / 2) + 14.dp else 14.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(start = sidePad, end = sidePad, top = 14.dp, bottom = 24.dp)
        ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OrderProgressSummaryRow(
                    stats = orderStats,
                    onClickCompleted = {
                        activeTab = 0
                        onStatusFilterChange(OrderStatus.DELIVERED)
                    },
                    onClickPending = {
                        activeTab = 0
                        onStatusFilterChange("pending")
                    },
                    onClickDueSoon = {
                        activeTab = 0
                        onStatusFilterChange("due_soon")
                    }
                )
                Text(
                    text = "Uncollected Balance: ${AtelierPrintManager.formatMoney(uncollected)}",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (uncollected > 0) kc.crimson else kc.emerald,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }

        if (canManageBills && cancelRequests.isNotEmpty()) {
            item {
                PendingCancelRequestsCard(
                    requests = cancelRequests,
                    orders = orders,
                    onApprove = { req, order ->
                        onCancelOrder(order, req.refundAmount, req.reason, null)
                    },
                    onReject = onRejectCancelRequest
                )
            }
        }

        if (orderStats.urgentTwoDayOrders.isNotEmpty()) {
            item {
                DueDateNotificationBanner(
                    urgentTwoDayOrders = orderStats.urgentTwoDayOrders,
                    onOrderClick = { o -> onOpenPrint(o, DocPrintTab.ALL) },
                    onSendReminder = { o ->
                        AtelierPrintManager.shareToWhatsApp(
                            context = context,
                            rawPhone = o.mobile,
                            message = AtelierPrintManager.buildDueReminderWhatsAppMessage(shop, o)
                        )
                    }
                )
            }
        }

        item {
            DueDateColumnCard(
                stats = orderStats,
                onOrderClick = { o -> onOpenPrint(o, DocPrintTab.ALL) }
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(if (kc.isGlassStyle) 22.dp else 12.dp),
                color = kc.cardBg,
                border = if (kc.isGlassStyle) null else BorderStroke(1.dp, kc.sandBorder),
                shadowElevation = if (kc.isGlassStyle) 6.dp else 0.dp,
                modifier = if (kc.isGlassStyle) Modifier.liquidGlassRim(22.dp, isDark = kc.isDark) else Modifier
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
                            color = kc.textPrimary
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
                        placeholder = { Text("Enter Mobile, Name, Invoice # or Scan Bill Barcode") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { showBillScanner = true },
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("orders_scan_bill_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.QrCodeScanner,
                                        contentDescription = "Scan Bill Barcode / QR",
                                        tint = kc.blue
                                    )
                                }
                                IconButton(
                                    onClick = { phoneKeypadMode = !phoneKeypadMode },
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("orders_phone_keypad_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (phoneKeypadMode) Icons.Default.Keyboard else Icons.Default.Dialpad,
                                        contentDescription = if (phoneKeypadMode) "Switch to text keyboard" else "Switch to phone keypad",
                                        tint = if (phoneKeypadMode) kc.goldText else kc.textMuted
                                    )
                                }
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { onSearchChange("") },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Default.Clear, contentDescription = "Clear search")
                                    }
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (phoneKeypadMode) KeyboardType.Phone else KeyboardType.Text,
                            imeAction = ImeAction.Search
                        ),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                if (searchQuery.isNotBlank()) {
                                    onLookupBill(searchQuery)
                                }
                            }
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("orders_search_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { activeTab = 0 },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (activeTab == 0) NavyObsidian else kc.cardBg,
                                contentColor = if (activeTab == 0) PureWhite else kc.textPrimary
                            ),
                            border = BorderStroke(1.dp, if (activeTab == 0) BurnishedGold else kc.slateBorder),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f).height(36.dp).testTag("tab_orders_list")
                        ) {
                            Text("Orders (${filtered.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { activeTab = 1 },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (activeTab == 1) BurnishedGold else kc.cardBg,
                                contentColor = if (activeTab == 1) NavyObsidian else kc.textPrimary
                            ),
                            border = BorderStroke(1.dp, if (activeTab == 1) GoldDark else kc.slateBorder),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f).height(36.dp).testTag("tab_clients_vip")
                        ) {
                            Text("VIP (${filteredCustomers.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { activeTab = 2 },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (activeTab == 2) CrimsonError else kc.crimsonSoft,
                                contentColor = if (activeTab == 2) PureWhite else kc.crimson
                            ),
                            border = BorderStroke(1.dp, kc.crimson),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1.15f).height(36.dp).testTag("tab_weekly_overdue")
                        ) {
                            Text("7+ Days (${weeklyPendingOrders.size})", fontSize = 11.sp, fontWeight = FontWeight.Black, maxLines = 1)
                        }
                    }

                    if (activeTab == 0) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "all" to "All",
                                "pending" to "Pending (${orderStats.pendingOrders})",
                                "weekly_overdue" to "7+ Days (${weeklyPendingOrders.size})",
                                "due_soon" to "Due ≤3d (${orderStats.nearDueThreeDayOrders.size})",
                                OrderStatus.IN_CUTTING to OrderStatus.IN_CUTTING,
                                OrderStatus.IN_STITCHING to OrderStatus.IN_STITCHING,
                                OrderStatus.READY_FOR_DISPATCH to OrderStatus.READY_FOR_DISPATCH,
                                OrderStatus.DELIVERED to "Completed (${orderStats.completedOrders})",
                                OrderStatus.REFUNDED to OrderStatus.REFUNDED,
                                OrderStatus.CANCELLED to OrderStatus.CANCELLED
                            ).forEach { (st, lbl) ->
                                val selected = statusFilter == st
                                OutlinedButton(
                                    onClick = { onStatusFilterChange(st) },
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (selected) NavyObsidian else kc.cardBg,
                                        contentColor = if (selected) PureWhite else kc.textPrimary
                                    ),
                                    border = BorderStroke(1.dp, if (selected) BurnishedGold else kc.slateBorder),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Text(lbl, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (activeTab == 0 && searchQuery.trim().length >= 2 && filteredCustomers.isNotEmpty()) {
            items(filteredCustomers.take(2), key = { "quick_${it.key}" }) { matchedClient ->
                val isReady = matchedClient.readyCount > 0
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { selectedCustomer = matchedClient },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isReady) kc.emeraldSoft else kc.amberSoft,
                    border = BorderStroke(1.5.dp, if (isReady) kc.emerald else BurnishedGold)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "${matchedClient.name} • ${matchedClient.mobile}",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 13.sp,
                                    color = kc.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                VipTierBadge(tier = matchedClient.vipTier)
                            }
                            Text(
                                text = when {
                                    matchedClient.readyCount > 0 -> "${matchedClient.readyCount} Abaya Ready for Pickup • Bal: ${AtelierPrintManager.formatMoney(matchedClient.totalBalanceDue)}"
                                    matchedClient.inProgressCount > 0 -> "${matchedClient.inProgressCount} In Workshop • Paid: ${AtelierPrintManager.formatMoney(matchedClient.totalPaid)}"
                                    matchedClient.deliveredCount > 0 -> "${matchedClient.deliveredCount} Order(s) Delivered • Paid: ${AtelierPrintManager.formatMoney(matchedClient.totalPaid)}" +
                                        (if (matchedClient.cancelledCount > 0) " • ${matchedClient.cancelledCount} Cancelled" else "")
                                    matchedClient.cancelledCount > 0 -> "${matchedClient.cancelledCount} Cancelled Order(s) • Tap for Saved Measurements"
                                    matchedClient.refundedCount > 0 -> "${matchedClient.refundedCount} Refunded Order(s) • Tap for Saved Measurements"
                                    else -> "${matchedClient.orders.size} Order(s) in History"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    isReady -> kc.emerald
                                    matchedClient.deliveredCount == 0 && matchedClient.inProgressCount == 0 && (matchedClient.cancelledCount > 0 || matchedClient.refundedCount > 0) -> kc.crimson
                                    else -> kc.amberOnSoft
                                }
                            )
                        }
                        Text("Details →", fontSize = 11.sp, fontWeight = FontWeight.Black, color = kc.blue)
                    }
                }
            }
        }

        if (activeTab == 1) {
            customersDirectoryItems(
                allCustomers = customers,
                filteredCustomers = filteredCustomers,
                filterMode = customerFilter,
                callLogs = callLogs,
                onCallCustomer = onCallCustomer,
                onChangeFilter = { customerFilter = it },
                onSelectCustomer = { selectedCustomer = it }
            )
        } else if (activeTab == 2) {
            item {
                val totalOverdueBal = weeklyPendingOrders.sumOf { it.order.balanceDue.coerceAtLeast(0.0) }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = kc.crimsonSoft,
                    border = BorderStroke(1.5.dp, kc.crimson)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Uncollected & Overdue (7+ Days)",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 14.5.sp,
                                    color = kc.crimson
                                )
                                Text(
                                    "${weeklyPendingOrders.size} order(s) waiting 1+ week • Bal: ${AtelierPrintManager.formatMoney(totalOverdueBal)}",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = kc.textPrimary
                                )
                            }
                            Button(
                                onClick = {
                                    AtelierPrintManager.printWeeklyPendingReport(
                                        context = context,
                                        shop = shop,
                                        items = weeklyPendingOrders
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AtelierBlue),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("print_weekly_overdue_report_btn")
                            ) {
                                Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Print Report", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Text(
                            "Lists uncollected Ready or Overdue orders past 7+ days (1+ week). Send weekly bilingual English + Arabic WhatsApp reminders and track every reminder sent.",
                            fontSize = 11.sp,
                            color = kc.textMuted
                        )
                    }
                }
            }
            if (weeklyPendingOrders.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = kc.emeraldSoft,
                        border = BorderStroke(1.dp, kc.emerald)
                    ) {
                        Text(
                            "Great! No orders have been waiting or overdue for 7+ days.",
                            color = kc.emerald,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }
            } else {
                items(weeklyPendingOrders, key = { "wk_${it.order.invoiceNo}" }) { info ->
                    val o = info.order
                    val remLabel = when {
                        info.reminderCount == 0 -> "No Weekly Reminder Sent Yet"
                        info.isWeeklyReminderDue -> "Weekly Reminder Due Again (Sent ${info.reminderCount}x)"
                        else -> "Reminded ${
                            SimpleDateFormat("dd MMM", Locale.US).format(Date(info.lastReminderMillis ?: 0L))
                        } (${info.reminderCount}x)"
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = kc.cardBg,
                        border = BorderStroke(1.5.dp, if (info.isWeeklyReminderDue) kc.crimson else kc.emerald)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("#${o.invoiceNo} • ${o.customerName}", fontWeight = FontWeight.Black, fontSize = 14.sp, color = kc.textPrimary)
                                    Text("${o.mobile} • Status: ${o.status}", fontSize = 11.5.sp, color = kc.blue, fontWeight = FontWeight.SemiBold)
                                }
                                Surface(shape = RoundedCornerShape(999.dp), color = kc.crimsonSoft, border = BorderStroke(1.dp, kc.crimson)) {
                                    Text(
                                        "${info.weeksWaiting}W+ (${info.daysWaiting}d)",
                                        color = kc.crimson,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                "Billed: ${AtelierPrintManager.formatDateTime(o.dateIso, o.createdAtMillis)} • Due: ${info.formattedDueDate} • Balance: ${AtelierPrintManager.formatMoney(o.balanceDue.coerceAtLeast(0.0))}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (o.balanceDue > 0) kc.crimson else kc.emerald
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (info.isWeeklyReminderDue) kc.amberSoft else kc.emeraldSoft
                            ) {
                                Text(
                                    remLabel,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (info.isWeeklyReminderDue) kc.amberOnSoft else kc.emerald,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (o.mobile.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            dialAndLogCustomerCall(
                                                context = context,
                                                customerName = o.customerName,
                                                mobile = o.mobile,
                                                invoiceNo = o.invoiceNo,
                                                onCallCustomer = onCallCustomer
                                            )
                                        },
                                        border = BorderStroke(1.dp, kc.emerald),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = kc.emeraldSoft,
                                            contentColor = kc.emerald
                                        ),
                                        modifier = Modifier.testTag("weekly_call_${o.invoiceNo}")
                                    ) {
                                        Icon(Icons.Default.Call, contentDescription = "Call ${o.customerName}", modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Call", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Button(
                                    onClick = {
                                        onRecordWeeklyReminder(o.invoiceNo)
                                        AtelierPrintManager.shareToWhatsApp(
                                            context = context,
                                            rawPhone = o.mobile,
                                            message = AtelierPrintManager.buildWeeklyPendingReminderWhatsAppMessage(shop, info)
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                    modifier = Modifier.testTag("weekly_wa_${o.invoiceNo}")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Weekly WA", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = { onOpenSettlement(o) },
                                    colors = ButtonDefaults.buttonColors(containerColor = AtelierBlue)
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Settle & Deliver", fontSize = 11.5.sp)
                                }
                                OutlinedButton(onClick = { onOpenPrint(o, DocPrintTab.ALL) }) {
                                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Print", fontSize = 11.5.sp)
                                }
                            }
                        }
                    }
                }
            }
        } else if (filtered.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = kc.cardBg,
                    border = BorderStroke(1.dp, kc.sandBorder)
                ) {
                    Text(
                        "No bespoke orders found.",
                        color = kc.textMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(32.dp)
                    )
                }
            }
        } else {
            items(filtered, key = { it.invoiceNo }) { o ->
                val isDel = o.status == OrderStatus.DELIVERED
                val isReady = isReadyStatus(o.status)
                val isCancelled = OrderStatus.isCancelled(o.status)
                val isRefunded = OrderStatus.isClosedOut(o.status)
                val hasPendingCancel = !isRefunded && !isDel && (o.invoiceNo.trim().uppercase() in pendingCancelInvSet)
                val matchedCustomer = customers.firstOrNull { c -> c.orders.any { it.invoiceNo == o.invoiceNo } }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = kc.cardBg,
                    border = BorderStroke(
                        width = if (isReady || isDel || isRefunded) 1.5.dp else 1.dp,
                        color = when {
                            isRefunded -> kc.crimson.copy(alpha = 0.65f)
                            isReady -> kc.emerald
                            isDel -> kc.emerald.copy(alpha = 0.6f)
                            else -> kc.sandBorder
                        }
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(enabled = matchedCustomer != null) {
                                        selectedCustomer = matchedCustomer
                                    }
                            ) {
                                Text(
                                    "#${o.invoiceNo} • ${o.customerName}",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 13.5.sp,
                                    color = kc.textPrimary
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        o.mobile,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = kc.blue
                                    )
                                    if (matchedCustomer != null && matchedCustomer.vipTier != CustomerVipTier.REGULAR) {
                                        VipTierBadge(tier = matchedCustomer.vipTier)
                                    }
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = when {
                                    isRefunded -> kc.crimsonSoft
                                    isDel || isReady -> kc.emeraldSoft
                                    else -> kc.blueSoft
                                }
                            ) {
                                Text(
                                    text = when {
                                        isCancelled -> "CANCELLED"
                                        isRefunded -> "REFUNDED"
                                        isReady -> "READY PICKUP"
                                        else -> o.status
                                    },
                                    color = when {
                                        isRefunded -> kc.crimson
                                        isDel || isReady -> kc.emerald
                                        else -> kc.blue
                                    },
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        if (hasPendingCancel) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = kc.amberSoft,
                                border = BorderStroke(1.dp, BurnishedGold)
                            ) {
                                Text(
                                    text = "⏳ Cancel Approval Pending — Waiting for Owner",
                                    color = kc.goldText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = "Billed: ${AtelierPrintManager.formatDateTime(o.dateIso, o.createdAtMillis)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = kc.textMuted
                        )

                        if (isRefunded) {
                            Text(
                                text = (if (isCancelled) "Cancelled" else "Refunded") +
                                    ": ${AtelierPrintManager.formatMoney(o.refundAmount)}" +
                                    (o.refundReason?.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""),
                                fontSize = 11.5.sp,
                                color = kc.crimson,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Text(
                                "Due: ${o.deliveryDate.ifBlank { "-" }} • Gross: ${AtelierPrintManager.formatMoney(o.grossTotal)} • " +
                                    "Balance: ${if (o.balanceDue > 0) AtelierPrintManager.formatMoney(o.balanceDue) else "0.00 AED (PAID)"}",
                                fontSize = 11.5.sp,
                                color = if (o.balanceDue > 0) kc.crimson else kc.emerald,
                                fontWeight = FontWeight.SemiBold
                            )
                            DueDateStatusPill(order = o)
                        }

                        if (!o.deliveredDateIso.isNullOrBlank() && !isRefunded) {
                            Text(
                                "Delivered: ${AtelierPrintManager.formatDateTime(o.deliveredDateIso, o.createdAtMillis)} (${o.deliveredPaymentMethod ?: "Settled"})",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = kc.emerald
                            )
                        }

                        val orderDigits = CustomerCallLogStore.normalizeDigits(o.mobile)
                        val latestCallForOrder = remember(o.invoiceNo, orderDigits, callLogs) {
                            callLogs.firstOrNull { log ->
                                log.invoiceNo == o.invoiceNo ||
                                    (orderDigits.isNotEmpty() && log.normalizedDigits == orderDigits)
                            }
                        }
                        if (latestCallForOrder != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Default.History, contentDescription = null, tint = kc.blue, modifier = Modifier.size(13.dp))
                                Text(
                                    text = "Last Call: ${latestCallForOrder.dateTimeDisplay}" +
                                        (if (latestCallForOrder.calledBy.isNotBlank()) " by ${latestCallForOrder.calledBy}" else ""),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = kc.blue
                                )
                            }
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (o.mobile.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        dialAndLogCustomerCall(
                                            context = context,
                                            customerName = o.customerName,
                                            mobile = o.mobile,
                                            invoiceNo = o.invoiceNo,
                                            onCallCustomer = onCallCustomer
                                        )
                                    },
                                    border = BorderStroke(1.2.dp, kc.emerald),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = kc.emeraldSoft,
                                        contentColor = kc.emerald
                                    ),
                                    modifier = Modifier.testTag("call_customer_order_${o.invoiceNo}")
                                ) {
                                    Icon(Icons.Default.Call, contentDescription = "Call Customer", modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Call", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            OutlinedButton(onClick = { onOpenPrint(o, DocPrintTab.ALL) }) {
                                Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("3-in-1 Print", fontSize = 11.5.sp)
                            }
                            Button(
                                onClick = {
                                    AtelierPrintManager.shareBespokePdfToWhatsApp(
                                        context = context,
                                        shop = shop,
                                        order = o,
                                        abayas = parseAbayas(o),
                                        tab = DocPrintTab.CUSTOMER
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                modifier = Modifier.testTag("customer_pdf_${o.invoiceNo}")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Customer PDF", fontSize = 11.5.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    AtelierPrintManager.shareBespokePdfToWhatsApp(
                                        context = context,
                                        shop = shop,
                                        order = o,
                                        abayas = parseAbayas(o),
                                        tab = DocPrintTab.KOT
                                    )
                                },
                                modifier = Modifier.testTag("master_pdf_${o.invoiceNo}")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Master PDF", fontSize = 11.5.sp)
                            }
                            val waStatusLabel = when {
                                isReadyStatus(o.status) -> "WA Ready ✨"
                                o.status == OrderStatus.DELIVERED -> "WA Receipt"
                                else -> "WA Status"
                            }
                            OutlinedButton(
                                onClick = {
                                    AtelierPrintManager.shareToWhatsApp(
                                        context = context,
                                        rawPhone = o.mobile,
                                        message = AtelierPrintManager.buildOrderStatusWhatsAppMessage(shop, o)
                                    )
                                },
                                border = BorderStroke(
                                    1.2.dp,
                                    if (isReadyStatus(o.status)) GoldDark else kc.emerald
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (isReadyStatus(o.status)) kc.amberSoft else kc.emeraldSoft,
                                    contentColor = if (isReadyStatus(o.status)) kc.amberOnSoft else kc.emerald
                                ),
                                modifier = Modifier.testTag("whatsapp_status_${o.invoiceNo}")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(waStatusLabel, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                            if (!isDel && !isRefunded) {
                                OutlinedButton(
                                    onClick = {
                                        AtelierPrintManager.shareToWhatsApp(
                                            context = context,
                                            rawPhone = o.mobile,
                                            message = AtelierPrintManager.buildDueReminderWhatsAppMessage(shop, o)
                                        )
                                    },
                                    border = BorderStroke(1.2.dp, GoldDark),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = kc.amberSoft,
                                        contentColor = kc.amberOnSoft
                                    ),
                                    modifier = Modifier.testTag("whatsapp_reminder_${o.invoiceNo}")
                                ) {
                                    Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("⏰ Reminder", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = { onOpenSettlement(o) },
                                    colors = ButtonDefaults.buttonColors(containerColor = AtelierBlue),
                                    modifier = Modifier.testTag("settle_deliver_${o.invoiceNo}")
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Settle & Deliver", fontSize = 11.5.sp)
                                }
                                OutlinedButton(
                                    onClick = { orderToCancel = o },
                                    border = BorderStroke(1.2.dp, CrimsonError),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError),
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("cancel_order_${o.invoiceNo}")
                                ) {
                                    Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (hasPendingCancel && !canManageBills) "Pending Cancel" else "Cancel Order", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (canManageBills) {
                                if (!isRefunded) {
                                    OutlinedButton(
                                        onClick = { orderToRefund = o },
                                        border = BorderStroke(1.dp, AmberHighlight),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AmberHighlight),
                                        modifier = Modifier.testTag("refund_order_${o.invoiceNo}")
                                    ) {
                                        Icon(Icons.Default.Undo, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Refund", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { orderToDelete = o },
                                    border = BorderStroke(1.dp, CrimsonError),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError),
                                    modifier = Modifier.testTag("delete_order_${o.invoiceNo}")
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Delete", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }

    if (showBillScanner) {
        BarcodeScannerDialog(
            cartItems = emptyList(),
            onScanBarcode = { code ->
                if (!onLookupBill(code)) {
                    onSearchChange(code)
                    showBillScanner = false
                }
                null
            },
            onLookupBill = { code ->
                val found = onLookupBill(code)
                if (found) showBillScanner = false
                found
            },
            onAddModelWithBarcode = null,
            onProceedToBill = { showBillScanner = false },
            onDismiss = { showBillScanner = false }
        )
    }

    selectedCustomer?.let { customer ->
        CustomerDetailsDialog(
            shop = shop,
            customer = customer,
            callLogs = callLogs,
            onCallCustomer = onCallCustomer,
            parseAbayas = parseAbayas,
            onDismiss = { selectedCustomer = null },
            onNewOrderForCustomer = onStartOrderForCustomer,
            onApplyPieceToOrder = onStartOrderWithPiece,
            onOpenPrint = onOpenPrint,
            onShareOrderPdf = { orderItem, tab ->
                AtelierPrintManager.shareBespokePdfToWhatsApp(
                    context = context,
                    shop = shop,
                    order = orderItem,
                    abayas = parseAbayas(orderItem),
                    tab = tab
                )
            },
            onOpenSettlement = onOpenSettlement
        )
    }

    orderToRefund?.let { target ->
        RefundBespokeOrderDialog(
            order = target,
            onDismiss = { orderToRefund = null },
            onConfirm = { amount, reason ->
                orderToRefund = null
                onRefundOrder(target, amount, reason)
            }
        )
    }

    orderToCancel?.let { target ->
        CancelBespokeOrderDialog(
            order = target,
            isAdmin = canManageBills,
            onDismiss = { orderToCancel = null },
            onDirectCancel = { amount, reason ->
                orderToCancel = null
                onCancelOrder(target, amount, reason, null)
            },
            onRequestOwnerApproval = { amount, reason ->
                orderToCancel = null
                onRequestCancelOrder(target, amount, reason)
            },
            onRequestOwnerPin = { amount, reason ->
                orderToCancel = null
                pendingCancelPinData = Triple(target, amount, reason)
            }
        )
    }

    pendingCancelPinData?.let { (target, amount, reason) ->
        ManagerApprovalPinDialog(
            title = "Owner Approval: Cancel #${target.invoiceNo}",
            subtitle = "Enter an Owner / Admin PIN to immediately cancel ${target.customerName}'s order (${AtelierPrintManager.formatMoney(target.grossTotal)}).",
            onVerifyPin = onVerifyManagerPin,
            onApproved = { ownerName ->
                pendingCancelPinData = null
                onCancelOrder(target, amount, reason, ownerName)
            },
            onDismiss = { pendingCancelPinData = null }
        )
    }

    orderToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { orderToDelete = null },
            title = { Text("Delete Bill #${target.invoiceNo}?", fontWeight = FontWeight.Black) },
            text = {
                Text("This permanently deletes ${target.customerName}'s bill (${AtelierPrintManager.formatMoney(target.grossTotal)}) from this phone and Google Sheets sync. This cannot be undone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        orderToDelete = null
                        onDeleteOrder(target)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError),
                    modifier = Modifier.testTag("confirm_delete_order_btn")
                ) {
                    Text("Delete Bill", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { orderToDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StatTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    val kc = LocalKifafColors.current
    val tileRadius = if (kc.isGlassStyle) 18.dp else 12.dp
    Surface(
        modifier = modifier.then(
            if (kc.isGlassStyle) Modifier.liquidGlassRim(tileRadius, isDark = kc.isDark, strokeWidth = 1.2.dp)
            else Modifier
        ),
        shape = RoundedCornerShape(tileRadius),
        color = kc.cardBg,
        border = if (kc.isGlassStyle) null else BorderStroke(1.dp, kc.sandBorder),
        shadowElevation = if (kc.isGlassStyle) 4.dp else 0.dp
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontWeight = FontWeight.Black, fontSize = 15.sp, color = color)
            Text(label.uppercase(), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = kc.textMuted)
        }
    }
}

private fun normalizeTailorKey(raw: String): String {
    return raw.substringBefore("(").trim().lowercase()
}

private fun pieceMatchesTailor(pieceTailor: String, activeTailorName: String): Boolean {
    val activeKey = normalizeTailorKey(activeTailorName)
    val pieceKey = normalizeTailorKey(pieceTailor)
    if (activeKey.isBlank() || pieceKey.isBlank()) return false
    return pieceKey == activeKey || pieceKey.contains(activeKey) || activeKey.contains(pieceKey)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CuttingKotScreen(
    shop: ShopSettingsEntity,
    orders: List<OrderEntity>,
    tailors: List<TailorEntity> = emptyList(),
    kotBanner: KotBannerState?,
    canSettleOrders: Boolean,
    isTailorOnly: Boolean = false,
    activeTailorName: String = "",
    bgMonitorEnabled: Boolean = true,
    onToggleBgMonitor: (Boolean) -> Unit = {},
    parseAbayas: (OrderEntity) -> List<BespokeAbayaItem>,
    onDismissBanner: () -> Unit,
    onTestBell: () -> Unit,
    onSyncCloud: () -> Unit,
    onAdvanceStatus: (OrderEntity, String) -> Unit,
    onPrintGatePass: (OrderEntity) -> Unit,
    onReassignTailors: (OrderEntity, List<BespokeAbayaItem>, Boolean) -> Unit = { _, _, _ -> },
    onNotifyTailor: (OrderEntity, String) -> Unit = { _, _ -> },
    onLookupBill: (String) -> Boolean = { false }
) {
    val context = LocalContext.current
    val kc = LocalKifafColors.current
    var kotSearch by remember { mutableStateOf("") }
    var kotStatusFilter by remember { mutableStateOf("active") }
    var zoomedImagePath by remember { mutableStateOf<String?>(null) }
    var reassignOrder by remember { mutableStateOf<OrderEntity?>(null) }
    var showKotScanner by remember { mutableStateOf(false) }

    val scopedOrders = remember(orders, isTailorOnly, activeTailorName) {
        if (!isTailorOnly) {
            orders
        } else {
            orders.filter { o ->
                parseAbayas(o).any { pieceMatchesTailor(it.assignedTailor, activeTailorName) }
            }
        }
    }

    val filteredKotOrders = remember(scopedOrders, kotSearch, kotStatusFilter, isTailorOnly) {
        val q = kotSearch.trim().lowercase()
        val qDigits = q.filter { it.isDigit() }
        scopedOrders.filter { o ->
            val matchStatus = when (kotStatusFilter) {
                "active" -> o.status != OrderStatus.DELIVERED && !OrderStatus.isClosedOut(o.status)
                "due_soon" -> {
                    val info = DueDateUtils.evaluateOrderDue(o, forTailor = isTailorOnly)
                    info != null && info.daysRemaining <= 3
                }
                "all" -> true
                OrderStatus.READY_FOR_DISPATCH -> isReadyStatus(o.status)
                else -> o.status == kotStatusFilter
            }
            val abayas = parseAbayas(o)
            val modelsText = abayas.joinToString(" ") { "${it.modelNumber} ${it.assignedTailor} ${it.fabric}" }.lowercase()
            val matchQuery = q.isEmpty() ||
                o.invoiceNo.lowercase().contains(q) ||
                (!isTailorOnly && o.customerName.lowercase().contains(q)) ||
                modelsText.contains(q) ||
                (!isTailorOnly && qDigits.length >= 2 && o.mobile.filter { it.isDigit() }.contains(qDigits))
            matchStatus && matchQuery
        }.sortedWith(DueDateUtils.orderNewestFirstComparator)
    }

    val kotDueStats = remember(scopedOrders, isTailorOnly) {
        DueDateUtils.computeOrderProgressStats(scopedOrders, forTailor = isTailorOnly)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val sidePad = if (maxWidth > 1120.dp) ((maxWidth - 1120.dp) / 2) + 14.dp else 14.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(start = sidePad, end = sidePad, top = 14.dp, bottom = 24.dp)
        ) {
        if (isTailorOnly) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NavyObsidian,
                    border = BorderStroke(1.5.dp, BurnishedGold)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "TAILOR WORKSPACE: ${activeTailorName.ifBlank { "Tailor" }}",
                                color = BurnishedGold,
                                fontWeight = FontWeight.Black,
                                fontSize = 13.5.sp
                            )
                            Text(
                                text = "Assigned Orders Only • Drawings & 8 Measurements • Zero Customer Phone / Prices",
                                color = PureWhite.copy(alpha = 0.85f),
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }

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
                            text = if (isTailorOnly) {
                                "NEW WORKSHOP TICKET #${kotBanner.invoiceNo} (${kotBanner.pieces} pc)"
                            } else {
                                "NEW ORDER #${kotBanner.invoiceNo} • ${kotBanner.customerName} (${kotBanner.pieces} pc)"
                            },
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
            WorkshopProgressSummaryRow(
                stats = kotDueStats,
                onClickPendingCutting = { kotStatusFilter = OrderStatus.IN_CUTTING },
                onClickProcessing = { kotStatusFilter = OrderStatus.IN_STITCHING },
                onClickReady = { kotStatusFilter = OrderStatus.READY_FOR_DISPATCH },
                onClickDueSoon = { kotStatusFilter = "due_soon" }
            )
        }

        if (kotDueStats.urgentTwoDayOrders.isNotEmpty()) {
            item {
                DueDateNotificationBanner(
                    urgentTwoDayOrders = kotDueStats.urgentTwoDayOrders,
                    onOrderClick = { o -> if (!isTailorOnly) onPrintGatePass(o) },
                    isTailorMode = isTailorOnly
                )
            }
        }

        if (!isTailorOnly) {
            item {
                DueDateColumnCard(
                    stats = kotDueStats,
                    onOrderClick = onPrintGatePass
                )
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = kc.cardBg,
                border = BorderStroke(1.dp, kc.sandBorder)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isTailorOnly) {
                                "My Assigned Stitching Tickets\n(Drawings & 8 Measurements)"
                            } else {
                                "Workshop Orders & Cutting KOT\n(Zero Customer Prices)"
                            },
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp,
                            color = kc.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = onSyncCloud,
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Sync", fontSize = 11.5.sp)
                            }
                            OutlinedButton(
                                onClick = onTestBell,
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Bell", fontSize = 11.5.sp)
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (bgMonitorEnabled) kc.emeraldSoft else kc.subtleBg,
                        border = BorderStroke(
                            1.dp,
                            if (bgMonitorEnabled) kc.emerald.copy(alpha = 0.5f) else kc.slateBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (bgMonitorEnabled) "Lock-Screen & Closed-App Alerts ON" else "Background Lock-Screen Alerts Paused",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.5.sp,
                                    color = if (bgMonitorEnabled) kc.emerald else kc.textPrimary
                                )
                                Text(
                                    text = "Rings for new KOT orders, due dates & intercom even when locked or closed",
                                    fontSize = 10.sp,
                                    color = kc.textMuted
                                )
                            }
                            TextButton(
                                onClick = {
                                    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                        Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                            putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName)
                                        }
                                    } else {
                                        Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                            data = Uri.fromParts("package", context.packageName, null)
                                        }
                                    }
                                    runCatching { context.startActivity(intent) }
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text("OS Settings", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = kc.blue)
                            }
                            Switch(
                                checked = bgMonitorEnabled,
                                onCheckedChange = onToggleBgMonitor,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = PureWhite,
                                    checkedTrackColor = kc.emerald
                                ),
                                modifier = Modifier.testTag("kot_bg_alerts_switch")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = kotSearch,
                            onValueChange = { kotSearch = it },
                            placeholder = {
                                Text(
                                    if (isTailorOnly) "Search Ticket #, Model #, Fabric..."
                                    else "Search Ticket #, Client, Model #, Tailor..."
                                )
                            },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            trailingIcon = {
                                if (kotSearch.isNotEmpty()) {
                                    IconButton(onClick = { kotSearch = "" }) {
                                        Icon(Icons.Default.Clear, contentDescription = "Clear search")
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    val clean = kotSearch.trim()
                                    if (clean.isNotEmpty()) {
                                        val found = onLookupBill(clean)
                                        if (found) kotSearch = ""
                                    }
                                }
                            ),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("kot_search_input")
                        )
                        Button(
                            onClick = { showKotScanner = true },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NavyObsidian,
                                contentColor = BurnishedGold
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .height(52.dp)
                                .widthIn(min = 52.dp)
                                .testTag("kot_barcode_scan_btn")
                        ) {
                            Icon(
                                Icons.Default.QrCodeScanner,
                                contentDescription = "Scan barcode or invoice QR",
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "active" to "All Active (${kotDueStats.pendingOrders})",
                            "due_soon" to "Due ≤3d (${kotDueStats.nearDueThreeDayOrders.size})",
                            OrderStatus.IN_CUTTING to "Pending (${kotDueStats.inCuttingCount})",
                            OrderStatus.IN_STITCHING to "Processing (${kotDueStats.inStitchingCount})",
                            OrderStatus.READY_FOR_DISPATCH to "Ready (${kotDueStats.readyCount})",
                            "all" to "All (${scopedOrders.size})"
                        ).forEach { (key, lbl) ->
                            val selected = kotStatusFilter == key
                            OutlinedButton(
                                onClick = { kotStatusFilter = key },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (selected) NavyObsidian else kc.cardBg,
                                    contentColor = if (selected) PureWhite else kc.textPrimary
                                ),
                                border = BorderStroke(1.dp, if (selected) BurnishedGold else kc.slateBorder),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Text(lbl, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        if (filteredKotOrders.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = kc.cardBg,
                    border = BorderStroke(1.dp, kc.sandBorder)
                ) {
                    Text(
                        text = if (isTailorOnly) {
                            "No orders currently assigned to $activeTailorName."
                        } else {
                            "No matching workshop tickets."
                        },
                        color = kc.textMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(32.dp)
                    )
                }
            }
        } else {
            items(filteredKotOrders, key = { it.invoiceNo }) { o ->
                val (nextStatus, nextLabel) = when {
                    o.status == OrderStatus.IN_CUTTING -> OrderStatus.IN_STITCHING to "Start Stitching"
                    o.status == OrderStatus.IN_STITCHING -> OrderStatus.READY_FOR_DISPATCH to "Mark Ready"
                    isReadyStatus(o.status) -> if (canSettleOrders) OrderStatus.DELIVERED to "Deliver" else "" to ""
                    else -> "" to ""
                }
                val allAbayas = remember(o.invoiceNo, o.abayasJson) { parseAbayas(o) }
                val visibleAbayas = remember(allAbayas, isTailorOnly, activeTailorName) {
                    if (isTailorOnly) {
                        allAbayas.filter { pieceMatchesTailor(it.assignedTailor, activeTailorName) }
                            .ifEmpty { allAbayas }
                    } else {
                        allAbayas
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = kc.cardBg,
                    border = BorderStroke(
                        2.dp,
                        if (isReadyStatus(o.status)) kc.emerald else kc.slateBorder
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = if (isTailorOnly) "TICKET #${o.invoiceNo}" else "TICKET #${o.invoiceNo} • ${o.customerName}",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 14.sp,
                                    color = kc.textPrimary
                                )
                                Text(
                                    text = if (isTailorOnly) {
                                        "Ordered: ${AtelierPrintManager.formatDateTime(o.dateIso, o.createdAtMillis)} • Due: ${DueDateUtils.formatTailorDueDate(o.deliveryDate)} • ${visibleAbayas.size} Assigned Piece(s)"
                                    } else {
                                        "Ordered: ${AtelierPrintManager.formatDateTime(o.dateIso, o.createdAtMillis)} • Due: ${DueDateUtils.formatShortDate(o.deliveryDate)} • Stylist: ${o.staff}"
                                    },
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = kc.textPrimary
                                )
                                if (!isTailorOnly && o.deliveryDate.isNotBlank() && o.status != OrderStatus.DELIVERED && !OrderStatus.isClosedOut(o.status)) {
                                    Text(
                                        text = "Tailor Due (-2d): ${DueDateUtils.formatTailorDueDate(o.deliveryDate)}",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = kc.goldText
                                    )
                                }
                                DueDateStatusPill(order = o, forTailor = isTailorOnly)
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = when {
                                    OrderStatus.isClosedOut(o.status) -> kc.crimsonSoft
                                    o.status == OrderStatus.DELIVERED || isReadyStatus(o.status) -> kc.emeraldSoft
                                    else -> kc.amberSoft
                                }
                            ) {
                                Text(
                                    when {
                                        isReadyStatus(o.status) -> "READY PICKUP"
                                        OrderStatus.isCancelled(o.status) -> "CANCELLED"
                                        o.status == OrderStatus.REFUNDED -> "REFUNDED"
                                        else -> o.status
                                    },
                                    color = when {
                                        OrderStatus.isClosedOut(o.status) -> kc.crimson
                                        o.status == OrderStatus.DELIVERED || isReadyStatus(o.status) -> kc.emerald
                                        else -> kc.amberOnSoft
                                    },
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (o.status != OrderStatus.DELIVERED && !OrderStatus.isClosedOut(o.status) && nextStatus.isNotEmpty()) {
                                Button(
                                    onClick = { onAdvanceStatus(o, nextStatus) },
                                    colors = ButtonDefaults.buttonColors(containerColor = AtelierBlue)
                                ) {
                                    Text("$nextLabel →", fontSize = 12.sp)
                                }
                            } else if (!canSettleOrders && isReadyStatus(o.status)) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = kc.emeraldSoft,
                                    border = BorderStroke(1.dp, kc.emerald)
                                ) {
                                    Text(
                                        "Ready at Front Desk",
                                        color = kc.emerald,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    )
                                }
                            }
                            if (!isTailorOnly) {
                                if (o.status != OrderStatus.DELIVERED && !OrderStatus.isClosedOut(o.status) && allAbayas.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = { reassignOrder = o },
                                        border = BorderStroke(1.2.dp, BurnishedGold),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = kc.amberSoft,
                                            contentColor = kc.goldText
                                        ),
                                        modifier = Modifier.testTag("kot_edit_tailor_${o.invoiceNo}")
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit tailor", modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Edit Tailor", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    val distinctTailors = allAbayas.map { it.assignedTailor.trim() }.filter { it.isNotBlank() }.distinct()
                                    if (distinctTailors.isNotEmpty()) {
                                        OutlinedButton(
                                            onClick = {
                                                distinctTailors.forEach { tName -> onNotifyTailor(o, tName) }
                                            },
                                            modifier = Modifier.testTag("kot_notify_tailor_${o.invoiceNo}")
                                        ) {
                                            Icon(Icons.Default.NotificationsActive, contentDescription = "Notify tailor", modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Notify Tailor", fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = { onPrintGatePass(o) },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("kot_gate_pass_${o.invoiceNo}")
                            ) {
                                Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isTailorOnly) "Gate Pass / PDF" else "Gate Pass", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            if (isTailorOnly) {
                                OutlinedButton(
                                    onClick = {
                                        AtelierPrintManager.viewBespokePdf(
                                            context = context,
                                            shop = shop,
                                            order = o,
                                            abayas = visibleAbayas,
                                            tab = DocPrintTab.KOT,
                                            hidePrivateDetails = true
                                        )
                                    },
                                    border = BorderStroke(1.2.dp, AtelierBlue),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = kc.blueSoft,
                                        contentColor = kc.blue
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("kot_view_pdf_${o.invoiceNo}")
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("View PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Button(
                                onClick = {
                                    AtelierPrintManager.shareBespokePdfToWhatsApp(
                                        context = context,
                                        shop = shop,
                                        order = o,
                                        abayas = if (isTailorOnly) visibleAbayas else allAbayas,
                                        tab = DocPrintTab.KOT,
                                        hidePrivateDetails = isTailorOnly
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("kot_whatsapp_pdf_${o.invoiceNo}")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isTailorOnly) "Share PDF" else "WhatsApp PDF", fontSize = 12.sp)
                            }
                            if (canSettleOrders) {
                                OutlinedButton(
                                    onClick = {
                                        AtelierPrintManager.shareToWhatsApp(
                                            context = context,
                                            rawPhone = o.mobile,
                                            message = AtelierPrintManager.buildOrderStatusWhatsAppMessage(shop, o)
                                        )
                                    },
                                    border = BorderStroke(1.2.dp, kc.emerald),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = kc.emeraldSoft,
                                        contentColor = kc.emerald
                                    ),
                                    modifier = Modifier.testTag("kot_whatsapp_status_${o.invoiceNo}")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (isReadyStatus(o.status)) "WA Ready ✨" else "WA Status", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        visibleAbayas.forEachIndexed { idx, ab ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = kc.subtleBg,
                                border = BorderStroke(1.dp, kc.sandBorder)
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val bottomLine = ab.bottomFabric.trim().takeIf { it.isNotBlank() }?.let { " | Bottom/Pant: $it" }.orEmpty()
                                    val shawlClothLine = ab.sheilaFabric.trim().takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                                    Text(
                                        text = if (isTailorOnly) {
                                            "Piece #${idx + 1} • ${ab.modelNumber} (${ab.fabric}$bottomLine) • ${ab.assignedTailor}"
                                        } else {
                                            "Piece #${idx + 1} • ${ab.modelNumber} (${ab.fabric}$bottomLine) • ${ab.assignedTailor} (${ab.tailorPieceRate.toInt()} AED)"
                                        },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = kc.textPrimary
                                    )
                                    val ninthVal = if (ab.m.customBox.isNotBlank() || ab.m.customBoxLabel.isNotBlank()) {
                                        " | ${ab.m.ninthHeaderLabel()}: ${ab.m.customBox.ifBlank { "-" }}"
                                    } else ""
                                    val pantLine = ab.m.pantSummary().takeIf { it.isNotEmpty() }?.let { "\nPant: $it" }.orEmpty()
                                    val extraMeasLine = ab.m.extraSummary().takeIf { it.isNotEmpty() }?.let { "\nExtra: $it" }.orEmpty()
                                    Text(
                                        text = "1. Full Len: ${ab.m.length} | 2. Slv Len: ${ab.m.sleeve} | 3. Regal: ${ab.m.armhole} | 4. Slv Open: ${ab.m.sleeveEnd}\n" +
                                            "5. Chest: ${ab.m.chest} | 6. Hip: ${ab.m.hip} | 7. Bottom: ${ab.m.tapClose.ifBlank { "-" }} | 8. Neck: ${ab.m.neckShoulder}" +
                                            ninthVal + pantLine + extraMeasLine,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = kc.textPrimary
                                    )
                                    val shawlFlags = listOfNotNull(
                                        if (ab.shawlSadaWork) "Sada Work" else null,
                                        if (ab.shawlWorkSide) "Work Side" else null
                                    ).joinToString(" • ")
                                    Text(
                                        text = "Sheila$shawlClothLine: ${ab.sheilaLength} × ${ab.sheilaWidth}" +
                                            (if (ab.sheilaCustom.isNotBlank()) " • Custom: ${ab.sheilaCustom}" else "") +
                                            (if (shawlFlags.isNotBlank()) " ($shawlFlags)" else "") +
                                            (if (ab.notes.isNotBlank()) " | Notes: ${ab.notes}" else ""),
                                        fontSize = 11.sp,
                                        color = kc.textMuted
                                    )
                                    if (ab.workTags.isNotEmpty()) {
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            ab.workTags.forEach { tag ->
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = kc.amberSoft,
                                                    border = BorderStroke(1.dp, BurnishedGold)
                                                ) {
                                                    Text(
                                                        text = "✓ $tag",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = kc.goldText,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (ab.drawingNotes.isNotBlank()) {
                                        Text(
                                            text = "Drawing Notes: ${ab.drawingNotes}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = kc.blue
                                        )
                                    }
                                    val imgs = (listOf(
                                        "Photo" to ab.photoPath,
                                        "Model Sketch" to ab.modelSketchPath,
                                        "Extra Chart" to ab.extraChartPath,
                                        "Shawl" to ab.shawlSketchPath,
                                        "Work Photo" to ab.workPhotoPath
                                    ) + ab.additionalPhotoPaths.mapIndexed { pIdx, p ->
                                        "Add-On ${pIdx + 1}" to p
                                    }).filter { (_, p) -> p.isNotBlank() && File(p).exists() }
                                    if (imgs.isNotEmpty()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            imgs.forEach { (lbl, path) ->
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    AsyncImage(
                                                        model = File(path),
                                                        contentDescription = "$lbl (tap to zoom)",
                                                        contentScale = ContentScale.Fit,
                                                        modifier = Modifier
                                                            .size(82.dp)
                                                            .clip(RoundedCornerShape(6.dp))
                                                            .background(PureWhite)
                                                            .border(1.dp, kc.slateBorder, RoundedCornerShape(6.dp))
                                                            .clickable { zoomedImagePath = path }
                                                    )
                                                    Text(lbl, fontSize = 9.sp, color = kc.textMuted, fontWeight = FontWeight.SemiBold)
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
    }

    reassignOrder?.let { orderToEdit ->
        ReassignTailorDialog(
            order = orderToEdit,
            initialAbayas = parseAbayas(orderToEdit),
            tailors = tailors,
            onDismiss = { reassignOrder = null },
            onSave = { updatedAbayas, notify ->
                onReassignTailors(orderToEdit, updatedAbayas, notify)
                reassignOrder = null
            }
        )
    }

    if (showKotScanner) {
        BarcodeScannerDialog(
            cartItems = emptyList(),
            onScanBarcode = { null },
            onLookupBill = { code ->
                val scannedRef = QrCodeGenerator.parseBillScan(code)?.billNo ?: code.trim()
                val refKey = scannedRef.lowercase()
                val matchedLocal = scopedOrders.firstOrNull { o ->
                    o.invoiceNo.equals(scannedRef, ignoreCase = true) ||
                        o.invoiceNo.lowercase().endsWith(refKey)
                }
                if (matchedLocal != null) {
                    kotSearch = matchedLocal.invoiceNo
                    onPrintGatePass(matchedLocal)
                    showKotScanner = false
                    true
                } else {
                    val found = if (!isTailorOnly) onLookupBill(code) else onLookupBill(scannedRef)
                    if (found) {
                        kotSearch = ""
                        showKotScanner = false
                        true
                    } else {
                        kotSearch = scannedRef
                        false
                    }
                }
            },
            onAddModelWithBarcode = null,
            onProceedToBill = { showKotScanner = false },
            onDismiss = { showKotScanner = false }
        )
    }

    zoomedImagePath?.let { path ->
        Dialog(onDismissRequest = { zoomedImagePath = null }) {
            Surface(
                modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp),
                shape = RoundedCornerShape(16.dp),
                color = kc.cardBg
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Workshop Drawing / Photo", fontWeight = FontWeight.Black, fontSize = 14.sp, color = kc.textPrimary)
                        IconButton(onClick = { zoomedImagePath = null }) {
                            Icon(Icons.Default.Clear, contentDescription = "Close preview", tint = kc.textPrimary)
                        }
                    }
                    AsyncImage(
                        model = File(path),
                        contentDescription = "Zoomed workshop drawing",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(PureWhite)
                            .border(1.dp, kc.slateBorder, RoundedCornerShape(10.dp))
                    )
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
    val kc = LocalKifafColors.current
    var payMode by remember { mutableStateOf("Cash (نقداً)") }
    var menuOpen by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
            shape = RoundedCornerShape(16.dp),
            color = kc.modalBg,
            border = if (kc.isGlassStyle) BorderStroke(1.2.dp, kc.sandBorder) else null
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
                        Text("#${order.invoiceNo}", fontSize = 18.sp, fontWeight = FontWeight.Black, color = kc.blue)
                        Text(order.customerName, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = kc.textPrimary)
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = kc.subtleBg,
                        border = BorderStroke(1.dp, kc.sandBorder)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Gross Total:", fontSize = 12.sp, color = kc.textMuted)
                                Text(AtelierPrintManager.formatMoney(order.grossTotal), fontWeight = FontWeight.Bold, fontSize = 12.sp, color = kc.textPrimary)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Advance Paid:", fontSize = 12.sp, color = kc.textMuted)
                                Text(AtelierPrintManager.formatMoney(order.advancePaid), fontWeight = FontWeight.Bold, color = kc.emerald, fontSize = 12.sp)
                            }
                            HorizontalDivider(color = kc.sandBorder)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Remaining Balance:", fontWeight = FontWeight.Black, color = kc.crimson, fontSize = 14.sp)
                                Text(AtelierPrintManager.formatMoney(order.balanceDue), fontWeight = FontWeight.Black, color = kc.crimson, fontSize = 14.sp)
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
                        color = kc.emeraldSoft,
                        border = BorderStroke(1.dp, kc.emerald.copy(alpha = 0.5f))
                    ) {
                        Text(
                            "Clears balance to 0.00 AED, records delivery timestamp, and opens the 3-in-1 Print Center stamped with PAID / مدفوع بالكامل.",
                            fontSize = 11.5.sp,
                            color = kc.emerald,
                            modifier = Modifier.padding(10.dp)
                        )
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

@Composable
fun RefundBespokeOrderDialog(
    order: OrderEntity,
    onDismiss: () -> Unit,
    onConfirm: (Double, String) -> Unit
) {
    val kc = LocalKifafColors.current
    val defaultAmt = (if (order.advancePaid > 0.0) order.advancePaid else order.grossTotal)
        .coerceAtLeast(0.0)
    var amountInput by remember(order.invoiceNo) {
        mutableStateOf(String.format(Locale.US, "%.2f", defaultAmt))
    }
    var reason by remember(order.invoiceNo) { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
            shape = RoundedCornerShape(16.dp),
            color = kc.modalBg,
            border = if (kc.isGlassStyle) BorderStroke(1.2.dp, kc.sandBorder) else null
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AmberHighlight)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Refund Bespoke Order", color = PureWhite, fontWeight = FontWeight.Black, fontSize = 15.sp)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Clear, contentDescription = "Close", tint = PureWhite)
                    }
                }
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("#${order.invoiceNo} • ${order.customerName}", fontWeight = FontWeight.Black, fontSize = 14.sp, color = kc.textPrimary)
                    Text(
                        "Gross: ${AtelierPrintManager.formatMoney(order.grossTotal)} • Paid: ${AtelierPrintManager.formatMoney(order.advancePaid)}",
                        fontSize = 12.sp,
                        color = kc.textMuted
                    )
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it },
                        label = { Text("Refund Amount (AED)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("refund_order_amount_input")
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Reason (Optional)") },
                        placeholder = { Text("e.g. Customer cancelled / Size change") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("refund_order_reason_input")
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = kc.crimsonSoft,
                        border = BorderStroke(1.dp, kc.crimson.copy(alpha = 0.4f))
                    ) {
                        Text(
                            "Marks bill as REFUNDED, clears pending balance to 0.00 AED, excludes it from active Revenue & VAT totals, and syncs to Google Sheets.",
                            fontSize = 11.sp,
                            color = kc.crimson,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                HorizontalDivider(color = kc.sandBorder)
                Row(
                    modifier = Modifier.fillMaxWidth().background(kc.subtleBg).padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(
                        onClick = {
                            val parsed = amountInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: defaultAmt
                            onConfirm(parsed, reason.trim())
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonError),
                        modifier = Modifier.testTag("confirm_refund_order_btn")
                    ) {
                        Text("Confirm Refund", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReassignTailorDialog(
    order: OrderEntity,
    initialAbayas: List<BespokeAbayaItem>,
    tailors: List<TailorEntity>,
    onDismiss: () -> Unit,
    onSave: (List<BespokeAbayaItem>, Boolean) -> Unit
) {
    val kc = LocalKifafColors.current
    var editedPieces by remember(order.invoiceNo, initialAbayas) {
        mutableStateOf(initialAbayas)
    }
    var notifyTailors by remember { mutableStateOf(true) }
    var openMenuIdx by remember { mutableStateOf<Int?>(null) }

    val tailorOptions = remember(tailors, editedPieces) {
        val fromDb = tailors.map { it.name.trim() }.filter { it.isNotBlank() }
        val fromPieces = editedPieces.map { it.assignedTailor.trim() }.filter { it.isNotBlank() }
        (fromDb + fromPieces).distinct()
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .testTag("reassign_tailor_dialog"),
            shape = RoundedCornerShape(16.dp),
            color = kc.modalBg,
            border = BorderStroke(1.5.dp, BurnishedGold)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NavyObsidian)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Edit / Reassign Tailor — #${order.invoiceNo}",
                        color = BurnishedGold,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "Customer Due: ${DueDateUtils.formatShortDate(order.deliveryDate)} • Tailor Due (-2d): ${DueDateUtils.formatTailorDueDate(order.deliveryDate)}",
                        color = PureWhite.copy(alpha = 0.88f),
                        fontSize = 11.5.sp
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (editedPieces.size > 1 && tailorOptions.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = kc.subtleBg,
                            border = BorderStroke(1.dp, kc.sandBorder)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Quick Apply to All ${editedPieces.size} Pieces:",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = kc.textMuted
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    tailorOptions.forEach { tName ->
                                        val rate = tailors.firstOrNull { it.name.equals(tName, ignoreCase = true) }?.rate
                                        OutlinedButton(
                                            onClick = {
                                                editedPieces = editedPieces.map { item ->
                                                    item.copy(
                                                        assignedTailor = tName,
                                                        tailorPieceRate = rate ?: item.tailorPieceRate
                                                    )
                                                }
                                            },
                                            border = BorderStroke(1.dp, BurnishedGold),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("apply_all_tailor_${tName.lowercase().replace(" ", "_")}")
                                        ) {
                                            Text(tName, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = kc.textPrimary)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    editedPieces.forEachIndexed { idx, piece ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = kc.cardBg,
                            border = BorderStroke(1.dp, kc.slateBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Piece #${idx + 1} • ${piece.modelNumber.ifBlank { "Custom Abaya" }}",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 12.5.sp,
                                        color = kc.textPrimary
                                    )
                                    Text(
                                        text = piece.fabric.ifBlank { "Fabric not specified" },
                                        fontSize = 11.sp,
                                        color = kc.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Box {
                                    OutlinedButton(
                                        onClick = { openMenuIdx = idx },
                                        border = BorderStroke(1.2.dp, BurnishedGold),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = kc.amberSoft,
                                            contentColor = kc.goldText
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("reassign_piece_${idx}_tailor_btn")
                                    ) {
                                        Text(
                                            text = piece.assignedTailor.ifBlank { "Select Tailor" },
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = "Choose tailor", modifier = Modifier.size(18.dp))
                                    }
                                    DropdownMenu(
                                        expanded = openMenuIdx == idx,
                                        onDismissRequest = { openMenuIdx = null }
                                    ) {
                                        if (tailorOptions.isEmpty()) {
                                            DropdownMenuItem(
                                                text = { Text("No tailors configured in Settings") },
                                                onClick = { openMenuIdx = null }
                                            )
                                        } else {
                                            tailorOptions.forEach { tName ->
                                                val rate = tailors.firstOrNull { it.name.equals(tName, ignoreCase = true) }?.rate
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            text = if (rate != null) "$tName (${rate.toInt()} / pc)" else tName,
                                                            fontWeight = if (piece.assignedTailor.equals(tName, ignoreCase = true)) FontWeight.Black else FontWeight.Normal
                                                        )
                                                    },
                                                    onClick = {
                                                        editedPieces = editedPieces.mapIndexed { i, it ->
                                                            if (i == idx) {
                                                                it.copy(
                                                                    assignedTailor = tName,
                                                                    tailorPieceRate = rate ?: it.tailorPieceRate
                                                                )
                                                            } else it
                                                        }
                                                        openMenuIdx = null
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { notifyTailors = !notifyTailors }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = notifyTailors,
                            onCheckedChange = { notifyTailors = it },
                            modifier = Modifier.testTag("reassign_notify_tailors_checkbox")
                        )
                        Text(
                            text = "Notify newly assigned tailor(s) via Intercom (shows -2 day tailor deadline)",
                            fontSize = 11.5.sp,
                            color = kc.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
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
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = { onSave(editedPieces, notifyTailors) },
                        colors = ButtonDefaults.buttonColors(containerColor = AtelierBlue),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("save_reassign_tailors_btn")
                    ) {
                        Text("Save Tailors", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun PendingCancelRequestsCard(
    requests: List<OrderCancelRequest>,
    orders: List<OrderEntity>,
    onApprove: (OrderCancelRequest, OrderEntity) -> Unit,
    onReject: (OrderCancelRequest) -> Unit
) {
    val kc = LocalKifafColors.current
    Surface(
        shape = RoundedCornerShape(if (kc.isGlassStyle) 22.dp else 14.dp),
        color = kc.crimsonSoft,
        border = BorderStroke(1.8.dp, CrimsonError),
        shadowElevation = if (kc.isGlassStyle) 6.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (kc.isGlassStyle) Modifier.liquidGlassRim(22.dp, isDark = kc.isDark, strokeWidth = 1.3.dp) else Modifier)
            .testTag("pending_cancel_requests_card")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Cancel, contentDescription = null, tint = kc.crimson)
                Column {
                    Text(
                        "Pending Order Cancel Approvals (${requests.size})",
                        fontWeight = FontWeight.Black,
                        fontSize = 13.5.sp,
                        color = kc.crimson
                    )
                    Text(
                        "Sales team requested cancellation — approve or reject below",
                        fontSize = 11.sp,
                        color = kc.textPrimary
                    )
                }
            }
            requests.forEach { req ->
                val order = orders.firstOrNull { it.invoiceNo.equals(req.invoiceNo, ignoreCase = true) }
                    ?: return@forEach
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = kc.cardBg,
                    border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "#${order.invoiceNo} • ${order.customerName}",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 13.sp,
                                    color = kc.textPrimary
                                )
                                Text(
                                    "By ${req.requestedBy} • Reason: ${req.reason}",
                                    fontSize = 11.5.sp,
                                    color = kc.textMuted
                                )
                            }
                            Text(
                                AtelierPrintManager.formatMoney(order.grossTotal),
                                fontWeight = FontWeight.Black,
                                fontSize = 12.5.sp,
                                color = kc.crimson
                            )
                        }
                        if (req.refundAmount > 0.0) {
                            Text(
                                "Advance to refund: ${AtelierPrintManager.formatMoney(req.refundAmount)}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = kc.goldText
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onReject(req) },
                                border = BorderStroke(1.dp, kc.slateBorder),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("reject_cancel_${order.invoiceNo}")
                            ) {
                                Text("Reject", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            Button(
                                onClick = { onApprove(req, order) },
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonError),
                                modifier = Modifier.weight(1.4f).heightIn(min = 48.dp).testTag("approve_cancel_${order.invoiceNo}")
                            ) {
                                Text("Approve Cancel", fontWeight = FontWeight.Black, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CancelBespokeOrderDialog(
    order: OrderEntity,
    isAdmin: Boolean,
    onDismiss: () -> Unit,
    onDirectCancel: (Double, String) -> Unit,
    onRequestOwnerApproval: (Double, String) -> Unit,
    onRequestOwnerPin: (Double, String) -> Unit
) {
    val kc = LocalKifafColors.current
    var refundAmtStr by remember(order.invoiceNo) {
        mutableStateOf(
            if (order.advancePaid > 0.0) String.format(java.util.Locale.US, "%.2f", order.advancePaid) else "0.00"
        )
    }
    var reason by remember(order.invoiceNo) { mutableStateOf("") }

    val parsedRefund = refundAmtStr.toDoubleOrNull()?.coerceIn(0.0, order.grossTotal.coerceAtLeast(0.0)) ?: 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(Icons.Default.Cancel, contentDescription = null, tint = CrimsonError, modifier = Modifier.size(28.dp))
        },
        title = {
            Text("Cancel Order #${order.invoiceNo}?", fontWeight = FontWeight.Black, fontSize = 16.sp)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (isAdmin) {
                        "Cancels ${order.customerName}'s order (${AtelierPrintManager.formatMoney(order.grossTotal)}), removes it from active KOT/sales/VAT totals, and marks the bill CANCELLED across all devices."
                    } else {
                        "Sales orders require Owner approval to cancel. You can either send an approval request to the Owner's phone or enter the Owner's PIN now."
                    },
                    fontSize = 12.sp,
                    color = kc.textMuted
                )
                OutlinedTextField(
                    value = refundAmtStr,
                    onValueChange = { refundAmtStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Advance Refund Amount (AED)") },
                    supportingText = { Text("Advance paid on order: ${AtelierPrintManager.formatMoney(order.advancePaid)}") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("cancel_order_refund_input")
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Cancellation Reason") },
                    placeholder = { Text("e.g. Customer changed mind") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("cancel_order_reason_input")
                )
                if (!isAdmin) {
                    OutlinedButton(
                        onClick = { onRequestOwnerPin(parsedRefund, reason.trim()) },
                        border = BorderStroke(1.2.dp, BurnishedGold),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = kc.amberSoft,
                            contentColor = kc.goldText
                        ),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("cancel_order_owner_pin_btn")
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Owner PIN Approval (Instant)", fontWeight = FontWeight.Black, fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val r = reason.trim().ifBlank { "Customer cancelled order" }
                    if (isAdmin) {
                        onDirectCancel(parsedRefund, r)
                    } else {
                        onRequestOwnerApproval(parsedRefund, r)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonError),
                modifier = Modifier.heightIn(min = 48.dp).testTag("confirm_cancel_order_btn")
            ) {
                Text(
                    if (isAdmin) "Confirm Cancel" else "Send Request to Owner",
                    fontWeight = FontWeight.Black
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Keep Order")
            }
        }
    )
}


