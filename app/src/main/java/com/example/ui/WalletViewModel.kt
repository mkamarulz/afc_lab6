package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FareCalculator
import com.example.data.LocalBackendEmulator
import com.example.data.MoneyFormatter
import com.example.data.StationRepository
import com.example.data.WalletPreferences
import com.example.data.WalletRepository
import com.example.data.network.PyWalletApi
import com.example.data.network.WalletApiFactory
import com.example.model.AppRoute
import com.example.model.BannerMessage
import com.example.model.CardInfo
import com.example.model.FareQuote
import com.example.model.NfcStatus
import com.example.model.PendingTransaction
import com.example.model.Station
import com.example.model.WalletResult
import com.example.model.WalletTransaction
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WalletUiState(
  val stations: List<Station> = emptyList(),
  val nfcStatus: NfcStatus = NfcStatus.UNAVAILABLE,
  val activeRoute: AppRoute = AppRoute.WALLET,
  val serverUrl: String = WalletApiFactory.DEFAULT_EMULATOR_URL,
  val useEmulatorBackend: Boolean = false,
  val emulateDropNextResponse: Boolean = false,
  val emulatedTagUids: List<String> = emptyList(),
  val serverConnected: Boolean? = null,
  val serverCheckMessage: String? = null,
  val isLoading: Boolean = false,
  val lastTappedUid: String? = null,
  val activeCard: CardInfo? = null,
  val history: List<WalletTransaction> = emptyList(),
  val historyLoading: Boolean = false,
  val banner: BannerMessage? = null,
  val pendingTransaction: PendingTransaction? = null,
  val unregisteredUidPrompt: String? = null,
  // Top up form state
  val topUpStation: Station? = null,
  val topUpAmountSen: Int = 1000, // RM10 default
  // Fare form state
  val fareOrigin: Station? = null,
  val fareDestination: Station? = null,
  val fareQuote: FareQuote? = null,
  val fareError: String? = null,
  // Stations search
  val stationSearchQuery: String = "",
)

class WalletViewModel(application: Application) : AndroidViewModel(application) {
  private val stationRepository = StationRepository(application)
  private val preferences = WalletPreferences(application)
  private val stations = stationRepository.loadStations()
  private val backendEmulator = LocalBackendEmulator(stations = stations, context = application)

  @Volatile
  private var currentApi: PyWalletApi =
    if (preferences.isUseEmulatorBackend()) {
      backendEmulator
    } else {
      WalletApiFactory.create(preferences.getServerUrl())
    }

  private val repository = WalletRepository(apiProvider = { currentApi })

  private val _uiState = MutableStateFlow(WalletUiState())
  val uiState: StateFlow<WalletUiState> = _uiState.asStateFlow()

  init {
    val defaultOrigin = stations.firstOrNull { it.code == "PY01" } ?: stations.firstOrNull()
    val defaultDestination = stations.firstOrNull { it.code == "PY23" } ?: stations.lastOrNull()
    val defaultTopUpStation = stations.firstOrNull { it.code == "PY17" } ?: stations.firstOrNull()
    val savedUrl = preferences.getServerUrl()
    val useEmulator = preferences.isUseEmulatorBackend()
    val savedPending = preferences.loadPendingTransaction()

    val initialQuote =
      if (defaultOrigin != null && defaultDestination != null) {
        FareCalculator.calculate(stations, defaultOrigin.code, defaultDestination.code).getOrNull()
      } else {
        null
      }

    _uiState.value =
      WalletUiState(
        stations = stations,
        serverUrl = savedUrl,
        useEmulatorBackend = useEmulator,
        emulateDropNextResponse = backendEmulator.dropNextResponseAfterCommit,
        emulatedTagUids = backendEmulator.listRegisteredCards().map { it.tagUid },
        serverConnected = if (useEmulator) true else null,
        serverCheckMessage = if (useEmulator) "Built-in emulator active (${stations.size} stations)" else null,
        pendingTransaction = savedPending,
        topUpStation = defaultTopUpStation,
        fareOrigin = defaultOrigin,
        fareDestination = defaultDestination,
        fareQuote = initialQuote,
      )
  }

