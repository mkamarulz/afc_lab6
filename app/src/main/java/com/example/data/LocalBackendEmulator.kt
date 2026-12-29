package com.example.data

import android.content.Context
import com.example.data.network.CardResponse
import com.example.data.network.DeductRequest
import com.example.data.network.HealthResponse
import com.example.data.network.HistoryResponse
import com.example.data.network.MutationResponse
import com.example.data.network.PyWalletApi
import com.example.data.network.RegisterRequest
import com.example.data.network.TopUpRequest
import com.example.data.network.TransactionDto
import com.example.model.Station
import java.io.IOException
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Response

/**
 * In-app emulator matching the Python Flask + SQLite backend (`server/app.py`) rules:
 * - Same 36 stations list and server-side demo fare calculation (RM1.20 + RM0.15/stop, cap RM6.00)
 * - Integer sen currency storage
 * - Atomic idempotency keyed by `transaction_id`
 * - Rejects duplicates (409), unknown cards (404), invalid stations/amounts (400), insufficient balance (409)
 * - Persists emulated cards & transactions in SharedPreferences so state survives app restarts
 */
class LocalBackendEmulator(
  private val stations: List<Station>,
  context: Context? = null,
) : PyWalletApi {

  private val prefs = context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  private val lock = Any()
  private val random = SecureRandom()

  private val stationsByCode = stations.associateBy { it.code.uppercase() }
  private val cards = linkedMapOf<String, CardResponse>()
  private val transactionsById = linkedMapOf<String, TransactionDto>()
  private val transactionOrderByCard = linkedMapOf<String, MutableList<String>>()

  /** When true, the next top-up or fare commits first, then throws IOException to test safe retry. */
  @Volatile var dropNextResponseAfterCommit: Boolean = false

  init {
    loadFromPrefs()
  }

  override suspend fun health(): Response<HealthResponse> =
    Response.success(HealthResponse(ok = true, stations = stations.size, demo = true))

  override suspend fun registerCard(request: RegisterRequest): Response<CardResponse> =
    synchronized(lock) {
      val tagUid = normalizeUid(request.tagUid)
      if (tagUid.length !in 4..32 || tagUid.any { it !in HEX_CHARS }) {
        return errorResponse(400, "Invalid or missing tag_uid. Use 4-32 hexadecimal characters.")
      }
      val existing = cards[tagUid]
      if (existing != null) {
        return errorResponse(
          409,
          "Card is already registered.",
          """ "card_number":"${escapeJson(existing.cardNumber)}" """,
        )
      }
      val card =
        CardResponse(
          tagUid = tagUid,
          cardNumber = generateMockCardNumber(),
          balanceSen = 0,
          createdAt = utcNowIso(),
        )
      cards[tagUid] = card
      transactionOrderByCard[tagUid] = mutableListOf()
      persistToPrefs()
      Response.success(201, card)
    }

  override suspend fun getBalance(tagUid: String): Response<CardResponse> =
    synchronized(lock) {
      val normalized = normalizeUid(tagUid)
      val card = cards[normalized]
        ?: return errorResponse(404, "Unknown card. Please register this tag first.")
      Response.success(card)
    }

  override suspend fun topUp(request: TopUpRequest): Response<MutationResponse> {
    val shouldDropAfterCommit: Boolean
    val response =
      synchronized(lock) {
        val tagUid = normalizeUid(request.tagUid)
        val stationCode = request.stationCode.trim().uppercase()
        val txId = request.transactionId.trim()

        if (tagUid.isEmpty()) return@synchronized errorResponse(400, "Missing tag_uid.")
        if (txId.isEmpty()) return@synchronized errorResponse(400, "Missing transaction_id.")
        if (request.amountSen <= 0) {
          return@synchronized errorResponse(400, "amount_sen must be a positive integer in sen.")
        }
        val station = stationsByCode[stationCode]
          ?: return@synchronized errorResponse(400, "Unknown station code: $stationCode")

        val existingTx = transactionsById[txId]
        if (existingTx != null) {
          if (existingTx.tagUid != tagUid || existingTx.type != "TOP_UP") {
            return@synchronized errorResponse(409, "transaction_id already used for a different operation.")
          }
          val card = cards.getValue(tagUid)
          return@synchronized Response.success(
            MutationResponse(
              duplicate = true,
              tagUid = card.tagUid,
              cardNumber = card.cardNumber,
              balanceSen = card.balanceSen,
              transaction = existingTx,
            )
          )
        }

        val card = cards[tagUid]
          ?: return@synchronized errorResponse(404, "Unknown card. Please register this tag first.")

        val newBalance = card.balanceSen + request.amountSen
        val updatedCard = card.copy(balanceSen = newBalance)
        val tx =
          TransactionDto(
            transactionId = txId,
            tagUid = tagUid,
            type = "TOP_UP",
            amountSen = request.amountSen,
            stationCode = station.code,
            stationName = station.name,
            balanceAfterSen = newBalance,
            createdAt = utcNowIso(),
          )
        cards[tagUid] = updatedCard
        transactionsById[txId] = tx
        transactionOrderByCard.getOrPut(tagUid) { mutableListOf() }.add(0, txId)
        persistToPrefs()

        Response.success(
          MutationResponse(
            duplicate = false,
            tagUid = tagUid,
            cardNumber = updatedCard.cardNumber,
            balanceSen = newBalance,
            transaction = tx,
          )
        )
      }

    // Drop ONLY if this was a real committed mutation (not an error or duplicate replay)
    if (response.isSuccessful && response.body()?.duplicate == false && dropNextResponseAfterCommit) {
      shouldDropAfterCommit = true
      dropNextResponseAfterCommit = false
    } else {
      shouldDropAfterCommit = false
    }
    if (shouldDropAfterCommit) {
      throw IOException("Emulator simulated dropped response after server commit.")
    }
    return response
  }

  override suspend fun deduct(request: DeductRequest): Response<MutationResponse> {
    val shouldDropAfterCommit: Boolean
    val response =
      synchronized(lock) {
        val tagUid = normalizeUid(request.tagUid)
        val originCode = request.originCode.trim().uppercase()
        val destCode = request.destinationCode.trim().uppercase()
        val txId = request.transactionId.trim()

        if (tagUid.isEmpty()) return@synchronized errorResponse(400, "Missing tag_uid.")
        if (txId.isEmpty()) return@synchronized errorResponse(400, "Missing transaction_id.")

        val quote =
          FareCalculator.calculate(stations, originCode, destCode).getOrElse { exc ->
            return@synchronized errorResponse(400, exc.message ?: "Invalid origin or destination.")
          }

        val existingTx = transactionsById[txId]
        if (existingTx != null) {
          if (existingTx.tagUid != tagUid || existingTx.type != "FARE") {
            return@synchronized errorResponse(409, "transaction_id already used for a different operation.")
          }
          val card = cards.getValue(tagUid)
          return@synchronized Response.success(
            MutationResponse(
              duplicate = true,
              tagUid = card.tagUid,
              cardNumber = card.cardNumber,
              balanceSen = card.balanceSen,
              transaction = existingTx,
            )
          )
        }

        val card = cards[tagUid]
          ?: return@synchronized errorResponse(404, "Unknown card. Please register this tag first.")

        if (card.balanceSen < quote.fareSen) {
          return@synchronized errorResponse(
            409,
            "Insufficient balance.",
            """ "required_sen":${quote.fareSen},"balance_sen":${card.balanceSen} """,
          )
        }

        val newBalance = card.balanceSen - quote.fareSen
        val updatedCard = card.copy(balanceSen = newBalance)
        val tx =
          TransactionDto(
            transactionId = txId,
            tagUid = tagUid,
            type = "FARE",
            amountSen = quote.fareSen,
            originCode = quote.origin.code,
            originName = quote.origin.name,
            destinationCode = quote.destination.code,
            destinationName = quote.destination.name,
            stationsTravelled = quote.stationsTravelled,
            balanceAfterSen = newBalance,
            createdAt = utcNowIso(),
          )
        cards[tagUid] = updatedCard
        transactionsById[txId] = tx
        transactionOrderByCard.getOrPut(tagUid) { mutableListOf() }.add(0, txId)
        persistToPrefs()

        Response.success(
          MutationResponse(
            duplicate = false,
            tagUid = tagUid,
            cardNumber = updatedCard.cardNumber,
            balanceSen = newBalance,
            transaction = tx,
          )
        )
      }

    if (response.isSuccessful && response.body()?.duplicate == false && dropNextResponseAfterCommit) {
      shouldDropAfterCommit = true
      dropNextResponseAfterCommit = false
    } else {
      shouldDropAfterCommit = false
    }
    if (shouldDropAfterCommit) {
      throw IOException("Emulator simulated dropped response after server commit.")
    }
    return response
  }

  override suspend fun getHistory(tagUid: String): Response<HistoryResponse> =
    synchronized(lock) {
      val normalized = normalizeUid(tagUid)
      val card = cards[normalized]
        ?: return errorResponse(404, "Unknown card. Please register this tag first.")
      val txs =
        transactionOrderByCard[normalized]
          .orEmpty()
          .mapNotNull { transactionsById[it] }
      Response.success(
        HistoryResponse(
          tagUid = card.tagUid,
          cardNumber = card.cardNumber,
          balanceSen = card.balanceSen,
          transactions = txs,
        )
      )
    }

  fun listRegisteredCards(): List<CardResponse> = synchronized(lock) { cards.values.toList() }

  fun resetAllData() {
    synchronized(lock) {
      cards.clear()
      transactionsById.clear()
      transactionOrderByCard.clear()
      dropNextResponseAfterCommit = false
      prefs?.edit()?.clear()?.apply()
    }
  }

  private fun generateMockCardNumber(): String {
    repeat(20) {
      val p1 = random.nextInt(9000) + 1000
      val p2 = random.nextInt(9000) + 1000
      val p3 = random.nextInt(9000) + 1000
      val candidate = "PY-$p1-$p2-$p3"
      if (cards.values.none { it.cardNumber == candidate }) {
        return candidate
      }
    }
    return "PY-${System.currentTimeMillis() % 10000}-9999-0001"
  }

  private fun normalizeUid(raw: String): String =
    raw.trim().replace(":", "").replace(" ", "").uppercase(Locale.US)

  private fun utcNowIso(): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
    sdf.timeZone = TimeZone.getTimeZone("UTC")
    return sdf.format(Date())
  }

  private fun escapeJson(value: String): String =
    value.replace("\\", "\\\\").replace("\"", "\\\"")

  private fun <T> errorResponse(code: Int, message: String, extraFields: String = ""): Response<T> {
    val extra = if (extraFields.isBlank()) "" else ",$extraFields"
    val json = """{"error":"${escapeJson(message)}"$extra}"""
    return Response.error<T>(code, json.toResponseBody("application/json".toMediaType()))
  }

  private fun persistToPrefs() {
    val storage = prefs ?: return
    val cardsArray = JSONArray()
    cards.values.forEach { card ->
      cardsArray.put(
        JSONObject()
          .put("tag_uid", card.tagUid)
          .put("card_number", card.cardNumber)
          .put("balance_sen", card.balanceSen)
          .put("created_at", card.createdAt ?: "")
      )
    }
    val txArray = JSONArray()
    transactionsById.values.forEach { tx ->
      txArray.put(
        JSONObject()
          .put("transaction_id", tx.transactionId)
          .put("tag_uid", tx.tagUid)
          .put("type", tx.type)
          .put("amount_sen", tx.amountSen)
          .put("station_code", tx.stationCode ?: JSONObject.NULL)
          .put("station_name", tx.stationName ?: JSONObject.NULL)
          .put("origin_code", tx.originCode ?: JSONObject.NULL)
          .put("origin_name", tx.originName ?: JSONObject.NULL)
          .put("destination_code", tx.destinationCode ?: JSONObject.NULL)
          .put("destination_name", tx.destinationName ?: JSONObject.NULL)
          .put("stations_travelled", tx.stationsTravelled ?: JSONObject.NULL)
          .put("balance_after_sen", tx.balanceAfterSen)
          .put("created_at", tx.createdAt)
      )
    }
    storage.edit()
      .putString(KEY_CARDS, cardsArray.toString())
      .putString(KEY_TXS, txArray.toString())
      .apply()
  }

  private fun loadFromPrefs() {
    val storage = prefs ?: return
    runCatching {
      val cardsRaw = storage.getString(KEY_CARDS, null)
      if (cardsRaw != null) {
        val arr = JSONArray(cardsRaw)
        for (i in 0 until arr.length()) {
          val obj = arr.getJSONObject(i)
          val uid = obj.getString("tag_uid")
          cards[uid] =
            CardResponse(
              tagUid = uid,
              cardNumber = obj.getString("card_number"),
              balanceSen = obj.getInt("balance_sen"),
              createdAt = obj.optString("created_at").takeIf { it.isNotEmpty() },
            )
          transactionOrderByCard[uid] = mutableListOf()
        }
      }
      val txRaw = storage.getString(KEY_TXS, null)
      if (txRaw != null) {
        val arr = JSONArray(txRaw)
        for (i in 0 until arr.length()) {
          val obj = arr.getJSONObject(i)
          val txId = obj.getString("transaction_id")
          val uid = obj.getString("tag_uid")
          val tx =
            TransactionDto(
              transactionId = txId,
              tagUid = uid,
              type = obj.getString("type"),
              amountSen = obj.getInt("amount_sen"),
              stationCode = obj.optNullableString("station_code"),
              stationName = obj.optNullableString("station_name"),
              originCode = obj.optNullableString("origin_code"),
              originName = obj.optNullableString("origin_name"),
              destinationCode = obj.optNullableString("destination_code"),
              destinationName = obj.optNullableString("destination_name"),
              stationsTravelled = if (obj.isNull("stations_travelled")) null else obj.getInt("stations_travelled"),
              balanceAfterSen = obj.getInt("balance_after_sen"),
              createdAt = obj.getString("created_at"),
            )
          transactionsById[txId] = tx
          transactionOrderByCard.getOrPut(uid) { mutableListOf() }.add(0, txId)
        }
      }
    }
  }

  private fun JSONObject.optNullableString(key: String): String? =
    if (isNull(key)) null else optString(key).takeIf { it.isNotEmpty() }

  private companion object {
    const val PREFS_NAME = "py_nfc_wallet_emulator_db"
    const val KEY_CARDS = "cards"
    const val KEY_TXS = "transactions"
    const val HEX_CHARS = "0123456789ABCDEF"
  }
}
