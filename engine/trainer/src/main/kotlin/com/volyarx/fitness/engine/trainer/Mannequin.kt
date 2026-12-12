package com.volyarx.fitness.engine.trainer

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Cross-section of a lofted body segment: an ellipse at fraction [t] of the bone, shifted by [off] along the
 * segment's front axis, with half-extent [hf] along front and [hs] along side (metres).
 */
data class Section(val t: Float, val off: Float, val hf: Float, val hs: Float)

/** A smooth anatomical segment between two points with its own front/side frame. */
class Segment(val name: String, val a: Vec3, val b: Vec3, val front: Vec3, val side: Vec3, val sections: List<Section>, val tone: Surface = Surface.SKIN)

/**
 * Smooth "anatomical mannequin" surface model: each body segment is a loft of elliptical cross-sections, which
 * gives muscular, tapering silhouettes (V-shaped torso, quads, calves, deltoids) instead of plain capsules.
 */
object Mannequin {

    private val THIGH = listOf(Section(0f, 0f, 0.085f, 0.085f), Section(0.3f, 0.012f, 0.086f, 0.08f), Section(0.62f, 0.01f, 0.072f, 0.068f),
        Section(0.88f, 0f, 0.056f, 0.054f), Section(1f, 0f, 0.05f, 0.05f))
    private val SHIN = listOf(Section(0f, 0f, 0.047f, 0.047f), Section(0.22f, -0.02f, 0.06f, 0.05f), Section(0.48f, -0.014f, 0.05f, 0.045f),
        Section(0.8f, 0f, 0.034f, 0.034f), Section(1f, 0f, 0.03f, 0.032f))
    private val FOOT = listOf(Section(0f, 0.035f, 0.035f, 0.034f), Section(0.35f, 0.04f, 0.04f, 0.044f), Section(0.75f, 0.018f, 0.018f, 0.047f), Section(1f, 0.012f, 0.012f, 0.04f))
    private val UPPER_ARM = listOf(Section(0f, 0f, 0.052f, 0.052f), Section(0.4f, 0.006f, 0.05f, 0.046f), Section(0.75f, 0.004f, 0.044f, 0.041f), Section(1f, 0f, 0.037f, 0.037f))
    private val FOREARM = listOf(Section(0f, 0f, 0.038f, 0.04f), Section(0.25f, 0f, 0.04f, 0.046f), Section(0.7f, 0f, 0.028f, 0.034f), Section(1f, 0f, 0.022f, 0.029f))
    private val HAND = listOf(Section(0f, 0f, 0.018f, 0.028f), Section(0.5f, 0f, 0.022f, 0.038f), Section(1f, 0f, 0.016f, 0.03f))
    private val TORSO = listOf(Section(0f, 0f, 0.095f, 0.14f), Section(0.22f, 0f, 0.095f, 0.128f), Section(0.45f, 0.01f, 0.105f, 0.145f),
        Section(0.66f, 0.018f, 0.118f, 0.168f), Section(0.82f, 0.016f, 0.122f, 0.18f), Section(0.94f, 0f, 0.105f, 0.168f), Section(1f, -0.012f, 0.07f, 0.1f))
    private val PELVIS = listOf(Section(0f, -0.005f, 0.085f, 0.115f), Section(0.45f, -0.012f, 0.1f, 0.155f), Section(1f, 0f, 0.095f, 0.14f))
    private val NECK = listOf(Section(0f, 0f, 0.05f, 0.056f), Section(1f, 0f, 0.046f, 0.05f))
    private val HEAD = listOf(Section(0f, 0.028f, 0.04f, 0.045f), Section(0.22f, 0.016f, 0.08f, 0.068f), Section(0.55f, 0f, 0.1f, 0.083f),
        Section(0.8f, -0.006f, 0.095f, 0.08f), Section(1f, -0.01f, 0.08f, 0.068f))

    /** Deltoid caps: centre offset and radius. */
    const val DELT_R = 0.062f

