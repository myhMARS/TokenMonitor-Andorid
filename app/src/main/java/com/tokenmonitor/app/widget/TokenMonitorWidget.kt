package com.tokenmonitor.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.tokenmonitor.app.MainActivity
import com.tokenmonitor.app.R
import com.tokenmonitor.app.data.WidgetSnapshot
import com.tokenmonitor.app.data.WidgetSnapshotStore
import com.tokenmonitor.app.ui.screen.providerLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class TokenMonitorWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = withContext(Dispatchers.IO) { WidgetSnapshotStore.load(context) }
        provideContent {
            WidgetContent(context, snapshot)
        }
    }

    companion object {
        suspend fun refreshAll(context: Context) {
            runCatching { TokenMonitorWidget().updateAll(context) }
        }
    }
}

class TokenMonitorWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TokenMonitorWidget()
}

@Composable
private fun WidgetContent(context: Context, snapshot: WidgetSnapshot?) {
    val white = ColorProvider(Color(0xFFF8FAFC))
    val muted = ColorProvider(Color(0xFF94A3B8))
    val accent = ColorProvider(Color(0xFF60A5FA))
    val warning = ColorProvider(Color(0xFFFBBF24))
    val live = ColorProvider(Color(0xFF34D399))

    Column(
        modifier = GlanceModifier
            .clickable(actionStartActivity<MainActivity>())
            .background(ColorProvider(Color(0xFF111827)))
            .padding(14.dp),
        verticalAlignment = Alignment.Top
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = context.getString(R.string.app_name),
                style = TextStyle(color = muted, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                modifier = GlanceModifier.padding(end = 6.dp)
            )
            val sessionLabel = sessionLabel(context, snapshot)
            if (sessionLabel != null) {
                Text(
                    text = sessionLabel,
                    style = TextStyle(color = live, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                )
            }
        }
        if (snapshot == null) {
            Text(
                text = context.getString(R.string.widget_open_to_connect),
                style = TextStyle(color = muted, fontSize = 13.sp),
                modifier = GlanceModifier.padding(top = 10.dp)
            )
            return@Column
        }
        Text(
            text = formatCompact(snapshot.todayTokens),
            style = TextStyle(color = white, fontSize = 26.sp, fontWeight = FontWeight.Bold),
            modifier = GlanceModifier.padding(top = 6.dp)
        )
        Text(
            text = context.getString(R.string.widget_tokens_today),
            style = TextStyle(color = muted, fontSize = 10.sp),
            modifier = GlanceModifier.padding(top = 1.dp)
        )
        Text(
            text = context.getString(R.string.widget_today_label, formatCost(snapshot.todayCost)),
            style = TextStyle(color = accent, fontSize = 13.sp, fontWeight = FontWeight.Medium),
            modifier = GlanceModifier.padding(top = 2.dp)
        )
        val quotaText = if (snapshot.quotaProvider != null && snapshot.quotaRemainingPercent != null) {
            val provider = providerLabel(snapshot.quotaProvider)
            val window = snapshot.quotaLabel?.takeIf { it.isNotBlank() }
            val name = if (window != null) "$provider · $window" else provider
            context.getString(R.string.widget_quota_format, name, snapshot.quotaRemainingPercent)
        } else {
            context.getString(R.string.widget_no_quota)
        }
        Text(
            text = quotaText,
            style = TextStyle(color = warning, fontSize = 12.sp, fontWeight = FontWeight.Medium),
            modifier = GlanceModifier.padding(top = 8.dp)
        )
        val updated = formatUpdated(snapshot.updatedAt)
        if (updated.isNotEmpty()) {
            Text(
                text = context.getString(R.string.widget_updated_format, updated),
                style = TextStyle(color = muted, fontSize = 10.sp),
                modifier = GlanceModifier.padding(top = 6.dp)
            )
        }
    }
}

private fun sessionLabel(context: Context, snapshot: WidgetSnapshot?): String? {
    if (snapshot == null) return null
    val parts = buildList {
        if (snapshot.waitingSessions > 0) {
            add(context.getString(R.string.widget_waiting_count, snapshot.waitingSessions))
        }
        if (snapshot.runningSessions > 0) {
            add(context.getString(R.string.widget_running_count, snapshot.runningSessions))
        }
    }
    return parts.joinToString(" · ").ifBlank { null }
}

private fun formatCompact(value: Long): String = when {
    value >= 1_000_000_000 -> String.format(Locale.US, "%.1fB", value / 1_000_000_000.0)
    value >= 1_000_000 -> String.format(Locale.US, "%.1fM", value / 1_000_000.0)
    value >= 1_000 -> String.format(Locale.US, "%.1fK", value / 1_000.0)
    else -> NumberFormat.getIntegerInstance(Locale.US).format(value)
}

private fun formatCost(value: Double): String =
    if (value < 0.01 && value > 0.0) "<$0.01"
    else String.format(Locale.US, "$%.2f", value)

private fun formatUpdated(iso: String?): String {
    if (iso.isNullOrBlank()) return ""
    return try {
        DateTimeFormatter.ofPattern("HH:mm")
            .withZone(ZoneId.systemDefault())
            .format(Instant.parse(iso))
    } catch (_: Exception) {
        ""
    }
}
