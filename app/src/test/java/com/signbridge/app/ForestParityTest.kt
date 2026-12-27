package com.signbridge.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

/**
 * Proof that the Kotlin port of the RandomForest gives exactly the same answers
 * as scikit-learn did on the laptop.
 *
 * test_features.f32  : 10,201 rows x 42 features (the landmark data.pickle, minus "nothing")
 * test_expected.txt  : what the exported model predicts for each row, plus its confidence,
 *                      generated from hand_forest.bin with the Python reader in the model kit
 */
class ForestParityTest {

    @Test
    fun kotlinForestMatchesSklearn() {
        val model = ForestModel(File("src/main/assets/hand_forest.bin").readBytes())
        assertEquals(42, model.featureCount)
        assertEquals(38, model.classCount)
        assertEquals(100, model.treeCount)

        val features = readLittleEndianFloats(File("src/test/resources/test_features.f32"))
        val expected = File("src/test/resources/test_expected.txt")
            .readLines()
            .filter { it.isNotBlank() }

        val rows = features.size / model.featureCount
        assertEquals("test rows", expected.size, rows)

        var mismatches = 0
        var maxConfidenceError = 0.0
        for (i in 0 until rows) {
            val x = features.copyOfRange(i * model.featureCount, (i + 1) * model.featureCount)
            val prediction = model.predict(x)
            val parts = expected[i].split("\t")
            if (prediction.label != parts[0]) mismatches++
            maxConfidenceError = maxOf(maxConfidenceError, abs(prediction.confidence - parts[1].toDouble()))
        }

        println("parity: rows=" + rows + " mismatches=" + mismatches + " maxConfidenceError=" + maxConfidenceError)
        assertEquals("prediction mismatches vs sklearn", 0, mismatches)
        assertTrue("confidence error too big: " + maxConfidenceError, maxConfidenceError < 1e-4)
    }

    private fun readLittleEndianFloats(file: File): FloatArray {
        val bytes = file.readBytes()
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        return FloatArray(bytes.size / 4) { buffer.float }
    }
}
