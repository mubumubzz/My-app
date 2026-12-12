package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BespokeAbayaItem
import com.example.data.ExpenseEntity
import com.example.data.OrderEntity
import com.example.data.OrderStatus
import com.example.data.ProductEntity
import com.example.data.RetailCartItem
import com.example.data.RetailSaleEntity
import com.example.data.ShopSettingsEntity
import com.example.data.StaffEntity
import com.example.ui.CloudSyncStatus
import com.example.ui.components.DueDateColumnCard
import com.example.ui.components.DueDateNotificationBanner
import com.example.ui.components.OrderProgressSummaryRow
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
import com.example.util.BackupSummary
import com.example.util.DueDateUtils
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class DashboardPeriod(val label: String) {
    TODAY("Today"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    ALL("All Time")
}

private data class ChartBucket(
    val label: String,
    val bespokeSales: Double,
    val retailSales: Double,
    val orderCount: Int
) {
    val totalSales: Double get() = bespokeSales + retailSales
}

@Composable
fun DashboardScreen(
    shop: ShopSettingsEntity,
    orders: List<OrderEntity>,
    retailSales: List<RetailSaleEntity>,
    expenses: List<ExpenseEntity>,
    products: List<ProductEntity>,
    parseAbayas: (OrderEntity) -> List<BespokeAbayaItem>,
    parseSaleItems: (RetailSaleEntity) -> List<RetailCartItem>,
    onAddModel: () -> Unit,
    onEditModel: (ProductEntity) -> Unit,
    onBarcodeModel: (String) -> Unit,
    onAddExpense: (title: String, category: String, amountInput: String, includesVat: Boolean, paymentMode: String, notes: String) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onOpenOrder: (OrderEntity) -> Unit = {},
    onToast: (String) -> Unit
) {
    var selectedPeriod by remember { mutableStateOf(DashboardPeriod.WEEKLY) }
    var selectedSection by remember { mutableStateOf(0) } // 0 = Sales, 1 = VAT & Expenses, 2 = Inventory
    var selectedYearMonth by remember { mutableStateOf(currentYearMonthString()) }
    var showAddExpenseDialog by remember { mutableStateOf(false) }

    val orderProgressStats = remember(orders) { DueDateUtils.computeOrderProgressStats(orders) }

    val nowCal = remember { Calendar.getInstance() }
    val periodStartMillis = remember(selectedPeriod) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        when (selectedPeriod) {
            DashboardPeriod.TODAY -> cal.timeInMillis
            DashboardPeriod.WEEKLY -> {
                cal.add(Calendar.DAY_OF_YEAR, -6)
                cal.timeInMillis
            }
            DashboardPeriod.MONTHLY -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.timeInMillis
            }
            DashboardPeriod.ALL -> 0L
        }
    }

    val activeOrders = remember(orders) {
        orders.filter { it.status != OrderStatus.REFUNDED }
    }
    val activeRetail = remember(retailSales) {
        retailSales.filter { !it.status.equals("Refunded", ignoreCase = true) }
    }
    val filteredOrders = remember(activeOrders, periodStartMillis) {
        activeOrders.filter { it.createdAtMillis >= periodStartMillis }
    }
    val filteredRetail = remember(activeRetail, periodStartMillis) {
        activeRetail.filter { it.createdAtMillis >= periodStartMillis }
    }
    val recentOrdersInPeriod = remember(orders, periodStartMillis) {
        orders.filter { it.createdAtMillis >= periodStartMillis }
    }
    val recentRetailInPeriod = remember(retailSales, periodStartMillis) {
        retailSales.filter { it.createdAtMillis >= periodStartMillis }
    }
    val filteredExpenses = remember(expenses, periodStartMillis) {
        expenses.filter { it.createdAtMillis >= periodStartMillis }
    }

    val bespokeRevenue = filteredOrders.sumOf { it.grossTotal }
    val retailRevenue = filteredRetail.sumOf { it.grossTotal }
    val totalRevenue = bespokeRevenue + retailRevenue
    val collectedAdvance = filteredOrders.sumOf { it.advancePaid } + retailRevenue
    val pendingBalance = filteredOrders.sumOf { it.balanceDue }
    val totalVat = filteredOrders.sumOf { it.vat } + filteredRetail.sumOf { it.vat }
    val periodExpensesTotal = filteredExpenses.sumOf { it.amount }
    val periodInputVat = filteredExpenses.sumOf { it.vatAmount }
    val periodNetProfit = (totalRevenue - totalVat) - (periodExpensesTotal - periodInputVat)
    val totalPieces = filteredOrders.sumOf { parseAbayas(it).size.coerceAtLeast(1) } +
        filteredRetail.sumOf { parseSaleItems(it).sumOf { item -> item.qty } }
    val tailorWages = filteredOrders.sumOf { order ->
        parseAbayas(order).sumOf { it.tailorPieceRate }
    }

    // Build Weekly (7-day) or Monthly (Week 1..4 / 6-month) buckets
    val chartBuckets = remember(activeOrders, activeRetail, selectedPeriod) {
        when (selectedPeriod) {
            DashboardPeriod.TODAY, DashboardPeriod.WEEKLY -> {
                val dayFmt = SimpleDateFormat("EEE", Locale.US)
                (6 downTo 0).map { offset ->
                    val startCal = Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                        add(Calendar.DAY_OF_YEAR, -offset)
                    }
                    val startMs = startCal.timeInMillis
                    val endMs = startMs + 86_400_000L
                    val dayOrders = activeOrders.filter { it.createdAtMillis in startMs until endMs }
                    val dayRetail = activeRetail.filter { it.createdAtMillis in startMs until endMs }
                    ChartBucket(
                        label = dayFmt.format(Date(startMs)),
                        bespokeSales = dayOrders.sumOf { it.grossTotal },
                        retailSales = dayRetail.sumOf { it.grossTotal },
                        orderCount = dayOrders.size + dayRetail.size
                    )
                }
            }
            DashboardPeriod.MONTHLY -> {
                // 4 Weeks of current month (W1: 1-7, W2: 8-14, W3: 15-21, W4: 22-end)
                val monthCal = Calendar.getInstance().apply {
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val monthStart = monthCal.timeInMillis
                val ranges = listOf(1..7, 8..14, 15..21, 22..31)
                ranges.mapIndexed { idx, dayRange ->
                    val weekOrders = activeOrders.filter { o ->
                        if (o.createdAtMillis < monthStart) return@filter false
                        val c = Calendar.getInstance().apply { timeInMillis = o.createdAtMillis }
                        c.get(Calendar.MONTH) == nowCal.get(Calendar.MONTH) &&
                            c.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR) &&
                            c.get(Calendar.DAY_OF_MONTH) in dayRange
                    }
                    val weekRetail = activeRetail.filter { r ->
                        if (r.createdAtMillis < monthStart) return@filter false
                        val c = Calendar.getInstance().apply { timeInMillis = r.createdAtMillis }
                        c.get(Calendar.MONTH) == nowCal.get(Calendar.MONTH) &&
                            c.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR) &&
                            c.get(Calendar.DAY_OF_MONTH) in dayRange
                    }
                    ChartBucket(
                        label = "Wk ${idx + 1}",
                        bespokeSales = weekOrders.sumOf { it.grossTotal },
                        retailSales = weekRetail.sumOf { it.grossTotal },
                        orderCount = weekOrders.size + weekRetail.size
                    )
                }
            }
            DashboardPeriod.ALL -> {
                // Last 6 Months
                val monthFmt = SimpleDateFormat("MMM", Locale.US)
                (5 downTo 0).map { offset ->
                    val mCal = Calendar.getInstance().apply {
                        set(Calendar.DAY_OF_MONTH, 1)
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                        add(Calendar.MONTH, -offset)
                    }
                    val targetMonth = mCal.get(Calendar.MONTH)
                    val targetYear = mCal.get(Calendar.YEAR)
                    val mOrders = activeOrders.filter { o ->
                        val c = Calendar.getInstance().apply { timeInMillis = o.createdAtMillis }
                        c.get(Calendar.MONTH) == targetMonth && c.get(Calendar.YEAR) == targetYear
                    }
                    val mRetail = activeRetail.filter { r ->
                        val c = Calendar.getInstance().apply { timeInMillis = r.createdAtMillis }
                        c.get(Calendar.MONTH) == targetMonth && c.get(Calendar.YEAR) == targetYear
                    }
                    ChartBucket(
                        label = monthFmt.format(mCal.time),
                        bespokeSales = mOrders.sumOf { it.grossTotal },
                        retailSales = mRetail.sumOf { it.grossTotal },
                        orderCount = mOrders.size + mRetail.size
                    )
                }
            }
        }
    }

    val topModels = remember(filteredOrders, filteredRetail) {
        val counts = mutableMapOf<String, Pair<Int, Double>>()
        filteredOrders.forEach { order ->
            parseAbayas(order).forEach { ab ->
                val key = ab.modelNumber.ifBlank { "CUSTOM" }
                val prev = counts[key] ?: (0 to 0.0)
                counts[key] = (prev.first + 1) to (prev.second + ab.price * 1.05)
            }
        }
        filteredRetail.forEach { sale ->
            parseSaleItems(sale).forEach { item ->
                val key = item.modelNumber.ifBlank { item.name }
                val prev = counts[key] ?: (0 to 0.0)
                counts[key] = (prev.first + item.qty) to (prev.second + item.price * item.qty * 1.05)
            }
        }
        counts.entries
            .sortedByDescending { it.value.second }
            .take(5)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Header + Sub-Section Switcher
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = NavyObsidian,
                border = BorderStroke(1.5.dp, BurnishedGold)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Analytics, contentDescription = null, tint = BurnishedGold)
                            Column {
                                Text(
                                    "Sales & Orders Dashboard",
                                    color = BurnishedGold,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 16.sp
                                )
                                Text(
                                    "Daily • Weekly • Monthly Atelier Performance",
                                    color = GoldLight,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { selectedSection = 0 },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (selectedSection == 0) BurnishedGold else Color.Transparent,
                                contentColor = if (selectedSection == 0) NavyObsidian else PureWhite
                            ),
                            border = BorderStroke(1.dp, BurnishedGold),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f).testTag("dash_tab_analytics")
                        ) {
                            Text("Sales", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = { selectedSection = 1 },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (selectedSection == 1) BurnishedGold else Color.Transparent,
                                contentColor = if (selectedSection == 1) NavyObsidian else PureWhite
                            ),
                            border = BorderStroke(1.dp, BurnishedGold),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1.25f).testTag("dash_tab_vat_expenses")
                        ) {
                            Text("VAT & Expenses", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = { selectedSection = 2 },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (selectedSection == 2) BurnishedGold else Color.Transparent,
                                contentColor = if (selectedSection == 2) NavyObsidian else PureWhite
                            ),
                            border = BorderStroke(1.dp, BurnishedGold),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f).testTag("dash_tab_inventory")
                        ) {
                            Text("Stock (${products.size})", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        if (selectedSection == 0) {
            // Period Filter Row (Today / Weekly / Monthly / All Time)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DashboardPeriod.entries.forEach { period ->
                        val active = period == selectedPeriod
                        Surface(
                            modifier = Modifier
                                .height(38.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { selectedPeriod = period }
                                .testTag("dash_period_${period.name.lowercase()}"),
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) AtelierBlue else PureWhite,
                            border = BorderStroke(1.dp, if (active) AtelierBlue else SlateBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    tint = if (active) PureWhite else MutedSlate,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = period.label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) PureWhite else NavyObsidian
                                )
                            }
                        }
                    }
                }
            }

            // KPI Grid (2 rows of 2 cards)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiCard(
                            label = "${selectedPeriod.label} Revenue",
                            value = AtelierPrintManager.formatMoney(totalRevenue),
                            sub = "Bespoke ${String.format(Locale.US, "%.0f", bespokeRevenue)} • POS ${String.format(Locale.US, "%.0f", retailRevenue)}",
                            valueColor = GoldDark,
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            label = "Orders & Sales",
                            value = "${filteredOrders.size + filteredRetail.size}",
                            sub = "${filteredOrders.size} Bespoke • ${filteredRetail.size} POS ($totalPieces pcs)",
                            valueColor = AtelierBlue,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiCard(
                            label = "Collected Cash/Card",
                            value = AtelierPrintManager.formatMoney(collectedAdvance),
                            sub = "5% VAT: ${AtelierPrintManager.formatMoney(totalVat)}",
                            valueColor = EmeraldSuccess,
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            label = "Pending Balance",
                            value = AtelierPrintManager.formatMoney(pendingBalance),
                            sub = "Tailor Wages: ${AtelierPrintManager.formatMoney(tailorWages)}",
                            valueColor = CrimsonError,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiCard(
                            label = "${selectedPeriod.label} Expenses",
                            value = AtelierPrintManager.formatMoney(periodExpensesTotal),
                            sub = "${filteredExpenses.size} items • Input VAT ${AtelierPrintManager.formatMoney(periodInputVat)}",
                            valueColor = CrimsonError,
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            label = "Net Profit (Excl. VAT)",
                            value = AtelierPrintManager.formatMoney(periodNetProfit),
                            sub = "Sales Net − Expenses Net",
                            valueColor = if (periodNetProfit >= 0) EmeraldSuccess else CrimsonError,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { showAddExpenseDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldDark, contentColor = PureWhite),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Expense", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = { selectedSection = 1 },
                            border = BorderStroke(1.dp, AtelierBlue),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Monthly Report (PDF / Print)", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = AtelierBlue, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }

            // Order Progress (Total / Completed / Pending) + 2-Day Due Alert + Due Date Column
            item {
                OrderProgressSummaryRow(stats = orderProgressStats)
            }

            if (orderProgressStats.urgentTwoDayOrders.isNotEmpty()) {
                item {
                    DueDateNotificationBanner(
                        urgentTwoDayOrders = orderProgressStats.urgentTwoDayOrders,
                        onOrderClick = onOpenOrder
                    )
                }
            }

            item {
                DueDateColumnCard(
                    stats = orderProgressStats,
                    onOrderClick = onOpenOrder
                )
            }

            // Weekly / Monthly Sales & Orders Bar Chart
            item {
                val chartTitle = when (selectedPeriod) {
                    DashboardPeriod.TODAY, DashboardPeriod.WEEKLY -> "Weekly Sales & Orders (Last 7 Days)"
                    DashboardPeriod.MONTHLY -> "Monthly Breakdown (Week 1 – Week 4)"
                    DashboardPeriod.ALL -> "Monthly Sales Trend (Last 6 Months)"
                }
                SalesTrendChartCard(
                    title = chartTitle,
                    buckets = chartBuckets
                )
            }

            // Order Status Pipeline Breakdown
            item {
                val totalOrd = filteredOrders.size.coerceAtLeast(1)
                val statusList = listOf(
                    Triple(OrderStatus.IN_CUTTING, filteredOrders.count { it.status == OrderStatus.IN_CUTTING }, AtelierBlue),
                    Triple(OrderStatus.IN_STITCHING, filteredOrders.count { it.status == OrderStatus.IN_STITCHING }, AmberHighlight),
                    Triple(OrderStatus.READY_FOR_DISPATCH, filteredOrders.count { it.status == OrderStatus.READY_FOR_DISPATCH }, EmeraldSuccess),
                    Triple(OrderStatus.DELIVERED, filteredOrders.count { it.status == OrderStatus.DELIVERED }, GoldDark)
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, SandBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "Order Status Breakdown (${filteredOrders.size} Bespoke)",
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp,
                            color = NavyObsidian
                        )
                        statusList.forEach { (label, count, color) ->
                            val ratio = count.toFloat() / totalOrd.toFloat()
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NavyObsidian)
                                    Text("$count order${if (count == 1) "" else "s"}", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = color)
                                }
                                LinearProgressIndicator(
                                    progress = { ratio.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = color,
                                    trackColor = Color(0xFFE2E8F0)
                                )
                            }
                        }
                    }
                }
            }

            // Top Models Card
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, SandBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Top Abaya Models (${selectedPeriod.label})",
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp,
                            color = NavyObsidian
                        )
                        if (topModels.isEmpty()) {
                            Text(
                                "No orders or retail sales recorded in this period yet.",
                                fontSize = 12.sp,
                                color = MutedSlate,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        } else {
                            topModels.forEachIndexed { idx, entry ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Surface(shape = CircleShape, color = AmberSoft, border = BorderStroke(1.dp, BurnishedGold)) {
                                            Text(
                                                "${idx + 1}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Black,
                                                color = GoldDark,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        Text(entry.key, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text("(${entry.value.first} pcs)", fontSize = 11.sp, color = MutedSlate)
                                    }
                                    Text(
                                        AtelierPrintManager.formatMoney(entry.value.second),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 12.5.sp,
                                        color = GoldDark
                                    )
                                }
                                if (idx < topModels.lastIndex) HorizontalDivider(color = SandBorder)
                            }
                        }
                    }
                }
            }

            // Recent Transactions in Period
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, SandBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Recent Activity (${selectedPeriod.label})",
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp,
                            color = NavyObsidian
                        )
                        val combinedCount = recentOrdersInPeriod.size + recentRetailInPeriod.size
                        if (combinedCount == 0) {
                            Text(
                                "Create a POS sale or Bespoke order to populate live sales reports.",
                                fontSize = 12.sp,
                                color = MutedSlate
                            )
                        } else {
                            recentOrdersInPeriod.take(5).forEach { o ->
                                val isRefunded = o.status == OrderStatus.REFUNDED
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text("#${o.invoiceNo} • ${o.customerName}", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                            if (isRefunded) {
                                                Surface(shape = RoundedCornerShape(999.dp), color = CrimsonSoft) {
                                                    Text(
                                                        "REFUNDED",
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Black,
                                                        color = CrimsonError,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text("Bespoke • ${o.status} • ${AtelierPrintManager.formatDateTime(o.dateIso)}", fontSize = 10.5.sp, color = MutedSlate)
                                    }
                                    Text(
                                        AtelierPrintManager.formatMoney(o.grossTotal),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 12.5.sp,
                                        color = if (isRefunded) CrimsonError else GoldDark
                                    )
                                }
                                HorizontalDivider(color = SandBorder)
                            }
                            recentRetailInPeriod.take(5).forEach { r ->
                                val isRefunded = r.status.equals("Refunded", ignoreCase = true)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text("${r.receiptNo} • POS (${r.paymentMode})", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                            if (isRefunded) {
                                                Surface(shape = RoundedCornerShape(999.dp), color = CrimsonSoft) {
                                                    Text(
                                                        "REFUNDED",
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Black,
                                                        color = CrimsonError,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text("Cashier: ${r.staff} • ${AtelierPrintManager.formatDateTime(r.dateIso)}", fontSize = 10.5.sp, color = MutedSlate)
                                    }
                                    Text(
                                        AtelierPrintManager.formatMoney(r.grossTotal),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 12.5.sp,
                                        color = if (isRefunded) CrimsonError else AtelierBlue
                                    )
                                }
                                HorizontalDivider(color = SandBorder)
                            }
                        }
                    }
                }
            }
        } else if (selectedSection == 1) {
            vatAndExpensesItems(
                shop = shop,
                orders = orders,
                retailSales = retailSales,
                expenses = expenses,
                selectedYearMonth = selectedYearMonth,
                onChangeYearMonth = { selectedYearMonth = it },
                onOpenAddExpense = { showAddExpenseDialog = true },
                onDeleteExpense = onDeleteExpense,
                onToast = onToast
            )
        } else {
            // Inventory Section
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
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
                                "Abaya Model Inventory (${products.size})",
                                fontWeight = FontWeight.Black,
                                fontSize = 15.sp,
                                color = NavyObsidian
                            )
                            Button(
                                onClick = onAddModel,
                                colors = ButtonDefaults.buttonColors(containerColor = AtelierBlue),
                                contentPadding = PaddingValues(horizontal = 12.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Model", fontSize = 12.sp)
                            }
                        }

                        products.chunked(2).forEach { rowProducts ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                rowProducts.forEach { prod ->
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                        color = IvoryPaper,
                                        border = BorderStroke(1.dp, SlateBorder)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(52.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(PureWhite)
                                                        .border(1.dp, SandBorder, RoundedCornerShape(8.dp)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    val f = prod.imagePath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
                                                    if (f != null) {
                                                        AsyncImage(model = f, contentDescription = prod.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                                                    } else {
                                                        Icon(Icons.Default.Checkroom, contentDescription = null, tint = BurnishedGold)
                                                    }
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Surface(shape = RoundedCornerShape(999.dp), color = AmberSoft, border = BorderStroke(1.dp, BurnishedGold)) {
                                                        Text(prod.modelNumber, fontSize = 9.5.sp, fontWeight = FontWeight.Black, color = GoldDark, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                                    }
                                                    Text(prod.name, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text(AtelierPrintManager.formatMoney(prod.sellPrice), fontWeight = FontWeight.Black, fontSize = 11.5.sp, color = GoldDark)
                                                }
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Button(
                                                    onClick = { onBarcodeModel(prod.id) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = AtelierBlue),
                                                    contentPadding = PaddingValues(horizontal = 6.dp),
                                                    modifier = Modifier.weight(1f).height(34.dp)
                                                ) {
                                                    Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(14.dp))
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Text("Tag", fontSize = 11.sp)
                                                }
                                                OutlinedButton(
                                                    onClick = { onEditModel(prod) },
                                                    contentPadding = PaddingValues(horizontal = 6.dp),
                                                    modifier = Modifier.weight(1f).height(34.dp)
                                                ) {
                                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Text("Edit", fontSize = 11.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                                if (rowProducts.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddExpenseDialog) {
        AddExpenseDialog(
            onDismiss = { showAddExpenseDialog = false },
            onSave = onAddExpense
        )
    }
}

@Composable
private fun KpiCard(
    label: String,
    value: String,
    sub: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, SandBorder)
    ) {
        Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(label.uppercase(), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = MutedSlate, maxLines = 1)
            Text(value, fontWeight = FontWeight.Black, fontSize = 15.5.sp, color = valueColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(sub, fontSize = 10.sp, color = MutedSlate, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SalesTrendChartCard(
    title: String,
    buckets: List<ChartBucket>
) {
    val maxVal = buckets.maxOfOrNull { it.totalSales }?.coerceAtLeast(100.0) ?: 100.0

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, SandBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, fontWeight = FontWeight.Black, fontSize = 13.5.sp, color = NavyObsidian, modifier = Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    LegendDot("Bespoke", BurnishedGold)
                    LegendDot("POS", AtelierBlue)
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
            ) {
                val count = buckets.size.coerceAtLeast(1)
                val slotW = size.width / count.toFloat()
                val barW = (slotW * 0.46f).coerceAtMost(42f)
                val chartH = size.height - 8f

                // Horizontal baseline & mid guide
                drawLine(
                    color = Color(0xFFE2E8F0),
                    start = Offset(0f, chartH),
                    end = Offset(size.width, chartH),
                    strokeWidth = 2f
                )
                drawLine(
                    color = Color(0xFFF1F5F9),
                    start = Offset(0f, chartH * 0.5f),
                    end = Offset(size.width, chartH * 0.5f),
                    strokeWidth = 1.5f
                )

                buckets.forEachIndexed { idx, bucket ->
                    val cx = idx * slotW + slotW / 2f
                    val left = cx - barW / 2f
                    val totalH = ((bucket.totalSales / maxVal).toFloat() * (chartH - 10f))
                    val bespokeH = ((bucket.bespokeSales / maxVal).toFloat() * (chartH - 10f))
                    val retailH = ((bucket.retailSales / maxVal).toFloat() * (chartH - 10f))

                    if (totalH <= 1f) {
                        // Subtle empty bar base
                        drawRoundRect(
                            color = Color(0xFFE2E8F0),
                            topLeft = Offset(left, chartH - 6f),
                            size = Size(barW, 6f),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                    } else {
                        if (bespokeH > 0f) {
                            drawRoundRect(
                                color = Color(0xFFC5A059),
                                topLeft = Offset(left, chartH - bespokeH),
                                size = Size(barW, bespokeH),
                                cornerRadius = CornerRadius(5f, 5f)
                            )
                        }
                        if (retailH > 0f) {
                            drawRoundRect(
                                color = Color(0xFF1D4ED8),
                                topLeft = Offset(left, chartH - bespokeH - retailH),
                                size = Size(barW, retailH),
                                cornerRadius = CornerRadius(5f, 5f)
                            )
                        }
                    }
                }
            }

            // Labels row matching bar slots
            Row(modifier = Modifier.fillMaxWidth()) {
                buckets.forEach { bucket ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = bucket.label,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = NavyObsidian,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "${bucket.orderCount} ord",
                            fontSize = 9.sp,
                            color = MutedSlate,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MutedSlate)
    }
}

@Composable
fun SettingsScreen(
    shop: ShopSettingsEntity,
    staffList: List<StaffEntity>,
    cloudSyncStatus: CloudSyncStatus,
    onSaveShop: (name: String, nameAr: String, trn: String, phone: String, address: String, webhook: String) -> Unit,
    onSyncNow: () -> Unit,
    onUploadLogo: (android.net.Uri) -> Unit,
    onRemoveLogo: () -> Unit,
    onAddStaff: (name: String, pin: String, role: String) -> Unit,
    onUpdateStaffPin: (StaffEntity, String) -> Unit,
    onDeleteStaff: (String) -> Unit,
    onBuildExportHtml: suspend () -> String,
    onBuildFullBackupJson: suspend () -> String,
    onInspectBackupJson: (String) -> Result<BackupSummary>,
    onRestoreBackupJson: suspend (String) -> Result<BackupSummary>
) {
    var name by remember(shop.name) { mutableStateOf(shop.name) }
    var nameAr by remember(shop.nameAr) { mutableStateOf(shop.nameAr) }
    var trn by remember(shop.trn) { mutableStateOf(shop.trn) }
    var phone by remember(shop.phone) { mutableStateOf(shop.phone) }
    var address by remember(shop.address) { mutableStateOf(shop.address) }
    var webhook by remember(shop.webhookUrl) { mutableStateOf(shop.webhookUrl) }

    var newStaffName by remember { mutableStateOf("") }
    var newStaffPin by remember { mutableStateOf("") }
    var newStaffRole by remember { mutableStateOf("front_desk") }
    var roleMenuOpen by remember { mutableStateOf(false) }

    var staffToDelete by remember { mutableStateOf<StaffEntity?>(null) }
    var isExportingHtml by remember { mutableStateOf(false) }
    var isWorkingBackup by remember { mutableStateOf(false) }
    var pendingRestore by remember { mutableStateOf<Pair<String, BackupSummary>?>(null) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onUploadLogo(uri) }

    val backupSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isWorkingBackup = true
                val ok = runCatching {
                    val json = onBuildFullBackupJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("Cannot open destination file")
                    }
                }.isSuccess
                isWorkingBackup = false
                Toast.makeText(
                    context,
                    if (ok) "Full backup (.json) saved safely! Keep it before uninstalling." else "Could not save backup file.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    val backupRestorePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isWorkingBackup = true
                val readRes = runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                            ?: error("Could not read selected file")
                    }
                }
                isWorkingBackup = false
                readRes.onSuccess { rawJson ->
                    onInspectBackupJson(rawJson).onSuccess { summary ->
                        pendingRestore = rawJson to summary
                    }.onFailure { err ->
                        Toast.makeText(context, err.message ?: "Invalid backup file", Toast.LENGTH_LONG).show()
                    }
                }.onFailure {
                    Toast.makeText(context, "Could not open selected backup file", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val htmlExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isExportingHtml = true
                val ok = runCatching {
                    val html = onBuildExportHtml()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(html.toByteArray(Charsets.UTF_8))
                        } ?: error("Cannot open destination stream")
                    }
                }.isSuccess
                isExportingHtml = false
                Toast.makeText(
                    context,
                    if (ok) "HTML app & all synced data saved! Open in any browser." else "Could not export HTML website.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = PureWhite,
            border = BorderStroke(1.dp, SandBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Shop Profile & Google Sheets Cloud Sync", fontWeight = FontWeight.Black, fontSize = 15.sp, color = NavyObsidian)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Shop Name (EN)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = nameAr, onValueChange = { nameAr = it }, label = { Text("Shop Name (AR)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = trn, onValueChange = { trn = it }, label = { Text("UAE VAT TRN") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = webhook, onValueChange = { webhook = it }, label = { Text("Google Sheets Webhook URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (cloudSyncStatus.isError) CrimsonSoft else EmeraldSoft,
                    border = BorderStroke(
                        1.dp,
                        if (cloudSyncStatus.isError) CrimsonError.copy(alpha = 0.5f) else EmeraldSuccess.copy(alpha = 0.5f)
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
                                    text = if (cloudSyncStatus.isSyncing) "Syncing with Google Sheets..." else "Google Sheets Backup Status",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 12.sp,
                                    color = if (cloudSyncStatus.isError) CrimsonError else EmeraldSuccess
                                )
                                Text(
                                    text = cloudSyncStatus.lastMessage,
                                    fontSize = 11.sp,
                                    color = NavyObsidian
                                )
                                if (cloudSyncStatus.lastSyncedAt.isNotBlank()) {
                                    Text(
                                        text = "Last sync: ${cloudSyncStatus.lastSyncedAt}",
                                        fontSize = 10.sp,
                                        color = MutedSlate
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    if (webhook != shop.webhookUrl) {
                                        onSaveShop(name, nameAr, trn, phone, address, webhook)
                                    } else {
                                        onSyncNow()
                                    }
                                },
                                enabled = !cloudSyncStatus.isSyncing,
                                colors = ButtonDefaults.buttonColors(containerColor = GoldDark, contentColor = PureWhite),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("settings_backup_sync_btn")
                            ) {
                                Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Backup & Sync All Now", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val customLogoFile = shop.logoPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.5.dp, BurnishedGold, RoundedCornerShape(10.dp))
                    ) {
                        if (customLogoFile != null) {
                            AsyncImage(
                                model = customLogoFile,
                                contentDescription = shop.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.kifaf_brand_logo),
                                contentDescription = shop.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    ) {
                        Text("Upload Shop Logo", fontSize = 12.sp)
                    }
                    if (shop.logoPath.isNotBlank()) {
                        TextButton(onClick = onRemoveLogo) {
                            Text("Reset Default", color = CrimsonError, fontSize = 12.sp)
                        }
                    }
                }

                Button(
                    onClick = { onSaveShop(name, nameAr, trn, phone, address, webhook) },
                    modifier = Modifier.fillMaxWidth().height(46.dp).testTag("save_shop_settings_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = AtelierBlue)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Shop Settings", fontWeight = FontWeight.Bold)
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = PureWhite,
            border = BorderStroke(1.dp, SandBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Staff & 4-Digit PINs", fontWeight = FontWeight.Black, fontSize = 15.sp, color = NavyObsidian)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newStaffName, onValueChange = { newStaffName = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.weight(1.2f))
                    OutlinedTextField(
                        value = newStaffPin,
                        onValueChange = { v -> newStaffPin = v.filter { it.isDigit() }.take(4) },
                        label = { Text("4-Digit PIN") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.weight(1f)) {
                        val label = when (newStaffRole) {
                            "admin" -> "Owner / Admin (Full Access)"
                            "cutting_master" -> "Cutting Master (Orders Only)"
                            "delivery" -> "Staff (Tailor / POS)"
                            else -> "Staff (Front Desk / Sales)"
                        }
                        OutlinedTextField(value = label, onValueChange = {}, readOnly = true, label = { Text("Role") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Box(modifier = Modifier.matchParentSize().clickable { roleMenuOpen = true })
                        DropdownMenu(expanded = roleMenuOpen, onDismissRequest = { roleMenuOpen = false }) {
                            listOf(
                                "front_desk" to "Staff (Front Desk — No Reports)",
                                "cutting_master" to "Master (Orders / KOT Only)",
                                "delivery" to "Staff (Tailor / POS — No Reports)",
                                "admin" to "Owner / Admin (Full Access)"
                            ).forEach { (r, lbl) ->
                                DropdownMenuItem(text = { Text(lbl) }, onClick = { newStaffRole = r; roleMenuOpen = false })
                            }
                        }
                    }

                    Button(
                        onClick = {
                            onAddStaff(newStaffName, newStaffPin, newStaffRole)
                            newStaffName = ""
                            newStaffPin = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldDark)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Staff")
                    }
                }

                HorizontalDivider(color = SandBorder)

                staffList.forEach { st ->
                    var pinEdit by remember(st.id, st.pin) { mutableStateOf(st.pin) }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1.2f)) {
                            Text(st.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Surface(shape = RoundedCornerShape(999.dp), color = AtelierBlueSoft) {
                                Text(st.roleLabel, fontSize = 10.sp, color = AtelierBlue, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                            }
                        }
                        OutlinedTextField(
                            value = pinEdit,
                            onValueChange = { v ->
                                val clean = v.filter { it.isDigit() }.take(4)
                                pinEdit = clean
                                if (clean.length == 4) onUpdateStaffPin(st, clean)
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.width(86.dp)
                        )
                        if (st.id != "st1") {
                            IconButton(onClick = { staffToDelete = st }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete staff", tint = CrimsonError)
                            }
                        } else {
                            Surface(shape = RoundedCornerShape(999.dp), color = AmberSoft, border = BorderStroke(1.dp, BurnishedGold)) {
                                Text("Owner", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = GoldDark, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                    }
                    HorizontalDivider(color = SandBorder)
                }
            }
        }
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = PureWhite,
            border = BorderStroke(1.5.dp, BurnishedGold)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Standalone Website (.html)", fontWeight = FontWeight.Black, fontSize = 15.sp, color = NavyObsidian)
                Text(
                    text = "Exports a complete single-file HTML replica pre-loaded with all current Orders, Drawings, Photos, Stock Catalog, Staff PINs, Shop Logo & Google Sheets 2-way Sync.",
                    fontSize = 12.sp,
                    color = MutedSlate
                )
                if (isExportingHtml) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { htmlExportLauncher.launch("kifaf_couture_atelier.html") },
                        enabled = !isExportingHtml,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldDark, contentColor = PureWhite),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).height(46.dp).testTag("export_html_website_btn")
                    ) {
                        Text(if (isExportingHtml) "Packing Data..." else "Save .html File", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                isExportingHtml = true
                                runCatching {
                                    val html = onBuildExportHtml()
                                    val outFile = withContext(Dispatchers.IO) {
                                        val cacheDir = File(context.cacheDir, "shared_pdfs").apply { mkdirs() }
                                        File(cacheDir, "kifaf_couture_atelier.html").apply {
                                            writeText(html, Charsets.UTF_8)
                                        }
                                    }
                                    val uri = FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        outFile
                                    )
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/html"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        putExtra(Intent.EXTRA_SUBJECT, "${shop.name} App & Synced Data (HTML)")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Send Website HTML"))
                                }.onFailure {
                                    Toast.makeText(context, "Could not share HTML file", Toast.LENGTH_SHORT).show()
                                }
                                isExportingHtml = false
                            }
                        },
                        enabled = !isExportingHtml,
                        border = BorderStroke(1.dp, AtelierBlue),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).height(46.dp).testTag("share_html_website_btn")
                    ) {
                        Text("Share / Send HTML", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = AtelierBlue, maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = PureWhite,
            border = BorderStroke(1.5.dp, EmeraldSuccess)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Full Device Backup & Restore (.json)", fontWeight = FontWeight.Black, fontSize = 15.sp, color = NavyObsidian)
                Text(
                    text = "Uninstalling this app erases local product photos, sketches, logo, catalog stock & PINs. Save a complete backup file before deleting, and upload it here after reinstalling.",
                    fontSize = 12.sp,
                    color = MutedSlate
                )
                if (isWorkingBackup) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                            backupSaveLauncher.launch("KIFAF_Couture_Backup_$dateStr.json")
                        },
                        enabled = !isWorkingBackup,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = PureWhite),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).height(46.dp).testTag("save_full_backup_btn")
                    ) {
                        Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Save Backup", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                isWorkingBackup = true
                                runCatching {
                                    val json = onBuildFullBackupJson()
                                    val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                                    val outFile = withContext(Dispatchers.IO) {
                                        val cacheDir = File(context.cacheDir, "shared_pdfs").apply { mkdirs() }
                                        File(cacheDir, "KIFAF_Couture_Backup_$dateStr.json").apply {
                                            writeText(json, Charsets.UTF_8)
                                        }
                                    }
                                    val uri = FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        outFile
                                    )
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/json"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        putExtra(Intent.EXTRA_SUBJECT, "${shop.name} Full Data Backup (.json)")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Send Backup File"))
                                }.onFailure {
                                    Toast.makeText(context, "Could not share backup file", Toast.LENGTH_SHORT).show()
                                }
                                isWorkingBackup = false
                            }
                        },
                        enabled = !isWorkingBackup,
                        border = BorderStroke(1.dp, EmeraldSuccess),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).height(46.dp).testTag("share_full_backup_btn")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Send Backup", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = EmeraldSuccess, maxLines = 1, softWrap = false)
                    }
                }
                Button(
                    onClick = { backupRestorePicker.launch(arrayOf("application/json", "text/plain", "*/*")) },
                    enabled = !isWorkingBackup,
                    colors = ButtonDefaults.buttonColors(containerColor = AtelierBlue, contentColor = PureWhite),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("upload_restore_backup_btn")
                ) {
                    Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Upload / Restore Backup (.json)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }

    pendingRestore?.let { (rawJson, summary) ->
        AlertDialog(
            onDismissRequest = { if (!isWorkingBackup) pendingRestore = null },
            title = { Text("Restore Backup?") },
            text = {
                Text(
                    "Backup: ${summary.shopName}\n" +
                        "Exported: ${summary.exportedAt}\n\n" +
                        "• ${summary.ordersCount} Bespoke Orders (with photos & sketches)\n" +
                        "• ${summary.productsCount} Catalog Items\n" +
                        "• ${summary.retailSalesCount} POS Bills\n" +
                        "• ${summary.expensesCount} Expenses\n" +
                        "• ${summary.staffCount} Staff Accounts & PINs\n\n" +
                        "Restoring will replace current local app data with this backup."
                )
            },
            confirmButton = {
                Button(
                    enabled = !isWorkingBackup,
                    onClick = {
                        scope.launch {
                            isWorkingBackup = true
                            onRestoreBackupJson(rawJson)
                            isWorkingBackup = false
                            pendingRestore = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess)
                ) { Text("Restore All Data") }
            },
            dismissButton = {
                TextButton(
                    enabled = !isWorkingBackup,
                    onClick = { pendingRestore = null }
                ) { Text("Cancel") }
            }
        )
    }

    if (staffToDelete != null) {
        val target = staffToDelete!!
        AlertDialog(
            onDismissRequest = { staffToDelete = null },
            title = { Text("Remove Staff") },
            text = { Text("Remove ${target.name} from staff list?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteStaff(target.id)
                        staffToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError)
                ) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { staffToDelete = null }) { Text("Cancel") }
            }
        )
    }
}
