package com.tokenmonitor.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.tokenmonitor.app.MainActivity
import com.tokenmonitor.app.R
import com.tokenmonitor.app.data.WidgetQuota
import com.tokenmonitor.app.data.WidgetSession
import com.tokenmonitor.app.data.WidgetSnapshot
import com.tokenmonitor.app.data.WidgetSnapshotStore
import com.tokenmonitor.app.ui.screen.providerLabel
import com.tokenmonitor.app.ui.screen.toolLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// ---- Widget providers -------------------------------------------------------

abstract class SnapshotGlanceWidget : GlanceAppWidget() {
    protected abstract val backgroundRes: Int

    @Composable
    protected abstract fun Content(context: Context, snapshot: WidgetSnapshot?)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = withContext(Dispatchers.IO) { WidgetSnapshotStore.load(context) }
        provideContent { Content(context, snapshot) }
    }
}

/** Standard 3x2 card: today's totals, nearest quota and live sessions. */
class TokenMonitorWidget : SnapshotGlanceWidget() {
    override val backgroundRes: Int = R.drawable.widget_bg_standard

    @Composable
    override fun Content(context: Context, snapshot: WidgetSnapshot?) {
        StandardWidgetContent(context, snapshot)
    }

    companion object {
        suspend fun refreshAll(context: Context) {
            val widgets = listOf(
                TokenMonitorWidget(),
                TokenMonitorCompactWidget(),
                TokenMonitorQuotaWidget(),
                TokenMonitorSessionsWidget()
            )
            for (widget in widgets) {
                runCatching { widget.updateAll(context) }
            }
        }
    }
}

/** Compact 2x2 card: just today's tokens, cost and nearest quota. */
class TokenMonitorCompactWidget : SnapshotGlanceWidget() {
    override val backgroundRes: Int = R.drawable.widget_bg_compact

    @Composable
    override fun Content(context: Context, snapshot: WidgetSnapshot?) {
        CompactWidgetContent(context, snapshot)
    }
}

/** Quota list card: the three tightest quota windows with reset times. */
class TokenMonitorQuotaWidget : SnapshotGlanceWidget() {
    override val backgroundRes: Int = R.drawable.widget_bg_quota

    @Composable
    override fun Content(context: Context, snapshot: WidgetSnapshot?) {
        QuotaWidgetContent(context, snapshot)
    }
}

/** Sessions card: today's totals and the live sessions waiting/running. */
class TokenMonitorSessionsWidget : SnapshotGlanceWidget() {
    override val backgroundRes: Int = R.drawable.widget_bg_sessions

    @Composable
    override fun Content(context: Context, snapshot: WidgetSnapshot?) {
        SessionsWidgetContent(context, snapshot)
    }
}

class TokenMonitorWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TokenMonitorWidget()
}

class TokenMonitorCompactWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TokenMonitorCompactWidget()
}

class TokenMonitorQuotaWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TokenMonitorQuotaWidget()
}

class TokenMonitorSessionsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TokenMonitorSessionsWidget()
}

// ---- Palette ---------------------------------------------------------------

private object Palette {
    val white = Color(0xFFF8FAFC)
    val light = Color(0xFFE2E8F0)
    val muted = Color(0xFF94A3B8)
    val softMuted = Color(0xFFCBD5E1)
    val track = Color(0x33FFFFFF)
    val blue = Color(0xFF60A5FA)
    val cyan = Color(0xFF67E8F9)
    val indigo = Color(0xFFA5B4FC)
    val violet = Color(0xFFC4B5FD)
    val green = Color(0xFF34D399)
    val amber = Color(0xFFFBBF24)
    val red = Color(0xFFF87171)
}

private fun Color.provider(): ColorProvider = ColorProvider(this)

private fun quotaColor(remainingPercent: Double): Color = when {
    remainingPercent <= 20.0 -> Palette.red
    remainingPercent <= 50.0 -> Palette.amber
    else -> Palette.green
}

private fun sessionColor(status: String): Color =
    if (status == "waiting") Palette.amber else Palette.green

private fun sessionLabel(context: Context, status: String): String =
    if (status == "waiting") context.getString(R.string.widget_session_waiting)
    else context.getString(R.string.widget_session_running)

