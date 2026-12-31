@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.tokenmonitor.app.ui.screen

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Surface
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TextButton
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.ModelTraining
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.ColorFilter
import coil.compose.AsyncImage
import coil.decode.SvgDecoder
import coil.request.ImageRequest
import com.tokenmonitor.app.R
import com.tokenmonitor.app.data.model.ClientHealthEntry
import com.tokenmonitor.app.data.model.DeviceRecord
import com.tokenmonitor.app.data.model.HistoryBucket
import com.tokenmonitor.app.data.model.HistoryDay
import com.tokenmonitor.app.data.model.HubBuild
import com.tokenmonitor.app.data.model.HistoryResponse
import com.tokenmonitor.app.data.model.LimitProvider
import com.tokenmonitor.app.data.model.LimitWindow
import com.tokenmonitor.app.data.model.PeriodWindows
import com.tokenmonitor.app.data.model.ProjectRollup
import com.tokenmonitor.app.data.model.UsageSummary
import com.tokenmonitor.app.data.model.SessionInfo
import com.tokenmonitor.app.data.model.SubscriptionRecord
import com.tokenmonitor.app.data.model.SystemReading
import com.tokenmonitor.app.data.UpdateCheckResult
import com.tokenmonitor.app.data.model.UsagePeriod
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import java.text.NumberFormat
import java.time.Duration
import java.time.Instant
import java.util.Locale
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    today: UsagePeriod?,
    month: UsagePeriod?,
    allTime: UsagePeriod?,
    limits: List<LimitProvider>,
    devices: List<DeviceRecord>,
    sessions: List<SessionInfo>,
    history: HistoryResponse?,
    deviceCount: Int,
    subscriptions: List<SubscriptionRecord> = emptyList(),
    subscriptionsUpdatedAt: String = "",
    subscriptionsLoading: Boolean = false,
    projectsIncomplete: Boolean = false,
    modelAliases: Map<String, String> = emptyMap(),
    modelAliasGrouping: String = "off",
    isStreamConnected: Boolean = false,
    hubVersion: Int,
    hubNow: String,
    hubRole: String = "",
    hubRuntime: String? = null,
    hubDeployment: String? = null,
    hubBuild: HubBuild? = null,
    staleAfterMs: Long? = null,
    periodWindows: PeriodWindows? = null,
    projectPages: Map<String, ProjectRollup> = emptyMap(),
    systemReadings: List<SystemReading> = emptyList(),
    liveRate: com.tokenmonitor.app.data.LiveRateSample? = null,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit = {},
    onRefreshSystem: () -> Unit = {},
    isCheckingUpdate: Boolean = false,
    updateResult: UpdateCheckResult? = null,
    onCheckForUpdates: (() -> Unit)? = null,
    onDismissUpdateResult: () -> Unit = {},
    isRefreshing: Boolean = false,
    deletingDeviceId: String? = null,
    snackbarMessage: String? = null,
    onRefresh: () -> Unit,
    onDisconnect: () -> Unit,
    onDeleteDevice: (String) -> Unit,
    onSaveSubscription: (SubscriptionRecord) -> Unit = {},
    onDeleteSubscription: (String) -> Unit = {},
    onRefreshSubscriptions: () -> Unit = {},
    onClearSnackbar: () -> Unit = {},

    onSwitchLanguage: (() -> Unit)? = null,
    importedApiData: String? = null,
    onImportRequest: (() -> Unit)? = null,
    onExportData: ((String) -> Unit)? = null,
    localeKey: Int = 0,
) {
    val tabResIds = remember {
        listOf(R.string.tab_overview, R.string.tab_quota, R.string.tab_subscriptions,
            R.string.tab_projects, R.string.tab_devices, R.string.tab_system,
            R.string.tab_models, R.string.tab_tools, R.string.tab_sessions,
            R.string.tab_trends, R.string.tab_api_keys)
    }

    val apiKeysPage = tabResIds.indexOf(R.string.tab_api_keys)

    val aliasResolver = remember(modelAliases, modelAliasGrouping, allTime) {
        buildModelAliasResolver(modelAliases, allTime?.models?.keys.orEmpty(), modelAliasGrouping)
    }
    SideEffect { ModelAliasRegistry.resolver = aliasResolver }

    var keyMenuExpanded by remember { mutableStateOf(false) }
    var keyAction by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    // Show snackbar when message changes
    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            onClearSnackbar()
        }
    }

    // Pre-resolve dropdown strings so popup doesn't depend on LocalContext
    val menuRefresh = stringResource(R.string.menu_refresh)
    val menuCheckUpdates = stringResource(R.string.menu_check_updates)
    val menuLanguage = stringResource(R.string.menu_language)
    val menuAddKey = stringResource(R.string.apikeys_add_btn)
    val menuImport = stringResource(R.string.apikeys_import_btn)
    val menuExport = stringResource(R.string.apikeys_export_desc)
    val menuDisconnect = stringResource(R.string.action_disconnect)

    var currentPage by remember { mutableIntStateOf(selectedTab) }
    val pagerState = rememberPagerState(
        initialPage = currentPage,
        pageCount = { tabResIds.size }
    )

    // Sync pager → currentPage on swipe settle
    LaunchedEffect(pagerState.currentPage) {
        currentPage = pagerState.currentPage
    }
    // Sync tab click → pager
    LaunchedEffect(currentPage) {
        if (currentPage != pagerState.currentPage) {
            pagerState.scrollToPage(currentPage)
        }
        onTabSelected(currentPage)
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                    actionColor = MaterialTheme.colorScheme.inversePrimary
                )
            }
        },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.title_token_monitor))
                        if (deviceCount > 0) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            ) {
                                Text(
                                    text = stringResource(R.string.devices_count, deviceCount),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                },
                actions = {
                    Icon(
                        Icons.Default.Cloud,
                        contentDescription = stringResource(
                            if (isStreamConnected) R.string.stream_live else R.string.stream_reconnecting
                        ),
                        tint = if (isStreamConnected) Color(0xFF4CAF50) else MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Box {
                        IconButton(onClick = { keyMenuExpanded = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.menu_more))
                        }
                        DropdownMenu(expanded = keyMenuExpanded, onDismissRequest = { keyMenuExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text(menuRefresh) },
                                onClick = { keyMenuExpanded = false; onRefresh() },
                                leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                modifier = Modifier.height(40.dp)
                            )
                            onCheckForUpdates?.let { checkUpdates ->
                                DropdownMenuItem(
                                    text = { Text(menuCheckUpdates) },
                                    onClick = { keyMenuExpanded = false; checkUpdates() },
                                    leadingIcon = { Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    modifier = Modifier.height(40.dp)
                                )
                            }
                            onSwitchLanguage?.let { onLang ->
                                DropdownMenuItem(
                                    text = { Text(menuLanguage) },
                                    onClick = { keyMenuExpanded = false; onLang() },
                                    leadingIcon = { Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    modifier = Modifier.height(40.dp)
                                )
                            }
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 12.dp))
                            DropdownMenuItem(
                                text = { Text(menuAddKey) },
                                onClick = { keyMenuExpanded = false; currentPage = apiKeysPage; keyAction = "add" },
                                leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                modifier = Modifier.height(40.dp)
                            )
                            DropdownMenuItem(
                                text = { Text(menuImport) },
                                onClick = { keyMenuExpanded = false; currentPage = apiKeysPage; onImportRequest?.invoke() },
                                leadingIcon = { Icon(Icons.Default.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                modifier = Modifier.height(40.dp)
                            )
                            DropdownMenuItem(
                                text = { Text(menuExport) },
                                onClick = { keyMenuExpanded = false; currentPage = apiKeysPage; keyAction = "export" },
                                leadingIcon = { Icon(Icons.Default.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                modifier = Modifier.height(40.dp)
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 12.dp))
                            DropdownMenuItem(
                                text = { Text(menuDisconnect, color = MaterialTheme.colorScheme.error) },
                                onClick = { keyMenuExpanded = false; onDisconnect() },
                                leadingIcon = { Icon(Icons.Default.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp)) },
                                modifier = Modifier.height(40.dp)
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->

        Column(modifier = Modifier.padding(innerPadding)) {
            androidx.compose.animation.AnimatedVisibility(visible = isRefreshing) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            PrimaryScrollableTabRow(
                selectedTabIndex = currentPage,
                edgePadding = 8.dp
            ) {
                tabResIds.forEachIndexed { index, resId ->
                    Tab(
                        selected = currentPage == index,
                        onClick = { currentPage = index },
                        text = { Text(stringResource(resId), style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 1
            ) { page ->
                when (page) {
                    0 -> OverviewTab(today, month, allTime, deviceCount, hubVersion, hubNow, hubRuntime, hubDeployment, hubBuild, staleAfterMs, periodWindows, liveRate)
                    1 -> QuotaTab(limits, today)
                    2 -> SubscriptionsTab(
                        subscriptions = subscriptions,
                        updatedAt = subscriptionsUpdatedAt,
                        isLoading = subscriptionsLoading,
                        onSave = onSaveSubscription,
                        onDelete = onDeleteSubscription,
                        onRefresh = onRefreshSubscriptions
                    )
                    3 -> ProjectsTab(today, month, allTime, projectsIncomplete, projectPages)
                    4 -> DevicesTab(devices, deletingDeviceId, onDeleteDevice, systemReadings)
                    5 -> SystemTab(systemReadings, devices, onRefreshSystem)
                    6 -> ModelsTab(today, month, allTime)
                    7 -> ToolsTab(today, month, allTime)
                    8 -> SessionsTab(sessions)
                    9 -> TrendsTab(history)
                    10 -> ApiKeysTab(keyAction = keyAction, onKeyActionHandled = { keyAction = null }, importedData = importedApiData, onExportData = onExportData)
                }
            }
        }
    }

    if (isCheckingUpdate) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.update_checking_title)) },
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(stringResource(R.string.update_checking))
                }
            },
            confirmButton = {}
        )
    }
    updateResult?.let { result ->
        AlertDialog(
            onDismissRequest = onDismissUpdateResult,
            title = {
                Text(
                    stringResource(
                        when {
                            result.error != null -> R.string.update_failed_title
                            result.hasUpdate -> R.string.update_available_title
                            else -> R.string.update_up_to_date_title
                        }
                    )
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when {
                        result.error != null -> Text(
                            stringResource(R.string.update_failed_format, result.error)
                        )
                        result.hasUpdate -> {
                            Text(
                                stringResource(
                                    R.string.update_available_message,
                                    result.latestVersion.ifBlank { result.releaseName },
                                    result.currentVersion
                                )
                            )
                            if (result.releaseName.isNotBlank()) {
                                Text(result.releaseName, style = MaterialTheme.typography.titleSmall)
                            }
                            if (result.releaseNotes.isNotBlank()) {
                                Text(
                                    result.releaseNotes.trim().take(1600),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        else -> Text(
                            stringResource(R.string.update_up_to_date_message, result.currentVersion)
                        )
                    }
                }
            },
            confirmButton = {
                if (result.error == null && result.hasUpdate) {
                    val context = LocalContext.current
                    TextButton(onClick = {
                        val url = result.apkUrl ?: result.releaseUrl
                        if (url.isNotBlank()) {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                        }
                    }) { Text(stringResource(R.string.update_download)) }
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissUpdateResult) {
                    Text(stringResource(R.string.session_close))
                }
            }
        )
    }
}

@Composable
fun OverviewTab(
    today: UsagePeriod?,
    month: UsagePeriod?,
    allTime: UsagePeriod?,
    deviceCount: Int,
    hubVersion: Int,
    hubNow: String,
    hubRuntime: String? = null,
    hubDeployment: String? = null,
    hubBuild: HubBuild? = null,
    staleAfterMs: Long? = null,
    periodWindows: PeriodWindows? = null,
    liveRate: com.tokenmonitor.app.data.LiveRateSample? = null
) {
    Column(modifier = Modifier.fillMaxSize()) {
        TabSummary(
            stringResource(
                R.string.overview_summary_format,
                deviceCount,
                formatCompactNumber(today?.totalTokens ?: 0),
                formatCost(today?.costUsd ?: 0.0)
            )
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { LiveVelocityCard(liveRate) }
            item { PeriodCard(stringResource(R.string.period_today), today, MaterialTheme.colorScheme.primary) }
            item { PeriodCard(stringResource(R.string.period_month), month, MaterialTheme.colorScheme.tertiary) }
            item { PeriodCard(stringResource(R.string.period_all_time), allTime, MaterialTheme.colorScheme.secondary) }

            if (hubVersion > 0 || hubNow.isNotBlank() || hubBuild != null) {
                item {
                    HubStatusCard(
                        hubVersion = hubVersion,
                        hubNow = hubNow,
                        hubRuntime = hubRuntime,
                        hubDeployment = hubDeployment,
                        hubBuild = hubBuild,
                        staleAfterMs = staleAfterMs,
                        periodWindows = periodWindows
                    )
                }
            }

            if (today != null && !today.models.isNullOrEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(stringResource(R.string.overview_model_usage), style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(8.dp))
                            val groupedModels = ModelAliasRegistry.groupModels(today.models)
                            val groupedCosts = ModelAliasRegistry.groupCosts(today.models, today.modelCosts)
                            val modelTotal = groupedModels.values.sum().coerceAtLeast(1L)
                            groupedModels.entries.sortedByDescending { it.value }.take(10)
                                .forEachIndexed { index, (model, tokens) ->
                                    ModelUsageRow(
                                        rank = index + 1,
                                        model = model,
                                        tokens = tokens,
                                        cost = groupedCosts[model],
                                        share = tokens.toFloat() / modelTotal
                                    )
                                }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveVelocityCard(sample: com.tokenmonitor.app.data.LiveRateSample?) {
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(sample) {
        if (sample != null) {
            while (true) {
                nowMs = System.currentTimeMillis()
                if (nowMs >= sample.expiresAtMs) break
                delay(500)
            }
        }
    }
    val live = sample != null && nowMs < sample.expiresAtMs
    val statusText = when {
        sample == null -> stringResource(R.string.live_velocity_status_waiting)
        live -> stringResource(R.string.live_velocity_status_live)
        else -> stringResource(R.string.live_velocity_status_idle)
    }
    val statusColor = when {
        sample == null -> MaterialTheme.colorScheme.onSurfaceVariant
        live -> Color(0xFF4CAF50)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.live_velocity_title), style = MaterialTheme.typography.titleSmall)
                Text(
                    statusText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = statusColor
                )
            }
            if (sample == null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    stringResource(R.string.live_velocity_waiting_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        stringResource(R.string.live_velocity_speed_format, sample.speedTokPerSec),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (live) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        stringResource(R.string.live_velocity_burn_format, sample.burnTokPerMin),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                sample.models.take(4).forEach { model ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            ModelAliasRegistry.label(model.model),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            stringResource(R.string.live_velocity_speed_format, model.speedTokPerSec),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HubStatusCard(
    hubVersion: Int,
    hubNow: String,
    hubRuntime: String?,
    hubDeployment: String?,
    hubBuild: HubBuild?,
    staleAfterMs: Long?,
    periodWindows: PeriodWindows?
) {
    var showDetails by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = { showDetails = true }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Speed,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                hubRuntimeLabel(hubRuntime, hubVersion),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            if (hubNow.isNotBlank()) {
                Text(
                    formatDateTime(hubNow),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Icon(
                Icons.Default.Info,
                contentDescription = stringResource(R.string.overview_hub_details_title),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
        }
    }

    if (showDetails) {
        AlertDialog(
            onDismissRequest = { showDetails = false },
            title = { Text(stringResource(R.string.overview_hub_details_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SummaryRow(
                        stringResource(R.string.overview_hub_runtime_label),
                        hubRuntimeLabel(hubRuntime, hubVersion)
                    )
                    hubDeploymentLabel(hubDeployment)?.let { deployment ->
                        SummaryRow(
                            stringResource(R.string.overview_hub_deployment_label),
                            deployment
                        )
                    }
                    if (hubNow.isNotBlank()) {
                        SummaryRow(
                            stringResource(R.string.overview_hub_server_time),
                            formatDateTime(hubNow)
                        )
                    }
                    if (hubBuild != null) {
                        val core = shortBuildId(hubBuild.coreBuildId)
                        val runtime = shortBuildId(hubBuild.runtimeBuildId)
                        if (core != null || runtime != null) {
                            SummaryRow(
                                stringResource(R.string.overview_hub_build_label),
                                stringResource(R.string.overview_build_format, core ?: "-", runtime ?: "-")
                            )
                        }
                    }
                    periodWindows?.today?.endsAt?.takeIf { it.isNotBlank() }?.let { endsAt ->
                        val zone = periodWindows.timeZone?.takeIf { it.isNotBlank() }
                        SummaryRow(
                            stringResource(R.string.overview_hub_today_label),
                            if (zone != null) stringResource(R.string.overview_today_ends_tz_format, formatDateTime(endsAt), zone)
                            else stringResource(R.string.overview_today_ends_format, formatDateTime(endsAt))
                        )
                    }
                    staleAfterMs?.takeIf { it > 0 }?.let { threshold ->
                        SummaryRow(
                            stringResource(R.string.overview_hub_stale_label),
                            stringResource(R.string.overview_stale_after_format, threshold / 60000)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDetails = false }) {
                    Text(stringResource(R.string.session_close))
                }
            }
        )
    }
}

@Composable
private fun hubDeploymentLabel(deployment: String?): String? = when (deployment?.lowercase()) {
    "app" -> stringResource(R.string.overview_deployment_app)
    "standalone" -> stringResource(R.string.overview_deployment_standalone)
    null, "" -> null
    else -> deployment
}

@Composable
private fun hubRuntimeLabel(runtime: String?, version: Int): String = when (runtime?.lowercase()) {
    "node-hub" -> stringResource(R.string.overview_runtime_node)
    "cloudflare-worker" -> stringResource(R.string.overview_runtime_worker)
    null, "" -> if (version > 0) stringResource(R.string.overview_hub_version, version) else stringResource(R.string.overview_runtime_unknown)
    else -> runtime
}

private fun shortBuildId(buildId: String?): String? {
    val value = buildId?.removePrefix("sha256:")?.takeIf { it.isNotBlank() } ?: return null
    return value.take(8)
}

private fun formatDateTime(isoTime: String): String = try {
    java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
        .withZone(java.time.ZoneId.systemDefault())
        .format(Instant.parse(isoTime))
} catch (_: Exception) {
    isoTime.take(16).replace("T", " ")
}

@Composable
fun PeriodCard(title: String, period: UsagePeriod?, color: Color) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.05f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = color)
                Text(
                    formatCost(period?.costUsd ?: 0.0),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    formatCompactNumber(period?.totalTokens ?: 0),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    stringResource(R.string.stat_tokens),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                stringResource(
                    R.string.overview_breakdown_format,
                    formatCompactNumber(period?.outputTokens ?: 0),
                    formatCompactNumber(period?.cacheReadTokens ?: 0),
                    formatCompactNumber(period?.cacheWriteTokens ?: 0)
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
            val metrics = buildList {
                tokenCacheHitRate(period)?.let {
                    add(stringResource(R.string.overview_cache_hit_format, it * 100))
                }
                periodOutputSpeed(period)?.let {
                    add(stringResource(R.string.overview_speed_format, it))
                }
            }
            if (metrics.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    metrics.joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            val unpriced = period?.unpricedTokens ?: 0
            val unclassified = period?.unclassifiedTokens ?: 0
            if (unpriced > 0) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    stringResource(R.string.overview_unpriced_hint, formatCompactNumber(unpriced)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
            if (unclassified > 0) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    stringResource(R.string.overview_unclassified_hint, formatCompactNumber(unclassified)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun StatItem(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier.padding(horizontal = 4.dp)) {
        Text(
            value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
fun ModelUsageRow(rank: Int, model: String, tokens: Long, cost: Double?, share: Float) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            rank.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(18.dp)
        )
        Text(
            model,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            formatCompactNumber(tokens),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            cost?.let { formatCost(it) } ?: "",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.width(58.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.End
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            formatShareFraction(share.toDouble()),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(42.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.End
        )
    }
}

@Composable
fun QuotaTab(limits: List<LimitProvider>, today: UsagePeriod?) {
    // Hubs report every registered provider, including ones this device has not
    // configured. Those rows carry no window and no balance, so rendering them
    // would bury the one account that actually has data under dozens of empty
    // cards. Errors and rate limits stay visible because they are diagnostics.
    val visibleLimits = limits.filter { provider ->
        !provider.windows.isNullOrEmpty() ||
            provider.balance != null ||
            provider.balanceUsd != null ||
            (provider.status != "notConfigured" && provider.status != "disabled")
    }.sortedBy { providerUrgency(it) }
    val hasData = visibleLimits.isNotEmpty() || today != null

    if (!hasData) {
        EmptyTabState(Icons.Default.Speed, stringResource(R.string.quota_no_data))
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabSummary(
            stringResource(
                R.string.quota_summary_format,
                formatCompactNumber(today?.totalTokens ?: 0),
                formatCost(today?.costUsd ?: 0.0),
                visibleLimits.size
            )
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(visibleLimits) { provider ->
                QuotaProviderCard(provider)
            }
        }
    }
}

@Composable
private fun ProgressBar(ratio: Float, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val trackColor = Color.LightGray.copy(alpha = 0.3f)
        // Track background
        drawRoundRect(
            color = trackColor,
            cornerRadius = CornerRadius(4f, 4f)
        )
        // Filled portion
        if (ratio > 0f) {
            drawRoundRect(
                color = color,
                cornerRadius = CornerRadius(4f, 4f),
                size = Size(size.width * ratio, size.height)
            )
        }
    }
}

@Composable
fun QuotaProviderCard(provider: LimitProvider) {
    val windows = provider.windows.orEmpty()
    val primaryWindows = windows.filter { !it.additional }
    val additionalWindows = windows.filter { it.additional }
    val balance = provider.balance
    val hasBalance = provider.balanceUsd != null || balance != null

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ToolAvatar(
                    tool = provider.provider,
                    label = providerLabel(provider.provider),
                    color = toolColor(provider.provider),
                    size = 24.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        providerLabel(provider.provider),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    val account = provider.accountName?.takeIf { it.isNotBlank() }
                        ?: provider.accountEmail?.takeIf { it.isNotBlank() }
                    if (account != null) {
                        Text(
                            account,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                val plan = provider.planLabel?.takeIf { it.isNotBlank() }
                    ?: provider.accountLabel?.takeIf { it.isNotBlank() }
                if (plan != null) PlanBadge(plan)
            }

            providerStatusLabel(provider.status)?.let { status ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(status, style = MaterialTheme.typography.labelSmall, color = statusColor(provider.status))
            }

            when (provider.actionRequired) {
                "accountVerification" -> QuotaHint(stringResource(R.string.quota_action_verification))
                "appSessionEncrypted" -> QuotaHint(stringResource(R.string.quota_action_encrypted))
            }

            if (hasBalance) BalanceSection(provider)

            if (primaryWindows.isNotEmpty()) {
                if (hasBalance) {
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider()
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    stringResource(R.string.quota_rate_limits),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.tertiary
                )
                Spacer(modifier = Modifier.height(4.dp))
                primaryWindows.forEach { LimitWindowRow(it) }
            }

            if (additionalWindows.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    stringResource(R.string.quota_additional_limits),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                additionalWindows.forEach { LimitWindowRow(it) }
            }

            provider.usageSummary?.let { UsageSummarySection(it) }

            provider.updatedAt?.takeIf { it.isNotBlank() }?.let { updated ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    stringResource(R.string.quota_updated_format, formatTime(updated, LocalContext.current)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PlanBadge(text: String) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
private fun QuotaHint(text: String) {
    Spacer(modifier = Modifier.height(8.dp))
    Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun LimitWindowRow(window: LimitWindow) {
    val currency = window.currency
    val label = window.label?.takeIf { it.isNotBlank() } ?: windowKindLabel(window.kind)
    val usedPercent = window.usedPercent
    val remainingPercent = window.remainingPercent
    val consumedRatio = when {
        usedPercent != null -> (usedPercent / 100.0).coerceIn(0.0, 1.0)
        window.used != null && window.limit != null && window.limit > 0 ->
            (window.used / window.limit).coerceIn(0.0, 1.0)
        else -> null
    }
    val percentText = when {
        usedPercent != null && remainingPercent != null ->
            stringResource(R.string.quota_used_left_format, usedPercent, remainingPercent)
        usedPercent != null -> stringResource(R.string.quota_used_format, usedPercent)
        remainingPercent != null -> stringResource(R.string.quota_left_format, remainingPercent)
        else -> null
    }
    val amountText = when {
        window.used != null && window.limit != null ->
            stringResource(R.string.quota_used_of_limit_format, formatMoney(window.used, currency), formatMoney(window.limit, currency))
        window.remaining != null -> stringResource(R.string.quota_remaining_format, formatMoney(window.remaining, currency))
        window.used != null -> stringResource(R.string.quota_used_amount_format, formatMoney(window.used, currency))
        else -> null
    }

    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                window.detail?.takeIf { it.isNotBlank() }?.let { detail ->
                    Text(detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                percentText?.let { text ->
                    Text(
                        text,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = consumedRatio?.let { ratioColor(it) } ?: MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                amountText?.let { text ->
                    Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (window.showMeter && consumedRatio != null) {
            Spacer(modifier = Modifier.height(6.dp))
            ProgressBar(
                ratio = consumedRatio.toFloat(),
                color = ratioColor(consumedRatio),
                modifier = Modifier.fillMaxWidth().height(12.dp)
            )
        }
        window.resetsAt?.takeIf { it.isNotBlank() }?.let { resetTime ->
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                boundaryText(window.boundaryKind, formatTime(resetTime, LocalContext.current)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BalanceSection(provider: LimitProvider) {
    val balance = provider.balance

    Spacer(modifier = Modifier.height(12.dp))
    HorizontalDivider()
    Spacer(modifier = Modifier.height(12.dp))
    Text(
        stringResource(R.string.quota_balance),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
    )

    if (balance != null) {
        val currency = balance.currency
        balance.amount?.let { amount ->
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val currencyLabel = currency?.takeIf { it.isNotBlank() }
                Text(
                    if (currencyLabel != null) stringResource(R.string.quota_balance_format, currencyLabel)
                    else stringResource(R.string.quota_balance),
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    formatMoney(amount, currency),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = if (amount > 0) Color(0xFF4CAF50) else Color(0xFFEF5350)
                )
            }
            val monthSpend = balance.monthSpend
            if (monthSpend != null && monthSpend > 0 && amount >= 0) {
                // Display-only wallet meter: balance / (balance + month spend).
                val ratio = (amount / (amount + monthSpend)).coerceIn(0.0, 1.0)
                Spacer(modifier = Modifier.height(4.dp))
                ProgressBar(
                    ratio = ratio.toFloat(),
                    color = ratioColor(1.0 - ratio),
                    modifier = Modifier.fillMaxWidth().height(8.dp)
                )
            }
        }

        if (balance.planStatus == "expired") {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                stringResource(R.string.quota_plan_expired),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFEF5350)
            )
        }

        if (balance.planUsed != null && balance.planLimit != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                stringResource(
                    R.string.quota_plan_usage_format,
                    formatMoney(balance.planUsed, currency),
                    formatMoney(balance.planLimit, currency)
                ),
                style = MaterialTheme.typography.bodySmall
            )
            balance.planPercent?.let { percent ->
                Spacer(modifier = Modifier.height(4.dp))
                val ratio = (percent / 100.0).coerceIn(0.0, 1.0)
                ProgressBar(
                    ratio = ratio.toFloat(),
                    color = ratioColor(ratio),
                    modifier = Modifier.fillMaxWidth().height(8.dp)
                )
            }
        }

        balance.todaySpend?.let { SpendRow(stringResource(R.string.quota_today_spend), it, currency) }
        balance.weekSpend?.let { SpendRow(stringResource(R.string.quota_week_spend), it, currency) }
        balance.monthSpend?.let {
            val label = stringResource(R.string.quota_month_spend) +
                if (balance.monthSinceTracking == true) "" else "*"
            SpendRow(label, it, currency)
        }
        balance.allTimeSpend?.let { SpendRow(stringResource(R.string.quota_all_time_spend), it, currency) }
        balance.giftBalance?.let { SpendRow(stringResource(R.string.quota_gift_balance), it, currency) }
        balance.cashBalance?.let { SpendRow(stringResource(R.string.quota_cash_balance), it, currency) }
        balance.requestCount?.let { count ->
            Text(
                stringResource(R.string.quota_requests_format, count),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        balance.expiresAt?.takeIf { it.isNotBlank() }?.let { expires ->
            Text(
                stringResource(R.string.quota_expires_on_format, formatTime(expires, LocalContext.current)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        balance.tranches?.forEach { tranche ->
            val trancheCurrency = tranche.currency ?: currency
            val expiresText = tranche.expiresAt?.takeIf { it.isNotBlank() }?.let {
                stringResource(R.string.quota_expires_on_format, formatTime(it, LocalContext.current))
            }
            val text = buildString {
                append("+ ")
                append(formatMoney(tranche.amount, trancheCurrency))
                if (expiresText != null) {
                    append(" · ")
                    append(expiresText)
                }
            }
            Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    provider.balanceUsd?.let { usd ->
        SpendRow(stringResource(R.string.quota_prepaid_usd), usd, "USD")
    }
}

@Composable
private fun SpendRow(label: String, value: Double, currency: String?) {
    Spacer(modifier = Modifier.height(6.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall)
        Text(formatMoney(value, currency), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun UsageSummarySection(summary: UsageSummary) {
    Spacer(modifier = Modifier.height(12.dp))
    HorizontalDivider()
    Spacer(modifier = Modifier.height(12.dp))
    Text(
        stringResource(R.string.quota_account_usage),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
    )
    val periodLabel = when (summary.period) {
        "today" -> stringResource(R.string.period_today)
        "week" -> stringResource(R.string.period_week)
        "month" -> stringResource(R.string.period_month)
        "allTime" -> stringResource(R.string.period_all_time)
        else -> null
    }
    if (periodLabel != null) {
        Text(periodLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    summary.requests?.let { SummaryRow(stringResource(R.string.quota_requests_label), formatNumber(it)) }
    summary.totalTokens?.let { SummaryRow(stringResource(R.string.stat_tokens), formatNumber(it)) }
    summary.inputTokens?.let { SummaryRow(stringResource(R.string.session_input), formatNumber(it)) }
    summary.outputTokens?.let { SummaryRow(stringResource(R.string.session_output), formatNumber(it)) }
    summary.cacheReadTokens?.let { SummaryRow(stringResource(R.string.session_cache_read), formatNumber(it)) }
    summary.cacheCreationTokens?.let { SummaryRow(stringResource(R.string.session_cache_write), formatNumber(it)) }
    summary.standardCost?.let { SummaryRow(stringResource(R.string.quota_standard_cost), formatCost(it)) }
    summary.actualCost?.let { SummaryRow(stringResource(R.string.quota_actual_cost), formatCost(it)) }
    summary.averageDurationMs?.let {
        SummaryRow(stringResource(R.string.quota_avg_duration), stringResource(R.string.quota_ms_format, it))
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun boundaryText(boundaryKind: String?, time: String): String = when (boundaryKind) {
    "expiry" -> stringResource(R.string.quota_expires_format, time)
    "mixed" -> stringResource(R.string.quota_resets_expires_format, time)
    else -> stringResource(R.string.quota_resets_format, time)
}

@Composable
private fun windowKindLabel(kind: String): String = when (kind) {
    "session" -> stringResource(R.string.quota_window_session)
    "daily" -> stringResource(R.string.quota_window_daily)
    "weekly" -> stringResource(R.string.quota_window_weekly)
    "billing" -> stringResource(R.string.quota_window_billing)
    "credits" -> stringResource(R.string.quota_window_credits)
    else -> kind.replaceFirstChar { it.uppercase() }
}

@Composable
private fun providerStatusLabel(status: String): String? = when (status) {
    "", "ok" -> null
    "rateLimited" -> stringResource(R.string.quota_status_rate_limited)
    "sourceRateLimited" -> stringResource(R.string.quota_status_source_rate_limited)
    "unauthorized" -> stringResource(R.string.quota_status_unauthorized)
    "unavailable" -> stringResource(R.string.quota_status_unavailable)
    "error" -> stringResource(R.string.quota_status_error)
    "notConfigured" -> stringResource(R.string.quota_status_not_configured)
    "disabled" -> stringResource(R.string.quota_status_disabled)
    else -> status.replaceFirstChar { it.uppercase() }
}

private fun statusColor(status: String): Color = when (status) {
    "warning", "rateLimited", "sourceRateLimited" -> Color(0xFFFFA726)
    "error", "unauthorized", "unavailable" -> Color(0xFFEF5350)
    "notConfigured", "disabled" -> Color(0xFF9E9E9E)
    else -> Color(0xFF66BB6A)
}

private fun ratioColor(ratio: Double): Color = when {
    ratio >= 0.8 -> Color(0xFFEF5350)
    ratio >= 0.5 -> Color(0xFFFFA726)
    else -> Color(0xFF66BB6A)
}

private fun providerUrgency(provider: LimitProvider): Double {
    val remaining = provider.windows.orEmpty().mapNotNull { window ->
        when {
            window.remainingPercent != null -> window.remainingPercent
            window.usedPercent != null -> 100.0 - window.usedPercent
            window.used != null && window.limit != null && window.limit > 0 ->
                (1.0 - window.used / window.limit) * 100.0
            else -> null
        }
    }
    return remaining.minOrNull() ?: Double.MAX_VALUE
}

internal fun providerLabel(id: String): String = PROVIDER_LABELS[id] ?: id.replaceFirstChar { it.uppercase() }

private val PROVIDER_LABELS = mapOf(
    "claude" to "Claude",
    "codex" to "Codex",
    "opencode" to "OpenCode",
    "hermes" to "Hermes",
    "cursor" to "Cursor",
    "antigravity" to "Antigravity",
    "cline" to "Cline",
    "factory" to "Factory Droid",
    "kimi" to "Kimi",
    "grok" to "Grok",
    "copilot" to "GitHub Copilot",
    "zed" to "Zed",
    "commandcode" to "Command Code",
    "mimo" to "Xiaomi MiMo",
    "muse" to "Muse",
    "zai" to "GLM",
    "zaiteam" to "GLM Team",
    "kiro" to "Kiro",
    "workbuddy" to "WorkBuddy",
    "qoder" to "Qoder",
    "deepseek" to "DeepSeek",
    "devin" to "Devin",
    "minimax" to "Minimax",
    "mistral" to "Mistral",
    "gemini" to "Gemini",
    "typesafe" to "TypeSafe",
    "openrouter" to "OpenRouter",
    "volcengine" to "Volcengine",
    "ollama" to "Ollama",
    "trae" to "Trae CN",
    "alibaba" to "Alibaba Cloud",
    "stepfun" to "StepFun",
    "notion" to "Notion AI",
    "manus" to "Manus",
    "hark" to "Hark",
    "opendesign" to "OpenDesign",
    "thirdparty" to "Third-party APIs"
)

private fun formatMoney(value: Double, currency: String?): String {
    val code = currency?.trim()?.uppercase(Locale.US).orEmpty()
    return when {
        code.isEmpty() || code == "USD" -> formatCost(value)
        code == "CREDITS" -> "${formatAmount(value)} Credits"
        else -> "$code ${formatAmount(value)}"
    }
}

private fun formatAmount(value: Double): String =
    if (value == value.toLong().toDouble()) value.toLong().toString()
    else String.format(Locale.US, "%.2f", value)

@Composable
fun DevicesTab(
    devices: List<DeviceRecord>,
    deletingDeviceId: String?,
    onDeleteDevice: (String) -> Unit,
    systemReadings: List<SystemReading> = emptyList()
) {
    if (devices.isEmpty()) {
        EmptyTabState(Icons.Default.Devices, stringResource(R.string.devices_no_devices))
        return
    }

    val readingsByDevice = remember(systemReadings) {
        systemReadings.associateBy { it.deviceId }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabSummary(
            stringResource(
                R.string.devices_summary_format,
                devices.size,
                devices.count { !it.stale }
            )
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(devices) { device ->
                DeviceCard(
                    device = device,
                    systemReading = readingsByDevice[device.deviceId],
                    isDeleting = deletingDeviceId == device.deviceId,
                    onDeleteDevice = onDeleteDevice
                )
            }
        }
    }
}

@Composable
fun SystemTab(
    systemReadings: List<SystemReading>,
    devices: List<DeviceRecord>,
    onRefresh: () -> Unit
) {
    val deviceNames = remember(devices) {
        devices.associate { it.deviceId to deviceDisplayName(it) }
    }
    if (systemReadings.isEmpty()) {
        EmptyTabState(
            icon = Icons.Default.Storage,
            title = stringResource(R.string.system_no_data),
            hint = stringResource(R.string.system_no_data_hint)
        )
        return
    }
    Column(modifier = Modifier.fillMaxSize()) {
        TabSummaryRow(
            text = stringResource(R.string.system_summary_format, systemReadings.size),
            trailing = {
                IconButton(onClick = onRefresh) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.system_refresh)
                    )
                }
            }
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(systemReadings.sortedByDescending { it.cpu ?: 0.0 }, key = { it.deviceId }) { reading ->
                SystemDeviceCard(
                    reading = reading,
                    deviceName = deviceNames[reading.deviceId] ?: reading.deviceId
                )
            }
        }
    }
}

@Composable
private fun SystemDeviceCard(reading: SystemReading, deviceName: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    deviceName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (reading.ageMs > 0) {
                    Text(
                        stringResource(R.string.system_age_format, reading.ageMs / 1000),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            reading.cpu?.let { cpu ->
                val ratio = (cpu / 100.0).coerceIn(0.0, 1.0)
                Spacer(modifier = Modifier.height(10.dp))
                SystemMetricBar(stringResource(R.string.system_cpu_format, cpu), ratio)
            }
            val total = reading.total
            val ram = reading.ram
            if (total != null && ram != null && total > 0) {
                val ratio = (ram / total).coerceIn(0.0, 1.0)
                Spacer(modifier = Modifier.height(10.dp))
                SystemMetricBar(
                    stringResource(R.string.system_ram_format, formatBytes(ram), formatBytes(total), ratio * 100),
                    ratio
                )
            }
            reading.gpu?.let { gpu ->
                val ratio = (gpu / 100.0).coerceIn(0.0, 1.0)
                Spacer(modifier = Modifier.height(10.dp))
                SystemMetricBar(stringResource(R.string.system_gpu_format, gpu), ratio)
            }
            val networkParts = buildList {
                reading.rx?.let { add("↓ ${formatByteRate(it)}") }
                reading.tx?.let { add("↑ ${formatByteRate(it)}") }
            }
            if (networkParts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.devices_system_network), style = MaterialTheme.typography.bodySmall)
                    Text(networkParts.joinToString(" · "), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                }
            }
            if (reading.read != null || reading.write != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.devices_system_disk), style = MaterialTheme.typography.bodySmall)
                    val text = buildList {
                        reading.read?.let { add("R ${formatByteRate(it)}") }
                        reading.write?.let { add("W ${formatByteRate(it)}") }
                    }.joinToString(" · ")
                    Text(text, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun SystemMetricBar(label: String, ratio: Double) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        ProgressBar(
            ratio = ratio.toFloat(),
            color = ratioColor(ratio),
            modifier = Modifier.fillMaxWidth().height(8.dp)
        )
    }
}

@Composable
fun DeviceCard(
    device: DeviceRecord,
    systemReading: SystemReading? = null,
    isDeleting: Boolean = false,
    onDeleteDevice: (String) -> Unit
) {
    var showDetail by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val name = deviceDisplayName(device)
    val osLabel = deviceOsLabel(device)
    val secondary = listOfNotNull(
        device.hostname?.takeIf { it.isNotBlank() && it != name },
        osLabel.takeIf { it.isNotBlank() }
    ).joinToString(" · ")
    val allTime = device.allTime ?: device.periods?.allTime

    Card(modifier = Modifier.fillMaxWidth().clickable { showDetail = true }) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Computer,
                contentDescription = null,
                tint = if (device.stale) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    if (device.stale) {
                        Spacer(modifier = Modifier.width(6.dp))
                        StaleBadge()
                    }
                }
                if (secondary.isNotBlank()) {
                    Text(
                        secondary,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                allTime?.let {
                    Text(
                        stringResource(R.string.devices_total_format, formatCompactNumber(it.totalTokens), formatCost(it.costUsd)),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium
                    )
                }
                device.updatedAt?.let { updated ->
                    Text(
                        stringResource(R.string.devices_last_seen_format, formatTime(updated, LocalContext.current)),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (device.stale) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (isDeleting) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            } else {
                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.action_delete_device), tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (showDetail) {
        AlertDialog(
            onDismissRequest = { showDetail = false },
            title = { Text(name) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionTitle(stringResource(R.string.session_stats))
                    SummaryRow(stringResource(R.string.period_today), devicePeriodSummary(device.today ?: device.periods?.today))
                    SummaryRow(stringResource(R.string.period_month), devicePeriodSummary(device.month ?: device.periods?.month))
                    SummaryRow(stringResource(R.string.period_all_time), devicePeriodSummary(allTime))

                    val infoRows = buildList<Pair<String, String>> {
                        device.hostname?.takeIf { it.isNotBlank() && it != name }?.let {
                            add(stringResource(R.string.devices_host_label) to it)
                        }
                        osLabel.takeIf { it.isNotBlank() }?.let {
                            add(stringResource(R.string.devices_os_label) to it)
                        }
                        device.platform?.takeIf { it.isNotBlank() && it != osLabel }?.let {
                            add(stringResource(R.string.devices_platform_label) to it)
                        }
                        device.agentVersion?.takeIf { it.isNotBlank() }?.let { version ->
                            val runtime = device.agentRuntime?.takeIf { it.isNotBlank() }
                            add(stringResource(R.string.devices_agent_label) to listOfNotNull(version, runtime).joinToString(" · "))
                        }
                        device.deviceKind?.takeIf { it.isNotBlank() && it != "computer" }?.let { kind ->
                            add(stringResource(R.string.devices_kind_label) to kind.replaceFirstChar { it.uppercase() })
                        }
                        device.syncUploadIntervalMs?.takeIf { it > 0 }?.let {
                            add(stringResource(R.string.devices_upload_interval_label) to stringResource(R.string.devices_upload_interval_format, it / 60000))
                        }
                        if (device.stale) add(stringResource(R.string.devices_status_label) to stringResource(R.string.devices_stale))
                    }
                    if (infoRows.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        SectionTitle(stringResource(R.string.devices_info_title))
                        infoRows.forEach { (label, value) -> SummaryRow(label, value) }
                    }

                    val clients = allTime?.clients
                    if (!clients.isNullOrEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        SectionTitle(stringResource(R.string.devices_top_tools))
                        clients.entries.sortedByDescending { it.value }.take(5).forEach { (client, tokens) ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ToolAvatar(client, toolLabel(client), toolColor(client), 18.dp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    toolLabel(client),
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(formatNumber(tokens), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            }
                        }
                    }

                    val models = allTime?.models
                    if (!models.isNullOrEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        SectionTitle(stringResource(R.string.devices_top_models))
                        models.entries.sortedByDescending { it.value }.take(5).forEach { (model, tokens) ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    model,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(formatNumber(tokens), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            }
                        }
                    }

                    systemReading?.let { SystemReadingSection(it) }

                    DeviceHealthSection(device)
                }
            },
            confirmButton = { TextButton(onClick = { showDetail = false }) { Text(stringResource(R.string.session_close)) } }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.device_delete_title)) },
            text = { Text(stringResource(R.string.device_delete_message, name)) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDeleteDevice(device.deviceId)
                }) { Text(stringResource(R.string.device_delete_confirm), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(stringResource(R.string.device_delete_cancel)) }
            }
        )
    }
}

@Composable
private fun StaleBadge() {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
        Text(
            stringResource(R.string.devices_stale),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onErrorContainer
        )
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun SystemReadingSection(reading: SystemReading) {
    Spacer(modifier = Modifier.height(4.dp))
    SectionTitle(stringResource(R.string.devices_system_title))
    reading.cpu?.let {
        SummaryRow(
            stringResource(R.string.devices_system_cpu),
            stringResource(R.string.devices_system_percent_format, it)
        )
    }
    val total = reading.total
    val ram = reading.ram
    if (total != null && ram != null && total > 0) {
        SummaryRow(
            stringResource(R.string.devices_system_ram),
            stringResource(
                R.string.devices_system_ram_format,
                formatBytes(ram),
                formatBytes(total),
                (ram / total) * 100.0
            )
        )
    }
    reading.gpu?.let {
        SummaryRow(
            stringResource(R.string.devices_system_gpu),
            stringResource(R.string.devices_system_percent_format, it)
        )
    }
    val rx = reading.rx
    val tx = reading.tx
    if (rx != null || tx != null) {
        SummaryRow(
            stringResource(R.string.devices_system_network),
            stringResource(
                R.string.devices_system_network_format,
                formatByteRate(tx ?: 0.0),
                formatByteRate(rx ?: 0.0)
            )
        )
    }
    val read = reading.read
    val write = reading.write
    if (read != null || write != null) {
        SummaryRow(
            stringResource(R.string.devices_system_disk),
            stringResource(
                R.string.devices_system_disk_format,
                formatByteRate(read ?: 0.0),
                formatByteRate(write ?: 0.0)
            )
        )
    }
    if (reading.ageMs > 0) {
        Text(
            stringResource(R.string.devices_system_age_format, reading.ageMs / 1000),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun formatBytes(bytes: Double): String = when {
    bytes >= 1_073_741_824 -> String.format(Locale.US, "%.1fGB", bytes / 1_073_741_824)
    bytes >= 1_048_576 -> String.format(Locale.US, "%.1fMB", bytes / 1_048_576)
    bytes >= 1024 -> String.format(Locale.US, "%.0fKB", bytes / 1024)
    else -> String.format(Locale.US, "%.0fB", bytes)
}

private fun formatByteRate(bytesPerSecond: Double): String = when {
    bytesPerSecond >= 1_048_576 -> String.format(Locale.US, "%.1fMB/s", bytesPerSecond / 1_048_576)
    bytesPerSecond >= 1024 -> String.format(Locale.US, "%.1fKB/s", bytesPerSecond / 1024)
    else -> String.format(Locale.US, "%.0fB/s", bytesPerSecond)
}

@Composable
private fun DeviceHealthSection(device: DeviceRecord) {
    val health = device.clientHealth ?: return
    val entries = health.clients.orEmpty()
    if (entries.isEmpty()) return
    // Only attention/waiting rows are expanded. A device that tracks 35 tools
    // reports "source-missing" for most of them; listing every one turns a
    // diagnostic into a wall of noise. The counts still account for all of them.
    val problems = entries.filter {
        it.value.overall == "attention" || it.value.overall == "waiting"
    }.entries.sortedWith(compareBy({ healthRank(it.value.overall) }, { it.key }))
    val healthyCount = entries.count { it.value.overall == "healthy" }
    val unavailableCount = entries.count { it.value.overall == "unavailable" }
    val unknownCount = entries.count { it.value.overall == "unknown" }

    Spacer(modifier = Modifier.height(4.dp))
    SectionTitle(stringResource(R.string.devices_health_title))
    if (problems.isEmpty() && unavailableCount == 0 && unknownCount == 0) {
        Text(
            stringResource(R.string.health_all_healthy),
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF4CAF50)
        )
    } else {
        problems.take(6).forEach { (client, entry) -> HealthClientRow(client, entry) }
        if (problems.size > 6) {
            Text(
                stringResource(R.string.health_more_format, problems.size - 6),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        val summary = buildList {
            if (healthyCount > 0) add(stringResource(R.string.health_healthy_count_format, healthyCount))
            if (unavailableCount > 0) add(stringResource(R.string.health_unavailable_count_format, unavailableCount))
            if (unknownCount > 0) add(stringResource(R.string.health_unknown_count_format, unknownCount))
        }
        if (summary.isNotEmpty()) {
            Text(
                summary.joinToString(" · "),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    health.observedAt?.takeIf { it.isNotBlank() }?.let { observed ->
        Text(
            stringResource(R.string.quota_updated_format, formatTime(observed, LocalContext.current)),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun HealthClientRow(client: String, entry: ClientHealthEntry) {
    Column(modifier = Modifier.padding(vertical = 3.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ToolAvatar(client, toolLabel(client), toolColor(client), 16.dp)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                toolLabel(client),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Text(
                healthStateLabel(entry.overall),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = healthColor(entry.overall)
            )
        }
        entry.source?.let { source ->
            if (source.checkedCount > 0) {
                Text(
                    stringResource(R.string.health_source_format, source.detectedCount, source.checkedCount),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        entry.collection?.let { collection ->
            when (collection.state) {
                "failed" -> {
                    Text(
                        stringResource(R.string.health_collection_failed_format, collection.syncFailureStage ?: "unknown"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    collection.lastSuccessAt?.takeIf { it.isNotBlank() }?.let { success ->
                        Text(
                            stringResource(R.string.health_last_success_format, formatTime(success, LocalContext.current)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                "pending", "idle" -> Text(
                    stringResource(R.string.health_collection_state_format, collection.state),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        entry.data?.let { data ->
            val parts = mutableListOf<String>()
            if (data.liveTokens > 0) {
                parts += stringResource(R.string.health_live_tokens_format, formatNumber(data.liveTokens))
            }
            data.lastActivityDay?.takeIf { it.isNotBlank() }?.let {
                parts += stringResource(R.string.health_last_activity_format, it)
            }
            if (parts.isNotEmpty()) {
                Text(
                    parts.joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        entry.diagnostics?.takeIf { it.isNotEmpty() }?.let { diagnostics ->
            Text(
                stringResource(R.string.health_diagnostics_format, diagnostics.joinToString(", ") { it.code }),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun healthStateLabel(state: String): String = when (state) {
    "healthy" -> stringResource(R.string.health_state_healthy)
    "waiting" -> stringResource(R.string.health_state_waiting)
    "attention" -> stringResource(R.string.health_state_attention)
    "unavailable" -> stringResource(R.string.health_state_unavailable)
    else -> stringResource(R.string.health_state_unknown)
}

private fun healthColor(state: String): Color = when (state) {
    "healthy" -> Color(0xFF4CAF50)
    "waiting" -> Color(0xFFFFA726)
    "attention" -> Color(0xFFEF5350)
    "unavailable" -> Color(0xFF9E9E9E)
    else -> Color(0xFF9E9E9E)
}

private fun healthRank(state: String): Int = when (state) {
    "attention" -> 0
    "unavailable" -> 1
    "waiting" -> 2
    "unknown" -> 3
    else -> 4
}

private fun deviceDisplayName(device: DeviceRecord): String =
    device.deviceId.takeIf { it.isNotBlank() }
        ?: device.hostname?.takeIf { it.isNotBlank() }
        ?: "device"

private fun deviceOsLabel(device: DeviceRecord): String {
    val os = listOfNotNull(
        device.osName?.takeIf { it.isNotBlank() },
        device.osVersion?.takeIf { it.isNotBlank() }
    ).joinToString(" ")
    return os.ifBlank { device.platform.orEmpty() }
}

@Composable
private fun devicePeriodSummary(period: UsagePeriod?): String =
    if (period == null) stringResource(R.string.session_na)
    else "${formatNumber(period.totalTokens)} · ${formatCost(period.costUsd)}"

@Composable
fun ModelsTab(
    today: UsagePeriod? = null,
    month: UsagePeriod? = null,
    allTime: UsagePeriod?
) {
    var selected by remember { mutableIntStateOf(2) }
    val period = when (selected) {
        0 -> today
        1 -> month
        else -> allTime
    }
    val rawModels = period?.models ?: emptyMap()
    val models = ModelAliasRegistry.groupModels(rawModels)
    val modelCosts = ModelAliasRegistry.groupCosts(rawModels, period?.modelCosts)
    val modelOutputs = ModelAliasRegistry.groupLongs(rawModels, period?.modelOutputs)
    val modelCacheReads = ModelAliasRegistry.groupLongs(rawModels, period?.modelCacheReads)

    Column(modifier = Modifier.fillMaxSize()) {
        PeriodFilterRow(selected = selected, onSelect = { selected = it })
        if (models.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                EmptyTabState(
                    icon = Icons.Default.ModelTraining,
                    title = stringResource(R.string.models_no_data)
                )
            }
            return@Column
        }

        val rows = models.entries.sortedByDescending { it.value }.map { (model, tokens) ->
            val vendor = modelVendorFor(model)
            UsageRowData(
                avatarTool = vendor ?: model,
                avatarLabel = if (vendor != null) toolLabel(vendor) else model,
                title = model,
                color = toolColor(vendor ?: model),
                tokens = tokens,
                cost = modelCosts[model],
                output = modelOutputs[model],
                cacheRead = modelCacheReads[model]
            )
        }
        val totalTokens = models.values.sum().coerceAtLeast(1L)

        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            UsageBreakdownList(
                summary = stringResource(
                    R.string.models_summary_format,
                    rows.size,
                    formatCompactNumber(totalTokens),
                    formatCost(modelCosts.values.sum())
                ),
                rows = rows,
                totalTokens = totalTokens
            )
        }
    }
}

@Composable
fun ToolsTab(
    today: UsagePeriod? = null,
    month: UsagePeriod? = null,
    allTime: UsagePeriod?
) {
    var selected by remember { mutableIntStateOf(2) }
    val period = when (selected) {
        0 -> today
        1 -> month
        else -> allTime
    }
    val tools = period?.clients ?: emptyMap()
    val toolCosts = period?.clientCosts ?: emptyMap()
    val toolOutputs = period?.clientOutputs ?: emptyMap()
    val toolCacheReads = period?.clientCacheReads ?: emptyMap()

    Column(modifier = Modifier.fillMaxSize()) {
        PeriodFilterRow(selected = selected, onSelect = { selected = it })
        if (tools.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                EmptyTabState(
                    icon = Icons.Default.Language,
                    title = stringResource(R.string.tools_no_data)
                )
            }
            return@Column
        }

        val rows = tools.entries.sortedByDescending { it.value }.map { (tool, tokens) ->
            UsageRowData(
                avatarTool = tool,
                avatarLabel = toolLabel(tool),
                title = toolLabel(tool),
                color = toolColor(tool),
                tokens = tokens,
                cost = toolCosts[tool],
                output = toolOutputs[tool],
                cacheRead = toolCacheReads[tool]
            )
        }
        val totalTokens = tools.values.sum().coerceAtLeast(1L)

        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            UsageBreakdownList(
                summary = stringResource(
                    R.string.tools_summary_format,
                    rows.size,
                    formatCompactNumber(totalTokens),
                    formatCost(toolCosts.values.sum())
                ),
                rows = rows,
                totalTokens = totalTokens
            )
        }
    }
}

@Composable
internal fun PeriodFilterRow(selected: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(R.string.period_today, R.string.period_month, R.string.period_all_time)
            .forEachIndexed { index, res ->
                FilterChip(
                    selected = selected == index,
                    onClick = { onSelect(index) },
                    label = { Text(stringResource(res)) }
                )
            }
    }
}

private data class UsageRowData(
    val avatarTool: String,
    val avatarLabel: String,
    val title: String,
    val color: Color,
    val tokens: Long,
    val cost: Double?,
    val output: Long?,
    val cacheRead: Long?
)

@Composable
internal fun EmptyTabState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    hint: String? = null
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (hint != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(hint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
internal fun TabSummary(text: String) {
    Text(
        text,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
internal fun TabSummaryRow(text: String, trailing: (@Composable () -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        trailing?.invoke()
    }
}

@Composable
private fun UsageBreakdownList(summary: String, rows: List<UsageRowData>, totalTokens: Long) {
    Column(modifier = Modifier.fillMaxSize()) {
        TabSummary(summary)
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 4.dp)
        ) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        rows.forEachIndexed { index, row ->
                            if (index > 0) {
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 14.dp))
                            }
                            UsageRankRow(rank = index + 1, row = row, totalTokens = totalTokens)
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun formatShareFraction(fraction: Double): String =
    if (fraction > 0.0 && fraction < 0.0005) {
        stringResource(R.string.overview_share_small)
    } else {
        stringResource(R.string.overview_share_format, fraction * 100)
    }

@Composable
private fun UsageRankRow(rank: Int, row: UsageRowData, totalTokens: Long) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                rank.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(20.dp)
            )
            ToolAvatar(tool = row.avatarTool, label = row.avatarLabel, color = row.color, size = 22.dp)
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    row.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val detail = buildList {
                    row.output?.let {
                        add(stringResource(R.string.models_output_format, formatCompactNumber(it)))
                    }
                    row.cacheRead?.let {
                        add(stringResource(R.string.models_cache_format, formatCompactNumber(it)))
                    }
                }.joinToString(" · ")
                if (detail.isNotBlank()) {
                    Text(
                        detail,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    formatCompactNumber(row.tokens),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    row.cost?.let {
                        Text(
                            formatCost(it),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            " · ",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        formatShareFraction(row.tokens.toDouble() / totalTokens),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { (row.tokens.toFloat() / totalTokens).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp),
            color = row.color,
            strokeCap = StrokeCap.Butt,
            gapSize = 0.dp,
            drawStopIndicator = {}
        )
    }
}

private val TOOL_LABELS = mapOf(
    "claude" to "Claude Code", "codex" to "Codex", "opencode" to "OpenCode",
    "hermes" to "Hermes Agent", "openclaw" to "OpenClaw", "cursor" to "Cursor",
    "antigravity" to "Antigravity", "cline" to "Cline", "amp" to "Amp",
    "droid" to "Factory Droid", "kimi" to "Kimi", "qwen" to "Qwen",
    "grok" to "Grok Build", "copilot" to "GitHub Copilot", "pi" to "Pi",
    "omp" to "Oh My Pi", "goose" to "Goose", "zed" to "Zed",
    "kilo" to "Kilo", "kilocode" to "Kilo", "commandcode" to "Command Code",
    "mimo" to "Xiaomi MiMo", "micode" to "Xiaomi MiMo", "muse" to "Muse Code",
    "zcode" to "ZCode", "kiro" to "Kiro", "codebuddy" to "CodeBuddy",
    "workbuddy" to "WorkBuddy", "proma" to "Proma", "catpaw" to "CatPaw",
    "qodercn" to "Qoder CN", "reasonix" to "Reasonix", "dsh" to "DeepSeek Harness",
    "cherrystudio" to "Cherry Studio", "lmstudio" to "LM Studio",
    "unsloth" to "Unsloth", "devin" to "Devin", "fx" to "fx",
    "mcode" to "MiniMax Code", "gemini" to "Gemini",
    "mistral" to "Mistral", "senpi" to "OmO Native", "prime-agent" to "Prime Agent",
    "jcode" to "Jcode", "junie" to "Junie", "opencodereview" to "OpenCodeReview",
    "raven" to "Raven", "augment" to "Augment Code",
    "manus" to "Manus", "hark" to "Hark", "opendesign" to "OpenDesign",
    // Limit-provider and model-vendor ids shown by the API Keys tab.
    "openai" to "OpenAI", "anthropic" to "Anthropic", "google" to "Google",
    "bigmodel" to "BigModel", "zhipu" to "Zhipu GLM", "bailian" to "Ali Bailian",
    "xai" to "xAI", "mistral" to "Mistral", "cohere" to "Cohere",
    "openrouter" to "OpenRouter", "groq" to "Groq", "together" to "Together",
    "deepseek" to "DeepSeek", "meta" to "Meta", "moonshot" to "Moonshot",
    "zai" to "Z.AI", "xiaomi" to "Xiaomi", "minimax" to "MiniMax"
)

internal val TOOL_COLORS = mapOf(
    "claude" to Color(0xFFCC7C5E), "codex" to Color(0xFF49A3B0),
    "hermes" to Color(0xFFD4AF37), "gemini" to Color(0xFF4285F4),
    "antigravity" to Color(0xFF4285F4), "cline" to Color(0xFF323B43),
    "kimi" to Color(0xFF16191E), "grok" to Color(0xFF000000),
    "copilot" to Color(0xFF24292F), "deepseek" to Color(0xFF4D6BFE),
    "cursor" to Color(0xFF000000), "opencode" to Color(0xFF000000),
    "openclaw" to Color(0xFFFF4D4D), "xai" to Color(0xFF000000),
    "meta" to Color(0xFF1D65C1), "mistral" to Color(0xFFFA520F),
    "qwen" to Color(0xFF615CED), "pi" to Color(0xFF000000),
    "zed" to Color(0xFF4173E7), "kilo" to Color(0xFFE8B800),
    "kilocode" to Color(0xFFE8B800), "mimo" to Color(0xFFFF6700),
    "micode" to Color(0xFFFF6700), "zcode" to Color(0xFF000000),
    "amp" to Color(0xFFF97316), "droid" to Color(0xFF1F2937),
    "omp" to Color(0xFF111827), "goose" to Color(0xFFFF6B00),
    "commandcode" to Color(0xFF5B8DEF), "muse" to Color(0xFF7C3AED),
    "kiro" to Color(0xFF8B5CF6), "codebuddy" to Color(0xFF2F6BFF),
    "workbuddy" to Color(0xFF10B981), "proma" to Color(0xFF6366F1),
    "catpaw" to Color(0xFFF59E0B), "qodercn" to Color(0xFF00A3FF),
    "reasonix" to Color(0xFF0EA5E9), "dsh" to Color(0xFF4D6BFE),
    "cherrystudio" to Color(0xFFFF5A5F), "lmstudio" to Color(0xFF6D28D9),
    "unsloth" to Color(0xFF22C55E), "devin" to Color(0xFF2563EB),
    "fx" to Color(0xFF64748B), "mcode" to Color(0xFFF23F5D),
    "manus" to Color(0xFF6B4EFF), "hark" to Color(0xFF16A34A),
    "opendesign" to Color(0xFFEC4899), "raven" to Color(0xFF0F766E),
    "augment" to Color(0xFF7C3AED), "junie" to Color(0xFFF97316),
    "opencodereview" to Color(0xFF0EA5E9), "prime-agent" to Color(0xFF334155),
    "jcode" to Color(0xFF14B8A6), "senpi" to Color(0xFF8B5CF6),
    "moonshot" to Color(0xFF16191E), "zai" to Color(0xFF000000),
    "cohere" to Color(0xFF39594D), "xiaomi" to Color(0xFFFF6700),
    "minimax" to Color(0xFFF23F5D),
    "openai" to Color(0xFF49A3B0), "anthropic" to Color(0xFFCC7C5E),
    "google" to Color(0xFF4285F4), "bigmodel" to Color(0xFF3B7CFF),
    "zhipu" to Color(0xFF3B7CFF), "bailian" to Color(0xFFFF6A00),
    "openrouter" to Color(0xFF6E40C9), "groq" to Color(0xFFF86624),
    "together" to Color(0xFF0F9AF0)
)

internal val DEFAULT_TOOL_COLOR = Color(0xFF6AB4F0)

internal fun toolLabel(id: String): String = TOOL_LABELS[id] ?: id.replaceFirstChar { it.uppercase() }

internal fun toolColor(id: String): Color = TOOL_COLORS[id] ?: DEFAULT_TOOL_COLOR

private fun modelVendorFor(model: String): String? {
    val name = model.lowercase()
    return when {
        Regex("^(?:cursor-)?auto$").matches(name) -> "cursor"
        Regex("claude|anthropic|sonnet|opus|haiku").containsMatchIn(name) -> "claude"
        Regex("""gpt|openai|codex|^o[134](?:-|$)|chatgpt""").containsMatchIn(name) -> "codex"
        Regex("gemini|gemma|google").containsMatchIn(name) -> "gemini"
        Regex("grok|xai").containsMatchIn(name) -> "xai"
        Regex("deepseek").containsMatchIn(name) -> "deepseek"
        Regex("llama|meta").containsMatchIn(name) -> "meta"
        Regex("mistral|mixtral|codestral").containsMatchIn(name) -> "mistral"
        Regex("qwen|qwq|qvq").containsMatchIn(name) -> "qwen"
        Regex("kimi|moonshot").containsMatchIn(name) -> "kimi"
        Regex("minimax").containsMatchIn(name) -> "minimax"
        Regex("""^pi(?:-|$)""").containsMatchIn(name) -> "pi"
        Regex("^copilot|github").containsMatchIn(name) -> "copilot"
        else -> null
    }
}

private val TOOL_ICONS = mapOf(
    "claude" to R.raw.ic_tool_claude, "codex" to R.raw.ic_tool_codex,
    "hermes" to R.raw.ic_tool_hermes, "gemini" to R.raw.ic_tool_gemini,
    "cursor" to R.raw.ic_tool_cursor, "opencode" to R.raw.ic_tool_opencode,
    "openclaw" to R.raw.ic_tool_openclaw, "antigravity" to R.raw.ic_tool_antigravity,
    "cline" to R.raw.ic_tool_cline, "kimi" to R.raw.ic_tool_moonshot,
    "qwen" to R.raw.ic_tool_qwen, "grok" to R.raw.ic_tool_grok,
    "copilot" to R.raw.ic_tool_copilot, "pi" to R.raw.ic_tool_pi,
    "zed" to R.raw.ic_tool_zed, "zcode" to R.raw.ic_tool_zai,
    "deepseek" to R.raw.ic_tool_deepseek, "xai" to R.raw.ic_tool_xai,
    "meta" to R.raw.ic_tool_meta, "mistral" to R.raw.ic_tool_mistral,
    "moonshot" to R.raw.ic_tool_moonshot, "zai" to R.raw.ic_tool_zai,
    "cohere" to R.raw.ic_tool_cohere, "xiaomi" to R.raw.ic_tool_xiaomi,
    "minimax" to R.raw.ic_tool_minimax,
    "openai" to R.raw.ic_tool_codex,
    "anthropic" to R.raw.ic_tool_claude, "google" to R.raw.ic_tool_gemini,
    "bigmodel" to R.raw.ic_tool_bigmodel,
    "zhipu" to R.raw.ic_tool_bigmodel
)

private val TOOL_RASTER_ICONS = mapOf(
    "amp" to R.drawable.ic_tool_amp,
    "droid" to R.drawable.ic_tool_droid,
    "omp" to R.drawable.ic_tool_omp,
    "goose" to R.drawable.ic_tool_goose,
    "kilo" to R.drawable.ic_tool_kilo,
    "kilocode" to R.drawable.ic_tool_kilo,
    "commandcode" to R.drawable.ic_tool_commandcode,
    "mimo" to R.drawable.ic_tool_mimo,
    "micode" to R.drawable.ic_tool_mimo,
    "muse" to R.drawable.ic_tool_muse,
    "kiro" to R.drawable.ic_tool_kiro,
    "codebuddy" to R.drawable.ic_tool_codebuddy,
    "workbuddy" to R.drawable.ic_tool_workbuddy,
    "proma" to R.drawable.ic_tool_proma,
    "catpaw" to R.drawable.ic_tool_catpaw,
    "qodercn" to R.drawable.ic_tool_qoder,
    "reasonix" to R.drawable.ic_tool_reasonix,
    "dsh" to R.drawable.ic_tool_dsh,
    "cherrystudio" to R.drawable.ic_tool_cherrystudio,
    "lmstudio" to R.drawable.ic_tool_lmstudio,
    "unsloth" to R.drawable.ic_tool_unsloth,
    "devin" to R.drawable.ic_tool_devin,
    "fx" to R.drawable.ic_tool_fx,
    "mcode" to R.drawable.ic_tool_mcode,
    "bailian" to R.drawable.ic_tool_alibaba,
    "alibaba" to R.drawable.ic_tool_alibaba,
    "openrouter" to R.drawable.ic_tool_openrouter,
)

private fun toolIconRes(id: String): Int? = TOOL_ICONS[id]

private fun toolRasterIconRes(id: String): Int? = TOOL_RASTER_ICONS[id]

@Composable
internal fun ToolAvatar(tool: String, label: String, color: Color, size: androidx.compose.ui.unit.Dp) {
    val rasterIconRes = toolRasterIconRes(tool)
    val iconRes = toolIconRes(tool)
    when {
        rasterIconRes != null -> {
            Image(
                painter = painterResource(id = rasterIconRes),
                contentDescription = label,
                modifier = Modifier.size(size)
            )
        }
        iconRes != null -> {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(iconRes)
                    .decoderFactory(SvgDecoder.Factory())
                    .build(),
                contentDescription = label,
                colorFilter = ColorFilter.tint(color),
                modifier = Modifier.size(size)
            )
        }
        else -> {
            // Fallback: colored circle with initials for unknown tools
            val initials = label.take(2)
            Canvas(modifier = Modifier.size(size)) {
                drawCircle(color = color)
                drawContext.canvas.nativeCanvas.drawText(
                    initials,
                    center.x,
                    center.y + 4.dp.toPx(),
                    android.graphics.Paint().apply {
                        this.color = android.graphics.Color.WHITE
                        textSize = size.toPx() * 0.40f
                        textAlign = android.graphics.Paint.Align.CENTER
                        isAntiAlias = true
                        typeface = android.graphics.Typeface.DEFAULT_BOLD
                    }
                )
            }
        }
    }
}

private data class SessionDisplayRow(
    val session: SessionInfo,
    val isChild: Boolean,
    val childCount: Int
)

private fun buildSessionDisplayRows(sessions: List<SessionInfo>): List<SessionDisplayRow> {
    val byKey = sessions.associateBy { "${it.client}:${it.sessionId}" }
    val byT3 = sessions.mapNotNull { session ->
        session.t3ThreadId?.takeIf { it.isNotBlank() }?.let { it to session }
    }.toMap()
    val childrenByParent = mutableMapOf<String, MutableList<SessionInfo>>()
    val childKeys = mutableSetOf<String>()
    val parentOf = mutableMapOf<String, String>()
    for (session in sessions) {
        val key = "${session.client}:${session.sessionId}"
        val parentKey = session.parentSessionId?.takeIf { it.isNotBlank() }?.let { parentId ->
            val parentClient = session.parentClient?.takeIf { it.isNotBlank() } ?: session.client
            "$parentClient:$parentId"
        }?.takeIf { it != key && byKey.containsKey(it) }
            ?: session.t3ParentThreadId?.takeIf { it.isNotBlank() }?.let { parentThread ->
                byT3[parentThread]?.let { parent -> "${parent.client}:${parent.sessionId}" }
            }?.takeIf { it != key && byKey.containsKey(it) }
        if (parentKey != null) {
            childrenByParent.getOrPut(parentKey) { mutableListOf() }.add(session)
            childKeys.add(key)
            parentOf[key] = parentKey
        }
    }
    val rows = mutableListOf<SessionDisplayRow>()
    val emitted = mutableSetOf<String>()
    val sortDesc = compareByDescending<SessionInfo> { it.lastUsedAt ?: it.startedAt ?: "" }
    val topLevel = sessions.filter { "${it.client}:${it.sessionId}" !in childKeys }.sortedWith(sortDesc)
    for (session in topLevel) {
        val key = "${session.client}:${session.sessionId}"
        if (!emitted.add(key)) continue
        val children = childrenByParent[key].orEmpty().sortedWith(sortDesc)
        rows += SessionDisplayRow(session, isChild = false, childCount = children.size)
        for (child in children) {
            if (emitted.add("${child.client}:${child.sessionId}")) {
                rows += SessionDisplayRow(child, isChild = true, childCount = 0)
            }
        }
    }
    // Children whose parent was excluded by the current filter, or cycles,
    // still need a place in the list.
    for (session in sessions.sortedWith(sortDesc)) {
        val key = "${session.client}:${session.sessionId}"
        if (emitted.add(key)) {
            rows += SessionDisplayRow(session, isChild = parentOf.containsKey(key), childCount = 0)
        }
    }
    return rows
}

@Composable
fun SessionsTab(sessions: List<SessionInfo>) {
    var selectedSession by remember { mutableStateOf<SessionInfo?>(null) }
    var query by remember { mutableStateOf("") }
    var toolFilter by remember { mutableStateOf<String?>(null) }

    if (sessions.isEmpty()) {
        EmptyTabState(Icons.Default.History, stringResource(R.string.sessions_no_sessions))
        return
    }

    val tools = remember(sessions) {
        sessions.map { it.client }.distinct().sortedBy { toolLabel(it) }
    }
    val filtered = remember(sessions, query, toolFilter) {
        val needle = query.trim().lowercase(Locale.ROOT)
        sessions.filter { session ->
            if (toolFilter != null && session.client != toolFilter) return@filter false
            if (needle.isEmpty()) return@filter true
            val haystack = listOfNotNull(
                session.title,
                session.projectLabel,
                session.sessionId,
                session.client,
                session.latestModel,
                session.models?.keys?.joinToString(" ")
            ).joinToString(" ").lowercase(Locale.ROOT)
            haystack.contains(needle)
        }
    }
    val displayRows = remember(filtered) { buildSessionDisplayRows(filtered) }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            singleLine = true,
            placeholder = { Text(stringResource(R.string.sessions_search_hint)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = if (query.isNotEmpty()) {
                {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.apikeys_clear_search))
                    }
                }
            } else {
                null
            }
        )
        if (tools.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = toolFilter == null,
                    onClick = { toolFilter = null },
                    label = { Text(stringResource(R.string.sessions_filter_all_tools)) }
                )
                tools.forEach { tool ->
                    FilterChip(
                        selected = toolFilter == tool,
                        onClick = { toolFilter = if (toolFilter == tool) null else tool },
                        label = { Text(toolLabel(tool)) }
                    )
                }
            }
        }
        TabSummary(stringResource(R.string.sessions_summary_format, filtered.size))
        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                EmptyTabState(
                    Icons.Default.Search,
                    stringResource(R.string.sessions_no_results)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    displayRows,
                    key = { "${it.session.client}:${it.session.sessionId}" }
                ) { row ->
                    Column(
                        modifier = if (row.isChild) Modifier.padding(start = 16.dp) else Modifier
                    ) {
                        SessionCard(
                            session = row.session,
                            childCount = row.childCount,
                            onClick = { selectedSession = row.session }
                        )
                    }
                }
            }
        }
    }

    selectedSession?.let { session ->
        SessionDetailDialog(session = session, onDismiss = { selectedSession = null })
    }
}

@Composable
fun SessionCard(session: SessionInfo, childCount: Int = 0, onClick: () -> Unit = {}) {
    val state = sessionState(session)
    val shortId = session.sessionId.takeLast(8)
    val project = session.projectLabel?.takeIf { it.isNotBlank() }
    val explicitTitle = session.title?.takeIf { it.isNotBlank() }
    val title = explicitTitle ?: project
        ?: stringResource(R.string.sessions_untitled_format, shortId)
    val subtitle = buildList {
        if (explicitTitle != null && project != null) add(project)
        if (explicitTitle != null || project != null) add("#$shortId")
    }.joinToString(" · ")
    val cacheHit = cacheHitRate(session)
    val speed = outputTokensPerSecond(session)
    val context = contextUsage(session)
    val modelLabel = sessionModelLabel(session)
    val effort = sessionReasoningEffort(session)
    val promptCacheMinutes = promptCacheRemainingMinutes(session)

    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    ToolAvatar(session.client, toolLabel(session.client), toolColor(session.client), 18.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        toolLabel(session.client),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (state != null) {
                        Spacer(modifier = Modifier.width(6.dp))
                        SessionStateBadge(state)
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    formatCompactNumber(session.totalTokens),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                modelLabel?.let { MetricChip(it) }
                effort?.let {
                    MetricChip(stringResource(R.string.sessions_metric_effort_format, it))
                }
                MetricChip(stringResource(R.string.sessions_metric_msgs_format, session.messageCount))
                MetricChip(
                    formatCost(session.costUsd),
                    color = MaterialTheme.colorScheme.tertiary
                )
                cacheHit?.let {
                    MetricChip(stringResource(R.string.sessions_metric_cache_format, it * 100))
                }
                speed?.let {
                    MetricChip(stringResource(R.string.sessions_metric_tps_format, it))
                }
                context?.let {
                    MetricChip(stringResource(R.string.sessions_metric_context_format, it * 100))
                }
                promptCacheMinutes?.let {
                    MetricChip(stringResource(R.string.sessions_metric_cache_left_format, it))
                }
                session.lastUsedAt?.let { last ->
                    MetricChip(formatTime(last, LocalContext.current))
                }
            }
            val flags = buildList {
                if (session.sessionKind == "background-review") {
                    add(stringResource(R.string.sessions_background_review))
                }
                if (!session.parentSessionId.isNullOrBlank() || !session.t3ParentThreadId.isNullOrBlank()) {
                    add(stringResource(R.string.sessions_subagent))
                }
                if (childCount > 0) {
                    add(stringResource(R.string.sessions_subagents_count_format, childCount))
                }
            }
            if (flags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    flags.joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
        }
    }
}

@Composable
private fun MetricChip(
    text: String,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1
        )
    }
}

private enum class SessionState { RUNNING, WAITING, IDLE }

@Composable
private fun SessionStateBadge(state: SessionState) {
    val labelRes = when (state) {
        SessionState.RUNNING -> R.string.sessions_running
        SessionState.WAITING -> R.string.sessions_waiting_input
        SessionState.IDLE -> R.string.sessions_idle
    }
    val color = when (state) {
        SessionState.RUNNING -> Color(0xFF4CAF50)
        SessionState.WAITING -> Color(0xFFFFA726)
        SessionState.IDLE -> Color(0xFF9E9E9E)
    }
    Card(colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.12f))) {
        Text(
            stringResource(labelRes),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

private fun sessionState(session: SessionInfo): SessionState? {
    val recent = sessionIsRecent(session.lastUsedAt)
    // liveActivity is a 30-second observation; after that the transcript's own
    // turn boundary is the only evidence left.
    val liveState = sessionLiveState(session)
    return when {
        liveState == "running" -> SessionState.RUNNING
        liveState == "waiting" -> SessionState.WAITING
        liveState == "idle" -> SessionState.IDLE
        session.waitingForInput == true && recent -> SessionState.WAITING
        session.turnEnded == false && recent -> SessionState.RUNNING
        else -> null
    }
}

private fun sessionLiveState(session: SessionInfo): String? {
    val live = session.liveActivity ?: return null
    val observed = live.observedAt ?: return null
    return try {
        val ageSeconds = Duration.between(Instant.parse(observed), Instant.now()).seconds
        if (ageSeconds in 0..30) live.state else null
    } catch (_: Exception) {
        null
    }
}

private fun sessionIsRecent(iso: String?, minutes: Long = 10): Boolean {
    if (iso.isNullOrBlank()) return false
    return try {
        Duration.between(Instant.parse(iso), Instant.now()).toMinutes() in 0..minutes
    } catch (_: Exception) {
        false
    }
}

private fun sessionTitle(session: SessionInfo): String =
    session.title?.takeIf { it.isNotBlank() }
        ?: session.projectLabel?.takeIf { it.isNotBlank() }
        ?: session.sessionId.takeLast(40)

private fun sessionModelLabel(session: SessionInfo): String? {
    val models = session.models.orEmpty().filterValues { it > 0 }.keys
    val latest = session.latestModel?.trim().orEmpty()
    if (latest.isNotEmpty()) {
        val others = models.count { it != latest }
        return if (others > 0) "$latest +$others" else latest
    }
    return when (models.size) {
        0 -> null
        1 -> models.first()
        else -> null
    }
}

private fun sessionReasoningEffort(session: SessionInfo): String? {
    if (session.client != "codex" && session.client != "claude") return null
    val effort = session.reasoningEffort?.trim().orEmpty()
    if (effort.isEmpty() || effort.equals("unknown", ignoreCase = true)) return null
    return effort
}

private fun promptCacheRemainingMinutes(session: SessionInfo): Int? {
    if (session.client != "claude") return null
    val cache = session.promptCache ?: return null
    if (cache.ttlSeconds != 300L && cache.ttlSeconds != 1800L && cache.ttlSeconds != 3600L) return null
    val observed = cache.observedAt?.let {
        try { Instant.parse(it) } catch (_: Exception) { null }
    } ?: return null
    val now = Instant.now()
    if (observed.isAfter(now)) return null
    val expiresAt = observed.plusSeconds(cache.ttlSeconds)
    if (!expiresAt.isAfter(now)) return null
    return ((Duration.between(now, expiresAt).seconds + 59) / 60).toInt().coerceAtLeast(1)
}

private fun cacheHitRate(session: SessionInfo): Double? {
    val denominator = session.inputTokens + session.cacheReadTokens + session.cacheWriteTokens
    if (denominator <= 0 || session.cacheReadTokens <= 0) return null
    return session.cacheReadTokens.toDouble() / denominator
}

private fun outputTokensPerSecond(session: SessionInfo): Double? {
    if (session.timedDurationMs <= 0 || session.timedOutputTokens <= 0) return null
    return session.timedOutputTokens * 1000.0 / session.timedDurationMs
}

private fun contextUsage(session: SessionInfo): Double? {
    if (session.contextWindow <= 0 || session.contextTokens <= 0) return null
    return (session.contextTokens.toDouble() / session.contextWindow).coerceIn(0.0, 1.0)
}

@Composable
fun SessionDetailDialog(session: SessionInfo, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    sessionTitle(session),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    toolLabel(session.client) + " · " + session.sessionId,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Token breakdown
                SectionBlock(stringResource(R.string.session_token_breakdown)) {
                    TokenRow(stringResource(R.string.session_input), session.inputTokens)
                    TokenRow(stringResource(R.string.session_output), session.outputTokens)
                    TokenRow(stringResource(R.string.session_cache_read), session.cacheReadTokens)
                    TokenRow(stringResource(R.string.session_cache_write), session.cacheWriteTokens)
                    if (session.reasoningTokens > 0) {
                        TokenRow(stringResource(R.string.session_reasoning), session.reasoningTokens)
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    TokenRow(stringResource(R.string.session_total), session.totalTokens, bold = true)
                }

                // Quick stats
                SectionBlock(stringResource(R.string.session_stats)) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        StatItem(stringResource(R.string.stat_messages), session.messageCount.toString(), Modifier.weight(1f))
                        StatItem(stringResource(R.string.stat_cost), formatCost(session.costUsd), Modifier.weight(1f))
                    }
                }

                // Live activity, context headroom and throughput
                val state = sessionState(session)
                val cacheHit = cacheHitRate(session)
                val speed = outputTokensPerSecond(session)
                val context = contextUsage(session)
                val promptCacheRemaining = promptCacheRemainingMinutes(session)
                val latestModel = session.latestModel?.takeIf { it.isNotBlank() }
                val reasoningEffort = sessionReasoningEffort(session)
                if (state != null || session.projectLabel != null || session.contextWindow > 0 ||
                    cacheHit != null || speed != null || promptCacheRemaining != null ||
                    !session.parentSessionId.isNullOrBlank() || !session.t3ParentThreadId.isNullOrBlank() ||
                    latestModel != null || reasoningEffort != null || session.unpricedTokens > 0
                ) {
                    SectionBlock(stringResource(R.string.session_context_title)) {
                        state?.let {
                            val label = when (it) {
                                SessionState.RUNNING -> stringResource(R.string.sessions_running)
                                SessionState.WAITING -> stringResource(R.string.sessions_waiting_input)
                                SessionState.IDLE -> stringResource(R.string.sessions_idle)
                            }
                            SummaryRow(stringResource(R.string.session_activity), label)
                        }
                        session.projectLabel?.takeIf { it.isNotBlank() }?.let {
                            SummaryRow(stringResource(R.string.session_project), it)
                        }
                        if (session.contextWindow > 0) {
                            val ratio = context ?: 0.0
                            SummaryRow(
                                stringResource(R.string.session_context_usage),
                                stringResource(
                                    R.string.session_context_usage_format,
                                    formatNumber(session.contextTokens),
                                    formatNumber(session.contextWindow),
                                    ratio * 100
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { ratio.toFloat() },
                                modifier = Modifier.fillMaxWidth().height(6.dp),
                                strokeCap = StrokeCap.Butt,
                                gapSize = 0.dp,
                                drawStopIndicator = {}
                            )
                        }
                        cacheHit?.let {
                            SummaryRow(
                                stringResource(R.string.session_cache_hit),
                                stringResource(R.string.session_cache_hit_format, it * 100)
                            )
                        }
                        speed?.let {
                            SummaryRow(
                                stringResource(R.string.session_output_speed),
                                stringResource(R.string.session_output_speed_format, it)
                            )
                        }
                        promptCacheRemaining?.let { minutes ->
                            SummaryRow(
                                stringResource(R.string.session_prompt_cache),
                                stringResource(R.string.session_prompt_cache_remaining_format, minutes)
                            )
                        }
                        latestModel?.let {
                            SummaryRow(stringResource(R.string.session_latest_model), it)
                        }
                        reasoningEffort?.let {
                            SummaryRow(stringResource(R.string.session_reasoning_effort), it)
                        }
                        session.parentSessionId?.takeIf { it.isNotBlank() }?.let { parent ->
                            val parentClient = session.parentClient?.takeIf { it.isNotBlank() } ?: session.client
                            SummaryRow(
                                stringResource(R.string.session_parent),
                                "$parentClient · $parent"
                            )
                        }
                        session.t3ParentThreadId?.takeIf { it.isNotBlank() }?.let { parent ->
                            SummaryRow(stringResource(R.string.session_parent), parent)
                        }
                        if (session.unpricedTokens > 0) {
                            Text(
                                stringResource(R.string.session_unpriced_hint, formatNumber(session.unpricedTokens)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }

                // Models
                if (!session.models.isNullOrEmpty()) {
                    SectionBlock(stringResource(R.string.session_models_used)) {
                        val groupedSessionModels = ModelAliasRegistry.groupModels(session.models)
                        val groupedSessionCosts = ModelAliasRegistry.groupCosts(session.models, session.modelCosts)
                        groupedSessionModels.entries.sortedByDescending { it.value }.forEach { (model, tokens) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(model, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(formatNumber(tokens), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                    groupedSessionCosts[model]?.let { cost ->
                                        Text(formatCost(cost), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                                    }
                                }
                            }
                        }
                    }
                }

                // Per-model token components when the collector could attribute them
                val modelComponents = session.modelTokenComponents
                if (!modelComponents.isNullOrEmpty()) {
                    SectionBlock(stringResource(R.string.session_model_components_title)) {
                        modelComponents.entries
                            .sortedByDescending { it.value.totalTokens }
                            .forEach { (model, component) ->
                                Column(modifier = Modifier.padding(vertical = 3.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            model,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            formatNumber(component.totalTokens),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    Text(
                                        stringResource(
                                            R.string.session_model_components_format,
                                            formatCompactNumber(component.inputTokens),
                                            formatCompactNumber(component.outputTokens),
                                            formatCompactNumber(component.cacheReadTokens),
                                            formatCompactNumber(component.cacheWriteTokens)
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                    }
                }

                // Providers
                if (!session.providers.isNullOrEmpty()) {
                    SectionBlock(stringResource(R.string.session_providers)) {
                        session.providers.entries.forEach { (provider, tokens) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(provider.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodySmall)
                                Text("${formatNumber(tokens)} tokens", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }

                // Time range
                SectionBlock(stringResource(R.string.session_time)) {
                    if (!session.startedAt.isNullOrBlank()) {
                        Text(stringResource(R.string.session_started_format, session.startedAt.replace("T", " ").take(19)), style = MaterialTheme.typography.bodySmall)
                    } else {
                        Text(stringResource(R.string.session_started_format, stringResource(R.string.session_na)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (!session.lastUsedAt.isNullOrBlank()) {
                        Text(stringResource(R.string.session_last_used_format, session.lastUsedAt.replace("T", " ").take(19)), style = MaterialTheme.typography.bodySmall)
                    } else {
                        Text(stringResource(R.string.session_last_used_format, stringResource(R.string.session_na)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.session_close)) }
        }
    )
}

@Composable
private fun SectionBlock(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))
            content()
        }
    }
}

@Composable
private fun TokenRow(label: String, tokens: Long, bold: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall)
        Text(
            formatNumber(tokens),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
fun TrendsTab(history: HistoryResponse?) {
    val allDaily = history?.daily.orEmpty()
    val monthly = history?.monthly
    val summary = history?.summary
    var range by remember { mutableIntStateOf(1) }
    var heatByCost by remember { mutableStateOf(false) }

    val daily = remember(allDaily, range) {
        val days = when (range) {
            0 -> 6L
            1 -> 29L
            2 -> 89L
            3 -> 364L
            else -> null
        }
        if (days == null) allDaily
        else {
            val cutoff = java.time.LocalDate.now().minusDays(days).toString()
            allDaily.filter { it.date >= cutoff }
        }
    }

    if (allDaily.isEmpty() && monthly.isNullOrEmpty()) {
        EmptyTabState(
            Icons.AutoMirrored.Filled.TrendingUp,
            stringResource(R.string.trends_no_data),
            stringResource(R.string.trends_no_data_hint)
        )
        return
    }

    val rangeTokens = daily.sumOf { it.tokens }
    val rangeCost = daily.sumOf { it.cost }
    val rangeActiveDays = daily.count { it.tokens > 0 || it.cost > 0 }
    val rangeMessages = daily.sumOf { it.messages }
    val rangeActiveTimeMs = daily.sumOf { it.activeTimeMs }
    val rangeUnpriced = daily.sumOf { it.unpricedTokens }
    val byClient = aggregateHistoryBuckets(daily) { it.perClient }
    val byModel = aggregateHistoryBuckets(daily, resolveAliases = true) { it.perModel }

    Column(modifier = Modifier.fillMaxSize()) {
        TabSummary(
            stringResource(
                R.string.trends_summary_line_format,
                rangeActiveDays,
                formatCompactNumber(rangeTokens),
                formatCost(rangeCost)
            )
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                R.string.trends_range_7d,
                R.string.trends_range_30d,
                R.string.trends_range_90d,
                R.string.trends_range_1y,
                R.string.trends_range_all
            )
                .forEachIndexed { index, res ->
                    FilterChip(
                        selected = range == index,
                        onClick = { range = index },
                        label = { Text(stringResource(res)) }
                    )
                }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(stringResource(R.string.trends_summary), style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    StatItem(stringResource(R.string.trends_total_tokens), formatCompactNumber(rangeTokens), Modifier.weight(1f))
                    StatItem(stringResource(R.string.trends_total_cost), formatCost(rangeCost), Modifier.weight(1f))
                    StatItem(stringResource(R.string.trends_active_days), rangeActiveDays.toString(), Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    StatItem(stringResource(R.string.trends_messages), formatCompactNumber(rangeMessages.toLong()), Modifier.weight(1f))
                    StatItem(stringResource(R.string.trends_active_time), formatActiveTime(rangeActiveTimeMs), Modifier.weight(1f))
                    Spacer(modifier = Modifier.weight(1f))
                }
                if (rangeUnpriced > 0) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        stringResource(R.string.overview_unpriced_hint, formatNumber(rangeUnpriced)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        }

        if (summary != null) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.trends_lifetime_summary), style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        StatItem(stringResource(R.string.trends_total_tokens), formatCompactNumber(summary.totalTokens), Modifier.weight(1f))
                        StatItem(stringResource(R.string.trends_total_cost), formatCost(summary.totalCost), Modifier.weight(1f))
                        StatItem(
                            stringResource(R.string.trends_active_days),
                            if (summary.activeDaysComplete == false) {
                                stringResource(R.string.trends_active_days_partial_format, summary.activeDays)
                            } else {
                                summary.activeDays.toString()
                            },
                            Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        StatItem(stringResource(R.string.trends_current_streak), stringResource(R.string.trends_streak_format, summary.currentStreak), Modifier.weight(1f))
                        StatItem(stringResource(R.string.trends_longest_streak), stringResource(R.string.trends_streak_format, summary.longestStreak), Modifier.weight(1f))
                        StatItem(stringResource(R.string.trends_peak_day), formatCompactNumber(summary.peakDayTokens), Modifier.weight(1f))
                    }
                    if (summary.activeTimeMs > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            stringResource(R.string.trends_active_time_format, formatActiveTime(summary.activeTimeMs)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (summary.favoriteModel.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            stringResource(R.string.trends_favorite_model_format, summary.favoriteModel),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (allDaily.isNotEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.trends_activity), style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = !heatByCost,
                                onClick = { heatByCost = false },
                                label = { Text(stringResource(R.string.trends_metric_tokens)) }
                            )
                            FilterChip(
                                selected = heatByCost,
                                onClick = { heatByCost = true },
                                label = { Text(stringResource(R.string.trends_metric_cost)) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    ActivityGrid(
                        days = allDaily,
                        byCost = heatByCost,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (daily.isNotEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.trends_daily_tokens), style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(12.dp))
                    DailyBarChart(
                        days = daily,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                    )
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.trends_daily_cost), style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(12.dp))
                    DailyCostChart(
                        days = daily,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                    )
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.trends_daily_ledger), style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    daily.takeLast(14).reversed().forEach { day ->
                        val topTool = day.perClient.orEmpty().maxByOrNull { it.value.tokens }?.key
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                day.date,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            if (topTool != null) {
                                Text(
                                    toolLabel(topTool),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                            Text(
                                formatCompactNumber(day.tokens),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.width(72.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.End
                            )
                            Text(
                                formatCost(day.cost),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.width(64.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.End
                            )
                        }
                    }
                }
            }
        }

        if (byClient.isNotEmpty() && rangeTokens > 0) {
            BreakdownCard(
                title = stringResource(R.string.trends_by_tool),
                entries = byClient,
                totalTokens = rangeTokens,
                showAvatar = true
            )
        }

        if (byModel.isNotEmpty() && rangeTokens > 0) {
            BreakdownCard(
                title = stringResource(R.string.trends_by_model),
                entries = byModel,
                totalTokens = rangeTokens,
                showAvatar = false
            )
        }

        if (!monthly.isNullOrEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.trends_monthly), style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    monthly.takeLast(12).reversed().forEach { m ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(m.month, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            Text(
                                stringResource(R.string.trends_tokens_count_format, formatCompactNumber(m.tokens)),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.width(120.dp)
                            )
                            Text(
                                formatCost(m.cost),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.width(80.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.End
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun BreakdownCard(
    title: String,
    entries: Map<String, Long>,
    totalTokens: Long,
    showAvatar: Boolean
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(8.dp))
            entries.entries.sortedByDescending { it.value }.take(8).forEach { (key, tokens) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showAvatar) {
                        ToolAvatar(key, toolLabel(key), toolColor(key), 16.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        if (showAvatar) toolLabel(key) else key,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        stringResource(
                            R.string.trends_breakdown_format,
                            formatNumber(tokens),
                            tokens * 100.0 / totalTokens
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LinearProgressIndicator(
                    progress = { (tokens.toFloat() / totalTokens).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp),
                    strokeCap = StrokeCap.Butt,
                    gapSize = 0.dp,
                    drawStopIndicator = {}
                )
            }
        }
    }
}

private fun aggregateHistoryBuckets(
    days: List<HistoryDay>,
    resolveAliases: Boolean = false,
    selector: (HistoryDay) -> Map<String, HistoryBucket>?
): Map<String, Long> {
    val totals = mutableMapOf<String, Long>()
    days.forEach { day ->
        selector(day)?.forEach { (rawKey, bucket) ->
            val key = if (resolveAliases) ModelAliasRegistry.label(rawKey) else rawKey
            totals[key] = (totals[key] ?: 0L) + bucket.tokens
        }
    }
    return totals
}

@Composable
private fun formatActiveTime(milliseconds: Long): String {
    val totalMinutes = milliseconds / 60000
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (hours > 0) {
        stringResource(R.string.trends_hours_minutes_format, hours, minutes)
    } else {
        stringResource(R.string.trends_minutes_format, minutes)
    }
}

@Composable
fun ActivityGrid(
    days: List<HistoryDay>,
    modifier: Modifier = Modifier,
    byCost: Boolean = false
) {
    if (days.isEmpty()) return

    val dayLabels = listOf(
        stringResource(R.string.trends_day_mon),
        stringResource(R.string.trends_day_wed),
        stringResource(R.string.trends_day_fri)
    )
    val monthLocale = LocalContext.current.resources.configuration.locales[0]
    val intensityMap = remember(days, byCost) {
        val explicit = if (byCost) days.any { it.costIntensity > 0 || it.cost > 0.0 }
        else days.any { it.tokenIntensity > 0 || it.tokens > 0 }
        if (explicit) {
            days.associate { day ->
                day.date to (if (byCost) day.costIntensity else day.tokenIntensity).coerceIn(0, 4)
            }
        } else {
            // Older hubs do not send per-metric intensities; derive the same buckets.
            val maxValue = days.maxOfOrNull {
                if (byCost) it.cost else it.tokens.toDouble()
            } ?: 0.0
            days.associate { day ->
                val value = if (byCost) day.cost else day.tokens.toDouble()
                val ratio = if (maxValue > 0.0) value / maxValue else 0.0
                val bucket = when {
                    ratio >= 0.75 -> 4
                    ratio >= 0.5 -> 3
                    ratio >= 0.25 -> 2
                    ratio > 0.0 -> 1
                    else -> 0
                }
                day.date to bucket
            }
        }
    }
    val today = remember { java.time.LocalDate.now() }
    val isDark = androidx.compose.foundation.isSystemInDarkTheme()
    val emptyColor = if (isDark) Color(0x1AFFFFFF) else Color(0x33000000)
    val colors = if (isDark) listOf(
        emptyColor,
        Color(0xFF0E4429),
        Color(0xFF006D32),
        Color(0xFF26A641),
        Color(0xFF39D353),
    ) else listOf(
        emptyColor,
        Color(0xFF9BE9A8),
        Color(0xFF40C463),
        Color(0xFF30A14E),
        Color(0xFF216E39),
    )

    val totalWeeks = 53
    val endDate = today
    val startDate = endDate.minusWeeks((totalWeeks - 1).toLong()).with(java.time.DayOfWeek.SUNDAY)
    val cellGap = 3.dp
    val cellSize = 10.dp
    val topPad = 14.dp
    val gridWidth = cellSize * totalWeeks + cellGap * (totalWeeks - 1)
    val gridHeight = cellSize * 7 + cellGap * 6 + topPad + 6.dp
    val scrollState = rememberScrollState()

    LaunchedEffect(Unit) { scrollState.scrollTo(scrollState.maxValue) }

    Row(modifier = modifier) {
        // Fixed day labels on the left
        Canvas(modifier = Modifier.width(16.dp).height(gridHeight)) {
            val cellPx = cellSize.toPx()
            val stepPx = cellPx + cellGap.toPx()
            val topPx = topPad.toPx()
            val fontSize = (cellPx * 0.75f).coerceIn(8f, 14f)
            val labelColor = if (isDark) 0xFF999999.toInt() else 0xFF777777.toInt()

            val dayPaint = android.graphics.Paint().apply {
                textSize = fontSize; color = labelColor; isAntiAlias = true
                textAlign = android.graphics.Paint.Align.RIGHT
            }
            val labelRows = intArrayOf(1, 3, 5)
            val labelTexts = dayLabels.toTypedArray()
            for (i in labelRows.indices) {
                drawContext.canvas.nativeCanvas.drawText(labelTexts[i], size.width - 4.dp.toPx(), topPx + labelRows[i] * stepPx + cellPx * 0.7f, dayPaint)
            }
        }

        // Scrollable grid
        Row(modifier = Modifier.nestedScroll(rememberBlockPagerScroll()).horizontalScroll(scrollState).weight(1f)) {
            Canvas(modifier = Modifier.width(gridWidth).height(gridHeight)) {
                val cellPx = cellSize.toPx()
                val stepPx = cellPx + cellGap.toPx()
                val topPx = topPad.toPx()
                val fontSize = (cellPx * 0.75f).coerceIn(8f, 14f)
                val labelColor = if (isDark) 0xFF999999.toInt() else 0xFF777777.toInt()

                // Month labels on top
                val monthPaint = android.graphics.Paint().apply {
                    textSize = fontSize; color = labelColor; isAntiAlias = true
                    textAlign = android.graphics.Paint.Align.LEFT
                }
                var lastMonth = ""
                for (col in 0 until totalWeeks) {
                    val monDate = startDate.plusDays(col * 7L + 1)
                    if (monDate > today) continue
                    val month = monDate.month.getDisplayName(java.time.format.TextStyle.SHORT, monthLocale)
                    if (month != lastMonth) {
                        lastMonth = month
                        drawContext.canvas.nativeCanvas.drawText(month, col * stepPx, topPx - 4.dp.toPx(), monthPaint)
                    }
                }

                // Draw cells
                for (col in 0 until totalWeeks) {
                    for (row in 0 until 7) {
                        val date = startDate.plusDays(col * 7L + row.toLong())
                        if (date > today) continue
                        val intensity = (intensityMap[date.toString()] ?: 0).coerceIn(0, 4)
                        drawRoundRect(
                            color = colors[intensity],
                            topLeft = Offset(col * stepPx, topPx + row * stepPx),
                            size = Size(cellPx, cellPx),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DailyBarChart(
    days: List<HistoryDay>,
    modifier: Modifier = Modifier
) {
    val recentDays = remember(days) { days.takeLast(30) }
    if (recentDays.isEmpty()) return

    val maxTokens = recentDays.maxOf { it.tokens }.toFloat().coerceAtLeast(1f)
    val isDark = androidx.compose.foundation.isSystemInDarkTheme()

    val barWidthDp = 10.dp
    val barGapDp = 2.dp
    val chartHeightDp = 200.dp
    val yAxisWidthDp = 14.dp
    val contentPaddingTop = 16f
    val contentPaddingBottom = 28f

    val barCount = recentDays.size
    val chartWidthDp = barWidthDp * barCount + barGapDp * (barCount - 1)

    val scrollState = rememberScrollState()
    LaunchedEffect(recentDays) { scrollState.scrollTo(scrollState.maxValue) }

    val labelColorInt = if (isDark) 0xFFBBBBBB.toInt() else 0xFF666666.toInt()
    val gridLineColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)

    Row(modifier = modifier) {
        // Fixed Y-axis
        Canvas(modifier = Modifier.width(yAxisWidthDp).height(chartHeightDp)) {
            val canvasHeight = size.height
            val chartHeightPx = canvasHeight - contentPaddingTop - contentPaddingBottom
            val ySteps = 3
            for (i in 0..ySteps) {
                val y = contentPaddingTop + chartHeightPx * (1f - i.toFloat() / ySteps)
                val value = (maxTokens * i / ySteps).toLong()
                drawContext.canvas.nativeCanvas.drawText(
                    formatCompactNumber(value),
                    size.width - 1f, y + 2f,
                    android.graphics.Paint().apply {
                        textSize = 11f; color = labelColorInt
                        textAlign = android.graphics.Paint.Align.RIGHT; isAntiAlias = true
                    }
                )
            }
        }

        // Scrollable chart
        Box(modifier = Modifier.weight(1f).nestedScroll(rememberBlockPagerScroll()).horizontalScroll(scrollState)) {
            Canvas(modifier = Modifier.width(chartWidthDp).height(chartHeightDp)) {
                val canvasHeight = size.height
                val chartHeightPx = canvasHeight - contentPaddingTop - contentPaddingBottom
                val barW = barWidthDp.toPx()
                val barG = barGapDp.toPx()

                val ySteps = 3
                for (i in 0..ySteps) {
                    val y = contentPaddingTop + chartHeightPx * (1f - i.toFloat() / ySteps)
                    if (i > 0) {
                        drawLine(color = gridLineColor, start = Offset(0f, y), end = Offset(size.width, y), strokeWidth = 1f)
                    }
                }

                recentDays.forEachIndexed { index, day ->
                    val barHeight = (day.tokens / maxTokens) * chartHeightPx
                    val x = index * (barW + barG)
                    val y = contentPaddingTop + chartHeightPx - barHeight
                    val intensity = day.tokenIntensity.coerceIn(0, 4)
                    val color = when {
                        intensity >= 4 -> Color(0xFF1565C0)
                        intensity >= 3 -> Color(0xFF42A5F5)
                        intensity >= 2 -> Color(0xFF90CAF9)
                        intensity >= 1 -> Color(0xFFBBDEFB)
                        else -> Color(0xFFE3F2FD)
                    }
                    drawRect(color = color, topLeft = Offset(x, y), size = Size(barW, barHeight.coerceAtLeast(1f)))
                }

                val labelPaint = android.graphics.Paint().apply {
                    textSize = 18f; color = labelColorInt
                    textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true
                }
                recentDays.forEachIndexed { i, day ->
                    if (i % 7 == 0 || i == recentDays.size - 1) {
                        val x = i * (barW + barG) + barW / 2f
                        drawContext.canvas.nativeCanvas.drawText(day.date.takeLast(5), x, canvasHeight - 4f, labelPaint)
                    }
                }
            }
        }
    }
}

@Composable
fun DailyCostChart(
    days: List<HistoryDay>,
    modifier: Modifier = Modifier
) {
    val recentDays = remember(days) { days.takeLast(30) }
    if (recentDays.isEmpty()) return

    val maxCost = recentDays.maxOf { it.cost }.toFloat().coerceAtLeast(1f)
    val isDark = androidx.compose.foundation.isSystemInDarkTheme()

    val barWidthDp = 10.dp
    val barGapDp = 2.dp
    val chartHeightDp = 200.dp
    val yAxisWidthDp = 20.dp
    val contentPaddingTop = 16f
    val contentPaddingBottom = 28f

    val barCount = recentDays.size
    val chartWidthDp = barWidthDp * barCount + barGapDp * (barCount - 1)

    val scrollState = rememberScrollState()
    LaunchedEffect(recentDays) { scrollState.scrollTo(scrollState.maxValue) }

    val labelColorInt = if (isDark) 0xFFBBBBBB.toInt() else 0xFF666666.toInt()
    val gridLineColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)

    Row(modifier = modifier) {
        // Fixed Y-axis
        Canvas(modifier = Modifier.width(yAxisWidthDp).height(chartHeightDp)) {
            val canvasHeight = size.height
            val chartHeightPx = canvasHeight - contentPaddingTop - contentPaddingBottom
            val ySteps = 3
            for (i in 0..ySteps) {
                val y = contentPaddingTop + chartHeightPx * (1f - i.toFloat() / ySteps)
                val value = maxCost * i / ySteps
                drawContext.canvas.nativeCanvas.drawText(
                    formatCost(value.toDouble()),
                    size.width - 1f, y + 2f,
                    android.graphics.Paint().apply {
                        textSize = 11f; color = labelColorInt
                        textAlign = android.graphics.Paint.Align.RIGHT; isAntiAlias = true
                    }
                )
            }
        }

        // Scrollable chart
        Box(modifier = Modifier.weight(1f).nestedScroll(rememberBlockPagerScroll()).horizontalScroll(scrollState)) {
            Canvas(modifier = Modifier.width(chartWidthDp).height(chartHeightDp)) {
                val canvasHeight = size.height
                val chartHeightPx = canvasHeight - contentPaddingTop - contentPaddingBottom
                val barW = barWidthDp.toPx()
                val barG = barGapDp.toPx()

                val ySteps = 3
                for (i in 0..ySteps) {
                    val y = contentPaddingTop + chartHeightPx * (1f - i.toFloat() / ySteps)
                    if (i > 0) {
                        drawLine(color = gridLineColor, start = Offset(0f, y), end = Offset(size.width, y), strokeWidth = 1f)
                    }
                }

                recentDays.forEachIndexed { index, day ->
                    val barHeight = (day.cost.toFloat() / maxCost) * chartHeightPx
                    val x = index * (barW + barG)
                    val y = contentPaddingTop + chartHeightPx - barHeight
                    drawRect(color = Color(0xFF4CAF50), topLeft = Offset(x, y), size = Size(barW, barHeight.coerceAtLeast(1f)))
                }

                val labelPaint = android.graphics.Paint().apply {
                    textSize = 18f; color = labelColorInt
                    textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true
                }
                recentDays.forEachIndexed { i, day ->
                    if (i % 7 == 0 || i == recentDays.size - 1) {
                        val x = i * (barW + barG) + barW / 2f
                        drawContext.canvas.nativeCanvas.drawText(day.date.takeLast(5), x, canvasHeight - 4f, labelPaint)
                    }
                }
            }
        }
    }
}


private fun formatNumber(n: Long): String = NumberFormat.getNumberInstance(Locale.US).format(n)

internal fun formatCompactNumber(n: Long): String {
    return when {
        n >= 1_000_000_000 -> String.format(Locale.US, "%.1fB", n / 1_000_000_000.0)
        n >= 1_000_000 -> String.format(Locale.US, "%.1fM", n / 1_000_000.0)
        n >= 1_000 -> String.format(Locale.US, "%.1fK", n / 1_000.0)
        else -> n.toString()
    }
}

private fun formatCost(cost: Double): String {
    return if (cost < 0.01) """<$0.01""" else """$${String.format(Locale.US, "%.2f", cost)}"""
}

private fun tokenCacheHitRate(period: UsagePeriod?): Double? {
    if (period == null) return null
    if (period.capabilities?.tokenComponents == false) return null
    val cacheRead = period.cacheReadTokens
    val cacheWrite = period.cacheWriteTokens
    if (cacheRead <= 0 && cacheWrite <= 0) return null
    val cacheMiss = (period.totalTokens - cacheRead - cacheWrite - period.outputTokens - period.unclassifiedTokens)
        .coerceAtLeast(0L)
    val denominator = cacheRead + cacheWrite + cacheMiss
    if (denominator <= 0L) return null
    return (cacheRead.toDouble() / denominator).coerceIn(0.0, 1.0)
}

private fun periodOutputSpeed(period: UsagePeriod?): Double? {
    if (period == null) return null
    if (period.capabilities?.throughput == false) return null
    if (period.timedDurationMs <= 0L || period.timedOutputTokens <= 0L) return null
    return period.timedOutputTokens * 1000.0 / period.timedDurationMs
}

@Composable
private fun rememberBlockPagerScroll() = remember {
    object : NestedScrollConnection {
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            // Consume remaining horizontal delta so the outer pager doesn't switch tabs
            return if (source == NestedScrollSource.Drag && available.x != 0f) Offset(available.x, 0f) else Offset.Zero
        }
    }
}

private fun formatTime(isoTime: String, context: android.content.Context? = null): String {
    return try {
        val instant = Instant.parse(isoTime)
        val now = Instant.now()
        val duration = Duration.between(instant, now)
        if (duration.isNegative) {
            // A reset / expiry in the future reads as a countdown rather than
            // falling into the "just now" branch of the past-tense formatting.
            val ahead = duration.negated()
            val minutes = ahead.toMinutes()
            when {
                minutes < 1 -> context?.getString(R.string.time_in_soon) ?: "in <1m"
                minutes < 60 -> context?.getString(R.string.time_in_minutes, minutes) ?: "in ${minutes}m"
                ahead.toHours() < 24 -> {
                    val hours = ahead.toHours()
                    val rest = minutes % 60
                    context?.getString(R.string.time_in_hours_minutes, hours, rest) ?: "in ${hours}h ${rest}m"
                }
                else -> {
                    val days = ahead.toDays()
                    val hours = ahead.toHours() % 24
                    context?.getString(R.string.time_in_days_hours, days, hours) ?: "in ${days}d ${hours}h"
                }
            }
        } else {
            when {
                duration.toMinutes() < 1 -> context?.getString(R.string.time_just_now) ?: "just now"
                duration.toMinutes() < 60 -> context?.getString(R.string.time_minutes_ago, duration.toMinutes()) ?: "${duration.toMinutes()}m ago"
                duration.toHours() < 24 -> context?.getString(R.string.time_hours_ago, duration.toHours()) ?: "${duration.toHours()}h ago"
                duration.toDays() < 7 -> context?.getString(R.string.time_days_ago, duration.toDays()) ?: "${duration.toDays()}d ago"
                else -> isoTime.take(10)
            }
        }
    } catch (_: Exception) {
        isoTime.take(16).replace("T", " ")
    }
}
