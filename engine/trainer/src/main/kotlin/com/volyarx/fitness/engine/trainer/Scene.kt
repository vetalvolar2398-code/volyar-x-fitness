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

/** Tapered capsule. [shade] 0..1 = light intensity on the lit side; [tone] identifies the material. */
data class CapsulePrim(
    val a: P2, val b: P2, val ra: Float, val rb: Float, override val depth: Float,
    val tone: Tone, val shade: Float, val lightDir: P2, val highlight: Float = 0f, val muscle: Muscle? = null,
) : Prim

data class SpherePrim(val c: P2, val r: Float, override val depth: Float, val tone: Tone, val shade: Float, val lightDir: P2, val highlight: Float = 0f) : Prim

/** Kettlebell: bell sphere + handle arc. */
data class BellPrim(val c: P2, val r: Float, val handleTop: P2, val handleHalfWidth: Float, val stroke: Float, override val depth: Float, val lightDir: P2) : Prim

data class ShadowPrim(val c: P2, val rx: Float, val ry: Float, override val depth: Float) : Prim

enum class Tone { BODY, BODY_DARK, MUSCLE, HEAD, VISOR }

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
        for (part in BodyModel.parts) {
            val a = frame[part.from]; val b = frame[part.to]
            val mid = Vec3.lerp(a, b, 0.5f)
            val depth = pr.depth(mid)
            partDepth[part.name] = depth
            val axis = (b - a)
            val shade = shadeFor(axis, pr.viewDir)
            if (part.from == part.to) {
                val tone = if (part.name == "head") Tone.HEAD else Tone.BODY
                out += SpherePrim(pr.project(a), pr.scale(a, part.r0), depth, tone, shade, light2)
                continue
            }
            var ra = part.r0; var rb = part.r1
            if (part.flatten) {
                // torso is wider than deep: effective radius depends on how the shoulders face the camera
                val k = abs(frame.trunkLateral dot pr.viewDir)
                ra = lerp(part.r0, 0.12f, k); rb = lerp(part.r1, 0.13f, k)
            }
            val tone = if (part.name.endsWith("foot") || part.name.endsWith("hand")) Tone.BODY_DARK else Tone.BODY
            out += CapsulePrim(pr.project(a), pr.project(b), pr.scale(a, ra), pr.scale(b, rb), depth, tone, shade, light2)
        }

        for (patch in BodyModel.patches(frame)) {
            val mid = Vec3.lerp(patch.a, patch.b, 0.5f)
            val facing = patch.normal dot (pr.cameraPos - mid).normalized()
            if (facing < 0.15f) continue
            val hl = if (patch.muscle in highlighted) pulse else 0f
            val base = partDepth[patch.part] ?: pr.depth(mid)
            out += CapsulePrim(pr.project(patch.a), pr.project(patch.b), pr.scale(patch.a, patch.r0), pr.scale(patch.b, patch.r1),
                base - 0.001f - facing * 0.01f, Tone.MUSCLE, (facing - 0.15f) / 0.85f, light2, hl, patch.muscle)
        }

        // visor across the eyes: shows where the trainer looks (neutral, featureless face)
        run {
            val head = frame[Joint.HEAD]
            val faceFwd = (frame.trunkForward - frame.trunkUp * 0.1f).normalized()
            val c = head + faceFwd * 0.075f + frame.trunkUp * 0.01f
            val facing = faceFwd dot (pr.cameraPos - c).normalized()
            if (facing > 0.05f) {
                val a = c + frame.trunkLateral * 0.05f; val b = c - frame.trunkLateral * 0.05f
                out += CapsulePrim(pr.project(a), pr.project(b), pr.scale(a, 0.022f), pr.scale(b, 0.022f),
                    (partDepth["head"] ?: pr.depth(head)) - 0.02f, Tone.VISOR, facing, light2)
            }
        }

        for (kb in frame.kettlebells) {
            val c = pr.project(kb.center)
            val r = pr.scale(kb.center, kb.radius)
            val handleTop = pr.project(kb.handle + (kb.handle - kb.center).normalized() * 0.015f)
            out += BellPrim(c, r, handleTop, r * 0.62f, (r * 0.2f).coerceAtLeast(2f), pr.depth(kb.center), light2)
        }
        return out.sortedByDescending { it.depth }
    }

    private fun shadeFor(axis: Vec3, view: Vec3): Float {
        val n = axis.normalized()
        // lambert term of the side of the capsule that faces the light
        val perpLight = (LIGHT - n * (LIGHT dot n)).length
        return (0.35f + 0.65f * perpLight).coerceIn(0f, 1f) * (0.9f + 0.1f * abs(n dot view))
    }

    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
}
