package com.harmanibike.voiceo3

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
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
            MathSketchParser.Kind.RECTANGLE -> {
                val halfWidth = min((right-left)*0.34f, dp(115f))
                val halfHeight = min((bottom-top)*0.25f, dp(78f))
                drawPolygon(canvas, listOf(cx-halfWidth,cy-halfHeight,cx+halfWidth,cy-halfHeight,cx+halfWidth,cy+halfHeight,cx-halfWidth,cy+halfHeight))
            }
            MathSketchParser.Kind.PARALLELOGRAM -> {
                val halfWidth = min((right-left)*0.34f, dp(112f))
                val halfHeight = min((bottom-top)*0.25f, dp(76f))
                val slant = halfWidth*0.30f
                drawPolygon(canvas, listOf(cx-halfWidth+slant,cy-halfHeight,cx+halfWidth,cy-halfHeight,cx+halfWidth-slant,cy+halfHeight,cx-halfWidth,cy+halfHeight))
            }
            MathSketchParser.Kind.TRAPEZOID -> {
                val halfWidth = min((right-left)*0.36f, dp(118f))
                val halfHeight = min((bottom-top)*0.25f, dp(76f))
                val topHalf = halfWidth*0.58f
                drawPolygon(canvas, listOf(cx-topHalf,cy-halfHeight,cx+topHalf,cy-halfHeight,cx+halfWidth,cy+halfHeight,cx-halfWidth,cy+halfHeight))
            }
            MathSketchParser.Kind.RHOMBUS -> {
                val halfWidth = min((right-left)*0.30f, dp(100f))
                val halfHeight = min((bottom-top)*0.34f, dp(100f))
                drawPolygon(canvas, listOf(cx,cy-halfHeight,cx+halfWidth,cy,cx,cy+halfHeight,cx-halfWidth,cy))
            }
            MathSketchParser.Kind.CIRCLE -> canvas.drawCircle(cx, cy, min(right-left,bottom-top)*0.30f, curve)
            MathSketchParser.Kind.OVAL -> {
                val halfWidth = min((right-left)*0.38f, dp(125f))
                val halfHeight = min((bottom-top)*0.24f, dp(76f))
                canvas.drawOval(RectF(cx-halfWidth, cy-halfHeight, cx+halfWidth, cy+halfHeight), curve)
            }
            MathSketchParser.Kind.POLYGON -> drawRegularPolygon(canvas, cx, cy, min(right-left,bottom-top)*0.34f, spec.a.toInt())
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

    private fun drawRegularPolygon(c: Canvas, cx: Float, cy: Float, radius: Float, sides: Int) {
        if (sides !in 3..32) return
        val values = mutableListOf<Float>()
        for (i in 0 until sides) {
            val angle = -Math.PI / 2.0 + 2.0 * Math.PI * i / sides
            values += cx + (radius * kotlin.math.cos(angle)).toFloat()
            values += cy + (radius * kotlin.math.sin(angle)).toFloat()
        }
        drawPolygon(c, values)
    }

    private fun drawPolygon(c: Canvas, values: List<Float>) {
        val path = Path().apply { moveTo(values[0],values[1]); for (i in 2 until values.size step 2) lineTo(values[i],values[i+1]); close() }
        c.drawPath(path, curve)
    }
}
