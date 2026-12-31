package com.tokenmonitor.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tokenmonitor.app.BuildConfig
import com.tokenmonitor.app.R
import com.tokenmonitor.app.data.HubPreferences
import com.tokenmonitor.app.data.LiveRateSample
import com.tokenmonitor.app.data.LiveRateTracker
import com.tokenmonitor.app.data.SessionAlertManager
import com.tokenmonitor.app.data.SubscriptionConflictException
import com.tokenmonitor.app.data.TokenMonitorRepository
import com.tokenmonitor.app.data.UpdateCheckResult
import com.tokenmonitor.app.data.UpdateChecker
import com.tokenmonitor.app.data.WidgetSnapshotStore
import com.tokenmonitor.app.widget.TokenMonitorWidget
import com.tokenmonitor.app.data.model.DeviceRecord
import com.tokenmonitor.app.data.model.HubBuild
import com.tokenmonitor.app.data.model.LimitProvider
import com.tokenmonitor.app.data.model.PeriodWindows
import com.tokenmonitor.app.data.model.ProjectRollup
import com.tokenmonitor.app.data.model.SubscriptionRecord
import com.tokenmonitor.app.data.model.SubscriptionsWriteRequest
import com.tokenmonitor.app.data.model.SessionInfo
import com.tokenmonitor.app.data.model.SseStatsEvent
import com.tokenmonitor.app.data.model.StatsResponse
import com.tokenmonitor.app.data.model.SystemReading
import com.tokenmonitor.app.data.model.UsagePeriod
import com.tokenmonitor.app.data.model.HistoryResponse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class DashboardUiState(
    val isConfigured: Boolean = false,
    val hubUrl: String = "",
    val hubSecret: String = "",
    val isConnecting: Boolean = true,
    val connectionError: String? = null,
    val isConnected: Boolean = false,
    val today: UsagePeriod? = null,
    val month: UsagePeriod? = null,
    val allTime: UsagePeriod? = null,
    val limits: List<LimitProvider> = emptyList(),
    val devices: List<DeviceRecord> = emptyList(),
    val sessions: List<SessionInfo> = emptyList(),
    val history: HistoryResponse? = null,
    val selectedTab: Int = 0,
    val deviceCount: Int = 0,
    val hubVersion: Int = 0,
    val hubNow: String = "",
    val hubRole: String = "",
    val hubRuntime: String? = null,
    val hubDeployment: String? = null,
    val hubBuild: HubBuild? = null,
    val staleAfterMs: Long? = null,
    val periodWindows: PeriodWindows? = null,
    val projectsIncomplete: Boolean = false,
    val projectPages: Map<String, ProjectRollup> = emptyMap(),
    val allTimeProjectRevisions: Map<String, String> = emptyMap(),
    val systemReadings: List<SystemReading> = emptyList(),
    val liveRate: LiveRateSample? = null,
    val isCheckingUpdate: Boolean = false,
    val updateResult: UpdateCheckResult? = null,
    val subscriptions: List<SubscriptionRecord> = emptyList(),
    val subscriptionsUpdatedAt: String = "",
    val subscriptionsLoading: Boolean = false,
    val modelAliases: Map<String, String> = emptyMap(),
    val modelAliasGrouping: String = "off",
    val modelAliasesRevision: Int = -1,
    val isStreamConnected: Boolean = false,
    val isRefreshing: Boolean = false,
    val deletingDeviceId: String? = null,
    val snackbarMessage: String? = null
)

