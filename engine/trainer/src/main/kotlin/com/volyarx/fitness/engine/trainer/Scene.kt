package com.volyarx.fitness.engine.trainer

import com.volyarx.fitness.core.model.Muscle
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/** Orbit camera looking at the athlete. yaw 0 = front view, 90 = athlete's left side. */
data class Camera(val yaw: Float = 35f, val pitch: Float = 10f, val distance: Float = 4.0f, val fovDeg: Float = 34f, val targetY: Float = 1.0f)

data class P2(val x: Float, val y: Float)

/** Renderer-agnostic draw primitives, already projected to screen space and depth-sorted (far first). */
sealed interface Prim { val depth: Float }

/**
 * Filled closed outline (body segment, deltoid or muscle). [xy] holds x,y pairs. Fill with a linear gradient from
 * [g0] (lit side) to [g1]; [shade] 0..1 is the light intensity; [line] is the outline width in pixels.
 */
class PolyPrim(
    val xy: FloatArray, override val depth: Float, val surface: Surface, val shade: Float, val g0: P2, val g1: P2,
    val line: Float, val highlight: Float = 0f, val muscle: Muscle? = null,
) : Prim

/** Kettlebell: bell sphere + handle arc. */
data class BellPrim(val c: P2, val r: Float, val handleTop: P2, val handleHalfWidth: Float, val stroke: Float, override val depth: Float, val lightDir: P2) : Prim

data class ShadowPrim(val c: P2, val rx: Float, val ry: Float, override val depth: Float) : Prim

/** Materials of the mannequin: light grey skin, slightly darker hands/feet, and muscle relief overlays. */
enum class Surface { SKIN, SKIN_DARK, MUSCLE }

object SceneBuilder {
    private val LIGHT = Vec3(-0.45f, 0.8f, 0.55f).normalized()

    class Projector(val cam: Camera, val width: Float, val height: Float) {
        private val target = Vec3(0f, cam.targetY, 0f)
        private val pos: Vec3
        private val fwd: Vec3
        private val right: Vec3
        private val up: Vec3
        private val focal: Float
        init {
            val yr = Math.toRadians(cam.yaw.toDouble()); val pr = Math.toRadians(cam.pitch.toDouble())
            pos = target + Vec3((sin(yr) * cos(pr)).toFloat(), sin(pr).toFloat(), (cos(yr) * cos(pr)).toFloat()) * cam.distance
            fwd = (target - pos).normalized()
            right = (fwd cross Vec3.Y).normalized()
            up = (right cross fwd).normalized()
            focal = (height * 0.5f) / tan(Math.toRadians(cam.fovDeg / 2.0)).toFloat()
        }
        val cameraPos: Vec3 get() = pos
        fun depth(p: Vec3) = (p - pos) dot fwd
        fun project(p: Vec3): P2 {
            val d = p - pos
            val z = (d dot fwd).coerceAtLeast(0.1f)
            return P2(width / 2 + (d dot right) / z * focal, height * 0.52f - (d dot up) / z * focal)
        }
        fun scale(p: Vec3, r: Float) = r * focal / depth(p).coerceAtLeast(0.1f)
        fun dir2(v: Vec3): P2 { val x = v dot right; val y = -(v dot up); val l = kotlin.math.sqrt(x * x + y * y).coerceAtLeast(1e-4f); return P2(x / l, y / l) }
        val viewDir: Vec3 get() = fwd

        /**
         * Column-major OpenGL view-projection matrix equivalent to [project] (same focal length and the
         * principal point at 52 % of the height), with depth mapped from [near]..[far] metres.
         */
        fun viewProj(near: Float = 0.1f, far: Float = 30f): FloatArray {
            val sx = 2f * focal / width; val sy = 2f * focal / height
            val a = (far + near) / (far - near); val b = -2f * far * near / (far - near)
            val rows = arrayOf(
                floatArrayOf(right.x * sx, right.y * sx, right.z * sx, -(right dot pos) * sx),
                floatArrayOf(up.x * sy - fwd.x * 0.04f, up.y * sy - fwd.y * 0.04f, up.z * sy - fwd.z * 0.04f, -(up dot pos) * sy + (fwd dot pos) * 0.04f),
                floatArrayOf(fwd.x * a, fwd.y * a, fwd.z * a, -(fwd dot pos) * a + b),
                floatArrayOf(fwd.x, fwd.y, fwd.z, -(fwd dot pos)),
            )
            return FloatArray(16) { i -> rows[i % 4][i / 4] }
        }
    }

