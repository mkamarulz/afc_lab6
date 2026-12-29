package com.example

import android.nfc.NfcAdapter
import android.nfc.Tag
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.data.MoneyFormatter
import com.example.model.NfcStatus
import com.example.ui.PyNfcWalletApp
import com.example.ui.WalletViewModel
import com.example.ui.theme.PyNfcWalletTheme

class MainActivity : ComponentActivity(), NfcAdapter.ReaderCallback {
  private val viewModel: WalletViewModel by viewModels()
  private var nfcAdapter: NfcAdapter? = null

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    nfcAdapter = NfcAdapter.getDefaultAdapter(this)
    refreshNfcStatus()

    setContent {
      PyNfcWalletTheme {
        PyNfcWalletApp(viewModel = viewModel)
      }
    }
  }

  override fun onResume() {
    super.onResume()
    val adapter = nfcAdapter
    refreshNfcStatus()
    if (adapter != null && adapter.isEnabled) {
      // Read tag ID only for blank NTAG / MIFARE test tags; balance always lives on the server.
      adapter.enableReaderMode(
        this,
        this,
        NfcAdapter.FLAG_READER_NFC_A or
          NfcAdapter.FLAG_READER_NFC_B or
          NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK,
        null,
      )
    }
  }

  override fun onPause() {
    super.onPause()
    nfcAdapter?.disableReaderMode(this)
  }

  override fun onTagDiscovered(tag: Tag) {
    val uidBytes = tag.id ?: return
    if (uidBytes.isEmpty()) return
    val hexUid = MoneyFormatter.formatTagUid(uidBytes)
    runOnUiThread {
      viewModel.onTagTapped(hexUid)
    }
  }

  private fun refreshNfcStatus() {
    val adapter = nfcAdapter
    val status =
      when {
        adapter == null -> NfcStatus.UNAVAILABLE
        adapter.isEnabled -> NfcStatus.AVAILABLE_ENABLED
        else -> NfcStatus.AVAILABLE_DISABLED
      }
    viewModel.updateNfcStatus(status)
  }
}
