package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CategoryEntity
import com.example.data.ProductEntity
import com.example.data.RetailCartItem
import com.example.data.RetailSaleEntity
import com.example.data.ShopSettingsEntity
import com.example.data.StaffEntity
import com.example.ui.components.liquidGlassRim
import com.example.ui.modals.BarcodeScannerDialog
import com.example.ui.modals.ManagerApprovalPinDialog
import com.example.util.UaeDirhamAmountText
import com.example.ui.theme.AmberHighlight
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AtelierBlue
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.CrimsonSoft
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.IvoryPaper
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalKifafColors
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NavyObsidian
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SandBorder
import com.example.ui.theme.SlateBorder
import com.example.util.AtelierPrintManager
import com.example.util.Code39BarcodeView
import com.example.util.QrCodeGenerator
import com.example.util.QrCodeView
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosRegisterScreen(
    isExpandedWidth: Boolean,
    shop: ShopSettingsEntity,
    products: List<ProductEntity>,
    categories: List<CategoryEntity>,
    retailSales: List<RetailSaleEntity>,
    searchQuery: String,
    selectedCategoryId: String,
    cartItems: List<RetailCartItem>,
    cartPayMode: String,
    cartDiscountType: String = com.example.data.DiscountUtils.TYPE_AMT,
    cartDiscountInput: String = "",
    cartCustomerMode: String = "walkin",
    cartCustomerName: String = "",
    cartCustomerPhone: String = "",
    cartSplitCashInput: String = "",
    cartSplitCardInput: String = "",
    cartSplitTransferInput: String = "",
    cartCashTenderedInput: String = "",
    knownCustomers: List<com.example.data.CustomerSummary> = emptyList(),
    canManageBills: Boolean,
    parseSaleItems: (RetailSaleEntity) -> List<RetailCartItem>,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (String) -> Unit,
    onAddCategory: (String) -> Unit = {},
    onAddToCart: (ProductEntity) -> Unit,
    onChangeCartQty: (String, Int) -> Unit,
    onClearCart: () -> Unit,
    onPayModeChange: (String) -> Unit,
    onDiscountChange: (String?, String?) -> Unit = { _, _ -> },
    onCustomerChange: (String?, String?, String?) -> Unit = { _, _, _ -> },
    onSplitChange: (String?, String?, String?) -> Unit = { _, _, _ -> },
    onCashTenderedChange: (String) -> Unit = {},
    onCheckout: () -> Unit,
    onOpenAddModel: (() -> Unit)?,
    onOpenBarcodeForProduct: (String) -> Unit,
    onScanBarcodeToCart: (String) -> ProductEntity?,
    onLookupBill: (String) -> Boolean = { false },
    onAddModelWithBarcode: ((String) -> Unit)? = null,
    onViewSaleReceipt: (RetailSaleEntity) -> Unit,
    onRefundSale: (RetailSaleEntity, String, String?) -> Unit,
    onExchangeSale: (RetailSaleEntity, RetailCartItem, ProductEntity, String, String, String?) -> Unit = { _, _, _, _, _, _ -> },
    onVerifyManagerPin: (String) -> StaffEntity? = { null },
    onDeleteSale: (RetailSaleEntity) -> Unit
) {
    val readyMadeCategories = remember(categories) {
        categories.filter { it.id != "cat_abayas" }
    }
    val filteredProducts = remember(products, searchQuery, selectedCategoryId) {
        val q = searchQuery.trim().lowercase()
        products.filter { p ->
            if (!p.active || p.categoryId == "cat_abayas") return@filter false
            val matchCat = selectedCategoryId == "all" || p.categoryId == selectedCategoryId
            val matchQ = q.isEmpty() ||
                p.name.lowercase().contains(q) ||
                p.modelNumber.lowercase().contains(q) ||
                p.barcode.lowercase().contains(q)
            matchCat && matchQ
        }
    }

    val kc = LocalKifafColors.current
    var showCartSheet by remember { mutableStateOf(false) }
    var showScannerDialog by remember { mutableStateOf(false) }
    var showBillsDialog by remember { mutableStateOf(false) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }
    val cartCount = cartItems.sumOf { it.qty }
    val cartRawGross = kotlin.math.round(cartItems.sumOf { it.price * it.qty } * 100.0) / 100.0
    val cartDiscAmt = com.example.data.DiscountUtils.computeDiscount(
        cartRawGross,
        cartDiscountType,
        cartDiscountInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    )
    val cartGross = kotlin.math.round((cartRawGross - cartDiscAmt).coerceAtLeast(0.0) * 100.0) / 100.0

    Box(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                // Search Bar + Scan Barcode Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        modifier = Modifier
                            .weight(1f)
                            .onPreviewKeyEvent { event ->
                                if (event.type == KeyEventType.KeyUp &&
                                    (event.key == Key.Enter || event.key == Key.NumPadEnter) &&
                                    searchQuery.isNotBlank()
                                ) {
                                    if (onLookupBill(searchQuery) || onScanBarcodeToCart(searchQuery) != null) {
                                        onSearchChange("")
                                    }
                                    true
                                } else {
                                    false
                                }
                            }
                            .testTag("pos_search_input"),
                        placeholder = {
                            Text(
                                "Search Model, Barcode, or Bill #...",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MutedSlate) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear search")
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                if (onLookupBill(searchQuery) || onScanBarcodeToCart(searchQuery) != null) {
                                    onSearchChange("")
                                }
                            }
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = kc.cardBg,
                            unfocusedContainerColor = kc.cardBg,
                            focusedBorderColor = GoldDark,
                            unfocusedBorderColor = kc.slateBorder
                        )
                    )
                    OutlinedButton(
                        onClick = { showBillsDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, kc.slateBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = kc.cardBg,
                            contentColor = kc.textPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("pos_bills_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ReceiptLong,
                            contentDescription = "POS Bills & Refunds",
                            tint = kc.blue,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Bills", fontWeight = FontWeight.Black, fontSize = 12.5.sp, maxLines = 1)
                    }
                    Button(
                        onClick = { showScannerDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NavyObsidian,
                            contentColor = BurnishedGold
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("pos_scan_barcode_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCodeScanner,
                            contentDescription = "Scan Barcode",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Scan", fontWeight = FontWeight.Black, fontSize = 13.sp)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Ready-Made Category Filter Pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoryPill(
                        label = "All Ready-Made",
                        dotColor = null,
                        selected = selectedCategoryId == "all",
                        onClick = { onCategorySelect("all") }
                    )
                    readyMadeCategories.forEach { cat ->
                        CategoryPill(
                            label = cat.name,
                            dotColor = Color(cat.colorHex),
                            selected = selectedCategoryId == cat.id,
                            onClick = { onCategorySelect(cat.id) }
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .height(38.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                newCategoryName = ""
                                showAddCategoryDialog = true
                            }
                            .testTag("pos_add_category_btn"),
                        shape = RoundedCornerShape(999.dp),
                        color = kc.blueSoft,
                        border = BorderStroke(1.dp, kc.blue)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add Category", tint = kc.blue, modifier = Modifier.size(15.dp))
                            Text(
                                text = "Category",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = kc.blue
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (filteredProducts.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = kc.cardBg,
                        border = BorderStroke(1.dp, kc.sandBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.Checkroom, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(36.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("No Ready-Made items found", fontWeight = FontWeight.Bold, color = kc.textPrimary)
                            Text(
                                "Bespoke Abaya models are in Tailoring Orders • POS sells Ready-Made only",
                                fontSize = 11.sp,
                                color = kc.textMuted,
                                textAlign = TextAlign.Center
                            )
                            if (onOpenAddModel != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(onClick = onOpenAddModel) {
                                    Text("Add Ready-Made Item")
                                }
                            }
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 158.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = if (isExpandedWidth) 16.dp else 88.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredProducts, key = { it.id }) { prod ->
                            ProductTileCard(
                                product = prod,
                                onAddToCart = { onAddToCart(prod) },
                                onBarcodeClick = { onOpenBarcodeForProduct(prod.id) }
                            )
                        }
                    }
                }
            }

            if (isExpandedWidth) {
                Surface(
                    modifier = Modifier
                        .width(340.dp)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(16.dp),
                    color = kc.cardBg,
                    border = BorderStroke(1.dp, kc.sandBorder),
                    shadowElevation = 2.dp
                ) {
                    RetailCartPanel(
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
                        knownCustomers = knownCustomers,
                        onChangeQty = onChangeCartQty,
                        onClear = onClearCart,
                        onPayModeChange = onPayModeChange,
                        onDiscountChange = onDiscountChange,
                        onCustomerChange = onCustomerChange,
                        onSplitChange = onSplitChange,
                        onCashTenderedChange = onCashTenderedChange,
                        onCheckout = onCheckout
                    )
                }
            }
        }

        // Compact Floating Cart Summary Bar
        if (!isExpandedWidth) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .clickable { showCartSheet = true }
                    .then(
                        if (kc.isGlassStyle) Modifier.liquidGlassRim(24.dp, isDark = true, goldAccent = true)
                        else Modifier
                    )
                    .testTag("pos_compact_cart_bar"),
                shape = RoundedCornerShape(if (kc.isGlassStyle) 24.dp else 14.dp),
                color = if (kc.isGlassStyle) Color(0xD90F1E38) else NavyObsidian,
                border = if (kc.isGlassStyle) null else BorderStroke(1.5.dp, BurnishedGold),
                shadowElevation = if (kc.isGlassStyle) 12.dp else 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.ShoppingBag, contentDescription = null, tint = BurnishedGold)
                        Column {
                            Text(
                                text = "Retail POS Cart ($cartCount item${if (cartCount == 1) "" else "s"})",
                                color = PureWhite,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "Tap to review & pay",
                                color = GoldLight,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Text(
                        text = String.format(Locale.US, "%.2f AED", cartGross),
                        color = BurnishedGold,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }

    if (showCartSheet && !isExpandedWidth) {
        ModalBottomSheet(
            onDismissRequest = { showCartSheet = false },
            containerColor = kc.modalBg,
            scrimColor = kc.scrimColor,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            tonalElevation = 0.dp
        ) {
            Box(modifier = Modifier.heightIn(min = 380.dp, max = 660.dp)) {
                RetailCartPanel(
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
                    knownCustomers = knownCustomers,
                    onChangeQty = onChangeCartQty,
                    onClear = onClearCart,
                    onPayModeChange = onPayModeChange,
                    onDiscountChange = onDiscountChange,
                    onCustomerChange = onCustomerChange,
                    onSplitChange = onSplitChange,
                    onCashTenderedChange = onCashTenderedChange,
                    onCheckout = {
                        showCartSheet = false
                        onCheckout()
                    }
                )
            }
        }
    }

    if (showScannerDialog) {
        BarcodeScannerDialog(
            cartItems = cartItems,
            onScanBarcode = onScanBarcodeToCart,
            onLookupBill = onLookupBill,
            onAddModelWithBarcode = onAddModelWithBarcode,
            onProceedToBill = { shouldOpenCart ->
                showScannerDialog = false
                if (!isExpandedWidth && shouldOpenCart) {
                    showCartSheet = true
                }
            },
            onDismiss = { showScannerDialog = false }
        )
    }

    if (showBillsDialog) {
        PosBillsHistoryDialog(
            shop = shop,
            retailSales = retailSales,
            products = products,
            canManageBills = canManageBills,
            parseSaleItems = parseSaleItems,
            onLookupBill = onLookupBill,
            onScanBarcodeToCart = onScanBarcodeToCart,
            onViewReceipt = { sale ->
                showBillsDialog = false
                onViewSaleReceipt(sale)
            },
            onRefundSale = onRefundSale,
            onExchangeSale = onExchangeSale,
            onVerifyManagerPin = onVerifyManagerPin,
            onDeleteSale = onDeleteSale,
            onDismiss = { showBillsDialog = false }
        )
    }

    if (showAddCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showAddCategoryDialog = false },
            title = { Text("Add POS Category", fontWeight = FontWeight.Black) },
            text = {
                OutlinedTextField(
                    value = newCategoryName,
                    onValueChange = { newCategoryName = it },
                    label = { Text("Category Name") },
                    placeholder = { Text("e.g. Sheila, Perfume, Tarha...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("pos_new_category_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = newCategoryName.trim()
                        if (trimmed.isNotEmpty()) {
                            onAddCategory(trimmed)
                            showAddCategoryDialog = false
                            newCategoryName = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldDark, contentColor = PureWhite),
                    modifier = Modifier.testTag("pos_confirm_add_category_btn")
                ) {
                    Text("Add Category", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCategoryDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CategoryPill(
    label: String,
    dotColor: Color?,
    selected: Boolean,
    onClick: () -> Unit
) {
    val kc = LocalKifafColors.current
    Surface(
        modifier = Modifier
            .height(38.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = if (selected) kc.amberSoft else kc.cardBg,
        border = BorderStroke(1.dp, if (selected) GoldDark else kc.slateBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) kc.amberOnSoft else kc.textPrimary
            )
        }
    }
}

@Composable
private fun ProductTileCard(
    product: ProductEntity,
    onAddToCart: () -> Unit,
    onBarcodeClick: () -> Unit
) {
    val kc = LocalKifafColors.current
    val cardRadius = if (kc.isGlassStyle) 20.dp else 14.dp
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(cardRadius))
            .clickable(onClick = onAddToCart)
            .then(
                if (kc.isGlassStyle) Modifier.liquidGlassRim(cardRadius, isDark = kc.isDark)
                else Modifier
            )
            .testTag("product_tile_${product.modelNumber}"),
        shape = RoundedCornerShape(cardRadius),
        color = kc.cardBg,
        border = if (kc.isGlassStyle) null else BorderStroke(1.dp, kc.sandBorder),
        shadowElevation = if (kc.isGlassStyle) 6.dp else 1.dp
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .background(kc.subtleBg)
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                val imgFile = product.imagePath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
                if (imgFile != null) {
                    AsyncImage(
                        model = imgFile,
                        contentDescription = product.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Checkroom,
                        contentDescription = product.name,
                        tint = BurnishedGold,
                        modifier = Modifier.size(44.dp)
                    )
                }

                Surface(
                    modifier = Modifier.align(Alignment.TopStart),
                    shape = RoundedCornerShape(6.dp),
                    color = NavyObsidian.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = product.modelNumber,
                        color = GoldLight,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .minimumInteractiveComponentSize()
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onBarcodeClick)
                        .testTag("barcode_btn_${product.modelNumber}"),
                    shape = RoundedCornerShape(8.dp),
                    color = kc.cardBg.copy(alpha = 0.95f),
                    border = BorderStroke(1.dp, kc.slateBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.QrCode2,
                            contentDescription = "Print Barcode",
                            tint = kc.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = kc.sandBorder)
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = product.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = kc.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "BC: ${product.barcode.ifBlank { product.modelNumber }}",
                    fontSize = 10.5.sp,
                    color = kc.textMuted
                )
                Spacer(modifier = Modifier.height(6.dp))
                val inclUnitPrice = kotlin.math.round(product.sellPrice * 1.05 * 100.0) / 100.0
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = String.format(Locale.US, "%.2f AED", inclUnitPrice),
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp,
                            color = kc.goldText
                        )
                        Text(
                            text = "Incl. 5% VAT",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = kc.textMuted
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = kc.elevatedSlateBg
                    ) {
                        Text(
                            text = "Stock: ${product.stock}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = kc.textPrimary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RetailCartPanel(
    cartItems: List<RetailCartItem>,
    cartPayMode: String,
    cartDiscountType: String,
    cartDiscountInput: String,
    cartCustomerMode: String,
    cartCustomerName: String,
    cartCustomerPhone: String,
    cartSplitCashInput: String,
    cartSplitCardInput: String,
    cartSplitTransferInput: String,
    cartCashTenderedInput: String,
    knownCustomers: List<com.example.data.CustomerSummary>,
    onChangeQty: (String, Int) -> Unit,
    onClear: () -> Unit,
    onPayModeChange: (String) -> Unit,
    onDiscountChange: (String?, String?) -> Unit,
    onCustomerChange: (String?, String?, String?) -> Unit,
    onSplitChange: (String?, String?, String?) -> Unit,
    onCashTenderedChange: (String) -> Unit,
    onCheckout: () -> Unit
) {
    val kc = LocalKifafColors.current
    val rawGross = kotlin.math.round(cartItems.sumOf { it.price * it.qty } * 100.0) / 100.0
    val discVal = cartDiscountInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val discAmt = com.example.data.DiscountUtils.computeDiscount(rawGross, cartDiscountType, discVal)
    val gross = kotlin.math.round((rawGross - discAmt).coerceAtLeast(0.0) * 100.0) / 100.0
    val subtotal = kotlin.math.round((gross / 1.05) * 100.0) / 100.0
    val vat = kotlin.math.round((gross - subtotal) * 100.0) / 100.0
    val isSplitMode = cartPayMode.equals(com.example.data.PosPaymentUtils.MODE_SPLIT, ignoreCase = true)
    val splitCashVal = kotlin.math.round((cartSplitCashInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0) * 100.0) / 100.0
    val splitCardVal = kotlin.math.round((cartSplitCardInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0) * 100.0) / 100.0
    val splitTransferVal = kotlin.math.round((cartSplitTransferInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0) * 100.0) / 100.0
    val splitSum = kotlin.math.round((splitCashVal + splitCardVal + splitTransferVal) * 100.0) / 100.0
    val splitRemaining = kotlin.math.round((gross - splitSum) * 100.0) / 100.0
    val cashDue = when {
        isSplitMode -> splitCashVal
        cartPayMode.equals(com.example.data.PosPaymentUtils.MODE_CASH, ignoreCase = true) -> gross
        else -> 0.0
    }
    val cashTenderedVal = kotlin.math.round((cartCashTenderedInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0) * 100.0) / 100.0
    val changeDue = kotlin.math.round((cashTenderedVal - cashDue) * 100.0) / 100.0
    val isNamedCustomer = cartCustomerMode == "named"
    val customerSuggestions = remember(cartCustomerPhone, cartCustomerName, knownCustomers, isNamedCustomer) {
        if (!isNamedCustomer) emptyList()
        else {
            val pq = cartCustomerPhone.filter { it.isDigit() }
            val nq = cartCustomerName.trim().lowercase()
            if (pq.length < 3 && nq.length < 2) emptyList()
            else knownCustomers.filter { c ->
                (pq.length >= 3 && c.normalizedDigits.contains(pq)) ||
                    (nq.length >= 2 && c.name.lowercase().contains(nq))
            }.take(3)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Retail POS Cart (${cartItems.sumOf { it.qty }})", fontWeight = FontWeight.Black, fontSize = 15.sp, color = kc.textPrimary)
            TextButton(onClick = onClear) {
                Text("Clear", color = kc.textMuted, fontWeight = FontWeight.Bold)
            }
        }
        HorizontalDivider(color = kc.sandBorder)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1. Optional Customer Toggle (Walk-in vs Customer Name & Mobile)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = kc.subtleBg,
                border = BorderStroke(1.dp, kc.sandBorder)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("walkin" to "Walk-in (No Name)", "named" to "Customer Bill").forEach { (mKey, mLbl) ->
                            val active = cartCustomerMode == mKey
                            OutlinedButton(
                                onClick = { onCustomerChange(mKey, null, null) },
                                modifier = Modifier.weight(1f).height(38.dp).testTag("pos_customer_mode_$mKey"),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (active) NavyObsidian else kc.cardBg,
                                    contentColor = if (active) GoldLight else kc.textPrimary
                                ),
                                border = BorderStroke(1.dp, if (active) BurnishedGold else kc.slateBorder),
                                contentPadding = PaddingValues(horizontal = 6.dp)
                            ) {
                                Text(mLbl, fontSize = 10.5.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    if (isNamedCustomer) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = cartCustomerPhone,
                                onValueChange = { onCustomerChange(null, null, it) },
                                label = { Text("Mobile #", fontSize = 10.5.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.weight(1f).testTag("pos_customer_phone_input")
                            )
                            OutlinedTextField(
                                value = cartCustomerName,
                                onValueChange = { onCustomerChange(null, it, null) },
                                label = { Text("Customer Name", fontSize = 10.5.sp) },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("pos_customer_name_input")
                            )
                        }
                        if (customerSuggestions.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                customerSuggestions.forEach { cs ->
                                    FilterChip(
                                        selected = false,
                                        onClick = { onCustomerChange("named", cs.name, cs.mobile) },
                                        label = { Text("${cs.name} • ${cs.mobile}", fontSize = 10.sp, maxLines = 1) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Cart Items
            if (cartItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Tap any item to add to cart", color = kc.textMuted, fontSize = 12.5.sp)
                }
            } else {
                cartItems.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = kc.subtleBg,
                        border = BorderStroke(1.dp, kc.sandBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = kc.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${item.modelNumber} • ${String.format(Locale.US, "%.2f", item.price)} AED",
                                    fontSize = 10.5.sp,
                                    color = kc.textMuted
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onChangeQty(item.productId, -1) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "Decrease qty", tint = kc.textPrimary, modifier = Modifier.size(16.dp))
                                }
                                Text("${item.qty}", fontWeight = FontWeight.Black, fontSize = 13.sp, color = kc.textPrimary)
                                IconButton(
                                    onClick = { onChangeCartQtyCompat(onChangeQty, item.productId, 1) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Increase qty", tint = kc.textPrimary, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = kc.sandBorder, modifier = Modifier.padding(vertical = 6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                com.example.data.DiscountUtils.TYPE_AMT to "AED",
                com.example.data.DiscountUtils.TYPE_PCT to "%"
            ).forEach { (dType, dLbl) ->
                val active = cartDiscountType.equals(dType, ignoreCase = true)
                OutlinedButton(
                    onClick = { onDiscountChange(dType, null) },
                    modifier = Modifier.height(40.dp).testTag("pos_discount_type_${dType.lowercase()}"),
                    shape = RoundedCornerShape(9.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (active) BurnishedGold else kc.cardBg,
                        contentColor = if (active) NavyObsidian else kc.textPrimary
                    ),
                    border = BorderStroke(1.dp, if (active) GoldDark else kc.slateBorder),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Text(dLbl, fontSize = 11.5.sp, fontWeight = FontWeight.Black)
                }
            }
            OutlinedTextField(
                value = cartDiscountInput,
                onValueChange = { raw ->
                    val filtered = raw.filter { it.isDigit() || it == '.' }
                    onDiscountChange(null, filtered)
                },
                label = {
                    Text(
                        if (cartDiscountType == com.example.data.DiscountUtils.TYPE_PCT) "Discount %" else "Discount AED",
                        fontSize = 11.sp
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f).testTag("pos_discount_input")
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        if (discAmt > 0.0) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Subtotal", fontSize = 11.5.sp, color = kc.textMuted)
                Text(AtelierPrintManager.formatMoney(rawGross), fontSize = 11.5.sp, color = kc.textMuted)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    com.example.data.DiscountUtils.label(cartDiscountType, discVal),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = kc.crimson
                )
                Text("-${AtelierPrintManager.formatMoney(discAmt)}", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = kc.crimson)
            }
            Spacer(modifier = Modifier.height(2.dp))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Total (Incl. 5% VAT)", fontSize = 15.sp, fontWeight = FontWeight.Black, color = kc.textPrimary)
            Text(AtelierPrintManager.formatMoney(gross), fontSize = 15.sp, fontWeight = FontWeight.Black, color = kc.goldText)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Less Included 5% VAT", fontSize = 11.5.sp, color = kc.crimson)
            Text("-${AtelierPrintManager.formatMoney(vat)}", fontSize = 11.5.sp, color = kc.crimson)
        }
        Spacer(modifier = Modifier.height(2.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Taxable Net (Excl. VAT)", fontSize = 11.5.sp, color = kc.textMuted)
            Text(AtelierPrintManager.formatMoney(subtotal), fontSize = 11.5.sp, color = kc.textMuted)
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            listOf("Cash", "Card", "Transfer", "Split").forEach { mode ->
                val selected = mode == cartPayMode
                OutlinedButton(
                    onClick = { onPayModeChange(mode) },
                    modifier = Modifier.weight(1f).height(38.dp).testTag("pos_pay_mode_${mode.lowercase()}"),
                    shape = RoundedCornerShape(9.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (selected) AtelierBlue else kc.cardBg,
                        contentColor = if (selected) PureWhite else kc.textPrimary
                    ),
                    border = BorderStroke(1.dp, if (selected) AtelierBlue else kc.slateBorder),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    Text(mode, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }

        // Split Payment Breakdown Inputs
        if (isSplitMode) {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = kc.subtleBg,
                border = BorderStroke(1.dp, if (kotlin.math.abs(splitRemaining) <= 0.05) kc.emerald else kc.amber)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Split Payment (Cash + Card + Bank)", fontSize = 10.5.sp, fontWeight = FontWeight.Black, color = kc.textPrimary)
                        Text(
                            if (kotlin.math.abs(splitRemaining) <= 0.05) "Balanced ✓"
                            else if (splitRemaining > 0) "Rem: ${String.format(Locale.US, "%.2f", splitRemaining)}"
                            else "Over: ${String.format(Locale.US, "%.2f", -splitRemaining)}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = if (kotlin.math.abs(splitRemaining) <= 0.05) kc.emerald else kc.crimson
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        OutlinedTextField(
                            value = cartSplitCashInput,
                            onValueChange = { raw ->
                                val clean = raw.filter { it.isDigit() || it == '.' }
                                val cVal = clean.toDoubleOrNull() ?: 0.0
                                val rem = kotlin.math.round((gross - cVal - splitTransferVal).coerceAtLeast(0.0) * 100.0) / 100.0
                                onSplitChange(clean, if (gross > 0.0) String.format(Locale.US, "%.2f", rem) else null, null)
                            },
                            label = { Text("Cash", fontSize = 10.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f).testTag("pos_split_cash_input")
                        )
                        OutlinedTextField(
                            value = cartSplitCardInput,
                            onValueChange = { raw ->
                                val clean = raw.filter { it.isDigit() || it == '.' }
                                val cardV = clean.toDoubleOrNull() ?: 0.0
                                val rem = kotlin.math.round((gross - cardV - splitTransferVal).coerceAtLeast(0.0) * 100.0) / 100.0
                                onSplitChange(if (gross > 0.0) String.format(Locale.US, "%.2f", rem) else null, clean, null)
                            },
                            label = { Text("Card", fontSize = 10.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f).testTag("pos_split_card_input")
                        )
                        OutlinedTextField(
                            value = cartSplitTransferInput,
                            onValueChange = { raw ->
                                val clean = raw.filter { it.isDigit() || it == '.' }
                                onSplitChange(null, null, clean)
                            },
                            label = { Text("Bank", fontSize = 10.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f).testTag("pos_split_transfer_input")
                        )
                    }
                }
            }
        }

        // Cash Tendered & Change Return Calculator (shown for Cash or Split with Cash > 0)
        if (cashDue > 0.0) {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = kc.subtleBg,
                border = BorderStroke(
                    1.dp,
                    when {
                        cashTenderedVal <= 0.0 -> kc.sandBorder
                        changeDue >= -0.009 -> kc.emerald
                        else -> kc.crimson
                    }
                )
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = cartCashTenderedInput,
                            onValueChange = { raw -> onCashTenderedChange(raw.filter { it.isDigit() || it == '.' }) },
                            label = { Text("Cash Received (Due ${String.format(Locale.US, "%.2f", cashDue)})", fontSize = 10.sp) },
                            placeholder = { Text("e.g. 500", fontSize = 11.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f).testTag("pos_cash_received_input")
                        )
                        if (cashTenderedVal > 0.0) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (changeDue >= -0.009) kc.emeraldSoft else kc.crimsonSoft
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    horizontalAlignment = Alignment.End
                                ) {
                                    Text(
                                        if (changeDue >= -0.009) "CHANGE" else "SHORT",
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (changeDue >= -0.009) kc.emerald else kc.crimson
                                    )
                                    Text(
                                        "${String.format(Locale.US, "%.2f", kotlin.math.abs(changeDue))}",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (changeDue >= -0.009) kc.emerald else kc.crimson
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        listOf("Exact" to cashDue, "50" to 50.0, "100" to 100.0, "200" to 200.0, "500" to 500.0, "1000" to 1000.0).forEach { (lbl, amt) ->
                            val chipVal = if (lbl == "Exact") String.format(Locale.US, "%.2f", amt) else lbl
                            Surface(
                                shape = RoundedCornerShape(7.dp),
                                color = kc.cardBg,
                                border = BorderStroke(1.dp, kc.slateBorder),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { onCashTenderedChange(chipVal) }
                                    .testTag("pos_quick_cash_$lbl")
                            ) {
                                Text(
                                    if (lbl == "Exact") "Exact" else "$lbl AED",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = kc.textPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = onCheckout,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("pos_checkout_button"),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = PureWhite)
        ) {
            Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Pay & Print 80mm Receipt", fontWeight = FontWeight.Bold)
        }
    }
}

private fun onChangeCartQtyCompat(cb: (String, Int) -> Unit, id: String, delta: Int) = cb(id, delta)

@Composable
fun PosReceiptDialog(
    shop: ShopSettingsEntity,
    sale: RetailSaleEntity,
    items: List<RetailCartItem>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val kc = LocalKifafColors.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp),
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
                    Text("80mm POS Tax Receipt", fontWeight = FontWeight.Black, fontSize = 15.sp, color = kc.textPrimary)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Clear, contentDescription = "Close receipt", tint = kc.textPrimary)
                    }
                }
                HorizontalDivider(color = kc.sandBorder)

                val isSaleRefunded = sale.status.equals("Refunded", ignoreCase = true)
                Surface(color = PureWhite, contentColor = NavyObsidian) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 420.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp)
                    ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val receiptLogoFile = shop.logoPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
                        if (receiptLogoFile != null) {
                            AsyncImage(
                                model = receiptLogoFile,
                                contentDescription = shop.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.height(118.dp).widthIn(max = 230.dp)
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.al_kaffaf_bill_logo),
                                contentDescription = shop.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.height(118.dp).widthIn(max = 230.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(shop.name, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Black, fontSize = 18.sp)
                        Text(shop.nameAr, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("${shop.address} | TRN: ${shop.trn}", fontSize = 10.sp, textAlign = TextAlign.Center, color = MutedSlate)
                        val onlineLine = shop.onlineLine()
                        if (onlineLine.isNotEmpty()) {
                            Text(onlineLine, fontSize = 9.5.sp, textAlign = TextAlign.Center, color = MutedSlate)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("TAX INVOICE", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Black, fontSize = 12.sp)
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Text("Receipt: ${sale.receiptNo}", fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("Bill Date: ${AtelierPrintManager.formatDateTime(sale.dateIso, sale.createdAtMillis)}", fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    val custDisplay = com.example.data.PosPaymentUtils.customerDisplayLabel(sale)
                    if (custDisplay.isNotEmpty()) {
                        Text("Customer: $custDisplay", fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    val payDisplay = if (com.example.data.PosPaymentUtils.isSplit(sale)) {
                        com.example.data.PosPaymentUtils.breakdownLabel(sale)
                    } else sale.paymentMode
                    Text("Cashier: ${sale.staff}  |  Pay: $payDisplay", fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    items.forEach { it ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                            Text("[${it.modelNumber}] ${it.name}", modifier = Modifier.weight(1f), fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                            Text("x${it.qty}", modifier = Modifier.width(30.dp), textAlign = TextAlign.Center, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                            Text(String.format(Locale.US, "%.2f", it.price * it.qty), fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    if (sale.discountAmount > 0.0) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Subtotal:", fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                            UaeDirhamAmountText(amount = sale.grossTotal + sale.discountAmount, color = NavyObsidian, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                com.example.data.DiscountUtils.label(sale.discountType, sale.discountValue) + ":",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = CrimsonError
                            )
                            UaeDirhamAmountText(amount = sale.discountAmount, prefix = "-", color = CrimsonError, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Taxable Net (Excl. VAT):", fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                        UaeDirhamAmountText(amount = sale.subtotal, color = NavyObsidian, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Incl. UAE 5% VAT:", fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                        UaeDirhamAmountText(amount = sale.vat, color = NavyObsidian, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("TOTAL (INCL. VAT):", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = 14.sp)
                        UaeDirhamAmountText(amount = sale.grossTotal, color = NavyObsidian, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = 14.sp)
                    }
                    if (com.example.data.PosPaymentUtils.isSplit(sale)) {
                        Spacer(modifier = Modifier.height(4.dp))
                        com.example.data.PosPaymentUtils.breakdownParts(sale).forEach { (lbl, amt) ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Paid ($lbl):", fontFamily = FontFamily.Monospace, fontSize = 10.5.sp, color = MutedSlate)
                                UaeDirhamAmountText(amount = amt, color = NavyObsidian, fontFamily = FontFamily.Monospace, fontSize = 10.5.sp)
                            }
                        }
                    }
                    if (sale.cashTendered > 0.0) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Cash Received:", fontFamily = FontFamily.Monospace, fontSize = 10.5.sp, color = MutedSlate)
                            UaeDirhamAmountText(amount = sale.cashTendered, color = NavyObsidian, fontFamily = FontFamily.Monospace, fontSize = 10.5.sp)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Change Returned:", fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.Black, color = EmeraldSuccess)
                            UaeDirhamAmountText(amount = sale.changeDue, color = EmeraldSuccess, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = 11.sp)
                        }
                    }
                    if (isSaleRefunded) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CrimsonSoft,
                            border = BorderStroke(1.dp, CrimsonError),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                UaeDirhamAmountText(
                                    amount = sale.refundAmount.takeIf { it > 0 } ?: sale.grossTotal,
                                    prefix = "CANCELLED & REFUNDED: ",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.5.sp,
                                    color = CrimsonError
                                )
                                if (!sale.refundReason.isNullOrBlank()) {
                                    Text("Reason: ${sale.refundReason}", fontSize = 10.5.sp, color = CrimsonError)
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = SlateBorder)
                    Spacer(modifier = Modifier.height(8.dp))
                    val posQrUrl = remember(sale.receiptNo, sale.grossTotal, sale.status, shop.name) {
                        QrCodeGenerator.buildPosBillQrUrl(shop, sale, items)
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Code39BarcodeView(
                            code = sale.receiptNo,
                            modifier = Modifier
                                .fillMaxWidth(0.84f)
                                .height(34.dp)
                                .testTag("pos_receipt_barcode")
                        )
                        Text(
                            sale.receiptNo,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        QrCodeView(
                            content = posQrUrl,
                            modifier = Modifier
                                .size(78.dp)
                                .border(1.dp, SlateBorder, RoundedCornerShape(4.dp))
                                .padding(3.dp)
                                .testTag("pos_receipt_pdf_qr")
                        )
                        Text(
                            "Scan QR for Digital Bill PDF",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = MutedSlate
                        )
                    }
                    }
                    if (isSaleRefunded) {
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
                                    "CANCELLED & REFUNDED",
                                    color = CrimsonError,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 13.sp,
                                    letterSpacing = 1.sp,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    "ملغي ومسترد",
                                    color = CrimsonError,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    AtelierPrintManager.formatDateTime(sale.refundedDateIso ?: sale.dateIso, sale.createdAtMillis),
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
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(kc.subtleBg)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { AtelierPrintManager.printPosReceipt(context, shop, sale, items) },
                            colors = ButtonDefaults.buttonColors(containerColor = AtelierBlue),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("pos_print_receipt_button")
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Print 80mm", fontSize = 12.5.sp, fontWeight = FontWeight.Black, maxLines = 1)
                        }
                        Button(
                            onClick = {
                                AtelierPrintManager.sharePosReceiptPdfToWhatsApp(
                                    context,
                                    shop,
                                    sale,
                                    items
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("pos_whatsapp_pdf_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("WhatsApp PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                AtelierPrintManager.viewPosReceiptPdf(context, shop, sale, items)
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
                                .testTag("pos_receipt_view_pdf_btn")
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("View PDF", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onDismiss,
                            border = BorderStroke(1.dp, kc.slateBorder),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.weight(0.8f).height(42.dp)
                        ) {
                            Text("Close", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PosBillsHistoryDialog(
    shop: ShopSettingsEntity,
    retailSales: List<RetailSaleEntity>,
    products: List<ProductEntity> = emptyList(),
    canManageBills: Boolean,
    parseSaleItems: (RetailSaleEntity) -> List<RetailCartItem>,
    onLookupBill: (String) -> Boolean = { false },
    onScanBarcodeToCart: (String) -> ProductEntity? = { null },
    onViewReceipt: (RetailSaleEntity) -> Unit,
    onRefundSale: (RetailSaleEntity, String, String?) -> Unit,
    onExchangeSale: (RetailSaleEntity, RetailCartItem, ProductEntity, String, String, String?) -> Unit = { _, _, _, _, _, _ -> },
    onVerifyManagerPin: (String) -> StaffEntity? = { null },
    onDeleteSale: (RetailSaleEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val kc = LocalKifafColors.current
    var query by remember { mutableStateOf("") }
    var showBillsScanner by remember { mutableStateOf(false) }
    var saleToRefund by remember { mutableStateOf<RetailSaleEntity?>(null) }
    var refundReason by remember { mutableStateOf("") }
    var saleToExchange by remember { mutableStateOf<RetailSaleEntity?>(null) }
    var saleToDelete by remember { mutableStateOf<RetailSaleEntity?>(null) }
    var pendingApprovalTitle by remember { mutableStateOf("") }
    var pendingApprovalSubtitle by remember { mutableStateOf("") }
    var pendingApprovalAction by remember { mutableStateOf<((String) -> Unit)?>(null) }

    val filteredSales = remember(retailSales, query) {
        val q = query.trim().lowercase()
        val utcTz = java.util.TimeZone.getTimeZone("UTC")
        fun parseSaleIso(iso: String?): Long {
            val raw = iso?.trim().orEmpty()
            if (raw.isEmpty()) return 0L
            if (raw.endsWith("Z", ignoreCase = true) || raw.endsWith("+00:00")) {
                val cleanUtc = raw.removeSuffix("Z").removeSuffix("z").removeSuffix("+00:00")
                for (p in listOf("yyyy-MM-dd'T'HH:mm:ss.SSS", "yyyy-MM-dd'T'HH:mm:ss")) {
                    val t = runCatching {
                        java.text.SimpleDateFormat(p, java.util.Locale.US).apply {
                            timeZone = utcTz
                            isLenient = false
                        }.parse(cleanUtc.take(p.replace("'", "").length))?.time
                    }.getOrNull()
                    if (t != null) return t
                }
            }
            for (p in listOf("yyyy-MM-dd'T'HH:mm:ss.SSSXXX", "yyyy-MM-dd'T'HH:mm:ssXXX", "yyyy-MM-dd HH:mm:ssXXX")) {
                val t = runCatching {
                    java.text.SimpleDateFormat(p, java.util.Locale.US).apply { isLenient = false }.parse(raw)?.time
                }.getOrNull()
                if (t != null) return t
            }
            for (p in listOf("yyyy-MM-dd'T'HH:mm:ss.SSS", "yyyy-MM-dd'T'HH:mm:ss", "yyyy-MM-dd HH:mm:ss", "yyyy/MM/dd HH:mm:ss", "dd/MM/yyyy HH:mm:ss", "yyyy-MM-dd")) {
                val clean = if (p == "yyyy-MM-dd") raw.take(10) else raw.take(p.replace("'", "").length)
                val t = runCatching {
                    java.text.SimpleDateFormat(p, java.util.Locale.US).apply { isLenient = false }.parse(clean)?.time
                }.getOrNull()
                if (t != null) return t
            }
            return 0L
        }
        fun sortEpoch(sale: RetailSaleEntity): Long {
            val isoMs = parseSaleIso(sale.dateIso)
            val createdMs = sale.createdAtMillis
            return when {
                isoMs > 0L && createdMs > 0L && kotlin.math.abs(isoMs - createdMs) < 60_000L -> createdMs
                isoMs > 0L -> isoMs
                else -> createdMs
            }
        }
        retailSales
            .filter { sale ->
                if (q.isEmpty()) return@filter true
                val itemsText = parseSaleItems(sale).joinToString(" ") { "${it.modelNumber} ${it.name}" }.lowercase()
                sale.receiptNo.lowercase().contains(q) ||
                    sale.staff.lowercase().contains(q) ||
                    sale.paymentMode.lowercase().contains(q) ||
                    sale.customerName.lowercase().contains(q) ||
                    sale.customerPhone.lowercase().contains(q) ||
                    sale.status.lowercase().contains(q) ||
                    itemsText.contains(q)
            }
            .sortedWith(
                compareByDescending<RetailSaleEntity> { sortEpoch(it) }
                    .thenByDescending { it.createdAtMillis }
                    .thenByDescending { it.dateIso }
                    .thenByDescending { it.receiptNo }
            )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 500.dp)
                .heightIn(max = 660.dp),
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
                        Text(
                            "POS Retail Bills (${retailSales.size})",
                            fontWeight = FontWeight.Black,
                            fontSize = 15.5.sp,
                            color = BurnishedGold
                        )
                        Text(
                            "View receipts, process refunds, or delete bills",
                            fontSize = 11.sp,
                            color = GoldLight
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Clear, contentDescription = "Close", tint = PureWhite)
                    }
                }

                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("Search Receipt #, Staff, Model...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            trailingIcon = {
                                if (query.isNotEmpty()) {
                                    IconButton(onClick = { query = "" }) {
                                        Icon(Icons.Default.Clear, contentDescription = "Clear")
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    if (onLookupBill(query)) query = ""
                                }
                            ),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("pos_bills_search_input")
                        )
                        Button(
                            onClick = { showBillsScanner = true },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NavyObsidian,
                                contentColor = BurnishedGold
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.height(52.dp).testTag("pos_bills_scan_btn")
                        ) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan Bill Barcode", modifier = Modifier.size(19.dp))
                        }
                    }

                    if (filteredSales.isEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = kc.subtleBg,
                            border = BorderStroke(1.dp, kc.sandBorder)
                        ) {
                            Text(
                                "No POS bills recorded yet.",
                                color = kc.textMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 460.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filteredSales, key = { it.receiptNo }) { sale ->
                                val isRefunded = sale.status.equals("Refunded", ignoreCase = true)
                                val saleItems = parseSaleItems(sale)
                                val summaryText = saleItems.joinToString(", ") { "${it.modelNumber} x${it.qty}" }
                                    .ifBlank { "Retail items" }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = kc.subtleBg,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isRefunded) kc.crimson.copy(alpha = 0.6f) else kc.sandBorder
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    "${sale.receiptNo} • ${AtelierPrintManager.formatMoney(sale.grossTotal)}",
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 13.5.sp,
                                                    color = kc.textPrimary
                                                )
                                                Text(
                                                    "${AtelierPrintManager.formatDateTime(sale.dateIso, sale.createdAtMillis)} • ${com.example.data.PosPaymentUtils.shortModeBadge(sale)} • ${sale.staff}",
                                                    fontSize = 10.5.sp,
                                                    color = kc.textMuted
                                                )
                                                val saleCust = com.example.data.PosPaymentUtils.customerDisplayLabel(sale)
                                                if (saleCust.isNotEmpty()) {
                                                    Text(
                                                        "Customer: $saleCust",
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = kc.goldText
                                                    )
                                                }
                                                if (sale.cashTendered > 0.0) {
                                                    Text(
                                                        "Cash Recv: ${AtelierPrintManager.formatMoney(sale.cashTendered)} • Change: ${AtelierPrintManager.formatMoney(sale.changeDue)}",
                                                        fontSize = 10.sp,
                                                        color = kc.emerald,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = if (isRefunded) kc.crimsonSoft else kc.emeraldSoft
                                            ) {
                                                Text(
                                                    text = if (isRefunded) "CANCELLED & REFUNDED" else "PAID",
                                                    color = if (isRefunded) kc.crimson else kc.emerald,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Black,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }

                                        Text(
                                            text = summaryText,
                                            fontSize = 11.sp,
                                            color = kc.textPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (isRefunded && !sale.refundReason.isNullOrBlank()) {
                                            Text(
                                                text = "Refund Reason: ${sale.refundReason}",
                                                fontSize = 10.5.sp,
                                                color = kc.crimson,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = { onViewReceipt(sale) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier.height(34.dp)
                                            ) {
                                                Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Receipt", fontSize = 11.sp)
                                            }
                                            Button(
                                                onClick = {
                                                    AtelierPrintManager.sharePosReceiptPdfToWhatsApp(
                                                        context,
                                                        shop,
                                                        sale,
                                                        saleItems
                                                    )
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier.height(34.dp)
                                            ) {
                                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("WhatsApp PDF", fontSize = 11.sp)
                                            }
                                            if (!isRefunded) {
                                                OutlinedButton(
                                                    onClick = { saleToExchange = sale },
                                                    border = BorderStroke(1.dp, AtelierBlue),
                                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = kc.blue),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                    modifier = Modifier.heightIn(min = 48.dp).testTag("exchange_pos_${sale.receiptNo}")
                                                ) {
                                                    Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Exchange", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                }
                                                OutlinedButton(
                                                    onClick = {
                                                        refundReason = ""
                                                        saleToRefund = sale
                                                    },
                                                    border = BorderStroke(1.dp, AmberHighlight),
                                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AmberHighlight),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                    modifier = Modifier.heightIn(min = 48.dp).testTag("refund_pos_${sale.receiptNo}")
                                                ) {
                                                    Icon(Icons.Default.Undo, contentDescription = null, modifier = Modifier.size(14.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Refund", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                            if (canManageBills) {
                                                OutlinedButton(
                                                    onClick = { saleToDelete = sale },
                                                    border = BorderStroke(1.dp, CrimsonError),
                                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                    modifier = Modifier.heightIn(min = 48.dp).testTag("delete_pos_${sale.receiptNo}")
                                                ) {
                                                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(14.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Delete", fontSize = 11.sp, fontWeight = FontWeight.Bold)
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

    if (showBillsScanner) {
        BarcodeScannerDialog(
            cartItems = emptyList(),
            onScanBarcode = onScanBarcodeToCart,
            onLookupBill = { code ->
                val found = onLookupBill(code)
                if (found) {
                    showBillsScanner = false
                    onDismiss()
                }
                found
            },
            onAddModelWithBarcode = null,
            onProceedToBill = { showBillsScanner = false },
            onDismiss = { showBillsScanner = false }
        )
    }

    saleToRefund?.let { target ->
        AlertDialog(
            onDismissRequest = { saleToRefund = null },
            title = { Text("Refund POS Bill ${target.receiptNo}?", fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (canManageBills) {
                            "Refunds ${AtelierPrintManager.formatMoney(target.grossTotal)}, restores item stock quantities, excludes the bill from active sales & VAT totals, and syncs to Google Sheets."
                        } else {
                            "Refunds ${AtelierPrintManager.formatMoney(target.grossTotal)} and restores stock. Owner / Manager PIN approval will be required next."
                        },
                        fontSize = 12.sp
                    )
                    OutlinedTextField(
                        value = refundReason,
                        onValueChange = { refundReason = it },
                        label = { Text("Reason (Optional)") },
                        placeholder = { Text("e.g. Returned by customer") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("pos_refund_reason_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val r = refundReason.trim()
                        saleToRefund = null
                        if (canManageBills) {
                            onRefundSale(target, r, null)
                        } else {
                            pendingApprovalTitle = "Manager Approval: Refund ${target.receiptNo}"
                            pendingApprovalSubtitle = "Enter an Owner / Manager PIN to approve refunding ${AtelierPrintManager.formatMoney(target.grossTotal)}."
                            pendingApprovalAction = { approverName ->
                                onRefundSale(target, r, approverName)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("confirm_refund_pos_btn")
                ) {
                    Text(if (canManageBills) "Confirm Refund" else "Request PIN Approval", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { saleToRefund = null }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
            }
        )
    }

    saleToExchange?.let { target ->
        val items = parseSaleItems(target)
        val readyProducts = remember(products) {
            products.filter { it.active && it.categoryId != "cat_abayas" }
        }
        ExchangePosDialog(
            sale = target,
            saleItems = items,
            replacementProducts = readyProducts,
            vatRate = 5.0,
            requiresManagerPin = !canManageBills,
            onDismiss = { saleToExchange = null },
            onConfirm = { returnedItem, replacementProduct, paymentMode, reason ->
                saleToExchange = null
                if (canManageBills) {
                    onExchangeSale(target, returnedItem, replacementProduct, paymentMode, reason, null)
                } else {
                    pendingApprovalTitle = "Manager Approval: Exchange ${target.receiptNo}"
                    pendingApprovalSubtitle = "Enter an Owner / Manager PIN to approve exchanging ${returnedItem.modelNumber} → ${replacementProduct.modelNumber}."
                    pendingApprovalAction = { approverName ->
                        onExchangeSale(target, returnedItem, replacementProduct, paymentMode, reason, approverName)
                    }
                }
            }
        )
    }

    pendingApprovalAction?.let { action ->
        ManagerApprovalPinDialog(
            title = pendingApprovalTitle,
            subtitle = pendingApprovalSubtitle,
            onVerifyPin = onVerifyManagerPin,
            onApproved = { approverName ->
                pendingApprovalAction = null
                action(approverName)
            },
            onDismiss = { pendingApprovalAction = null }
        )
    }

    saleToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { saleToDelete = null },
            title = { Text("Delete POS Bill ${target.receiptNo}?", fontWeight = FontWeight.Black) },
            text = {
                Text("This permanently deletes receipt ${target.receiptNo} (${AtelierPrintManager.formatMoney(target.grossTotal)}) from this phone and Google Sheets sync. This cannot be undone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        saleToDelete = null
                        onDeleteSale(target)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonError),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("confirm_delete_pos_btn")
                ) {
                    Text("Delete Bill", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { saleToDelete = null }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExchangePosDialog(
    sale: RetailSaleEntity,
    saleItems: List<RetailCartItem>,
    replacementProducts: List<ProductEntity>,
    vatRate: Double,
    requiresManagerPin: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (RetailCartItem, ProductEntity, String, String) -> Unit
) {
    val kc = LocalKifafColors.current
    var selectedReturn by remember(sale.receiptNo) { mutableStateOf(saleItems.firstOrNull()) }
    var searchRepl by remember { mutableStateOf("") }
    var selectedReplacement by remember(replacementProducts) { mutableStateOf<ProductEntity?>(null) }
    var paymentMode by remember { mutableStateOf("Cash") }
    var reason by remember { mutableStateOf("") }

    val filteredRepl = remember(replacementProducts, searchRepl) {
        val q = searchRepl.trim().lowercase()
        replacementProducts.filter { p ->
            q.isEmpty() ||
                p.modelNumber.lowercase().contains(q) ||
                p.name.lowercase().contains(q) ||
                p.barcode.lowercase().contains(q)
        }
    }

    val qty = (selectedReturn?.qty ?: 1).coerceAtLeast(1)
    val returnGross = (selectedReturn?.price ?: 0.0) * qty
    val replacementGross = (selectedReplacement?.sellPrice ?: 0.0) * qty
    val diff = replacementGross - returnGross

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 480.dp).heightIn(max = 680.dp),
            shape = RoundedCornerShape(16.dp),
            color = kc.modalBg,
            border = if (kc.isGlassStyle) BorderStroke(1.2.dp, kc.sandBorder) else null
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().background(NavyObsidian).padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Exchange Bill ${sale.receiptNo}",
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            color = BurnishedGold
                        )
                        Text(
                            if (requiresManagerPin) "Requires Owner / Manager PIN approval" else "Restores returned stock & issues replacement bill",
                            fontSize = 11.sp,
                            color = GoldLight
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Clear, contentDescription = "Close", tint = PureWhite)
                    }
                }

                Column(
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("1. Returned Item", fontWeight = FontWeight.Black, fontSize = 12.5.sp, color = kc.textPrimary)
                    if (saleItems.isEmpty()) {
                        Text("No line items found on this receipt.", fontSize = 12.sp, color = CrimsonError)
                    } else {
                        saleItems.forEach { item ->
                            val selected = selectedReturn?.productId == item.productId && selectedReturn?.modelNumber == item.modelNumber
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) kc.blueSoft else kc.subtleBg,
                                border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) AtelierBlue else kc.sandBorder),
                                modifier = Modifier.fillMaxWidth().clickable { selectedReturn = item }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${item.modelNumber} • ${item.name}", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = kc.textPrimary)
                                        Text("Qty ${item.qty}", fontSize = 11.sp, color = kc.textMuted)
                                    }
                                    UaeDirhamAmountText(amount = item.price, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = kc.textPrimary)
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = kc.sandBorder)
                    Text("2. Replacement Ready-Made Product", fontWeight = FontWeight.Black, fontSize = 12.5.sp, color = kc.textPrimary)
                    OutlinedTextField(
                        value = searchRepl,
                        onValueChange = { searchRepl = it },
                        placeholder = { Text("Search model, name, or barcode...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("exchange_search_product")
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 170.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (filteredRepl.isEmpty()) {
                            Text("No matching ready-made products.", fontSize = 12.sp, color = kc.textMuted)
                        } else {
                            filteredRepl.take(30).forEach { prod ->
                                val selected = selectedReplacement?.id == prod.id
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) kc.emeraldSoft else kc.subtleBg,
                                    border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) kc.emerald else kc.sandBorder),
                                    modifier = Modifier.fillMaxWidth().clickable { selectedReplacement = prod }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${prod.modelNumber} • ${prod.name}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = kc.textPrimary)
                                            Text("Stock: ${prod.stock}", fontSize = 10.5.sp, color = if (prod.stock > 0) kc.emerald else CrimsonError)
                                        }
                                        UaeDirhamAmountText(amount = prod.sellPrice, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = kc.textPrimary)
                                    }
                                }
                            }
                        }
                    }

                    if (selectedReturn != null && selectedReplacement != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = kc.amberSoft,
                            border = BorderStroke(1.2.dp, BurnishedGold)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Original (incl. ${vatRate.toInt()}% VAT)", fontSize = 11.5.sp, color = kc.textPrimary)
                                    UaeDirhamAmountText(amount = returnGross, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = kc.textPrimary)
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Replacement (incl. ${vatRate.toInt()}% VAT)", fontSize = 11.5.sp, color = kc.textPrimary)
                                    UaeDirhamAmountText(amount = replacementGross, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = kc.textPrimary)
                                }
                                HorizontalDivider(color = BurnishedGold.copy(alpha = 0.5f))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    val label = when {
                                        diff > 0.01 -> "Collect Difference"
                                        diff < -0.01 -> "Refund Difference"
                                        else -> "Even Exchange"
                                    }
                                    Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Black, color = kc.goldText)
                                    UaeDirhamAmountText(
                                        amount = kotlin.math.abs(diff),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (diff > 0.01) kc.emerald else if (diff < -0.01) CrimsonError else kc.goldText
                                    )
                                }
                            }
                        }
                    }

                    Text("3. Settlement Mode", fontWeight = FontWeight.Black, fontSize = 12.5.sp, color = kc.textPrimary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Cash", "Card", "Bank").forEach { mode ->
                            val selected = paymentMode == mode
                            OutlinedButton(
                                onClick = { paymentMode = mode },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (selected) NavyObsidian else kc.subtleBg,
                                    contentColor = if (selected) BurnishedGold else kc.textPrimary
                                ),
                                border = BorderStroke(1.dp, if (selected) BurnishedGold else kc.slateBorder),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(mode, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Reason (Optional)") },
                        placeholder = { Text("e.g. Size / color exchange") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("exchange_reason_input")
                    )
                }

                HorizontalDivider(color = kc.sandBorder)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text("Cancel", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            val ret = selectedReturn ?: return@Button
                            val rep = selectedReplacement ?: return@Button
                            onConfirm(ret, rep, paymentMode, reason.trim())
                        },
                        enabled = selectedReturn != null && selectedReplacement != null,
                        colors = ButtonDefaults.buttonColors(containerColor = AtelierBlue),
                        modifier = Modifier.weight(1.4f).heightIn(min = 48.dp).testTag("confirm_exchange_pos_btn")
                    ) {
                        Text(
                            if (requiresManagerPin) "Request PIN Approval" else "Confirm Exchange",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
