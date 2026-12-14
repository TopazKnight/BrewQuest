package com.brewquest.app.location

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DistanceCalculatorTest {

    @Test
    fun haversineSamePointIsZero() {
        val distance = DistanceCalculator.haversineMeters(-6.2314, 106.8097, -6.2314, 106.8097)
        assertEquals(0.0, distance, 0.01)
    }

    @Test
    fun haversineShortJakartaWalkIsAccurate() {
        // ~157m north along longitude 106.8097
        val distance = DistanceCalculator.haversineMeters(-6.2314, 106.8097, -6.2300, 106.8097)
        assertTrue("Expected ~155m, got $distance", distance in 140.0..170.0)
    }

    @Test
    fun formatDistanceHandlesMetersAndKilometers() {
        assertEquals("180 m", DistanceCalculator.formatDistance(180.0))
        assertEquals("2.5 km", DistanceCalculator.formatDistance(2500.0))
    }
}
