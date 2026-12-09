package com.signbridge.app

import org.junit.Assert.assertEquals
import org.junit.Test

class LetterAccumulatorTest {

    @Test
    fun letterIsAddedOnlyAfterEnoughFrames() {
        val acc = LetterAccumulator(confirmFrames = 5)
        repeat(4) { acc.onPrediction("A") }
        assertEquals("", acc.sentence)
        acc.onPrediction("A")
        assertEquals("A", acc.sentence)
    }

    @Test
    fun sameLetterIsNotRepeatedWhileTheHandStaysUp() {
        val acc = LetterAccumulator(confirmFrames = 3)
        repeat(10) { acc.onPrediction("B") }
        assertEquals("B", acc.sentence)
        // hand leaves the frame, comes back with the same letter: it is added again
        acc.onPrediction(null)
        repeat(3) { acc.onPrediction("B") }
        assertEquals("BB", acc.sentence)
    }

    @Test
    fun spaceAndDeleteAndClearWork() {
        val acc = LetterAccumulator(confirmFrames = 2)
        repeat(2) { acc.onPrediction("H") }
        repeat(2) { acc.onPrediction("I") }
        acc.onPrediction(null)
        repeat(2) { acc.onPrediction("space") }
        repeat(2) { acc.onPrediction("Y") }
        assertEquals("HI Y", acc.sentence)

        acc.delete()
        assertEquals("HI ", acc.sentence)
        acc.space()
        assertEquals("HI  ", acc.sentence)
        acc.clear()
        assertEquals("", acc.sentence)
    }

    @Test
    fun progressGrowsWithFrames() {
        val acc = LetterAccumulator(confirmFrames = 10)
        acc.onPrediction("C")
        assertEquals(0.1f, acc.progress, 1e-6f)
        repeat(4) { acc.onPrediction("C") }
        assertEquals(0.5f, acc.progress, 1e-6f)
        acc.onPrediction(null)
        assertEquals(0f, acc.progress, 1e-6f)
    }
}