    fun segments(f: BodyFrame): List<Segment> {
        val out = ArrayList<Segment>(20)
        val up = f.trunkUp; val lat = f.trunkLateral; val fwd = f.trunkForward
        out += Segment("torso", f[Joint.PELVIS], f[Joint.NECK], fwd, lat, TORSO)
        val pLat = (f[Joint.L_HIP] - f[Joint.R_HIP]).normalized()
        val pUp = ortho(up, pLat)
        val pFwd = (pLat cross pUp).let { if ((it dot fwd) < 0f) -it else it }
        val pel = f[Joint.PELVIS]
        out += Segment("pelvis", pel - pUp * 0.12f, pel + pUp * 0.04f, pFwd, pLat, PELVIS)
        val headUp = (f[Joint.HEAD] - f[Joint.NECK]).normalized()
        val headFwd = ortho(fwd, headUp)
        out += Segment("neck", f[Joint.NECK] - headUp * 0.02f, f[Joint.HEAD] - headUp * 0.05f, headFwd, headUp cross headFwd, NECK)
        out += Segment("head", f[Joint.HEAD] - headUp * 0.105f, f[Joint.HEAD] + headUp * 0.07f, headFwd, headUp cross headFwd, HEAD)
        for (left in listOf(false, true)) {
            val side = if (left) "l" else "r"
            fun j(r: Joint, l: Joint) = f[if (left) l else r]
            val legAxis = f.limbAxes[if (left) Joint.L_HIP else Joint.R_HIP] ?: lat
            limb(out, "${side}_thigh", j(Joint.R_HIP, Joint.L_HIP), j(Joint.R_KNEE, Joint.L_KNEE), legAxis, THIGH)
            limb(out, "${side}_shin", j(Joint.R_KNEE, Joint.L_KNEE), j(Joint.R_ANKLE, Joint.L_ANKLE), legAxis, SHIN)
            val heel = j(Joint.R_HEEL, Joint.L_HEEL); val toe = j(Joint.R_TOE, Joint.L_TOE)
            val footDir = (toe - heel).normalized()
            val footUp = ortho(Vec3.Y, footDir)
            out += Segment("${side}_foot", heel, toe, footUp, footDir cross footUp, FOOT, Surface.SKIN_DARK)
            val armAxis = f.limbAxes[if (left) Joint.L_SHOULDER else Joint.R_SHOULDER] ?: lat
            limb(out, "${side}_upperarm", j(Joint.R_SHOULDER, Joint.L_SHOULDER), j(Joint.R_ELBOW, Joint.L_ELBOW), armAxis, UPPER_ARM)
            limb(out, "${side}_forearm", j(Joint.R_ELBOW, Joint.L_ELBOW), j(Joint.R_WRIST, Joint.L_WRIST), armAxis, FOREARM)
            limb(out, "${side}_hand", j(Joint.R_WRIST, Joint.L_WRIST), j(Joint.R_HAND, Joint.L_HAND), armAxis, HAND, Surface.SKIN_DARK)
        }
        return out
    }

    /** Deltoid centre for a shoulder (slightly outward from the joint). */
    fun deltCenter(f: BodyFrame, left: Boolean): Vec3 {
        val s = if (left) 1f else -1f
        return f[if (left) Joint.L_SHOULDER else Joint.R_SHOULDER] + f.trunkLateral * (0.018f * s) + f.trunkUp * 0.006f
    }

    private fun limb(out: MutableList<Segment>, name: String, a: Vec3, b: Vec3, axis: Vec3, secs: List<Section>, tone: Surface = Surface.SKIN) {
        val dir = (b - a).normalized()
        var front = dir cross axis
        if (front.length < 0.2f) front = dir cross (if (abs(dir.y) < 0.9f) Vec3.Y else Vec3.X)
        front = front.normalized()
        out += Segment(name, a, b, front, (dir cross front).normalized(), secs, tone)
    }

    private fun ortho(v: Vec3, axis: Vec3): Vec3 {
        val r = v - axis * (v dot axis)
        return if (r.length < 1e-3f) (axis cross Vec3.X).normalized() else r.normalized()
    }

