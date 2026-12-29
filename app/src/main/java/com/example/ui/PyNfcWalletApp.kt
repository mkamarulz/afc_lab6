package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Commute
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Train
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Commute
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Train
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.model.AppRoute
import com.example.ui.components.EmulatorTapControlBar
import com.example.ui.components.ServerSettingsDialog
import com.example.ui.screens.BalanceScreen
import com.example.ui.screens.FareScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.RegisterScreen
import com.example.ui.screens.StationsScreen
import com.example.ui.screens.TopUpScreen

private data class NavTab(
  val route: AppRoute,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

private val MAIN_TABS =
  listOf(
    NavTab(
      AppRoute.WALLET,
      R.string.nav_wallet,
      Icons.Filled.AccountBalanceWallet,
      Icons.Outlined.AccountBalanceWallet,
    ),
    NavTab(
      AppRoute.TOP_UP,
      R.string.nav_top_up,
      Icons.Filled.AddCircle,
      Icons.Outlined.AddCircleOutline,
    ),
    NavTab(
      AppRoute.FARE,
      R.string.nav_fare,
      Icons.Filled.Commute,
      Icons.Outlined.Commute,
    ),
    NavTab(
      AppRoute.HISTORY,
      R.string.nav_history,
      Icons.Filled.History,
      Icons.Outlined.History,
    ),
    NavTab(
      AppRoute.STATIONS,
      R.string.nav_stations,
      Icons.Filled.Train,
      Icons.Outlined.Train,
    ),
  )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PyNfcWalletApp(
  viewModel: WalletViewModel,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRouteString = backStackEntry?.destination?.route ?: AppRoute.WALLET.route
  val currentRoute = AppRoute.entries.firstOrNull { it.route == currentRouteString } ?: AppRoute.WALLET
  var showServerDialog by remember { mutableStateOf(false) }

  LaunchedEffect(currentRoute) {
    viewModel.setActiveRoute(currentRoute)
  }

  val navigateTo: (AppRoute) -> Unit = { target ->
    if (target == AppRoute.REGISTER) {
      navController.navigate(AppRoute.REGISTER.route) { launchSingleTop = true }
    } else {
      navController.navigate(target.route) {
        popUpTo(AppRoute.WALLET.route) { saveState = true }
        launchSingleTop = true
        restoreState = true
      }
    }
  }

  val topBarTitle =
    when (currentRoute) {
      AppRoute.WALLET -> stringResource(R.string.app_name)
      AppRoute.TOP_UP -> stringResource(R.string.nav_top_up)
      AppRoute.FARE -> stringResource(R.string.nav_fare)
      AppRoute.HISTORY -> stringResource(R.string.nav_history)
      AppRoute.STATIONS -> stringResource(R.string.nav_stations)
      AppRoute.REGISTER -> stringResource(R.string.nav_register)
    }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavRail = maxWidth >= 840.dp

    Scaffold(
      topBar = {
        TopAppBar(
          title = {
            Column {
              Text(
                text = topBarTitle,
                style = MaterialTheme.typography.titleLarge,
              )
              Surface(
                shape = RoundedCornerShape(6.dp),
                color =
                  if (state.useEmulatorBackend) MaterialTheme.colorScheme.secondary
                  else MaterialTheme.colorScheme.secondaryContainer,
              ) {
                Text(
                  text =
                    if (state.useEmulatorBackend) stringResource(R.string.emulator_badge)
                    else stringResource(R.string.demo_badge),
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                  color =
                    if (state.useEmulatorBackend) MaterialTheme.colorScheme.onSecondary
                    else MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }
            }
          },
          navigationIcon = {
            if (currentRoute == AppRoute.REGISTER) {
              IconButton(
                onClick = { navController.popBackStack() },
                modifier = Modifier.testTag("top_bar_back_button"),
              ) {
                Icon(
                  Icons.AutoMirrored.Filled.ArrowBack,
                  contentDescription = stringResource(R.string.action_back),
                )
              }
            }
          },
          actions = {
            IconButton(
              onClick = { showServerDialog = true },
              modifier = Modifier.testTag("server_settings_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Dns,
                contentDescription = stringResource(R.string.server_settings_title),
              )
            }
          },
          colors =
            TopAppBarDefaults.topAppBarColors(
              containerColor = MaterialTheme.colorScheme.background,
            ),
        )
      },
      bottomBar = {
        Column {
          if (state.useEmulatorBackend) {
            EmulatorTapControlBar(
              registeredTagUids = state.emulatedTagUids,
              isLoading = state.isLoading,
              onSimulateTap = viewModel::onTagTapped,
              modifier = if (useNavRail) Modifier.navigationBarsPadding() else Modifier,
            )
          }
          if (!useNavRail) {
            NavigationBar(modifier = Modifier.testTag("bottom_navigation_bar")) {
              MAIN_TABS.forEach { tab ->
                val selected = currentRoute == tab.route
                NavigationBarItem(
                  selected = selected,
                  onClick = { navigateTo(tab.route) },
                  icon = {
                    Icon(
                      imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                      contentDescription = stringResource(tab.labelRes),
                    )
                  },
                  label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                  modifier = Modifier.testTag("nav_tab_${tab.route.route}"),
                )
              }
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
      ) {
        if (useNavRail) {
          NavigationRail(modifier = Modifier.fillMaxHeight().testTag("navigation_rail")) {
            MAIN_TABS.forEach { tab ->
              val selected = currentRoute == tab.route
              NavigationRailItem(
                selected = selected,
                onClick = { navigateTo(tab.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = stringResource(tab.labelRes),
                  )
                },
                label = { Text(stringResource(tab.labelRes)) },
                modifier = Modifier.testTag("nav_rail_${tab.route.route}"),
              )
            }
          }
        }

        Box(
          modifier = Modifier.weight(1f).fillMaxHeight(),
          contentAlignment = Alignment.TopCenter,
        ) {
          NavHost(
            navController = navController,
            startDestination = AppRoute.WALLET.route,
          ) {
            composable(AppRoute.WALLET.route) {
              BalanceScreen(
                state = state,
                onNavigate = navigateTo,
                onRefreshBalance = viewModel::refreshActiveCardBalance,
                onRetryPending = viewModel::retryPendingTransaction,
                onDismissPending = viewModel::dismissPendingTransaction,
                onDismissBanner = viewModel::dismissBanner,
                onDismissUnregistered = viewModel::dismissUnregisteredPrompt,
              )
            }
            composable(AppRoute.REGISTER.route) {
              RegisterScreen(
                state = state,
                onBack = { navController.popBackStack() },
                onDismissBanner = viewModel::dismissBanner,
              )
            }
            composable(AppRoute.TOP_UP.route) {
              TopUpScreen(
                state = state,
                onSelectStation = viewModel::selectTopUpStation,
                onSelectAmount = viewModel::selectTopUpAmount,
                onRetryPending = viewModel::retryPendingTransaction,
                onDismissPending = viewModel::dismissPendingTransaction,
                onDismissBanner = viewModel::dismissBanner,
              )
            }
            composable(AppRoute.FARE.route) {
              FareScreen(
                state = state,
                onSelectOrigin = viewModel::selectFareOrigin,
                onSelectDestination = viewModel::selectFareDestination,
                onSwapStations = viewModel::swapFareStations,
                onRetryPending = viewModel::retryPendingTransaction,
                onDismissPending = viewModel::dismissPendingTransaction,
                onDismissBanner = viewModel::dismissBanner,
              )
            }
            composable(AppRoute.HISTORY.route) {
              HistoryScreen(
                state = state,
                onRefresh = viewModel::refreshActiveCardHistory,
                onDismissBanner = viewModel::dismissBanner,
              )
            }
            composable(AppRoute.STATIONS.route) {
              StationsScreen(
                state = state,
                onSearchChange = viewModel::updateStationSearch,
              )
            }
          }
        }
      }
    }
  }

  if (showServerDialog) {
    ServerSettingsDialog(
      currentUrl = state.serverUrl,
      useEmulatorBackend = state.useEmulatorBackend,
      emulateDropNextResponse = state.emulateDropNextResponse,
      emulatedCardCount = state.emulatedTagUids.size,
      serverConnected = state.serverConnected,
      serverCheckMessage = state.serverCheckMessage,
      onToggleEmulatorBackend = viewModel::setUseEmulatorBackend,
      onToggleDropNextResponse = viewModel::setSimulateDropNextResponse,
      onResetEmulatorData = viewModel::resetEmulatorData,
      onSave = viewModel::updateServerUrl,
      onDismiss = { showServerDialog = false },
    )
  }
}
