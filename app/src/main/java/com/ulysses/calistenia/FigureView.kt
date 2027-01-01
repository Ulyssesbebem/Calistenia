package com.ulysses.calistenia

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.os.SystemClock
import android.view.View
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/** Boneco com corpo que mostra o movimento do exercício. Desenha em unidades da caixa 100x100 das poses. */
class FigureView(context: Context) : View(context) {

    var exercise: Exercise? = null
        set(value) { field = value; invalidate() }

    /** Tempo da animação em segundos. Se null, usa o relógio (animação livre). */
    var timeSource: (() -> Float)? = null

    private companion object {
        val SKIN = 0xFFC98A62.toInt()
        val SKIN_FAR = 0xFF8A5B40.toInt()
        val SHORTS = 0xFFFF6A3D.toInt()
        val SHORTS_FAR = 0xFFB04526.toInt()
        val SHOE = 0xFFE9ECF2.toInt()
        val SHOE_FAR = 0xFF9CA2B0.toInt()
        val HAIR = 0xFF6B4430.toInt()
        val EYE = 0xFF2A1E1A.toInt()
        val LINE = 0x66703F28
        val GROUND = 0xFF33384A.toInt()
        val PROP = 0xFF565D73.toInt()
        // de onde vem a luz (cima, um pouco à esquerda)
        const val LX = -0.45f
        const val LY = -0.89f
    }

    private val start = SystemClock.elapsedRealtime()
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val path = Path()
    private val cur = FloatArray(22)

    // eixos do tronco: u = do quadril para o pescoço; f = para a frente do corpo (ou para a direita, visto de frente)
    private var ux = 0f
    private var uy = -1f
    private var fx = 1f
    private var fy = 0f
    private var sign = 1f

    private fun px(i: Int) = cur[i * 2]
    private fun py(i: Int) = cur[i * 2 + 1]

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val ex = exercise ?: return
        val t = timeSource?.invoke() ?: ((SystemClock.elapsedRealtime() - start) / 1000f)
        computePose(ex, t)

        val size = min(width, height).toFloat()
        canvas.save()
        canvas.translate((width - size) / 2f, (height - size) / 2f)
        canvas.scale(size / 100f, size / 100f)
        // folga no alto para as mãos não cortarem quando os braços sobem
        canvas.translate(3f, 5.6f)
        canvas.scale(.94f, .94f)

        stroke.color = GROUND
        stroke.strokeWidth = 1.2f
        canvas.drawLine(4f, 92.6f, 96f, 92.6f, stroke)
        stroke.color = PROP
        stroke.strokeWidth = 2.2f
        for (l in ex.props) canvas.drawLine(l[0], l[1], l[2], l[3], stroke)

        val len = max(1f, hypot(px(Pose.NECK) - px(Pose.HIP), py(Pose.NECK) - py(Pose.HIP)))
        ux = (px(Pose.NECK) - px(Pose.HIP)) / len
        uy = (py(Pose.NECK) - py(Pose.HIP)) / len
        sign = if (ex.facesLeft) -1f else 1f
        fx = -uy * sign
        fy = ux * sign

        if (ex.front) drawFront(canvas, len) else drawSide(canvas, len, ex.toe)
        canvas.restore()

