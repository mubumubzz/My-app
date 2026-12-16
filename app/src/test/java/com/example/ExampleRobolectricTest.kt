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
    assertEquals("KIFAF Couture", appName)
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
}
