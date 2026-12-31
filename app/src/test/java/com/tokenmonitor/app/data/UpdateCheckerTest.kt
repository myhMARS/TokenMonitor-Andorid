package com.tokenmonitor.app.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

    @Test
    fun comparesVersionSegmentsNumerically() {
        assertTrue(UpdateChecker.isNewer("0.5.0", "0.4.0"))
        assertTrue(UpdateChecker.isNewer("0.10.0", "0.9.9"))
        assertTrue(UpdateChecker.isNewer("1.0.0", "0.99.99"))
        assertFalse(UpdateChecker.isNewer("0.4.0", "0.4.0"))
        assertFalse(UpdateChecker.isNewer("0.3.9", "0.4.0"))
    }

    @Test
    fun stripsLeadingVAndPrereleaseSuffix() {
        assertTrue(UpdateChecker.isNewer("v0.5.0", "0.4.0"))
        assertTrue(UpdateChecker.isNewer("0.5.0-beta.1", "0.4.0"))
        assertFalse(UpdateChecker.isNewer("not-a-version", "0.4.0"))
    }
}
