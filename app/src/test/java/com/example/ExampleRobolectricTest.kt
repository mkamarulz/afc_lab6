package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.StationRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36]) // Pinned to 36 for Robolectric 4.16.1 compatibility
class ExampleRobolectricTest {

  @Test
  fun appNameMatchesPyNfcWallet() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("PY NFC Wallet", context.getString(R.string.app_name))
  }

  @Test
  fun assetsStationsJsonContainsExact36StationsWithoutGaps() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val stations = StationRepository(context).loadStations()

    assertEquals(36, stations.size)
    assertEquals("PY01", stations.first().code)
    assertEquals("Kwasa Damansara", stations.first().name)
    assertEquals("PY41", stations.last().code)
    assertEquals("Putrajaya Sentral", stations.last().name)

    val codes = stations.map { it.code }.toSet()
    listOf("PY02", "PY25", "PY26", "PY30", "PY35").forEach { gapCode ->
      assertFalse("Gap station $gapCode must not exist", codes.contains(gapCode))
    }
  }
}
