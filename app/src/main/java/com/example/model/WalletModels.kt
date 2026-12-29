package com.example.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class Station(
  @Json(name = "code") val code: String,
  @Json(name = "name") val name: String,
)

data class CardInfo(
  val tagUid: String,
  val cardNumber: String,
  val balanceSen: Int,
  val createdAt: String? = null,
)

data class WalletTransaction(
  val transactionId: String,
  val tagUid: String,
  val type: String, // "TOP_UP" or "FARE"
  val amountSen: Int,
  val stationCode: String? = null,
  val stationName: String? = null,
  val originCode: String? = null,
  val originName: String? = null,
  val destinationCode: String? = null,
  val destinationName: String? = null,
  val stationsTravelled: Int? = null,
  val balanceAfterSen: Int,
  val createdAt: String,
)

data class OperationReceipt(
  val duplicate: Boolean,
  val card: CardInfo,
  val transaction: WalletTransaction,
)

data class FareQuote(
  val origin: Station,
  val destination: Station,
  val stationsTravelled: Int,
  val fareSen: Int,
  val isCapped: Boolean,
)

sealed interface PendingTransaction {
  val transactionId: String
  val tagUid: String
  val createdAtEpochMs: Long

  data class TopUp(
    override val transactionId: String,
    override val tagUid: String,
    val stationCode: String,
    val stationName: String,
    val amountSen: Int,
    override val createdAtEpochMs: Long,
  ) : PendingTransaction

  data class FareDeduction(
    override val transactionId: String,
    override val tagUid: String,
    val originCode: String,
    val originName: String,
    val destinationCode: String,
    val destinationName: String,
    val estimatedFareSen: Int,
    override val createdAtEpochMs: Long,
  ) : PendingTransaction
}

enum class NfcStatus {
  AVAILABLE_ENABLED,
  AVAILABLE_DISABLED,
  UNAVAILABLE,
}

sealed interface WalletResult<out T> {
  data class Success<T>(val value: T) : WalletResult<T>
  data class ApiError(val code: Int, val message: String, val requiredSen: Int? = null, val balanceSen: Int? = null) : WalletResult<Nothing>
  data class ConnectionError(val message: String) : WalletResult<Nothing>
}

enum class AppRoute(val route: String) {
  WALLET("wallet"),
  TOP_UP("top_up"),
  FARE("fare"),
  HISTORY("history"),
  STATIONS("stations"),
  REGISTER("register"),
}

sealed interface BannerMessage {
  val title: String
  val detail: String

  data class Info(override val title: String, override val detail: String) : BannerMessage
  data class Success(override val title: String, override val detail: String) : BannerMessage
  data class Error(override val title: String, override val detail: String) : BannerMessage
}
