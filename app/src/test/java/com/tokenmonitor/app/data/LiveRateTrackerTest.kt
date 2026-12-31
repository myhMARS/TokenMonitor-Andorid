package com.tokenmonitor.app.data

import com.tokenmonitor.app.data.model.ModelThroughput
import com.tokenmonitor.app.data.model.PeriodCapabilities
import com.tokenmonitor.app.data.model.UsagePeriod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveRateTrackerTest {

    private fun period(tokens: Long, output: Long, duration: Long): UsagePeriod = UsagePeriod(
        totalTokens = tokens,
        timedTokens = tokens,
        timedOutputTokens = output,
        timedDurationMs = duration,
        modelThroughput = mapOf("claude" to ModelThroughput(tokens, output, duration)),
        capabilities = PeriodCapabilities(tokenComponents = true, throughput = true)
    )

    @Test
    fun computesRateFromConsecutiveUpwardCounters() {
        val tracker = LiveRateTracker(activeMs = 1_000)
        assertNull(tracker.observe(period(100, 50, 1_000), nowMs = 1_000))

        val sample = tracker.observe(period(300, 150, 3_000), nowMs = 2_000)
        requireNotNull(sample)
        // Delta: 100 output tokens over 2s of timed duration.
        assertEquals(50.0, sample.speedTokPerSec, 1e-6)
        assertEquals(6_000.0, sample.burnTokPerMin, 1e-6)
        assertEquals(1, sample.models.size)
        assertEquals(50.0, sample.models[0].speedTokPerSec, 1e-6)
        assertTrue(sample.isActive(2_500))
        assertFalse(sample.isActive(3_000))

        // A snapshot without new timed duration keeps the previous sample.
        assertSame(sample, tracker.observe(period(300, 150, 3_000), nowMs = 2_500))
    }

    @Test
    fun resetsOnCounterRegressionOrMissingThroughput() {
        val tracker = LiveRateTracker()
        tracker.observe(period(100, 50, 1_000), nowMs = 1_000)
        tracker.observe(period(300, 150, 3_000), nowMs = 2_000)

        // Clock/period reset (midnight) starts a new baseline without a reading.
        assertNull(tracker.observe(period(10, 5, 100), nowMs = 3_000))

        tracker.observe(period(100, 50, 1_000), nowMs = 4_000)
        tracker.observe(period(200, 100, 2_000), nowMs = 5_000)
        // Periods from an old producer lack throughput capability.
        val noCapability = UsagePeriod(
            totalTokens = 900,
            capabilities = PeriodCapabilities(throughput = false)
        )
        tracker.observe(noCapability, nowMs = 6_000)
        // The next capable period starts a fresh baseline instead of diffing
        // against the pre-capability counters.
        tracker.observe(period(500, 250, 5_000), nowMs = 8_000)
        val afterReset = tracker.observe(period(700, 350, 6_000), nowMs = 9_000)
        requireNotNull(afterReset)
        assertEquals(100.0, afterReset.speedTokPerSec, 1e-6)
        tracker.reset()
        assertNull(tracker.current())
    }
}
