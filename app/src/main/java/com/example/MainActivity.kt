package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.text.style.TextAlign
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.sync.WorkshopMonitorService
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.data.AtelierWorkspace
import com.example.ui.AtelierViewModel
import com.example.ui.components.FloatingCurvedBottomNavBar
import com.example.ui.components.GlassNavItem
import com.example.ui.components.LiquidGlassAmbientOrbs
import com.example.ui.components.PinLoginScreen
import com.example.ui.components.liquidGlassBackdropBrush
import com.example.ui.components.liquidGlassRim
import com.example.ui.modals.BarcodePrinterDialog
import com.example.ui.modals.BarcodeScannerDialog
import com.example.ui.modals.DocPrintCenterDialog
import com.example.ui.modals.IntercomDialog
import com.example.ui.modals.ProductEditorDialog
import com.example.ui.modals.ScannedQrBillPdfDialog
import com.example.ui.screens.BespokeOrderScreen
import androidx.compose.foundation.BorderStroke
import com.example.ui.screens.CashDrawerActionDialog
import com.example.ui.screens.CopySizesDialog
import com.example.ui.screens.CustomerDetailsDialog
import com.example.ui.screens.CustomerDirectoryPopupDialog
import com.example.ui.screens.CuttingKotScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DeliverySettlementDialog
import com.example.ui.screens.LogoutClosingCashDialog
import com.example.ui.screens.OrdersAndDeliveryScreen
import com.example.ui.screens.PosReceiptDialog
import com.example.ui.screens.PosRegisterScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.BrandCreamBg
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.KifafCoutureTheme
import com.example.ui.theme.LocalKifafColors
import com.example.ui.theme.NavyObsidian
import com.example.ui.theme.NavySlate
import com.example.ui.theme.PureWhite
import com.example.util.AtelierPrintManager
import com.example.util.DocPrintTab
import com.example.util.KotNotificationHelper
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: AtelierViewModel = viewModel()
            val isDarkTheme by vm.isDarkTheme.collectAsStateWithLifecycle()
            val isGlassStyle by vm.isGlassStyle.collectAsStateWithLifecycle()
            KifafCoutureTheme(darkTheme = isDarkTheme, glassStyle = isGlassStyle) {
                KifafAtelierApp(vm = vm, isDarkTheme = isDarkTheme, isGlassStyle = isGlassStyle)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        WorkshopMonitorService.startIfEnabled(this)
    }
}

