package com.example

import com.example.data.LocalBackendEmulator
import com.example.data.WalletRepository
import com.example.model.PendingTransaction
import com.example.model.Station
import com.example.model.WalletResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalBackendEmulatorTest {
  private val sampleStations =
    listOf(
      Station("PY01", "Kwasa Damansara"),
      Station("PY03", "Kampung Selamat"),
      Station("PY04", "Sungai Buloh"),
      Station("PY24", "Chan Sow Lin"),
      Station("PY27", "Kuchai"),
    )

  @Test
  fun registerDuplicateTopUpAndFareFollowFlaskServerRules() = runTest {
    val emulator = LocalBackendEmulator(stations = sampleStations)
    val repo = WalletRepository { emulator }

    // Unknown card rejected
    val unknown = repo.getBalance("04A1B2C3")
    assertTrue(unknown is WalletResult.ApiError)
    assertEquals(404, (unknown as WalletResult.ApiError).code)

    // Register succeeds and duplicate fails with 409
    val registered = repo.registerCard("04a1b2c3") as WalletResult.Success
    assertEquals("04A1B2C3", registered.value.tagUid)
    assertEquals(0, registered.value.balanceSen)
    assertTrue(registered.value.cardNumber.startsWith("PY-"))

    val dup = repo.registerCard("04:A1:B2:C3")
    assertTrue(dup is WalletResult.ApiError)
    assertEquals(409, (dup as WalletResult.ApiError).code)

    // Insufficient balance rejected
    val lowBal = repo.deduct("04A1B2C3", "PY01", "PY03", "tx-low")
    assertTrue(lowBal is WalletResult.ApiError)
    val lowErr = lowBal as WalletResult.ApiError
    assertEquals(409, lowErr.code)
    assertEquals(135, lowErr.requiredSen)

    // Top-up is idempotent
    val top1 = repo.topUp("04A1B2C3", "PY01", 1000, "tx-top-1") as WalletResult.Success
    assertFalse(top1.value.duplicate)
    assertEquals(1000, top1.value.card.balanceSen)

    val top2 = repo.topUp("04A1B2C3", "PY01", 1000, "tx-top-1") as WalletResult.Success
    assertTrue(top2.value.duplicate)
    assertEquals(1000, top2.value.card.balanceSen)

    // Deduct uses server-side list position fare (PY01 idx 0 -> PY03 idx 1 = 135 sen)
    val fare = repo.deduct("04A1B2C3", "PY01", "PY03", "tx-fare-1") as WalletResult.Success
    assertEquals(135, fare.value.transaction.amountSen)
    assertEquals(865, fare.value.card.balanceSen)

    // Dropped response simulation triggers safe retry with identical transactionId
    val pending =
      PendingTransaction.FareDeduction(
        transactionId = "tx-fare-drop",
        tagUid = "04A1B2C3",
        originCode = "PY24",
        originName = "Chan Sow Lin",
        destinationCode = "PY27",
        destinationName = "Kuchai",
        estimatedFareSen = 135,
        createdAtEpochMs = 10L,
      )
    emulator.dropNextResponseAfterCommit = true
    assertTrue(repo.submitPending(pending) is WalletResult.ConnectionError)

    val retried = repo.submitPending(pending) as WalletResult.Success
    assertTrue(retried.value.duplicate)
    assertEquals(730, retried.value.card.balanceSen) // 865 - 135 charged once

    // Reset clears all emulated records
    emulator.resetAllData()
    assertTrue(emulator.listRegisteredCards().isEmpty())
    assertTrue(repo.getBalance("04A1B2C3") is WalletResult.ApiError)
  }
}