    /**
     * Projects a lofted segment to a closed 2D outline (screen space). [caps] add rounded ends whose length follows
     * how much the bone is seen side-on.
     */
    fun outline(pr: SceneBuilder.Projector, a: Vec3, b: Vec3, front: Vec3, side: Vec3, sections: List<Section>, capA: Boolean = true, capB: Boolean = true): FloatArray {
        val secs = smooth(sections)
        val n = secs.size
        val cx = FloatArray(n); val cy = FloatArray(n)
        val ax = FloatArray(n); val ay = FloatArray(n); val bx = FloatArray(n); val by = FloatArray(n)
        for (i in 0 until n) {
            val s = secs[i]
            val c3 = Vec3.lerp(a, b, s.t) + front * s.off
            val c = pr.project(c3)
            val fa = pr.project(c3 + front * s.hf); val sb = pr.project(c3 + side * s.hs)
            cx[i] = c.x; cy[i] = c.y
            ax[i] = fa.x - c.x; ay[i] = fa.y - c.y; bx[i] = sb.x - c.x; by[i] = sb.y - c.y
        }
        val pa = pr.project(a); val pb = pr.project(b)
        var dx = pb.x - pa.x; var dy = pb.y - pa.y
        val len = sqrt(dx * dx + dy * dy)
        val pts = ArrayList<Float>(n * 4 + 40)
        fun support(i: Int, ux: Float, uy: Float) {
            val p = ax[i] * ux + ay[i] * uy; val q = bx[i] * ux + by[i] * uy
            val s = sqrt(p * p + q * q).coerceAtLeast(1e-4f)
            pts += cx[i] + (ax[i] * p + bx[i] * q) / s
            pts += cy[i] + (ay[i] * p + by[i] * q) / s
        }
        // Bone seen end-on: draw the largest cross-section ellipse.
        val maxR = (0 until n).maxOf { sqrt(maxOf(ax[it] * ax[it] + ay[it] * ay[it], bx[it] * bx[it] + by[it] * by[it])) }
        if (len < maxR * 0.25f) {
            val i = (0 until n).maxBy { secs[it].hf * secs[it].hs }
            for (k in 0 until 24) { val th = k * Math.PI.toFloat() * 2f / 24; support(i, cos(th), sin(th)) }
            return pts.toFloatArray()
        }
        dx /= len; dy /= len
        val nx = -dy; val ny = dx
        val view = (Vec3.lerp(a, b, 0.5f) - pr.cameraPos).normalized()
        val sideOn = sqrt((1f - ((b - a).normalized() dot view).let { it * it }).coerceAtLeast(0f))
        for (i in 0 until n) support(i, nx, ny)
        val capSteps = 7
        fun cap(i: Int, sx: Float, sy: Float, ox: Float, oy: Float, enabled: Boolean) {
            // sweep from start direction s through outward direction o to -s
            if (!enabled) return
            val p = ax[i] * nx + ay[i] * ny; val q = bx[i] * nx + by[i] * ny
            val start = pts.size
            support(i, ox, oy)
            val along = abs((pts[start] - cx[i]) * ox + (pts[start + 1] - cy[i]) * oy)
            pts.removeAt(start + 1); pts.removeAt(start)
            val ext = maxOf(sqrt(p * p + q * q) * sideOn * 0.85f, along)
            support(i, sx, sy)
            val ex = pts[start] - cx[i]; val ey = pts[start + 1] - cy[i]
            pts.removeAt(start + 1); pts.removeAt(start)
            for (k in 1 until capSteps) {
                val th = k * Math.PI.toFloat() / capSteps
                pts += cx[i] + ex * cos(th) + ox * ext * sin(th)
                pts += cy[i] + ey * cos(th) + oy * ext * sin(th)
            }
        }
        cap(n - 1, nx, ny, dx, dy, capB)
        for (i in n - 1 downTo 0) support(i, -nx, -ny)
        cap(0, -nx, -ny, -dx, -dy, capA)
        return pts.toFloatArray()
    }

    /** Catmull-Rom subdivision of the section list: smooth, organic silhouettes from a few key sections. */
    private fun smooth(s: List<Section>, steps: Int = 3): List<Section> {
        if (s.size < 3) return s
        val out = ArrayList<Section>(s.size * steps)
        fun cr(p0: Float, p1: Float, p2: Float, p3: Float, t: Float): Float {
            val t2 = t * t; val t3 = t2 * t
            return 0.5f * (2 * p1 + (-p0 + p2) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t2 + (-p0 + 3 * p1 - 3 * p2 + p3) * t3)
        }
        for (i in 0 until s.size - 1) {
            val s0 = s[maxOf(i - 1, 0)]; val s1 = s[i]; val s2 = s[i + 1]; val s3 = s[minOf(i + 2, s.size - 1)]
            for (k in 0 until steps) {
                val t = k / steps.toFloat()
                out += Section(s1.t + (s2.t - s1.t) * t, cr(s0.off, s1.off, s2.off, s3.off, t),
                    cr(s0.hf, s1.hf, s2.hf, s3.hf, t).coerceAtLeast(0.002f), cr(s0.hs, s1.hs, s2.hs, s3.hs, t).coerceAtLeast(0.002f))
            }
        }
        out += s.last()
        return out
    }

    /** Circle outline (sphere silhouette). */
    fun circle(c: P2, r: Float, steps: Int = 20): FloatArray {
        val out = FloatArray(steps * 2)
        for (k in 0 until steps) {
            val th = k * Math.PI.toFloat() * 2f / steps
            out[k * 2] = c.x + r * cos(th); out[k * 2 + 1] = c.y + r * sin(th)
        }
        return out
    }
}
