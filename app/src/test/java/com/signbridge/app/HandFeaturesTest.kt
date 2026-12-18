package com.signbridge.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class HandFeaturesTest {

    @Test
    fun outputIsMinMaxScaledInsideTheHand() {
        val random = Random(7)
        repeat(200) {
            val points = (0 until 21).map {
                random.nextFloat() * 0.8f + 0.1f to random.nextFloat() * 0.8f + 0.1f
            }
            val out = HandFeatures.normalize(points)
            assertEquals(42, out.size)

            var minX = Float.MAX_VALUE
            var maxX = -Float.MAX_VALUE
            var minY = Float.MAX_VALUE
            var maxY = -Float.MAX_VALUE
            for (i in 0 until 21) {
                minX = minOf(minX, out[i * 2])
                maxX = maxOf(maxX, out[i * 2])
                minY = minOf(minY, out[i * 2 + 1])
                maxY = maxOf(maxY, out[i * 2 + 1])
            }
            assertTrue("x must start at 0", minX < 1e-5f)
            assertTrue("x must end at 1", maxX > 1f - 1e-5f)
            assertTrue("y must start at 0", minY < 1e-5f)
            assertTrue("y must end at 1", maxY > 1f - 1e-5f)
        }
    }

    @Test
    fun flatHandDoesNotDivideByZero() {
        // every landmark on one horizontal line: the y range is zero
        val points = (0 until 21).map { (0.2f + it * 0.01f) to 0.5f }
        val out = HandFeatures.normalize(points)
        for (i in 0 until 21) {
            assertEquals(0f, out[i * 2 + 1], 1e-6f)
        }
    }

    @Test
    fun matchesThePythonFormula() {
        // Same numbers computed by hand with the create_dataset.py rule.
        val points = listOf(
            0.0f to 0.0f, 0.5f to 0.0f, 1.0f to 0.0f, 0.0f to 0.5f, 0.5f to 0.5f,
            1.0f to 0.5f, 0.0f to 1.0f, 0.5f to 1.0f, 1.0f to 1.0f, 0.25f to 0.25f,
            0.75f to 0.25f, 0.25f to 0.75f, 0.75f to 0.75f, 0.1f to 0.9f, 0.9f to 0.1f,
            0.3f to 0.6f, 0.6f to 0.3f, 0.4f to 0.4f, 0.2f to 0.8f, 0.8f to 0.2f,
            0.5f to 0.5f
        )
        val out = HandFeatures.normalize(points)
        // first landmark is the corner (0,0) -> (0,0)
        assertEquals(0f, out[0], 1e-6f)
        assertEquals(0f, out[1], 1e-6f)
        // third landmark is (1,0) -> (1,0)
        assertEquals(1f, out[4], 1e-6f)
        assertEquals(0f, out[5], 1e-6f)
        // last landmark (0.5,0.5) -> (0.5,0.5)
        assertEquals(0.5f, out[40], 1e-6f)
        assertEquals(0.5f, out[41], 1e-6f)
    }
}
