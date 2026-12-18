package com.musx.player.ui.component

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class GlasmioControlMotionTest {

    @Test
    fun rubberBandStaysWithinExtentAndIsAntisymmetric() {
        val extent = 100f
        assertEquals(0f, GlasmioControlMotion.rubberBand(0f, extent), 1e-6f)
        assertEquals(0f, GlasmioControlMotion.rubberBand(50f, 0f), 1e-6f)

        val positive = GlasmioControlMotion.rubberBand(250f, extent)
        val negative = GlasmioControlMotion.rubberBand(-250f, extent)
        assertTrue(positive > 0f && positive < extent)
        assertEquals(-positive, negative, 1e-5f)

        val huge = GlasmioControlMotion.rubberBand(10_000f, extent)
        assertTrue(huge < extent)
    }

    @Test
    fun projectedOffsetIgnoresSubThresholdVelocityAndProjectsAboveThreshold() {
        val density = 2f
        val offset = 120f
        // Below MinimumProjectionSpeed (250 dp/s * 2 = 500 px/s) -> velocity suppressed
        assertEquals(offset, GlasmioControlMotion.projectedOffset(offset, 490f, density), 1e-5f)
        // Above threshold -> projects forward in direction of velocity
        val projectedDown = GlasmioControlMotion.projectedOffset(offset, 1000f, density)
        assertTrue(projectedDown > offset)
        val projectedUp = GlasmioControlMotion.projectedOffset(offset, -1000f, density)
        assertTrue(projectedUp < offset)
        assertEquals(projectedDown - offset, -(projectedUp - offset), 1e-4f)
    }

    @Test
    fun alertTimingIsBoundedAndMonotonic() {
        val easing = GlasmioControlMotion.AlertTiming
        assertEquals(0f, easing.transform(0f), 1e-6f)
        assertEquals(1f, easing.transform(1f), 1e-6f)
        var prev = 0f
        for (i in 1..19) {
            val v = easing.transform(i / 20f)
            assertTrue("Expected monotonic increase at step $i: $prev -> $v", v > prev)
            assertTrue(v in 0f..1f)
            prev = v
        }
    }

    @Test
    fun buttonFlexSpecProducesPositiveStiffnessAndDamping() {
        val pressSmall = GlasmioControlMotion.buttonFlexSpec(pressed = true, longDimensionDp = 44f)
        val releaseLarge = GlasmioControlMotion.buttonFlexSpec(pressed = false, longDimensionDp = 240f)
        assertTrue(pressSmall.stiffness > 0f && pressSmall.dampingRatio > 0f)
        assertTrue(releaseLarge.stiffness > 0f && releaseLarge.dampingRatio > 0f)
        assertTrue(abs(pressSmall.dampingRatio - 0.625f) < 1e-5f)
    }
}