// ---- Shared building blocks ------------------------------------------------

private fun containerModifier(backgroundRes: Int, paddingDp: Int = 14): GlanceModifier =
    GlanceModifier
        .fillMaxSize()
        .clickable(actionStartActivity<MainActivity>())
        .appWidgetBackground()
        .background(ImageProvider(backgroundRes))
        .cornerRadius(22.dp)
        .padding(paddingDp.dp)

@Composable
private fun Dot(color: Color) {
    Box(
        modifier = GlanceModifier
            .size(8.dp)
            .background(color.provider())
            .cornerRadius(4.dp)
    ) { }
}

@Composable
private fun WidgetHeader(
    context: Context,
    title: String = context.getString(R.string.app_name),
    accent: Color = Palette.blue,
    badge: String? = null,
    badgeColor: Color = Palette.green
) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Dot(accent)
        Text(
            text = title,
            style = TextStyle(
                color = Palette.softMuted.provider(),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            ),
            modifier = GlanceModifier.padding(start = 6.dp).defaultWeight()
        )
        if (!badge.isNullOrBlank()) {
            Text(
                text = badge,
                style = TextStyle(
                    color = badgeColor.provider(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

@Composable
private fun WidgetProgress(fraction: Float, color: Color) {
    LinearProgressIndicator(
        progress = fraction.coerceIn(0f, 1f),
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(6.dp),
        color = color.provider(),
        backgroundColor = Palette.track.provider()
    )
}

@Composable
private fun DisconnectedContent(context: Context) {
    Text(
        text = context.getString(R.string.widget_open_to_connect),
        style = TextStyle(color = Palette.softMuted.provider(), fontSize = 13.sp),
        modifier = GlanceModifier.padding(top = 12.dp)
    )
}

// ---- Standard widget -------------------------------------------------------

@Composable
private fun StandardWidgetContent(context: Context, snapshot: WidgetSnapshot?) {
    Column(modifier = containerModifier(R.drawable.widget_bg_standard)) {
        val badge = when {
            snapshot == null -> null
            snapshot.waitingSessions > 0 -> context.getString(R.string.widget_waiting_count, snapshot.waitingSessions)
            snapshot.runningSessions > 0 -> context.getString(R.string.widget_running_count, snapshot.runningSessions)
            else -> null
        }
        val badgeColor = if (snapshot != null && snapshot.waitingSessions > 0) Palette.amber else Palette.green
        WidgetHeader(context, accent = Palette.blue, badge = badge, badgeColor = badgeColor)
        if (snapshot == null) {
            DisconnectedContent(context)
            return@Column
        }
        Row(
            modifier = GlanceModifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = formatCompact(snapshot.todayTokens),
                    style = TextStyle(
                        color = Palette.white.provider(),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = context.getString(R.string.widget_tokens_today),
                    style = TextStyle(color = Palette.muted.provider(), fontSize = 10.sp)
                )
            }
            Column {
                Text(
                    text = formatCost(snapshot.todayCost),
                    style = TextStyle(
                        color = Palette.cyan.provider(),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = context.getString(R.string.widget_cost_today),
                    style = TextStyle(color = Palette.muted.provider(), fontSize = 10.sp)
                )
            }
        }

        val nearest = snapshot.quotas.firstOrNull()
        if (nearest != null) {
            Row(
                modifier = GlanceModifier.fillMaxWidth().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = truncatedQuotaName(nearest, 22),
                    style = TextStyle(
                        color = Palette.light.provider(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    modifier = GlanceModifier.defaultWeight()
                )
                Text(
                    text = context.getString(R.string.widget_percent_left, nearest.remainingPercent),
                    style = TextStyle(
                        color = quotaColor(nearest.remainingPercent).provider(),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
            WidgetProgress(
                fraction = (nearest.remainingPercent / 100.0).toFloat(),
                color = quotaColor(nearest.remainingPercent)
            )
            val reset = formatResetIn(nearest.resetsAt)
            if (reset != null) {
                Text(
                    text = context.getString(R.string.widget_reset_in_format, reset),
                    style = TextStyle(color = Palette.muted.provider(), fontSize = 10.sp),
                    modifier = GlanceModifier.padding(top = 3.dp)
                )
            }
        } else {
            Text(
                text = context.getString(R.string.widget_no_quota),
                style = TextStyle(color = Palette.muted.provider(), fontSize = 11.sp),
                modifier = GlanceModifier.padding(top = 10.dp)
            )
        }

        Row(
            modifier = GlanceModifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val updated = formatUpdated(snapshot.updatedAt)
            Text(
                text = if (updated.isNotEmpty()) {
                    context.getString(R.string.widget_updated_format, updated)
                } else "",
                style = TextStyle(color = Palette.muted.provider(), fontSize = 10.sp),
                modifier = GlanceModifier.defaultWeight()
            )
            snapshot.avgSpeedTokPerSec?.let { speed ->
                Text(
                    text = context.getString(
                        R.string.widget_avg_speed_format,
                        context.getString(R.string.widget_speed_format, speed)
                    ),
                    style = TextStyle(color = Palette.indigo.provider(), fontSize = 10.sp, fontWeight = FontWeight.Medium)
                )
            }
        }
    }
}

// ---- Compact widget --------------------------------------------------------

@Composable
private fun CompactWidgetContent(context: Context, snapshot: WidgetSnapshot?) {
    Column(modifier = containerModifier(R.drawable.widget_bg_compact, paddingDp = 13)) {
        WidgetHeader(context, title = context.getString(R.string.widget_compact_title), accent = Palette.cyan)
        if (snapshot == null) {
            DisconnectedContent(context)
            return@Column
        }
        Text(
            text = formatCompact(snapshot.todayTokens),
            style = TextStyle(
                color = Palette.white.provider(),
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold
            ),
            modifier = GlanceModifier.padding(top = 6.dp)
        )
        Text(
            text = context.getString(R.string.widget_tokens_today),
            style = TextStyle(color = Palette.softMuted.provider(), fontSize = 10.sp)
        )
        Text(
            text = context.getString(R.string.widget_today_label, formatCost(snapshot.todayCost)),
            style = TextStyle(
                color = Palette.cyan.provider(),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            ),
            modifier = GlanceModifier.padding(top = 3.dp)
        )
        val nearest = snapshot.quotas.firstOrNull()
        if (nearest != null) {
            Text(
                text = context.getString(
                    R.string.widget_quota_format,
                    truncatedQuotaName(nearest, 18),
                    nearest.remainingPercent
                ),
                style = TextStyle(
                    color = quotaColor(nearest.remainingPercent).provider(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                ),
                modifier = GlanceModifier.padding(top = 5.dp)
            )
        } else if (snapshot.waitingSessions > 0 || snapshot.runningSessions > 0) {
            val badge = if (snapshot.waitingSessions > 0) {
                context.getString(R.string.widget_waiting_count, snapshot.waitingSessions)
            } else {
                context.getString(R.string.widget_running_count, snapshot.runningSessions)
            }
            Text(
                text = badge,
                style = TextStyle(
                    color = if (snapshot.waitingSessions > 0) Palette.amber.provider() else Palette.green.provider(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                ),
                modifier = GlanceModifier.padding(top = 5.dp)
            )
        }
    }
}

// ---- Quota widget ----------------------------------------------------------

@Composable
private fun QuotaWidgetContent(context: Context, snapshot: WidgetSnapshot?) {
    Column(modifier = containerModifier(R.drawable.widget_bg_quota)) {
        WidgetHeader(
            context,
            title = context.getString(R.string.widget_quota_title),
            accent = Palette.green
        )
        if (snapshot == null) {
            DisconnectedContent(context)
            return@Column
        }
        val quotas = snapshot.quotas
        if (quotas.isEmpty()) {
            Text(
                text = context.getString(R.string.widget_no_quota),
                style = TextStyle(color = Palette.softMuted.provider(), fontSize = 12.sp),
                modifier = GlanceModifier.padding(top = 12.dp)
            )
            return@Column
        }
        quotas.take(3).forEachIndexed { index, quota ->
            Column(modifier = GlanceModifier.padding(top = if (index == 0) 10.dp else 8.dp)) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = truncatedQuotaName(quota, 24),
                        style = TextStyle(
                            color = Palette.light.provider(),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Text(
                        text = context.getString(R.string.widget_percent_left, quota.remainingPercent),
                        style = TextStyle(
                            color = quotaColor(quota.remainingPercent).provider(),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                WidgetProgress(
                    fraction = (quota.remainingPercent / 100.0).toFloat(),
                    color = quotaColor(quota.remainingPercent)
                )
                val reset = formatResetIn(quota.resetsAt)
                if (reset != null) {
                    Text(
                        text = context.getString(R.string.widget_reset_in_format, reset),
                        style = TextStyle(color = Palette.softMuted.provider(), fontSize = 9.sp),
                        modifier = GlanceModifier.padding(top = 1.dp)
                    )
                }
            }
        }
    }
}

// ---- Sessions widget -------------------------------------------------------

@Composable
private fun SessionsWidgetContent(context: Context, snapshot: WidgetSnapshot?) {
    Column(modifier = containerModifier(R.drawable.widget_bg_sessions)) {
        val badge = snapshot?.takeIf { it.waitingSessions > 0 || it.runningSessions > 0 }?.let {
            if (it.waitingSessions > 0) context.getString(R.string.widget_waiting_count, it.waitingSessions)
            else context.getString(R.string.widget_running_count, it.runningSessions)
        }
        WidgetHeader(
            context,
            title = context.getString(R.string.widget_sessions_title),
            accent = Palette.violet,
            badge = badge,
            badgeColor = if (snapshot != null && snapshot.waitingSessions > 0) Palette.amber else Palette.green
        )
        if (snapshot == null) {
            DisconnectedContent(context)
            return@Column
        }
        Text(
            text = context.getString(
                R.string.widget_sessions_summary_format,
                formatCompact(snapshot.todayTokens),
                formatCost(snapshot.todayCost)
            ),
            style = TextStyle(
                color = Palette.softMuted.provider(),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            ),
            modifier = GlanceModifier.padding(top = 6.dp, bottom = 4.dp)
        )
        if (snapshot.sessions.isEmpty()) {
            Text(
                text = context.getString(R.string.widget_no_sessions),
                style = TextStyle(color = Palette.muted.provider(), fontSize = 11.sp),
                modifier = GlanceModifier.padding(top = 6.dp)
            )
        } else {
            snapshot.sessions.take(4).forEach { session ->
                SessionRow(context, session)
            }
        }
    }
}

@Composable
private fun SessionRow(context: Context, session: WidgetSession) {
    val color = sessionColor(session.status)
    Row(
        modifier = GlanceModifier.fillMaxWidth().padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Dot(color)
        Text(
            text = truncate(session.title.ifBlank { session.key }, 26),
            style = TextStyle(
                color = Palette.light.provider(),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            ),
            modifier = GlanceModifier.padding(start = 6.dp).defaultWeight()
        )
        Text(
            text = sessionLabel(context, session.status),
            style = TextStyle(
                color = color.provider(),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            )
        )
    }
    Text(
        text = truncate(toolLabel(session.client), 16),
        style = TextStyle(color = Palette.muted.provider(), fontSize = 9.sp),
        modifier = GlanceModifier.padding(start = 14.dp, top = 1.dp)
    )
}

// ---- Formatting helpers ----------------------------------------------------

private fun truncatedQuotaName(quota: WidgetQuota, maxChars: Int): String {
    val provider = providerLabel(quota.provider)
    val label = quota.label?.takeIf { it.isNotBlank() }
    val name = if (label != null) "$provider · $label" else provider
    return truncate(name, maxChars)
}

private fun truncate(text: String, maxChars: Int): String =
    if (text.length <= maxChars) text else text.take((maxChars - 1).coerceAtLeast(1)) + "…"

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

private fun formatResetIn(iso: String?): String? {
    if (iso.isNullOrBlank()) return null
    return try {
        val duration = Duration.between(Instant.now(), Instant.parse(iso))
        if (duration.isNegative || duration.isZero) return null
        val minutes = duration.toMinutes()
        when {
            minutes < 1 -> null
            minutes < 60 -> "${minutes}m"
            duration.toHours() < 24 -> "${duration.toHours()}h ${minutes % 60}m"
            else -> "${duration.toDays()}d ${duration.toHours() % 24}h"
        }
    } catch (_: Exception) {
        null
    }
}
