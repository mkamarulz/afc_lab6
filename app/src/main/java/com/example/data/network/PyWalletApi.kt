package com.example.data.network

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

@JsonClass(generateAdapter = true)
data class HealthResponse(
  @Json(name = "ok") val ok: Boolean,
  @Json(name = "stations") val stations: Int = 0,
  @Json(name = "demo") val demo: Boolean = true,
)

@JsonClass(generateAdapter = true)
data class RegisterRequest(
  @Json(name = "tag_uid") val tagUid: String,
)

@JsonClass(generateAdapter = true)
data class CardResponse(
  @Json(name = "tag_uid") val tagUid: String,
  @Json(name = "card_number") val cardNumber: String,
  @Json(name = "balance_sen") val balanceSen: Int,
  @Json(name = "created_at") val createdAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class TopUpRequest(
  @Json(name = "tag_uid") val tagUid: String,
  @Json(name = "station_code") val stationCode: String,
  @Json(name = "amount_sen") val amountSen: Int,
  @Json(name = "transaction_id") val transactionId: String,
)

@JsonClass(generateAdapter = true)
data class DeductRequest(
  @Json(name = "tag_uid") val tagUid: String,
  @Json(name = "origin_code") val originCode: String,
  @Json(name = "destination_code") val destinationCode: String,
  @Json(name = "transaction_id") val transactionId: String,
)

@JsonClass(generateAdapter = true)
data class TransactionDto(
  @Json(name = "transaction_id") val transactionId: String,
  @Json(name = "tag_uid") val tagUid: String,
  @Json(name = "type") val type: String,
  @Json(name = "amount_sen") val amountSen: Int,
  @Json(name = "station_code") val stationCode: String? = null,
  @Json(name = "station_name") val stationName: String? = null,
  @Json(name = "origin_code") val originCode: String? = null,
  @Json(name = "origin_name") val originName: String? = null,
  @Json(name = "destination_code") val destinationCode: String? = null,
  @Json(name = "destination_name") val destinationName: String? = null,
  @Json(name = "stations_travelled") val stationsTravelled: Int? = null,
  @Json(name = "balance_after_sen") val balanceAfterSen: Int,
  @Json(name = "created_at") val createdAt: String,
)

@JsonClass(generateAdapter = true)
data class MutationResponse(
  @Json(name = "duplicate") val duplicate: Boolean = false,
  @Json(name = "tag_uid") val tagUid: String,
  @Json(name = "card_number") val cardNumber: String,
  @Json(name = "balance_sen") val balanceSen: Int,
  @Json(name = "transaction") val transaction: TransactionDto,
)

@JsonClass(generateAdapter = true)
data class HistoryResponse(
  @Json(name = "tag_uid") val tagUid: String,
  @Json(name = "card_number") val cardNumber: String,
  @Json(name = "balance_sen") val balanceSen: Int,
  @Json(name = "transactions") val transactions: List<TransactionDto>,
)

@JsonClass(generateAdapter = true)
data class ApiErrorResponse(
  @Json(name = "error") val error: String? = null,
  @Json(name = "required_sen") val requiredSen: Int? = null,
  @Json(name = "balance_sen") val balanceSen: Int? = null,
)

interface PyWalletApi {
  @GET("health")
  suspend fun health(): Response<HealthResponse>

  @POST("cards/register")
  suspend fun registerCard(@Body request: RegisterRequest): Response<CardResponse>

  @GET("cards/{tag_uid}/balance")
  suspend fun getBalance(@Path("tag_uid") tagUid: String): Response<CardResponse>

  @POST("cards/topup")
  suspend fun topUp(@Body request: TopUpRequest): Response<MutationResponse>

  @POST("cards/deduct")
  suspend fun deduct(@Body request: DeductRequest): Response<MutationResponse>

  @GET("cards/{tag_uid}/history")
  suspend fun getHistory(@Path("tag_uid") tagUid: String): Response<HistoryResponse>
}
