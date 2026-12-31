package com.tokenmonitor.app.data

import com.tokenmonitor.app.data.model.UsagePeriod

data class LiveModelRate(
    val model: String,
    val speedTokPerSec: Double,
    val burnTokPerMin: Double
)

data class LiveRateSample(
    val speedTokPerSec: Double,
    val burnTokPerMin: Double,
    val sampledAtMs: Long,
    val expiresAtMs: Long,
    val models: List<LiveModelRate>
) {
    fun isActive(nowMs: Long): Boolean = nowMs < expiresAtMs
}

/**
 * Mirrors the desktop live-rate tracker: each stats snapshot is a cumulative
 * period counter, so the delta between two consecutive snapshots gives the
 * instantaneous rate over the timed portion. A sample stays "live" for
 * [activeMs] after its observation; snapshots without new timed duration
 * (limits-only or timestamp-only updates) keep the previous reading.
 */
class LiveRateTracker(private val activeMs: Long = 8_000L) {

    private data class Counters(val tokens: Long, val output: Long, val duration: Long)

    private var baseline: Counters? = null
    private var modelBaseline: Map<String, Counters>? = null
    private var sample: LiveRateSample? = null

    fun reset() {
        baseline = null
        modelBaseline = null
        sample = null
    }

    fun current(): LiveRateSample? = sample

    fun observe(period: UsagePeriod?, nowMs: Long = System.currentTimeMillis()): LiveRateSample? {
        if (period == null || period.capabilities?.throughput == false) {
            baseline = null
            modelBaseline = null
            return sample
        }
        val current = Counters(period.timedTokens, period.timedOutputTokens, period.timedDurationMs)
        val models = period.modelThroughput?.mapValues { (_, value) ->
            Counters(value.timedTokens, value.timedOutputTokens, value.timedDurationMs)
        }
        val previous = baseline
        val previousModels = modelBaseline
        baseline = current
        modelBaseline = models
        if (previous == null) return sample

        val deltaTokens = current.tokens - previous.tokens
        val deltaOutput = current.output - previous.output
        val deltaDuration = current.duration - previous.duration
        if (deltaTokens < 0 || deltaOutput < 0 || deltaDuration < 0) {
            // Midnight or reconfiguration reset the counters; start a new baseline.
            sample = null
            return null
        }
        if (deltaDuration <= 0L) return sample

        val speed = deltaOutput * 1000.0 / deltaDuration
        val burn = deltaTokens * 60_000.0 / deltaDuration
        val modelRates = mutableListOf<LiveModelRate>()
        if (models != null && previousModels != null) {
            var consistent = true
            var attributedTokens = 0L
            var attributedOutput = 0L
            var attributedDuration = 0L
            for ((model, counters) in models) {
                val old = previousModels[model] ?: Counters(0, 0, 0)
                val changeTokens = counters.tokens - old.tokens
                val changeOutput = counters.output - old.output
                val changeDuration = counters.duration - old.duration
                if (changeTokens < 0 || changeOutput < 0 || changeDuration < 0
                    || changeTokens > deltaTokens || changeOutput > deltaOutput || changeDuration > deltaDuration
                ) {
                    consistent = false
                    break
                }
                attributedTokens += changeTokens
                attributedOutput += changeOutput
                attributedDuration += changeDuration
                if (changeDuration > 0) {
                    modelRates += LiveModelRate(
                        model = model,
                        speedTokPerSec = changeOutput * 1000.0 / changeDuration,
                        burnTokPerMin = changeTokens * 60_000.0 / changeDuration
                    )
                }
            }
            if (!consistent || attributedTokens > deltaTokens || attributedOutput > deltaOutput
                || attributedDuration > deltaDuration
            ) {
                modelRates.clear()
            }
        }
        sample = LiveRateSample(
            speedTokPerSec = speed,
            burnTokPerMin = burn,
            sampledAtMs = nowMs,
            expiresAtMs = nowMs + activeMs,
            models = modelRates.sortedByDescending { it.speedTokPerSec }
        )
        return sample
    }
}
