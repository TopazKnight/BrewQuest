package com.brewquest.app.location

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StampUnlockRuleTest {

    @Test
    fun releaseBuildAllowsUnlockWithin200Meters() {
        val eval = StampUnlockRule.evaluate(
            distanceMeters = 199.5,
            isDebugBuild = false,
            demoModeEnabled = false
        )
        assertTrue(eval.canUnlock)
        assertFalse(eval.usedDemoOverride)
    }

    @Test
    fun releaseBuildRejectsUnlockBeyond200MetersEvenIfDemoFlagTrue() {
        val eval = StampUnlockRule.evaluate(
            distanceMeters = 450.0,
            isDebugBuild = false,
            demoModeEnabled = true
        )
        assertFalse(eval.canUnlock)
        assertFalse(eval.usedDemoOverride)
    }

    @Test
    fun releaseBuildRejectsNullLocationEvenIfDemoFlagTrue() {
        val eval = StampUnlockRule.evaluate(
            distanceMeters = null,
            isDebugBuild = false,
            demoModeEnabled = true
        )
        assertFalse(eval.canUnlock)
        assertFalse(eval.usedDemoOverride)
    }

    @Test
    fun debugBuildAllowsDemoOverrideWhenEnabled() {
        val eval = StampUnlockRule.evaluate(
            distanceMeters = null,
            isDebugBuild = true,
            demoModeEnabled = true
        )
        assertTrue(eval.canUnlock)
        assertTrue(eval.usedDemoOverride)
    }
}