  fun updateNfcStatus(status: NfcStatus) {
    _uiState.update { it.copy(nfcStatus = status) }
  }

  fun setActiveRoute(route: AppRoute) {
    _uiState.update { it.copy(activeRoute = route, unregisteredUidPrompt = null) }
  }

  fun dismissBanner() {
    _uiState.update { it.copy(banner = null) }
  }

  fun dismissUnregisteredPrompt() {
    _uiState.update { it.copy(unregisteredUidPrompt = null) }
  }

  fun dismissPendingTransaction() {
    preferences.savePendingTransaction(null)
    _uiState.update { it.copy(pendingTransaction = null) }
  }

  fun setUseEmulatorBackend(enabled: Boolean) {
    preferences.setUseEmulatorBackend(enabled)
    currentApi =
      if (enabled) {
        backendEmulator
      } else {
        WalletApiFactory.create(_uiState.value.serverUrl)
      }
    _uiState.update {
      it.copy(
        useEmulatorBackend = enabled,
        emulateDropNextResponse = backendEmulator.dropNextResponseAfterCommit,
        emulatedTagUids = backendEmulator.listRegisteredCards().map { c -> c.tagUid },
        serverConnected = if (enabled) true else null,
        serverCheckMessage =
          if (enabled) "Built-in emulator active (${it.stations.size} stations)"
          else null,
        banner =
          BannerMessage.Info(
            title = if (enabled) "Built-in emulator enabled" else "Switched to Flask HTTP server",
            detail =
              if (enabled) "Requests run against the local on-device backend emulator."
              else "Requests now target ${_uiState.value.serverUrl}.",
          ),
      )
    }
    if (!enabled) {
      testServerConnection()
    }
  }

  fun setSimulateDropNextResponse(enabled: Boolean) {
    backendEmulator.dropNextResponseAfterCommit = enabled
    _uiState.update { it.copy(emulateDropNextResponse = enabled) }
  }

  fun resetEmulatorData() {
    backendEmulator.resetAllData()
    preferences.savePendingTransaction(null)
    _uiState.update {
      it.copy(
        emulatedTagUids = emptyList(),
        emulateDropNextResponse = false,
        activeCard = if (it.useEmulatorBackend) null else it.activeCard,
        history = if (it.useEmulatorBackend) emptyList() else it.history,
        pendingTransaction = if (it.useEmulatorBackend) null else it.pendingTransaction,
        banner = BannerMessage.Info("Emulator reset", "All emulated cards and transactions were cleared."),
      )
    }
  }

  fun updateServerUrl(newUrl: String) {
    val normalized = WalletApiFactory.normalizeBaseUrl(newUrl)
    preferences.setServerUrl(normalized)
    if (!_uiState.value.useEmulatorBackend) {
      currentApi = WalletApiFactory.create(normalized)
    }
    _uiState.update {
      it.copy(
        serverUrl = normalized,
        serverConnected = if (it.useEmulatorBackend) true else null,
        serverCheckMessage =
          if (it.useEmulatorBackend) "Built-in emulator active (${it.stations.size} stations)" else null,
      )
    }
    if (!_uiState.value.useEmulatorBackend) {
      testServerConnection()
    }
  }

  fun testServerConnection() {
    viewModelScope.launch {
      _uiState.update { it.copy(serverCheckMessage = "Checking server…", serverConnected = null) }
      when (val result = repository.checkHealth()) {
        is WalletResult.Success -> {
          val modeLabel = if (_uiState.value.useEmulatorBackend) "Built-in emulator" else "Connected"
          _uiState.update {
            it.copy(
              serverConnected = true,
              serverCheckMessage = "$modeLabel (${result.value} stations loaded)",
            )
          }
        }
        is WalletResult.ApiError -> {
          _uiState.update {
            it.copy(serverConnected = false, serverCheckMessage = result.message)
          }
        }
        is WalletResult.ConnectionError -> {
          _uiState.update {
            it.copy(
              serverConnected = false,
              serverCheckMessage = "Cannot reach ${_uiState.value.serverUrl}",
            )
          }
        }
      }
    }
  }

