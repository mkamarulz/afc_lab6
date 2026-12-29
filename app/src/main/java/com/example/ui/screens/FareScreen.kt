package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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

@Composable
fun FareScreen(
  state: WalletUiState,
  onSelectOrigin: (Station) -> Unit,
  onSelectDestination: (Station) -> Unit,
  onSwapStations: () -> Unit,
  onRetryPending: () -> Unit,
  onDismissPending: () -> Unit,
  onDismissBanner: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var pickerTarget by remember { mutableStateOf<String?>(null) }

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 16.dp)
        .widthIn(max = 600.dp)
        .testTag("fare_screen"),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Origin / Destination picker card with swap button
    Card(
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Plan Trip", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(6.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            StationSelectorRow(
              label = "ORIGIN",
              dotColor = MaterialTheme.colorScheme.tertiary,
              station = state.fareOrigin,
              onClick = { pickerTarget = "origin" },
              modifier = Modifier.testTag("fare_origin_picker"),
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            StationSelectorRow(
              label = "DESTINATION",
              dotColor = MaterialTheme.colorScheme.secondary,
              station = state.fareDestination,
              onClick = { pickerTarget = "destination" },
              modifier = Modifier.testTag("fare_destination_picker"),
            )
          }
          Spacer(modifier = Modifier.width(6.dp))
          IconButton(
            onClick = onSwapStations,
            modifier = Modifier.testTag("fare_swap_button"),
          ) {
            Box(
              modifier =
                Modifier.size(40.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.surfaceContainerHigh),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.SwapVert,
                contentDescription = stringResource(R.string.action_swap_stations),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp),
              )
            }
          }
        }
      }
    }

    // Fare calculation breakdown card
    val quote = state.fareQuote
    if (quote != null) {
      Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth().testTag("fare_quote_card"),
      ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = MaterialTheme.colorScheme.secondary,
            ) {
              Text(
                text = stringResource(R.string.demo_fare_label),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSecondary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
            if (quote.isCapped) {
              Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.White.copy(alpha = 0.16f),
              ) {
                Text(
                  text = "Capped RM6.00",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
          ) {
            Column {
              Text(
                text = "${quote.stationsTravelled} station${if (quote.stationsTravelled == 1) "" else "s"} travelled",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
              )
              Text(
                text = "${quote.origin.code} → ${quote.destination.code}",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f),
              )
            }
            Text(
              text = MoneyFormatter.formatSen(quote.fareSen),
              style = MaterialTheme.typography.displaySmall,
              color = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.testTag("fare_amount_text"),
            )
          }

          HorizontalDivider(color = Color.White.copy(alpha = 0.16f))
          Text(
            text = "Formula: RM1.20 base + RM0.15 × ${quote.stationsTravelled} stops (max RM6.00), counted by list position. Server always calculates the final fare.",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.8f),
          )
        }
      }
    } else if (state.fareError != null) {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        modifier = Modifier.fillMaxWidth().testTag("fare_error_card"),
      ) {
        Row(
          modifier = Modifier.padding(16.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            Icons.Filled.WarningAmber,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onErrorContainer,
          )
          Column {
            Text(
              text = state.fareError,
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Text(
              text = stringResource(R.string.demo_fare_label),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f),
            )
          }
        }
      }
    }

    if (state.activeCard != null && quote != null) {
      val sufficient = state.activeCard.balanceSen >= quote.fareSen
      Surface(
        shape = RoundedCornerShape(14.dp),
        color =
          if (sufficient) MaterialTheme.colorScheme.surfaceContainer
          else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Active card (${state.activeCard.cardNumber})",
            style = MaterialTheme.typography.bodySmall,
          )
          Text(
            text = MoneyFormatter.formatSen(state.activeCard.balanceSen),
            style = MaterialTheme.typography.titleSmall,
            color =
              if (sufficient) MaterialTheme.colorScheme.tertiary
              else MaterialTheme.colorScheme.error,
          )
        }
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
        Text("Processing fare on server…", style = MaterialTheme.typography.bodyMedium)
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
      prompt = stringResource(R.string.fare_tap_prompt),
    )

    Spacer(modifier = Modifier.height(8.dp))
  }

  if (pickerTarget == "origin") {
    StationPickerSheet(
      title = "Select Origin Station",
      stations = state.stations,
      selectedCode = state.fareOrigin?.code,
      onSelect = onSelectOrigin,
      onDismiss = { pickerTarget = null },
    )
  } else if (pickerTarget == "destination") {
    StationPickerSheet(
      title = "Select Destination Station",
      stations = state.stations,
      selectedCode = state.fareDestination?.code,
      onSelect = onSelectDestination,
      onDismiss = { pickerTarget = null },
    )
  }
}

@Composable
private fun StationSelectorRow(
  label: String,
  dotColor: Color,
  station: Station?,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .heightIn(min = 52.dp)
        .clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onClick)
        .padding(horizontal = 4.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Box(
      modifier = Modifier.size(10.dp).clip(CircleShape).background(dotColor),
    )
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (station != null) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          StationCodeChip(code = station.code)
          Text(
            text = station.name,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
          )
        }
      } else {
        Text("Tap to choose", style = MaterialTheme.typography.bodyMedium)
      }
    }
    Icon(
      Icons.Filled.KeyboardArrowDown,
      contentDescription = "Choose $label station",
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
