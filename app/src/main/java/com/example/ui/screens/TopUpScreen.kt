package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MoneyFormatter
import com.example.model.Station
import com.example.ui.WalletUiState
import com.example.ui.components.NfcTapPulseBadge
import com.example.ui.components.PendingRetryBanner
import com.example.ui.components.StationCodeChip
import com.example.ui.components.StationPickerSheet
import com.example.ui.components.StatusMessageBanner

private val TOP_UP_OPTIONS_SEN = listOf(1000, 2000, 5000) // RM10, RM20, RM50

@Composable
fun TopUpScreen(
  state: WalletUiState,
  onSelectStation: (Station) -> Unit,
  onSelectAmount: (Int) -> Unit,
  onRetryPending: () -> Unit,
  onDismissPending: () -> Unit,
  onDismissBanner: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showStationSheet by remember { mutableStateOf(false) }

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 16.dp)
        .widthIn(max = 600.dp)
        .testTag("top_up_screen"),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Current card summary bar
    if (state.activeCard != null) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text("Current Card", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(state.activeCard.cardNumber, style = MaterialTheme.typography.titleSmall)
          }
          Text(
            text = MoneyFormatter.formatSen(state.activeCard.balanceSen),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.tertiary,
          )
        }
      }
    }

    // Station selector
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text("Top-up Station", style = MaterialTheme.typography.titleMedium)
      Card(
        modifier =
          Modifier.fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable { showStationSheet = true }
            .testTag("top_up_station_picker"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          if (state.topUpStation != null) {
            StationCodeChip(code = state.topUpStation.code)
            Text(
              text = state.topUpStation.name,
              style = MaterialTheme.typography.bodyLarge,
              modifier = Modifier.weight(1f),
            )
          } else {
            Icon(Icons.Filled.Place, contentDescription = null)
            Text("Choose station", modifier = Modifier.weight(1f))
          }
          Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Pick station")
        }
      }
    }

    // Amount selector (RM10, RM20, RM50)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text("Select Amount", style = MaterialTheme.typography.titleMedium)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        TOP_UP_OPTIONS_SEN.forEach { amountSen ->
          val selected = state.topUpAmountSen == amountSen
          Surface(
            modifier =
              Modifier.weight(1f)
                .heightIn(min = 76.dp)
                .clickable { onSelectAmount(amountSen) }
                .testTag("top_up_amount_$amountSen"),
            shape = RoundedCornerShape(18.dp),
            color =
              if (selected) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.surface,
            border =
              BorderStroke(
                width = if (selected) 2.dp else 1.dp,
                color =
                  if (selected) MaterialTheme.colorScheme.secondary
                  else MaterialTheme.colorScheme.outlineVariant,
              ),
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              Text(
                text = "RM${amountSen / 100}",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color =
                  if (selected) MaterialTheme.colorScheme.onPrimary
                  else MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "$amountSen sen",
                style = MaterialTheme.typography.labelSmall,
                color =
                  if (selected) MaterialTheme.colorScheme.secondary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }

    // Ready summary card
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "Ready to credit on tap",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
          )
          Text(
            text = state.topUpStation?.name ?: "Select station",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
        }
        Text(
          text = "+${MoneyFormatter.formatSen(state.topUpAmountSen)}",
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
      }
    }

    if (state.isLoading) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
        Spacer(modifier = Modifier.width(10.dp))
        Text("Sending top-up to server…", style = MaterialTheme.typography.bodyMedium)
      }
    }

    PendingRetryBanner(
      pending = state.pendingTransaction,
      isLoading = state.isLoading,
      onRetry = onRetryPending,
      onDismiss = onDismissPending,
    )

    StatusMessageBanner(banner = state.banner, onDismiss = onDismissBanner)

    NfcTapPulseBadge(
      nfcStatus = state.nfcStatus,
      prompt = stringResource(R.string.top_up_tap_prompt),
    )

    Text(
      text = "Each tap generates a unique transaction ID so network retries never credit twice.",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.height(8.dp))
  }

  if (showStationSheet) {
    StationPickerSheet(
      title = "Select Top-up Station",
      stations = state.stations,
      selectedCode = state.topUpStation?.code,
      onSelect = onSelectStation,
      onDismiss = { showStationSheet = false },
    )
  }
}