    /**
     * Returns [base] with distance and target height chosen so the whole motion (all phases, head, kettlebells)
     * fills about [fill] of the viewport: the athlete is as large as possible without leaving the frame.
     */
    fun fitCamera(motion: Motion, base: Camera, width: Float, height: Float, kbKg: Int = 16, fill: Float = 0.86f): Camera {
        if (width < 1f || height < 1f) return base
        val pts = ArrayList<Vec3>(400)
        for (k in 0 until 12) {
            val f = motion.frameAt(k / 12f, kbKg)
            pts += f.joints.values
            pts += f[Joint.HEAD] + (f[Joint.HEAD] - f[Joint.NECK]).normalized() * 0.12f
            for (kb in f.kettlebells) { pts += kb.center + Vec3(0f, -kb.radius, 0f); pts += kb.handle + Vec3(0f, 0.03f, 0f) }
        }
        val minY = minOf(0f, pts.minOf { it.y }); val maxY = pts.maxOf { it.y }
        var cam = base.copy(targetY = (minY + maxY) / 2f)
        repeat(3) {
            val pr = Projector(cam, width, height)
            val p2 = pts.map { pr.project(it) }
            val w = p2.maxOf { it.x } - p2.minOf { it.x } + 1f
            val h = p2.maxOf { it.y } - p2.minOf { it.y } + 1f
            val k = minOf(fill * height / h, 0.9f * width / w)
            val d = (cam.distance / k).coerceIn(1.6f, 8f)
            // re-centre vertically: screen centre offset converted to metres at the target distance
            val centerPx = (p2.maxOf { it.y } + p2.minOf { it.y }) / 2f
            val focal = (height * 0.5f) / tan(Math.toRadians(cam.fovDeg / 2.0)).toFloat()
            val dy = (centerPx - height * 0.52f) / focal * cam.distance
            cam = cam.copy(distance = d, targetY = cam.targetY - dy)
        }
        return cam
    }

