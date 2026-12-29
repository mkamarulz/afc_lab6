package com.example

import com.example.data.FareCalculator
import com.example.data.WalletRepository
import com.example.data.network.CardResponse
import com.example.data.network.DeductRequest
import com.example.data.network.HealthResponse
import com.example.data.network.HistoryResponse
import com.example.data.network.MutationResponse
import com.example.data.network.PyWalletApi
import com.example.data.network.RegisterRequest
import com.example.data.network.TopUpRequest
import com.example.data.network.TransactionDto
import com.example.model.PendingTransaction
import com.example.model.Station
import com.example.model.WalletResult
import java.io.IOException
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class WalletRepositoryTest {
  private val testStations =
    listOf(
      Station("PY01", "Kwasa Damansara"),
      Station("PY03", "Kampung Selamat"),
      Station("PY04", "Sungai Buloh"),
    )

  /** Stateful in-memory fake strictly enforcing the Flask backend rules. */
  private class FakePyWalletApi(private val stations: List<Station>) : PyWalletApi {
    private val cards = mutableMapOf<String, CardResponse>()
    private val transactions = mutableMapOf<String, TransactionDto>()
    private val historyByCard = mutableMapOf<String, MutableList<TransactionDto>>()

    /** If true, commits the next mutation server-side then throws IOException to simulate a dropped response. */
    var dropNextResponseAfterCommit: Boolean = false

    private fun errorJson(code: Int, message: String, extra: String = ""): Response<Nothing> {
      val json = """{"error":"$message"$extra}"""
      return Response.error(code, json.toResponseBody("application/json".toMediaType()))
    }

    override suspend fun health(): Response<HealthResponse> =
      Response.success(HealthResponse(ok = true, stations = stations.size, demo = true))

    override suspend fun registerCard(request: RegisterRequest): Response<CardResponse> {
      val uid = request.tagUid.uppercase()
      if (cards.containsKey(uid)) {
        @Suppress("UNCHECKED_CAST")
        return errorJson(409, "Card is already registered.") as Response<CardResponse>
      }
      val card = CardResponse(uid, "PY-1000-2000-3000", 0, "2026-12-28T05:00:00Z")
      cards[uid] = card
      historyByCard[uid] = mutableListOf()
      return Response.success(201, card)
    }

    override suspend fun getBalance(tagUid: String): Response<CardResponse> {
      val card = cards[tagUid.uppercase()]
      if (card == null) {
        @Suppress("UNCHECKED_CAST")
        return errorJson(404, "Unknown card.") as Response<CardResponse>
      }
      return Response.success(card)
    }

    override suspend fun topUp(request: TopUpRequest): Response<MutationResponse> {
      val uid = request.tagUid.uppercase()
      val existing = transactions[request.transactionId]
      if (existing != null) {
        val card = cards.getValue(uid)
        return Response.success(MutationResponse(true, card.tagUid, card.cardNumber, card.balanceSen, existing))
      }
      val card = cards[uid]
      if (card == null) {
        @Suppress("UNCHECKED_CAST")
        return errorJson(404, "Unknown card.") as Response<MutationResponse>
      }
      if (request.amountSen <= 0) {
        @Suppress("UNCHECKED_CAST")
        return errorJson(400, "amount_sen must be positive.") as Response<MutationResponse>
      }
      val newBal = card.balanceSen + request.amountSen
      val updatedCard = card.copy(balanceSen = newBal)
      cards[uid] = updatedCard
      val tx =
        TransactionDto(
          transactionId = request.transactionId,
          tagUid = uid,
          type = "TOP_UP",
          amountSen = request.amountSen,
          stationCode = request.stationCode,
          stationName = stations.firstOrNull { it.code == request.stationCode }?.name,
          balanceAfterSen = newBal,
          createdAt = "2026-12-28T05:01:00Z",
        )
      transactions[request.transactionId] = tx
      historyByCard.getOrPut(uid) { mutableListOf() }.add(0, tx)

      if (dropNextResponseAfterCommit) {
        dropNextResponseAfterCommit = false
        throw IOException("Connection reset by peer after server commit")
      }
      return Response.success(MutationResponse(false, uid, updatedCard.cardNumber, newBal, tx))
    }

    override suspend fun deduct(request: DeductRequest): Response<MutationResponse> {
      val uid = request.tagUid.uppercase()
      val existing = transactions[request.transactionId]
      if (existing != null) {
        val card = cards.getValue(uid)
        return Response.success(MutationResponse(true, card.tagUid, card.cardNumber, card.balanceSen, existing))
      }
      val card = cards[uid]
      if (card == null) {
        @Suppress("UNCHECKED_CAST")
        return errorJson(404, "Unknown card.") as Response<MutationResponse>
      }
      val quote =
        FareCalculator.calculate(stations, request.originCode, request.destinationCode).getOrElse {
          @Suppress("UNCHECKED_CAST")
          return errorJson(400, it.message ?: "Invalid stations.") as Response<MutationResponse>
        }
      if (card.balanceSen < quote.fareSen) {
        @Suppress("UNCHECKED_CAST")
        return errorJson(
          409,
          "Insufficient balance.",
          ""","required_sen":${quote.fareSen},"balance_sen":${card.balanceSen}""",
        ) as Response<MutationResponse>
      }
      val newBal = card.balanceSen - quote.fareSen
      val updatedCard = card.copy(balanceSen = newBal)
      cards[uid] = updatedCard
      val tx =
        TransactionDto(
          transactionId = request.transactionId,
          tagUid = uid,
          type = "FARE",
          amountSen = quote.fareSen,
          originCode = quote.origin.code,
          originName = quote.origin.name,
          destinationCode = quote.destination.code,
          destinationName = quote.destination.name,
          stationsTravelled = quote.stationsTravelled,
          balanceAfterSen = newBal,
          createdAt = "2026-12-28T05:02:00Z",
        )
      transactions[request.transactionId] = tx
      historyByCard.getOrPut(uid) { mutableListOf() }.add(0, tx)

      if (dropNextResponseAfterCommit) {
        dropNextResponseAfterCommit = false
        throw IOException("Timed out waiting for response after server commit")
      }
      return Response.success(MutationResponse(false, uid, updatedCard.cardNumber, newBal, tx))
    }

    override suspend fun getHistory(tagUid: String): Response<HistoryResponse> {
      val uid = tagUid.uppercase()
      val card = cards[uid]
      if (card == null) {
        @Suppress("UNCHECKED_CAST")
        return errorJson(404, "Unknown card.") as Response<HistoryResponse>
      }
      return Response.success(
        HistoryResponse(uid, card.cardNumber, card.balanceSen, historyByCard[uid].orEmpty())
      )
    }
  }

  @Test
  fun repeatedTopUpWithSameTransactionIdIsNotAppliedTwice() = runTest {
    val fakeApi = FakePyWalletApi(testStations)
    val repo = WalletRepository { fakeApi }
    repo.registerCard("04AABBCC")

    val first = repo.topUp("04AABBCC", "PY01", 1000, "tx-repeat-topup") as WalletResult.Success
    assertFalse(first.value.duplicate)
    assertEquals(1000, first.value.card.balanceSen)

    val second = repo.topUp("04AABBCC", "PY01", 1000, "tx-repeat-topup") as WalletResult.Success
    assertTrue(second.value.duplicate)
    assertEquals(1000, second.value.card.balanceSen)
  }

  @Test
  fun insufficientBalanceIsRejectedWithRequiredAndCurrentSen() = runTest {
    val fakeApi = FakePyWalletApi(testStations)
    val repo = WalletRepository { fakeApi }
    repo.registerCard("04DDEEFF")

    val res = repo.deduct("04DDEEFF", "PY01", "PY03", "tx-low-bal")
    assertTrue(res is WalletResult.ApiError)
    val err = res as WalletResult.ApiError
    assertEquals(409, err.code)
    assertEquals(135, err.requiredSen)
    assertEquals(0, err.balanceSen)
  }

  @Test
  fun lostConnectionAfterCommitRetriesSafelyWithoutDoubleCharge() = runTest {
    val fakeApi = FakePyWalletApi(testStations)
    val repo = WalletRepository { fakeApi }
    repo.registerCard("04112233")
    repo.topUp("04112233", "PY01", 1000, "tx-seed")

    val pendingFare =
      PendingTransaction.FareDeduction(
        transactionId = "tx-lost-conn-fare",
        tagUid = "04112233",
        originCode = "PY01",
        originName = "Kwasa Damansara",
        destinationCode = "PY03",
        destinationName = "Kampung Selamat",
        estimatedFareSen = 135,
        createdAtEpochMs = 1L,
      )

    // Server commits RM1.35 deduction, then response drops before reaching phone.
    fakeApi.dropNextResponseAfterCommit = true
    val firstAttempt = repo.submitPending(pendingFare)
    assertTrue(firstAttempt is WalletResult.ConnectionError)

    // Safe retry re-sends the exact same transactionId.
    val retryAttempt = repo.submitPending(pendingFare)
    assertTrue(retryAttempt is WalletResult.Success)
    val receipt = (retryAttempt as WalletResult.Success).value
    assertTrue(receipt.duplicate)
    assertEquals(865, receipt.card.balanceSen) // 1000 - 135 charged ONCE!

    // Double check server history has only 2 entries (seed + single fare).
    val history = (repo.getHistory("04112233") as WalletResult.Success).value.second
    assertEquals(2, history.size)
  }
}
