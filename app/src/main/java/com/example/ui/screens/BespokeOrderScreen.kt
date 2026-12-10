package com.example.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.data.BespokeAbayaItem
import com.example.data.CustomerProfile
import com.example.data.ProductEntity
import com.example.data.StaffEntity
import com.example.data.TailorEntity
import com.example.ui.AbayaCardDraft
import com.example.ui.BespokeDraftState
import com.example.ui.theme.AmberHighlight
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AtelierBlue
import com.example.ui.theme.AtelierBlueSoft
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonError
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
import com.example.util.CanvasStroke
import java.io.File
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BespokeOrderScreen(
    draft: BespokeDraftState,
    isVip: Boolean,
    staffList: List<StaffEntity>,
    tailors: List<TailorEntity>,
    products: List<ProductEntity>,
    searchPastCustomers: (String) -> List<CustomerProfile>,
    onApplyPastCustomer: (CustomerProfile) -> Unit,
    onUpdateMeta: (customerName: String?, mobile: String?, staffName: String?, deliveryDate: String?, advancePaid: String?) -> Unit,
    onUpdateAbaya: (Int, (BespokeAbayaItem) -> BespokeAbayaItem) -> Unit,
    onApplyModel: (Int, ProductEntity) -> Unit,
    onUploadRefPhoto: (Int, Uri) -> Unit,
    onAddModelStroke: (Int, CanvasStroke) -> Unit,
    onClearModelStrokes: (Int) -> Unit,
    onAddExtraStroke: (Int, CanvasStroke) -> Unit,
    onClearExtraStrokes: (Int) -> Unit,
    onAddAbaya: (copyFromFirst: Boolean) -> Unit,
    onRemoveAbaya: (Int) -> Unit,
    onOpenCopySizes: (Int) -> Unit,
    onResetDraft: () -> Unit,
    onSubmitOrder: () -> Unit
) {
    var lookupTerm by remember { mutableStateOf("") }
    val lookupMatches = remember(lookupTerm) { searchPastCustomers(lookupTerm) }

    val netTotal = draft.abayas.sumOf { it.item.price }
    val vatTotal = netTotal * 0.05
    val grossTotal = netTotal + vatTotal
    val advance = draft.advancePaidInput.toDoubleOrNull() ?: 0.0
    val balanceDue = (grossTotal - advance).coerceAtLeast(0.0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Banner
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = NavyObsidian,
            border = BorderStroke(1.5.dp, BurnishedGold)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.ContentCut, contentDescription = null, tint = BurnishedGold)
                        Text(
                            text = "New Bespoke Order",
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp,
                            color = BurnishedGold
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = BurnishedGold.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, BurnishedGold)
                        ) {
                            Text(
                                text = "#${draft.invoiceNo}",
                                color = GoldLight,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (isVip) {
                            Surface(shape = RoundedCornerShape(999.dp), color = AmberSoft) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Default.Star, contentDescription = null, tint = AmberHighlight, modifier = Modifier.size(12.dp))
                                    Text("Loyal VIP", fontSize = 10.sp, fontWeight = FontWeight.Black, color = Color(0xFF92400E))
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onOpenCopySizes(0) },
                        border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy Sizes", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onResetDraft,
                        border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reset Form", fontSize = 12.sp)
                    }
                }
            }
        }

        // Client Lookup Card
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = AmberSoft,
            border = BorderStroke(1.dp, BurnishedGold)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "CLIENT LOOKUP (AUTO-FILLS CUSTOMER & 7 UAE MEASUREMENTS)",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF92400E)
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = lookupTerm,
                    onValueChange = { lookupTerm = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Type client mobile, name, or invoice #...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (lookupTerm.isNotEmpty()) {
                            IconButton(onClick = { lookupTerm = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear lookup")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp)
                )
                if (lookupMatches.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = PureWhite,
                        border = BorderStroke(1.dp, SlateBorder)
                    ) {
                        Column {
                            lookupMatches.forEach { profile ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onApplyPastCustomer(profile)
                                            lookupTerm = ""
                                        }
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${profile.name} (${profile.mobile})", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                        Text("Last Inv: #${profile.lastInvoiceNo} • ${AtelierPrintManager.formatMoney(profile.totalSpend)}", fontSize = 10.5.sp, color = MutedSlate)
                                    }
                                    Surface(shape = RoundedCornerShape(999.dp), color = AtelierBlueSoft) {
                                        Text(
                                            "Auto-Fill",
                                            color = AtelierBlue,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                HorizontalDivider(color = SandBorder)
                            }
                        }
                    }
                }
            }
        }

        // Customer Metadata Card
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = PureWhite,
            border = BorderStroke(1.dp, SandBorder)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = draft.customerName,
                        onValueChange = { onUpdateMeta(it, null, null, null, null) },
                        label = { Text("Customer Name *") },
                        placeholder = { Text("e.g. Sheikha Mariam") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("bespoke_customer_name")
                    )
                    OutlinedTextField(
                        value = draft.mobile,
                        onValueChange = { onUpdateMeta(null, it, null, null, null) },
                        label = { Text("WhatsApp / Mobile *") },
                        placeholder = { Text("050 123 4567") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("bespoke_customer_phone")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    var staffMenuOpen by remember { mutableStateOf(false) }
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = draft.staffName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Stylist / Staff") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { staffMenuOpen = true }
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable { staffMenuOpen = true }
                        )
                        DropdownMenu(expanded = staffMenuOpen, onDismissRequest = { staffMenuOpen = false }) {
                            staffList.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text(st.name) },
                                    onClick = {
                                        onUpdateMeta(null, null, st.name, null, null)
                                        staffMenuOpen = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = draft.deliveryDate,
                        onValueChange = { onUpdateMeta(null, null, null, it, null) },
                        label = { Text("Due Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Dynamic Abaya Cards
        draft.abayas.forEachIndexed { idx, cardDraft ->
            BespokeAbayaCard(
                index = idx,
                totalCards = draft.abayas.size,
                cardDraft = cardDraft,
                tailors = tailors,
                products = products,
                onUpdate = { onUpdateAbaya(idx, it) },
                onApplyModel = { onApplyModel(idx, it) },
                onUploadRefPhoto = { onUploadRefPhoto(idx, it) },
                onAddModelStroke = { onAddModelStroke(idx, it) },
                onClearModelStrokes = { onClearModelStrokes(idx) },
                onAddExtraStroke = { onAddExtraStroke(idx, it) },
                onClearExtraStrokes = { onClearExtraStrokes(idx) },
                onCopySizes = { onOpenCopySizes(idx) },
                onRemove = { onRemoveAbaya(idx) }
            )
        }

        // Add Abaya Actions
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { onAddAbaya(false) },
                border = BorderStroke(1.dp, GoldDark),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = GoldDark, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add Blank Abaya", color = GoldDark, fontSize = 12.sp)
            }
            Button(
                onClick = { onAddAbaya(true) },
                colors = ButtonDefaults.buttonColors(containerColor = GoldDark, contentColor = PureWhite),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add & Copy #1 Sizes", fontSize = 12.sp)
            }
        }

        // Order Financial Summary & Confirm
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = PureWhite,
            border = BorderStroke(2.dp, BurnishedGold)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SummaryStatBox("Net Total", AtelierPrintManager.formatMoney(netTotal), NavyObsidian, Modifier.weight(1f))
                    SummaryStatBox("UAE 5% VAT", AtelierPrintManager.formatMoney(vatTotal), MutedSlate, Modifier.weight(1f))
                    SummaryStatBox("Gross Total", AtelierPrintManager.formatMoney(grossTotal), AtelierBlue, Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = draft.advancePaidInput,
                        onValueChange = { onUpdateMeta(null, null, null, null, it) },
                        label = { Text("Advance Paid (AED)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryStatBox(
                        label = "Balance Due",
                        value = AtelierPrintManager.formatMoney(balanceDue),
                        valueColor = if (balanceDue > 0) CrimsonError else EmeraldSuccess,
                        modifier = Modifier.weight(1f)
                    )
                }

                Button(
                    onClick = onSubmitOrder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("bespoke_submit_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = PureWhite)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save & Confirm Order (Notify KOT & Print)", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun SummaryStatBox(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = IvoryPaper,
        border = BorderStroke(1.dp, SandBorder)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label.uppercase(), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = MutedSlate)
            Spacer(modifier = Modifier.height(2.dp))
            Text(value, fontSize = 13.sp, fontWeight = FontWeight.Black, color = valueColor)
        }
    }
}

@Composable
private fun BespokeAbayaCard(
    index: Int,
    totalCards: Int,
    cardDraft: AbayaCardDraft,
    tailors: List<TailorEntity>,
    products: List<ProductEntity>,
    onUpdate: ((BespokeAbayaItem) -> BespokeAbayaItem) -> Unit,
    onApplyModel: (ProductEntity) -> Unit,
    onUploadRefPhoto: (Uri) -> Unit,
    onAddModelStroke: (CanvasStroke) -> Unit,
    onClearModelStrokes: () -> Unit,
    onAddExtraStroke: (CanvasStroke) -> Unit,
    onClearExtraStrokes: () -> Unit,
    onCopySizes: () -> Unit,
    onRemove: () -> Unit
) {
    val ab = cardDraft.item
    var modelMenuOpen by remember { mutableStateOf(false) }
    var tailorMenuOpen by remember { mutableStateOf(false) }
    var sheilaLenOpen by remember { mutableStateOf(false) }
    var sheilaWidOpen by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onUploadRefPhoto(uri)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = PureWhite,
        border = BorderStroke(1.5.dp, SlateBorder)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Card Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(shape = RoundedCornerShape(999.dp), color = AtelierBlueSoft) {
                        Text(
                            "Abaya #${index + 1}",
                            color = AtelierBlue,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(shape = RoundedCornerShape(999.dp), color = AmberSoft, border = BorderStroke(1.dp, BurnishedGold)) {
                        Text(
                            ab.modelNumber,
                            color = GoldDark,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (totalCards > 1) {
                        TextButton(onClick = onCopySizes, contentPadding = PaddingValues(horizontal = 8.dp)) {
                            Text("Copy Sizes", fontSize = 11.5.sp)
                        }
                        IconButton(onClick = onRemove) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove Abaya", tint = CrimsonError)
                        }
                    }
                }
            }

            // Model Quick-Load Selector
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = AtelierBlueSoft,
                border = BorderStroke(1.dp, Color(0xFFBFDBFE))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { modelMenuOpen = true }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("AUTO-LOAD MODEL (PHOTO, SKETCH & PRICE)", fontSize = 10.sp, fontWeight = FontWeight.Black, color = AtelierBlue)
                        Text(
                            ab.selectedModelLabel.ifBlank { "Tap to pick model from catalog..." },
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = NavyObsidian
                        )
                    }
                    Text("Pick ▾", fontWeight = FontWeight.Bold, color = AtelierBlue, fontSize = 12.sp)
                }
                DropdownMenu(expanded = modelMenuOpen, onDismissRequest = { modelMenuOpen = false }) {
                    products.forEach { prod ->
                        DropdownMenuItem(
                            text = { Text("${prod.modelNumber} — ${prod.name} (${String.format(Locale.US, "%.0f", prod.sellPrice)} AED)") },
                            onClick = {
                                onApplyModel(prod)
                                modelMenuOpen = false
                            }
                        )
                    }
                }
            }

            // Basic Fields
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = ab.modelNumber,
                    onValueChange = { v -> onUpdate { it.copy(modelNumber = v.uppercase()) } },
                    label = { Text("Model #") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = ab.fabric,
                    onValueChange = { v -> onUpdate { it.copy(fabric = v) } },
                    label = { Text("Abaya / Fabric") },
                    singleLine = true,
                    modifier = Modifier.weight(1.5f)
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                var priceText by remember(cardDraft.localId, ab.price) {
                    mutableStateOf(if (ab.price == ab.price.toInt().toDouble()) ab.price.toInt().toString() else ab.price.toString())
                }
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { v ->
                        priceText = v
                        onUpdate { it.copy(price = v.toDoubleOrNull() ?: 0.0) }
                    },
                    label = { Text("Price (Excl. VAT)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )

                Box(modifier = Modifier.weight(1.4f)) {
                    OutlinedTextField(
                        value = ab.assignedTailor,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Tailor (${ab.tailorPieceRate.toInt()} AED)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(modifier = Modifier.matchParentSize().clickable { tailorMenuOpen = true })
                    DropdownMenu(expanded = tailorMenuOpen, onDismissRequest = { tailorMenuOpen = false }) {
                        tailors.forEach { t ->
                            DropdownMenuItem(
                                text = { Text("${t.name} (${t.rate.toInt()} AED)") },
                                onClick = {
                                    onUpdate { it.copy(assignedTailor = t.name, tailorPieceRate = t.rate) }
                                    tailorMenuOpen = false
                                }
                            )
                        }
                    }
                }
            }

            // 7 UAE Measurements Grid
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = IvoryPaper,
                border = BorderStroke(1.dp, SandBorder)
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "7 UAE MEASUREMENTS (المقاسات السبعة — INCHES)",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Black,
                        color = AtelierBlue
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MeasureField("1. Len", ab.m.length, Modifier.weight(1f)) { v -> onUpdate { it.copy(m = it.m.copy(length = v)) } }
                        MeasureField("2. Chest", ab.m.chest, Modifier.weight(1f)) { v -> onUpdate { it.copy(m = it.m.copy(chest = v)) } }
                        MeasureField("3. Waist", ab.m.waist, Modifier.weight(1f)) { v -> onUpdate { it.copy(m = it.m.copy(waist = v)) } }
                        MeasureField("4. Hip", ab.m.hip, Modifier.weight(1f)) { v -> onUpdate { it.copy(m = it.m.copy(hip = v)) } }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MeasureField("5. Sleeve", ab.m.sleeve, Modifier.weight(1f)) { v -> onUpdate { it.copy(m = it.m.copy(sleeve = v)) } }
                        MeasureField("6. Armhole", ab.m.armhole, Modifier.weight(1f)) { v -> onUpdate { it.copy(m = it.m.copy(armhole = v)) } }
                        MeasureField("7. Neck/Sh", ab.m.neckShoulder, Modifier.weight(1f)) { v -> onUpdate { it.copy(m = it.m.copy(neckShoulder = v)) } }
                    }
                }
            }

            // Sheila & Notes
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = ab.sheilaLength,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Sheila Length") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(modifier = Modifier.matchParentSize().clickable { sheilaLenOpen = true })
                    DropdownMenu(expanded = sheilaLenOpen, onDismissRequest = { sheilaLenOpen = false }) {
                        listOf("2.5m", "2.25m", "2.0m").forEach { opt ->
                            DropdownMenuItem(
                                text = { Text(opt) },
                                onClick = {
                                    onUpdate { it.copy(sheilaLength = opt) }
                                    sheilaLenOpen = false
                                }
                            )
                        }
                    }
                }
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = ab.sheilaWidth,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Sheila Width") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(modifier = Modifier.matchParentSize().clickable { sheilaWidOpen = true })
                    DropdownMenu(expanded = sheilaWidOpen, onDismissRequest = { sheilaWidOpen = false }) {
                        listOf("28\"", "22\"", "30\"").forEach { opt ->
                            DropdownMenuItem(
                                text = { Text(opt) },
                                onClick = {
                                    onUpdate { it.copy(sheilaWidth = opt) }
                                    sheilaWidOpen = false
                                }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = ab.notes,
                onValueChange = { v -> onUpdate { it.copy(notes = v) } },
                label = { Text("Tailoring Notes") },
                placeholder = { Text("Snap buttons, French cuffs, crystal trim...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // 3 Visuals: Reference Photo + Interactive Model PNG Sketch + Extra Drawing Chart
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // 1. Model Photo
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = IvoryPaper,
                    border = BorderStroke(1.dp, SandBorder)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("1. Model Photo", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(PureWhite)
                                    .border(1.dp, SlateBorder, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                val file = ab.photoPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
                                if (file != null) {
                                    AsyncImage(
                                        model = file,
                                        contentDescription = "Model Photo",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(Icons.Default.Image, contentDescription = null, tint = MutedSlate)
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                ) {
                                    Text("Upload Photo", fontSize = 12.sp)
                                }
                                if (ab.photoPath.isNotBlank()) {
                                    TextButton(onClick = { onUpdate { it.copy(photoPath = "") } }) {
                                        Text("Clear Photo", color = CrimsonError, fontSize = 11.5.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Interactive Model PNG Sketch + 3. Extra Drawing Chart
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InteractiveSketchPad(
                        title = "2. Model PNG Sketch",
                        baseSketchPath = ab.modelSketchPath,
                        strokes = cardDraft.modelSketchStrokes,
                        drawAbayaGuide = false,
                        defaultColorArgb = 0xFFDC2626,
                        onAddStroke = onAddModelStroke,
                        onClearStrokes = onClearModelStrokes,
                        modifier = Modifier.weight(1f)
                    )
                    InteractiveSketchPad(
                        title = "3. Extra Drawing Chart",
                        baseSketchPath = null,
                        strokes = cardDraft.extraChartStrokes,
                        drawAbayaGuide = true,
                        defaultColorArgb = 0xFF0F172A,
                        onAddStroke = onAddExtraStroke,
                        onClearStrokes = onClearExtraStrokes,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun MeasureField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, fontSize = 10.sp, maxLines = 1) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier
    )
}

@Composable
private fun InteractiveSketchPad(
    title: String,
    baseSketchPath: String?,
    strokes: List<CanvasStroke>,
    drawAbayaGuide: Boolean,
    defaultColorArgb: Long,
    onAddStroke: (CanvasStroke) -> Unit,
    onClearStrokes: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTool by remember { mutableStateOf(if (defaultColorArgb == 0xFFDC2626L) "red" else "black") }
    val activePoints = remember { mutableStateListOf<Pair<Float, Float>>() }

    val baseBitmap = remember(baseSketchPath) {
        if (!baseSketchPath.isNullOrBlank() && File(baseSketchPath).exists()) {
            BitmapFactory.decodeFile(baseSketchPath)?.asImageBitmap()
        } else null
    }

    val activeColor = when (selectedTool) {
        "red" -> 0xFFDC2626L
        "gold" -> 0xFFB45309L
        "eraser" -> 0xFFFFFFFFL
        else -> 0xFF0F172AL
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = if (drawAbayaGuide) AmberSoft else IvoryPaper,
        border = BorderStroke(1.dp, if (drawAbayaGuide) BurnishedGold else SandBorder)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = NavyObsidian)
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(PureWhite)
                    .border(1.dp, SlateBorder, RoundedCornerShape(8.dp))
                    .pointerInput(selectedTool) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                activePoints.clear()
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                activePoints.add((offset.x / w).coerceIn(0f, 1f) to (offset.y / h).coerceIn(0f, 1f))
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                activePoints.add(
                                    (change.position.x / w).coerceIn(0f, 1f) to (change.position.y / h).coerceIn(0f, 1f)
                                )
                            },
                            onDragEnd = {
                                if (activePoints.isNotEmpty()) {
                                    onAddStroke(
                                        CanvasStroke(
                                            points = activePoints.toList(),
                                            colorArgb = activeColor,
                                            strokeWidth = if (selectedTool == "eraser") 14f else 4f,
                                            isEraser = selectedTool == "eraser"
                                        )
                                    )
                                    activePoints.clear()
                                }
                            },
                            onDragCancel = { activePoints.clear() }
                        )
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (drawAbayaGuide) {
                        val w = size.width
                        val h = size.height
                        val outline = Path().apply {
                            moveTo(w * 0.41f, h * 0.08f)
                            quadraticTo(w * 0.50f, h * 0.14f, w * 0.59f, h * 0.08f)
                            lineTo(w * 0.72f, h * 0.14f)
                            lineTo(w * 0.87f, h * 0.54f)
                            lineTo(w * 0.76f, h * 0.57f)
                            lineTo(w * 0.69f, h * 0.37f)
                            lineTo(w * 0.73f, h * 0.92f)
                            lineTo(w * 0.27f, h * 0.92f)
                            lineTo(w * 0.31f, h * 0.37f)
                            lineTo(w * 0.24f, h * 0.57f)
                            lineTo(w * 0.13f, h * 0.54f)
                            lineTo(w * 0.28f, h * 0.14f)
                            close()
                        }
                        drawPath(outline, color = Color(0xFF94A3B8), style = Stroke(width = 3f))
                        drawLine(
                            color = Color(0xFFCBD5E1),
                            start = Offset(w * 0.50f, h * 0.12f),
                            end = Offset(w * 0.50f, h * 0.92f),
                            strokeWidth = 2f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                        )
                    }

                    if (baseBitmap != null) {
                        val s = min(
                            (size.width - 12f) / baseBitmap.width,
                            (size.height - 12f) / baseBitmap.height
                        )
                        val dw = (baseBitmap.width * s).roundToInt()
                        val dh = (baseBitmap.height * s).roundToInt()
                        val ox = ((size.width - dw) / 2f).roundToInt()
                        val oy = ((size.height - dh) / 2f).roundToInt()
                        drawImage(
                            image = baseBitmap,
                            dstOffset = IntOffset(ox, oy),
                            dstSize = IntSize(dw, dh)
                        )
                    }

                    fun drawStroke(pts: List<Pair<Float, Float>>, colorArgb: Long, width: Float) {
                        if (pts.isEmpty()) return
                        val path = Path().apply {
                            moveTo(pts.first().first * size.width, pts.first().second * size.height)
                            for (i in 1 until pts.size) {
                                lineTo(pts[i].first * size.width, pts[i].second * size.height)
                            }
                        }
                        drawPath(
                            path = path,
                            color = Color(colorArgb),
                            style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }

                    strokes.forEach { s ->
                        drawStroke(s.points, if (s.isEraser) 0xFFFFFFFFL else s.colorArgb, s.strokeWidth)
                    }
                    if (activePoints.isNotEmpty()) {
                        drawStroke(activePoints, activeColor, if (selectedTool == "eraser") 14f else 4f)
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ToolChip("R", Color(0xFFDC2626), selectedTool == "red") { selectedTool = "red" }
                    ToolChip("B", Color(0xFF0F172A), selectedTool == "black") { selectedTool = "black" }
                    ToolChip("G", Color(0xFFB45309), selectedTool == "gold") { selectedTool = "gold" }
                    ToolChip("E", MutedSlate, selectedTool == "eraser") { selectedTool = "eraser" }
                }
                TextButton(onClick = onClearStrokes, contentPadding = PaddingValues(horizontal = 6.dp)) {
                    Text("Clear", fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun ToolChip(label: String, color: Color, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(6.dp),
        color = if (selected) color else PureWhite,
        border = BorderStroke(1.5.dp, color)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, fontSize = 10.sp, fontWeight = FontWeight.Black, color = if (selected) PureWhite else color)
        }
    }
}

@Composable
fun CopySizesDialog(
    sourceIdx: Int,
    draft: BespokeDraftState,
    onDismiss: () -> Unit,
    onAddAndCopy: () -> Unit,
    onApplyCopy: (List<Int>) -> Unit
) {
    val src = draft.abayas.getOrNull(sourceIdx)?.item ?: return
    val targetIndices = remember(draft.abayas.size, sourceIdx) {
        mutableStateListOf<Int>().apply {
            draft.abayas.indices.filter { it != sourceIdx }.forEach { add(it) }
        }
    }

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
                        .background(IvoryPaper)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Copy UAE Measurements & Sheila", fontWeight = FontWeight.Black, fontSize = 14.5.sp)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Clear, contentDescription = "Close") }
                }
                HorizontalDivider(color = SandBorder)

                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (draft.abayas.size < 2) {
                        Text(
                            "You currently have 1 Abaya in this order. Add Abaya #2 and copy all 7 UAE measurements & Sheila sizes from Abaya #1?",
                            fontSize = 13.sp,
                            color = NavyObsidian
                        )
                    } else {
                        Text(
                            "Copy 7 UAE Measurements (Len ${src.m.length}, Chest ${src.m.chest}, Waist ${src.m.waist}, Hip ${src.m.hip}) & Sheila (${src.sheilaLength} × ${src.sheilaWidth}) from Abaya #${sourceIdx + 1} to:",
                            fontSize = 12.5.sp
                        )
                        draft.abayas.forEachIndexed { idx, card ->
                            if (idx != sourceIdx) {
                                val checked = idx in targetIndices
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(IvoryPaper)
                                        .clickable {
                                            if (checked) targetIndices.remove(idx) else targetIndices.add(idx)
                                        }
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = {
                                            if (it) targetIndices.add(idx) else targetIndices.remove(idx)
                                        }
                                    )
                                    Text("Abaya #${idx + 1} (${card.item.modelNumber})", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                }
                            }
                        }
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
                    if (draft.abayas.size < 2) {
                        Button(onClick = onAddAndCopy, colors = ButtonDefaults.buttonColors(containerColor = AtelierBlue)) {
                            Text("Add & Copy Sizes")
                        }
                    } else {
                        Button(
                            onClick = { onApplyCopy(targetIndices.toList()) },
                            colors = ButtonDefaults.buttonColors(containerColor = AtelierBlue)
                        ) {
                            Text("Copy Sizes Now")
                        }
                    }
                }
            }
        }
    }
}