  fun selectTopUpStation(station: Station) {
    _uiState.update { it.copy(topUpStation = station) }
  }

  fun selectTopUpAmount(amountSen: Int) {
    _uiState.update { it.copy(topUpAmountSen = amountSen) }
  }

  fun selectFareOrigin(station: Station) {
    _uiState.update { state ->
      val result =
        state.fareDestination?.let { dest ->
          FareCalculator.calculate(state.stations, station.code, dest.code)
        }
      state.copy(
        fareOrigin = station,
        fareQuote = result?.getOrNull(),
        fareError = result?.exceptionOrNull()?.message,
      )
    }
  }

  fun selectFareDestination(station: Station) {
    _uiState.update { state ->
      val result =
        state.fareOrigin?.let { origin ->
          FareCalculator.calculate(state.stations, origin.code, station.code)
        }
      state.copy(
        fareDestination = station,
        fareQuote = result?.getOrNull(),
        fareError = result?.exceptionOrNull()?.message,
      )
    }
  }

  fun swapFareStations() {
    _uiState.update { state ->
      val newOrigin = state.fareDestination
      val newDest = state.fareOrigin
      val result =
        if (newOrigin != null && newDest != null) {
          FareCalculator.calculate(state.stations, newOrigin.code, newDest.code)
        } else {
          null
        }
      state.copy(
        fareOrigin = newOrigin,
        fareDestination = newDest,
        fareQuote = result?.getOrNull(),
        fareError = result?.exceptionOrNull()?.message,
      )
    }
  }

  fun updateStationSearch(query: String) {
    _uiState.update { it.copy(stationSearchQuery = query) }
  }

  /** Called by MainActivity when a real NFC tag is tapped in reader mode. */
  fun onTagTapped(tagUid: String) {
    val state = _uiState.value
    if (state.isLoading) return
    _uiState.update { it.copy(lastTappedUid = tagUid, unregisteredUidPrompt = null) }

    when (state.activeRoute) {
      AppRoute.REGISTER -> registerTag(tagUid)
      AppRoute.WALLET -> fetchBalance(tagUid)
      AppRoute.TOP_UP -> performTopUp(tagUid)
      AppRoute.FARE -> performFareDeduction(tagUid)
      AppRoute.HISTORY -> fetchHistory(tagUid)
      AppRoute.STATIONS -> fetchBalance(tagUid)
    }
  }

  fun refreshActiveCardHistory() {
    val uid = _uiState.value.activeCard?.tagUid ?: _uiState.value.lastTappedUid ?: return
    fetchHistory(uid)
  }

  fun refreshActiveCardBalance() {
    val uid = _uiState.value.activeCard?.tagUid ?: _uiState.value.lastTappedUid ?: return
    fetchBalance(uid)
  }

  private fun registerTag(tagUid: String) {
    viewModelScope.launch {
      _uiState.update { it.copy(isLoading = true, banner = null) }
      when (val result = repository.registerCard(tagUid)) {
        is WalletResult.Success -> {
          val card = result.value
          _uiState.update {
            it.copy(
              isLoading = false,
              activeCard = card,
              history = emptyList(),
              emulatedTagUids = backendEmulator.listRegisteredCards().map { c -> c.tagUid },
              banner =
                BannerMessage.Success(
                  title = "Card registered",
                  detail = "Mock card ${card.cardNumber} linked to tag ${card.tagUid}. Balance: ${MoneyFormatter.formatSen(card.balanceSen)}.",
                ),
            )
          }
        }
        is WalletResult.ApiError -> {
          _uiState.update {
            it.copy(
              isLoading = false,
              banner =
                BannerMessage.Error(
                  title = if (result.code == 409) "Already registered" else "Registration failed",
                  detail = result.message,
                ),
            )
          }
        }
        is WalletResult.ConnectionError -> {
          _uiState.update {
            it.copy(
              isLoading = false,
              banner = BannerMessage.Error("Server unreachable", result.message),
            )
          }
        }
      }
    }
  }

