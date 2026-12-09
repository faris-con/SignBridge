package com.signbridge.app

/**
 * Turns 21 hand landmarks into the 42 numbers the model was trained on.
 * Exactly the same rule as create_dataset.py on the laptop:
 *   take x and y of every landmark, then min-max scale them inside the hand's
 *   own bounding box, so the hand can be anywhere in the picture and any size.
 */
object HandFeatures {

    const val LANDMARKS = 21
    const val COUNT = LANDMARKS * 2

    fun normalize(points: List<Pair<Float, Float>>): FloatArray {
        require(points.size == LANDMARKS) { "need 21 landmarks, got " + points.size }

        var minX = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        for (p in points) {
            if (p.first < minX) minX = p.first
            if (p.first > maxX) maxX = p.first
            if (p.second < minY) minY = p.second
            if (p.second > maxY) maxY = p.second
        }

        // If the hand is a flat line in one direction the range is 0: use 1 instead of dividing by zero.
        val rangeX = if (maxX - minX > 0f) maxX - minX else 1f
        val rangeY = if (maxY - minY > 0f) maxY - minY else 1f

        val out = FloatArray(COUNT)
        for (i in 0 until LANDMARKS) {
            out[i * 2] = (points[i].first - minX) / rangeX
            out[i * 2 + 1] = (points[i].second - minY) / rangeY
        }
        return out
    }
}
