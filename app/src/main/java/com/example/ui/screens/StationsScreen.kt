package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.WalletUiState
import com.example.ui.components.StationCodeChip

@Composable
fun StationsScreen(
  state: WalletUiState,
  onSearchChange: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val filtered =
    remember(state.stations, state.stationSearchQuery) {
      val trimmed = state.stationSearchQuery.trim()
      if (trimmed.isEmpty()) state.stations
      else
        state.stations.filter {
          it.name.contains(trimmed, ignoreCase = true) ||
            it.code.contains(trimmed, ignoreCase = true)
        }
    }

  Column(
    modifier = modifier.fillMaxSize().widthIn(max = 600.dp).testTag("stations_screen"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "MRT Putrajaya Line",
          style = MaterialTheme.typography.titleLarge,
        )
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
          Text(
            text = "${filtered.size} / ${state.stations.size}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }
      OutlinedTextField(
        value = state.stationSearchQuery,
        onValueChange = onSearchChange,
        placeholder = { Text(stringResource(R.string.station_search_placeholder)) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
          if (state.stationSearchQuery.isNotEmpty()) {
            IconButton(
              onClick = { onSearchChange("") },
              modifier = Modifier.testTag("stations_search_clear"),
            ) {
              Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_clear))
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("stations_search_input"),
      )
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
    ) {
      if (filtered.isEmpty()) {
        item {
          Text(
            text = stringResource(R.string.stations_no_results),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 24.dp),
          )
        }
      } else {
        itemsIndexed(filtered, key = { _, station -> station.code }) { index, station ->
          val isFirst = index == 0
          val isLast = index == filtered.lastIndex
          val lineIndex = state.stations.indexOfFirst { it.code == station.code } + 1

          Row(
            modifier =
              Modifier.fillMaxWidth()
                .height(60.dp)
                .testTag("station_row_${station.code}"),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            // Vertical rail timeline indicator
            Box(
              modifier = Modifier.width(24.dp).fillMaxHeight(),
              contentAlignment = Alignment.Center,
            ) {
              if (!isFirst) {
                Box(
                  modifier =
                    Modifier.align(Alignment.TopCenter)
                      .width(4.dp)
                      .fillMaxHeight(0.5f)
                      .background(MaterialTheme.colorScheme.secondary),
                )
              }
              if (!isLast) {
                Box(
                  modifier =
                    Modifier.align(Alignment.BottomCenter)
                      .width(4.dp)
                      .fillMaxHeight(0.5f)
                      .background(MaterialTheme.colorScheme.secondary),
                )
              }
              Box(
                modifier =
                  Modifier.size(if (isFirst || isLast) 14.dp else 10.dp)
                    .clip(CircleShape)
                    .background(
                      if (isFirst || isLast) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.secondary
                    ),
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            StationCodeChip(
              code = station.code,
              highlighted = isFirst || isLast,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = station.name,
                style = MaterialTheme.typography.bodyLarge,
              )
              Text(
                text = "Stop #$lineIndex of ${state.stations.size}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          if (!isLast) {
            HorizontalDivider(
              modifier = Modifier.padding(start = 36.dp),
              color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            )
          }
        }
      }
      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }
}
