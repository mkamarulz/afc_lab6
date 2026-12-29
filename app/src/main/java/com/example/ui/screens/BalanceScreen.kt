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
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Commute
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MoneyFormatter
import com.example.model.AppRoute
import com.example.ui.WalletUiState
import com.example.ui.components.NfcTapPulseBadge
import com.example.ui.components.PendingRetryBanner
import com.example.ui.components.StatusMessageBanner
import com.example.ui.components.VirtualTransitCard

@Composable
fun BalanceScreen(
  state: WalletUiState,
  onNavigate: (AppRoute) -> Unit,
  onRefreshBalance: () -> Unit,
  onRetryPending: () -> Unit,
  onDismissPending: () -> Unit,
  onDismissBanner: () -> Unit,
  onDismissUnregistered: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 16.dp)
        .widthIn(max = 600.dp)
        .testTag("balance_screen"),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    VirtualTransitCard(card = state.activeCard, nfcStatus = state.nfcStatus)

    if (state.isLoading) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
        Spacer(modifier = Modifier.width(10.dp))
        Text("Checking balance on server…", style = MaterialTheme.typography.bodyMedium)
      }
    }

    PendingRetryBanner(
      pending = state.pendingTransaction,
      isLoading = state.isLoading,
      onRetry = onRetryPending,
      onDismiss = onDismissPending,
    )

    StatusMessageBanner(
      banner = state.banner,
      onDismiss = onDismissBanner,
    )

    if (state.unregisteredUidPrompt != null) {
      Card(
        modifier = Modifier.fillMaxWidth().testTag("unregistered_card_prompt"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "Register tag ${state.unregisteredUidPrompt}?",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
          Text(
            text = "This tag ID is not registered on the server yet. Create a mock transit card for it now.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = { onNavigate(AppRoute.REGISTER) },
              modifier = Modifier.heightIn(min = 48.dp).testTag("prompt_register_button"),
            ) {
              Text(stringResource(R.string.action_register_card))
            }
            OutlinedButton(
              onClick = onDismissUnregistered,
              modifier = Modifier.heightIn(min = 48.dp),
            ) {
              Text(stringResource(R.string.action_dismiss))
            }
          }
        }
      }
    }

    // Quick Actions 2x2 grid
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Text(
        text = "Quick Actions",
        style = MaterialTheme.typography.titleMedium,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        QuickActionTile(
          icon = Icons.Filled.AddCard,
          title = stringResource(R.string.action_register_card),
          subtitle = "Link a blank tag",
          onClick = { onNavigate(AppRoute.REGISTER) },
          modifier = Modifier.weight(1f).testTag("quick_action_register"),
        )
        QuickActionTile(
          icon = Icons.Filled.AddCircleOutline,
          title = stringResource(R.string.action_top_up),
          subtitle = "RM10 / RM20 / RM50",
          onClick = { onNavigate(AppRoute.TOP_UP) },
          modifier = Modifier.weight(1f).testTag("quick_action_top_up"),
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        QuickActionTile(
          icon = Icons.Filled.Commute,
          title = stringResource(R.string.action_pay_fare),
          subtitle = stringResource(R.string.demo_fare_label),
          onClick = { onNavigate(AppRoute.FARE) },
          modifier = Modifier.weight(1f).testTag("quick_action_fare"),
        )
        QuickActionTile(
          icon = Icons.Filled.History,
          title = stringResource(R.string.action_view_history),
          subtitle = "Trips & top-ups",
          onClick = { onNavigate(AppRoute.HISTORY) },
          modifier = Modifier.weight(1f).testTag("quick_action_history"),
        )
      }
    }

    if (state.activeCard != null) {
      OutlinedButton(
        onClick = onRefreshBalance,
        enabled = !state.isLoading,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("refresh_balance_button"),
      ) {
        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Refresh Balance for ${state.activeCard.cardNumber}")
      }
    }

    NfcTapPulseBadge(
      nfcStatus = state.nfcStatus,
      prompt = stringResource(R.string.balance_tap_prompt),
    )

    // Teaching note card
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          Icons.Outlined.Info,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(20.dp),
        )
        Column {
          Text(
            text = stringResource(R.string.uid_only_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text =
              if (state.useEmulatorBackend) "Server: Built-in local emulator (${state.emulatedTagUids.size} cards)"
              else "Server: ${state.serverUrl}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    // Recent preview if card has history
    if (state.history.isNotEmpty()) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Latest Activity", style = MaterialTheme.typography.titleMedium)
        val latest = state.history.first()
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth().clickable { onNavigate(AppRoute.HISTORY) },
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (latest.type == "TOP_UP") "Top Up" else "Fare Deduction",
                style = MaterialTheme.typography.titleSmall,
              )
              val routeText =
                if (latest.type == "TOP_UP") {
                  "${latest.stationCode.orEmpty()} ${latest.stationName.orEmpty()}"
                } else {
                  "${latest.originCode.orEmpty()} → ${latest.destinationCode.orEmpty()}"
                }
              Text(
                text = routeText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Text(
              text =
                if (latest.type == "TOP_UP") "+${MoneyFormatter.formatSen(latest.amountSen)}"
                else "-${MoneyFormatter.formatSen(latest.amountSen)}",
              style = MaterialTheme.typography.titleMedium,
              color =
                if (latest.type == "TOP_UP") MaterialTheme.colorScheme.tertiary
                else MaterialTheme.colorScheme.error,
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(8.dp))
  }
}

@Composable
private fun QuickActionTile(
  icon: ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier.heightIn(min = 84.dp).clickable(onClick = onClick),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier =
          Modifier.size(36.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.size(20.dp),
        )
      }
      Column {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
