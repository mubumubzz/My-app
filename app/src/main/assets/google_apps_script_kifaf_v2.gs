/**
 * ============================================================================
 * KIFAF COUTURE — Multi-Tab Google Sheets Cloud Sync Script (v2.0)
 * ============================================================================
 * Separate auto-formatted tabs:
 *   1. Orders            (Bespoke orders — updated in place, no duplicates)
 *   2. Customers         (Auto-computed customer details, spend, VIP & balance)
 *   3. Monthly Income    (Auto-computed monthly cash/card/bank, expenses & profit)
 *   4. POS Sales         (Retail POS receipts)
 *   5. Products          (Inventory items, models, stock, prices & thumbnails)
 *   6. Categories        (Model & product categories)
 *   7. Staff             (Staff accounts, roles & 4-digit PINs)
 *   8. Tailors           (Tailors & piece rates)
 *   9. Expenses          (Daily expenses with VAT & payment mode)
 *  10. Cash Sessions     (Opening & closing cash drawer balance log)
 *  11. Call Logs         (Linked customer call history from all phones)
 *  12. App Access        (Last opened staff/device audit trail)
 *  13. Intercom          (Workshop alerts & replies)
 *  14. Settings & Cloths (Shop profile, next order # & cloth option lists)
 *  15. _SyncEvents       (Full append-only event & deletion tombstone log)
 *
 * SETUP:
 *   1. Open your Google Sheet -> Extensions -> Apps Script
 *   2. Replace everything in Code.gs with this script and click Save
 *   3. (Optional once) Select function `migrateLegacySheet` -> click Run
 *      to copy all old single-sheet rows into the new separate tabs!
 *   4. Deploy -> Manage deployments -> Edit (or New deployment -> Web app)
 *      - Execute as: Me
 *      - Who has access: Anyone
 *      - Click Deploy (keep same Web App URL if updating existing deployment)
 * ============================================================================
 */

var TABS = {
  ORDERS: 'Orders',
  CUSTOMERS: 'Customers',
  MONTHLY: 'Monthly Income',
  POS: 'POS Sales',
  PRODUCTS: 'Products',
  CATEGORIES: 'Categories',
  STAFF: 'Staff',
  TAILORS: 'Tailors',
  EXPENSES: 'Expenses',
  CASH: 'Cash Sessions',
  CALLS: 'Call Logs',
  ACCESS: 'App Access',
  INTERCOM: 'Intercom',
  SETTINGS: 'Settings & Cloths',
  EVENTS: '_SyncEvents'
};

var HEADERS = {
  'Orders': [
    'Invoice No', 'Order Date', 'Customer Name', 'Mobile', 'Delivery Date',
    'Models', 'Pieces', 'Net Total', 'VAT (5%)', 'Gross Total',
    'Advance Paid', 'Balance Due', 'Status', 'Advance Mode', 'Delivered Date',
    'Delivery Payment Mode', 'Refund Amount', 'Refund Reason', 'Staff',
    'Details Summary', 'CreatedAtMillis', 'AbayasJSON'
  ],
  'Customers': [
    'Customer Name', 'Mobile', 'VIP Tier', 'Total Orders', 'Total Spend (AED)',
    'Total Paid (AED)', 'Balance Due (AED)', 'Ready', 'In Progress', 'Delivered',
    'Last Invoice', 'Last Order Date', 'Last Measurements'
  ],
  'Monthly Income': [
    'Month (YYYY-MM)', 'Bespoke Orders', 'Bespoke Sales (AED)', 'POS Bills',
    'POS Sales (AED)', 'Cash Inflow (AED)', 'Card Inflow (AED)', 'Bank Inflow (AED)',
    'Total Income (AED)', 'Expenses Count', 'Total Expenses (AED)',
    'Refunds (AED)', 'Net Profit (AED)', 'Net Cash Flow (AED)'
  ],
  'POS Sales': [
    'Receipt No', 'Date', 'Staff', 'Payment Mode', 'Subtotal', 'VAT (5%)',
    'Gross Total', 'Status', 'Refund Amount', 'Refund Reason', 'Refunded Date',
    'Items Summary', 'ItemsJSON'
  ],
  'Products': [
    'ID', 'Model Number', 'Barcode', 'Name', 'Fabric', 'Category ID',
    'Sell Price', 'Buy Cost', 'VAT %', 'Stock', 'Active', 'UpdatedAtMillis',
    'ImageB64', 'SketchB64'
  ],
  'Categories': ['ID', 'Name', 'Color Hex', 'UpdatedAtMillis'],
  'Staff': ['ID', 'Name', 'Role', 'Role Label', 'PIN', 'Avatar', 'UpdatedAtMillis'],
  'Tailors': ['ID', 'Name', 'Piece Rate (AED)', 'UpdatedAtMillis'],
  'Expenses': [
    'ID', 'Date', 'Title', 'Category', 'Amount', 'VAT Amount',
    'Payment Mode', 'Staff', 'Notes'
  ],
  'Cash Sessions': [
    'ID', 'Date', 'Staff Name', 'Device', 'Opening Cash', 'Closing Cash',
    'Expected Cash', 'Difference', 'Status', 'Notes', 'OpenedAtMillis', 'ClosedAtMillis'
  ],
  'Call Logs': ['ID', 'Date/Time', 'Customer Name', 'Mobile', 'Invoice No', 'Called By', 'CalledAtMillis'],
  'App Access': ['ID', 'Date/Time', 'Staff Name', 'Role', 'Device', 'OpenedAtMillis'],
  'Intercom': ['ID', 'Date', 'Sender', 'Sender Role', 'Target', 'Target Role', 'Message', 'Order Ref', 'Is Reply', 'CreatedAtMillis', 'AudioB64'],
  'Settings & Cloths': ['Key', 'Value', 'UpdatedAtMillis'],
  '_SyncEvents': ['Timestamp', 'Type', 'RefID', 'PayloadJSON']
};

function onOpen() {
  try {
    SpreadsheetApp.getUi()
      .createMenu('KIFAF Sync')
      .addItem('Setup All Tabs', 'setupAllTabs')
      .addItem('Rebuild Customers & Monthly Income', 'rebuildDerivedTabs')
      .addItem('Migrate Old Single Sheet Rows', 'migrateLegacySheet')
      .addToUi();
  } catch (e) {}
}

function safeCell(val) {
  if (val === null || val === undefined) return '';
  var s = typeof val === 'string' ? val : String(val);
  if (s.length > 48000) return '';
  return s;
}

function num(val, fallback) {
  if (val === null || val === undefined || val === '') return fallback || 0;
  var n = Number(String(val).replace(/,/g, '').trim());
  return isNaN(n) ? (fallback || 0) : n;
}

