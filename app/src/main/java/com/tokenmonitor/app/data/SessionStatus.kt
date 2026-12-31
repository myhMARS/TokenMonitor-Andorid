package com.tokenmonitor.app.data

import com.tokenmonitor.app.data.model.SessionInfo
import com.tokenmonitor.app.data.model.StatsResponse
import java.time.Duration
import java.time.Instant

enum class SessionLiveStatus(val wire: String) {
    RUNNING("running"),
    WAITING("waiting"),
    IDLE("idle")
}

data class SessionStatusEntry(
    val key: String,
    val title: String,
    val client: String,
    val status: SessionLiveStatus
)

object SessionStatusClassifier {

    fun collectSessions(stats: StatsResponse): List<SessionInfo> {
        val sessions = LinkedHashMap<String, SessionInfo>()
        val periods = stats.periods
        periods?.today?.sessions?.values?.forEach { session ->
            sessions["${session.client}:${session.sessionId}"] = session
        }
        periods?.month?.sessions?.values?.forEach { session ->
            val key = "${session.client}:${session.sessionId}"
            if (!sessions.containsKey(key)) sessions[key] = session
        }
        return sessions.values.toList()
    }

    fun classify(stats: StatsResponse, now: Instant = Instant.now()): List<SessionStatusEntry> {
        return collectSessions(stats).map { session ->
            val key = "${session.client}:${session.sessionId}"
            val title = session.title?.takeIf { it.isNotBlank() }
                ?: session.projectLabel?.takeIf { it.isNotBlank() }
                ?: "Session ${session.sessionId.takeLast(8)}"
            SessionStatusEntry(key, title, session.client, stateOf(session, now))
        }
    }

    fun stateOf(session: SessionInfo, now: Instant = Instant.now()): SessionLiveStatus {
        val live = session.liveActivity
        val observedAt = live?.observedAt
        if (observedAt != null) {
            val ageSeconds = parseAgeSeconds(observedAt, now)
            if (ageSeconds != null && ageSeconds in 0..30) {
                when (live.state) {
                    "running" -> return SessionLiveStatus.RUNNING
                    "waiting" -> return SessionLiveStatus.WAITING
                    "idle" -> return SessionLiveStatus.IDLE
                }
            }
        }
        val recent = isRecent(session.lastUsedAt, now, minutes = 10)
        if (recent && session.waitingForInput == true) return SessionLiveStatus.WAITING
        if (recent && session.turnEnded == false) return SessionLiveStatus.RUNNING
        return SessionLiveStatus.IDLE
    }

    private fun parseAgeSeconds(iso: String, now: Instant): Long? = try {
        Duration.between(Instant.parse(iso), now).seconds
    } catch (_: Exception) {
        null
    }

    private fun isRecent(iso: String?, now: Instant, minutes: Long): Boolean {
        if (iso.isNullOrBlank()) return false
        return try {
            Duration.between(Instant.parse(iso), now).toMinutes() in 0..minutes
        } catch (_: Exception) {
            false
        }
    }
}
