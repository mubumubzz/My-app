package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppAccessRecord
import com.example.data.AppDatabase
import com.example.data.AtelierRepository
import com.example.data.AtelierWorkspace
import com.example.data.BespokeAbayaItem
import com.example.data.CashSessionRecord
import com.example.data.CategoryEntity
import com.example.data.CloudSyncService
import com.example.data.CustomerCallRecord
import com.example.data.CustomerPhoneValidator
import com.example.data.CustomerProfile
import com.example.data.CustomerSummary
import com.example.data.CustomerVipTier
import com.example.data.DiscountUtils
import com.example.data.ExpenseEntity
import com.example.data.OrderCancelRequest
import com.example.data.OrderEntity
import com.example.data.OrderStatus
import com.example.data.PaymentModeReport
import com.example.data.PosPaymentUtils
import com.example.data.ProductEntity
import com.example.data.RetailCartItem
import com.example.data.RetailSaleEntity
import com.example.data.ShopSettingsEntity
import com.example.data.StaffEntity
import com.example.data.TailorEntity
import com.example.data.UaeMeasurements
import com.example.sync.BackgroundAlertEngine
import com.example.sync.WorkshopMonitorService
import com.example.util.AppAccessLogStore
import com.example.util.AtelierPrintManager
import com.example.util.BackupSummary
import com.example.util.CanvasStroke
import com.example.util.CashDrawerStore
import com.example.util.ClothOptionStore
import com.example.util.ClothSlot
import com.example.util.CustomerCallLogStore
import com.example.util.DocPrintTab
import com.example.util.DueDateUtils
import com.example.util.IntercomCallDto
import com.example.util.IntercomManager
import com.example.util.KotNotificationHelper
import com.example.util.OrderAdvancePaymentStore
import com.example.util.PaymentBreakdownCalculator
import com.example.util.QrCodeGenerator
import com.example.util.ScannedBillPdfData
import com.example.util.SketchAndImageUtils
import com.example.util.SketchGuideType
import com.example.util.SoundAlertHelper
import com.example.util.WeeklyReminderRecord
import com.example.util.WeeklyReminderStore
import com.example.util.WorkTickStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.random.Random

data class AbayaCardDraft(
    val localId: String = "ab_${System.nanoTime()}",
    val item: BespokeAbayaItem = BespokeAbayaItem(),
    val modelSketchStrokes: List<CanvasStroke> = emptyList(),
    val extraChartStrokes: List<CanvasStroke> = emptyList(),
    val shawlChartStrokes: List<CanvasStroke> = emptyList()
)

data class BespokeDraftState(
    val invoiceNo: String = DueDateUtils.formatFfInvoiceNo(1),
    val customerName: String = "",
    val mobile: String = "",
    val staffName: String = "Mubarak",
    val deliveryDate: String = AtelierPrintManager.defaultDueDateIso(10),
    val advancePaidInput: String = "0",
    val advancePaymentMode: String = "Cash",
    val discountType: String = DiscountUtils.TYPE_AMT,
    val discountInput: String = "",
    val abayas: List<AbayaCardDraft> = listOf(AbayaCardDraft())
)

data class KotBannerState(
    val invoiceNo: String,
    val customerName: String,
    val pieces: Int
)

data class ProductEditorState(
    val isOpen: Boolean = false,
    val editId: String? = null,
    val modelNumber: String = "",
    val barcode: String = "",
    val name: String = "",
    val categoryId: String = "cat_abayas",
    val sellPrice: String = "",
    val sellPriceIncludesVat: Boolean = true,
    val buyCost: String = "",
    val buyCostIncludesVat: Boolean = false,
    val stock: String = "10",
    val fabric: String = "",
    val detailLevel: Int = 50,
    val photoBitmap: Bitmap? = null,
    val photoPath: String = "",
    val sketchBitmap: Bitmap? = null,
    val sketchPath: String = ""
)

data class BarcodePrinterState(
    val isOpen: Boolean = false,
    val selectedProductId: String = "",
    val isThermal50x30: Boolean = true,
    val copies: Int = 4,
    val inclVat: Boolean = true,
    val includeLogo: Boolean = true
)

data class CloudSyncStatus(
    val isSyncing: Boolean = false,
    val lastMessage: String = "Ready for Google Sheets Sync",
    val lastSyncedAt: String = "",
    val isError: Boolean = false
)

class AtelierViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    private val repo = AtelierRepository(application, db.atelierDao(), CloudSyncService())

    val shopSettings: StateFlow<ShopSettingsEntity> = repo.shopSettings
        .map { it ?: ShopSettingsEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ShopSettingsEntity())

    val staffList: StateFlow<List<StaffEntity>> = repo.staffList
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tailors: StateFlow<List<TailorEntity>> = repo.tailors
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<CategoryEntity>> = repo.categories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val products: StateFlow<List<ProductEntity>> = repo.products
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val orders: StateFlow<List<OrderEntity>> = repo.orders
        .map { it.sortedWith(DueDateUtils.orderNewestFirstComparator) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val retailSales: StateFlow<List<RetailSaleEntity>> = repo.retailSales
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val expenses: StateFlow<List<ExpenseEntity>> = repo.expenses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeStaff: StateFlow<StaffEntity?> = combine(staffList, shopSettings) { list, shop ->
        list.firstOrNull { it.id == shop.activeStaffId } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val pendingOrdersCount: StateFlow<Int> = orders
        .map { list -> list.count { it.status != OrderStatus.DELIVERED && !OrderStatus.isClosedOut(it.status) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val kotPendingCount: StateFlow<Int> = orders
        .map { list ->
            list.count {
                it.status != OrderStatus.DELIVERED &&
                    !it.status.equals(OrderStatus.READY_FOR_DISPATCH, ignoreCase = true) &&
                    !it.status.equals("Ready Pickup", ignoreCase = true) &&
                    !OrderStatus.isClosedOut(it.status)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val customerSummaries: StateFlow<List<CustomerSummary>> = combine(orders, retailSales) { orderList, salesList ->
        buildCustomerSummaries(orderList, salesList)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allowedWorkspaces: StateFlow<List<AtelierWorkspace>> = activeStaff
        .map { allowedWorkspacesForRole(it?.role) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), allowedWorkspacesForRole(null))

    val primaryNavTabs: StateFlow<List<AtelierWorkspace>> = activeStaff
        .map { primaryNavTabsForRole(it?.role) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), primaryNavTabsForRole(null))

    private val _currentWorkspace = MutableStateFlow(AtelierWorkspace.POS)
    val currentWorkspace: StateFlow<AtelierWorkspace> = _currentWorkspace.asStateFlow()

    // PIN Screen State
    private val _isPinOverlayVisible = MutableStateFlow(true)
    val isPinOverlayVisible: StateFlow<Boolean> = _isPinOverlayVisible.asStateFlow()

    private val _pinSelectedStaffId = MutableStateFlow("st1")
    val pinSelectedStaffId: StateFlow<String> = _pinSelectedStaffId.asStateFlow()

    private val _pinBuffer = MutableStateFlow("")
    val pinBuffer: StateFlow<String> = _pinBuffer.asStateFlow()

    private val _pinError = MutableStateFlow<String?>(null)
    val pinError: StateFlow<String?> = _pinError.asStateFlow()

    private val _keepUnlockedSession = MutableStateFlow(true)
    val keepUnlockedSession: StateFlow<Boolean> = _keepUnlockedSession.asStateFlow()

    // POS State
    private val _posSearchQuery = MutableStateFlow("")
    val posSearchQuery: StateFlow<String> = _posSearchQuery.asStateFlow()

    private val _selectedCategoryId = MutableStateFlow("all")
    val selectedCategoryId: StateFlow<String> = _selectedCategoryId.asStateFlow()

    private val _cartItems = MutableStateFlow<List<RetailCartItem>>(emptyList())
    val cartItems: StateFlow<List<RetailCartItem>> = _cartItems.asStateFlow()

    private val _cartPayMode = MutableStateFlow("Cash")
    val cartPayMode: StateFlow<String> = _cartPayMode.asStateFlow()

    private val _cartDiscountType = MutableStateFlow(DiscountUtils.TYPE_AMT)
    val cartDiscountType: StateFlow<String> = _cartDiscountType.asStateFlow()

    private val _cartDiscountInput = MutableStateFlow("")
    val cartDiscountInput: StateFlow<String> = _cartDiscountInput.asStateFlow()

    private val _cartCustomerMode = MutableStateFlow("walkin")
    val cartCustomerMode: StateFlow<String> = _cartCustomerMode.asStateFlow()

    private val _cartCustomerName = MutableStateFlow("")
    val cartCustomerName: StateFlow<String> = _cartCustomerName.asStateFlow()

    private val _cartCustomerPhone = MutableStateFlow("")
    val cartCustomerPhone: StateFlow<String> = _cartCustomerPhone.asStateFlow()

    private val _cartSplitCashInput = MutableStateFlow("")
    val cartSplitCashInput: StateFlow<String> = _cartSplitCashInput.asStateFlow()

    private val _cartSplitCardInput = MutableStateFlow("")
    val cartSplitCardInput: StateFlow<String> = _cartSplitCardInput.asStateFlow()

    private val _cartSplitTransferInput = MutableStateFlow("")
    val cartSplitTransferInput: StateFlow<String> = _cartSplitTransferInput.asStateFlow()

    private val _cartCashTenderedInput = MutableStateFlow("")
    val cartCashTenderedInput: StateFlow<String> = _cartCashTenderedInput.asStateFlow()

    private val _receiptModalSale = MutableStateFlow<Pair<RetailSaleEntity, List<RetailCartItem>>?>(null)
    val receiptModalSale: StateFlow<Pair<RetailSaleEntity, List<RetailCartItem>>?> = _receiptModalSale.asStateFlow()

    private val _scannedQrBill = MutableStateFlow<ScannedBillPdfData?>(null)
    val scannedQrBill: StateFlow<ScannedBillPdfData?> = _scannedQrBill.asStateFlow()

    // Bespoke Draft State
    private val _bespokeDraft = MutableStateFlow(BespokeDraftState())
    val bespokeDraft: StateFlow<BespokeDraftState> = _bespokeDraft.asStateFlow()

    private val _copySizesSourceIdx = MutableStateFlow<Int?>(null)
    val copySizesSourceIdx: StateFlow<Int?> = _copySizesSourceIdx.asStateFlow()

    // Print Center & Settlement Modals
    private val _docPrintOrder = MutableStateFlow<OrderEntity?>(null)
    val docPrintOrder: StateFlow<OrderEntity?> = _docPrintOrder.asStateFlow()

    private val _isSubmittingOrder = MutableStateFlow(false)
    val isSubmittingOrder: StateFlow<Boolean> = _isSubmittingOrder.asStateFlow()

    private val _showMeasurementErrors = MutableStateFlow(false)
    val showMeasurementErrors: StateFlow<Boolean> = _showMeasurementErrors.asStateFlow()

    private val _docPrintTab = MutableStateFlow(DocPrintTab.ALL)
    val docPrintTab: StateFlow<DocPrintTab> = _docPrintTab.asStateFlow()

    private val _settlementOrder = MutableStateFlow<OrderEntity?>(null)
    val settlementOrder: StateFlow<OrderEntity?> = _settlementOrder.asStateFlow()

    private val _kotBanner = MutableStateFlow<KotBannerState?>(null)
    val kotBanner: StateFlow<KotBannerState?> = _kotBanner.asStateFlow()

    // Product Editor & Barcode Printer
    private val _productEditor = MutableStateFlow(ProductEditorState())
    val productEditor: StateFlow<ProductEditorState> = _productEditor.asStateFlow()

    private val _barcodePrinter = MutableStateFlow(BarcodePrinterState())
    val barcodePrinter: StateFlow<BarcodePrinterState> = _barcodePrinter.asStateFlow()

    // Orders filter
    private val _ordersSearchQuery = MutableStateFlow("")
    val ordersSearchQuery: StateFlow<String> = _ordersSearchQuery.asStateFlow()

    private val _ordersStatusFilter = MutableStateFlow("all")
    val ordersStatusFilter: StateFlow<String> = _ordersStatusFilter.asStateFlow()

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 10)
    val toastMessages = _toastMessages.asSharedFlow()

    private val _cloudSyncStatus = MutableStateFlow(CloudSyncStatus())
    val cloudSyncStatus: StateFlow<CloudSyncStatus> = _cloudSyncStatus.asStateFlow()

    // Intercom State
    private val _intercomCalls = MutableStateFlow(IntercomManager.loadCalls(application))
    val intercomCalls: StateFlow<List<IntercomCallDto>> = _intercomCalls.asStateFlow()

    val pendingCancelRequests: StateFlow<List<OrderCancelRequest>> = combine(_intercomCalls, orders) { calls, ordList ->
        val openInvoices = ordList
            .filter { it.status != OrderStatus.DELIVERED && !OrderStatus.isClosedOut(it.status) }
            .associateBy { it.invoiceNo.trim().uppercase() }
        val latestReqByInv = linkedMapOf<String, IntercomCallDto>()
        val latestResolutionByInv = mutableMapOf<String, Long>()
        calls.sortedBy { it.createdAtMillis }.forEach { c ->
            val ref = c.orderRef.trim().uppercase()
            if (ref.isEmpty()) return@forEach
            val msg = c.message.trim()
            if (msg.startsWith("[CANCEL_REQUEST]", ignoreCase = true)) {
                latestReqByInv[ref] = c
            } else if (
                msg.startsWith("[CANCEL_APPROVED]", ignoreCase = true) ||
                msg.startsWith("[CANCEL_REJECTED]", ignoreCase = true)
            ) {
                val prev = latestResolutionByInv[ref] ?: 0L
                if (c.createdAtMillis > prev) latestResolutionByInv[ref] = c.createdAtMillis
            }
        }
        latestReqByInv.entries.mapNotNull { (refKey, reqCall) ->
            val ord = openInvoices[refKey] ?: return@mapNotNull null
            val resolvedAt = latestResolutionByInv[refKey] ?: 0L
            if (resolvedAt >= reqCall.createdAtMillis) return@mapNotNull null
            val body = reqCall.message.removePrefix("[CANCEL_REQUEST]").trim()
            val amtMatch = Regex("""\[REFUND:([0-9]+(?:\.[0-9]+)?)\]""").find(body)
            val parsedAmt = amtMatch?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: ord.advancePaid
            val cleanReason = body.replace(Regex("""\[REFUND:[^\]]*\]"""), "").trim()
            OrderCancelRequest(
                id = reqCall.id,
                invoiceNo = ord.invoiceNo,
                requestedBy = reqCall.senderName.ifBlank { "Sales" },
                reason = cleanReason.ifBlank { "Customer cancelled order" },
                refundAmount = parsedAmt.coerceAtLeast(0.0),
                createdAtMillis = reqCall.createdAtMillis,
                dateIso = reqCall.dateIso
            )
        }.sortedByDescending { it.createdAtMillis }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _unreadIntercomCount = MutableStateFlow(0)
    val unreadIntercomCount: StateFlow<Int> = _unreadIntercomCount.asStateFlow()

    private val _intercomBanner = MutableStateFlow<IntercomCallDto?>(null)
    val intercomBanner: StateFlow<IntercomCallDto?> = _intercomBanner.asStateFlow()

    private val _isIntercomOpen = MutableStateFlow(false)
    val isIntercomOpen: StateFlow<Boolean> = _isIntercomOpen.asStateFlow()

    private val _staffPhones = MutableStateFlow(IntercomManager.loadPhones(application))
    val staffPhones: StateFlow<Map<String, String>> = _staffPhones.asStateFlow()

    private val _playingIntercomId = MutableStateFlow<String?>(null)
    val playingIntercomId: StateFlow<String?> = _playingIntercomId.asStateFlow()

    private val _weeklyReminders = MutableStateFlow(WeeklyReminderStore.getMap(application))
    val weeklyReminders: StateFlow<Map<String, WeeklyReminderRecord>> = _weeklyReminders.asStateFlow()

    private val _workTickOptions = MutableStateFlow(WorkTickStore.getAllOptions(application))
    val workTickOptions: StateFlow<List<String>> = _workTickOptions.asStateFlow()

    private val _garmentClothOptions = MutableStateFlow(ClothOptionStore.getAllOptions(application, ClothSlot.GARMENT))
    val garmentClothOptions: StateFlow<List<String>> = _garmentClothOptions.asStateFlow()

    private val _bottomClothOptions = MutableStateFlow(ClothOptionStore.getAllOptions(application, ClothSlot.BOTTOM))
    val bottomClothOptions: StateFlow<List<String>> = _bottomClothOptions.asStateFlow()

    private val _shawlClothOptions = MutableStateFlow(ClothOptionStore.getAllOptions(application, ClothSlot.SHAWL))
    val shawlClothOptions: StateFlow<List<String>> = _shawlClothOptions.asStateFlow()

    private val _customerCallLogs = MutableStateFlow(CustomerCallLogStore.getAllCalls(application))
    val customerCallLogs: StateFlow<List<CustomerCallRecord>> = _customerCallLogs.asStateFlow()

    private val _appAccessLogs = MutableStateFlow(AppAccessLogStore.getAllLogs(application))
    val appAccessLogs: StateFlow<List<AppAccessRecord>> = _appAccessLogs.asStateFlow()

    private val _cashSessions = MutableStateFlow(CashDrawerStore.getAllSessions(application))
    val cashSessions: StateFlow<List<CashSessionRecord>> = _cashSessions.asStateFlow()

    val openCashSession: StateFlow<CashSessionRecord?> = _cashSessions
        .map { list -> list.firstOrNull { it.status == "OPEN" } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CashDrawerStore.getOpenSession(application))

    fun getCashSessionBreakdown(session: CashSessionRecord?): PaymentModeReport {
        val targetDate = session?.dateIso ?: CashDrawerStore.todayDateIso()
        return PaymentBreakdownCalculator.forDay(
            context = getApplication(),
            dayIso = targetDate,
            orders = orders.value,
            retailSales = retailSales.value,
            expenses = expenses.value
        )
    }

    fun computeExpectedCashForSession(session: CashSessionRecord?): Double {
        val breakdown = getCashSessionBreakdown(session)
        val openCash = session?.openingCash ?: 0.0
        return kotlin.math.round((openCash + breakdown.netCashInDrawer) * 100.0) / 100.0
    }

    private fun defaultOpeningCashSuggestion(sessions: List<CashSessionRecord> = _cashSessions.value): String {
        val lastClosed = sessions.firstOrNull { it.status == "CLOSED" && it.closingCash != null }
        val amt = lastClosed?.closingCash ?: 0.0
        return if (amt > 0.0) String.format(Locale.US, "%.2f", amt) else ""
    }

    private val _pinOpeningCashInput = MutableStateFlow(defaultOpeningCashSuggestion())
    val pinOpeningCashInput: StateFlow<String> = _pinOpeningCashInput.asStateFlow()

    fun updatePinOpeningCashInput(value: String) {
        _pinOpeningCashInput.value = value
    }

    fun openCashRegister(openingCashInput: String, notes: String = "") {
        val amount = openingCashInput.toDoubleOrNull()?.coerceAtLeast(0.0)
        if (amount == null) {
            emitToast("Enter valid Opening Cash amount")
            return
        }
        val staffName = activeStaff.value?.name ?: "Staff"
        val (entry, updated) = CashDrawerStore.openSession(
            context = getApplication(),
            openingCash = amount,
            staffName = staffName,
            notes = notes
        )
        _cashSessions.value = updated
        viewModelScope.launch {
            repo.pushCashSession(shopSettings.value.webhookUrl, entry)
        }
        emitToast("Shop Opened — Opening Cash: ${AtelierPrintManager.formatMoney(amount)}")
    }

    fun closeCashRegister(closingCashInput: String, notes: String = ""): Boolean {
        val actual = closingCashInput.toDoubleOrNull()?.coerceAtLeast(0.0)
        if (actual == null) {
            emitToast("Enter counted Closing Cash amount")
            return false
        }
        val currentOpen = openCashSession.value
        val expected = computeExpectedCashForSession(currentOpen)
        val staffName = activeStaff.value?.name ?: "Staff"
        val (entry, updated) = CashDrawerStore.closeSession(
            context = getApplication(),
            sessionId = currentOpen?.id,
            closingCash = actual,
            expectedCash = expected,
            staffName = staffName,
            notes = notes
        )
        _cashSessions.value = updated
        _pinOpeningCashInput.value = String.format(Locale.US, "%.2f", actual)
        viewModelScope.launch {
            repo.pushCashSession(shopSettings.value.webhookUrl, entry)
        }
        val diff = entry.difference
        val diffLabel = if (kotlin.math.abs(diff) < 0.01) "Balanced!"
        else if (diff > 0) "+${AtelierPrintManager.formatMoney(diff)} Over"
        else "-${AtelierPrintManager.formatMoney(-diff)} Short"
        emitToast("Shift Closed — Cash: ${AtelierPrintManager.formatMoney(actual)} ($diffLabel)")
        return true
    }

    fun logoutWithClosingCash(closingCashInput: String, notes: String = "") {
        if (closeCashRegister(closingCashInput, notes)) {
            openSwitchStaffOverlay()
        }
    }

    private val themePrefs = application.getSharedPreferences("kifaf_theme_prefs", android.content.Context.MODE_PRIVATE)
    private val _isDarkTheme = MutableStateFlow(themePrefs.getBoolean("is_dark_theme", false))
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    fun setDarkTheme(dark: Boolean) {
        _isDarkTheme.value = dark
        themePrefs.edit().putBoolean("is_dark_theme", dark).apply()
    }

    fun toggleTheme() {
        setDarkTheme(!_isDarkTheme.value)
    }

    private val _isGlassStyle = MutableStateFlow(themePrefs.getBoolean("is_glass_style", true))
    val isGlassStyle: StateFlow<Boolean> = _isGlassStyle.asStateFlow()

    fun setGlassStyle(glass: Boolean) {
        _isGlassStyle.value = glass
        themePrefs.edit().putBoolean("is_glass_style", glass).apply()
    }

    private val _bgMonitorEnabled = MutableStateFlow(BackgroundAlertEngine.isMonitorEnabled(application))
    val bgMonitorEnabled: StateFlow<Boolean> = _bgMonitorEnabled.asStateFlow()

    fun setBgMonitorEnabled(enabled: Boolean) {
        _bgMonitorEnabled.value = enabled
        val ctx = getApplication<Application>()
        BackgroundAlertEngine.setMonitorEnabled(ctx, enabled)
        if (enabled) {
            WorkshopMonitorService.startIfEnabled(ctx)
            emitToast("Lock-Screen & Closed-App Alerts Enabled")
        } else {
            WorkshopMonitorService.stop(ctx)
            emitToast("Background Lock-Screen Alerts Paused")
        }
    }

    @Volatile
    private var isSyncingCloud = false
    private var hasCompletedInitialSync = false
    private val alertedDueInvoiceIds = mutableSetOf<String>()
    private val seenIntercomIds = java.util.Collections.synchronizedSet(
        IntercomManager.loadCalls(application).map { it.id }.toMutableSet()
    )
    private val localSentIntercomIds = java.util.Collections.synchronizedSet(mutableSetOf<String>())

    init {
        viewModelScope.launch {
            repo.ensureSeeded()
            resetBespokeDraft()
            syncCloudOrdersInternal(isManual = false)
            while (isActive) {
                val intervalMs = if (_cloudSyncStatus.value.isError) 30_000L else 15_000L
                delay(intervalMs)
                syncCloudOrdersInternal(isManual = false)
            }
        }
        viewModelScope.launch {
            combine(shopSettings, orders) { settings, orderList ->
                DueDateUtils.formatFfInvoiceNo(computeNextOrderNumber(settings.nextOrderNumber, orderList))
            }.collect { nextInv ->
                _bespokeDraft.update { d ->
                    if (d.customerName.isBlank() && d.mobile.isBlank() && d.invoiceNo != nextInv) {
                        d.copy(invoiceNo = nextInv)
                    } else d
                }
            }
        }
        viewModelScope.launch {
            orders.collect { list ->
                val staff = activeStaff.value
                val myRole = staff?.role.orEmpty()
                val myName = staff?.name.orEmpty()

                if (myRole != "tailor") {
                    val urgent = DueDateUtils.computeOrderProgressStats(list).urgentTwoDayOrders
                    var newlyNotified = 0
                    urgent.forEach { info ->
                        val key = "${info.order.invoiceNo}_${info.daysRemaining}"
                        if (alertedDueInvoiceIds.add(key) &&
                            BackgroundAlertEngine.markDueNotifiedToday(getApplication(), info.order.invoiceNo, info.daysRemaining)
                        ) {
                            KotNotificationHelper.showDueDateNotification(getApplication(), info)
                            newlyNotified++
                        }
                    }
                    if (newlyNotified > 0 && urgent.isNotEmpty()) {
                        val first = urgent.first()
                        emitToast("Due Date Alert: #${first.order.invoiceNo} (${first.order.customerName}) — ${first.badgeText}")
                    }
                }

                // Automatic tailor due-date alerts (-2 days before customer delivery)
                var newlyTailorNotified = 0
                var firstTailorAlertText: String? = null
                list.forEach { order ->
                    val tailorDue = DueDateUtils.evaluateTailorOrderDue(order) ?: return@forEach
                    if (tailorDue.daysRemaining > 0) return@forEach
                    val assignedTailors = repo.parseAbayas(order.abayasJson)
                        .map { it.assignedTailor.trim() }
                        .filter { it.isNotBlank() }
                        .distinct()
                    assignedTailors.forEach { tailorName ->
                        val isRelevant = myRole != "tailor" || BackgroundAlertEngine.matchesTailorName(tailorName, myName)
                        if (isRelevant &&
                            BackgroundAlertEngine.markTailorDueNotifiedToday(getApplication(), order.invoiceNo, tailorName)
                        ) {
                            KotNotificationHelper.showTailorDueDateNotification(getApplication(), tailorDue, tailorName)
                            newlyTailorNotified++
                            if (firstTailorAlertText == null) {
                                firstTailorAlertText = "Tailor Due Alert: #${order.invoiceNo} ($tailorName) — ${tailorDue.formattedDueDate}"
                            }
                            if (shopSettings.value.webhookUrl.isNotBlank()) {
                                val now = System.currentTimeMillis()
                                val dayKey = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(java.util.Date(now))
                                val call = IntercomCallDto(
                                    id = "TDUE-${order.invoiceNo.trim().uppercase()}-${BackgroundAlertEngine.normalizeTailorKey(tailorName).replace(" ", "_")}-$dayKey",
                                    senderName = "Atelier Auto-Alert",
                                    senderRole = "admin",
                                    targetRole = "tailor",
                                    targetName = tailorName,
                                    message = "Due date reached for #${order.invoiceNo} (${tailorDue.formattedDueDate} • ${tailorDue.badgeText}). Please finish stitching & mark Ready.",
                                    orderRef = order.invoiceNo,
                                    audioB64 = "",
                                    createdAtMillis = now,
                                    dateIso = AtelierPrintManager.currentIsoTimestamp(),
                                    isReply = false
                                )
                                BackgroundAlertEngine.markIntercomSeen(getApplication(), listOf(call.id))
                                viewModelScope.launch {
                                    repo.pushIntercomCall(shopSettings.value.webhookUrl, call)
                                }
                            }
                        }
                    }
                }
                if (newlyTailorNotified > 0 && firstTailorAlertText != null) {
                    emitToast(firstTailorAlertText!!)
                }
            }
        }
    }

    private fun computeNextOrderNumber(baseNext: Int, existingOrders: List<OrderEntity>): Int {
        val used = existingOrders.map { it.invoiceNo.trim().uppercase() }.toSet()
        var candidate = baseNext.coerceAtLeast(1)
        while (DueDateUtils.formatFfInvoiceNo(candidate).uppercase() in used && candidate < 10_000_000) {
            candidate++
        }
        return candidate
    }

    fun markWeeklyReminderSent(invoiceNo: String) {
        _weeklyReminders.value = WeeklyReminderStore.recordReminderSent(getApplication(), invoiceNo)
        emitToast("Weekly reminder recorded for #$invoiceNo")
    }

    fun emitToast(msg: String) {
        _toastMessages.tryEmit(msg)
    }

    fun addWorkTickOption(rawOption: String) {
        val clean = rawOption.trim()
        if (clean.isEmpty()) {
            emitToast("Enter a work tick label")
            return
        }
        _workTickOptions.value = WorkTickStore.addOption(getApplication(), clean)
        emitToast("Work option \"$clean\" added")
    }

    fun removeCustomWorkTickOption(option: String) {
        _workTickOptions.value = WorkTickStore.removeCustomOption(getApplication(), option)
        emitToast("Removed \"$option\"")
    }

    fun addGarmentClothOption(rawCloth: String): String {
        val clean = rawCloth.trim()
        if (clean.isEmpty()) {
            emitToast("Enter cloth name")
            return ""
        }
        _garmentClothOptions.value = ClothOptionStore.addOption(getApplication(), ClothSlot.GARMENT, clean)
        viewModelScope.launch { repo.pushClothOptions(shopSettings.value.webhookUrl) }
        emitToast("Top/Garment cloth \"$clean\" added")
        return _garmentClothOptions.value.firstOrNull { it.equals(clean, ignoreCase = true) } ?: clean
    }

    fun addBottomClothOption(rawCloth: String): String {
        val clean = rawCloth.trim()
        if (clean.isEmpty()) {
            emitToast("Enter bottom/pant cloth name")
            return ""
        }
        _bottomClothOptions.value = ClothOptionStore.addOption(getApplication(), ClothSlot.BOTTOM, clean)
        viewModelScope.launch { repo.pushClothOptions(shopSettings.value.webhookUrl) }
        emitToast("Bottom/Pant cloth \"$clean\" added")
        return _bottomClothOptions.value.firstOrNull { it.equals(clean, ignoreCase = true) } ?: clean
    }

    fun addShawlClothOption(rawCloth: String): String {
        val clean = rawCloth.trim()
        if (clean.isEmpty()) {
            emitToast("Enter shawl cloth name")
            return ""
        }
        _shawlClothOptions.value = ClothOptionStore.addOption(getApplication(), ClothSlot.SHAWL, clean)
        viewModelScope.launch { repo.pushClothOptions(shopSettings.value.webhookUrl) }
        emitToast("Shawl cloth \"$clean\" added")
        return _shawlClothOptions.value.firstOrNull { it.equals(clean, ignoreCase = true) } ?: clean
    }

    fun deleteGarmentClothOption(cloth: String) {
        _garmentClothOptions.value = ClothOptionStore.deleteOption(getApplication(), ClothSlot.GARMENT, cloth)
        viewModelScope.launch { repo.pushClothOptions(shopSettings.value.webhookUrl) }
        emitToast("Removed \"$cloth\"")
    }

    fun deleteBottomClothOption(cloth: String) {
        _bottomClothOptions.value = ClothOptionStore.deleteOption(getApplication(), ClothSlot.BOTTOM, cloth)
        viewModelScope.launch { repo.pushClothOptions(shopSettings.value.webhookUrl) }
        emitToast("Removed \"$cloth\"")
    }

    fun deleteShawlClothOption(cloth: String) {
        _shawlClothOptions.value = ClothOptionStore.deleteOption(getApplication(), ClothSlot.SHAWL, cloth)
        viewModelScope.launch { repo.pushClothOptions(shopSettings.value.webhookUrl) }
        emitToast("Removed \"$cloth\"")
    }

    fun resetClothDefaults(slot: ClothSlot) {
        val refreshed = ClothOptionStore.resetDefaults(getApplication(), slot)
        when (slot) {
            ClothSlot.GARMENT -> _garmentClothOptions.value = refreshed
            ClothSlot.BOTTOM -> _bottomClothOptions.value = refreshed
            ClothSlot.SHAWL -> _shawlClothOptions.value = refreshed
        }
        viewModelScope.launch { repo.pushClothOptions(shopSettings.value.webhookUrl) }
        emitToast("Default cloth options restored")
    }

    fun recordCustomerCall(customerName: String, mobile: String, invoiceNo: String = "") {
        val staffName = activeStaff.value?.name ?: "Staff"
        val (entry, updated) = CustomerCallLogStore.recordCallWithEntry(
            context = getApplication(),
            customerName = customerName,
            mobile = mobile,
            invoiceNo = invoiceNo,
            calledBy = staffName
        )
        _customerCallLogs.value = updated
        if (entry != null) {
            viewModelScope.launch {
                repo.pushCustomerCall(shopSettings.value.webhookUrl, entry)
            }
        }
    }

    fun addCategory(rawName: String, selectInPos: Boolean = false, selectInEditor: Boolean = false) {
        val clean = rawName.trim()
        if (clean.isEmpty()) {
            emitToast("Enter category name")
            return
        }
        val existing = categories.value.firstOrNull { it.name.equals(clean, ignoreCase = true) }
        if (existing != null) {
            if (selectInPos && existing.id != "cat_abayas") _selectedCategoryId.value = existing.id
            if (selectInEditor) _productEditor.update { it.copy(categoryId = existing.id) }
            emitToast("Category \"${existing.name}\" selected")
            return
        }
        val palette = listOf(0xFF0F766EL, 0xFF7C3AEDL, 0xFFB45309L, 0xFF0369A1L, 0xFFBE123CL, 0xFF047857L)
        val newCat = CategoryEntity(
            id = "cat_${System.currentTimeMillis()}",
            name = clean,
            colorHex = palette[categories.value.size % palette.size]
        )
        viewModelScope.launch {
            repo.saveCategory(newCat)
            if (selectInPos) _selectedCategoryId.value = newCat.id
            if (selectInEditor) {
                _productEditor.update { st ->
                    val next = st.copy(categoryId = newCat.id)
                    if (next.categoryId != "cat_abayas") next.copy(sketchBitmap = null, sketchPath = "") else next
                }
            }
            emitToast("Category \"$clean\" added!")
        }
    }

    fun deleteCategory(id: String) {
        if (id == "cat_abayas" || id == "cat_readymade" || id == "cat_clothing" || id == "cat_accessories") {
            emitToast("Default categories cannot be deleted")
            return
        }
        viewModelScope.launch {
            repo.deleteCategory(id)
            if (_selectedCategoryId.value == id) _selectedCategoryId.value = "all"
            emitToast("Category removed")
        }
    }

    fun addTailor(rawName: String, rateInput: String) {
        val clean = rawName.trim()
        val rate = rateInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 45.0
        if (clean.isEmpty()) {
            emitToast("Enter tailor name")
            return
        }
        viewModelScope.launch {
            repo.saveTailor(TailorEntity(id = "t_${System.currentTimeMillis()}", name = clean, rate = rate))
            emitToast("Tailor $clean added!")
        }
    }

    fun deleteTailor(id: String) {
        viewModelScope.launch {
            repo.deleteTailor(id)
            emitToast("Tailor removed")
        }
    }

    private fun allowedWorkspacesForRole(role: String?): List<AtelierWorkspace> = when (role) {
        "admin" -> listOf(
            AtelierWorkspace.POS,
            AtelierWorkspace.BESPOKE,
            AtelierWorkspace.ORDERS,
            AtelierWorkspace.KOT,
            AtelierWorkspace.DASHBOARD,
            AtelierWorkspace.SETTINGS
        )
        "cutting_master", "tailor" -> listOf(AtelierWorkspace.KOT)
        else -> listOf(
            AtelierWorkspace.POS,
            AtelierWorkspace.BESPOKE,
            AtelierWorkspace.ORDERS,
            AtelierWorkspace.KOT
        )
    }

    private fun primaryNavTabsForRole(role: String?): List<AtelierWorkspace> = when (role) {
        "admin" -> listOf(
            AtelierWorkspace.POS,
            AtelierWorkspace.BESPOKE,
            AtelierWorkspace.ORDERS,
            AtelierWorkspace.KOT,
            AtelierWorkspace.DASHBOARD
        )
        "cutting_master", "tailor" -> listOf(AtelierWorkspace.KOT)
        else -> listOf(
            AtelierWorkspace.POS,
            AtelierWorkspace.BESPOKE,
            AtelierWorkspace.ORDERS,
            AtelierWorkspace.KOT
        )
    }

    fun navigateTo(workspace: AtelierWorkspace) {
        val allowed = allowedWorkspacesForRole(activeStaff.value?.role)
        val target = if (workspace in allowed) {
            workspace
        } else {
            emitToast("Access restricted for ${activeStaff.value?.roleLabel ?: "Staff"}")
            allowed.first()
        }
        _currentWorkspace.value = target
        if (target == AtelierWorkspace.KOT || target == AtelierWorkspace.ORDERS) {
            viewModelScope.launch { syncCloudOrdersInternal(isManual = false) }
        }
    }

    // ==================== PIN AUTH ====================
    fun openSwitchStaffOverlay() {
        _pinBuffer.value = ""
        _pinError.value = null
        _pinSelectedStaffId.value = activeStaff.value?.id ?: "st1"
        if (_cashSessions.value.none { it.status == "OPEN" } && _pinOpeningCashInput.value.isBlank()) {
            _pinOpeningCashInput.value = defaultOpeningCashSuggestion()
        }
        _isPinOverlayVisible.value = true
    }

    fun selectPinStaff(staffId: String) {
        _pinSelectedStaffId.value = staffId
        _pinBuffer.value = ""
        _pinError.value = null
    }

    fun setKeepUnlocked(keep: Boolean) {
        _keepUnlockedSession.value = keep
    }

    fun onPinDigit(digit: Char) {
        if (_pinBuffer.value.length >= 4 || !digit.isDigit()) return
        val next = _pinBuffer.value + digit
        _pinBuffer.value = next
        _pinError.value = null
        if (next.length == 4) {
            submitPin()
        }
    }

    fun onPinBackspace() {
        if (_pinBuffer.value.isNotEmpty()) {
            _pinBuffer.value = _pinBuffer.value.dropLast(1)
            _pinError.value = null
        }
    }

    fun onPinClear() {
        _pinBuffer.value = ""
        _pinError.value = null
    }

    fun submitPin() {
        val code = _pinBuffer.value
        if (code.length < 4) {
            _pinError.value = "Enter all 4 digits."
            return
        }
        val list = staffList.value
        val matched = list.firstOrNull { it.id == _pinSelectedStaffId.value && it.pin == code }
            ?: list.firstOrNull { it.pin == code }
        if (matched == null) {
            _pinError.value = "Incorrect PIN. Please try again."
            _pinBuffer.value = ""
            return
        }
        viewModelScope.launch {
            repo.setActiveStaff(matched.id)
            _pinSelectedStaffId.value = matched.id
            _pinBuffer.value = ""
            _pinError.value = null
            _isPinOverlayVisible.value = false
            _currentWorkspace.value = allowedWorkspacesForRole(matched.role).first()

            val canManageCash = matched.role != "cutting_master" && matched.role != "tailor"
            val openRaw = _pinOpeningCashInput.value.trim()
            val hasOpenShift = _cashSessions.value.any { it.status == "OPEN" }
            val openedAmt = if (canManageCash && !hasOpenShift && openRaw.isNotEmpty()) {
                val parsed = openRaw.toDoubleOrNull()?.coerceAtLeast(0.0)
                if (parsed != null) {
                    val (entry, updated) = CashDrawerStore.openSession(
                        context = getApplication(),
                        openingCash = parsed,
                        staffName = matched.name
                    )
                    _cashSessions.value = updated
                    launch { repo.pushCashSession(shopSettings.value.webhookUrl, entry) }
                    parsed
                } else null
            } else null

            val (accessRec, updatedAccessLogs) = AppAccessLogStore.recordOpen(
                context = getApplication(),
                staffName = matched.name,
                roleLabel = matched.roleLabel
            )
            _appAccessLogs.value = updatedAccessLogs
            if (openedAmt != null) {
                emitToast("Welcome, ${matched.name}! Opening Balance: ${AtelierPrintManager.formatMoney(openedAmt)}")
            } else {
                emitToast("Welcome, ${matched.name}!")
            }
            launch { repo.pushAppOpened(shopSettings.value.webhookUrl, accessRec) }
            syncCloudOrdersInternal(isManual = false)
        }
    }

    // ==================== POS REGISTER ====================
    fun updatePosSearch(q: String) {
        _posSearchQuery.value = q
    }

    fun selectCategory(id: String) {
        _selectedCategoryId.value = if (id == "cat_abayas") "all" else id
    }

    fun addToCart(product: ProductEntity) {
        if (product.categoryId == "cat_abayas") {
            emitToast("Bespoke Abaya models are for Custom Orders only — POS sells Ready-Made only")
            return
        }
        val inclPrice = kotlin.math.round(product.sellPrice * 1.05 * 100.0) / 100.0
        _cartItems.update { list ->
            val idx = list.indexOfFirst { it.productId == product.id }
            if (idx >= 0) {
                list.toMutableList().apply {
                    val existing = this[idx]
                    this[idx] = existing.copy(qty = existing.qty + 1)
                }
            } else {
                list + RetailCartItem(
                    productId = product.id,
                    modelNumber = product.modelNumber,
                    name = product.name,
                    price = inclPrice,
                    qty = 1
                )
            }
        }
    }

    fun closeScannedQrBill() {
        _scannedQrBill.value = null
    }

    fun lookupAndOpenBill(rawCode: String): Boolean {
        val clean = rawCode.trim()
        if (clean.isEmpty()) return false
        val scanned = QrCodeGenerator.parseBillScan(clean)
        val candidateRefs = buildList {
            scanned?.billNo?.takeIf { it.isNotBlank() }?.let { add(it.trim().removePrefix("#")) }
            add(clean.removePrefix("#").trim())
        }.distinctBy { it.uppercase() }

        val staff = activeStaff.value
        val tailorMode = staff?.role == "tailor"
        val myName = staff?.name.orEmpty()

        for (ref in candidateRefs) {
            if (!tailorMode) {
                val matchedSale = retailSales.value.firstOrNull {
                    it.receiptNo.removePrefix("#").equals(ref, ignoreCase = true)
                }
                if (matchedSale != null) {
                    openPosSaleReceipt(matchedSale)
                    SoundAlertHelper.playScanBeep()
                    emitToast("Opened POS Bill ${matchedSale.receiptNo}")
                    return true
                }
            }
            val matchedOrder = orders.value.firstOrNull { o ->
                o.invoiceNo.removePrefix("#").equals(ref, ignoreCase = true) &&
                    (!tailorMode || parseOrderAbayas(o).any { BackgroundAlertEngine.matchesTailorName(it.assignedTailor, myName) })
            }
            if (matchedOrder != null) {
                openDocPrintModal(
                    matchedOrder,
                    if (tailorMode || staff?.role == "cutting_master") DocPrintTab.KOT else DocPrintTab.CUSTOMER
                )
                SoundAlertHelper.playScanBeep()
                emitToast("Opened ${if (tailorMode) "Ticket" else "Order"} #${matchedOrder.invoiceNo}")
                return true
            }
        }

        if (!tailorMode && scanned != null && scanned.isFromQrPayload) {
            _scannedQrBill.value = scanned
            SoundAlertHelper.playScanBeep()
            emitToast("Opened Digital Bill ${scanned.billNo}")
            return true
        }
        return false
    }

    fun scanBarcodeToCart(rawCode: String): ProductEntity? {
        val clean = rawCode.trim()
        if (clean.isEmpty()) return null
        val sanitizedQuery = clean.uppercase().filter { it.isLetterOrDigit() || it == '-' || it == '.' }
        val activeProducts = products.value.filter { it.active }
        val matchedReadyMade = activeProducts.firstOrNull { p ->
            if (p.categoryId == "cat_abayas") return@firstOrNull false
            val bc = p.barcode.trim()
            val mod = p.modelNumber.trim()
            bc.equals(clean, ignoreCase = true) ||
                mod.equals(clean, ignoreCase = true) ||
                (bc.isNotEmpty() && sanitizedQuery.isNotEmpty() &&
                    bc.uppercase().filter { it.isLetterOrDigit() || it == '-' || it == '.' } == sanitizedQuery)
        }
        if (matchedReadyMade != null) {
            addToCart(matchedReadyMade)
            SoundAlertHelper.playScanBeep()
            emitToast("Scanned: ${matchedReadyMade.modelNumber} • ${matchedReadyMade.name}")
            return matchedReadyMade
        }
        val matchedBespoke = activeProducts.firstOrNull { p ->
            if (p.categoryId != "cat_abayas") return@firstOrNull false
            val bc = p.barcode.trim()
            val mod = p.modelNumber.trim()
            bc.equals(clean, ignoreCase = true) ||
                mod.equals(clean, ignoreCase = true) ||
                (bc.isNotEmpty() && sanitizedQuery.isNotEmpty() &&
                    bc.uppercase().filter { it.isLetterOrDigit() || it == '-' || it == '.' } == sanitizedQuery)
        }
        if (matchedBespoke != null) {
            emitToast("Model ${matchedBespoke.modelNumber} is a Bespoke tailoring model (POS sells Ready-Made only)")
        }
        return null
    }

    fun changeCartQty(productId: String, delta: Int) {
        _cartItems.update { list ->
            list.mapNotNull { item ->
                if (item.productId != productId) item
                else {
                    val newQty = item.qty + delta
                    if (newQty <= 0) null else item.copy(qty = newQty)
                }
            }
        }
    }

    fun clearCart() {
        _cartItems.value = emptyList()
        _cartDiscountInput.value = ""
        _cartCustomerMode.value = "walkin"
        _cartCustomerName.value = ""
        _cartCustomerPhone.value = ""
        _cartSplitCashInput.value = ""
        _cartSplitCardInput.value = ""
        _cartSplitTransferInput.value = ""
        _cartCashTenderedInput.value = ""
    }

    fun setCartPayMode(mode: String) {
        _cartPayMode.value = mode
        if (mode == PosPaymentUtils.MODE_SPLIT) {
            val rawGross = kotlin.math.round(_cartItems.value.sumOf { it.price * it.qty } * 100.0) / 100.0
            val discVal = _cartDiscountInput.value.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
            val discAmt = DiscountUtils.computeDiscount(rawGross, _cartDiscountType.value, discVal)
            val gross = kotlin.math.round((rawGross - discAmt).coerceAtLeast(0.0) * 100.0) / 100.0
            val existingSum = (_cartSplitCashInput.value.toDoubleOrNull() ?: 0.0) +
                (_cartSplitCardInput.value.toDoubleOrNull() ?: 0.0) +
                (_cartSplitTransferInput.value.toDoubleOrNull() ?: 0.0)
            if (existingSum <= 0.0 && gross > 0.0) {
                val half = kotlin.math.round((gross / 2.0) * 100.0) / 100.0
                val rem = kotlin.math.round((gross - half) * 100.0) / 100.0
                _cartSplitCashInput.value = String.format(Locale.US, "%.2f", half)
                _cartSplitCardInput.value = String.format(Locale.US, "%.2f", rem)
                _cartSplitTransferInput.value = ""
            }
        }
    }

    fun setCartDiscount(type: String? = null, input: String? = null) {
        if (type != null) _cartDiscountType.value = type
        if (input != null) _cartDiscountInput.value = input
    }

    fun setCartCustomer(mode: String? = null, name: String? = null, phone: String? = null) {
        if (mode != null) _cartCustomerMode.value = mode
        if (name != null) _cartCustomerName.value = name
        if (phone != null) _cartCustomerPhone.value = phone
    }

    fun setCartSplit(cash: String? = null, card: String? = null, transfer: String? = null) {
        if (cash != null) _cartSplitCashInput.value = cash
        if (card != null) _cartSplitCardInput.value = card
        if (transfer != null) _cartSplitTransferInput.value = transfer
    }

    fun setCartCashTendered(input: String) {
        _cartCashTenderedInput.value = input
    }

    fun checkoutRetailCart() {
        val items = _cartItems.value
        if (items.isEmpty()) {
            emitToast("Add an item to cart first")
            return
        }
        val rawGross = kotlin.math.round(items.sumOf { it.price * it.qty } * 100.0) / 100.0
        val discVal = _cartDiscountInput.value.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        val discType = if (discVal > 0.0) _cartDiscountType.value else ""
        val discAmt = DiscountUtils.computeDiscount(rawGross, discType, discVal)
        val gross = kotlin.math.round((rawGross - discAmt).coerceAtLeast(0.0) * 100.0) / 100.0
        val subtotal = kotlin.math.round((gross / 1.05) * 100.0) / 100.0
        val vat = kotlin.math.round((gross - subtotal) * 100.0) / 100.0

        val mode = _cartPayMode.value
        var cashAmt = 0.0
        var cardAmt = 0.0
        var transferAmt = 0.0
        if (mode.equals(PosPaymentUtils.MODE_SPLIT, ignoreCase = true)) {
            cashAmt = kotlin.math.round((_cartSplitCashInput.value.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0) * 100.0) / 100.0
            cardAmt = kotlin.math.round((_cartSplitCardInput.value.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0) * 100.0) / 100.0
            transferAmt = kotlin.math.round((_cartSplitTransferInput.value.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0) * 100.0) / 100.0
            val splitSum = kotlin.math.round((cashAmt + cardAmt + transferAmt) * 100.0) / 100.0
            if (kotlin.math.abs(splitSum - gross) > 0.05) {
                val diff = gross - splitSum
                emitToast(
                    if (diff > 0) "Split payment short by ${AtelierPrintManager.formatMoney(diff)}"
                    else "Split payment exceeds bill by ${AtelierPrintManager.formatMoney(-diff)}"
                )
                return
            }
        } else if (mode.equals(PosPaymentUtils.MODE_CARD, ignoreCase = true)) {
            cardAmt = gross
        } else if (mode.equals(PosPaymentUtils.MODE_TRANSFER, ignoreCase = true)) {
            transferAmt = gross
        } else {
            cashAmt = gross
        }

        val tenderedRaw = _cartCashTenderedInput.value.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        val cashTendered = if (cashAmt > 0.0 && tenderedRaw > 0.0) {
            kotlin.math.round(tenderedRaw * 100.0) / 100.0
        } else {
            0.0
        }
        if (cashTendered > 0.0 && cashTendered + 0.009 < cashAmt) {
            emitToast("Cash received is less than ${AtelierPrintManager.formatMoney(cashAmt)}")
            return
        }
        val changeDue = if (cashTendered > cashAmt) {
            kotlin.math.round((cashTendered - cashAmt) * 100.0) / 100.0
        } else {
            0.0
        }

        val isNamed = _cartCustomerMode.value == "named"
        val custName = if (isNamed) _cartCustomerName.value.trim() else ""
        val custPhone = if (isNamed) _cartCustomerPhone.value.trim() else ""

        val sale = RetailSaleEntity(
            receiptNo = "POS-${Random.nextInt(1000, 9999)}",
            dateIso = AtelierPrintManager.currentIsoTimestamp(),
            createdAtMillis = System.currentTimeMillis(),
            staff = activeStaff.value?.name ?: "Staff",
            paymentMode = mode,
            itemsJson = repo.serializeCartItems(items),
            subtotal = subtotal,
            vat = vat,
            grossTotal = gross,
            discountType = if (discAmt > 0.0) discType else "",
            discountValue = if (discAmt > 0.0) discVal else 0.0,
            discountAmount = discAmt,
            customerName = custName,
            customerPhone = custPhone,
            cashAmount = cashAmt,
            cardAmount = cardAmt,
            transferAmount = transferAmt,
            cashTendered = cashTendered,
            changeDue = changeDue
        )
        clearCart()
        _receiptModalSale.value = sale to items
        emitToast("Sale ${sale.receiptNo} saved!")
        val webhook = shopSettings.value.webhookUrl
        viewModelScope.launch {
            val updatedProducts = repo.saveRetailSaleLocal(sale, items)
            if (webhook.isNotBlank()) {
                val cloudRes = repo.pushRetailSaleToCloud(sale, items, updatedProducts, webhook)
                if (cloudRes.isFailure) {
                    emitToast("Sale ${sale.receiptNo} saved locally (cloud backup queued)")
                }
            }
        }
    }

    fun closePosReceiptModal() {
        _receiptModalSale.value = null
    }

    fun openPosSaleReceipt(sale: RetailSaleEntity) {
        _receiptModalSale.value = sale to parseSaleItems(sale)
    }

    fun verifyManagerPin(pin: String): StaffEntity? {
        val clean = pin.trim()
        if (clean.isEmpty()) return null
        return staffList.value.firstOrNull {
            it.role.equals("admin", ignoreCase = true) && it.pin.trim() == clean
        }
    }

    fun refundRetailSale(
        sale: RetailSaleEntity,
        reason: String,
        approvedBy: String? = null
    ) {
        val isAdmin = activeStaff.value?.role == "admin"
        val approver = when {
            !approvedBy.isNullOrBlank() -> approvedBy.trim()
            isAdmin -> activeStaff.value?.name ?: "Owner"
            else -> null
        }
        if (approver == null) {
            emitToast("Manager / Owner PIN approval required for refunds")
            return
        }
        val finalReason = buildString {
            append(reason.trim().ifBlank { "Customer Refund" })
            append(" • Approved by ")
            append(approver)
        }
        viewModelScope.launch {
            val updated = repo.refundRetailSale(
                sale = sale,
                reason = finalReason,
                refundedDateIso = AtelierPrintManager.currentIsoTimestamp(),
                webhookUrl = shopSettings.value.webhookUrl
            )
            if (_receiptModalSale.value?.first?.receiptNo == sale.receiptNo) {
                _receiptModalSale.value = updated to parseSaleItems(updated)
            }
            emitToast("Bill ${sale.receiptNo} refunded (Approved by $approver)!")
        }
    }

    fun exchangeRetailSale(
        sale: RetailSaleEntity,
        returnedItem: RetailCartItem,
        replacementProduct: ProductEntity,
        paymentMode: String,
        reason: String,
        approvedBy: String? = null
    ) {
        val isAdmin = activeStaff.value?.role == "admin"
        val approver = when {
            !approvedBy.isNullOrBlank() -> approvedBy.trim()
            isAdmin -> activeStaff.value?.name ?: "Owner"
            else -> null
        }
        if (approver == null) {
            emitToast("Manager / Owner PIN approval required for exchanges")
            return
        }
        val qty = returnedItem.qty.coerceAtLeast(1)
        val newGross = kotlin.math.round((replacementProduct.sellPrice * qty) * 100.0) / 100.0
        val newNet = kotlin.math.round((newGross / 1.05) * 100.0) / 100.0
        val newVat = kotlin.math.round((newGross - newNet) * 100.0) / 100.0
        val refundReasonText = buildString {
            append("EXCHANGE → ${replacementProduct.modelNumber}")
            if (reason.isNotBlank()) append(" (${reason.trim()})")
            append(" • Approved by ")
            append(approver)
        }
        val newItems = listOf(
            RetailCartItem(
                productId = replacementProduct.id,
                modelNumber = replacementProduct.modelNumber,
                name = replacementProduct.name,
                price = replacementProduct.sellPrice,
                qty = qty
            )
        )
        val newReceiptNo = "POS-${Random.nextInt(1000, 9999)}"
        val newSale = RetailSaleEntity(
            receiptNo = newReceiptNo,
            dateIso = AtelierPrintManager.currentIsoTimestamp(),
            createdAtMillis = System.currentTimeMillis(),
            staff = activeStaff.value?.name ?: "Staff",
            paymentMode = "Exchange / $paymentMode",
            subtotal = newNet,
            vat = newVat,
            grossTotal = newGross,
            itemsJson = repo.serializeCartItems(newItems)
        )
        viewModelScope.launch {
            repo.refundRetailSale(
                sale = sale,
                reason = refundReasonText,
                refundedDateIso = AtelierPrintManager.currentIsoTimestamp(),
                webhookUrl = shopSettings.value.webhookUrl
            )
            repo.recordRetailSale(newSale, newItems, shopSettings.value.webhookUrl)
            _receiptModalSale.value = newSale to newItems
            emitToast("Exchange done! New bill $newReceiptNo (Approved by $approver)")
        }
    }

    fun deleteRetailSale(sale: RetailSaleEntity) {
        if (activeStaff.value?.role != "admin") {
            emitToast("Only Owner / Admin can delete bills")
            return
        }
        viewModelScope.launch {
            repo.deleteRetailSale(sale, shopSettings.value.webhookUrl)
            if (_receiptModalSale.value?.first?.receiptNo == sale.receiptNo) {
                _receiptModalSale.value = null
            }
            emitToast("Bill ${sale.receiptNo} deleted!")
        }
    }

    // ==================== BESPOKE ORDER WORKSPACE ====================
    fun parseOrderAbayas(order: OrderEntity): List<BespokeAbayaItem> = repo.parseAbayas(order.abayasJson)
    fun parseSaleItems(sale: RetailSaleEntity): List<RetailCartItem> = repo.parseCartItems(sale.itemsJson)

    fun resetBespokeDraft(overrideNextNumber: Int? = null) {
        _showMeasurementErrors.value = false
        val tailorList = tailors.value
        val ptr = shopSettings.value.tailorPointer
        val firstTailor = if (tailorList.isNotEmpty()) {
            tailorList[ptr % tailorList.size]
        } else {
            TailorEntity("t1", "Master Raheem (معلم رحيم)", 45.0)
        }
        val nextInv = DueDateUtils.formatFfInvoiceNo(
            computeNextOrderNumber(
                overrideNextNumber ?: shopSettings.value.nextOrderNumber,
                orders.value
            )
        )
        _bespokeDraft.value = BespokeDraftState(
            invoiceNo = nextInv,
            staffName = activeStaff.value?.name ?: "Mubarak",
            deliveryDate = AtelierPrintManager.defaultDueDateIso(10),
            abayas = listOf(
                AbayaCardDraft(
                    item = BespokeAbayaItem(
                        modelNumber = "KFF-101",
                        barcode = "890100101",
                        assignedTailor = firstTailor.name,
                        tailorPieceRate = firstTailor.rate
                    )
                )
            )
        )
    }

    fun updateBespokeMeta(
        customerName: String? = null,
        mobile: String? = null,
        staffName: String? = null,
        deliveryDate: String? = null,
        advancePaidInput: String? = null,
        advancePaymentMode: String? = null
    ) {
        _bespokeDraft.update { d ->
            d.copy(
                customerName = customerName ?: d.customerName,
                mobile = mobile ?: d.mobile,
                staffName = staffName ?: d.staffName,
                deliveryDate = deliveryDate ?: d.deliveryDate,
                advancePaidInput = advancePaidInput ?: d.advancePaidInput,
                advancePaymentMode = advancePaymentMode ?: d.advancePaymentMode
            )
        }
    }

    fun updateBespokeDiscount(type: String? = null, input: String? = null) {
        _bespokeDraft.update { d ->
            d.copy(
                discountType = type ?: d.discountType,
                discountInput = input ?: d.discountInput
            )
        }
    }

    private fun normalizePhoneKey(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        if (digits.isEmpty()) return ""
        val trimmed = when {
            digits.startsWith("00971") -> digits.drop(5)
            digits.startsWith("971") && digits.length >= 11 -> digits.drop(3)
            digits.startsWith("0") && digits.length >= 10 -> digits.drop(1)
            else -> digits
        }
        return if (trimmed.length >= 9) trimmed.takeLast(9) else trimmed
    }

    private fun computeVipTier(orderCount: Int, totalSpend: Double): CustomerVipTier {
        return when {
            totalSpend >= 3000.0 || orderCount >= 5 -> CustomerVipTier.GOLD_VIP
            totalSpend >= 1500.0 || orderCount >= 2 -> CustomerVipTier.VIP
            else -> CustomerVipTier.REGULAR
        }
    }

    private fun buildCustomerSummaries(
        orderList: List<OrderEntity>,
        salesList: List<RetailSaleEntity> = emptyList()
    ): List<CustomerSummary> {
        val groupedOrders = linkedMapOf<String, MutableList<OrderEntity>>()
        val groupedPosSales = linkedMapOf<String, MutableList<RetailSaleEntity>>()
        orderList.forEach { o ->
            val phoneKey = normalizePhoneKey(o.mobile)
            val key = if (phoneKey.isNotEmpty()) "p:$phoneKey" else "n:${o.customerName.trim().lowercase()}"
            groupedOrders.getOrPut(key) { mutableListOf() }.add(o)
        }
        salesList.forEach { s ->
            val cName = s.customerName.trim()
            val cPhone = s.customerPhone.trim()
            if (cName.isEmpty() && cPhone.isEmpty()) return@forEach
            val phoneKey = normalizePhoneKey(cPhone)
            val key = if (phoneKey.isNotEmpty()) "p:$phoneKey" else "n:${cName.lowercase()}"
            groupedPosSales.getOrPut(key) { mutableListOf() }.add(s)
        }
        val allKeys = (groupedOrders.keys + groupedPosSales.keys).distinct()
        return allKeys.mapNotNull { key ->
            val list = groupedOrders[key].orEmpty()
            val posList = groupedPosSales[key].orEmpty().sortedByDescending { it.createdAtMillis }
            val activePos = posList.filter { !it.status.equals("Refunded", ignoreCase = true) }
            val posSpend = activePos.sumOf { it.grossTotal }
            if (list.isEmpty()) {
                val latestPos = posList.firstOrNull() ?: return@mapNotNull null
                val posOrderCount = activePos.size
                val totalSpend = posSpend
                CustomerSummary(
                    key = key,
                    name = latestPos.customerName.ifBlank { latestPos.customerPhone },
                    mobile = latestPos.customerPhone,
                    normalizedDigits = latestPos.customerPhone.filter { it.isDigit() },
                    orderCount = posOrderCount,
                    totalSpend = totalSpend,
                    totalPaid = totalSpend,
                    totalBalanceDue = 0.0,
                    readyCount = 0,
                    inProgressCount = 0,
                    deliveredCount = posOrderCount,
                    lastInvoiceNo = latestPos.receiptNo,
                    lastOrderDateIso = latestPos.dateIso,
                    lastMeasurements = UaeMeasurements(),
                    lastSheilaLength = "2.5m",
                    lastSheilaWidth = "24\"",
                    vipTier = computeVipTier(posOrderCount, totalSpend),
                    orders = emptyList(),
                    cancelledCount = 0,
                    refundedCount = posList.count { it.status.equals("Refunded", ignoreCase = true) },
                    posSales = posList
                )
            } else {
                val sorted = list.sortedWith(DueDateUtils.orderNewestFirstComparator)
                val activeOrders = sorted.filter { !OrderStatus.isClosedOut(it.status) }
                val cancelledOrdersCount = sorted.count { OrderStatus.isCancelled(it.status) }
                val refundedOrdersCount = sorted.count { OrderStatus.isClosedOut(it.status) && !OrderStatus.isCancelled(it.status) } +
                    posList.count { it.status.equals("Refunded", ignoreCase = true) }
                val latest = activeOrders.firstOrNull() ?: sorted.first()
                val latestAbaya = parseOrderAbayas(latest).firstOrNull()
                val orderCount = activeOrders.size + activePos.size
                val totalSpend = activeOrders.sumOf { it.grossTotal } + posSpend
                val totalPaid = activeOrders.sumOf { it.advancePaid } + posSpend
                val totalBalance = activeOrders.sumOf { it.balanceDue }
                CustomerSummary(
                    key = key,
                    name = latest.customerName,
                    mobile = latest.mobile,
                    normalizedDigits = latest.mobile.filter { it.isDigit() },
                    orderCount = orderCount,
                    totalSpend = totalSpend,
                    totalPaid = totalPaid,
                    totalBalanceDue = totalBalance,
                    readyCount = activeOrders.count {
                        it.status.equals(OrderStatus.READY_FOR_DISPATCH, ignoreCase = true) ||
                            it.status.equals("Ready Pickup", ignoreCase = true)
                    },
                    inProgressCount = activeOrders.count { it.status == OrderStatus.IN_CUTTING || it.status == OrderStatus.IN_STITCHING },
                    deliveredCount = activeOrders.count { it.status == OrderStatus.DELIVERED } + activePos.size,
                    lastInvoiceNo = latest.invoiceNo,
                    lastOrderDateIso = latest.dateIso,
                    lastMeasurements = latestAbaya?.m ?: UaeMeasurements(),
                    lastSheilaLength = latestAbaya?.sheilaLength ?: "2.5m",
                    lastSheilaWidth = latestAbaya?.sheilaWidth ?: "24\"",
                    vipTier = computeVipTier(orderCount, totalSpend),
                    orders = sorted,
                    cancelledCount = cancelledOrdersCount,
                    refundedCount = refundedOrdersCount,
                    posSales = posList
                )
            }
        }.sortedByDescending { it.totalSpend }
    }

    fun isLoyalCustomer(name: String, phone: String): Boolean {
        val cp = normalizePhoneKey(phone)
        val cn = name.trim().lowercase()
        if (cp.isEmpty() && cn.isEmpty()) return false
        val matched = customerSummaries.value.firstOrNull { c ->
            val cPhone = normalizePhoneKey(c.mobile)
            (cp.isNotEmpty() && cPhone.isNotEmpty() && (cPhone == cp || cPhone.contains(cp) || cp.contains(cPhone))) ||
                (cn.isNotEmpty() && c.name.trim().lowercase() == cn)
        } ?: return false
        return matched.vipTier != CustomerVipTier.REGULAR
    }

    fun searchPastCustomers(query: String): List<CustomerProfile> {
        val q = query.trim().lowercase()
        val qDigits = q.filter { it.isDigit() }
        if (q.length < 2) return emptyList()
        return customerSummaries.value
            .filter { c ->
                c.name.lowercase().contains(q) ||
                    c.mobile.lowercase().contains(q) ||
                    (qDigits.length >= 2 && c.normalizedDigits.contains(qDigits)) ||
                    c.orders.any { it.invoiceNo.lowercase().contains(q) }
            }
            .take(8)
            .map { c ->
                CustomerProfile(
                    name = c.name,
                    mobile = c.mobile,
                    orderCount = c.orderCount,
                    totalSpend = c.totalSpend,
                    lastInvoiceNo = c.lastInvoiceNo,
                    lastMeasurements = c.lastMeasurements,
                    lastSheilaLength = c.lastSheilaLength,
                    lastSheilaWidth = c.lastSheilaWidth
                )
            }
    }

    fun findCustomerSummaryFor(name: String, mobile: String): CustomerSummary? {
        val cp = normalizePhoneKey(mobile)
        val cn = name.trim().lowercase()
        if (cp.isEmpty() && cn.isEmpty()) return null
        return customerSummaries.value.firstOrNull { c ->
            val cPhone = normalizePhoneKey(c.mobile)
            (cp.isNotEmpty() && cPhone.isNotEmpty() && (cPhone == cp || cPhone.contains(cp) || cp.contains(cPhone))) ||
                (cn.isNotEmpty() && c.name.trim().lowercase() == cn)
        }
    }

    fun applyPastCustomer(profile: CustomerProfile) {
        _bespokeDraft.update { d ->
            val updatedAbayas = d.abayas.mapIndexed { idx, card ->
                if (idx == 0) {
                    card.copy(
                        item = card.item.copy(
                            m = profile.lastMeasurements,
                            sheilaLength = profile.lastSheilaLength,
                            sheilaWidth = profile.lastSheilaWidth
                        )
                    )
                } else card
            }
            d.copy(
                customerName = profile.name,
                mobile = profile.mobile,
                abayas = updatedAbayas
            )
        }
        emitToast("Loaded ${profile.name} + latest sizes (${profile.orderCount} past order(s) available to view)")
    }

    fun startNewOrderForCustomer(customer: CustomerSummary) {
        resetBespokeDraft()
        _bespokeDraft.update { d ->
            d.copy(
                customerName = customer.name,
                mobile = customer.mobile
            )
        }
        _currentWorkspace.value = AtelierWorkspace.BESPOKE
        emitToast("New order started for ${customer.name} — tap History if you want to copy a past size/model")
    }

    fun applyPastPieceToCurrentDraft(piece: BespokeAbayaItem, copyModelAndDrawing: Boolean) {
        _bespokeDraft.update { d ->
            val updated = d.abayas.mapIndexed { idx, card ->
                if (idx == 0) {
                    val base = card.item.copy(
                        m = piece.m,
                        sheilaLength = piece.sheilaLength,
                        sheilaWidth = piece.sheilaWidth,
                        sheilaCustom = piece.sheilaCustom
                    )
                    val nextItem = if (copyModelAndDrawing) {
                        base.copy(
                            modelNumber = piece.modelNumber,
                            barcode = piece.barcode,
                            selectedModelLabel = piece.selectedModelLabel.ifBlank { piece.modelNumber },
                            fabric = piece.fabric,
                            bottomFabric = piece.bottomFabric,
                            sheilaFabric = piece.sheilaFabric,
                            price = piece.price,
                            notes = piece.notes,
                            drawingNotes = piece.drawingNotes,
                            workTags = piece.workTags,
                            shawlSadaWork = piece.shawlSadaWork,
                            shawlWorkSide = piece.shawlWorkSide,
                            shawlSketchPath = piece.shawlSketchPath,
                            photoPath = piece.photoPath,
                            modelSketchPath = piece.modelSketchPath,
                            extraChartPath = piece.extraChartPath,
                            workPhotoPath = piece.workPhotoPath
                        )
                    } else {
                        base.copy(
                            shawlSadaWork = piece.shawlSadaWork,
                            shawlWorkSide = piece.shawlWorkSide
                        )
                    }
                    card.copy(
                        item = nextItem,
                        modelSketchStrokes = if (copyModelAndDrawing) card.modelSketchStrokes else emptyList(),
                        extraChartStrokes = if (copyModelAndDrawing) card.extraChartStrokes else emptyList(),
                        shawlChartStrokes = if (copyModelAndDrawing) card.shawlChartStrokes else emptyList()
                    )
                } else card
            }
            d.copy(abayas = updated)
        }
        emitToast(if (copyModelAndDrawing) "Loaded model ${piece.modelNumber} & measurements" else "Copied clean measurements only")
    }

    fun startOrderWithAbayaPiece(
        customer: CustomerSummary,
        piece: BespokeAbayaItem,
        copyModelAndDrawing: Boolean
    ) {
        resetBespokeDraft()
        _bespokeDraft.update { it.copy(customerName = customer.name, mobile = customer.mobile) }
        applyPastPieceToCurrentDraft(piece, copyModelAndDrawing)
        _currentWorkspace.value = AtelierWorkspace.BESPOKE
    }

    fun updateAbayaItem(idx: Int, transform: (BespokeAbayaItem) -> BespokeAbayaItem) {
        _bespokeDraft.update { d ->
            if (idx !in d.abayas.indices) return@update d
            val list = d.abayas.toMutableList()
            list[idx] = list[idx].copy(item = transform(list[idx].item))
            d.copy(abayas = list)
        }
    }

    fun applyModelToAbaya(idx: Int, product: ProductEntity) {
        if (product.categoryId != "cat_abayas") {
            emitToast("Accessories cannot be loaded as Bespoke Abaya models")
            return
        }
        updateAbayaItem(idx) { item ->
            val inclusiveRate = kotlin.math.round(product.sellPrice * 1.05 * 100.0) / 100.0
            item.copy(
                modelNumber = product.modelNumber,
                barcode = product.barcode.ifBlank { product.modelNumber },
                selectedModelLabel = "${product.modelNumber} — ${product.name}",
                fabric = if (product.fabric.isNotBlank()) "${product.name} (${product.fabric})" else product.name,
                price = inclusiveRate,
                photoPath = product.imagePath,
                modelSketchPath = product.sketchPath
            )
        }
        emitToast("Loaded model ${product.modelNumber}")
    }

    fun uploadAbayaRefPhoto(idx: Int, uri: Uri) {
        viewModelScope.launch {
            val bmp = SketchAndImageUtils.decodeUriCompressed(getApplication(), uri, 480) ?: return@launch
            val ts = System.currentTimeMillis()
            val path = SketchAndImageUtils.saveBitmap(
                getApplication(),
                bmp,
                "draft_ref_${ts}.jpg",
                asPng = false
            )
            val sketchBmp = SketchAndImageUtils.convertPhotoToTransparentPngSketch(bmp, 55)
            val sketchPath = SketchAndImageUtils.saveBitmap(
                getApplication(),
                sketchBmp,
                "draft_sketch_${ts}.png",
                asPng = true
            )
            updateAbayaItem(idx) { it.copy(photoPath = path, modelSketchPath = sketchPath) }
            emitToast("Photo & PNG sketch loaded!")
        }
    }

    fun uploadAbayaWorkPhoto(idx: Int, uri: Uri) {
        viewModelScope.launch {
            val bmp = SketchAndImageUtils.decodeUriCompressed(getApplication(), uri, 720) ?: return@launch
            val ts = System.currentTimeMillis()
            val path = SketchAndImageUtils.saveBitmap(
                getApplication(),
                bmp,
                "draft_work_${ts}.jpg",
                asPng = false
            )
            updateAbayaItem(idx) { it.copy(workPhotoPath = path) }
            emitToast("Work piece photo added!")
        }
    }

    fun clearAbayaWorkPhoto(idx: Int) {
        updateAbayaItem(idx) { it.copy(workPhotoPath = "") }
    }

    fun addAbayaAdditionalPhoto(idx: Int, uri: Uri) {
        viewModelScope.launch {
            val bmp = SketchAndImageUtils.decodeUriCompressed(getApplication(), uri, 720) ?: return@launch
            val ts = System.currentTimeMillis()
            val path = SketchAndImageUtils.saveBitmap(
                getApplication(),
                bmp,
                "draft_addon_${ts}_${Random.nextInt(100, 999)}.jpg",
                asPng = false
            )
            updateAbayaItem(idx) { cur ->
                if (cur.workPhotoPath.isBlank()) {
                    cur.copy(workPhotoPath = path)
                } else {
                    cur.copy(additionalPhotoPaths = cur.additionalPhotoPaths + path)
                }
            }
            emitToast("Add-on photo added!")
        }
    }

    fun removeAbayaAdditionalPhoto(idx: Int, photoIndex: Int) {
        updateAbayaItem(idx) { cur ->
            if (photoIndex !in cur.additionalPhotoPaths.indices) cur
            else cur.copy(additionalPhotoPaths = cur.additionalPhotoPaths.toMutableList().apply { removeAt(photoIndex) })
        }
    }

    fun addModelSketchStroke(idx: Int, stroke: CanvasStroke) {
        _bespokeDraft.update { d ->
            if (idx !in d.abayas.indices) return@update d
            val list = d.abayas.toMutableList()
            list[idx] = list[idx].copy(modelSketchStrokes = list[idx].modelSketchStrokes + stroke)
            d.copy(abayas = list)
        }
    }

    fun undoModelSketchStroke(idx: Int) {
        _bespokeDraft.update { d ->
            if (idx !in d.abayas.indices) return@update d
            val list = d.abayas.toMutableList()
            if (list[idx].modelSketchStrokes.isNotEmpty()) {
                list[idx] = list[idx].copy(modelSketchStrokes = list[idx].modelSketchStrokes.dropLast(1))
            }
            d.copy(abayas = list)
        }
    }

    fun clearModelSketchStrokes(idx: Int) {
        _bespokeDraft.update { d ->
            if (idx !in d.abayas.indices) return@update d
            val list = d.abayas.toMutableList()
            list[idx] = list[idx].copy(modelSketchStrokes = emptyList())
            d.copy(abayas = list)
        }
    }

    fun addExtraChartStroke(idx: Int, stroke: CanvasStroke) {
        _bespokeDraft.update { d ->
            if (idx !in d.abayas.indices) return@update d
            val list = d.abayas.toMutableList()
            list[idx] = list[idx].copy(extraChartStrokes = list[idx].extraChartStrokes + stroke)
            d.copy(abayas = list)
        }
    }

    fun undoExtraChartStroke(idx: Int) {
        _bespokeDraft.update { d ->
            if (idx !in d.abayas.indices) return@update d
            val list = d.abayas.toMutableList()
            if (list[idx].extraChartStrokes.isNotEmpty()) {
                list[idx] = list[idx].copy(extraChartStrokes = list[idx].extraChartStrokes.dropLast(1))
            }
            d.copy(abayas = list)
        }
    }

    fun clearExtraChartStrokes(idx: Int) {
        _bespokeDraft.update { d ->
            if (idx !in d.abayas.indices) return@update d
            val list = d.abayas.toMutableList()
            list[idx] = list[idx].copy(extraChartStrokes = emptyList())
            d.copy(abayas = list)
        }
    }

    fun addShawlChartStroke(idx: Int, stroke: CanvasStroke) {
        _bespokeDraft.update { d ->
            if (idx !in d.abayas.indices) return@update d
            val list = d.abayas.toMutableList()
            list[idx] = list[idx].copy(shawlChartStrokes = list[idx].shawlChartStrokes + stroke)
            d.copy(abayas = list)
        }
    }

    fun undoShawlChartStroke(idx: Int) {
        _bespokeDraft.update { d ->
            if (idx !in d.abayas.indices) return@update d
            val list = d.abayas.toMutableList()
            if (list[idx].shawlChartStrokes.isNotEmpty()) {
                list[idx] = list[idx].copy(shawlChartStrokes = list[idx].shawlChartStrokes.dropLast(1))
            }
            d.copy(abayas = list)
        }
    }

    fun clearShawlChartStrokes(idx: Int) {
        _bespokeDraft.update { d ->
            if (idx !in d.abayas.indices) return@update d
            val list = d.abayas.toMutableList()
            list[idx] = list[idx].copy(shawlChartStrokes = emptyList())
            d.copy(abayas = list)
        }
    }

    fun addAbayaCard(copyFromFirst: Boolean) {
        _bespokeDraft.update { d ->
            val idx = d.abayas.size
            val tailorList = tailors.value
            val rotTailor = if (tailorList.isNotEmpty()) {
                tailorList[(shopSettings.value.tailorPointer + idx) % tailorList.size]
            } else {
                TailorEntity("t1", "Master Raheem (معلم رحيم)", 45.0)
            }
            val src = if (copyFromFirst) d.abayas.firstOrNull()?.item else null
            val newItem = if (src != null) {
                src.copy(
                    assignedTailor = rotTailor.name,
                    tailorPieceRate = rotTailor.rate,
                    photoPath = "",
                    modelSketchPath = "",
                    extraChartPath = "",
                    shawlSketchPath = "",
                    workPhotoPath = "",
                    additionalPhotoPaths = emptyList()
                )
            } else {
                BespokeAbayaItem(
                    modelNumber = "KFF-10${idx + 1}",
                    barcode = "89010010${idx + 1}",
                    assignedTailor = rotTailor.name,
                    tailorPieceRate = rotTailor.rate
                )
            }
            d.copy(abayas = d.abayas + AbayaCardDraft(item = newItem))
        }
        emitToast(if (copyFromFirst) "Added Abaya with sizes copied from #1!" else "Added blank Abaya card")
    }

    fun removeAbayaCard(idx: Int) {
        _bespokeDraft.update { d ->
            if (d.abayas.size <= 1 || idx !in d.abayas.indices) return@update d
            d.copy(abayas = d.abayas.toMutableList().apply { removeAt(idx) })
        }
    }

    fun openCopySizesPopup(sourceIdx: Int = 0) {
        _copySizesSourceIdx.value = sourceIdx
    }

    fun closeCopySizesPopup() {
        _copySizesSourceIdx.value = null
    }

    fun applyCopySizes(sourceIdx: Int, targetIndices: List<Int>) {
        _bespokeDraft.update { d ->
            val src = d.abayas.getOrNull(sourceIdx)?.item ?: return@update d
            val list = d.abayas.mapIndexed { idx, card ->
                if (idx in targetIndices) {
                    card.copy(
                        item = card.item.copy(
                            m = src.m,
                            sheilaLength = src.sheilaLength,
                            sheilaWidth = src.sheilaWidth,
                            sheilaFabric = src.sheilaFabric,
                            sheilaCustom = src.sheilaCustom,
                            bottomFabric = src.bottomFabric,
                            shawlSadaWork = src.shawlSadaWork,
                            shawlWorkSide = src.shawlWorkSide,
                            workTags = src.workTags,
                            drawingNotes = src.drawingNotes,
                            notes = src.notes
                        )
                    )
                } else card
            }
            d.copy(abayas = list)
        }
        _copySizesSourceIdx.value = null
        emitToast("Copied sizes to ${targetIndices.size} Abaya(s)!")
    }

    fun submitBespokeOrder() {
        if (!_isSubmittingOrder.compareAndSet(false, true)) return
        val draft = _bespokeDraft.value
        val name = draft.customerName.trim()
        val mobile = draft.mobile.trim()
        if (name.isEmpty()) {
            _isSubmittingOrder.value = false
            emitToast("Please enter Customer Name")
            return
        }
        val mobileErr = CustomerPhoneValidator.submitError(mobile)
        if (mobileErr != null) {
            _isSubmittingOrder.value = false
            emitToast(mobileErr)
            return
        }
        val incompletePieces = draft.abayas.mapIndexedNotNull { idx, card ->
            val missing = card.item.m.missingCoreMeasurements()
            if (missing.isNotEmpty()) (idx + 1) to missing else null
        }
        if (incompletePieces.isNotEmpty()) {
            _showMeasurementErrors.value = true
            _isSubmittingOrder.value = false
            val (firstPieceNum, firstMissing) = incompletePieces.first()
            val moreSuffix = if (incompletePieces.size > 1) " (+${incompletePieces.size - 1} more piece(s))" else ""
            emitToast("Abaya #$firstPieceNum: Complete all 8 measurements (missing: ${firstMissing.joinToString(", ")})$moreSuffix")
            return
        }
        _showMeasurementErrors.value = false

        viewModelScope.launch {
            try {
                val context = getApplication<Application>()
                val finalizedItems = withContext(Dispatchers.Default) {
                    coroutineScope {
                        draft.abayas.mapIndexed { idx, card ->
                            async {
                                val sketchFile = if (card.modelSketchStrokes.isNotEmpty()) {
                                    runCatching {
                                        SketchAndImageUtils.renderCanvasToFile(
                                            context = context,
                                            baseImagePath = card.item.modelSketchPath,
                                            strokes = card.modelSketchStrokes,
                                            drawAbayaOutlineGuide = false,
                                            filename = "order_${draft.invoiceNo}_m_${idx}_${System.currentTimeMillis()}.png"
                                        )
                                    }.getOrElse { card.item.modelSketchPath }
                                } else card.item.modelSketchPath

                                val chartFile = if (card.extraChartStrokes.isNotEmpty()) {
                                    runCatching {
                                        SketchAndImageUtils.renderCanvasToFile(
                                            context = context,
                                            baseImagePath = null,
                                            strokes = card.extraChartStrokes,
                                            drawAbayaOutlineGuide = true,
                                            filename = "order_${draft.invoiceNo}_c_${idx}_${System.currentTimeMillis()}.png"
                                        )
                                    }.getOrElse { card.item.extraChartPath }
                                } else card.item.extraChartPath

                                val shawlFile = if (card.shawlChartStrokes.isNotEmpty()) {
                                    runCatching {
                                        SketchAndImageUtils.renderCanvasToFile(
                                            context = context,
                                            baseImagePath = null,
                                            strokes = card.shawlChartStrokes,
                                            drawAbayaOutlineGuide = false,
                                            guideType = SketchGuideType.SHAWL_PLAIN,
                                            filename = "order_${draft.invoiceNo}_sh_${idx}_${System.currentTimeMillis()}.png"
                                        )
                                    }.getOrElse { card.item.shawlSketchPath }
                                } else card.item.shawlSketchPath

                                card.item.copy(
                                    modelSketchPath = sketchFile,
                                    extraChartPath = chartFile,
                                    shawlSketchPath = shawlFile
                                )
                            }
                        }.awaitAll()
                    }
                }

                val rawGross = kotlin.math.round(finalizedItems.sumOf { it.price } * 100.0) / 100.0
                val discVal = draft.discountInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                val discType = if (discVal > 0.0) draft.discountType else ""
                val discAmt = DiscountUtils.computeDiscount(rawGross, discType, discVal)
                val gross = kotlin.math.round((rawGross - discAmt).coerceAtLeast(0.0) * 100.0) / 100.0
                val net = kotlin.math.round((gross / 1.05) * 100.0) / 100.0
                val vat = kotlin.math.round((gross - net) * 100.0) / 100.0
                val adv = draft.advancePaidInput.toDoubleOrNull() ?: 0.0
                val bal = kotlin.math.round((gross - adv).coerceAtLeast(0.0) * 100.0) / 100.0

                val requestedNum = DueDateUtils.extractBillSeqNumber(draft.invoiceNo).takeIf { it > 0 }
                    ?: shopSettings.value.nextOrderNumber
                val finalOrderNum = computeNextOrderNumber(requestedNum, orders.value)
                val finalInvoiceNo = DueDateUtils.formatFfInvoiceNo(finalOrderNum)

                val order = OrderEntity(
                    invoiceNo = finalInvoiceNo,
                    customerName = name,
                    mobile = mobile,
                    staff = draft.staffName.ifBlank { activeStaff.value?.name ?: "Staff" },
                    deliveryDate = draft.deliveryDate,
                    netTotal = net,
                    vat = vat,
                    grossTotal = gross,
                    advancePaid = adv,
                    balanceDue = bal,
                    status = OrderStatus.IN_CUTTING,
                    dateIso = AtelierPrintManager.currentIsoTimestamp(),
                    createdAtMillis = System.currentTimeMillis(),
                    abayasJson = repo.serializeAbayas(finalizedItems),
                    discountType = if (discAmt > 0.0) discType else "",
                    discountValue = if (discAmt > 0.0) discVal else 0.0,
                    discountAmount = discAmt
                )

                OrderAdvancePaymentStore.setMode(context, finalInvoiceNo, draft.advancePaymentMode)

                val tailorCount = tailors.value.size.coerceAtLeast(1)
                val nextPtr = (shopSettings.value.tailorPointer + finalizedItems.size) % tailorCount
                val nextOrderNumToSave = (finalOrderNum + 1).coerceAtLeast(1)
                val webhookUrl = shopSettings.value.webhookUrl

                // Save locally FIRST so the order confirms & opens the print modal instantly
                repo.saveBespokeOrderLocal(
                    order = order,
                    nextTailorPointer = nextPtr,
                    nextOrderNumber = nextOrderNumToSave
                )

                _ordersSearchQuery.value = ""
                _ordersStatusFilter.value = "all"
                BackgroundAlertEngine.markKotNotified(context, listOf(order.invoiceNo))
                SoundAlertHelper.playKotBell()
                _kotBanner.value = KotBannerState(order.invoiceNo, order.customerName, finalizedItems.size)
                resetBespokeDraft(overrideNextNumber = nextOrderNumToSave)
                _docPrintTab.value = DocPrintTab.ALL
                _docPrintOrder.value = order
                emitToast("Order #${order.invoiceNo} saved! Syncing to Cloud...")

                // Push to Google Sheets in background without blocking the UI
                viewModelScope.launch(Dispatchers.IO) {
                    val cloudRes = repo.pushBespokeOrderToCloud(
                        order = order,
                        abayas = finalizedItems,
                        webhookUrl = webhookUrl
                    )
                    if (cloudRes.isFailure) {
                        emitToast("Order #${order.invoiceNo} saved locally (will sync when online)")
                    }
                }
            } finally {
                _isSubmittingOrder.value = false
            }
        }
    }

    // ==================== ORDERS, KOT & PRINT CENTER ====================
    fun updateOrdersSearch(q: String) {
        _ordersSearchQuery.value = q
    }

    fun updateOrdersStatusFilter(status: String) {
        _ordersStatusFilter.value = status
    }

    fun dismissKotBanner() {
        _kotBanner.value = null
    }

    fun testKotBell() {
        SoundAlertHelper.playKotBell()
        val posted = KotNotificationHelper.showTestLockScreenNotification(getApplication())
        emitToast(
            if (posted) "Lock-screen notification & KOT bell tested!"
            else "Bell played (allow Notifications in Android Settings for lock screen)"
        )
    }

    fun advanceOrderStatus(order: OrderEntity, nextStatus: String) {
        if (nextStatus == OrderStatus.DELIVERED) {
            val r = activeStaff.value?.role
            if (r == "cutting_master" || r == "tailor") {
                emitToast("Ready for Front Desk / Owner settlement")
                return
            }
            openSettlementModal(order)
            return
        }
        viewModelScope.launch {
            repo.updateOrderStatus(order, nextStatus, shopSettings.value.webhookUrl)
            emitToast("#${order.invoiceNo} updated to $nextStatus")
        }
    }

    fun reassignOrderTailors(
        order: OrderEntity,
        updatedAbayas: List<BespokeAbayaItem>,
        notifyTailors: Boolean = true
    ) {
        viewModelScope.launch {
            val previousAbayas = repo.parseAbayas(order.abayasJson)
            val updatedOrder = repo.updateOrderAbayas(order, updatedAbayas, shopSettings.value.webhookUrl)
            if (_docPrintOrder.value?.invoiceNo == order.invoiceNo) {
                _docPrintOrder.value = updatedOrder
            }
            if (notifyTailors) {
                val tailorDueText = DueDateUtils.formatTailorDueDate(order.deliveryDate)
                val changedByTailor = mutableMapOf<String, MutableList<Int>>()
                updatedAbayas.forEachIndexed { idx, item ->
                    val prevTailor = previousAbayas.getOrNull(idx)?.assignedTailor.orEmpty().trim()
                    val newTailor = item.assignedTailor.trim()
                    if (newTailor.isNotBlank() && !newTailor.equals(prevTailor, ignoreCase = true)) {
                        changedByTailor.getOrPut(newTailor) { mutableListOf() }.add(idx + 1)
                    }
                }
                changedByTailor.forEach { (tailorName, pieces) ->
                    val pieceLabel = pieces.joinToString(", ") { "#$it" }
                    sendIntercomCall(
                        targetRole = "tailor",
                        targetName = tailorName,
                        message = "Assigned Piece(s) $pieceLabel on Order #${order.invoiceNo} • Due: $tailorDueText",
                        orderRef = order.invoiceNo
                    )
                }
            }
            emitToast("Tailor assignments saved for #${order.invoiceNo}!")
        }
    }

    fun notifyTailorForOrder(order: OrderEntity, tailorName: String) {
        val target = tailorName.trim().ifBlank { "Tailor" }
        val tailorDue = DueDateUtils.evaluateTailorOrderDue(order)
        val dueLabel = tailorDue?.formattedDueDate ?: DueDateUtils.formatTailorDueDate(order.deliveryDate)
        val statusLabel = tailorDue?.badgeText ?: "Reminder"
        sendIntercomCall(
            targetRole = "tailor",
            targetName = target,
            message = "Reminder for #${order.invoiceNo}: Stitching Due $dueLabel ($statusLabel). Please finish & mark Ready.",
            orderRef = order.invoiceNo
        )
    }

    fun openSettlementModal(order: OrderEntity) {
        if (order.balanceDue <= 0.0) {
            finalizeDelivery(order, 0.0, "Pre-settled")
            return
        }
        _settlementOrder.value = order
    }

    fun closeSettlementModal() {
        _settlementOrder.value = null
    }

    fun confirmSettlement(order: OrderEntity, paymentMode: String) {
        _settlementOrder.value = null
        finalizeDelivery(order, order.balanceDue, paymentMode)
    }

    private fun finalizeDelivery(order: OrderEntity, settledBal: Double, payMode: String) {
        viewModelScope.launch {
            val updated = repo.settleAndDeliverOrder(
                order = order,
                settledBalance = settledBal,
                paymentMode = payMode,
                deliveredDateIso = AtelierPrintManager.currentIsoTimestamp(),
                webhookUrl = shopSettings.value.webhookUrl
            )
            _docPrintTab.value = DocPrintTab.ALL
            _docPrintOrder.value = updated
            emitToast("#${order.invoiceNo} delivered & balance cleared!")
        }
    }

    fun openDocPrintModal(order: OrderEntity, tab: DocPrintTab = DocPrintTab.ALL) {
        _docPrintTab.value = tab
        _docPrintOrder.value = order
    }

    fun switchDocPrintTab(tab: DocPrintTab) {
        _docPrintTab.value = tab
    }

    fun closeDocPrintModal() {
        _docPrintOrder.value = null
    }

    fun refundBespokeOrder(order: OrderEntity, refundAmount: Double, reason: String) {
        if (activeStaff.value?.role != "admin") {
            emitToast("Only Owner / Admin can process refunds")
            return
        }
        viewModelScope.launch {
            val updated = repo.refundBespokeOrder(
                order = order,
                refundAmount = refundAmount,
                reason = reason,
                refundedDateIso = AtelierPrintManager.currentIsoTimestamp(),
                webhookUrl = shopSettings.value.webhookUrl
            )
            if (_docPrintOrder.value?.invoiceNo == order.invoiceNo) {
                _docPrintOrder.value = updated
            }
            emitToast("Order #${order.invoiceNo} marked as Refunded!")
        }
    }

    fun requestOrderCancel(order: OrderEntity, refundAmount: Double, reason: String) {
        val cleanReason = reason.trim().ifBlank { "Customer requested cancellation" }
        val amt = refundAmount.coerceAtLeast(0.0)
        val amtStr = String.format(Locale.US, "%.2f", amt)
        sendIntercomCall(
            targetRole = "admin",
            targetName = "Owner",
            message = "[CANCEL_REQUEST] $cleanReason [REFUND:$amtStr]",
            orderRef = order.invoiceNo,
            isReply = false
        )
        emitToast("Cancel approval request sent to Owner for #${order.invoiceNo}")
    }

    fun cancelBespokeOrder(
        order: OrderEntity,
        refundAmount: Double,
        reason: String,
        approvedBy: String? = null
    ) {
        val isAdmin = activeStaff.value?.role == "admin"
        val approver = when {
            !approvedBy.isNullOrBlank() -> approvedBy.trim()
            isAdmin -> activeStaff.value?.name ?: "Owner"
            else -> null
        }
        if (approver == null) {
            emitToast("Owner / Manager approval required to cancel orders")
            return
        }
        viewModelScope.launch {
            val updated = repo.cancelBespokeOrder(
                order = order,
                refundAmount = refundAmount,
                reason = reason,
                approvedBy = approver,
                cancelledDateIso = AtelierPrintManager.currentIsoTimestamp(),
                webhookUrl = shopSettings.value.webhookUrl
            )
            if (_docPrintOrder.value?.invoiceNo == order.invoiceNo) {
                _docPrintOrder.value = updated
            }
            if (_settlementOrder.value?.invoiceNo == order.invoiceNo) {
                _settlementOrder.value = null
            }
            sendIntercomCall(
                targetRole = "all",
                targetName = "Sales & Workshop",
                message = "[CANCEL_APPROVED] Order #${order.invoiceNo} cancelled by $approver",
                orderRef = order.invoiceNo,
                isReply = true
            )
            emitToast("Order #${order.invoiceNo} cancelled (Approved by $approver)")
        }
    }

    fun rejectOrderCancelRequest(request: OrderCancelRequest) {
        val reviewer = activeStaff.value?.name ?: "Owner"
        if (activeStaff.value?.role != "admin") {
            emitToast("Only Owner / Admin can reject cancel requests")
            return
        }
        sendIntercomCall(
            targetRole = "front_desk",
            targetName = request.requestedBy.ifBlank { "Sales" },
            message = "[CANCEL_REJECTED] Cancel request for #${request.invoiceNo} rejected by $reviewer",
            orderRef = request.invoiceNo,
            isReply = true
        )
        emitToast("Cancel request for #${request.invoiceNo} rejected")
    }

    fun deleteBespokeOrder(order: OrderEntity) {
        if (activeStaff.value?.role != "admin") {
            emitToast("Only Owner / Admin can delete bills")
            return
        }
        viewModelScope.launch {
            repo.deleteBespokeOrder(order, shopSettings.value.webhookUrl)
            if (_docPrintOrder.value?.invoiceNo == order.invoiceNo) {
                _docPrintOrder.value = null
            }
            if (_settlementOrder.value?.invoiceNo == order.invoiceNo) {
                _settlementOrder.value = null
            }
            emitToast("Bill #${order.invoiceNo} permanently deleted!")
        }
    }

    fun syncCloudOrders() {
        viewModelScope.launch {
            syncCloudOrdersInternal(isManual = true)
        }
    }

    private suspend fun syncCloudOrdersInternal(isManual: Boolean) {
        if (isSyncingCloud) return
        isSyncingCloud = true
        _cloudSyncStatus.update { it.copy(isSyncing = true) }
        try {
            if (isManual) emitToast("Syncing & backing up with Google Sheets...")
            val url = shopSettings.value.webhookUrl
            val res = repo.syncCloudOrders(url, pushLocalBackup = true)
            res.onSuccess { outcome ->
                val now = System.currentTimeMillis()
                val timeLabel = AtelierPrintManager.formatDateTime(AtelierPrintManager.currentIsoTimestamp())
                val rawOrdersToAlert = if (hasCompletedInitialSync) {
                    outcome.newActiveOrders
                } else {
                    outcome.newActiveOrders.filter { now - it.createdAtMillis <= 12L * 3600_000L }
                }
                val ordersToAlert = rawOrdersToAlert.filter {
                    !BackgroundAlertEngine.isKotNotified(getApplication(), it.invoiceNo)
                }
                hasCompletedInitialSync = true

                val summaryMsg = buildString {
                    append("${outcome.totalOrders} orders synced")
                    if (outcome.pushedCount > 0) append(" • ${outcome.pushedCount} backed up to Sheet")
                    if (outcome.pulledNewCount > 0) append(" • ${outcome.pulledNewCount} pulled")
                    if (outcome.pushFailures > 0) {
                        append(" • ${outcome.pushFailures} upload failed")
                        outcome.lastPushError?.let { append(" ($it)") }
                    }
                }
                _cloudSyncStatus.value = CloudSyncStatus(
                    isSyncing = false,
                    lastMessage = summaryMsg,
                    lastSyncedAt = timeLabel,
                    isError = outcome.pushFailures > 0
                )

                if (outcome.mergedCallLogs != _customerCallLogs.value &&
                    (outcome.mergedCallLogs.isNotEmpty() || _customerCallLogs.value.isNotEmpty())
                ) {
                    _customerCallLogs.value = outcome.mergedCallLogs
                }
                if (outcome.mergedAppAccessLogs != _appAccessLogs.value &&
                    (outcome.mergedAppAccessLogs.isNotEmpty() || _appAccessLogs.value.isNotEmpty())
                ) {
                    _appAccessLogs.value = outcome.mergedAppAccessLogs
                }
                if (outcome.mergedCashSessions != _cashSessions.value &&
                    (outcome.mergedCashSessions.isNotEmpty() || _cashSessions.value.isNotEmpty())
                ) {
                    _cashSessions.value = outcome.mergedCashSessions
                }
                if (outcome.updatedClothOptions) {
                    _garmentClothOptions.value = ClothOptionStore.getAllOptions(getApplication(), ClothSlot.GARMENT)
                    _bottomClothOptions.value = ClothOptionStore.getAllOptions(getApplication(), ClothSlot.BOTTOM)
                    _shawlClothOptions.value = ClothOptionStore.getAllOptions(getApplication(), ClothSlot.SHAWL)
                }

                if (ordersToAlert.isNotEmpty()) {
                    BackgroundAlertEngine.markKotNotified(getApplication(), ordersToAlert.map { it.invoiceNo })
                    val latest = ordersToAlert.first()
                    val pieces = parseOrderAbayas(latest).size.coerceAtLeast(1)
                    SoundAlertHelper.playKotBell()
                    _kotBanner.value = KotBannerState(latest.invoiceNo, latest.customerName, pieces)
                    KotNotificationHelper.showNewOrderNotification(getApplication(), latest, pieces)
                    emitToast("New order #${latest.invoiceNo} (${latest.customerName}) synced!")
                } else if (isManual) {
                    emitToast("Google Sheets Sync: $summaryMsg")
                }

                // Merge & alert incoming Intercom Calls
                if (outcome.intercomCalls.isNotEmpty()) {
                    val myRole = activeStaff.value?.role.orEmpty()
                    val myName = activeStaff.value?.name.orEmpty()
                    val freshlyArrived = outcome.intercomCalls.filter { call ->
                        val notSeenLocally = seenIntercomIds.add(call.id)
                        val notSeenInBg = !BackgroundAlertEngine.isIntercomSeen(getApplication(), call.id)
                        notSeenLocally && notSeenInBg &&
                            call.id !in localSentIntercomIds &&
                            (hasCompletedInitialSync || now - call.createdAtMillis <= 180_000L)
                    }
                    BackgroundAlertEngine.markIntercomSeen(getApplication(), outcome.intercomCalls.map { it.id })
                    val mergedCalls = (_intercomCalls.value + outcome.intercomCalls)
                        .distinctBy { it.id }
                        .sortedByDescending { it.createdAtMillis }
                        .take(40)
                    _intercomCalls.value = mergedCalls
                    IntercomManager.saveCalls(getApplication(), mergedCalls)

                    val matchingCalls = freshlyArrived.filter { call ->
                        BackgroundAlertEngine.matchesStaffTarget(call, myRole, myName)
                    }
                    if (matchingCalls.isNotEmpty()) {
                        val newest = matchingCalls.maxByOrNull { it.createdAtMillis }!!
                        SoundAlertHelper.playIntercomRing()
                        KotNotificationHelper.showIntercomNotification(
                            getApplication(),
                            newest.id,
                            newest.senderName,
                            newest.targetName,
                            newest.message,
                            newest.orderRef
                        )
                        _intercomBanner.value = newest
                        if (!_isIntercomOpen.value) {
                            _unreadIntercomCount.update { it + matchingCalls.size }
                        }
                    }
                }
            }.onFailure { err ->
                val errMsg = err.message ?: "Offline / Unreachable"
                _cloudSyncStatus.update {
                    it.copy(
                        isSyncing = false,
                        lastMessage = "Sync error: $errMsg",
                        isError = true
                    )
                }
                if (isManual) emitToast("Google Sheets sync failed: $errMsg")
            }
        } finally {
            isSyncingCloud = false
            _cloudSyncStatus.update { it.copy(isSyncing = false) }
        }
    }

    // ==================== INTERCOM CALLS ====================
    fun openIntercom() {
        _isIntercomOpen.value = true
        _unreadIntercomCount.value = 0
    }

    fun closeIntercom() {
        _isIntercomOpen.value = false
        IntercomManager.stopPlayback()
        _playingIntercomId.value = null
    }

    fun dismissIntercomBanner() {
        _intercomBanner.value = null
    }

    fun saveStaffPhone(key: String, phone: String) {
        IntercomManager.savePhone(getApplication(), key, phone)
        _staffPhones.value = IntercomManager.loadPhones(getApplication())
        emitToast("Phone number saved")
    }

    fun sendIntercomCall(
        targetRole: String,
        targetName: String,
        message: String,
        orderRef: String = "",
        audioB64: String = "",
        isReply: Boolean = false
    ) {
        val sender = activeStaff.value
        val now = System.currentTimeMillis()
        val call = IntercomCallDto(
            id = "IC-$now-${Random.nextInt(100, 999)}",
            senderName = sender?.name ?: "Staff",
            senderRole = sender?.role ?: "front_desk",
            targetRole = targetRole,
            targetName = targetName,
            message = message.trim().ifBlank { "Calling" },
            orderRef = orderRef.trim(),
            audioB64 = audioB64,
            createdAtMillis = now,
            dateIso = AtelierPrintManager.currentIsoTimestamp(),
            isReply = isReply
        )
        localSentIntercomIds.add(call.id)
        seenIntercomIds.add(call.id)
        BackgroundAlertEngine.markIntercomSeen(getApplication(), listOf(call.id))

        val updated = (listOf(call) + _intercomCalls.value)
            .distinctBy { it.id }
            .sortedByDescending { it.createdAtMillis }
            .take(40)
        _intercomCalls.value = updated
        IntercomManager.saveCalls(getApplication(), updated)

        viewModelScope.launch {
            val res = repo.pushIntercomCall(shopSettings.value.webhookUrl, call)
            if (res.isSuccess) {
                emitToast("Intercom sent to $targetName 🔔")
            } else {
                emitToast("Saved locally (Cloud offline — check connection)")
            }
        }
    }

    fun togglePlayIntercomAudio(call: IntercomCallDto) {
        if (_playingIntercomId.value == call.id) {
            IntercomManager.stopPlayback()
            _playingIntercomId.value = null
            return
        }
        val started = IntercomManager.playAudio(getApplication(), call.audioB64) {
            _playingIntercomId.value = null
        }
        if (started) {
            _playingIntercomId.value = call.id
        } else {
            _playingIntercomId.value = null
            emitToast("Could not play this audio clip")
        }
    }

    // ==================== PRODUCT EDITOR & BARCODE PRINTER ====================
    fun nextModelNumber(categoryId: String = "cat_abayas"): String {
        val prefix = if (categoryId == "cat_abayas") "KFF-" else "RM-"
        val maxN = products.value
            .filter { it.modelNumber.startsWith(prefix, ignoreCase = true) }
            .mapNotNull { p ->
                Regex("(\\d+)$").find(p.modelNumber)?.groupValues?.getOrNull(1)?.toIntOrNull()
            }.maxOrNull() ?: 100
        return "$prefix${maxN + 1}"
    }

    fun nextBarcodeNumber(): String {
        val maxB = products.value.mapNotNull { p ->
            p.barcode.filter { it.isDigit() }.toLongOrNull()
        }.filter { it >= 890100100L }.maxOrNull() ?: 890100100L
        return (maxB + 1).toString()
    }

    fun openProductEditor(
        product: ProductEntity? = null,
        prefillBarcode: String? = null,
        defaultCategoryId: String = "cat_abayas"
    ) {
        if (activeStaff.value?.role != "admin") {
            emitToast("Only Owner / Admin can edit catalog & cost")
            return
        }
        if (product == null) {
            val catId = categories.value.firstOrNull { it.id == defaultCategoryId }?.id
                ?: categories.value.firstOrNull()?.id
                ?: defaultCategoryId
            _productEditor.value = ProductEditorState(
                isOpen = true,
                modelNumber = nextModelNumber(catId),
                barcode = prefillBarcode?.trim()?.takeIf { it.isNotEmpty() } ?: nextBarcodeNumber(),
                categoryId = catId
            )
        } else {
            val inclSell = kotlin.math.round(product.sellPrice * 1.05 * 100.0) / 100.0
            val fmtSell = if (inclSell % 1.0 == 0.0) {
                inclSell.toLong().toString()
            } else {
                String.format(java.util.Locale.US, "%.2f", inclSell)
            }
            val fmtBuy = if (product.buyCost % 1.0 == 0.0) {
                product.buyCost.toLong().toString()
            } else {
                String.format(java.util.Locale.US, "%.2f", product.buyCost)
            }
            _productEditor.value = ProductEditorState(
                isOpen = true,
                editId = product.id,
                modelNumber = product.modelNumber,
                barcode = product.barcode,
                name = product.name,
                categoryId = product.categoryId,
                sellPrice = fmtSell,
                sellPriceIncludesVat = true,
                buyCost = fmtBuy,
                buyCostIncludesVat = false,
                stock = product.stock.toString(),
                fabric = product.fabric,
                photoPath = product.imagePath,
                sketchPath = product.sketchPath
            )
        }
    }

    fun closeProductEditor() {
        _productEditor.value = ProductEditorState(isOpen = false)
    }

    fun updateProductEditor(transform: (ProductEditorState) -> ProductEditorState) {
        _productEditor.update { cur ->
            val next = transform(cur)
            if (next.categoryId != "cat_abayas") {
                next.copy(sketchBitmap = null, sketchPath = "")
            } else {
                next
            }
        }
        val after = _productEditor.value
        if (after.categoryId == "cat_abayas" && after.sketchPath.isBlank() &&
            (after.photoBitmap != null || after.photoPath.isNotBlank())
        ) {
            regenerateSketchFromDetail(after.detailLevel)
        }
    }

    fun loadProductEditorPhoto(uri: Uri) {
        viewModelScope.launch {
            val bmp = SketchAndImageUtils.decodeUriCompressed(getApplication(), uri, 400) ?: return@launch
            val path = SketchAndImageUtils.saveBitmap(
                getApplication(),
                bmp,
                "prod_photo_${System.currentTimeMillis()}.jpg",
                asPng = false
            )
            val isAbayaCategory = _productEditor.value.categoryId == "cat_abayas"
            if (isAbayaCategory) {
                val detail = _productEditor.value.detailLevel
                val sketchBmp = SketchAndImageUtils.convertPhotoToTransparentPngSketch(bmp, detail)
                val sketchPath = SketchAndImageUtils.saveBitmap(
                    getApplication(),
                    sketchBmp,
                    "prod_sketch_${System.currentTimeMillis()}.png",
                    asPng = true
                )
                _productEditor.update {
                    it.copy(
                        photoBitmap = bmp,
                        photoPath = path,
                        sketchBitmap = sketchBmp,
                        sketchPath = sketchPath
                    )
                }
                emitToast("Abaya photo & PNG sketch generated!")
            } else {
                _productEditor.update {
                    it.copy(
                        photoBitmap = bmp,
                        photoPath = path,
                        sketchBitmap = null,
                        sketchPath = ""
                    )
                }
                emitToast("Product photo uploaded!")
            }
        }
    }

    fun loadCustomPngSketch(uri: Uri) {
        if (_productEditor.value.categoryId != "cat_abayas") return
        viewModelScope.launch {
            val bmp = SketchAndImageUtils.decodeUriCompressed(getApplication(), uri, 400) ?: return@launch
            val path = SketchAndImageUtils.saveBitmap(
                getApplication(),
                bmp,
                "prod_custom_sketch_${System.currentTimeMillis()}.png",
                asPng = true
            )
            _productEditor.update { it.copy(sketchBitmap = bmp, sketchPath = path) }
            emitToast("Custom PNG sketch loaded!")
        }
    }

    fun regenerateSketchFromDetail(newLevel: Int) {
        if (_productEditor.value.categoryId != "cat_abayas") return
        _productEditor.update { it.copy(detailLevel = newLevel) }
        val st = _productEditor.value
        viewModelScope.launch(Dispatchers.Default) {
            val srcBmp = st.photoBitmap ?: run {
                if (st.photoPath.isNotBlank()) android.graphics.BitmapFactory.decodeFile(st.photoPath) else null
            } ?: return@launch
            val sketchBmp = SketchAndImageUtils.convertPhotoToTransparentPngSketch(srcBmp, newLevel)
            val sketchPath = SketchAndImageUtils.saveBitmap(
                getApplication(),
                sketchBmp,
                "prod_sketch_${System.currentTimeMillis()}.png",
                asPng = true
            )
            _productEditor.update { it.copy(sketchBitmap = sketchBmp, sketchPath = sketchPath) }
        }
    }

    fun saveProductFromEditor() {
        val st = _productEditor.value
        val modelNum = st.modelNumber.trim().uppercase()
        val name = st.name.trim()
        if (modelNum.isEmpty() || name.isEmpty()) {
            emitToast("Enter Model Number and Name")
            return
        }
        val barcode = st.barcode.trim().uppercase().ifEmpty { nextBarcodeNumber() }
        val finalSketchPath = if (st.categoryId == "cat_abayas") st.sketchPath else ""
        val rawSell = st.sellPrice.toDoubleOrNull() ?: 0.0
        val rawBuy = st.buyCost.toDoubleOrNull() ?: 0.0
        val netSellPrice = if (st.sellPriceIncludesVat) {
            kotlin.math.round((rawSell / 1.05) * 10000.0) / 10000.0
        } else {
            rawSell
        }
        val netBuyCost = if (st.buyCostIncludesVat) {
            kotlin.math.round((rawBuy / 1.05) * 10000.0) / 10000.0
        } else {
            rawBuy
        }
        val prod = ProductEntity(
            id = st.editId ?: "p_${System.currentTimeMillis()}",
            modelNumber = modelNum,
            barcode = barcode,
            name = name,
            fabric = st.fabric.trim(),
            categoryId = st.categoryId,
            sellPrice = netSellPrice,
            buyCost = netBuyCost,
            vat = 5.0,
            stock = st.stock.toIntOrNull() ?: 0,
            active = true,
            imagePath = st.photoPath,
            sketchPath = finalSketchPath
        )
        viewModelScope.launch {
            repo.saveProduct(prod)
            closeProductEditor()
            emitToast("Model $modelNum saved & syncing to cloud!")
        }
    }

    fun deleteProduct(id: String) {
        viewModelScope.launch {
            repo.deleteProduct(id)
            emitToast("Item removed & synced to cloud")
        }
    }

    fun openBarcodePrinter(productId: String? = null) {
        val r = activeStaff.value?.role
        if (r == "cutting_master" || r == "tailor") {
            emitToast("Restricted for ${activeStaff.value?.roleLabel ?: "Workshop"}")
            return
        }
        val targetId = productId ?: products.value.firstOrNull()?.id.orEmpty()
        _barcodePrinter.value = BarcodePrinterState(isOpen = true, selectedProductId = targetId)
    }

    fun closeBarcodePrinter() {
        _barcodePrinter.update { it.copy(isOpen = false) }
    }

    fun updateBarcodePrinter(transform: (BarcodePrinterState) -> BarcodePrinterState) {
        _barcodePrinter.update(transform)
    }

    // ==================== SETTINGS & STAFF PINS ====================
    fun saveShopSettings(
        name: String,
        nameAr: String,
        trn: String,
        phone: String,
        address: String,
        webhookUrl: String,
        nextOrderNumberInput: String,
        website: String = "",
        socialMedia: String = ""
    ) {
        viewModelScope.launch {
            val current = shopSettings.value
            val cleanWebhook = webhookUrl.trim().ifEmpty { current.webhookUrl }
            val parsedNext = nextOrderNumberInput.filter { it.isDigit() }.toIntOrNull()?.coerceAtLeast(1)
                ?: current.nextOrderNumber
            repo.saveShopSettings(
                current.copy(
                    name = name.trim().ifEmpty { ShopSettingsEntity.DEFAULT_SHOP_NAME },
                    nameAr = nameAr.trim().ifEmpty { ShopSettingsEntity.DEFAULT_SHOP_NAME_AR },
                    trn = trn.trim(),
                    phone = phone.trim(),
                    address = address.trim(),
                    webhookUrl = cleanWebhook,
                    nextOrderNumber = parsedNext,
                    website = website.trim(),
                    socialMedia = socialMedia.trim()
                )
            )
            val resolvedNext = DueDateUtils.formatFfInvoiceNo(computeNextOrderNumber(parsedNext, orders.value))
            _bespokeDraft.update { d ->
                if (d.customerName.isBlank() && d.mobile.isBlank()) d.copy(invoiceNo = resolvedNext) else d
            }
            emitToast("Settings saved! Next Order #$resolvedNext • Syncing Cloud...")
            syncCloudOrdersInternal(isManual = true)
        }
    }

    fun uploadShopLogo(uri: Uri) {
        viewModelScope.launch {
            val bmp = SketchAndImageUtils.decodeUriCompressed(getApplication(), uri, 260) ?: return@launch
            val path = SketchAndImageUtils.saveBitmap(
                getApplication(),
                bmp,
                "shop_logo_${System.currentTimeMillis()}.png",
                asPng = true
            )
            repo.saveShopSettings(shopSettings.value.copy(logoPath = path), pushToCloud = false)
            emitToast("Shop logo updated!")
        }
    }

    fun removeShopLogo() {
        viewModelScope.launch {
            repo.saveShopSettings(shopSettings.value.copy(logoPath = ""), pushToCloud = false)
            emitToast("Shop logo removed")
        }
    }

    // ==================== EXPENSES ====================
    fun addExpense(
        title: String,
        category: String,
        amountInput: String,
        includesVat: Boolean,
        paymentMode: String,
        notes: String
    ) {
        val cleanTitle = title.trim()
        val total = amountInput.toDoubleOrNull()
        if (cleanTitle.isEmpty()) {
            emitToast("Please enter expense title")
            return
        }
        if (total == null || total <= 0.0) {
            emitToast("Please enter a valid expense amount")
            return
        }
        // If total includes 5% UAE VAT, Input VAT = total * (5 / 105)
        val inputVat = if (includesVat) total * (5.0 / 105.0) else 0.0
        val expense = ExpenseEntity(
            id = "exp_${System.currentTimeMillis()}",
            title = cleanTitle,
            category = category.ifBlank { "General" },
            amount = total,
            vatAmount = inputVat,
            paymentMode = paymentMode.ifBlank { "Cash" },
            notes = notes.trim(),
            staff = activeStaff.value?.name ?: "Admin",
            dateIso = AtelierPrintManager.currentIsoTimestamp(),
            createdAtMillis = System.currentTimeMillis()
        )
        viewModelScope.launch {
            repo.addExpense(expense, shopSettings.value.webhookUrl)
            emitToast("Expense added: ${AtelierPrintManager.formatMoney(total)}")
        }
    }

    fun deleteExpense(id: String) {
        if (activeStaff.value?.role != "admin") {
            emitToast("Only Owner / Admin can delete expenses")
            return
        }
        viewModelScope.launch {
            repo.deleteExpense(id, shopSettings.value.webhookUrl)
            emitToast("Expense removed")
        }
    }

    fun addStaffMember(name: String, pin: String, role: String) {
        val cleanName = name.trim()
        val cleanPin = pin.filter { it.isDigit() }
        if (cleanName.isEmpty() || cleanPin.length != 4) {
            emitToast("Enter staff name & 4-digit PIN")
            return
        }
        if (staffList.value.any { it.pin == cleanPin }) {
            emitToast("PIN $cleanPin is already used by another staff member")
            return
        }
        val roleLabel = when (role) {
            "admin" -> "Owner / Admin"
            "cutting_master" -> "Cutting Master"
            "tailor" -> "Tailor (Drawings & Sizes)"
            "delivery" -> "Tailor / POS"
            else -> "Front Desk / Sales"
        }
        viewModelScope.launch {
            repo.saveStaff(
                StaffEntity(
                    id = "st_${System.currentTimeMillis()}",
                    name = cleanName,
                    role = role,
                    roleLabel = roleLabel,
                    pin = cleanPin,
                    avatar = cleanName.first().uppercase()
                )
            )
            if (role == "tailor") {
                val alreadyExists = tailors.value.any { t ->
                    t.name.equals(cleanName, ignoreCase = true) ||
                        t.name.substringBefore("(").trim().equals(cleanName, ignoreCase = true)
                }
                if (!alreadyExists) {
                    repo.saveTailor(
                        TailorEntity(
                            id = "t_${System.currentTimeMillis()}",
                            name = cleanName,
                            rate = 45.0
                        )
                    )
                }
            }
            emitToast("Staff $cleanName added!")
        }
    }

    fun updateStaffPin(staff: StaffEntity, newPin: String) {
        val cleanPin = newPin.filter { it.isDigit() }
        if (cleanPin.length != 4) {
            emitToast("PIN must be 4 digits")
            return
        }
        viewModelScope.launch {
            repo.saveStaff(staff.copy(pin = cleanPin))
            emitToast("PIN updated for ${staff.name}")
        }
    }

    fun deleteStaff(id: String) {
        if (id == "st1") return
        viewModelScope.launch {
            repo.deleteStaff(id)
            emitToast("Staff removed")
        }
    }

    suspend fun buildExportHtmlString(): String = repo.buildExportHtml()

    suspend fun buildFullBackupJsonString(): String = repo.exportFullBackupJson()

    fun inspectBackupJson(rawJson: String): Result<BackupSummary> = repo.inspectBackupJson(rawJson)

    suspend fun restoreFullBackupJson(rawJson: String): Result<BackupSummary> {
        val res = repo.restoreFullBackupJson(rawJson)
        res.onSuccess { summary ->
            _docPrintOrder.value = null
            _settlementOrder.value = null
            _receiptModalSale.value = null
            _productEditor.value = ProductEditorState()
            _barcodePrinter.value = BarcodePrinterState()
            _weeklyReminders.value = WeeklyReminderStore.getMap(getApplication())
            _workTickOptions.value = WorkTickStore.getAllOptions(getApplication())
            _garmentClothOptions.value = ClothOptionStore.getAllOptions(getApplication(), ClothSlot.GARMENT)
            _bottomClothOptions.value = ClothOptionStore.getAllOptions(getApplication(), ClothSlot.BOTTOM)
            _shawlClothOptions.value = ClothOptionStore.getAllOptions(getApplication(), ClothSlot.SHAWL)
            _customerCallLogs.value = CustomerCallLogStore.getAllCalls(getApplication())
            _appAccessLogs.value = AppAccessLogStore.getAllLogs(getApplication())
            _cashSessions.value = CashDrawerStore.getAllSessions(getApplication())
            resetBespokeDraft()
            emitToast(
                "Backup restored: ${summary.ordersCount} orders, ${summary.productsCount} catalog items, ${summary.retailSalesCount} POS bills!"
            )
        }.onFailure { err ->
            emitToast("Restore failed: ${err.message ?: "Invalid backup file"}")
        }
        return res
    }
}
