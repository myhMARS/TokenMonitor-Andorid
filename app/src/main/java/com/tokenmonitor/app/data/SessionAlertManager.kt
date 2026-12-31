package com.tokenmonitor.app.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.tokenmonitor.app.MainActivity
import com.tokenmonitor.app.R
import com.tokenmonitor.app.data.model.StatsResponse
import kotlinx.serialization.json.Json

/**
 * Compares session states between refreshes and posts a notification when a
 * session starts waiting for input, or when a running session finishes.
 * The first observation only records a baseline so installing the app does
 * not replay old sessions as new alerts.
 */
object SessionAlertManager {

    private const val PREFS = "session_alert_state"
    private const val KEY_STATES = "states"
    private const val CHANNEL_ID = "session_status"
    private val json = Json { ignoreUnknownKeys = true }

    fun update(context: Context, stats: StatsResponse) {
        val statuses = SessionStatusClassifier.classify(stats)
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val previous = prefs.getString(KEY_STATES, null)?.let { raw ->
            try {
                json.decodeFromString<Map<String, String>>(raw)
            } catch (_: Exception) {
                null
            }
        }
        val next = statuses.associate { it.key to it.status.wire }
        if (previous == null) {
            prefs.edit().putString(KEY_STATES, json.encodeToString(next)).apply()
            return
        }
        if (previous == next) return
        ensureChannel(context)
        for (entry in statuses) {
            val before = previous[entry.key]
            val after = entry.status
            when {
                after == SessionLiveStatus.WAITING && before != SessionLiveStatus.WAITING.wire ->
                    notify(context, entry, R.string.notification_session_waiting_title, R.string.notification_session_waiting_text, highPriority = true)
                before == SessionLiveStatus.RUNNING.wire && after != SessionLiveStatus.RUNNING ->
                    notify(context, entry, R.string.notification_session_finished_title, R.string.notification_session_finished_text, highPriority = false)
            }
        }
        prefs.edit().putString(KEY_STATES, json.encodeToString(next)).apply()
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_session),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notification_channel_session_desc)
        }
        manager.createNotificationChannel(channel)
    }

    private fun notify(
        context: Context,
        entry: SessionStatusEntry,
        titleRes: Int,
        textRes: Int,
        highPriority: Boolean
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            entry.key.hashCode(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(titleRes))
            .setContentText(context.getString(textRes, entry.title, clientLabel(entry.client)))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(if (highPriority) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
        try {
            manager.notify((entry.key + titleRes).hashCode(), builder.build())
        } catch (_: SecurityException) {
            // Permission was revoked between the check and notify.
        }
    }

    private fun clientLabel(client: String): String =
        com.tokenmonitor.app.ui.screen.toolLabel(client)
}