    fun build(frame: BodyFrame, cam: Camera, width: Float, height: Float, highlighted: Set<Muscle>, pulse: Float = 1f): List<Prim> {
        val pr = Projector(cam, width, height)
        val out = ArrayList<Prim>(80)
        val light2 = pr.dir2(LIGHT)

        // floor shadow under the pelvis
        val pel = frame[Joint.PELVIS]
        val sc = Vec3(pel.x, 0f, pel.z)
        val s1 = pr.project(sc); val s2 = pr.project(sc + Vec3(0.45f, 0f, 0f)); val s3 = pr.project(sc + Vec3(0f, 0f, 0.3f))
        out += ShadowPrim(s1, abs(s2.x - s1.x).coerceAtLeast(abs(s3.x - s1.x)) + 10f, abs(s3.y - s1.y).coerceAtLeast(6f) + 4f, Float.MAX_VALUE)

        val partDepth = HashMap<String, Float>()
        for (seg in Mannequin.segments(frame)) {
            val mid = Vec3.lerp(seg.a, seg.b, 0.5f)
            val depth = pr.depth(mid)
            partDepth[seg.name] = depth
            val xy = Mannequin.outline(pr, seg.a, seg.b, seg.front, seg.side, seg.sections)
            val r = pr.scale(mid, seg.sections.maxOf { it.hs })
            out += poly(xy, pr.project(seg.a), pr.project(seg.b), r, light2, depth, seg.tone, shadeFor(seg.b - seg.a, pr.viewDir), pr.scale(mid, 0.0032f))
        }
        for (left in listOf(false, true)) {
            val c3 = Mannequin.deltCenter(frame, left)
            val c = pr.project(c3); val r = pr.scale(c3, Mannequin.DELT_R)
            val depth = pr.depth(c3) - 0.02f
            partDepth[if (left) "l_delt" else "r_delt"] = depth
            out += PolyPrim(Mannequin.circle(c, r), depth, Surface.SKIN, 0.85f,
                P2(c.x + light2.x * r, c.y + light2.y * r), P2(c.x - light2.x * r, c.y - light2.y * r), pr.scale(c3, 0.0032f))
        }

        for (patch in BodyModel.patches(frame)) {
            val mid = Vec3.lerp(patch.a, patch.b, 0.5f)
            val facing = patch.normal dot (pr.cameraPos - mid).normalized()
            val hl = if (patch.muscle in highlighted) pulse else 0f
            // working muscles stay visible at grazing angles (e.g. glutes in a side view)
            if (facing < (if (patch.muscle in highlighted) -0.35f else 0.12f)) continue
            val base = partDepth[patch.part] ?: pr.depth(mid)
            val dir = (patch.b - patch.a).normalized()
            val across = (patch.normal cross dir).normalized()
            val r0 = patch.r0 * 0.92f; val r1 = patch.r1 * 0.92f
            val secs = (if (patch.muscle == Muscle.ABS) BLOCK else BELLY).map { (t, k) -> val w = (r0 + (r1 - r0) * t) * k; Section(t, 0f, w * (if (hl > 0f) 0.8f else 0.35f), w) }
            val xy = Mannequin.outline(pr, patch.a, patch.b, patch.normal, across, secs)
            val rr = pr.scale(mid, (r0 + r1) / 2)
            out += poly(xy, pr.project(patch.a), pr.project(patch.b), rr, light2, base - 0.001f - kotlin.math.abs(facing) * 0.01f - (if (hl > 0f) 0.002f else 0f), Surface.MUSCLE,
                ((facing - 0.12f) / 0.88f).coerceIn(0.15f, 1f), pr.scale(mid, 0.0022f), hl, patch.muscle)
        }

        for (kb in frame.kettlebells) {
            val c = pr.project(kb.center)
            val r = pr.scale(kb.center, kb.radius)
            val handleTop = pr.project(kb.handle + (kb.handle - kb.center).normalized() * 0.015f)
            out += BellPrim(c, r, handleTop, r * 0.62f, (r * 0.2f).coerceAtLeast(2f), pr.depth(kb.center), light2)
        }
        return out.sortedByDescending { it.depth }
    }

    /** Muscle belly width profile along its length. */
    private val BLOCK = listOf(0f to 0.8f, 0.2f to 1f, 0.8f to 1f, 1f to 0.8f)
    private val BELLY = listOf(0f to 0.3f, 0.18f to 0.78f, 0.5f to 1f, 0.82f to 0.78f, 1f to 0.3f)

    private fun poly(xy: FloatArray, a: P2, b: P2, r: Float, light2: P2, depth: Float, surface: Surface, shade: Float, line: Float,
                     highlight: Float = 0f, muscle: Muscle? = null): PolyPrim {
        var nx = -(b.y - a.y); var ny = b.x - a.x
        val l = kotlin.math.sqrt(nx * nx + ny * ny)
        if (l < 1e-3f) { nx = -light2.x; ny = -light2.y } else { nx /= l; ny /= l }
        if (nx * light2.x + ny * light2.y < 0) { nx = -nx; ny = -ny }
        val mx = (a.x + b.x) / 2; val my = (a.y + b.y) / 2
        return PolyPrim(xy, depth, surface, shade, P2(mx + nx * r, my + ny * r), P2(mx - nx * r, my - ny * r), line, highlight, muscle)
    }

    private fun shadeFor(axis: Vec3, view: Vec3): Float {
        val n = axis.normalized()
        // lambert term of the side of the capsule that faces the light
        val perpLight = (LIGHT - n * (LIGHT dot n)).length
        return (0.35f + 0.65f * perpLight).coerceIn(0f, 1f) * (0.9f + 0.1f * abs(n dot view))
    }

    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
}
