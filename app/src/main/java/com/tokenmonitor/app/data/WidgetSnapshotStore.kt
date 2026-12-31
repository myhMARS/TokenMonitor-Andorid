package com.tokenmonitor.app.data

import android.content.Context
import com.tokenmonitor.app.data.model.StatsResponse
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class WidgetQuota(
    val provider: String = "",
    val label: String? = null,
    val remainingPercent: Double = 100.0,
    val resetsAt: String? = null
)

@Serializable
data class WidgetSession(
    val key: String = "",
    val title: String = "",
    val client: String = "",
    val status: String = "running"
)

@Serializable
data class WidgetSnapshot(
    val todayTokens: Long = 0,
    val todayCost: Double = 0.0,
    val quotaProvider: String? = null,
    val quotaLabel: String? = null,
    val quotaRemainingPercent: Double? = null,
    val quotaResetsAt: String? = null,
    val runningSessions: Int = 0,
    val waitingSessions: Int = 0,
    val updatedAt: String? = null,
    val connected: Boolean = true,
    val quotas: List<WidgetQuota> = emptyList(),
    val sessions: List<WidgetSession> = emptyList(),
    val topTool: String? = null,
    val topToolTokens: Long = 0,
    val topModel: String? = null,
    val topModelTokens: Long = 0,
    val avgSpeedTokPerSec: Double? = null
)

object WidgetSnapshotStore {

    private const val PREFS = "token_monitor_widget"
    private const val KEY_SNAPSHOT = "snapshot"
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun load(context: Context): WidgetSnapshot? {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_SNAPSHOT, null) ?: return null
        return try {
            json.decodeFromString(WidgetSnapshot.serializer(), raw)
        } catch (_: Exception) {
            null
        }
    }

    /** Saves the snapshot when it differs; returns true when the widget needs redrawing. */
    fun saveIfChanged(context: Context, snapshot: WidgetSnapshot): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val encoded = json.encodeToString(WidgetSnapshot.serializer(), snapshot)
        if (prefs.getString(KEY_SNAPSHOT, null) == encoded) return false
        prefs.edit().putString(KEY_SNAPSHOT, encoded).apply()
        return true
    }

    fun buildFromStats(stats: StatsResponse, now: java.time.Instant = java.time.Instant.now()): WidgetSnapshot {
        val today = stats.periods?.today
        val statuses = SessionStatusClassifier.classify(stats, now)
        val quotas = rankedQuotas(stats)
        val closest = quotas.firstOrNull()
        val latestDeviceUpdatedAt = stats.devices
            ?.mapNotNull { it.updatedAt?.takeIf { value -> value.isNotBlank() } }
            ?.maxOrNull()
            ?: now.toString()
        val topToolEntry = today?.clients.orEmpty().maxByOrNull { it.value }
        val topModelEntry = today?.models.orEmpty().maxByOrNull { it.value }
        val speed = if (today != null && today.capabilities?.throughput != false &&
            today.timedDurationMs > 0 && today.timedOutputTokens > 0
        ) {
            today.timedOutputTokens * 1000.0 / today.timedDurationMs
        } else null
        val activeSessions = statuses
            .filter { it.status != SessionLiveStatus.IDLE }
            .sortedBy { if (it.status == SessionLiveStatus.WAITING) 0 else 1 }
            .take(4)
            .map { WidgetSession(it.key, it.title, it.client, it.status.wire) }
        return WidgetSnapshot(
            todayTokens = today?.totalTokens ?: 0L,
            todayCost = today?.costUsd ?: 0.0,
            quotaProvider = closest?.provider,
            quotaLabel = closest?.label,
            quotaRemainingPercent = closest?.remainingPercent,
            quotaResetsAt = closest?.resetsAt,
            runningSessions = statuses.count { it.status == SessionLiveStatus.RUNNING },
            waitingSessions = statuses.count { it.status == SessionLiveStatus.WAITING },
            updatedAt = latestDeviceUpdatedAt,
            connected = true,
            quotas = quotas.take(3),
            sessions = activeSessions,
            topTool = topToolEntry?.key,
            topToolTokens = topToolEntry?.value ?: 0L,
            topModel = topModelEntry?.key,
            topModelTokens = topModelEntry?.value ?: 0L,
            avgSpeedTokPerSec = speed
        )
    }

    private fun rankedQuotas(stats: StatsResponse): List<WidgetQuota> {
        val quotas = mutableListOf<WidgetQuota>()
        for (provider in stats.limits?.providers.orEmpty()) {
            for (window in provider.windows.orEmpty()) {
                val remaining = when {
                    window.remainingPercent != null -> window.remainingPercent
                    window.usedPercent != null -> 100.0 - window.usedPercent
                    window.used != null && window.limit != null && window.limit > 0 ->
                        (1.0 - window.used / window.limit) * 100.0
                    else -> null
                } ?: continue
                quotas += WidgetQuota(
                    provider = provider.provider,
                    label = window.label?.takeIf { it.isNotBlank() },
                    remainingPercent = remaining.coerceIn(0.0, 100.0),
                    resetsAt = window.resetsAt
                )
            }
        }
        return quotas.sortedBy { it.remainingPercent }
    }
}
