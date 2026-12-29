package com.example.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object MoneyFormatter {
  /** Formats integer sen into Ringgit Malaysia string, e.g., 135 -> "RM1.35". */
  fun formatSen(amountSen: Int): String {
    val isNegative = amountSen < 0
    val absSen = if (isNegative) -amountSen.toLong() else amountSen.toLong()
    val ringgit = absSen / 100
    val sen = absSen % 100
    val prefix = if (isNegative) "-RM" else "RM"
    return String.format(Locale.US, "%s%d.%02d", prefix, ringgit, sen)
  }

  /** Formats UTC ISO-8601 server timestamp into readable local date/time. */
  fun formatTimestamp(isoUtc: String): String {
    val parsers = listOf("yyyy-MM-dd'T'HH:mm:ss'Z'", "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'")
    val parsed: Date? =
      parsers.firstNotNullOfOrNull { pattern ->
        runCatching {
            SimpleDateFormat(pattern, Locale.US).apply {
              timeZone = TimeZone.getTimeZone("UTC")
            }.parse(isoUtc)
          }
          .getOrNull()
      }
    return if (parsed != null) {
      SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(parsed)
    } else {
      isoUtc
    }
  }

  /** Converts raw NFC tag ID bytes into uppercase colon-free hex string. */
  fun formatTagUid(bytes: ByteArray): String {
    return bytes.joinToString(separator = "") { byte ->
      String.format(Locale.US, "%02X", byte)
    }
  }
}