function ensureTab(name) {
  var ss = SpreadsheetApp.getActiveSpreadsheet();
  var sh = ss.getSheetByName(name);
  var hdrs = HEADERS[name];
  if (!sh) {
    sh = ss.insertSheet(name);
    sh.getRange(1, 1, 1, hdrs.length).setValues([hdrs]);
    styleHeader(sh, hdrs.length);
    if (name === TABS.EVENTS) {
      sh.hideSheet();
    }
  } else if (sh.getLastRow() === 0) {
    sh.getRange(1, 1, 1, hdrs.length).setValues([hdrs]);
    styleHeader(sh, hdrs.length);
  }
  return sh;
}

function styleHeader(sh, cols) {
  var range = sh.getRange(1, 1, 1, cols);
  range.setBackground('#0F172A');
  range.setFontColor('#E7CFA0');
  range.setFontWeight('bold');
  range.setHorizontalAlignment('center');
  sh.setFrozenRows(1);
}

function setupAllTabs() {
  Object.keys(HEADERS).forEach(function (name) {
    ensureTab(name);
  });
  rebuildDerivedTabs();
}

function findRowByKey(sh, keyColIndex, keyValue) {
  var lastRow = sh.getLastRow();
  if (lastRow < 2) return -1;
  var needle = String(keyValue || '').trim().toUpperCase();
  if (!needle) return -1;
  var vals = sh.getRange(2, keyColIndex, lastRow - 1, 1).getValues();
  for (var i = 0; i < vals.length; i++) {
    if (String(vals[i][0] || '').trim().toUpperCase() === needle) {
      return i + 2;
    }
  }
  return -1;
}

function upsertRow(sh, keyColIndex, keyValue, rowValues) {
  var rowIdx = findRowByKey(sh, keyColIndex, keyValue);
  var cleaned = rowValues.map(function (v) {
    return typeof v === 'number' ? v : safeCell(v);
  });
  if (rowIdx > 0) {
    sh.getRange(rowIdx, 1, 1, cleaned.length).setValues([cleaned]);
  } else {
    sh.appendRow(cleaned);
  }
}

function deleteRowByKey(sh, keyColIndex, keyValue) {
  var rowIdx = findRowByKey(sh, keyColIndex, keyValue);
  if (rowIdx > 0) {
    sh.deleteRow(rowIdx);
  }
}

function summarizeAbayas(abayasRaw) {
  var arr = [];
  if (Array.isArray(abayasRaw)) arr = abayasRaw;
  else if (typeof abayasRaw === 'string' && abayasRaw.trim().charAt(0) === '[') {
    try { arr = JSON.parse(abayasRaw); } catch (e) {}
  }
  if (!arr.length) return '';
  return arr.map(function (ab, idx) {
    var m = ab.m || ab;
    var parts = ['#' + (idx + 1) + ' ' + (ab.modelNumber || '')];
    if (ab.fabric) parts.push('Cloth: ' + ab.fabric);
    if (ab.bottomFabric) parts.push('Bottom: ' + ab.bottomFabric);
    if (ab.sheilaFabric) parts.push('Shawl: ' + ab.sheilaFabric);
    if (m.length) parts.push('L:' + m.length);
    if (m.chest) parts.push('C:' + m.chest);
    if (m.waist) parts.push('W:' + m.waist);
    if (m.hip) parts.push('H:' + m.hip);
    if (m.customBox) {
      parts.push((m.customBoxLabel ? ('9.' + m.customBoxLabel) : '9.') + ':' + m.customBox);
    }
    if (m.pantLength || m.pantWaist || m.pantHip || m.pantBottom) {
      parts.push('Pant(' + [m.pantLength, m.pantWaist, m.pantHip, m.pantBottom].filter(Boolean).join('/') + ')');
    }
    if (Array.isArray(m.extraMeasurements) && m.extraMeasurements.length) {
      parts.push(m.extraMeasurements.map(function (ex) {
        return (ex.label || 'Extra') + ':' + (ex.value || '-');
      }).join(', '));
    }
    return parts.join(' | ');
  }).join('  //  ');
}

function summarizeItems(itemsRaw) {
  var arr = [];
  if (Array.isArray(itemsRaw)) arr = itemsRaw;
  else if (typeof itemsRaw === 'string' && itemsRaw.trim().charAt(0) === '[') {
    try { arr = JSON.parse(itemsRaw); } catch (e) {}
  }
  return arr.map(function (it) {
    return (it.qty || 1) + 'x ' + (it.name || it.modelNumber || 'Item');
  }).join(', ');
}

function appendSyncEvent(payload) {
  var evSh = ensureTab(TABS.EVENTS);
  var type = String(payload.type || 'EVENT').toUpperCase();
  var refId = payload.invoiceNo || payload.receiptNo || payload.billId || payload.id || '';
  var jsonStr = JSON.stringify(payload);
  // Keep under Google Sheets 50k cell limit; strip oversized image data only inside _SyncEvents if needed
  if (jsonStr.length > 48000) {
    var slim = JSON.parse(jsonStr);
    if (slim.imageB64) slim.imageB64 = '';
    if (slim.sketchB64) slim.sketchB64 = '';
    if (slim.audioB64) slim.audioB64 = '';
    jsonStr = JSON.stringify(slim);
    if (jsonStr.length > 48000) {
      slim.abayasData = '[]';
      jsonStr = JSON.stringify(slim);
    }
  }
  evSh.appendRow([new Date().toISOString(), type, String(refId), safeCell(jsonStr)]);
}

