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
}