class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = HubPreferences(application)
    private val repository = TokenMonitorRepository()

    private var streamJob: Job? = null
    private var systemPollJob: Job? = null
    private val liveRateTracker = LiveRateTracker()

    companion object {
        const val SYSTEM_TAB_INDEX = 5
    }

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val savedUrl = preferences.hubUrl.first()
            val savedSecret = preferences.hubSecret.first()
            if (savedUrl.isNotBlank()) {
                _uiState.value = _uiState.value.copy(
                    hubUrl = savedUrl,
                    hubSecret = savedSecret,
                    isConfigured = true
                )
                repository.configure(savedUrl, savedSecret)
                connectAndLoad()
            } else {
                _uiState.value = _uiState.value.copy(isConnecting = false)
            }
        }
    }

    fun setConnectionError(message: String) {
        _uiState.value = _uiState.value.copy(connectionError = message)
    }

    fun updateHubUrl(url: String) {
        _uiState.value = _uiState.value.copy(hubUrl = url)
    }

    fun updateHubSecret(secret: String) {
        _uiState.value = _uiState.value.copy(hubSecret = secret)
    }

    fun connect() {
        val url = _uiState.value.hubUrl.trimEnd('/')
        val secret = _uiState.value.hubSecret

        if (url.isBlank()) {
            _uiState.value = _uiState.value.copy(connectionError = getApplication<Application>().getString(R.string.setup_error_url_required))
            return
        }

        _uiState.value = _uiState.value.copy(isConnecting = true, connectionError = null)
        liveRateTracker.reset()

        viewModelScope.launch {
            preferences.saveHubConfig(url, secret)
            repository.configure(url, secret)

            val healthResult = repository.health()
            healthResult.fold(
                onSuccess = { health ->
                    _uiState.value = _uiState.value.copy(
                        isConfigured = true,
                        isConnecting = false,
                        isConnected = true,
                        deviceCount = health.deviceCount,
                        hubVersion = health.version,
                        hubNow = health.now,
                        hubRole = health.role,
                        hubRuntime = health.runtime,
                        hubDeployment = health.deployment,
                        hubBuild = health.hubBuild,
                        isRefreshing = true
                    )
                    loadAllData()
                    _uiState.value = _uiState.value.copy(isRefreshing = false)
                    startSseStream()
                    if (_uiState.value.selectedTab == SYSTEM_TAB_INDEX) {
                        updateSystemPolling(SYSTEM_TAB_INDEX)
                    }
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isConnecting = false,
                        connectionError = getApplication<Application>().getString(R.string.setup_error_connection_failed, error.message ?: "")
                    )
                }
            )
        }
    }

    private suspend fun connectAndLoad() {
        _uiState.value = _uiState.value.copy(isConnecting = true, connectionError = null)
        liveRateTracker.reset()
        val healthResult = repository.health()
        healthResult.fold(
            onSuccess = { health ->
                _uiState.value = _uiState.value.copy(
                    isConnecting = false,
                    isConnected = true,
                    deviceCount = health.deviceCount,
                    hubVersion = health.version,
                    hubNow = health.now,
                    hubRole = health.role,
                    hubRuntime = health.runtime,
                    hubDeployment = health.deployment,
                    hubBuild = health.hubBuild,
                    isRefreshing = true
                )
                loadAllData()
                _uiState.value = _uiState.value.copy(isRefreshing = false)
                startSseStream()
                if (_uiState.value.selectedTab == SYSTEM_TAB_INDEX) {
                    updateSystemPolling(SYSTEM_TAB_INDEX)
                }
            },
            onFailure = { error ->
                _uiState.value = _uiState.value.copy(
                    isConnecting = false,
                    connectionError = getApplication<Application>().getString(R.string.setup_error_connection_failed, error.message ?: "")
                )
            }
        )
    }

    fun selectTab(index: Int) {
        if (_uiState.value.selectedTab == index) {
            // Still make sure the poll loop exists after a reconnect.
            if (index == SYSTEM_TAB_INDEX) updateSystemPolling(index)
            return
        }
        _uiState.value = _uiState.value.copy(selectedTab = index)
        updateSystemPolling(index)
    }

    private fun updateSystemPolling(index: Int) {
        if (index == SYSTEM_TAB_INDEX) {
            if (systemPollJob?.isActive == true) return
            systemPollJob = viewModelScope.launch {
                while (isActive && repository.isConfigured) {
                    loadSystem()
                    delay(4_000L)
                }
            }
        } else {
            systemPollJob?.cancel()
            systemPollJob = null
        }
    }

    fun refreshSystem() {
        viewModelScope.launch { loadSystem() }
    }

    fun checkForUpdates() {
        if (_uiState.value.isCheckingUpdate) return
        _uiState.value = _uiState.value.copy(isCheckingUpdate = true, updateResult = null)
        viewModelScope.launch(Dispatchers.IO) {
            val current = BuildConfig.VERSION_NAME
            val result = try {
                UpdateChecker.check(current)
            } catch (error: Exception) {
                UpdateCheckResult(
                    currentVersion = current,
                    error = error.message ?: error.javaClass.simpleName
                )
            }
            _uiState.value = _uiState.value.copy(
                isCheckingUpdate = false,
                updateResult = result
            )
        }
    }

    fun clearUpdateResult() {
        _uiState.value = _uiState.value.copy(updateResult = null)
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isRefreshing = true)
            loadAllData()
            _uiState.value = _uiState.value.copy(isRefreshing = false)
        }
    }

    fun disconnect() {
        streamJob?.cancel()
        streamJob = null
        systemPollJob?.cancel()
        systemPollJob = null
        liveRateTracker.reset()
        repository.close()
        _uiState.value = DashboardUiState(
            isConnecting = false,
            hubUrl = _uiState.value.hubUrl,
            hubSecret = _uiState.value.hubSecret
        )
    }

    fun deleteDevice(deviceId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(deletingDeviceId = deviceId)
            val result = repository.deleteDevice(deviceId)
            result.fold(
                onSuccess = {
                    loadDevices()
                    _uiState.value = _uiState.value.copy(
                        deletingDeviceId = null,
                        snackbarMessage = getApplication<Application>().getString(R.string.device_deleted)
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        deletingDeviceId = null,
                        snackbarMessage = getApplication<Application>().getString(R.string.device_delete_failed, error.message ?: "")
                    )
                }
            )
        }
    }

    fun clearSnackbar() {
        _uiState.value = _uiState.value.copy(snackbarMessage = null)
    }

    private suspend fun loadAllData() {
        loadStats()
        loadDevices()
        loadHistory()
        loadSubscriptions()
        loadModelAliases()
        loadSystem()
    }

    private suspend fun loadSystem() {
        repository.getSystem().onSuccess { response ->
            _uiState.value = _uiState.value.copy(
                systemReadings = response.devices ?: emptyList()
            )
        }
    }

    private suspend fun loadAllTimeProjects(revisions: Map<String, String>) {
        if (revisions.isEmpty()) {
            _uiState.value = _uiState.value.copy(projectPages = emptyMap())
            return
        }
        val merged = mutableMapOf<String, ProjectRollup>()
        revisions.keys.forEach { deviceId ->
            repository.getAllTimeProjects(deviceId).onSuccess { projects ->
                projects.forEach { (key, rollup) ->
                    val existing = merged[key]
                    merged[key] = if (existing == null) rollup else mergeProjectRollups(existing, rollup)
                }
            }
        }
        // Discard a result that a newer stats frame has already superseded.
        if (_uiState.value.allTimeProjectRevisions == revisions) {
            _uiState.value = _uiState.value.copy(projectPages = merged)
        }
    }

    private fun mergeProjectRollups(a: ProjectRollup, b: ProjectRollup): ProjectRollup {
        val clients = mutableMapOf<String, Long>()
        a.clients.orEmpty().forEach { (key, value) -> clients[key] = (clients[key] ?: 0L) + value }
        b.clients.orEmpty().forEach { (key, value) -> clients[key] = (clients[key] ?: 0L) + value }
        val models = mutableMapOf<String, Long>()
        a.models.orEmpty().forEach { (key, value) -> models[key] = (models[key] ?: 0L) + value }
        b.models.orEmpty().forEach { (key, value) -> models[key] = (models[key] ?: 0L) + value }
        return ProjectRollup(
            label = a.label.ifBlank { b.label },
            tokens = a.tokens + b.tokens,
            costUsd = a.costUsd + b.costUsd,
            clients = clients,
            models = models,
            unpricedTokens = a.unpricedTokens + b.unpricedTokens
        )
    }

    private suspend fun loadModelAliases() {
        repository.getModelAliases().onSuccess { response ->
            _uiState.value = _uiState.value.copy(
                modelAliases = response.value?.modelAliases.orEmpty(),
                modelAliasGrouping = response.value?.modelAliasGrouping ?: "off",
                modelAliasesRevision = response.revision
            )
        }
    }

    fun refreshSubscriptions() {
        viewModelScope.launch { loadSubscriptions() }
    }

    fun saveSubscription(record: SubscriptionRecord) {
        val current = _uiState.value.subscriptions
        val next = if (current.any { it.id == record.id }) {
            current.map { if (it.id == record.id) record else it }
        } else {
            current + record
        }
        persistSubscriptions(next, R.string.subscriptions_saved)
    }

    fun deleteSubscription(id: String) {
        persistSubscriptions(
            _uiState.value.subscriptions.filterNot { it.id == id },
            R.string.subscriptions_deleted
        )
    }

    private fun persistSubscriptions(next: List<SubscriptionRecord>, successMessage: Int) {
        viewModelScope.launch {
            val baseUpdatedAt = _uiState.value.subscriptionsUpdatedAt
            repository.putSubscriptions(SubscriptionsWriteRequest(next, baseUpdatedAt)).fold(
                onSuccess = { response ->
                    _uiState.value = _uiState.value.copy(
                        subscriptions = response.subscriptions ?: next,
                        subscriptionsUpdatedAt = response.updatedAt,
                        snackbarMessage = getApplication<Application>().getString(successMessage)
                    )
                },
                onFailure = { error ->
                    loadSubscriptions()
                    val message = if (error is SubscriptionConflictException) {
                        getApplication<Application>().getString(R.string.subscriptions_conflict)
                    } else {
                        getApplication<Application>().getString(
                            R.string.subscriptions_save_failed,
                            error.message ?: ""
                        )
                    }
                    _uiState.value = _uiState.value.copy(snackbarMessage = message)
                }
            )
        }
    }

    private suspend fun loadSubscriptions() {
        _uiState.value = _uiState.value.copy(subscriptionsLoading = true)
        repository.getSubscriptions().fold(
            onSuccess = { response ->
                _uiState.value = _uiState.value.copy(
                    subscriptions = response.subscriptions ?: emptyList(),
                    subscriptionsUpdatedAt = response.updatedAt,
                    subscriptionsLoading = false
                )
            },
            onFailure = {
                _uiState.value = _uiState.value.copy(subscriptionsLoading = false)
            }
        )
    }

    private suspend fun loadStats() {
        repository.getStats().onSuccess { stats ->
            extractStatsData(stats)
        }
    }

    private suspend fun loadDevices() {
        repository.getDevices().onSuccess { response ->
            _uiState.value = _uiState.value.copy(
                devices = response.devices ?: emptyList()
            )
        }
    }

    private suspend fun loadHistory() {
        repository.getHistory().onSuccess { history ->
            _uiState.value = _uiState.value.copy(history = history)
        }
    }

    private fun extractStatsData(stats: StatsResponse) {
        val periods = stats.periods
        val allSessions = mutableListOf<SessionInfo>()

        periods?.today?.sessions?.let { allSessions.addAll(it.values) }
        periods?.month?.sessions?.let { monthSessions ->
            val existingKeys = allSessions.map { "${it.client}:${it.sessionId}" }.toSet()
            monthSessions.values.forEach { session ->
                val key = "${session.client}:${session.sessionId}"
                if (key !in existingKeys) {
                    allSessions.add(session)
                }
            }
        }

        val remoteProjectRevisions = stats.allTimeProjectRevisions.orEmpty()
        val projectRevisionsChanged = remoteProjectRevisions != _uiState.value.allTimeProjectRevisions
        val liveSample = liveRateTracker.observe(periods?.today)

        _uiState.value = _uiState.value.copy(
            today = periods?.today,
            month = periods?.month,
            allTime = periods?.allTime,
            limits = stats.limits?.providers ?: emptyList(),
            sessions = allSessions.sortedByDescending { it.lastUsedAt ?: it.startedAt ?: "" },
            staleAfterMs = stats.staleAfterMs,
            periodWindows = stats.periodWindows,
            projectsIncomplete = stats.projectsIncomplete,
            allTimeProjectRevisions = remoteProjectRevisions,
            liveRate = liveSample
        )

        if (projectRevisionsChanged) {
            viewModelScope.launch { loadAllTimeProjects(remoteProjectRevisions) }
        }

        val appContext = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val snapshot = WidgetSnapshotStore.buildFromStats(stats)
                if (WidgetSnapshotStore.saveIfChanged(appContext, snapshot)) {
                    TokenMonitorWidget.refreshAll(appContext)
                }
                SessionAlertManager.update(appContext, stats)
            }
        }

        val remoteAliasRevision = stats.syncSettingsRevisions?.get("modelAliases")
        if (remoteAliasRevision != null && remoteAliasRevision != _uiState.value.modelAliasesRevision) {
            viewModelScope.launch { loadModelAliases() }
        }

        val remoteSubscriptions = stats.subscriptionsUpdatedAt
        val localSubscriptions = _uiState.value.subscriptionsUpdatedAt
        if (!remoteSubscriptions.isNullOrEmpty() &&
            localSubscriptions.isNotEmpty() &&
            remoteSubscriptions != localSubscriptions
        ) {
            viewModelScope.launch { loadSubscriptions() }
        }
    }

    private fun startSseStream() {
        streamJob?.cancel()
        streamJob = viewModelScope.launch {
            var backoffMs = 1_000L
            while (repository.isConfigured) {
                var receivedEvent = false
                repository.statsStream().collect { event ->
                    receivedEvent = true
                    backoffMs = 1_000L
                    handleSseEvent(event)
                    if (!_uiState.value.isStreamConnected) {
                        _uiState.value = _uiState.value.copy(isStreamConnected = true)
                    }
                }
                if (!repository.isConfigured) break
                _uiState.value = _uiState.value.copy(isStreamConnected = false)
                delay(if (receivedEvent) 1_000L else backoffMs)
                backoffMs = (backoffMs * 2).coerceAtMost(30_000L)
            }
        }
    }

    private fun handleSseEvent(event: SseStatsEvent) {
        val stats = event.stats ?: return
        if (event.type == "freshness") {
            applyFreshness(stats)
            return
        }
        extractStatsData(stats)
        if (!stats.devices.isNullOrEmpty()) {
            _uiState.value = _uiState.value.copy(devices = stats.devices)
        }
    }

    private fun applyFreshness(freshness: StatsResponse) {
        val updates = freshness.devices.orEmpty().associateBy { it.deviceId }
        if (updates.isNotEmpty()) {
            val merged = _uiState.value.devices.map { device ->
                val update = updates[device.deviceId] ?: return@map device
                val observedHealth = update.clientHealthObservedAt?.takeIf { it.isNotBlank() }
                val currentHealth = device.clientHealth
                device.copy(
                    updatedAt = update.updatedAt ?: device.updatedAt,
                    receivedAt = update.receivedAt ?: device.receivedAt,
                    ageMs = update.ageMs ?: device.ageMs,
                    stale = update.stale,
                    clientHealthObservedAt = observedHealth ?: device.clientHealthObservedAt,
                    clientHealth = if (observedHealth != null && currentHealth != null) {
                        currentHealth.copy(observedAt = observedHealth)
                    } else {
                        currentHealth
                    }
                )
            }
            _uiState.value = _uiState.value.copy(devices = merged)
        }
        freshness.staleAfterMs?.let { threshold ->
            _uiState.value = _uiState.value.copy(staleAfterMs = threshold)
        }
        // v3 freshness frames carry renewed activity leases rather than a full
        // snapshot, so apply the observation clocks to the sessions we hold.
        val clocksByPeriod = freshness.sessionActivityObservedAt
        if (!clocksByPeriod.isNullOrEmpty()) {
            val updated = _uiState.value.sessions.map { session ->
                val key = "${session.client}:${session.sessionId}"
                val observed = clocksByPeriod["today"]?.get(key)
                    ?: clocksByPeriod["month"]?.get(key)
                val live = session.liveActivity
                if (observed != null && live != null && observed != live.observedAt) {
                    session.copy(liveActivity = live.copy(observedAt = observed))
                } else {
                    session
                }
            }
            _uiState.value = _uiState.value.copy(sessions = updated)
        }
    }
}