function routeEventToTab(data, skipDerivedRebuild) {
  var type = String(data.type || '').trim().toUpperCase();
  if (!type) {
    if (data.receiptNo) type = 'POS_SALE';
    else if (data.invoiceNo) type = 'BESPOKE_ORDER';
  }
  if (type === 'PING') return;

  if (type === 'BESPOKE_ORDER') {
    var sh = ensureTab(TABS.ORDERS);
    var abStr = typeof data.abayasData === 'string'
      ? data.abayasData
      : JSON.stringify(data.abayasData || data.abayas || []);
    var gross = num(data.grossTotal || data.totalAmount, 0);
    var net = num(data.netTotal, gross / 1.05);
    var vat = num(data.vat, gross - net);
    var adv = num(data.advancePaid, 0);
    var bal = (data.status === 'Delivered' || data.status === 'Refunded') ? 0 : num(data.balanceDue, Math.max(0, gross - adv));
    upsertRow(sh, 1, data.invoiceNo, [
      data.invoiceNo || '',
      data.date || new Date().toISOString(),
      data.customerName || 'Customer',
      data.mobile || '',
      data.deliveryDate || '',
      data.models || '',
      num(data.pieces, 1),
      round2(net), round2(vat), round2(gross), round2(adv), round2(bal),
      data.status || 'In Cutting',
      data.advancePaymentMode || 'Cash',
      data.deliveredDate || '',
      data.deliveredPaymentMethod || '',
      round2(num(data.refundAmount, 0)),
      data.refundReason || '',
      data.staff || 'Staff',
      summarizeAbayas(abStr),
      num(data.createdAtMillis, Date.now()),
      safeCell(abStr)
    ]);
    if (!skipDerivedRebuild) rebuildDerivedTabs();
    return;
  }

  if (type === 'STATUS_UPDATE') {
    var shSt = ensureTab(TABS.ORDERS);
    var rSt = findRowByKey(shSt, 1, data.invoiceNo);
    if (rSt > 0) {
      shSt.getRange(rSt, 13).setValue(data.status || '');
      if (data.status === 'Delivered' || data.status === 'Refunded') {
        shSt.getRange(rSt, 12).setValue(0);
      }
      if (!skipDerivedRebuild) rebuildDerivedTabs();
    }
    return;
  }

  if (type === 'DELIVERY_SETTLED') {
    var shDel = ensureTab(TABS.ORDERS);
    var rDel = findRowByKey(shDel, 1, data.invoiceNo);
    if (rDel > 0) {
      var grossVal = num(shDel.getRange(rDel, 10).getValue(), 0);
      shDel.getRange(rDel, 11).setValue(round2(grossVal));
      shDel.getRange(rDel, 12).setValue(0);
      shDel.getRange(rDel, 13).setValue('Delivered');
      shDel.getRange(rDel, 15).setValue(data.deliveredDate || new Date().toISOString());
      shDel.getRange(rDel, 16).setValue(data.paymentMode || 'Settled');
      if (!skipDerivedRebuild) rebuildDerivedTabs();
    }
    return;
  }

  if (type === 'ORDER_REFUNDED') {
    var shRef = ensureTab(TABS.ORDERS);
    var rRef = findRowByKey(shRef, 1, data.invoiceNo);
    if (rRef > 0) {
      shRef.getRange(rRef, 12).setValue(0);
      shRef.getRange(rRef, 13).setValue('Refunded');
      shRef.getRange(rRef, 17).setValue(round2(num(data.refundAmount, 0)));
      shRef.getRange(rRef, 18).setValue(data.refundReason || '');
      if (!skipDerivedRebuild) rebuildDerivedTabs();
    }
    return;
  }

  if (type === 'POS_SALE') {
    var posSh = ensureTab(TABS.POS);
    var itemsStr = typeof data.itemsJson === 'string' && data.itemsJson
      ? data.itemsJson
      : JSON.stringify(data.items || []);
    upsertRow(posSh, 1, data.receiptNo, [
      data.receiptNo || '',
      data.date || new Date().toISOString(),
      data.staff || 'Staff',
      data.paymentMode || 'Cash',
      round2(num(data.subtotal, 0)),
      round2(num(data.vat, 0)),
      round2(num(data.grossTotal, 0)),
      data.status || 'Paid',
      round2(num(data.refundAmount, 0)),
      data.refundReason || '',
      data.refundedDate || '',
      summarizeItems(itemsStr),
      safeCell(itemsStr)
    ]);
    if (!skipDerivedRebuild) rebuildDerivedTabs();
    return;
  }

  if (type === 'POS_REFUNDED') {
    var prSh = ensureTab(TABS.POS);
    var rPr = findRowByKey(prSh, 1, data.receiptNo || data.billId);
    if (rPr > 0) {
      prSh.getRange(rPr, 8).setValue('Refunded');
      prSh.getRange(rPr, 9).setValue(round2(num(data.refundAmount, 0)));
      prSh.getRange(rPr, 10).setValue(data.refundReason || '');
      prSh.getRange(rPr, 11).setValue(data.refundedDate || '');
      if (!skipDerivedRebuild) rebuildDerivedTabs();
    }
    return;
  }

  if (type === 'BILL_DELETED' || type === 'EXPENSE_DELETED') {
    var billType = String(data.billType || (type === 'EXPENSE_DELETED' ? 'EXPENSE' : '')).toUpperCase();
    var targetId = String(data.billId || data.invoiceNo || data.receiptNo || data.id || '').replace(/^#/, '');
    if (billType === 'POS' || targetId.toUpperCase().indexOf('POS-') === 0) {
      deleteRowByKey(ensureTab(TABS.POS), 1, targetId);
    } else if (billType === 'EXPENSE' || targetId.toUpperCase().indexOf('EXP_') === 0) {
      deleteRowByKey(ensureTab(TABS.EXPENSES), 1, targetId);
    } else {
      deleteRowByKey(ensureTab(TABS.ORDERS), 1, targetId);
    }
    if (!skipDerivedRebuild) rebuildDerivedTabs();
    return;
  }

  if (type === 'EXPENSE') {
    var expSh = ensureTab(TABS.EXPENSES);
    upsertRow(expSh, 1, data.id, [
      data.id || '',
      data.date || new Date().toISOString(),
      data.title || 'Expense',
      data.category || 'General',
      round2(num(data.amount, 0)),
      round2(num(data.vatAmount, 0)),
      data.paymentMode || 'Cash',
      data.staff || 'Admin',
      data.notes || ''
    ]);
    if (!skipDerivedRebuild) rebuildDerivedTabs();
    return;
  }

  if (type === 'PRODUCT_UPSERT') {
    var prodSh = ensureTab(TABS.PRODUCTS);
    var pRow = findRowByKey(prodSh, 1, data.id);
    var prevImg = pRow > 0 ? prodSh.getRange(pRow, 13).getValue() : '';
    var prevSk = pRow > 0 ? prodSh.getRange(pRow, 14).getValue() : '';
    upsertRow(prodSh, 1, data.id, [
      data.id || '',
      data.modelNumber || '',
      data.barcode || '',
      data.name || '',
      data.fabric || '',
      data.categoryId || 'cat_abayas',
      round2(num(data.sellPrice, 0)),
      round2(num(data.buyCost, 0)),
      round2(num(data.vat, 5)),
      Math.round(num(data.stock, 0)),
      data.active === false ? false : true,
      num(data.updatedAtMillis, Date.now()),
      safeCell(data.imageB64 || prevImg || ''),
      safeCell(data.sketchB64 || prevSk || '')
    ]);
    return;
  }

  if (type === 'PRODUCT_DELETED') {
    deleteRowByKey(ensureTab(TABS.PRODUCTS), 1, data.id);
    return;
  }

  if (type === 'CATEGORY_UPSERT') {
    upsertRow(ensureTab(TABS.CATEGORIES), 1, data.id, [
      data.id || '',
      data.name || '',
      data.colorHex || 4279203438,
      num(data.updatedAtMillis, Date.now())
    ]);
    return;
  }

  if (type === 'CATEGORY_DELETED') {
    deleteRowByKey(ensureTab(TABS.CATEGORIES), 1, data.id);
    return;
  }

  if (type === 'STAFF_UPSERT') {
    upsertRow(ensureTab(TABS.STAFF), 1, data.id, [
      data.id || '',
      data.name || '',
      data.role || 'front_desk',
      data.roleLabel || 'Front Desk / Sales',
      String(data.pin || '').trim(),
      data.avatar || '',
      num(data.updatedAtMillis, Date.now())
    ]);
    return;
  }

  if (type === 'STAFF_DELETED') {
    if (String(data.id) !== 'st1') {
      deleteRowByKey(ensureTab(TABS.STAFF), 1, data.id);
    }
    return;
  }

  if (type === 'TAILOR_UPSERT') {
    upsertRow(ensureTab(TABS.TAILORS), 1, data.id, [
      data.id || '',
      data.name || '',
      round2(num(data.rate, 45)),
      num(data.updatedAtMillis, Date.now())
    ]);
    return;
  }

  if (type === 'TAILOR_DELETED') {
    deleteRowByKey(ensureTab(TABS.TAILORS), 1, data.id);
    return;
  }

  if (type === 'CASH_SESSION') {
    upsertRow(ensureTab(TABS.CASH), 1, data.id, [
      data.id || '',
      data.dateIso || data.date || '',
      data.staffName || 'Staff',
      data.deviceName || 'Device',
      round2(num(data.openingCash, 0)),
      data.closingCash === null || data.closingCash === undefined || data.closingCash === '' ? '' : round2(num(data.closingCash, 0)),
      round2(num(data.expectedCash, 0)),
      round2(num(data.difference, 0)),
      data.status || 'OPEN',
      data.notes || '',
      num(data.openedAtMillis, Date.now()),
      num(data.closedAtMillis, 0)
    ]);
    return;
  }

  if (type === 'CUSTOMER_CALL_LOG') {
    upsertRow(ensureTab(TABS.CALLS), 1, data.id, [
      data.id || '',
      data.dateTimeDisplay || data.date || '',
      data.customerName || 'Customer',
      data.mobile || '',
      data.invoiceNo || '',
      data.calledBy || '',
      num(data.calledAtMillis, Date.now())
    ]);
    return;
  }

  if (type === 'APP_OPENED') {
    upsertRow(ensureTab(TABS.ACCESS), 1, data.id, [
      data.id || '',
      data.dateTimeDisplay || data.date || '',
      data.staffName || 'Staff',
      data.roleLabel || '',
      data.deviceName || 'Device',
      num(data.openedAtMillis, Date.now())
    ]);
    return;
  }

  if (type === 'INTERCOM_CALL' || type === 'INTERCOM_REPLY') {
    upsertRow(ensureTab(TABS.INTERCOM), 1, data.id, [
      data.id || '',
      data.date || new Date().toISOString(),
      data.senderName || 'Staff',
      data.senderRole || '',
      data.targetName || '',
      data.targetRole || '',
      data.message || '',
      data.orderRef || '',
      type === 'INTERCOM_REPLY' || data.isReply === true,
      num(data.createdAtMillis, Date.now()),
      safeCell(data.audioB64 || '')
    ]);
    return;
  }

  if (type === 'CLOTH_OPTIONS_SYNC') {
    var setSh = ensureTab(TABS.SETTINGS);
    var ts = num(data.updatedAtMillis, Date.now());
    ['garment', 'bottom', 'shawl'].forEach(function (slotKey) {
      var incoming = Array.isArray(data[slotKey]) ? data[slotKey] : [];
      var existingRow = findRowByKey(setSh, 1, 'cloth_' + slotKey);
      var merged = [];
      if (existingRow > 0) {
        try { merged = JSON.parse(String(setSh.getRange(existingRow, 2).getValue() || '[]')); } catch (e) {}
      }
      var seen = {};
      merged.forEach(function (v) { seen[String(v).toLowerCase()] = true; });
      incoming.forEach(function (v) {
        var clean = String(v || '').trim();
        if (clean && !seen[clean.toLowerCase()]) {
          seen[clean.toLowerCase()] = true;
          merged.push(clean);
        }
      });
      upsertRow(setSh, 1, 'cloth_' + slotKey, ['cloth_' + slotKey, JSON.stringify(merged), ts]);
    });
    return;
  }

  if (type === 'SHOP_SETTINGS_SYNC') {
    var ssSh = ensureTab(TABS.SETTINGS);
    var sTs = num(data.updatedAtMillis, Date.now());
    upsertRow(ssSh, 1, 'shop_settings', [
      'shop_settings',
      JSON.stringify({
        name: data.name || 'KIFAF COUTURE',
        nameAr: data.nameAr || 'كفاف كوتور',
        trn: data.trn || '',
        phone: data.phone || '',
        address: data.address || '',
        nextOrderNumber: Math.max(1, Math.round(num(data.nextOrderNumber, 1))),
        updatedAtMillis: sTs
      }),
      sTs
    ]);
  }
}

function monthKeyFromIso(raw) {
  var s = String(raw || '').trim();
  if (/^\d{4}-\d{2}/.test(s)) return s.slice(0, 7);
  var d = new Date(s);
  if (!isNaN(d.getTime())) {
    var m = ('0' + (d.getMonth() + 1)).slice(-2);
    return d.getFullYear() + '-' + m;
  }
  return 'Unknown';
}

function round2(n) {
  return Math.round((Number(n) || 0) * 100) / 100;
}

function rebuildDerivedTabs() {
  var ordSh = ensureTab(TABS.ORDERS);
  var posSh = ensureTab(TABS.POS);
  var expSh = ensureTab(TABS.EXPENSES);

  var orders = ordSh.getLastRow() > 1 ? ordSh.getRange(2, 1, ordSh.getLastRow() - 1, HEADERS[TABS.ORDERS].length).getValues() : [];
  var sales = posSh.getLastRow() > 1 ? posSh.getRange(2, 1, posSh.getLastRow() - 1, HEADERS[TABS.POS].length).getValues() : [];
  var expenses = expSh.getLastRow() > 1 ? expSh.getRange(2, 1, expSh.getLastRow() - 1, HEADERS[TABS.EXPENSES].length).getValues() : [];

  // 1. Rebuild Customers Tab
  var custMap = {};
  orders.forEach(function (r) {
    var inv = String(r[0] || '');
    var dateIso = String(r[1] || '');
    var name = String(r[2] || 'Customer').trim();
    var mobile = String(r[3] || '').trim();
    var gross = num(r[9], 0);
    var adv = num(r[10], 0);
    var bal = num(r[11], 0);
    var status = String(r[12] || '');
    var details = String(r[19] || '');
    var key = (mobile.replace(/\D/g, '').slice(-9)) || name.toLowerCase();
    if (!custMap[key]) {
      custMap[key] = {
        name: name, mobile: mobile, orders: 0, spend: 0, paid: 0, balance: 0,
        ready: 0, progress: 0, delivered: 0, lastInv: inv, lastDate: dateIso, lastMeas: details
      };
    }
    var c = custMap[key];
    c.orders += 1;
    if (status !== 'Refunded') {
      c.spend += gross;
      c.paid += (status === 'Delivered' ? gross : adv);
      c.balance += (status === 'Delivered' ? 0 : bal);
    }
    if (status === 'Delivered') c.delivered += 1;
    else if (status === 'Ready for Dispatch' || status === 'Ready Pickup') c.ready += 1;
    else if (status !== 'Refunded') c.progress += 1;
    if (dateIso >= c.lastDate) {
      c.lastInv = inv;
      c.lastDate = dateIso;
      if (details) c.lastMeas = details;
    }
  });
  var custRows = Object.keys(custMap).map(function (k) {
    var c = custMap[k];
    var tier = c.spend >= 5000 ? 'Gold VIP' : (c.spend >= 2000 ? 'VIP' : 'Regular');
    return [c.name, c.mobile, tier, c.orders, round2(c.spend), round2(c.paid), round2(c.balance), c.ready, c.progress, c.delivered, c.lastInv, c.lastDate, c.lastMeas];
  }).sort(function (a, b) { return b[4] - a[4]; });

  var custSh = ensureTab(TABS.CUSTOMERS);
  if (custSh.getLastRow() > 1) custSh.getRange(2, 1, custSh.getLastRow() - 1, HEADERS[TABS.CUSTOMERS].length).clearContent();
  if (custRows.length) custSh.getRange(2, 1, custRows.length, HEADERS[TABS.CUSTOMERS].length).setValues(custRows);

  // 2. Rebuild Monthly Income Tab
  var monthMap = {};
  function bucket(mk) {
    if (!monthMap[mk]) {
      monthMap[mk] = { bCount: 0, bSales: 0, pCount: 0, pSales: 0, cash: 0, card: 0, bank: 0, eCount: 0, exp: 0, refunds: 0, cashExp: 0 };
    }
    return monthMap[mk];
  }
  function addPay(b, mode, amt) {
    var m = String(mode || 'Cash').toLowerCase();
    if (m.indexOf('card') >= 0 || m.indexOf('pos') >= 0 || m.indexOf('tap') >= 0) b.card += amt;
    else if (m.indexOf('bank') >= 0 || m.indexOf('transfer') >= 0) b.bank += amt;
    else b.cash += amt;
  }

  orders.forEach(function (r) {
    var mk = monthKeyFromIso(r[1]);
    var b = bucket(mk);
    var gross = num(r[9], 0);
    var adv = num(r[10], 0);
    var status = String(r[12] || '');
    var advMode = String(r[13] || 'Cash');
    var delDate = String(r[14] || '');
    var delMode = String(r[15] || 'Cash');
    var refAmt = num(r[16], 0);
    b.bCount += 1;
    if (status === 'Refunded') {
      b.refunds += refAmt;
    } else {
      b.bSales += gross;
      addPay(b, advMode, Math.min(adv, gross));
      if (status === 'Delivered' && gross > adv) {
        var delMk = delDate ? monthKeyFromIso(delDate) : mk;
        addPay(bucket(delMk), delMode, gross - adv);
      }
    }
  });

  sales.forEach(function (r) {
    var b = bucket(monthKeyFromIso(r[1]));
    var gross = num(r[6], 0);
    var status = String(r[7] || 'Paid');
    var refAmt = num(r[8], 0);
    b.pCount += 1;
    if (status === 'Refunded') {
      b.refunds += refAmt || gross;
    } else {
      b.pSales += gross;
      addPay(b, r[3], gross);
    }
  });

  expenses.forEach(function (r) {
    var b = bucket(monthKeyFromIso(r[1]));
    var amt = num(r[4], 0);
    b.eCount += 1;
    b.exp += amt;
    if (String(r[6] || 'Cash').toLowerCase().indexOf('cash') >= 0) {
      b.cashExp += amt;
    }
  });

  var monthRows = Object.keys(monthMap).sort().reverse().map(function (mk) {
    var b = monthMap[mk];
    var totalInc = b.cash + b.card + b.bank;
    return [
      mk, b.bCount, round2(b.bSales), b.pCount, round2(b.pSales),
      round2(b.cash), round2(b.card), round2(b.bank), round2(totalInc),
      b.eCount, round2(b.exp), round2(b.refunds),
      round2(totalInc - b.exp - b.refunds),
      round2(b.cash - b.cashExp)
    ];
  });

  var monSh = ensureTab(TABS.MONTHLY);
  if (monSh.getLastRow() > 1) monSh.getRange(2, 1, monSh.getLastRow() - 1, HEADERS[TABS.MONTHLY].length).clearContent();
  if (monthRows.length) monSh.getRange(2, 1, monthRows.length, HEADERS[TABS.MONTHLY].length).setValues(monthRows);
}

function doPost(e) {
  var lock = LockService.getScriptLock();
  lock.waitLock(25000);
  try {
    var raw = (e && e.postData && e.postData.contents) ? e.postData.contents : '{}';
    var data = JSON.parse(raw);
    if (Array.isArray(data)) {
      data.forEach(function (item) {
        appendSyncEvent(item);
        routeEventToTab(item, true);
      });
      rebuildDerivedTabs();
    } else {
      appendSyncEvent(data);
      routeEventToTab(data, false);
    }
    return ContentService
      .createTextOutput(JSON.stringify({ status: 'ok', version: '2.0' }))
      .setMimeType(ContentService.MimeType.JSON);
  } catch (err) {
    return ContentService
      .createTextOutput(JSON.stringify({ status: 'error', message: String(err) }))
      .setMimeType(ContentService.MimeType.JSON);
  } finally {
    lock.releaseLock();
  }
}

function readTableObjects(name, mapper) {
  var sh = ensureTab(name);
  var lastRow = sh.getLastRow();
  if (lastRow < 2) return [];
  var vals = sh.getRange(2, 1, lastRow - 1, HEADERS[name].length).getValues();
  return vals.map(mapper).filter(Boolean);
}

function escHtml_(v) {
  return String(v == null ? '' : v)
    .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;').replace(/'/g, '&#39;');
}

