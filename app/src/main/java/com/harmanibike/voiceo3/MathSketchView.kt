package com.harmanibike.voiceo3

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import kotlin.math.max
import kotlin.math.min

/** Gambar grafik/bangun matematika langsung dengan Canvas; tidak memerlukan jaringan. */
internal class MathSketchView(context: Context, private val spec: MathSketchParser.Spec) : View(context) {
    private val axis = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF718096.toInt(); strokeWidth = dp(1.4f); style = Paint.Style.STROKE }
    private val grid = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x1F718096; strokeWidth = dp(1f) }
    private val curve = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF2878D0.toInt(); strokeWidth = dp(3f); style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF526071.toInt(); textSize = dp(12f) }
    private fun dp(v: Float) = v * resources.displayMetrics.density

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val left = dp(34f); val right = width - dp(16f)
        val top = dp(18f); val bottom = height - dp(28f)
        val cx = (left + right) / 2f; val cy = (top + bottom) / 2f
        for (i in 0..8) {
            val x = left + (right-left)*i/8f
            val y = top + (bottom-top)*i/8f
            canvas.drawLine(x, top, x, bottom, grid); canvas.drawLine(left, y, right, y, grid)
        }
        when (spec.kind) {
            MathSketchParser.Kind.FUNCTION -> drawFunction(canvas, left, right, top, bottom, cx, cy)
            MathSketchParser.Kind.TRIANGLE -> drawPolygon(canvas, listOf(cx,top+dp(12f), right-dp(12f),bottom-dp(8f), left+dp(12f),bottom-dp(8f)))
            MathSketchParser.Kind.SQUARE -> drawPolygon(canvas, listOf(cx-dp(65f),cy-dp(65f),cx+dp(65f),cy-dp(65f),cx+dp(65f),cy+dp(65f),cx-dp(65f),cy+dp(65f)))
            MathSketchParser.Kind.CIRCLE -> canvas.drawCircle(cx, cy, min(right-left,bottom-top)*0.30f, curve)
        }
        canvas.drawText(if (spec.kind == MathSketchParser.Kind.FUNCTION) spec.expression else spec.kind.name.lowercase().replaceFirstChar { it.uppercase() }, left, height-dp(8f), text)
    }

    private fun drawFunction(c: Canvas, l: Float, r: Float, t: Float, b: Float, cx: Float, cy: Float) {
        c.drawLine(l, cy, r, cy, axis); c.drawLine(cx, t, cx, b, axis)
        c.drawText("x", r-dp(10f), cy-dp(7f), text); c.drawText("y", cx+dp(7f), t+dp(12f), text)
        val path = Path(); var started = false
        val xScale = (r-l)/12f; val yScale = (b-t)/12f
        for (i in 0..240) {
            val x = -6.0 + i/20.0
            val y = spec.a*x*x + spec.b*x + spec.c
            val px = cx + (x*xScale).toFloat(); val py = cy - (y*yScale).toFloat()
            if (py < t-dp(100f) || py > b+dp(100f)) { started = false; continue }
            if (!started) { path.moveTo(px,py); started = true } else path.lineTo(px,py)
        }
        c.drawPath(path, curve)
    }

    private fun drawPolygon(c: Canvas, values: List<Float>) {
        val path = Path().apply { moveTo(values[0],values[1]); for (i in 2 until values.size step 2) lineTo(values[i],values[i+1]); close() }
        c.drawPath(path, curve)
    }
}
