package com.example.ui.components

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Contactless
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.MoneyFormatter
import com.example.model.BannerMessage
import com.example.model.CardInfo
import com.example.model.NfcStatus
import com.example.model.PendingTransaction
import com.example.model.Station
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SignalGold
import com.example.ui.theme.SignalGoldOnContainer
import com.example.ui.theme.SlateNavy

@Composable
fun VirtualTransitCard(
  card: CardInfo?,
  nfcStatus: NfcStatus,
  modifier: Modifier = Modifier,
) {
  val previewPainter =
    if (LocalInspectionMode.current) painterResource(R.drawable.img_nfc_card_art) else null

  Card(
    modifier = modifier.fillMaxWidth().aspectRatio(1.62f).testTag("virtual_transit_card"),
    shape = RoundedCornerShape(24.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
    colors = CardDefaults.cardColors(containerColor = SlateNavy),
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      AsyncImage(
        model = R.drawable.img_nfc_card_art,
        contentDescription = "PY demo transit card artwork",
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(Color.Black.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.62f))
              )
            )
      )

      Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = SignalGold,
            ) {
              Text(
                text = "PY LINE • DEMO PASS",
                style = MaterialTheme.typography.labelSmall,
                color = SignalGoldOnContainer,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }
          Icon(
            imageVector = Icons.Outlined.Contactless,
            contentDescription = if (nfcStatus == NfcStatus.AVAILABLE_ENABLED) "NFC ready" else "NFC status",
            tint = if (nfcStatus == NfcStatus.AVAILABLE_ENABLED) SignalGold else Color.White.copy(alpha = 0.55f),
            modifier = Modifier.size(30.dp),
          )
        }

        Column {
          Text(
            text = if (card != null) "Stored Balance" else "No Card Loaded",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.78f),
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = if (card != null) MoneyFormatter.formatSen(card.balanceSen) else "Tap NFC Tag",
            style = MaterialTheme.typography.displaySmall,
            color = Color.White,
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Bottom,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = card?.cardNumber ?: "PY-••••-••••-••••",
              style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
              color = Color.White.copy(alpha = 0.94f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (card != null) {
              Text(
                text = "UID ${card.tagUid}",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.65f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          Text(
            text = "SERVER-BALANCED",
            style = MaterialTheme.typography.labelSmall,
            color = SignalGold.copy(alpha = 0.9f),
          )
        }
      }
    }
  }
}

