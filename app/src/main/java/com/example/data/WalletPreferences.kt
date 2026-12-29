package com.example.data

import android.content.Context
import com.example.data.network.WalletApiFactory
import com.example.model.PendingTransaction
import org.json.JSONObject

class WalletPreferences(context: Context) {
  private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  fun getServerUrl(): String {
    return prefs.getString(KEY_SERVER_URL, WalletApiFactory.DEFAULT_EMULATOR_URL)
      ?: WalletApiFactory.DEFAULT_EMULATOR_URL
  }

  fun setServerUrl(url: String) {
    prefs.edit().putString(KEY_SERVER_URL, WalletApiFactory.normalizeBaseUrl(url)).apply()
  }

  fun isUseEmulatorBackend(): Boolean {
    return prefs.getBoolean(KEY_USE_EMULATOR_BACKEND, false)
  }

  fun setUseEmulatorBackend(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_USE_EMULATOR_BACKEND, enabled).apply()
  }

  fun savePendingTransaction(tx: PendingTransaction?) {
    if (tx == null) {
      prefs.edit().remove(KEY_PENDING_TX).apply()
      return
    }
    val json = JSONObject()
    json.put("transactionId", tx.transactionId)
    json.put("tagUid", tx.tagUid)
    json.put("createdAtEpochMs", tx.createdAtEpochMs)
    when (tx) {
      is PendingTransaction.TopUp -> {
        json.put("kind", "TOP_UP")
        json.put("stationCode", tx.stationCode)
        json.put("stationName", tx.stationName)
        json.put("amountSen", tx.amountSen)
      }
      is PendingTransaction.FareDeduction -> {
        json.put("kind", "FARE")
        json.put("originCode", tx.originCode)
        json.put("originName", tx.originName)
        json.put("destinationCode", tx.destinationCode)
        json.put("destinationName", tx.destinationName)
        json.put("estimatedFareSen", tx.estimatedFareSen)
      }
    }
    prefs.edit().putString(KEY_PENDING_TX, json.toString()).apply()
  }

  fun loadPendingTransaction(): PendingTransaction? {
    val raw = prefs.getString(KEY_PENDING_TX, null) ?: return null
    return runCatching {
        val json = JSONObject(raw)
        val kind = json.getString("kind")
        val txId = json.getString("transactionId")
        val tagUid = json.getString("tagUid")
        val epochMs = json.getLong("createdAtEpochMs")
        when (kind) {
          "TOP_UP" ->
            PendingTransaction.TopUp(
              transactionId = txId,
              tagUid = tagUid,
              stationCode = json.getString("stationCode"),
              stationName = json.getString("stationName"),
              amountSen = json.getInt("amountSen"),
              createdAtEpochMs = epochMs,
            )
          "FARE" ->
            PendingTransaction.FareDeduction(
              transactionId = txId,
              tagUid = tagUid,
              originCode = json.getString("originCode"),
              originName = json.getString("originName"),
              destinationCode = json.getString("destinationCode"),
              destinationName = json.getString("destinationName"),
              estimatedFareSen = json.getInt("estimatedFareSen"),
              createdAtEpochMs = epochMs,
            )
          else -> null
        }
      }
      .getOrNull()
  }

  private companion object {
    const val PREFS_NAME = "py_nfc_wallet_prefs"
    const val KEY_SERVER_URL = "server_url"
    const val KEY_PENDING_TX = "pending_transaction"
    const val KEY_USE_EMULATOR_BACKEND = "use_emulator_backend"
  }
}