@Composable
fun KifafAtelierApp(vm: AtelierViewModel, isDarkTheme: Boolean, isGlassStyle: Boolean = true) {
    val shop by vm.shopSettings.collectAsStateWithLifecycle()
    val staffList by vm.staffList.collectAsStateWithLifecycle()
    val activeStaff by vm.activeStaff.collectAsStateWithLifecycle()
    val tailors by vm.tailors.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val products by vm.products.collectAsStateWithLifecycle()
    val orders by vm.orders.collectAsStateWithLifecycle()
    val retailSales by vm.retailSales.collectAsStateWithLifecycle()
    val expenses by vm.expenses.collectAsStateWithLifecycle()

    val workspace by vm.currentWorkspace.collectAsStateWithLifecycle()
    val pendingOrdersCount by vm.pendingOrdersCount.collectAsStateWithLifecycle()
    val kotPendingCount by vm.kotPendingCount.collectAsStateWithLifecycle()
    val customerSummaries by vm.customerSummaries.collectAsStateWithLifecycle()
    val weeklyReminders by vm.weeklyReminders.collectAsStateWithLifecycle()

    val isPinVisible by vm.isPinOverlayVisible.collectAsStateWithLifecycle()
    val pinStaffId by vm.pinSelectedStaffId.collectAsStateWithLifecycle()
    val pinBuffer by vm.pinBuffer.collectAsStateWithLifecycle()
    val pinError by vm.pinError.collectAsStateWithLifecycle()
    val keepUnlocked by vm.keepUnlockedSession.collectAsStateWithLifecycle()

    val posSearch by vm.posSearchQuery.collectAsStateWithLifecycle()
    val selectedCat by vm.selectedCategoryId.collectAsStateWithLifecycle()
    val cartItems by vm.cartItems.collectAsStateWithLifecycle()
    val cartPayMode by vm.cartPayMode.collectAsStateWithLifecycle()
    val cartDiscountType by vm.cartDiscountType.collectAsStateWithLifecycle()
    val cartDiscountInput by vm.cartDiscountInput.collectAsStateWithLifecycle()
    val cartCustomerMode by vm.cartCustomerMode.collectAsStateWithLifecycle()
    val cartCustomerName by vm.cartCustomerName.collectAsStateWithLifecycle()
    val cartCustomerPhone by vm.cartCustomerPhone.collectAsStateWithLifecycle()
    val cartSplitCashInput by vm.cartSplitCashInput.collectAsStateWithLifecycle()
    val cartSplitCardInput by vm.cartSplitCardInput.collectAsStateWithLifecycle()
    val cartSplitTransferInput by vm.cartSplitTransferInput.collectAsStateWithLifecycle()
    val cartCashTenderedInput by vm.cartCashTenderedInput.collectAsStateWithLifecycle()
    val receiptModalSale by vm.receiptModalSale.collectAsStateWithLifecycle()

    val bespokeDraft by vm.bespokeDraft.collectAsStateWithLifecycle()
    val isSubmittingOrder by vm.isSubmittingOrder.collectAsStateWithLifecycle()
    val showMeasurementErrors by vm.showMeasurementErrors.collectAsStateWithLifecycle()
    val copySizesIdx by vm.copySizesSourceIdx.collectAsStateWithLifecycle()

    val docPrintOrder by vm.docPrintOrder.collectAsStateWithLifecycle()
    val docPrintTab by vm.docPrintTab.collectAsStateWithLifecycle()
    val settlementOrder by vm.settlementOrder.collectAsStateWithLifecycle()
    val kotBanner by vm.kotBanner.collectAsStateWithLifecycle()

    val productEditor by vm.productEditor.collectAsStateWithLifecycle()
    val barcodePrinter by vm.barcodePrinter.collectAsStateWithLifecycle()
    val ordersSearch by vm.ordersSearchQuery.collectAsStateWithLifecycle()
    val ordersFilter by vm.ordersStatusFilter.collectAsStateWithLifecycle()
    val cloudSyncStatus by vm.cloudSyncStatus.collectAsStateWithLifecycle()

    val intercomCalls by vm.intercomCalls.collectAsStateWithLifecycle()
    val pendingCancelRequests by vm.pendingCancelRequests.collectAsStateWithLifecycle()
    val unreadIntercomCount by vm.unreadIntercomCount.collectAsStateWithLifecycle()
    val intercomBanner by vm.intercomBanner.collectAsStateWithLifecycle()
    val isIntercomOpen by vm.isIntercomOpen.collectAsStateWithLifecycle()
    val staffPhones by vm.staffPhones.collectAsStateWithLifecycle()
    val playingIntercomId by vm.playingIntercomId.collectAsStateWithLifecycle()

    val allowedWorkspaces by vm.allowedWorkspaces.collectAsStateWithLifecycle()
    val primaryTabs by vm.primaryNavTabs.collectAsStateWithLifecycle()
    val workTickOptions by vm.workTickOptions.collectAsStateWithLifecycle()
    val garmentClothOptions by vm.garmentClothOptions.collectAsStateWithLifecycle()
    val bottomClothOptions by vm.bottomClothOptions.collectAsStateWithLifecycle()
    val shawlClothOptions by vm.shawlClothOptions.collectAsStateWithLifecycle()
    val scannedQrBill by vm.scannedQrBill.collectAsStateWithLifecycle()
    val customerCallLogs by vm.customerCallLogs.collectAsStateWithLifecycle()
    val appAccessLogs by vm.appAccessLogs.collectAsStateWithLifecycle()
    val cashSessions by vm.cashSessions.collectAsStateWithLifecycle()
    val openCashSession by vm.openCashSession.collectAsStateWithLifecycle()
    val pinOpeningCashInput by vm.pinOpeningCashInput.collectAsStateWithLifecycle()
    val bgMonitorEnabled by vm.bgMonitorEnabled.collectAsStateWithLifecycle()
    val role = activeStaff?.role
    val isAdmin = role == "admin"
    val isCuttingMaster = role == "cutting_master"
    val isTailorOnly = role == "tailor"
    val isWorkshopRestricted = isCuttingMaster || isTailorOnly
    val homeWorkspace = allowedWorkspaces.firstOrNull() ?: AtelierWorkspace.POS

    val context = LocalContext.current
    var askedNotifPerm by remember { mutableStateOf(false) }
    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            WorkshopMonitorService.startIfEnabled(context)
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        KotNotificationHelper.ensureChannel(context)
        if (!askedNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            askedNotifPerm = true
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        vm.toastMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(role, isPinVisible, workspace) {
        if (!isPinVisible && workspace !in allowedWorkspaces) {
            vm.navigateTo(homeWorkspace)
        }
    }

    BackHandler(enabled = !isPinVisible && workspace != homeWorkspace) {
        vm.navigateTo(homeWorkspace)
    }

    if (staffList.isEmpty()) {
        BrandStartupLoadingScreen(shopName = shop.name, shopNameAr = shop.nameAr)
        return
    }

    if (isPinVisible) {
        val lastClosedCash = cashSessions.firstOrNull { it.status == "CLOSED" }?.closingCash
        PinLoginScreen(
            shop = shop,
            staffList = staffList,
            selectedStaffId = pinStaffId,
            pinBuffer = pinBuffer,
            pinError = pinError,
            keepUnlocked = keepUnlocked,
            lastOpenedRecord = appAccessLogs.firstOrNull(),
            openCashSession = openCashSession,
            expectedClosingCash = vm.computeExpectedCashForSession(openCashSession),
            lastClosedCash = lastClosedCash,
            openingCashInput = pinOpeningCashInput,
            onOpeningCashChange = vm::updatePinOpeningCashInput,
            onSelectStaff = vm::selectPinStaff,
            onDigit = vm::onPinDigit,
            onBackspace = vm::onPinBackspace,
            onClear = vm::onPinClear,
            onSubmit = vm::submitPin,
            onToggleKeepUnlocked = vm::setKeepUnlocked
        )
        return
    }

    var showCustomerDirectoryPopup by remember { mutableStateOf(false) }
    var customerLookupPhoneFirst by remember { mutableStateOf(false) }
    var selectedGlobalCustomerKey by remember { mutableStateOf<String?>(null) }
    var showGlobalCashDrawerDialog by remember { mutableStateOf(false) }
    var showLogoutCashDialog by remember { mutableStateOf(false) }
    var showGlobalQrScanner by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (isGlassStyle) {
                    Modifier.background(liquidGlassBackdropBrush(isDarkTheme))
                } else {
                    Modifier.background(LocalKifafColors.current.pageBg)
                }
            )
    ) {
        if (isGlassStyle) {
            LiquidGlassAmbientOrbs(isDark = isDarkTheme)
        }
        val useNavRail = maxWidth >= 600.dp
        val isExpandedPos = maxWidth >= 720.dp
        val kc = LocalKifafColors.current

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                AtelierTopHeader(
                    shopName = shop.name,
                    shopNameAr = shop.nameAr,
                    logoPath = shop.logoPath,
                    staffName = activeStaff?.name ?: "Staff",
                    staffRole = activeStaff?.roleLabel ?: "Atelier",
                    staffAvatar = activeStaff?.avatar ?: "M",
                    isDarkTheme = isDarkTheme,
                    canViewClients = !isWorkshopRestricted,
                    canManageCatalog = isAdmin,
                    canViewDashboard = isAdmin,
                    canOpenSettings = isAdmin,
                    canManageCashDrawer = !isWorkshopRestricted,
                    isCashDrawerOpen = openCashSession != null,
                    openCashAmount = openCashSession?.openingCash,
                    unreadIntercomCount = unreadIntercomCount,
                    onToggleTheme = vm::toggleTheme,
                    onOpenClients = {
                        customerLookupPhoneFirst = false
                        showCustomerDirectoryPopup = true
                    },
                    onOpenIntercom = vm::openIntercom,
                    onOpenCashDrawer = { showGlobalCashDrawerDialog = true },
                    onOpenAddModel = { vm.openProductEditor(null) },
                    onOpenBarcodes = { vm.openBarcodePrinter(null) },
                    onOpenDashboard = { vm.navigateTo(AtelierWorkspace.DASHBOARD) },
                    onOpenSettings = { vm.navigateTo(AtelierWorkspace.SETTINGS) },
                    onSwitchStaff = {
                        if (isWorkshopRestricted) vm.openSwitchStaffOverlay()
                        else showLogoutCashDialog = true
                    }
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    val navIconFor: (AtelierWorkspace) -> androidx.compose.ui.graphics.vector.ImageVector = { t ->
                        when (t) {
                            AtelierWorkspace.POS -> Icons.Default.ShoppingBag
                            AtelierWorkspace.BESPOKE -> Icons.Default.ContentCut
                            AtelierWorkspace.ORDERS -> Icons.Default.ReceiptLong
                            AtelierWorkspace.KOT -> Icons.Default.PointOfSale
                            AtelierWorkspace.DASHBOARD -> Icons.Default.Analytics
                            AtelierWorkspace.SETTINGS -> Icons.Default.Settings
                        }
                    }
                    val toGlassItem: (AtelierWorkspace) -> GlassNavItem = { tab ->
                        GlassNavItem(
                            key = tab.name,
                            label = if (tab == AtelierWorkspace.KOT && isTailorOnly) "My Jobs" else tab.label,
                            icon = navIconFor(tab),
                            badgeCount = when (tab) {
                                AtelierWorkspace.ORDERS -> pendingOrdersCount
                                AtelierWorkspace.KOT -> kotPendingCount
                                else -> 0
                            },
                            selected = workspace == tab,
                            testTag = "bottom_nav_${tab.name.lowercase()}",
                            onClick = { vm.navigateTo(tab) }
                        )
                    }
                    val splitLeft: List<GlassNavItem>
                    val splitRight: List<GlassNavItem>
                    if (isWorkshopRestricted || primaryTabs.size <= 1) {
                        splitLeft = listOf(toGlassItem(AtelierWorkspace.KOT))
                        splitRight = listOf(
                            GlassNavItem(
                                key = "calls",
                                label = "Calls",
                                icon = Icons.Default.PhoneInTalk,
                                badgeCount = unreadIntercomCount,
                                selected = isIntercomOpen,
                                testTag = "bottom_nav_calls",
                                onClick = vm::openIntercom
                            )
                        )
                    } else {
                        val fourTabs = listOf(
                            AtelierWorkspace.POS,
                            AtelierWorkspace.BESPOKE,
                            AtelierWorkspace.ORDERS,
                            AtelierWorkspace.KOT
                        ).filter { it in allowedWorkspaces }
                        splitLeft = fourTabs.take(2).map(toGlassItem)
                        splitRight = fourTabs.drop(2).take(2).map(toGlassItem)
                    }

                    FloatingCurvedBottomNavBar(
                        leftItems = splitLeft,
                        rightItems = splitRight,
                        isGlassStyle = isGlassStyle,
                        isDarkTheme = isDarkTheme,
                        centerIcon = if (isWorkshopRestricted) Icons.Default.QrCodeScanner else Icons.Default.Dialpad,
                        centerContentDescription = if (isWorkshopRestricted) "Scan QR Code or Barcode" else "Enter Customer Number",
                        centerTestTag = if (isWorkshopRestricted) "bottom_nav_qr_scan_btn" else "bottom_nav_customer_lookup_btn",
                        onQrClick = {
                            if (isWorkshopRestricted) {
                                showGlobalQrScanner = true
                            } else {
                                customerLookupPhoneFirst = true
                                showCustomerDirectoryPopup = true
                            }
                        }
                    )
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
            ) {
                intercomBanner?.let { incoming ->
                    Surface(
                        color = androidx.compose.ui.graphics.Color(0xFF991B1B),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("incoming_intercom_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.PhoneInTalk, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(20.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "INTERCOM CALL: ${incoming.senderName} → ${incoming.targetName}",
                                    color = BurnishedGold,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = incoming.message + if (incoming.orderRef.isNotBlank()) " (#${incoming.orderRef})" else "",
                                    color = PureWhite,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (incoming.audioB64.isNotBlank()) {
                                IconButton(
                                    onClick = { vm.togglePlayIntercomAudio(incoming) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = if (playingIntercomId == incoming.id) Icons.Default.Stop else Icons.Default.PlayArrow,
                                        contentDescription = "Play voice call",
                                        tint = PureWhite
                                    )
                                }
                            }
                            androidx.compose.material3.TextButton(
                                onClick = {
                                    vm.sendIntercomCall(
                                        targetRole = incoming.senderRole,
                                        targetName = incoming.senderName,
                                        message = "✅ Coming / Received",
                                        orderRef = incoming.orderRef,
                                        audioB64 = "",
                                        isReply = true
                                    )
                                    vm.dismissIntercomBanner()
                                }
                            ) {
                                Text("Coming", color = GoldLight, fontWeight = FontWeight.Black, fontSize = 11.5.sp)
                            }
                            IconButton(
                                onClick = vm::dismissIntercomBanner,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.Clear, contentDescription = "Dismiss call banner", tint = PureWhite)
                            }
                        }
                    }
                }

                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (useNavRail && allowedWorkspaces.size > 1) {
                    NavigationRail(
                        containerColor = if (isGlassStyle) Color(0xCC0F1D35) else NavyObsidian,
                        contentColor = GoldLight,
                        modifier = Modifier
                            .fillMaxHeight()
                            .navigationBarsPadding()
                            .then(
                                if (isGlassStyle) Modifier.liquidGlassRim(
                                    cornerRadius = 0.dp,
                                    isDark = true,
                                    strokeWidth = 1.dp
                                ) else Modifier
                            )
                    ) {
                        allowedWorkspaces.forEach { tab ->
                            val selected = workspace == tab
                            val badgeCount = when (tab) {
                                AtelierWorkspace.ORDERS -> pendingOrdersCount
                                AtelierWorkspace.KOT -> kotPendingCount
                                else -> 0
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { vm.navigateTo(tab) },
                                icon = { WorkspaceIcon(tab = tab, badgeCount = badgeCount) },
                                label = { Text(tab.label, fontSize = 10.5.sp, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = NavyObsidian,
                                    selectedTextColor = BurnishedGold,
                                    indicatorColor = BurnishedGold,
                                    unselectedIconColor = GoldLight.copy(alpha = 0.78f),
                                    unselectedTextColor = GoldLight.copy(alpha = 0.78f)
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (workspace) {
                        AtelierWorkspace.POS -> PosRegisterScreen(
                            isExpandedWidth = isExpandedPos,
                            shop = shop,
                            products = products,
                            categories = categories,
                            retailSales = retailSales,
                            searchQuery = posSearch,
                            selectedCategoryId = selectedCat,
                            cartItems = cartItems,
                            cartPayMode = cartPayMode,
                            cartDiscountType = cartDiscountType,
                            cartDiscountInput = cartDiscountInput,
                            cartCustomerMode = cartCustomerMode,
                            cartCustomerName = cartCustomerName,
                            cartCustomerPhone = cartCustomerPhone,
                            cartSplitCashInput = cartSplitCashInput,
                            cartSplitCardInput = cartSplitCardInput,
                            cartSplitTransferInput = cartSplitTransferInput,
                            cartCashTenderedInput = cartCashTenderedInput,
                            knownCustomers = customerSummaries,
                            canManageBills = isAdmin,
                            parseSaleItems = vm::parseSaleItems,
                            onSearchChange = vm::updatePosSearch,
                            onCategorySelect = vm::selectCategory,
                            onAddCategory = { name -> vm.addCategory(name, selectInPos = true) },
                            onAddToCart = vm::addToCart,
                            onChangeCartQty = vm::changeCartQty,
                            onClearCart = vm::clearCart,
                            onPayModeChange = vm::setCartPayMode,
                            onDiscountChange = vm::setCartDiscount,
                            onCustomerChange = vm::setCartCustomer,
                            onSplitChange = vm::setCartSplit,
                            onCashTenderedChange = vm::setCartCashTendered,
                            onCheckout = vm::checkoutRetailCart,
                            onOpenAddModel = if (isAdmin) { { vm.openProductEditor(null, defaultCategoryId = "cat_readymade") } } else null,
                            onOpenBarcodeForProduct = { id -> vm.openBarcodePrinter(id) },
                            onScanBarcodeToCart = vm::scanBarcodeToCart,
                            onAddModelWithBarcode = if (isAdmin) { { code -> vm.openProductEditor(null, code, defaultCategoryId = "cat_readymade") } } else null,
                            onLookupBill = vm::lookupAndOpenBill,
                            onViewSaleReceipt = vm::openPosSaleReceipt,
                            onRefundSale = vm::refundRetailSale,
                            onExchangeSale = vm::exchangeRetailSale,
                            onVerifyManagerPin = vm::verifyManagerPin,
                            onDeleteSale = vm::deleteRetailSale
                        )
                        AtelierWorkspace.BESPOKE -> BespokeOrderScreen(
                            draft = bespokeDraft,
                            isVip = vm.isLoyalCustomer(bespokeDraft.customerName, bespokeDraft.mobile),
                            shop = shop,
                            matchedCustomer = remember(bespokeDraft.customerName, bespokeDraft.mobile, customerSummaries) {
                                vm.findCustomerSummaryFor(bespokeDraft.customerName, bespokeDraft.mobile)
                            },
                            staffList = staffList,
                            tailors = tailors,
                            products = products,
                            workTickOptions = workTickOptions,
                            onAddWorkTickOption = vm::addWorkTickOption,
                            garmentClothOptions = garmentClothOptions,
                            bottomClothOptions = bottomClothOptions,
                            shawlClothOptions = shawlClothOptions,
                            onAddGarmentClothOption = vm::addGarmentClothOption,
                            onAddBottomClothOption = vm::addBottomClothOption,
                            onAddShawlClothOption = vm::addShawlClothOption,
                            parseAbayas = vm::parseOrderAbayas,
                            searchPastCustomers = vm::searchPastCustomers,
                            onApplyPastCustomer = vm::applyPastCustomer,
                            onApplyPastPiece = vm::applyPastPieceToCurrentDraft,
                            onUpdateMeta = vm::updateBespokeMeta,
                            onUpdateDiscount = vm::updateBespokeDiscount,
                            onUpdateAbaya = vm::updateAbayaItem,
                            onApplyModel = vm::applyModelToAbaya,
                            onUploadRefPhoto = vm::uploadAbayaRefPhoto,
                            onUploadWorkPhoto = vm::uploadAbayaWorkPhoto,
                            onAddAdditionalPhoto = vm::addAbayaAdditionalPhoto,
                            onRemoveAdditionalPhoto = vm::removeAbayaAdditionalPhoto,
                            onAddModelStroke = vm::addModelSketchStroke,
                            onUndoModelStroke = vm::undoModelSketchStroke,
                            onClearModelStrokes = vm::clearModelSketchStrokes,
                            onAddExtraStroke = vm::addExtraChartStroke,
                            onUndoExtraStroke = vm::undoExtraChartStroke,
                            onClearExtraStrokes = vm::clearExtraChartStrokes,
                            onAddShawlStroke = vm::addShawlChartStroke,
                            onUndoShawlStroke = vm::undoShawlChartStroke,
                            onClearShawlStrokes = vm::clearShawlChartStrokes,
                            onAddAbaya = vm::addAbayaCard,
                            onRemoveAbaya = vm::removeAbayaCard,
                            onOpenCopySizes = vm::openCopySizesPopup,
                            onResetDraft = vm::resetBespokeDraft,
                            onSubmitOrder = vm::submitBespokeOrder,
                            isSubmitting = isSubmittingOrder,
                            showMeasurementErrors = showMeasurementErrors
                        )
                        AtelierWorkspace.ORDERS -> OrdersAndDeliveryScreen(
                            shop = shop,
                            orders = orders,
                            customers = customerSummaries,
                            callLogs = customerCallLogs,
                            weeklyReminders = weeklyReminders,
                            searchQuery = ordersSearch,
                            statusFilter = ordersFilter,
                            canManageBills = isAdmin,
                            parseAbayas = vm::parseOrderAbayas,
                            onSearchChange = vm::updateOrdersSearch,
                            onStatusFilterChange = vm::updateOrdersStatusFilter,
                            onSyncCloud = vm::syncCloudOrders,
                            onNewOrderClick = { vm.navigateTo(AtelierWorkspace.BESPOKE) },
                            onStartOrderForCustomer = vm::startNewOrderForCustomer,
                            onStartOrderWithPiece = vm::startOrderWithAbayaPiece,
                            onOpenPrint = vm::openDocPrintModal,
                            onOpenSettlement = vm::openSettlementModal,
                            onRecordWeeklyReminder = vm::markWeeklyReminderSent,
                            onCallCustomer = vm::recordCustomerCall,
                            onRefundOrder = vm::refundBespokeOrder,
                            onDeleteOrder = vm::deleteBespokeOrder,
                            onLookupBill = vm::lookupAndOpenBill,
                            cancelRequests = pendingCancelRequests,
                            onVerifyManagerPin = vm::verifyManagerPin,
                            onRequestCancelOrder = vm::requestOrderCancel,
                            onCancelOrder = vm::cancelBespokeOrder,
                            onRejectCancelRequest = vm::rejectOrderCancelRequest
                        )
                        AtelierWorkspace.KOT -> CuttingKotScreen(
                            shop = shop,
                            orders = orders,
                            tailors = tailors,
                            kotBanner = kotBanner,
                            canSettleOrders = !isWorkshopRestricted,
                            isTailorOnly = isTailorOnly,
                            activeTailorName = activeStaff?.name.orEmpty(),
                            bgMonitorEnabled = bgMonitorEnabled,
                            onToggleBgMonitor = vm::setBgMonitorEnabled,
                            parseAbayas = vm::parseOrderAbayas,
                            onDismissBanner = vm::dismissKotBanner,
                            onTestBell = vm::testKotBell,
                            onSyncCloud = vm::syncCloudOrders,
                            onAdvanceStatus = vm::advanceOrderStatus,
                            onPrintGatePass = { o -> vm.openDocPrintModal(o, DocPrintTab.KOT) },
                            onReassignTailors = { o, updatedAbayas, notify ->
                                vm.reassignOrderTailors(o, updatedAbayas, notify)
                            },
                            onNotifyTailor = vm::notifyTailorForOrder,
                            onLookupBill = vm::lookupAndOpenBill
                        )
                        AtelierWorkspace.DASHBOARD -> if (isAdmin) {
                            DashboardScreen(
                                shop = shop,
                                orders = orders,
                                retailSales = retailSales,
                                expenses = expenses,
                                products = products,
                                weeklyReminders = weeklyReminders,
                                callLogs = customerCallLogs,
                                appAccessLogs = appAccessLogs,
                                cashSessions = cashSessions,
                                openCashSession = openCashSession,
                                expectedCashForOpenSession = vm.computeExpectedCashForSession(openCashSession),
                                cashBreakdown = vm.getCashSessionBreakdown(openCashSession),
                                parseAbayas = vm::parseOrderAbayas,
                                parseSaleItems = vm::parseSaleItems,
                                onAddModel = { vm.openProductEditor(null) },
                                onEditModel = { p -> vm.openProductEditor(p) },
                                onBarcodeModel = { id -> vm.openBarcodePrinter(id) },
                                onAddExpense = vm::addExpense,
                                onDeleteExpense = vm::deleteExpense,
                                onOpenCashRegister = vm::openCashRegister,
                                onCloseCashRegister = vm::closeCashRegister,
                                onRecordWeeklyReminder = vm::markWeeklyReminderSent,
                                onCallCustomer = vm::recordCustomerCall,
                                onOpenOrder = { o -> vm.openDocPrintModal(o, DocPrintTab.ALL) },
                                onToast = vm::emitToast,
                                cancelRequests = pendingCancelRequests,
                                onApproveCancelOrder = { req, ord ->
                                    vm.cancelBespokeOrder(ord, req.refundAmount, req.reason, null)
                                },
                                onRejectCancelRequest = vm::rejectOrderCancelRequest
                            )
                        }
                        AtelierWorkspace.SETTINGS -> if (isAdmin) {
                            SettingsScreen(
                                shop = shop,
                                staffList = staffList,
                                categories = categories,
                                tailors = tailors,
                                appAccessLogs = appAccessLogs,
                                cloudSyncStatus = cloudSyncStatus,
                                isDarkTheme = isDarkTheme,
                                isGlassStyle = isGlassStyle,
                                bgMonitorEnabled = bgMonitorEnabled,
                                garmentClothOptions = garmentClothOptions,
                                bottomClothOptions = bottomClothOptions,
                                shawlClothOptions = shawlClothOptions,
                                onToggleTheme = vm::setDarkTheme,
                                onToggleGlassStyle = vm::setGlassStyle,
                                onToggleBgMonitor = vm::setBgMonitorEnabled,
                                onAddGarmentClothOption = vm::addGarmentClothOption,
                                onAddBottomClothOption = vm::addBottomClothOption,
                                onAddShawlClothOption = vm::addShawlClothOption,
                                onDeleteGarmentClothOption = vm::deleteGarmentClothOption,
                                onDeleteBottomClothOption = vm::deleteBottomClothOption,
                                onDeleteShawlClothOption = vm::deleteShawlClothOption,
                                onResetClothDefaults = vm::resetClothDefaults,
                                onTestNotification = vm::testKotBell,
                                onSaveShop = vm::saveShopSettings,
                                onSyncNow = vm::syncCloudOrders,
                                onUploadLogo = vm::uploadShopLogo,
                                onRemoveLogo = vm::removeShopLogo,
                                onAddStaff = vm::addStaffMember,
                                onUpdateStaffPin = vm::updateStaffPin,
                                onDeleteStaff = vm::deleteStaff,
                                onAddCategory = { n -> vm.addCategory(n) },
                                onDeleteCategory = vm::deleteCategory,
                                onAddTailor = vm::addTailor,
                                onDeleteTailor = vm::deleteTailor,
                                onBuildExportHtml = vm::buildExportHtmlString,
                                onBuildFullBackupJson = vm::buildFullBackupJsonString,
                                onInspectBackupJson = vm::inspectBackupJson,
                                onRestoreBackupJson = vm::restoreFullBackupJson
                            )
                        }
                    }
                }
            }
            }
        }
    }

    receiptModalSale?.let { (sale, items) ->
        PosReceiptDialog(
            shop = shop,
            sale = sale,
            items = items,
            onDismiss = vm::closePosReceiptModal
        )
    }

    scannedQrBill?.let { qrBill ->
        ScannedQrBillPdfDialog(
            shop = shop,
            bill = qrBill,
            onDismiss = vm::closeScannedQrBill
        )
    }

    if (showGlobalQrScanner) {
        BarcodeScannerDialog(
            cartItems = if (isWorkshopRestricted) emptyList() else cartItems,
            onScanBarcode = { code ->
                if (isWorkshopRestricted) null
                else vm.scanBarcodeToCart(code)
            },
            onLookupBill = { code -> vm.lookupAndOpenBill(code) },
            onAddModelWithBarcode = if (isAdmin) {
                { code ->
                    showGlobalQrScanner = false
                    vm.openProductEditor(null, code, defaultCategoryId = "cat_readymade")
                }
            } else null,
            onProceedToBill = { shouldOpenCart ->
                showGlobalQrScanner = false
                if (!isWorkshopRestricted && shouldOpenCart) {
                    vm.navigateTo(AtelierWorkspace.POS)
                }
            },
            onDismiss = { showGlobalQrScanner = false }
        )
    }

    copySizesIdx?.let { sourceIdx ->
        CopySizesDialog(
            sourceIdx = sourceIdx,
            draft = bespokeDraft,
            onDismiss = vm::closeCopySizesPopup,
            onAddAndCopy = {
                vm.closeCopySizesPopup()
                vm.addAbayaCard(true)
            },
            onApplyCopy = { targets -> vm.applyCopySizes(sourceIdx, targets) }
        )
    }

    docPrintOrder?.let { order ->
        DocPrintCenterDialog(
            shop = shop,
            order = order,
            abayas = vm.parseOrderAbayas(order),
            activeTab = if (isWorkshopRestricted) DocPrintTab.KOT else docPrintTab,
            canViewPrices = !isWorkshopRestricted,
            isTailorOnly = isTailorOnly,
            activeTailorName = activeStaff?.name.orEmpty(),
            onSwitchTab = vm::switchDocPrintTab,
            onDismiss = vm::closeDocPrintModal
        )
    }

    settlementOrder?.let { order ->
        DeliverySettlementDialog(
            order = order,
            onDismiss = vm::closeSettlementModal,
            onConfirm = vm::confirmSettlement
        )
    }

    if (productEditor.isOpen && isAdmin) {
        ProductEditorDialog(
            state = productEditor,
            categories = categories,
            nextModelNumber = { vm.nextModelNumber(productEditor.categoryId) },
            nextBarcodeNumber = vm::nextBarcodeNumber,
            onUpdateState = vm::updateProductEditor,
            onAddCategory = { name -> vm.addCategory(name, selectInEditor = true) },
            onPickPhoto = vm::loadProductEditorPhoto,
            onPickCustomPng = vm::loadCustomPngSketch,
            onSliderChange = vm::regenerateSketchFromDetail,
            onSave = vm::saveProductFromEditor,
            onDismiss = vm::closeProductEditor
        )
    }

    if (barcodePrinter.isOpen && !isWorkshopRestricted) {
        BarcodePrinterDialog(
            shop = shop,
            state = barcodePrinter,
            products = products,
            onUpdate = vm::updateBarcodePrinter,
            onDismiss = vm::closeBarcodePrinter
        )
    }

    if (isIntercomOpen) {
        IntercomDialog(
            activeStaff = activeStaff,
            staffList = staffList,
            calls = intercomCalls,
            staffPhones = staffPhones,
            playingCallId = playingIntercomId,
            onDismiss = vm::closeIntercom,
            onSendCall = vm::sendIntercomCall,
            onSavePhone = vm::saveStaffPhone,
            onTogglePlayAudio = vm::togglePlayIntercomAudio,
            onToast = vm::emitToast
        )
    }

    if (showCustomerDirectoryPopup && !isWorkshopRestricted) {
        CustomerDirectoryPopupDialog(
            customers = customerSummaries,
            callLogs = customerCallLogs,
            startWithPhoneKeypad = customerLookupPhoneFirst,
            onOpenQrScanner = {
                showCustomerDirectoryPopup = false
                showGlobalQrScanner = true
            },
            onCallCustomer = vm::recordCustomerCall,
            onSelectCustomer = { c ->
                selectedGlobalCustomerKey = c.key
            },
            onDismiss = { showCustomerDirectoryPopup = false }
        )
    }

    selectedGlobalCustomerKey?.let { key ->
        val customer = customerSummaries.firstOrNull { it.key == key }
        if (customer != null) {
            CustomerDetailsDialog(
                shop = shop,
                customer = customer,
                callLogs = customerCallLogs,
                onCallCustomer = vm::recordCustomerCall,
                parseAbayas = vm::parseOrderAbayas,
                onDismiss = { selectedGlobalCustomerKey = null },
                onNewOrderForCustomer = { cust ->
                    selectedGlobalCustomerKey = null
                    showCustomerDirectoryPopup = false
                    vm.startNewOrderForCustomer(cust)
                },
                onApplyPieceToOrder = { cust, ab, withModel ->
                    selectedGlobalCustomerKey = null
                    showCustomerDirectoryPopup = false
                    vm.startOrderWithAbayaPiece(cust, ab, withModel)
                },
                onOpenPrint = vm::openDocPrintModal,
                onShareOrderPdf = { orderItem, tab ->
                    AtelierPrintManager.shareBespokePdfToWhatsApp(
                        context = context,
                        shop = shop,
                        order = orderItem,
                        abayas = vm.parseOrderAbayas(orderItem),
                        tab = tab
                    )
                },
                onOpenSettlement = vm::openSettlementModal
            )
        }
    }

    if (showGlobalCashDrawerDialog) {
        CashDrawerActionDialog(
            openSession = openCashSession,
            expectedCash = vm.computeExpectedCashForSession(openCashSession),
            cashBreakdown = vm.getCashSessionBreakdown(openCashSession),
            onDismiss = { showGlobalCashDrawerDialog = false },
            onOpenShift = { amt, notes ->
                vm.openCashRegister(amt, notes)
                showGlobalCashDrawerDialog = false
            },
            onCloseShift = { amt, notes ->
                vm.closeCashRegister(amt, notes)
                showGlobalCashDrawerDialog = false
            }
        )
    }

    if (showLogoutCashDialog && !isWorkshopRestricted) {
        val cashBreakdown = vm.getCashSessionBreakdown(openCashSession)
        val expectedCash = vm.computeExpectedCashForSession(openCashSession)
        LogoutClosingCashDialog(
            staffName = activeStaff?.name ?: "Staff",
            openSession = openCashSession,
            cashBreakdown = cashBreakdown,
            expectedCash = expectedCash,
            onDismiss = { showLogoutCashDialog = false },
            onCloseShiftAndLogout = { amt, notes ->
                showLogoutCashDialog = false
                vm.logoutWithClosingCash(amt, notes)
            },
            onQuickLockOnly = {
                showLogoutCashDialog = false
                vm.openSwitchStaffOverlay()
            }
        )
    }
}

@Composable
private fun WorkspaceIcon(tab: AtelierWorkspace, badgeCount: Int) {
    val icon = when (tab) {
        AtelierWorkspace.POS -> Icons.Default.ShoppingBag
        AtelierWorkspace.BESPOKE -> Icons.Default.ContentCut
        AtelierWorkspace.ORDERS -> Icons.Default.ReceiptLong
        AtelierWorkspace.KOT -> Icons.Default.PointOfSale
        AtelierWorkspace.DASHBOARD -> Icons.Default.Analytics
        AtelierWorkspace.SETTINGS -> Icons.Default.Settings
    }
    if (badgeCount > 0) {
        BadgedBox(badge = { Badge { Text(badgeCount.toString()) } }) {
            Icon(icon, contentDescription = tab.label)
        }
    } else {
        Icon(icon, contentDescription = tab.label)
    }
}

@Composable
private fun AtelierTopHeader(
    shopName: String,
    shopNameAr: String,
    logoPath: String,
    staffName: String,
    staffRole: String,
    staffAvatar: String,
    isDarkTheme: Boolean,
    canViewClients: Boolean,
    canManageCatalog: Boolean,
    canViewDashboard: Boolean,
    canOpenSettings: Boolean,
    canManageCashDrawer: Boolean,
    isCashDrawerOpen: Boolean,
    openCashAmount: Double? = null,
    unreadIntercomCount: Int,
    onToggleTheme: () -> Unit,
    onOpenClients: () -> Unit,
    onOpenIntercom: () -> Unit,
    onOpenCashDrawer: () -> Unit,
    onOpenAddModel: () -> Unit,
    onOpenBarcodes: () -> Unit,
    onOpenDashboard: () -> Unit,
    onOpenSettings: () -> Unit,
    onSwitchStaff: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }

    val isGlass = LocalKifafColors.current.isGlassStyle
    val isDark = LocalKifafColors.current.isDark
    Surface(
        color = if (isGlass) (if (isDark) Color(0xF20A1324) else Color(0xF0112038)) else NavyObsidian,
        shape = if (isGlass) RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp) else RoundedCornerShape(0.dp),
        shadowElevation = if (isGlass) 8.dp else 4.dp,
        modifier = if (isGlass) {
            Modifier
                .fillMaxWidth()
                .liquidGlassRim(
                    cornerRadius = 22.dp,
                    isDark = true,
                    strokeWidth = 1.3.dp
                )
        } else Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(BrandCreamBg)
                            .border(1.5.dp, BurnishedGold, RoundedCornerShape(10.dp))
                            .padding(3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val logoFile = logoPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
                        val fallbackPainter = painterResource(id = R.drawable.kifaf_logo_mark)
                        if (logoFile != null) {
                            AsyncImage(
                                model = logoFile,
                                contentDescription = shopName,
                                placeholder = fallbackPainter,
                                error = fallbackPainter,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Image(
                                painter = fallbackPainter,
                                contentDescription = shopName,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = shopName,
                            color = PureWhite,
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$shopNameAr • $staffName ($staffRole)",
                            color = GoldLight,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (canOpenSettings) {
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("hdr_settings_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings",
                                tint = BurnishedGold
                            )
                        }
                    }
                    if (canViewDashboard) {
                        IconButton(
                            onClick = onOpenDashboard,
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("hdr_reports_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Analytics,
                                contentDescription = "Reports & VAT",
                                tint = GoldLight
                            )
                        }
                    }
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("hdr_theme_toggle_btn")
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = if (isDarkTheme) "Switch to Light Mode" else "Switch to Dark Mode",
                            tint = GoldLight
                        )
                    }
                    IconButton(
                        onClick = onOpenIntercom,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("hdr_intercom_btn")
                    ) {
                        if (unreadIntercomCount > 0) {
                            BadgedBox(badge = { Badge { Text(unreadIntercomCount.toString()) } }) {
                                Icon(Icons.Default.PhoneInTalk, contentDescription = "Atelier Intercom", tint = BurnishedGold)
                            }
                        } else {
                            Icon(Icons.Default.PhoneInTalk, contentDescription = "Atelier Intercom", tint = BurnishedGold)
                        }
                    }

                    if (canManageCashDrawer) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isCashDrawerOpen) EmeraldSuccess.copy(alpha = 0.22f) else GoldDark.copy(alpha = 0.28f),
                            border = BorderStroke(
                                1.dp,
                                if (isCashDrawerOpen) EmeraldSuccess.copy(alpha = 0.7f) else BurnishedGold
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(onClick = onOpenCashDrawer)
                                .testTag("hdr_cash_status_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Payments,
                                    contentDescription = if (isCashDrawerOpen) "Shop Cash Open" else "Enter Opening Balance",
                                    tint = if (isCashDrawerOpen) PureWhite else GoldLight,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (isCashDrawerOpen && openCashAmount != null) {
                                        String.format(java.util.Locale.US, "%.0f", openCashAmount)
                                    } else {
                                        "Open"
                                    },
                                    color = PureWhite,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(GoldDark)
                            .border(1.5.dp, PureWhite.copy(alpha = 0.85f), CircleShape)
                            .clickable(onClick = onSwitchStaff)
                            .testTag("hdr_switch_staff_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(staffAvatar, color = PureWhite, fontWeight = FontWeight.Black, fontSize = 13.sp)
                    }

                    Box {
                        IconButton(
                            onClick = { menuOpen = true },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("hdr_more_menu_btn")
                        ) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More tools", tint = PureWhite)
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            if (canManageCashDrawer) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (isCashDrawerOpen) "Cash Register (Close Shift)"
                                            else "Cash Register (Opening Cash)"
                                        )
                                    },
                                    leadingIcon = { Icon(Icons.Default.Payments, contentDescription = null) },
                                    onClick = { menuOpen = false; onOpenCashDrawer() }
                                )
                            }
                            if (canViewClients) {
                                DropdownMenuItem(
                                    text = { Text("Customer Details & Lookup") },
                                    leadingIcon = { Icon(Icons.Default.Groups, contentDescription = null) },
                                    onClick = { menuOpen = false; onOpenClients() }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(if (isDarkTheme) "Switch to Light Mode" else "Switch to Dark Mode") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                        contentDescription = null
                                    )
                                },
                                onClick = { menuOpen = false; onToggleTheme() }
                            )
                            if (canManageCatalog) {
                                DropdownMenuItem(
                                    text = { Text("Add New Model") },
                                    leadingIcon = { Icon(Icons.Default.AddBox, contentDescription = null) },
                                    onClick = { menuOpen = false; onOpenAddModel() }
                                )
                                DropdownMenuItem(
                                    text = { Text("Print Barcode Tags") },
                                    leadingIcon = { Icon(Icons.Default.QrCode2, contentDescription = null) },
                                    onClick = { menuOpen = false; onOpenBarcodes() }
                                )
                            }
                            if (canViewDashboard) {
                                DropdownMenuItem(
                                    text = { Text("Dashboard & VAT Reports") },
                                    leadingIcon = { Icon(Icons.Default.Analytics, contentDescription = null) },
                                    onClick = { menuOpen = false; onOpenDashboard() }
                                )
                            }
                            if (canOpenSettings) {
                                DropdownMenuItem(
                                    text = { Text("Settings & Staff PINs") },
                                    leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                    onClick = { menuOpen = false; onOpenSettings() }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Switch Staff / Lock") },
                                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                onClick = { menuOpen = false; onSwitchStaff() }
                            )
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BurnishedGold)
                    .padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun BrandStartupLoadingScreen(
    shopName: String,
    shopNameAr: String
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(NavySlate, Color(0xFF090D16))
                )
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.kifaf_logo_mark),
                contentDescription = shopName,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(144.dp)
            )
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = shopName.ifBlank { "AL KAFFAF CLOAKS" },
                color = PureWhite,
                fontWeight = FontWeight.Black,
                fontSize = 20.sp,
                letterSpacing = 1.4.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = shopNameAr.ifBlank { "الكفاف للعباءات" },
                color = GoldLight,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(22.dp))
            CircularProgressIndicator(
                color = BurnishedGold,
                trackColor = NavySlate,
                strokeWidth = 3.dp,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