  private fun fetchBalance(tagUid: String) {
    viewModelScope.launch {
      _uiState.update { it.copy(isLoading = true, banner = null) }
      when (val result = repository.getBalance(tagUid)) {
        is WalletResult.Success -> {
          val card = result.value
          _uiState.update {
            it.copy(
              isLoading = false,
              activeCard = card,
              banner =
                BannerMessage.Success(
                  title = "Balance updated",
                  detail = "${card.cardNumber} • ${MoneyFormatter.formatSen(card.balanceSen)}",
                ),
            )
          }
          // Silently refresh history for the newly tapped card
          fetchHistory(tagUid, showBannerOnSuccess = false)
        }
        is WalletResult.ApiError -> {
          _uiState.update {
            it.copy(
              isLoading = false,
              unregisteredUidPrompt = if (result.code == 404) tagUid else null,
              banner =
                BannerMessage.Error(
                  title = if (result.code == 404) "Unknown card" else "Balance check failed",
                  detail = result.message,
                ),
            )
          }
        }
        is WalletResult.ConnectionError -> {
          _uiState.update {
            it.copy(
              isLoading = false,
              banner = BannerMessage.Error("Server unreachable", result.message),
            )
          }
        }
      }
    }
  }

  private fun fetchHistory(tagUid: String, showBannerOnSuccess: Boolean = true) {
    viewModelScope.launch {
      _uiState.update { it.copy(historyLoading = true) }
      when (val result = repository.getHistory(tagUid)) {
        is WalletResult.Success -> {
          val (card, txs) = result.value
          _uiState.update {
            it.copy(
              historyLoading = false,
              activeCard = card,
              history = txs,
              banner =
                if (showBannerOnSuccess) {
                  BannerMessage.Info(
                    title = "History loaded",
                    detail = "${txs.size} transaction${if (txs.size == 1) "" else "s"} for ${card.cardNumber}",
                  )
                } else {
                  it.banner
                },
            )
          }
        }
        is WalletResult.ApiError -> {
          _uiState.update {
            it.copy(
              historyLoading = false,
              unregisteredUidPrompt = if (result.code == 404) tagUid else null,
              banner =
                BannerMessage.Error(
                  title = if (result.code == 404) "Unknown card" else "Failed to load history",
                  detail = result.message,
                ),
            )
          }
        }
        is WalletResult.ConnectionError -> {
          _uiState.update {
            it.copy(
              historyLoading = false,
              banner = BannerMessage.Error("Server unreachable", result.message),
            )
          }
        }
      }
    }
  }

  private fun performTopUp(tagUid: String) {
    val state = _uiState.value
    val station = state.topUpStation
    if (station == null) {
      _uiState.update {
        it.copy(banner = BannerMessage.Error("Select station", "Please pick a top-up station first."))
      }
      return
    }
    if (state.pendingTransaction != null) {
      _uiState.update {
        it.copy(
          banner =
            BannerMessage.Info(
              title = "Pending retry exists",
              detail = "Use Retry Safely or dismiss the pending transaction before starting a new tap.",
            )
        )
      }
      return
    }
    val tx =
      PendingTransaction.TopUp(
        transactionId = UUID.randomUUID().toString(),
        tagUid = tagUid,
        stationCode = station.code,
        stationName = station.name,
        amountSen = state.topUpAmountSen,
        createdAtEpochMs = System.currentTimeMillis(),
      )
    executeMutation(tx)
  }

