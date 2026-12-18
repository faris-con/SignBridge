package com.signbridge.app

import android.content.Context
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * The trained RandomForest from scikit-learn, running on the phone.
 *
 * How it works (this is the "model code" in its simplest form):
 *  - A RandomForest is just many decision trees. Each tree asks yes/no questions
 *    about one of the 42 input numbers, e.g. "is feature 7 <= 0.42?".
 *  - Every tree ends in a leaf that holds a probability for each of the 28 classes.
 *  - We add the 100 trees' probabilities, divide by 100, and take the biggest one.
 *
 * The trees were exported from the .p file (sklearn) into assets/hand_forest.bin
 * so the phone does not need Python, sklearn, or the internet.
 */
class ForestModel(bytes: ByteArray) {

    /** One prediction: the letter, how sure the model is, and all 28 probabilities. */
    data class Prediction(val label: String, val confidence: Float, val probabilities: FloatArray)

    private val classNames: Array<String>
    private val nClasses: Int
    private val nFeatures: Int
    private val nTrees: Int
    private val feature: ByteArray      // -1 means "this node is a leaf"
    private val threshold: FloatArray
    private val left: IntArray
    private val right: IntArray
    private val valueOffset: IntArray
    private val values: FloatArray
    private val roots: IntArray

    init {
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN)

        val magic = buf.int
        require(magic == 0x53424631) { "hand_forest.bin is not a SignBridge model" }
        buf.int // version
        nClasses = buf.int
        nFeatures = buf.int
        nTrees = buf.int

        classNames = Array(nClasses) {
            val len = buf.short.toInt() and 0xFFFF
            val raw = ByteArray(len)
            buf.get(raw)
            String(raw, Charsets.UTF_8)
        }

        val nodeCount = buf.int
        val valueCount = buf.int
        val treeCount = buf.int

        feature = ByteArray(nodeCount).also { buf.get(it) }
        threshold = FloatArray(nodeCount) { buf.float }
        left = IntArray(nodeCount) { buf.int }
        right = IntArray(nodeCount) { buf.int }
        valueOffset = IntArray(nodeCount) { buf.int }
        values = FloatArray(valueCount) { buf.float }
        roots = IntArray(treeCount) { buf.int }
    }

    val classes: List<String> get() = classNames.toList()

    val classCount: Int get() = nClasses
    val featureCount: Int get() = nFeatures
    val treeCount: Int get() = nTrees

    /** Run the forest on 42 normalized hand-landmark numbers. */
    fun predict(x: FloatArray): Prediction {
        require(x.size == nFeatures) { "expected " + nFeatures + " features, got " + x.size }

        val proba = FloatArray(nClasses)
        for (root in roots) {
            var node = root
            // Walk down one tree until we reach a leaf.
            while (feature[node].toInt() >= 0) {
                val f = feature[node].toInt()
                node = if (x[f] <= threshold[node]) left[node] else right[node]
            }
            val off = valueOffset[node]
            for (c in 0 until nClasses) proba[c] += values[off + c]
        }

        var best = 0
        for (c in 0 until nClasses) {
            proba[c] = proba[c] / nTrees
            if (proba[c] > proba[best]) best = c
        }
        return Prediction(classNames[best], proba[best], proba)
    }

    companion object {
        /** Load the forest that was exported from the .p file (see model/export_model.py). */
        fun fromAssets(context: Context): ForestModel =
            ForestModel(context.assets.open("hand_forest.bin").readBytes())
    }
}