@Composable
fun StationCodeChip(
  code: String,
  modifier: Modifier = Modifier,
  highlighted: Boolean = false,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(8.dp),
    color = if (highlighted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primaryContainer,
  ) {
    Text(
      text = code,
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
      color =
        if (highlighted) MaterialTheme.colorScheme.onSecondary
        else MaterialTheme.colorScheme.onPrimaryContainer,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun NfcTapPulseBadge(
  nfcStatus: NfcStatus,
  prompt: String,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val infinite = rememberInfiniteTransition(label = "nfc_pulse")
  val pulseAlpha by
    infinite.animateFloat(
      initialValue = 0.35f,
      targetValue = 0.95f,
      animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
      label = "pulse_alpha",
    )

  val isReady = nfcStatus == NfcStatus.AVAILABLE_ENABLED
  val containerColor =
    when (nfcStatus) {
      NfcStatus.AVAILABLE_ENABLED -> MaterialTheme.colorScheme.surfaceContainerHigh
      NfcStatus.AVAILABLE_DISABLED -> MaterialTheme.colorScheme.secondaryContainer
      NfcStatus.UNAVAILABLE -> MaterialTheme.colorScheme.errorContainer
    }
  val contentColor =
    when (nfcStatus) {
      NfcStatus.AVAILABLE_ENABLED -> MaterialTheme.colorScheme.onSurface
      NfcStatus.AVAILABLE_DISABLED -> MaterialTheme.colorScheme.onSecondaryContainer
      NfcStatus.UNAVAILABLE -> MaterialTheme.colorScheme.onErrorContainer
    }

  Card(
    modifier = modifier.fillMaxWidth().testTag("nfc_status_banner"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = containerColor),
    border =
      BorderStroke(
        width = 1.dp,
        color =
          if (isReady) MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
          else Color.Transparent,
      ),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier =
            Modifier.size(44.dp)
              .clip(CircleShape)
              .background(
                if (isReady) MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f)
                else contentColor.copy(alpha = 0.12f)
              ),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.Nfc,
            contentDescription = "NFC status icon",
            tint = if (isReady) MaterialTheme.colorScheme.secondary else contentColor,
            modifier = Modifier.size(24.dp).alpha(if (isReady) pulseAlpha else 1f),
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text =
              when (nfcStatus) {
                NfcStatus.AVAILABLE_ENABLED -> stringResource(R.string.nfc_ready_title)
                NfcStatus.AVAILABLE_DISABLED -> stringResource(R.string.nfc_off_title)
                NfcStatus.UNAVAILABLE -> stringResource(R.string.nfc_missing_title)
              },
            style = MaterialTheme.typography.titleSmall,
            color = contentColor,
          )
          Text(
            text =
              when (nfcStatus) {
                NfcStatus.AVAILABLE_ENABLED -> prompt
                NfcStatus.AVAILABLE_DISABLED -> stringResource(R.string.nfc_off_desc)
                NfcStatus.UNAVAILABLE -> stringResource(R.string.nfc_missing_desc)
              },
            style = MaterialTheme.typography.bodySmall,
            color = contentColor.copy(alpha = 0.85f),
          )
        }
      }

      if (nfcStatus == NfcStatus.AVAILABLE_DISABLED) {
        OutlinedButton(
          onClick = {
            runCatching { context.startActivity(Intent(Settings.ACTION_NFC_SETTINGS)) }
          },
          modifier = Modifier.heightIn(min = 48.dp).testTag("open_nfc_settings_button"),
        ) {
          Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(stringResource(R.string.action_open_nfc_settings))
        }
      }
    }
  }
}