function renderDigitalBillHtml_(data) {
  var isPos = String(data.t || '').toUpperCase() === 'POS';
  var badge = isPos ? 'SIMPLIFIED TAX INVOICE' : 'CUSTOMER COPY — UAE 5% TAX INVOICE';
  var status = String(data.ss || '');
  var isRefunded = status.toLowerCase() === 'refunded';
  var isPaid = !isRefunded && (status.toLowerCase() === 'paid' || status.toLowerCase() === 'delivered' || Number(data.bl) <= 0.01);
  var items = Array.isArray(data.it) ? data.it : [];
  var rowsHtml = items.length
    ? items.map(function (row) {
        var lbl = escHtml_(row[0] || '');
        var qty = escHtml_(row[1] == null ? 1 : row[1]);
        var amt = num(row[2], 0).toFixed(2);
        return '<tr style="border-top:1px solid #e2e8f0;"><td style="padding:8px 6px;">' + lbl + '</td><td style="padding:8px 6px;text-align:center;">' + qty + '</td><td style="padding:8px 6px;text-align:right;font-weight:700;">' + amt + '</td></tr>';
      }).join('')
    : '<tr><td colspan="3" style="padding:10px;text-align:center;color:#64748b;">Bill Summary</td></tr>';
  var sealHtml = (isRefunded || isPaid)
    ? '<div style="position:absolute;top:16px;right:14px;transform:rotate(-12deg);border:3px double #dc2626;border-radius:8px;padding:4px 12px;text-align:center;background:rgba(254,242,242,0.92);">'
        + '<div style="font-size:15px;font-weight:900;color:#dc2626;letter-spacing:2px;">' + (isRefunded ? 'REFUNDED' : 'PAID') + '</div>'
        + '<div style="font-size:11px;font-weight:800;color:#dc2626;">' + (isRefunded ? 'تم الاسترجاع' : 'مدفوع بالكامل') + '</div>'
        + '</div>'
    : '';
  var dirhamSvg_ = '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" style="width:0.88em;height:0.88em;display:inline-block;vertical-align:-0.08em;flex-shrink:0;margin-right:0.28em;" fill="currentColor" role="img" aria-label="Dirhams"><path fill-rule="evenodd" d="M3.9 2.6H11.5C16.95 2.6 20.65 6.45 20.65 12C20.65 17.55 16.95 21.4 11.5 21.4H3.9V19.65H5.25V4.35H3.9Z M8.65 5.25V18.75H11.25C15.15 18.75 17.35 16.05 17.35 12C17.35 7.95 15.15 5.25 11.25 5.25Z"/><path d="M1.5 8.55H22.15L21.65 10.65H1.95Z"/><path d="M1.5 13.35H22.15L21.65 15.45H1.95Z"/></svg>';
  function dMoney_(val) {
    var clean = String(val == null ? '0.00' : val);
    return '<span style="display:inline-flex;align-items:baseline;white-space:nowrap;font-variant-numeric:tabular-nums;">' + dirhamSvg_ + '<span>' + escHtml_(clean) + '</span></span>';
  }
  var extraTotals = '';
  if (data.ad !== undefined) extraTotals += '<div class="row"><span>Advance Paid</span><b>' + dMoney_(data.ad) + '</b></div>';
  if (data.bl !== undefined) extraTotals += '<div class="row" style="font-size:15px;color:' + (isPaid ? '#047857' : '#dc2626') + ';"><span>Balance Due</span><b>' + dMoney_(data.bl) + '</b></div>';
  return '<!DOCTYPE html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">'
    + '<title>' + escHtml_(data.sh || 'KIFAF COUTURE') + ' — Bill #' + escHtml_(data.no || '') + '</title>'
    + '<style>'
    + '*{box-sizing:border-box}body{margin:0;padding:16px;font-family:-apple-system,BlinkMacSystemFont,"Segoe UI",Arial,sans-serif;background:#f1f5f9;color:#0f172a}'
    + '.card{max-width:520px;margin:0 auto;background:#fff;border:1.5px solid #cbd5e1;border-radius:12px;padding:20px;position:relative;box-shadow:0 6px 24px rgba(15,23,42,.08)}'
    + '.hdr{text-align:center;border-bottom:2px solid #0f172a;padding-bottom:12px;margin-bottom:14px}'
    + '.badge{display:inline-block;background:#0f172a;color:#fff;font-size:11px;font-weight:800;padding:4px 12px;border-radius:5px;margin-top:8px;letter-spacing:.4px}'
    + '.meta{font-size:13px;line-height:1.65;margin-bottom:12px}'
    + 'table{width:100%;border-collapse:collapse;font-size:13px;border:1px solid #cbd5e1;margin-bottom:12px}'
    + 'th{background:#f8fafc;padding:8px 6px;text-align:left;font-size:12px}'
    + '.tot{border-top:2px solid #0f172a;padding-top:10px;font-size:13.5px;line-height:1.8}'
    + '.row{display:flex;justify-content:space-between;align-items:baseline}'
    + '.grand{font-size:16px;font-weight:900;margin:4px 0;padding-top:4px;border-top:1px dashed #94a3b8}'
    + '.actions{max-width:520px;margin:14px auto 0;text-align:center}'
    + '.btn{background:#0f172a;color:#f5d58c;border:none;border-radius:10px;padding:12px 24px;font-size:14px;font-weight:800;cursor:pointer;width:100%}'
    + '@media print{body{background:#fff;padding:0}.card{border:none;box-shadow:none;max-width:100%}.actions{display:none}}'
    + '</style></head><body>'
    + '<div class="card">' + sealHtml
    + '<div class="hdr">'
    + '<h1 style="margin:0;font-size:21px;font-weight:900;letter-spacing:.6px;">' + escHtml_(data.sh || 'KIFAF COUTURE') + '</h1>'
    + '<div style="font-size:12px;color:#475569;margin-top:3px;">' + (data.ph ? 'Tel: ' + escHtml_(data.ph) : '') + (data.trn ? ' | TRN: ' + escHtml_(data.trn) : '') + '</div>'
    + ((data.ws || data.sm) ? '<div style="font-size:11.5px;color:#334155;margin-top:3px;font-weight:600;">' + [data.ws, data.sm].filter(Boolean).map(escHtml_).join(' &nbsp;|&nbsp; ') + '</div>' : '')
    + '<div class="badge">' + badge + ' #' + escHtml_(data.no || '-') + '</div>'
    + '</div>'
    + '<div class="meta">'
    + (data.dt ? '<div><b>Bill Date:</b> ' + escHtml_(data.dt) + '</div>' : '')
    + (data.cu ? '<div><b>Customer:</b> ' + escHtml_(data.cu) + (data.cm ? ' • ' + escHtml_(data.cm) : '') + '</div>' : '')
    + (data.du ? '<div><b>Due Date:</b> ' + escHtml_(data.du) + '</div>' : '')
    + (data.pm ? '<div><b>Payment:</b> ' + escHtml_(data.pm) + '</div>' : '')
    + (data.st ? '<div><b>Staff:</b> ' + escHtml_(data.st) + ' • <b>Status:</b> ' + escHtml_(status || 'Paid') + '</div>' : '')
    + '</div>'
    + '<table><thead><tr><th>Description</th><th style="text-align:center;">Qty</th><th style="text-align:right;">Amount</th></tr></thead><tbody>' + rowsHtml + '</tbody></table>'
    + '<div class="tot">'
    + '<div class="row"><span>Taxable Net (Excl. VAT)</span><span>' + dMoney_(data.nt || '0.00') + '</span></div>'
    + '<div class="row"><span>Included UAE 5% VAT</span><span>' + dMoney_(data.vt || '0.00') + '</span></div>'
    + '<div class="row grand"><span>Total (Incl. 5% VAT)</span><span>' + dMoney_(data.gt || '0.00') + '</span></div>'
    + extraTotals
    + '</div>'
    + '<div style="text-align:center;margin-top:14px;font-size:11px;color:#64748b;border-top:1px dashed #cbd5e1;padding-top:10px;">Official Digital Tax Invoice • ' + escHtml_(data.sh || 'KIFAF COUTURE') + ((data.ws || data.sm) ? '<div style="margin-top:3px;color:#334155;">' + [data.ws, data.sm].filter(Boolean).map(escHtml_).join(' &nbsp;|&nbsp; ') + '</div>' : '') + '</div>'
    + '</div>'
    + '<div class="actions"><button class="btn" onclick="window.print()">Download / Print Bill PDF</button></div>'
    + '</body></html>';
}

