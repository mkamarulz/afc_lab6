package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Commute
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MoneyFormatter
import com.example.model.WalletTransaction
import com.example.ui.WalletUiState
import com.example.ui.components.NfcTapPulseBadge
import com.example.ui.components.StatusMessageBanner
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun HistoryScreen(
  state: WalletUiState,
  onRefresh: () -> Unit,
  onDismissBanner: () -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    modifier = modifier.fillMaxSize().widthIn(max = 600.dp).testTag("history_screen"),
    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    if (state.activeCard != null) {
      item {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 6.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = state.activeCard.cardNumber,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.onPrimary,
              )
              Text(
                text = "Balance: ${MoneyFormatter.formatSen(state.activeCard.balanceSen)} • ${state.history.size} entries",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
              )
            }
            IconButton(
              onClick = onRefresh,
              enabled = !state.historyLoading,
              modifier = Modifier.testTag("refresh_history_button"),
            ) {
              Icon(
                Icons.Filled.Refresh,
                contentDescription = "Refresh history",
                tint = MaterialTheme.colorScheme.secondary,
              )
            }
          }
        }
      }
    }

    item {
      StatusMessageBanner(banner = state.banner, onDismiss = onDismissBanner)
    }

    if (state.historyLoading) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
          Spacer(modifier = Modifier.width(10.dp))
          Text("Loading history…", style = MaterialTheme.typography.bodyMedium)
        }
      }
    }

    if (state.activeCard == null) {
      item {
        Card(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              Icons.Filled.History,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(40.dp),
            )
            Text(stringResource(R.string.history_empty_title), style = MaterialTheme.typography.titleMedium)
            Text(
              stringResource(R.string.history_empty_desc),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
      item {
        NfcTapPulseBadge(
          nfcStatus = state.nfcStatus,
          prompt = "Tap a registered NFC tag to view its history.",
        )
      }
    } else if (state.history.isEmpty() && !state.historyLoading) {
      item {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = stringResource(R.string.history_no_tx),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(20.dp),
          )
        }
      }
    } else {
      items(state.history, key = { it.transactionId }) { tx ->
        TransactionRowCard(tx = tx)
      }
    }

    item { Spacer(modifier = Modifier.height(8.dp)) }
  }
}

@Composable
private fun TransactionRowCard(tx: WalletTransaction) {
  val isTopUp = tx.type == "TOP_UP"
  val accentColor =
    if (isTopUp) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
  val iconBg =
    if (isTopUp) MaterialTheme.colorScheme.tertiaryContainer
    else MaterialTheme.colorScheme.errorContainer

  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth().testTag("history_item_${tx.transactionId}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier.size(40.dp).clip(CircleShape).background(iconBg),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = if (isTopUp) Icons.Filled.ArrowDownward else Icons.Filled.Commute,
          contentDescription = if (isTopUp) "Top up" else "Fare deduction",
          tint = accentColor,
          modifier = Modifier.size(20.dp),
        )
      }
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
          text = if (isTopUp) "Top Up" else "Fare Deduction",
          style = MaterialTheme.typography.titleSmall,
        )
        val stationSummary =
          if (isTopUp) {
            "${tx.stationCode.orEmpty()} ${tx.stationName.orEmpty()}".trim()
          } else {
            val from = "${tx.originCode.orEmpty()} ${tx.originName.orEmpty()}".trim()
            val to = "${tx.destinationCode.orEmpty()} ${tx.destinationName.orEmpty()}".trim()
            "$from → $to"
          }
        Text(
          text = stationSummary,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "Balance after: ${MoneyFormatter.formatSen(tx.balanceAfterSen)} • ${MoneyFormatter.formatTimestamp(tx.createdAt)}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "ID: ${tx.transactionId.take(12)}…",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        )
      }
      Text(
        text =
          if (isTopUp) "+${MoneyFormatter.formatSen(tx.amountSen)}"
          else "-${MoneyFormatter.formatSen(tx.amountSen)}",
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = accentColor,
      )
    }
  }
}