@Composable
fun StatusMessageBanner(
  banner: BannerMessage?,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  AnimatedVisibility(visible = banner != null) {
    if (banner != null) {
      val (bg, fg, icon) =
        when (banner) {
          is BannerMessage.Success ->
            Triple(
              MaterialTheme.colorScheme.tertiaryContainer,
              MaterialTheme.colorScheme.onTertiaryContainer,
              Icons.Filled.CheckCircle,
            )
          is BannerMessage.Error ->
            Triple(
              MaterialTheme.colorScheme.errorContainer,
              MaterialTheme.colorScheme.onErrorContainer,
              Icons.Filled.ErrorOutline,
            )
          is BannerMessage.Info ->
            Triple(
              MaterialTheme.colorScheme.secondaryContainer,
              MaterialTheme.colorScheme.onSecondaryContainer,
              Icons.Filled.Info,
            )
        }
      Card(
        modifier = modifier.fillMaxWidth().testTag("status_message_banner"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = bg),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(22.dp))
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(text = banner.title, style = MaterialTheme.typography.titleSmall, color = fg)
            Text(text = banner.detail, style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = 0.9f))
          }
          IconButton(onClick = onDismiss, modifier = Modifier.testTag("dismiss_banner_button")) {
            Icon(
              Icons.Filled.Close,
              contentDescription = stringResource(R.string.action_dismiss),
              tint = fg,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
fun PendingRetryBanner(
  pending: PendingTransaction?,
  isLoading: Boolean,
  onRetry: () -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  AnimatedVisibility(visible = pending != null && !isLoading) {
    if (pending != null) {
      Card(
        modifier = modifier.fillMaxWidth().testTag("pending_retry_banner"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(
              Icons.Filled.CloudOff,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(R.string.retry_banner_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
              )
              Text(
                text = stringResource(R.string.retry_banner_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.88f),
              )
            }
          }
          val summary =
            when (pending) {
              is PendingTransaction.TopUp ->
                "Top up ${MoneyFormatter.formatSen(pending.amountSen)} at ${pending.stationCode} • Card ${pending.tagUid}"
              is PendingTransaction.FareDeduction ->
                "Fare ${pending.originCode} → ${pending.destinationCode} (${MoneyFormatter.formatSen(pending.estimatedFareSen)}) • Card ${pending.tagUid}"
            }
          Text(
            text = "$summary\nTx ID: ${pending.transactionId.take(18)}…",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.82f),
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = onRetry,
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.error,
                  contentColor = MaterialTheme.colorScheme.onError,
                ),
              modifier = Modifier.heightIn(min = 48.dp).testTag("retry_pending_button"),
            ) {
              Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(stringResource(R.string.action_retry_safe))
            }
            TextButton(
              onClick = onDismiss,
              modifier = Modifier.heightIn(min = 48.dp).testTag("dismiss_pending_button"),
            ) {
              Text(
                stringResource(R.string.action_dismiss),
                color = MaterialTheme.colorScheme.onErrorContainer,
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StationPickerSheet(
  title: String,
  stations: List<Station>,
  selectedCode: String?,
  onSelect: (Station) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var query by remember { mutableStateOf("") }
  val filtered =
    remember(stations, query) {
      val trimmed = query.trim()
      if (trimmed.isEmpty()) stations
      else
        stations.filter {
          it.name.contains(trimmed, ignoreCase = true) ||
            it.code.contains(trimmed, ignoreCase = true)
        }
    }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    modifier = Modifier.testTag("station_picker_sheet"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp),
    ) {
      Text(text = title, style = MaterialTheme.typography.titleLarge)
      Spacer(modifier = Modifier.height(12.dp))
      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        placeholder = { Text(stringResource(R.string.station_search_placeholder)) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
          if (query.isNotEmpty()) {
            IconButton(onClick = { query = "" }) {
              Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_clear))
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("station_picker_search_input"),
      )
      Spacer(modifier = Modifier.height(12.dp))
      LazyColumn(
        modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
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
          items(filtered, key = { it.code }) { station ->
            val selected = station.code == selectedCode
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .heightIn(min = 54.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(
                    if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    else Color.Transparent
                  )
                  .clickable {
                    onSelect(station)
                    onDismiss()
                  }
                  .padding(horizontal = 12.dp, vertical = 10.dp)
                  .testTag("station_option_${station.code}"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              StationCodeChip(code = station.code, highlighted = selected)
              Text(
                text = station.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier.weight(1f),
              )
              if (selected) {
                Icon(
                  Icons.Filled.CheckCircle,
                  contentDescription = "Selected",
                  tint = MaterialTheme.colorScheme.tertiary,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerSettingsDialog(
  currentUrl: String,
  useEmulatorBackend: Boolean,
  emulateDropNextResponse: Boolean,
  emulatedCardCount: Int,
  serverConnected: Boolean?,
  serverCheckMessage: String?,
  onToggleEmulatorBackend: (Boolean) -> Unit,
  onToggleDropNextResponse: (Boolean) -> Unit,
  onResetEmulatorData: () -> Unit,
  onSave: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var urlInput by remember(currentUrl) { mutableStateOf(currentUrl) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.server_settings_title)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SingleChoiceSegmentedButtonRow(
          modifier = Modifier.fillMaxWidth().testTag("backend_mode_toggle"),
        ) {
          SegmentedButton(
            selected = !useEmulatorBackend,
            onClick = { onToggleEmulatorBackend(false) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
            modifier = Modifier.testTag("mode_flask_http"),
          ) {
            Text(stringResource(R.string.backend_mode_real), maxLines = 1)
          }
          SegmentedButton(
            selected = useEmulatorBackend,
            onClick = { onToggleEmulatorBackend(true) },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
            modifier = Modifier.testTag("mode_builtin_emulator"),
          ) {
            Text(stringResource(R.string.backend_mode_emulator), maxLines = 1)
          }
        }

        if (useEmulatorBackend) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = stringResource(R.string.emulator_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
              Text(
                text = "Stored emulated cards: $emulatedCardCount",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
              Text(
                text = stringResource(R.string.emulator_drop_next_label),
                style = MaterialTheme.typography.labelMedium,
              )
              Text(
                text = stringResource(R.string.emulator_drop_next_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = emulateDropNextResponse,
              onCheckedChange = onToggleDropNextResponse,
              modifier = Modifier.testTag("emulator_drop_next_switch"),
            )
          }

          OutlinedButton(
            onClick = onResetEmulatorData,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("emulator_reset_button"),
          ) {
            Text(stringResource(R.string.emulator_reset))
          }
        } else {
          Text(
            text = stringResource(R.string.server_url_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = urlInput,
            onValueChange = { urlInput = it },
            label = { Text(stringResource(R.string.server_url_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("server_url_input"),
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(
              onClick = { urlInput = "http://10.0.2.2:5000/" },
              modifier = Modifier.heightIn(min = 48.dp).testTag("use_emulator_url_button"),
            ) {
              Text(stringResource(R.string.server_use_emulator))
            }
          }
          OutlinedButton(
            onClick = { onSave(urlInput) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("test_connection_button"),
          ) {
            Text(stringResource(R.string.server_check))
          }
        }

        if (serverCheckMessage != null) {
          Text(
            text = serverCheckMessage,
            style = MaterialTheme.typography.bodySmall,
            color =
              when (serverConnected) {
                true -> MaterialTheme.colorScheme.tertiary
                false -> MaterialTheme.colorScheme.error
                null -> MaterialTheme.colorScheme.onSurfaceVariant
              },
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (!useEmulatorBackend) {
            onSave(urlInput)
          }
          onDismiss()
        },
        modifier = Modifier.heightIn(min = 48.dp).testTag("save_server_url_button"),
      ) {
        Text(if (useEmulatorBackend) "Done" else stringResource(R.string.server_save))
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.heightIn(min = 48.dp).testTag("cancel_server_url_button"),
      ) {
        Text(stringResource(R.string.action_close))
      }
    },
  )
}

@Composable
fun EmulatorTapControlBar(
  registeredTagUids: List<String>,
  isLoading: Boolean,
  onSimulateTap: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var uidInput by remember { mutableStateOf(registeredTagUids.firstOrNull() ?: "04A1B2C3D4E5F6") }

  Surface(
    modifier = modifier.fillMaxWidth().testTag("emulator_tap_bar"),
    color = MaterialTheme.colorScheme.secondaryContainer,
    tonalElevation = 2.dp,
    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.Nfc,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSecondaryContainer,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = stringResource(R.string.emulator_tap_label),
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
          color = MaterialTheme.colorScheme.onSecondaryContainer,
          modifier = Modifier.weight(1f),
        )
        if (registeredTagUids.isNotEmpty()) {
          TextButton(
            onClick = {
              val nextIndex = (registeredTagUids.indexOf(uidInput) + 1) % registeredTagUids.size
              uidInput = registeredTagUids[nextIndex]
            },
            modifier = Modifier.heightIn(min = 48.dp).testTag("emulator_cycle_tag_button"),
          ) {
            Text("Saved (${registeredTagUids.size})", style = MaterialTheme.typography.labelSmall)
          }
        }
      }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = uidInput,
          onValueChange = { uidInput = it.uppercase() },
          singleLine = true,
          label = { Text("Tag UID (hex)", style = MaterialTheme.typography.labelSmall) },
          textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
          modifier = Modifier.weight(1f).testTag("emulator_uid_input"),
        )
        Button(
          onClick = { if (uidInput.isNotBlank()) onSimulateTap(uidInput.trim()) },
          enabled = !isLoading && uidInput.isNotBlank(),
          modifier = Modifier.heightIn(min = 48.dp).testTag("emulator_tap_tag_button"),
        ) {
          Text(stringResource(R.string.emulator_tap_button))
        }
      }
    }
  }
}
