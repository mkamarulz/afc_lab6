package com.example

import com.example.data.FareCalculator
import com.example.data.MoneyFormatter
import com.example.model.Station
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FareCalculatorTest {
  private val stations =
    listOf(
      Station("PY01", "Kwasa Damansara"),
      Station("PY03", "Kampung Selamat"),
      Station("PY04", "Sungai Buloh"),
      Station("PY05", "Damansara Damai"),
      Station("PY06", "Sri Damansara Barat"),
      Station("PY07", "Sri Damansara Sentral"),
      Station("PY08", "Sri Damansara Timur"),
      Station("PY09", "Metro Prima"),
      Station("PY10", "Kepong Baru"),
      Station("PY11", "Jinjang"),
      Station("PY12", "Sri Delima"),
      Station("PY13", "Kampung Batu"),
      Station("PY14", "Kentonmen"),
      Station("PY15", "Jalan Ipoh"),
      Station("PY16", "Sentul Barat"),
      Station("PY17", "Titiwangsa"),
      Station("PY18", "Hospital Kuala Lumpur"),
      Station("PY19", "Raja Uda"),
      Station("PY20", "Ampang Park"),
      Station("PY21", "Persiaran KLCC"),
      Station("PY22", "Conlay"),
      Station("PY23", "Tun Razak Exchange"),
      Station("PY24", "Chan Sow Lin"),
      Station("PY27", "Kuchai"),
      Station("PY28", "Taman Naga Emas"),
      Station("PY29", "Sungai Besi"),
      Station("PY31", "Serdang Raya Utara"),
      Station("PY32", "Serdang Raya Selatan"),
      Station("PY33", "Serdang Jaya"),
      Station("PY34", "UPM"),
      Station("PY36", "Taman Equine"),
      Station("PY37", "Putra Permai"),
      Station("PY38", "16 Sierra"),
      Station("PY39", "Cyberjaya Utara"),
      Station("PY40", "Cyberjaya City Centre"),
      Station("PY41", "Putrajaya Sentral"),
    )

  @Test
  fun fareAcrossCodeGapUsesListPosition() {
    val quote1 = FareCalculator.calculate(stations, "PY01", "PY03").getOrThrow()
    assertEquals(1, quote1.stationsTravelled)
    assertEquals(135, quote1.fareSen) // RM1.20 + RM0.15 * 1 = RM1.35
    assertFalse(quote1.isCapped)

    val quote2 = FareCalculator.calculate(stations, "PY24", "PY27").getOrThrow()
    assertEquals(1, quote2.stationsTravelled)
    assertEquals(135, quote2.fareSen)
  }

  @Test
  fun fullLineIsCappedAt600Sen() {
    val quote = FareCalculator.calculate(stations, "PY01", "PY41").getOrThrow()
    assertEquals(35, quote.stationsTravelled)
    assertEquals(600, quote.fareSen)
    assertTrue(quote.isCapped)

    val reverse = FareCalculator.calculate(stations, "PY41", "PY01").getOrThrow()
    assertEquals(600, reverse.fareSen)
  }

  @Test
  fun sameOriginAndDestinationIsRejected() {
    val result = FareCalculator.calculate(stations, "PY17", "PY17")
    assertTrue(result.isFailure)
  }

  @Test
  fun gapStationCodeIsRejected() {
    val result = FareCalculator.calculate(stations, "PY02", "PY03")
    assertTrue(result.isFailure)
  }

  @Test
  fun moneyFormatterFormatsIntegerSen() {
    assertEquals("RM0.00", MoneyFormatter.formatSen(0))
    assertEquals("RM1.35", MoneyFormatter.formatSen(135))
    assertEquals("RM6.00", MoneyFormatter.formatSen(600))
    assertEquals("RM50.00", MoneyFormatter.formatSen(5000))
    assertEquals("04A1B2C3", MoneyFormatter.formatTagUid(byteArrayOf(0x04, 0xA1.toByte(), 0xB2.toByte(), 0xC3.toByte())))
  }
}