  private fun performFareDeduction(tagUid: String) {
    val state = _uiState.value
    val quote = state.fareQuote
    if (quote == null) {
      _uiState.update {
        it.copy(
          banner =
            BannerMessage.Error(
              title = "Invalid trip",
              detail = state.fareError ?: "Please pick two different stations first.",
            )
        )
      }
      return
    }
    if (state.pendingTransaction != null) {
      _uiState.update {
        it.copy(
          banner =
            BannerMessage.Info(
              title = "Pending retry exists",
              detail = "Use Retry Safely or dismiss the pending transaction before starting a new tap.",
            )
        )
      }
      return
    }
    val tx =
      PendingTransaction.FareDeduction(
        transactionId = UUID.randomUUID().toString(),
        tagUid = tagUid,
        originCode = quote.origin.code,
        originName = quote.origin.name,
        destinationCode = quote.destination.code,
        destinationName = quote.destination.name,
        estimatedFareSen = quote.fareSen,
        createdAtEpochMs = System.currentTimeMillis(),
      )
    executeMutation(tx)
  }

  /** Re-sends the exact same pending transaction (preserving transaction_id for idempotency). */
  fun retryPendingTransaction() {
    val pending = _uiState.value.pendingTransaction ?: return
    if (_uiState.value.isLoading) return
    executeMutation(pending)
  }

  private fun executeMutation(tx: PendingTransaction) {
    preferences.savePendingTransaction(tx)
    viewModelScope.launch {
      _uiState.update { it.copy(isLoading = true, banner = null, pendingTransaction = tx) }
      when (val result = repository.submitPending(tx)) {
        is WalletResult.Success -> {
          preferences.savePendingTransaction(null)
          val receipt = result.value
          val label =
            if (receipt.transaction.type == "TOP_UP") {
              "Top-up ${MoneyFormatter.formatSen(receipt.transaction.amountSen)}"
            } else {
              "Fare ${MoneyFormatter.formatSen(receipt.transaction.amountSen)}"
            }
          val dupNote = if (receipt.duplicate) " (duplicate safely ignored)" else ""
          _uiState.update {
            it.copy(
              isLoading = false,
              pendingTransaction = null,
              activeCard = receipt.card,
              emulateDropNextResponse = backendEmulator.dropNextResponseAfterCommit,
              emulatedTagUids = backendEmulator.listRegisteredCards().map { c -> c.tagUid },
              banner =
                BannerMessage.Success(
                  title = if (receipt.duplicate) "Already processed" else "Transaction complete",
                  detail =
                    "$label$dupNote • New balance: ${MoneyFormatter.formatSen(receipt.card.balanceSen)}",
                ),
            )
          }
          fetchHistory(receipt.card.tagUid, showBannerOnSuccess = false)
        }
        is WalletResult.ApiError -> {
          // Definitive server rejection (e.g., 404 unknown card, 409 insufficient balance, 400 invalid)
          preferences.savePendingTransaction(null)
          val detail =
            if (result.requiredSen != null && result.balanceSen != null) {
              "${result.message} Need ${MoneyFormatter.formatSen(result.requiredSen)}, balance is ${MoneyFormatter.formatSen(result.balanceSen)}."
            } else {
              result.message
            }
          _uiState.update {
            it.copy(
              isLoading = false,
              pendingTransaction = null,
              emulateDropNextResponse = backendEmulator.dropNextResponseAfterCommit,
              unregisteredUidPrompt = if (result.code == 404) tx.tagUid else null,
              banner =
                BannerMessage.Error(
                  title = if (result.code == 409) "Declined" else "Transaction failed",
                  detail = detail,
                ),
            )
          }
        }
        is WalletResult.ConnectionError -> {
          // Keep pending transaction with identical transactionId for safe idempotent retry!
          _uiState.update {
            it.copy(
              isLoading = false,
              pendingTransaction = tx,
              emulateDropNextResponse = backendEmulator.dropNextResponseAfterCommit,
              banner =
                BannerMessage.Error(
                  title = "Connection lost",
                  detail = "Could not confirm with server. Tap Retry Safely to resend ID ${tx.transactionId.take(8)}… without double-charging.",
                ),
            )
          }
        }
      }
    }
  }
}
