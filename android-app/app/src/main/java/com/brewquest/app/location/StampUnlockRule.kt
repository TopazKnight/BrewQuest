package com.brewquest.app.location

object StampUnlockRule {
    const val CHECK_IN_RADIUS_METERS = 200.0

    data class Evaluation(
        val canUnlock: Boolean,
        val usedDemoOverride: Boolean,
        val distanceMeters: Double?
    )

    /**
     * Play Store guard: demo override can NEVER activate when [isDebugBuild] is false.
     */
    fun evaluate(
        distanceMeters: Double?,
        isDebugBuild: Boolean,
        demoModeEnabled: Boolean
    ): Evaluation {
        val effectiveDemo = isDebugBuild && demoModeEnabled
        if (effectiveDemo) {
            return Evaluation(
                canUnlock = true,
                usedDemoOverride = true,
                distanceMeters = distanceMeters
            )
        }
        val withinRadius = distanceMeters != null && distanceMeters <= CHECK_IN_RADIUS_METERS
        return Evaluation(
            canUnlock = withinRadius,
            usedDemoOverride = false,
            distanceMeters = distanceMeters
        )
    }
}
