package com.example.data

import com.example.data.network.ApiErrorResponse
import com.example.data.network.DeductRequest
import com.example.data.network.PyWalletApi
import com.example.data.network.RegisterRequest
import com.example.data.network.TopUpRequest
import com.example.data.network.TransactionDto
import com.example.model.CardInfo
import com.example.model.OperationReceipt
import com.example.model.PendingTransaction
import com.example.model.WalletResult
import com.example.model.WalletTransaction
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.IOException
import retrofit2.Response

class WalletRepository(
  private var apiProvider: () -> PyWalletApi,
) {
  private val errorAdapter =
    Moshi.Builder().add(KotlinJsonAdapterFactory()).build().adapter(ApiErrorResponse::class.java)

  suspend fun checkHealth(): WalletResult<Int> {
    return executeCall { apiProvider().health() }.let { result ->
      when (result) {
        is WalletResult.Success -> WalletResult.Success(result.value.stations)
        is WalletResult.ApiError -> result
        is WalletResult.ConnectionError -> result
      }
    }
  }

  suspend fun registerCard(tagUid: String): WalletResult<CardInfo> {
    return when (val res = executeCall { apiProvider().registerCard(RegisterRequest(tagUid)) }) {
      is WalletResult.Success -> {
        val body = res.value
        WalletResult.Success(
          CardInfo(
            tagUid = body.tagUid,
            cardNumber = body.cardNumber,
            balanceSen = body.balanceSen,
            createdAt = body.createdAt,
          )
        )
      }
      is WalletResult.ApiError -> res
      is WalletResult.ConnectionError -> res
    }
  }

  suspend fun getBalance(tagUid: String): WalletResult<CardInfo> {
    return when (val res = executeCall { apiProvider().getBalance(tagUid) }) {
      is WalletResult.Success -> {
        val body = res.value
        WalletResult.Success(
          CardInfo(
            tagUid = body.tagUid,
            cardNumber = body.cardNumber,
            balanceSen = body.balanceSen,
            createdAt = body.createdAt,
          )
        )
      }
      is WalletResult.ApiError -> res
      is WalletResult.ConnectionError -> res
    }
  }

  suspend fun getHistory(tagUid: String): WalletResult<Pair<CardInfo, List<WalletTransaction>>> {
    return when (val res = executeCall { apiProvider().getHistory(tagUid) }) {
      is WalletResult.Success -> {
        val body = res.value
        val card = CardInfo(body.tagUid, body.cardNumber, body.balanceSen)
        val txs = body.transactions.map { it.toDomain() }
        WalletResult.Success(card to txs)
      }
      is WalletResult.ApiError -> res
      is WalletResult.ConnectionError -> res
    }
  }

  suspend fun submitPending(tx: PendingTransaction): WalletResult<OperationReceipt> {
    return when (tx) {
      is PendingTransaction.TopUp ->
        topUp(
          tagUid = tx.tagUid,
          stationCode = tx.stationCode,
          amountSen = tx.amountSen,
          transactionId = tx.transactionId,
        )
      is PendingTransaction.FareDeduction ->
        deduct(
          tagUid = tx.tagUid,
          originCode = tx.originCode,
          destinationCode = tx.destinationCode,
          transactionId = tx.transactionId,
        )
    }
  }

  suspend fun topUp(
    tagUid: String,
    stationCode: String,
    amountSen: Int,
    transactionId: String,
  ): WalletResult<OperationReceipt> {
    if (amountSen <= 0) {
      return WalletResult.ApiError(400, "Top-up amount must be greater than RM0.00.")
    }
    return when (
      val res =
        executeCall {
          apiProvider().topUp(
            TopUpRequest(
              tagUid = tagUid,
              stationCode = stationCode,
              amountSen = amountSen,
              transactionId = transactionId,
            )
          )
        }
    ) {
      is WalletResult.Success -> {
        val body = res.value
        WalletResult.Success(
          OperationReceipt(
            duplicate = body.duplicate,
            card = CardInfo(body.tagUid, body.cardNumber, body.balanceSen),
            transaction = body.transaction.toDomain(),
          )
        )
      }
      is WalletResult.ApiError -> res
      is WalletResult.ConnectionError -> res
    }
  }

  suspend fun deduct(
    tagUid: String,
    originCode: String,
    destinationCode: String,
    transactionId: String,
  ): WalletResult<OperationReceipt> {
    if (originCode.equals(destinationCode, ignoreCase = true)) {
      return WalletResult.ApiError(400, "Origin and destination must be different stations.")
    }
    return when (
      val res =
        executeCall {
          apiProvider().deduct(
            DeductRequest(
              tagUid = tagUid,
              originCode = originCode,
              destinationCode = destinationCode,
              transactionId = transactionId,
            )
          )
        }
    ) {
      is WalletResult.Success -> {
        val body = res.value
        WalletResult.Success(
          OperationReceipt(
            duplicate = body.duplicate,
            card = CardInfo(body.tagUid, body.cardNumber, body.balanceSen),
            transaction = body.transaction.toDomain(),
          )
        )
      }
      is WalletResult.ApiError -> res
      is WalletResult.ConnectionError -> res
    }
  }

  private suspend fun <T> executeCall(block: suspend () -> Response<T>): WalletResult<T> {
    return try {
      val response = block()
      if (response.isSuccessful) {
        val body = response.body()
        if (body != null) {
          WalletResult.Success(body)
        } else {
          WalletResult.ApiError(response.code(), "Empty response from server.")
        }
      } else {
        val errorBody = response.errorBody()?.string()
        val parsed =
          errorBody?.let {
            runCatching { errorAdapter.fromJson(it) }.getOrNull()
          }
        val msg = parsed?.error ?: "Server returned HTTP ${response.code()}"
        WalletResult.ApiError(
          code = response.code(),
          message = msg,
          requiredSen = parsed?.requiredSen,
          balanceSen = parsed?.balanceSen,
        )
      }
    } catch (e: IOException) {
      WalletResult.ConnectionError(e.message ?: "Unable to reach the server.")
    }
  }

  private fun TransactionDto.toDomain(): WalletTransaction {
    return WalletTransaction(
      transactionId = transactionId,
      tagUid = tagUid,
      type = type,
      amountSen = amountSen,
      stationCode = stationCode,
      stationName = stationName,
      originCode = originCode,
      originName = originName,
      destinationCode = destinationCode,
      destinationName = destinationName,
      stationsTravelled = stationsTravelled,
      balanceAfterSen = balanceAfterSen,
      createdAt = createdAt,
    )
  }
}
