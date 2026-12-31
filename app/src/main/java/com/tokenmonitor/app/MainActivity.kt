package com.tokenmonitor.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tokenmonitor.app.data.LocaleManager
import com.tokenmonitor.app.ui.DashboardViewModel
import com.tokenmonitor.app.ui.screen.ApiKeysManagerScreen
import com.tokenmonitor.app.ui.screen.DashboardScreen
import com.tokenmonitor.app.ui.screen.SetupScreen
import com.tokenmonitor.app.ui.theme.TokenMointorTheme
import com.tokenmonitor.app.work.HubRefreshScheduler

class MainActivity : ComponentActivity() {

    private val localeManager by lazy { LocaleManager(this) }

    override fun attachBaseContext(newBase: Context) {
        val savedLocale = LocaleManager.getSavedLocale(newBase)
        val ctx = if (savedLocale.isNotEmpty()) {
            LocaleManager.wrap(newBase, savedLocale)
        } else {
            newBase
        }
        super.attachBaseContext(ctx)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        HubRefreshScheduler.schedule(applicationContext)
        setContent {
            TokenMointorTheme {
                TokenMonitorApp(localeManager = localeManager)
            }
        }
    }
}

@SuppressLint("InlinedApi")
@Composable
fun TokenMonitorApp(
    localeManager: LocaleManager,
    viewModel: DashboardViewModel = viewModel()
) {
    var localeKey by remember { mutableIntStateOf(0) }
    val uiState by viewModel.uiState.collectAsState()

    // API key import/export (must be at this level for ActivityResultRegistryOwner)
    var importedApiData by remember { mutableStateOf<String?>(null) }
    var pendingExportData by remember { mutableStateOf<String?>(null) }
    // API keys are local data, so they can be managed without a hub connection.
    var showApiKeysManager by remember { mutableStateOf(false) }
    val appCtx = androidx.compose.ui.platform.LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    // Session-state notifications need the runtime permission on Android 13+.
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(appCtx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { appCtx.contentResolver.openInputStream(it)?.use { s -> importedApiData = s.bufferedReader().readText() } }
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val data = pendingExportData
        if (uri != null && data != null) {
            appCtx.contentResolver.openOutputStream(uri)?.use { it.write(data.toByteArray()) }
        }
        pendingExportData = null
    }

    // Force fresh context on locale change by wrapping with localeKey
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val wrappedCtx = remember(localeKey) {
        val saved = LocaleManager.getSavedLocale(ctx)
        if (saved.isNotEmpty()) LocaleManager.wrap(ctx, saved) else ctx
    }

    val localNetworkDeniedMessage = stringResource(R.string.setup_error_local_network_denied)
    val localNetworkLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            viewModel.connect()
        } else {
            viewModel.setConnectionError(localNetworkDeniedMessage)
        }
    }

    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalContext provides wrappedCtx
    ) {
        if (showApiKeysManager) {
            ApiKeysManagerScreen(
                onBack = { showApiKeysManager = false },
                importedData = importedApiData,
                onImportRequest = { importLauncher.launch(arrayOf("application/json")) },
                onExportData = { data -> pendingExportData = data; exportLauncher.launch("api_keys.json") }
            )
        } else if (!uiState.isConnected) {
            SetupScreen(
                hubUrl = uiState.hubUrl,
                hubSecret = uiState.hubSecret,
                isConnecting = uiState.isConnecting,
                connectionError = uiState.connectionError,
                onUrlChange = { viewModel.updateHubUrl(it) },
                onSecretChange = { viewModel.updateHubSecret(it) },
                onConnect = {
                    if (requiresLocalNetworkPermission(uiState.hubUrl) && !hasLocalNetworkPermission(appCtx)) {
                        localNetworkLauncher.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
                    } else {
                        viewModel.connect()
                    }
                },
                onManageApiKeys = { showApiKeysManager = true }
            )
        } else {
            DashboardScreen(
                today = uiState.today,
                month = uiState.month,
                allTime = uiState.allTime,
                limits = uiState.limits,
                devices = uiState.devices,
                sessions = uiState.sessions,
                history = uiState.history,
                deviceCount = uiState.deviceCount,
                subscriptions = uiState.subscriptions,
                subscriptionsUpdatedAt = uiState.subscriptionsUpdatedAt,
                subscriptionsLoading = uiState.subscriptionsLoading,
                projectsIncomplete = uiState.projectsIncomplete,
                modelAliases = uiState.modelAliases,
                modelAliasGrouping = uiState.modelAliasGrouping,
                isStreamConnected = uiState.isStreamConnected,
                hubVersion = uiState.hubVersion,
                hubNow = uiState.hubNow,
                hubRole = uiState.hubRole,
                hubRuntime = uiState.hubRuntime,
                hubDeployment = uiState.hubDeployment,
                hubBuild = uiState.hubBuild,
                staleAfterMs = uiState.staleAfterMs,
                periodWindows = uiState.periodWindows,
                projectPages = uiState.projectPages,
                systemReadings = uiState.systemReadings,
                liveRate = uiState.liveRate,
                selectedTab = uiState.selectedTab,
                onTabSelected = { viewModel.selectTab(it) },
                onRefreshSystem = { viewModel.refreshSystem() },
                isCheckingUpdate = uiState.isCheckingUpdate,
                updateResult = uiState.updateResult,
                onCheckForUpdates = { viewModel.checkForUpdates() },
                onDismissUpdateResult = { viewModel.clearUpdateResult() },
                isRefreshing = uiState.isRefreshing,
                deletingDeviceId = uiState.deletingDeviceId,
                snackbarMessage = uiState.snackbarMessage,
                onRefresh = { viewModel.refresh() },
                onDisconnect = { viewModel.disconnect() },
                onDeleteDevice = { viewModel.deleteDevice(it) },
                onSaveSubscription = { viewModel.saveSubscription(it) },
                onDeleteSubscription = { viewModel.deleteSubscription(it) },
                onRefreshSubscriptions = { viewModel.refreshSubscriptions() },
                onClearSnackbar = { viewModel.clearSnackbar() },
                onSwitchLanguage = {
                    val current = LocaleManager.getSavedLocale(ctx)
                    val next = if (current == LocaleManager.LOCALE_ZH) LocaleManager.LOCALE_EN else LocaleManager.LOCALE_ZH
                    localeManager.setLocale(next)
                    localeKey++
                },
                importedApiData = importedApiData,
                onImportRequest = { importLauncher.launch(arrayOf("application/json")) },
                onExportData = { data -> pendingExportData = data; exportLauncher.launch("api_keys.json") },
                localeKey = localeKey
            )
        }
    }
}