function doGet(e) {
  try {
    var params = (e && e.parameter) ? e.parameter : {};
    if (params.billpdf) {
      var token = String(params.billpdf).trim();
      if (token.indexOf('j.') === 0) token = token.substring(2);
      var stdB64 = token.replace(/-/g, '+').replace(/_/g, '/');
      while (stdB64.length % 4 !== 0) stdB64 += '=';
      var decodedStr = Utilities.newBlob(Utilities.base64Decode(stdB64)).getDataAsString('UTF-8');
      var billData = JSON.parse(decodedStr);
      return HtmlService.createHtmlOutput(renderDigitalBillHtml_(billData))
        .setTitle((billData.sh || 'KIFAF COUTURE') + ' - Bill #' + (billData.no || ''))
        .setXFrameOptionsMode(HtmlService.XFrameOptionsMode.ALLOWALL);
    }

    var evSh = ensureTab(TABS.EVENTS);
    var evLast = evSh.getLastRow();
    var events = [];
    if (evLast > 1) {
      var evVals = evSh.getRange(2, 4, evLast - 1, 1).getValues();
      for (var i = evVals.length - 1; i >= 0; i--) {
        var str = String(evVals[i][0] || '').trim();
        if (str && str.charAt(0) === '{') {
          try { events.push(JSON.parse(str)); } catch (err) {}
        }
      }
    }

    if (params.bill) {
      var target = String(params.bill).trim().toUpperCase().replace(/^#/, '');
      var liveShop = {};
      readTableObjects(TABS.SETTINGS, function (r) {
        if (String(r[0] || '') === 'shop_settings') {
          try { liveShop = JSON.parse(String(r[1] || '{}')) || {}; } catch (err) {}
        }
        return null;
      });
      var shName = liveShop.name || 'KIFAF COUTURE';
      var shPhone = liveShop.phone || '';
      var shTrn = liveShop.trn || '';
      var shWs = liveShop.website || '';
      var shSm = liveShop.socialMedia || '';

      // 1. Live lookup from Orders tab (always latest status/balance/items)
      var ordSh = ensureTab(TABS.ORDERS);
      var ordLast = ordSh.getLastRow();
      if (ordLast > 1) {
        var ordRows = ordSh.getRange(2, 1, ordLast - 1, HEADERS[TABS.ORDERS].length).getValues();
        for (var oi = ordRows.length - 1; oi >= 0; oi--) {
          var orow = ordRows[oi];
          var oRef = String(orow[0] || '').trim().toUpperCase().replace(/^#/, '');
          if (oRef && oRef === target) {
            var oItems = [];
            try {
              var abArr = JSON.parse(String(orow[21] || '[]'));
              if (Array.isArray(abArr)) {
                oItems = abArr.map(function (x, idx) {
                  return ['#' + (idx + 1) + ' ' + (x.modelNumber || 'Custom') + ' (' + (x.fabric || 'Abaya') + ')', 1, num(x.price, 0)];
                });
              }
            } catch (err) {}
            if (!oItems.length && orow[5]) {
              oItems = [[String(orow[5]), Math.max(1, num(orow[6], 1)), num(orow[9], 0)]];
            }
            return HtmlService.createHtmlOutput(renderDigitalBillHtml_({
              t: 'BESPOKE', sh: shName, ph: shPhone, trn: shTrn, ws: shWs, sm: shSm,
              no: String(orow[0] || target),
              dt: String(orow[1] || ''),
              cu: String(orow[2] || ''),
              cm: String(orow[3] || ''),
              du: String(orow[4] || ''),
              st: String(orow[18] || ''),
              ss: String(orow[12] || ''),
              nt: num(orow[7], 0).toFixed(2),
              vt: num(orow[8], 0).toFixed(2),
              gt: num(orow[9], 0).toFixed(2),
              ad: num(orow[10], 0).toFixed(2),
              bl: num(orow[11], 0).toFixed(2),
              it: oItems
            })).setTitle(shName + ' - Bill #' + target)
              .setXFrameOptionsMode(HtmlService.XFrameOptionsMode.ALLOWALL);
          }
        }
      }

      // 2. Live lookup from POS Sales tab
      var posSh = ensureTab(TABS.POS);
      var posLast = posSh.getLastRow();
      if (posLast > 1) {
        var posRows = posSh.getRange(2, 1, posLast - 1, HEADERS[TABS.POS].length).getValues();
        for (var pi = posRows.length - 1; pi >= 0; pi--) {
          var prow = posRows[pi];
          var pRef = String(prow[0] || '').trim().toUpperCase().replace(/^#/, '');
          if (pRef && pRef === target) {
            var pItems = [];
            try {
              var itArr = JSON.parse(String(prow[12] || '[]'));
              if (Array.isArray(itArr)) {
                pItems = itArr.map(function (x) {
                  return [String(x.name || x.modelNumber || 'Item'), num(x.qty, 1), num(x.price, 0) * num(x.qty, 1)];
                });
              }
            } catch (err) {}
            if (!pItems.length && prow[11]) {
              pItems = [[String(prow[11]), 1, num(prow[6], 0)]];
            }
            return HtmlService.createHtmlOutput(renderDigitalBillHtml_({
              t: 'POS', sh: shName, ph: shPhone, trn: shTrn, ws: shWs, sm: shSm,
              no: String(prow[0] || target),
              dt: String(prow[1] || ''),
              st: String(prow[2] || ''),
              pm: String(prow[3] || ''),
              ss: String(prow[7] || 'Paid'),
              nt: num(prow[4], 0).toFixed(2),
              vt: num(prow[5], 0).toFixed(2),
              gt: num(prow[6], 0).toFixed(2),
              it: pItems
            })).setTitle(shName + ' - Bill #' + target)
              .setXFrameOptionsMode(HtmlService.XFrameOptionsMode.ALLOWALL);
          }
        }
      }

      // 3. Fallback to _SyncEvents
      for (var bi = 0; bi < events.length; bi++) {
        var ev = events[bi];
        var ref = String(ev.invoiceNo || ev.receiptNo || '').trim().toUpperCase().replace(/^#/, '');
        if (ref && ref === target) {
          var isPosEv = String(ev.type || '').toUpperCase() === 'POS_SALE' || ref.indexOf('POS-') === 0;
          var evItems = [];
          try {
            var arr = isPosEv ? (ev.items || JSON.parse(ev.itemsJson || '[]')) : (ev.abayas || JSON.parse(ev.abayasJson || '[]'));
            if (Array.isArray(arr)) {
              evItems = arr.map(function (x, idx) {
                return isPosEv
                  ? [String(x.name || ''), num(x.qty, 1), num(x.price, 0) * num(x.qty, 1)]
                  : ['#' + (idx + 1) + ' ' + (x.modelNumber || 'Custom') + ' (' + (x.fabric || 'Abaya') + ')', 1, num(x.price, 0)];
              });
            }
          } catch (err) {}
          return HtmlService.createHtmlOutput(renderDigitalBillHtml_({
            t: isPosEv ? 'POS' : 'BESPOKE',
            sh: shName, ph: shPhone, trn: shTrn, ws: shWs, sm: shSm,
            no: ev.invoiceNo || ev.receiptNo || target,
            dt: ev.date || ev.dateIso || '',
            cu: ev.customerName || '',
            cm: ev.mobile || '',
            du: ev.dueDate || ev.deliveryDate || '',
            pm: ev.paymentMode || '',
            st: ev.staff || '',
            ss: ev.status || '',
            nt: num(isPosEv ? ev.subtotal : ev.netTotal, 0).toFixed(2),
            vt: num(ev.vat, 0).toFixed(2),
            gt: num(ev.grossTotal, 0).toFixed(2),
            ad: isPosEv ? undefined : num(ev.advancePaid, 0).toFixed(2),
            bl: isPosEv ? undefined : num(ev.balanceDue, 0).toFixed(2),
            it: evItems
          })).setTitle(shName + ' - Bill #' + target)
            .setXFrameOptionsMode(HtmlService.XFrameOptionsMode.ALLOWALL);
        }
      }
      return HtmlService.createHtmlOutput('<div style="font-family:sans-serif;text-align:center;padding:40px;"><h2>Bill #' + escHtml_(target) + ' not found</h2><p style="color:#64748b;">Sync the bill from the app and try again.</p></div>');
    }

    var products = readTableObjects(TABS.PRODUCTS, function (r) {
      if (!r[0]) return null;
      return {
        id: String(r[0]), modelNumber: String(r[1] || ''), barcode: String(r[2] || ''),
        name: String(r[3] || ''), fabric: String(r[4] || ''), categoryId: String(r[5] || 'cat_abayas'),
        sellPrice: num(r[6], 0), buyCost: num(r[7], 0), vat: num(r[8], 5), stock: Math.round(num(r[9], 0)),
        active: r[10] !== false && String(r[10]).toLowerCase() !== 'false',
        updatedAtMillis: num(r[11], 0), imageB64: String(r[12] || ''), sketchB64: String(r[13] || '')
      };
    });

    var categories = readTableObjects(TABS.CATEGORIES, function (r) {
      if (!r[0]) return null;
      return { id: String(r[0]), name: String(r[1] || ''), colorHex: num(r[2], 4279203438), updatedAtMillis: num(r[3], 0) };
    });

    var staff = readTableObjects(TABS.STAFF, function (r) {
      if (!r[0]) return null;
      return {
        id: String(r[0]), name: String(r[1] || ''), role: String(r[2] || 'front_desk'),
        roleLabel: String(r[3] || 'Front Desk / Sales'), pin: String(r[4] || ''),
        avatar: String(r[5] || ''), updatedAtMillis: num(r[6], 0)
      };
    });

    var tailors = readTableObjects(TABS.TAILORS, function (r) {
      if (!r[0]) return null;
      return { id: String(r[0]), name: String(r[1] || ''), rate: num(r[2], 45), updatedAtMillis: num(r[3], 0) };
    });

    var clothOptions = { garment: [], bottom: [], shawl: [] };
    var shopSettings = null;
    readTableObjects(TABS.SETTINGS, function (r) {
      var k = String(r[0] || '');
      if (k === 'cloth_garment') try { clothOptions.garment = JSON.parse(String(r[1] || '[]')); } catch (err) {}
      if (k === 'cloth_bottom') try { clothOptions.bottom = JSON.parse(String(r[1] || '[]')); } catch (err) {}
      if (k === 'cloth_shawl') try { clothOptions.shawl = JSON.parse(String(r[1] || '[]')); } catch (err) {}
      if (k === 'shop_settings') try { shopSettings = JSON.parse(String(r[1] || 'null')); } catch (err) {}
      return null;
    });

    return ContentService
      .createTextOutput(JSON.stringify({
        status: 'ok',
        version: '2.0',
        events: events,
        orders: events, // Keeps older app versions 100% compatible!
        products: products,
        categories: categories,
        staff: staff,
        tailors: tailors,
        clothOptions: clothOptions,
        shopSettings: shopSettings
      }))
      .setMimeType(ContentService.MimeType.JSON);
  } catch (err) {
    return ContentService
      .createTextOutput(JSON.stringify({ status: 'error', message: String(err) }))
      .setMimeType(ContentService.MimeType.JSON);
  }
}

/**
 * ONE-TIME MIGRATION: Copies rows from an existing old single-tab sheet (e.g. Sheet1)
 * into all the new organized tabs without losing any historical orders, sales, or logs.
 */
function migrateLegacySheet() {
  var ss = SpreadsheetApp.getActiveSpreadsheet();
  var legacy = ss.getSheetByName('Sheet1') || ss.getSheets()[0];
  if (!legacy) return;
  if (Object.keys(HEADERS).some(function (k) { return k === legacy.getName(); })) {
    setupAllTabs();
    return;
  }
  setupAllTabs();
  var lastRow = legacy.getLastRow();
  var lastCol = legacy.getLastColumn();
  if (lastRow < 2) return;
  var values = legacy.getRange(1, 1, lastRow, lastCol).getValues();
  var hdr = values[0].map(function (h) { return String(h || '').trim(); });
  for (var i = 1; i < values.length; i++) {
    var row = values[i];
    var obj = null;
    for (var c = 0; c < row.length; c++) {
      var cell = String(row[c] || '').trim();
      if (cell.charAt(0) === '{' && cell.charAt(cell.length - 1) === '}') {
        try { obj = JSON.parse(cell); break; } catch (e) {}
      }
    }
    if (!obj) {
      obj = {};
      for (var k = 0; k < hdr.length; k++) {
        if (hdr[k]) obj[hdr[k]] = row[k];
      }
    }
    if (obj && (obj.type || obj.invoiceNo || obj.receiptNo)) {
      appendSyncEvent(obj);
      routeEventToTab(obj, true);
    }
  }
  rebuildDerivedTabs();
}
