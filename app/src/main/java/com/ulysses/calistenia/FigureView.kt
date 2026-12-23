package com.ulysses.calistenia

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.os.SystemClock
import android.view.View
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min

/** Boneco animado que mostra o movimento do exercício. */
class FigureView(context: Context) : View(context) {

    var exercise: Exercise? = null
        set(value) { field = value; invalidate() }

    /** Tempo da animação em segundos. Se null, usa o relógio (animação livre). */
    var timeSource: (() -> Float)? = null

    var bodyColor = 0xFFFFFFFF.toInt()
    var farColor = 0xFF8A90A0.toInt()
    var groundColor = 0xFF33384A.toInt()

    private val start = SystemClock.elapsedRealtime()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val cur = FloatArray(22)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val ex = exercise ?: return
        val t = timeSource?.invoke() ?: ((SystemClock.elapsedRealtime() - start) / 1000f)
        computePose(ex, t)

        val size = min(width, height).toFloat()
        val scale = size / 100f
        val ox = (width - size) / 2f
        val oy = (height - size) / 2f
        fun x(i: Int) = ox + cur[i * 2] * scale
        fun y(i: Int) = oy + cur[i * 2 + 1] * scale

        // chão
        paint.strokeWidth = scale * 1.2f
        paint.color = groundColor
        canvas.drawLine(ox + 4 * scale, oy + 92 * scale, ox + 96 * scale, oy + 92 * scale, paint)

        // banco ou apoio
        paint.strokeWidth = scale * 2.2f
        for (l in ex.props) line(canvas, ox + l[0] * scale, oy + l[1] * scale, ox + l[2] * scale, oy + l[3] * scale)

        val w = scale * 4.2f
        paint.strokeWidth = w

        // membros de trás
        paint.color = if (ex.front) bodyColor else farColor
        line(canvas, x(Pose.HIP), y(Pose.HIP), x(Pose.KL), y(Pose.KL))
        line(canvas, x(Pose.KL), y(Pose.KL), x(Pose.FL), y(Pose.FL))
        line(canvas, x(Pose.NECK), y(Pose.NECK), x(Pose.EL), y(Pose.EL))
        line(canvas, x(Pose.EL), y(Pose.EL), x(Pose.HL), y(Pose.HL))

        // tronco e membros da frente
        paint.color = bodyColor
        line(canvas, x(Pose.NECK), y(Pose.NECK), x(Pose.HIP), y(Pose.HIP))
        line(canvas, x(Pose.HIP), y(Pose.HIP), x(Pose.KR), y(Pose.KR))
        line(canvas, x(Pose.KR), y(Pose.KR), x(Pose.FR), y(Pose.FR))
        line(canvas, x(Pose.NECK), y(Pose.NECK), x(Pose.ER), y(Pose.ER))
        line(canvas, x(Pose.ER), y(Pose.ER), x(Pose.HR), y(Pose.HR))

        ex.toe?.let { line(canvas, x(Pose.FR), y(Pose.FR), ox + it[0] * scale, oy + it[1] * scale) }

        // cabeça
        fill.color = bodyColor
        canvas.drawCircle(x(Pose.HEAD), y(Pose.HEAD), scale * 6f, fill)

        if (isShown) postInvalidateOnAnimation()
    }

    private fun line(c: Canvas, x1: Float, y1: Float, x2: Float, y2: Float) = c.drawLine(x1, y1, x2, y2, paint)

    /** Vai da pose 0 até a última e volta para a 0 ao longo de um ciclo. */
    private fun computePose(ex: Exercise, t: Float) {
        val poses = ex.poses
        val n = poses.size
        val cycle = ex.cycle.coerceAtLeast(0.2f)
        val phase = ((t % cycle) + cycle) % cycle / cycle // 0..1
        val segments = if (n == 2) 2 else n
        val pos = phase * segments
        val seg = pos.toInt().coerceAtMost(segments - 1)
        val local = pos - seg
        val (a, b) = if (n == 2) {
            if (seg == 0) poses[0] to poses[1] else poses[1] to poses[0]
        } else {
            poses[seg] to poses[(seg + 1) % n]
        }
        val e = ((1 - cos(local * PI)) / 2).toFloat()
        for (i in 0 until 22) cur[i] = a.p[i] + (b.p[i] - a.p[i]) * e
    }
}
