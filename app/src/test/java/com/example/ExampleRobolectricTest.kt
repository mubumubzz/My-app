package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Al Kaffaf Cloaks", appName)
  }

  @Test
  fun `code39 barcode generates valid bars`() {
    val (width, bars) = com.example.util.Code39Barcode.computeBars("890100101")
    org.junit.Assert.assertTrue(width > 0)
    org.junit.Assert.assertTrue(bars.isNotEmpty())
  }

  @Test
  fun `ready pickup and ready for dispatch are both counted as ready`() {
    val orders = listOf(
      com.example.data.OrderEntity(
        invoiceNo = "FF-2026-101",
        customerName = "Amina",
        mobile = "+971500000001",
        staff = "Mubarak",
        deliveryDate = "2026-12-20",
        netTotal = 100.0,
        vat = 5.0,
        grossTotal = 105.0,
        advancePaid = 50.0,
        balanceDue = 55.0,
        status = com.example.data.OrderStatus.READY_FOR_DISPATCH,
        dateIso = "2026-12-10T10:00:00",
        createdAtMillis = 1000L,
        abayasJson = "[]"
      ),
      com.example.data.OrderEntity(
        invoiceNo = "FF-2026-102",
        customerName = "Fatima",
        mobile = "+971500000002",
        staff = "Mubarak",
        deliveryDate = "2026-12-20",
        netTotal = 100.0,
        vat = 5.0,
        grossTotal = 105.0,
        advancePaid = 50.0,
        balanceDue = 55.0,
        status = "Ready Pickup",
        dateIso = "2026-12-10T10:00:00",
        createdAtMillis = 2000L,
        abayasJson = "[]"
      )
    )
    val stats = com.example.util.DueDateUtils.computeOrderProgressStats(orders)
    assertEquals(2, stats.readyCount)
    assertEquals(2, stats.pendingOrders)
  }

  @Test
  fun `resurrected order clears deleted bill tombstone in database`() = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = androidx.room.Room.inMemoryDatabaseBuilder(
      context,
      com.example.data.AppDatabase::class.java
    ).allowMainThreadQueries().build()
    try {
      val dao = db.atelierDao()
      val repo = com.example.data.AtelierRepository(context, dao, com.example.data.CloudSyncService())
      val invoice = "FF-2026-77"
      dao.upsertDeletedBill(
        com.example.data.DeletedBillEntity(
          billId = invoice,
          billType = "BESPOKE",
          deletedAtMillis = 1_000L,
          syncedToCloud = true
        )
      )
      val order = com.example.data.OrderEntity(
        invoiceNo = invoice,
        customerName = "Noor",
        mobile = "+971501234567",
        staff = "Mubarak",
        deliveryDate = "2026-12-26",
        netTotal = 600.0,
        vat = 30.0,
        grossTotal = 630.0,
        advancePaid = 200.0,
        balanceDue = 430.0,
        status = com.example.data.OrderStatus.IN_CUTTING,
        dateIso = "2026-12-16T10:00:00",
        createdAtMillis = 5_000L,
        abayasJson = "[]"
      )
      repo.saveBespokeOrder(order, emptyList(), nextTailorPointer = 1, webhookUrl = "", nextOrderNumber = 78)
      val savedOrders = dao.getOrdersOnce()
      val deletedBills = dao.getDeletedBillsOnce()
      org.junit.Assert.assertTrue(savedOrders.any { it.invoiceNo == invoice })
      org.junit.Assert.assertTrue(deletedBills.none { it.billId.equals(invoice, ignoreCase = true) })
      assertEquals(5_000L, com.example.util.ResurrectedBillStore.getCreatedAt(context, invoice))
    } finally {
      db.close()
    }
  }

  @Test
  fun `formatDateTime formats 12-hour timestamp and uses createdAtMillis fallback`() {
    val withIsoTime = com.example.util.AtelierPrintManager.formatDateTime("2026-12-16T14:35:00", 0L)
    org.junit.Assert.assertTrue("Expected 12h time with PM, got $withIsoTime", withIsoTime.contains("16/12/2026") && withIsoTime.contains("02:35 PM"))

    val fallbackCal = java.util.Calendar.getInstance().apply {
      set(2026, java.util.Calendar.DECEMBER, 16, 9, 5, 0)
      set(java.util.Calendar.MILLISECOND, 0)
    }
    val dateOnlyWithFallback = com.example.util.AtelierPrintManager.formatDateTime("2026-12-16", fallbackCal.timeInMillis)
    org.junit.Assert.assertTrue("Expected fallback time AM, got $dateOnlyWithFallback", dateOnlyWithFallback.contains("16/12/2026") && dateOnlyWithFallback.contains("09:05 AM"))
  }

  @Test
  fun `qrCodeGenerator builds valid matrix and roundtrips POS and Bespoke bill URLs`() {
    val shop = com.example.data.ShopSettingsEntity(
      name = "AL KAFFAF CLOAKS",
      phone = "+971500000000",
      trn = "100123456789003"
    )
    val sale = com.example.data.RetailSaleEntity(
      receiptNo = "POS-1042",
      dateIso = "2026-12-16T15:20:00",
      createdAtMillis = 1765898400000L,
      staff = "Mubarak",
      paymentMode = "Card",
      subtotal = 200.0,
      vat = 10.0,
      grossTotal = 210.0,
      itemsJson = "[]"
    )
    val items = listOf(com.example.data.RetailCartItem("rm1", "RM-101", "Sada Nida", 210.0, 1))
    val posUrl = com.example.util.QrCodeGenerator.buildPosBillQrUrl(shop, sale, items)
    val posMatrix = com.example.util.QrCodeGenerator.encodeMatrix(posUrl)
    org.junit.Assert.assertNotNull(posMatrix)
    org.junit.Assert.assertTrue(posUrl.endsWith("?bill=POS-1042"))
    org.junit.Assert.assertTrue("Expected compact QR matrix, got ${posMatrix?.size}", (posMatrix?.size ?: 999) in 21..65)

    val parsedPos = com.example.util.QrCodeGenerator.parseBillScan(posUrl)
    assertEquals("POS-1042", parsedPos?.billNo)
    assertEquals("POS", parsedPos?.billType)
    assertEquals(false, parsedPos?.isFromQrPayload)

    val order = com.example.data.OrderEntity(
      invoiceNo = "FF-2026-88",
      customerName = "Aisha",
      mobile = "+971509998888",
      staff = "Fatima",
      deliveryDate = "2026-12-25",
      netTotal = 500.0,
      vat = 25.0,
      grossTotal = 525.0,
      advancePaid = 200.0,
      balanceDue = 325.0,
      status = com.example.data.OrderStatus.IN_CUTTING,
      dateIso = "2026-12-16T11:10:00",
      createdAtMillis = 1765883400000L,
      abayasJson = "[]"
    )
    val abayas = listOf(
      com.example.data.BespokeAbayaItem(
        modelNumber = "KFF-101",
        fabric = "Japanese Royal Nada",
        bottomFabric = "Crepe",
        sheilaFabric = "Dubai Chiffon",
        price = 525.0
      )
    )
    val bespokeUrl = com.example.util.QrCodeGenerator.buildBespokeBillQrUrl(shop, order, abayas)
    org.junit.Assert.assertTrue(bespokeUrl.endsWith("?bill=FF-2026-88"))
    val bespokeMatrix = com.example.util.QrCodeGenerator.encodeMatrix(bespokeUrl)
    org.junit.Assert.assertTrue("Expected compact Bespoke QR matrix, got ${bespokeMatrix?.size}", (bespokeMatrix?.size ?: 999) in 21..65)
    val parsedBespoke = com.example.util.QrCodeGenerator.parseBillScan(bespokeUrl)
    assertEquals("FF-2026-88", parsedBespoke?.billNo)
    assertEquals("BESPOKE", parsedBespoke?.billType)
    assertEquals(false, parsedBespoke?.isFromQrPayload)

    val parsedBarcodeOnly = com.example.util.QrCodeGenerator.parseBillScan("pos-1042")
    assertEquals("POS-1042", parsedBarcodeOnly?.billNo)
    assertEquals(false, parsedBarcodeOnly?.isFromQrPayload)
  }

  @Test
  fun `tailor due date is always two days earlier without changing customer delivery date`() {
    assertEquals("2026-12-28", com.example.util.DueDateUtils.tailorDueDateIso("2026-12-30"))
    assertEquals("28 Dec 2026", com.example.util.DueDateUtils.formatTailorDueDate("2026-12-30"))
    assertEquals("2026-11-29", com.example.util.DueDateUtils.tailorDueDateIso("2026-12-01"))
    assertEquals("2025-12-30", com.example.util.DueDateUtils.tailorDueDateIso("2026-01-01"))

    val order = com.example.data.OrderEntity(
      invoiceNo = "FF-2026-300",
      customerName = "Mariam",
      mobile = "+971501112233",
      staff = "Fatima",
      deliveryDate = "2026-12-30",
      netTotal = 400.0,
      vat = 20.0,
      grossTotal = 420.0,
      advancePaid = 100.0,
      balanceDue = 320.0,
      status = com.example.data.OrderStatus.IN_STITCHING,
      dateIso = "2026-12-19T10:00:00",
      createdAtMillis = 1766138400000L,
      abayasJson = "[]"
    )

    val customerDue = com.example.util.DueDateUtils.evaluateOrderDue(order, forTailor = false)!!
    val tailorDue = com.example.util.DueDateUtils.evaluateTailorOrderDue(order)!!
    assertEquals("2026-12-30", order.deliveryDate)
    assertEquals("30 Dec 2026", customerDue.formattedDueDate)
    assertEquals("28 Dec 2026", tailorDue.formattedDueDate)
    assertEquals(customerDue.daysRemaining - 2, tailorDue.daysRemaining)
  }

  @Test
  fun `clothOptionStore keeps garment bottom and shawl options separate`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    context.getSharedPreferences("kifaf_cloth_options_prefs", Context.MODE_PRIVATE).edit().clear().commit()

    com.example.util.ClothOptionStore.addOption(context, com.example.util.ClothSlot.GARMENT, "Swiss Silk")
    com.example.util.ClothOptionStore.addOption(context, com.example.util.ClothSlot.BOTTOM, "Premium Cotton Twill")
    com.example.util.ClothOptionStore.addOption(context, com.example.util.ClothSlot.SHAWL, "Pearl Organza")

    val garmentOpts = com.example.util.ClothOptionStore.getAllOptions(context, com.example.util.ClothSlot.GARMENT)
    val bottomOpts = com.example.util.ClothOptionStore.getAllOptions(context, com.example.util.ClothSlot.BOTTOM)
    val shawlOpts = com.example.util.ClothOptionStore.getAllOptions(context, com.example.util.ClothSlot.SHAWL)

    org.junit.Assert.assertTrue(garmentOpts.contains("Swiss Silk"))
    org.junit.Assert.assertFalse(bottomOpts.contains("Swiss Silk"))
    org.junit.Assert.assertTrue(bottomOpts.contains("Premium Cotton Twill"))
    org.junit.Assert.assertFalse(shawlOpts.contains("Premium Cotton Twill"))
    org.junit.Assert.assertTrue(shawlOpts.contains("Pearl Organza"))
  }

  @Test
  fun `repository serializeAbayas and parseAbayas roundtrip separate cloth fields`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = androidx.room.Room.inMemoryDatabaseBuilder(
      context,
      com.example.data.AppDatabase::class.java
    ).allowMainThreadQueries().build()
    try {
      val repo = com.example.data.AtelierRepository(context, db.atelierDao(), com.example.data.CloudSyncService())
      val original = listOf(
        com.example.data.BespokeAbayaItem(
          modelNumber = "KFF-202",
          fabric = "Korean Nida",
          bottomFabric = "Linen",
          sheilaFabric = "Dubai Chiffon",
          price = 780.0
        )
      )
      val json = repo.serializeAbayas(original)
      val parsed = repo.parseAbayas(json)
      assertEquals(1, parsed.size)
      assertEquals("Korean Nida", parsed[0].fabric)
      assertEquals("Linen", parsed[0].bottomFabric)
      assertEquals("Dubai Chiffon", parsed[0].sheilaFabric)
    } finally {
      db.close()
    }
  }

  @Test
  fun `cashDrawerStore opens closes and calculates variance cleanly`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    context.getSharedPreferences("kifaf_cash_drawer_prefs", Context.MODE_PRIVATE).edit().clear().commit()

    val (openEntry, openList) = com.example.util.CashDrawerStore.openSession(
      context = context,
      openingCash = 500.0,
      staffName = "Mubarak",
      notes = "Shop Open"
    )
    assertEquals("OPEN", openEntry.status)
    assertEquals(500.0, openEntry.openingCash, 0.01)
    org.junit.Assert.assertNotNull(com.example.util.CashDrawerStore.getOpenSession(context))
    assertEquals(1, openList.size)

    val (closedEntry, closedList) = com.example.util.CashDrawerStore.closeSession(
      context = context,
      sessionId = openEntry.id,
      closingCash = 755.0,
      expectedCash = 750.0,
      staffName = "Mubarak",
      notes = "End of Day"
    )
    assertEquals("CLOSED", closedEntry.status)
    assertEquals(755.0, closedEntry.closingCash ?: 0.0, 0.01)
    assertEquals(5.0, closedEntry.difference, 0.01)
    org.junit.Assert.assertNull(com.example.util.CashDrawerStore.getOpenSession(context))
    assertEquals(1, closedList.size)
  }

  @Test
  fun `customerPhoneValidator flags 9-digit numbers as Incorrect number and accepts 10+ digits`() {
    val nineDigitInline = com.example.data.CustomerPhoneValidator.inlineError("050123456")
    org.junit.Assert.assertNotNull(nineDigitInline)
    org.junit.Assert.assertTrue(nineDigitInline!!.contains("Incorrect number"))

    val nineDigitSubmit = com.example.data.CustomerPhoneValidator.submitError("050123456")
    org.junit.Assert.assertNotNull(nineDigitSubmit)
    org.junit.Assert.assertTrue(nineDigitSubmit!!.contains("Incorrect number"))

    val incompleteUaePrefix = com.example.data.CustomerPhoneValidator.inlineError("+97150123456")
    org.junit.Assert.assertNotNull(incompleteUaePrefix)
    org.junit.Assert.assertTrue(incompleteUaePrefix!!.contains("Incorrect number"))

    val incompleteUaeSubmit = com.example.data.CustomerPhoneValidator.submitError("+9715012345")
    org.junit.Assert.assertNotNull(incompleteUaeSubmit)
    org.junit.Assert.assertTrue(incompleteUaeSubmit!!.contains("Incorrect number"))

    org.junit.Assert.assertNull(com.example.data.CustomerPhoneValidator.inlineError("0501234567"))
    org.junit.Assert.assertNull(com.example.data.CustomerPhoneValidator.submitError("0501234567"))
    org.junit.Assert.assertNull(com.example.data.CustomerPhoneValidator.inlineError("+971501234567"))
    org.junit.Assert.assertNull(com.example.data.CustomerPhoneValidator.submitError("+971501234567"))
  }

  @Test
  fun `uaeMeasurements supports custom 9th label, pant sizes, and extra measurements roundtrip`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = androidx.room.Room.inMemoryDatabaseBuilder(
      context,
      com.example.data.AppDatabase::class.java
    ).allowMainThreadQueries().build()
    try {
      val repo = com.example.data.AtelierRepository(context, db.atelierDao(), com.example.data.CloudSyncService())
      val m = com.example.data.UaeMeasurements(
        customBoxLabel = "Slit",
        customBox = "14",
        pantLength = "40",
        pantWaist = "32",
        pantHip = "42",
        pantBottom = "18",
        extraMeasurements = listOf(
          com.example.data.CustomMeasurementEntry(label = "Cuff", value = "8.5")
        )
      )
      assertEquals("9. Slit", m.ninthHeaderLabel())
      org.junit.Assert.assertTrue(m.hasPantMeasurements())
      org.junit.Assert.assertTrue(m.pantSummary().contains("Pant Len: 40"))
      org.junit.Assert.assertTrue(m.extraSummary().contains("Cuff: 8.5"))

      val json = repo.serializeAbayas(listOf(com.example.data.BespokeAbayaItem(m = m)))
      val parsed = repo.parseAbayas(json)
      assertEquals(1, parsed.size)
      assertEquals("Slit", parsed[0].m.customBoxLabel)
      assertEquals("14", parsed[0].m.customBox)
      assertEquals("40", parsed[0].m.pantLength)
      assertEquals("32", parsed[0].m.pantWaist)
      assertEquals("42", parsed[0].m.pantHip)
      assertEquals("18", parsed[0].m.pantBottom)
      assertEquals(1, parsed[0].m.extraMeasurements.size)
      assertEquals("Cuff", parsed[0].m.extraMeasurements[0].label)
      assertEquals("8.5", parsed[0].m.extraMeasurements[0].value)
    } finally {
      db.close()
    }
  }

  @Test
  fun `cloudEntityMetaStore tracks update timestamps and deleteProduct removes product`() = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    context.getSharedPreferences("kifaf_cloud_entity_meta", Context.MODE_PRIVATE).edit().clear().commit()
    val ts = com.example.util.CloudEntityMetaStore.markUpdated(context, "STAFF", "st_99", 12345L)
    assertEquals(12345L, ts)
    assertEquals(12345L, com.example.util.CloudEntityMetaStore.getUpdatedAt(context, "STAFF", "st_99"))
    assertEquals("PRODUCT::P_10", com.example.util.CloudEntityMetaStore.keyFor("product", "p_10"))

    val db = androidx.room.Room.inMemoryDatabaseBuilder(
      context,
      com.example.data.AppDatabase::class.java
    ).allowMainThreadQueries().build()
    try {
      val dao = db.atelierDao()
      dao.upsertProduct(
        com.example.data.ProductEntity(
          id = "p_test",
          modelNumber = "KFF-999",
          barcode = "890999999",
          name = "Test Model",
          fabric = "Nida",
          categoryId = "cat_abayas",
          sellPrice = 500.0,
          buyCost = 200.0,
          stock = 4
        )
      )
      assertEquals(1, dao.getProductsOnce().size)
      dao.deleteProductById("p_test")
      assertEquals(0, dao.getProductsOnce().size)
    } finally {
      db.close()
    }
  }

  @Test
  fun `google apps script v2 asset is bundled and contains separate tabs`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val script = context.assets.open("google_apps_script_kifaf_v2.gs").bufferedReader(Charsets.UTF_8).use { it.readText() }
    org.junit.Assert.assertTrue(script.contains("'Customers'"))
    org.junit.Assert.assertTrue(script.contains("'Monthly Income'"))
    org.junit.Assert.assertTrue(script.contains("'Products'"))
    org.junit.Assert.assertTrue(script.contains("'Staff'"))
    org.junit.Assert.assertTrue(script.contains("'migrateLegacySheet'"))
  }
}
