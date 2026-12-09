package com.signbridge.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View

/** Draws the 21 hand landmarks (and the bones between them) on top of the camera preview. */
class LandmarkView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var points: List<Pair<Float, Float>>? = null

    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#65C9C1")
        style = Paint.Style.FILL
    }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        alpha = 190
        style = Paint.Style.STROKE
        strokeWidth = 3f * resources.displayMetrics.density
    }

    fun setPoints(p: List<Pair<Float, Float>>?) {
        points = p
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val pts = points ?: return
        if (pts.size < 21) return
        val w = width.toFloat()
        val h = height.toFloat()
        // The front camera preview is mirrored, so mirror x to line the dots up with the hand.
        val xy = pts.map { (1f - it.first) * w to it.second * h }
        for (c in CONNECTIONS) {
            val a = xy[c.first]
            val b = xy[c.second]
            canvas.drawLine(a.first, a.second, b.first, b.second, linePaint)
        }
        val r = 5f * resources.displayMetrics.density
        for (p in xy) canvas.drawCircle(p.first, p.second, r, dotPaint)
    }

    companion object {
        /** MediaPipe hand connections: fingertips to knuckles to wrist. */
        val CONNECTIONS = listOf(
            0 to 1, 1 to 2, 2 to 3, 3 to 4,
            0 to 5, 5 to 6, 6 to 7, 7 to 8,
            5 to 9, 9 to 10, 10 to 11, 11 to 12,
            9 to 13, 13 to 14, 14 to 15, 15 to 16,
            13 to 17, 17 to 18, 18 to 19, 19 to 20,
            0 to 17
        )
    }
}