        if (isShown) postInvalidateOnAnimation()
    }

    // ---------------- visto de lado ----------------

    private fun drawSide(c: Canvas, len: Float, toe: FloatArray?) {
        arm(c, Pose.EL, Pose.HL, 0f, SKIN_FAR)
        leg(c, Pose.KL, Pose.FL, 0f, SKIN_FAR, SHORTS_FAR, SHOE_FAR, false, toe)
        neck(c)
        torso(c, len, floatArrayOf(
            0f, 5.4f, .2f, 5.1f, .42f, 4.9f, .62f, 6.2f, .8f, 6.9f, .95f, 5f, 1.07f, 1.5f,
            1.07f, -2.5f, .93f, -5.6f, .72f, -6.2f, .45f, -4.3f, .22f, -4.6f, 0f, -6.4f, -.16f, -4f, -.16f, 3.5f
        ))
        // contorno do peitoral e da barriga
        detail(c, len, .62f, 5.2f, .6f, 2.4f, .7f, .8f)
        detail(c, len, .46f, 4.3f, .46f, 3f, .45f, 1.8f)
        detail(c, len, .32f, 4.4f, .32f, 3f, .31f, 1.8f)
        limb(c, px(Pose.HIP) - ux * .5f, py(Pose.HIP) - uy * .5f, px(Pose.HIP) + ux * 3f, py(Pose.HIP) + uy * 3f, 6.3f, 5.3f, SHORTS, 0f)
        leg(c, Pose.KR, Pose.FR, 0f, SKIN, SHORTS, SHOE, false, toe)
        // mão na cabeça fica atrás dela, para não tampar o rosto
        val handOnHead = hypot(px(Pose.HR) - px(Pose.HEAD), py(Pose.HR) - py(Pose.HEAD)) < 8.5f
        if (handOnHead) arm(c, Pose.ER, Pose.HR, 0f, SKIN)
        head(c, false)
        if (!handOnHead) arm(c, Pose.ER, Pose.HR, 0f, SKIN)
    }

    // ---------------- visto de frente ----------------

    private fun drawFront(c: Canvas, len: Float) {
        neck(c)
        torso(c, len, floatArrayOf(
            0f, 6.2f, .25f, 5.6f, .45f, 6f, .7f, 7.8f, .88f, 8.4f, 1f, 6.4f, 1.07f, 2.5f,
            1.07f, -2.5f, 1f, -6.4f, .88f, -8.4f, .7f, -7.8f, .45f, -6f, .25f, -5.6f, 0f, -6.2f, -.12f, -4f, -.12f, 4f
        ))
        detail(c, len, .78f, 0f, .5f, 0f, .2f, 0f)
        for (s in floatArrayOf(-1f, 1f)) {
            detail(c, len, .64f, .8f * s, .6f, 3.6f * s, .7f, 6f * s)
            detail(c, len, .5f, .8f * s, .49f, 2f * s, .5f, 3.2f * s)
            detail(c, len, .36f, .8f * s, .35f, 2f * s, .36f, 3.1f * s)
        }
        limb(c, px(Pose.HIP) - fx * 2.6f, py(Pose.HIP) - fy * 2.6f, px(Pose.HIP) + fx * 2.6f, py(Pose.HIP) + fy * 2.6f, 4.4f, 4.4f, SHORTS, 0f)
        // o joelho que sobe passa na frente da outra perna
        val leftUp = py(Pose.KL) < py(Pose.KR)
        if (!leftUp) leg(c, Pose.KL, Pose.FL, -1f, SKIN, SHORTS, SHOE, true, null)
        leg(c, Pose.KR, Pose.FR, 1f, SKIN, SHORTS, SHOE, true, null)
        if (leftUp) leg(c, Pose.KL, Pose.FL, -1f, SKIN, SHORTS, SHOE, true, null)
        arm(c, Pose.EL, Pose.HL, -1f, SKIN)
        arm(c, Pose.ER, Pose.HR, 1f, SKIN)
        head(c, true)
    }

    // ---------------- partes do corpo ----------------

    /** side: 0 = visto de lado; -1 e 1 = lado do corpo visto de frente, para abrir os ombros */
    private fun arm(c: Canvas, e: Int, h: Int, side: Float, skin: Int) {
        val sx = px(Pose.NECK) + fx * 6.6f * side - ux * (if (side == 0f) 1f else 1.6f)
        val sy = py(Pose.NECK) + fy * 6.6f * side - uy * (if (side == 0f) 1f else 1.6f)
        val ex = px(e) + fx * 5f * side
        val ey = py(e) + fy * 5f * side
        val hx = px(h) + fx * 3f * side
        val hy = py(h) + fy * 3f * side
        limb(c, sx, sy, ex, ey, 3.7f, 2.6f, skin, .7f)
        limb(c, ex, ey, hx, hy, 2.6f, 1.8f, skin, .7f)
        val d = max(.5f, hypot(hx - ex, hy - ey))
        limb(c, hx, hy, hx + (hx - ex) / d * 2.4f, hy + (hy - ey) / d * 2.4f, 2.3f, 2.2f, skin, 0f)
    }

    private fun leg(c: Canvas, k: Int, f: Int, side: Float, skin: Int, shorts: Int, shoe: Int, front: Boolean, toe: FloatArray?) {
        val hx = px(Pose.HIP) + fx * 3.3f * side
        val hy = py(Pose.HIP) + fy * 3.3f * side
        val kx = px(k) + fx * 2.4f * side
        val ky = py(k) + fy * 2.4f * side
        val ax = px(f) + fx * 2f * side
        val ay = py(f) + fy * 2f * side
        val d = max(.5f, hypot(ax - kx, ay - ky))
        val sx = (ax - kx) / d
        val sy = (ay - ky) / d

        // pé
        var tx: Float
        var ty: Float
        if (front) {
            tx = ax + sx * 2f + fx * side
            ty = min(ay + sy * 2f + fy * side, 90.2f)
        } else if (toe != null) {
            tx = toe[0]; ty = toe[1]
        } else {
            tx = sy * sign
            ty = -sx * sign
            if (ay > 84f && sy > .55f) { tx = sign; ty = 0f } // pé inteiro no chão
            tx = ax + tx * 6f
            ty = min(ay + ty * 6f, 90.4f)
        }
        // tênis por baixo da canela
        limb(c, ax, ay, tx, ty, 2.5f, if (front) 2.7f else 1.9f, shoe, 0f)
        limb(c, kx, ky, ax - sx * 1.2f, ay - sy * 1.2f, 3.3f, 2f, skin, 1.3f)
        limb(c, hx, hy, kx, ky, if (front) 4.5f else 5.4f, 3.4f, skin, .6f)
        // perna do shorts
        limb(c, hx, hy, hx + (kx - hx) * .5f, hy + (ky - hy) * .5f, if (front) 4.9f else 5.9f, 5.1f, shorts, 0f)
    }

    private fun neck(c: Canvas) {
        val nx = px(Pose.NECK)
        val ny = py(Pose.NECK)
        limb(c, nx, ny, nx + (px(Pose.HEAD) - nx) * .7f, ny + (py(Pose.HEAD) - ny) * .7f, 3.1f, 2.7f, tone(SKIN, -.12f), 0f)
    }

    /** contorno em pares (altura no tronco 0..1, distância do eixo para a frente) */
    private fun torso(c: Canvas, len: Float, o: FloatArray) {
        val n = o.size / 2
        val xs = FloatArray(n) { tx(len, o[it * 2], o[it * 2 + 1]) }
        val ys = FloatArray(n) { ty(len, o[it * 2], o[it * 2 + 1]) }
        smooth(xs, ys)
        val mx = tx(len, .5f, 0f)
        val my = ty(len, .5f, 0f)
        shade(mx, my, fx, fy, 7.5f, SKIN)
        c.drawPath(path, fill)
        fill.shader = null
    }

    private fun tx(len: Float, a: Float, b: Float) = px(Pose.HIP) + ux * a * len + fx * b
    private fun ty(len: Float, a: Float, b: Float) = py(Pose.HIP) + uy * a * len + fy * b

    private fun detail(c: Canvas, len: Float, a1: Float, b1: Float, a2: Float, b2: Float, a3: Float, b3: Float) {
        path.reset()
        path.moveTo(tx(len, a1, b1), ty(len, a1, b1))
        path.quadTo(tx(len, a2, b2), ty(len, a2, b2), tx(len, a3, b3), ty(len, a3, b3))
        stroke.color = LINE
        stroke.strokeWidth = .6f
        c.drawPath(path, stroke)
    }

    private val hairSideX = floatArrayOf(-5.2f, -6.4f, -5.8f, -2f, 3f, 6f, 5f, 1.6f, .2f, -.8f, -2.6f, -4.4f)
    private val hairSideY = floatArrayOf(3.2f, 0f, -5f, -8.2f, -8.4f, -6f, -3.6f, -4f, -1.6f, .4f, 1.4f, 4f)
    private val hairFrontX = floatArrayOf(-5.5f, -6f, -4.4f, 0f, 4.4f, 6f, 5.5f, 4.4f, 1.5f, -2f, -4.4f)
    private val hairFrontY = floatArrayOf(-.5f, -4.5f, -7.6f, -8.6f, -7.6f, -4.5f, -.5f, -3.4f, -4.4f, -3.9f, -3.4f)

    private fun head(c: Canvas, front: Boolean) {
        val dx = px(Pose.HEAD) - px(Pose.NECK)
        val dy = py(Pose.HEAD) - py(Pose.NECK)
        c.save()
        c.translate(px(Pose.HEAD), py(Pose.HEAD))
        c.rotate((atan2(dy, dx) * 180f / PI.toFloat()) + 90f)
        c.scale(sign, 1f)
        fill.color = SKIN
        if (front) {
            c.drawCircle(-5.1f, .6f, 1.3f, fill)
            c.drawCircle(5.1f, .6f, 1.3f, fill)
            limb(c, 0f, -1.6f, 0f, 2.8f, 5.3f, 4f, SKIN, .3f)
            fill.color = HAIR
            smooth(hairFrontX, hairFrontY)
            c.drawPath(path, fill)
            fill.color = EYE
            c.drawCircle(-2f, -.2f, .65f, fill)
            c.drawCircle(2f, -.2f, .65f, fill)
            stroke.color = LINE
            stroke.strokeWidth = .7f
            c.drawLine(-1.3f, 3.9f, 1.3f, 3.9f, stroke)
        } else {
            limb(c, 4.6f, .2f, 5.7f, 1.4f, .8f, .9f, SKIN, 0f)       // nariz
            limb(c, -.3f, -1.8f, 1.4f, 3.2f, 5.4f, 3.7f, SKIN, .3f)  // crânio e queixo
            fill.color = HAIR
            smooth(hairSideX, hairSideY)
            c.drawPath(path, fill)
            fill.color = EYE
            c.drawCircle(3.5f, -.4f, .65f, fill)
            fill.color = tone(SKIN, -.15f)
            c.drawCircle(-1.3f, .9f, 1.3f, fill)
            stroke.color = LINE
            stroke.strokeWidth = .7f
            c.drawLine(3.2f, 4f, 4.8f, 3.8f, stroke)
        }
        c.restore()
    }

    // ---------------- desenho básico ----------------

    /** membro que afina de a para b; bulge engrossa o meio (músculo) */
    private fun limb(c: Canvas, ax: Float, ay: Float, bx: Float, by: Float, ra: Float, rb: Float, color: Int, bulge: Float) {
        val d = max(.01f, hypot(bx - ax, by - ay))
        val nx = -(by - ay) / d
        val ny = (bx - ax) / d
        val qx = ax + (bx - ax) * .4f
        val qy = ay + (by - ay) * .4f
        val rq = ra + (rb - ra) * .4f + bulge
        path.reset()
        path.moveTo(ax + nx * ra, ay + ny * ra)
        path.quadTo(qx + nx * rq, qy + ny * rq, bx + nx * rb, by + ny * rb)
        path.lineTo(bx - nx * rb, by - ny * rb)
        path.quadTo(qx - nx * rq, qy - ny * rq, ax - nx * ra, ay - ny * ra)
        path.close()
        shade((ax + bx) / 2, (ay + by) / 2, nx, ny, max(ra, rb), color)
        c.drawPath(path, fill)
        c.drawCircle(ax, ay, ra, fill)
        c.drawCircle(bx, by, rb, fill)
        fill.shader = null
    }

    /** sombra de cilindro: claro no meio, mais escuro na borda longe da luz */
    private fun shade(cx: Float, cy: Float, nx: Float, ny: Float, r: Float, color: Int) {
        val l = nx * LX + ny * LY
        fill.color = color
        fill.shader = LinearGradient(
            cx - nx * r, cy - ny * r, cx + nx * r, cy + ny * r,
            intArrayOf(tone(color, -.17f - .17f * l), tone(color, .08f), tone(color, -.17f + .17f * l)),
            floatArrayOf(0f, .5f + .15f * l, 1f), Shader.TileMode.CLAMP
        )
    }

    /** clareia (k > 0) ou escurece (k < 0) */
    private fun tone(color: Int, k: Float): Int {
        fun ch(shift: Int): Int {
            val v = (color shr shift) and 255
            return (if (k >= 0) v + (255 - v) * k else v * (1 - abs(k))).toInt().coerceIn(0, 255)
        }
        return (255 shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }

    /** curva fechada e suave pelos pontos médios */
    private fun smooth(xs: FloatArray, ys: FloatArray) {
        val n = xs.size
        path.reset()
        path.moveTo((xs[n - 1] + xs[0]) / 2, (ys[n - 1] + ys[0]) / 2)
        for (i in 0 until n) {
            val j = (i + 1) % n
            path.quadTo(xs[i], ys[i], (xs[i] + xs[j]) / 2, (ys[i] + ys[j]) / 2)
        }
        path.close()
    }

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
