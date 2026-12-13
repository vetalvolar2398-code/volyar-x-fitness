package com.volyarx.fitness.engine.trainer.avatar

import com.volyarx.fitness.engine.trainer.Camera
import com.volyarx.fitness.engine.trainer.Kettlebell
import com.volyarx.fitness.engine.trainer.SceneBuilder
import com.volyarx.fitness.engine.trainer.Vec3
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * Shared look of the avatar: light grey satin skin, key/fill/rim lights, green working muscles.
 * The OpenGL shader in the app implements exactly these formulas; the CPU renderer below uses them for
 * thumbnails, screenshot tests and offline previews.
 */
object AvatarLook {
    val KEY = Vec3(-0.45f, 0.8f, 0.55f).normalized()
    val FILL = Vec3(0.65f, 0.25f, 0.35f).normalized()
    val SKIN = floatArrayOf(0.80f, 0.815f, 0.84f)
    val IRON = floatArrayOf(0.16f, 0.17f, 0.19f)
    val LIME = floatArrayOf(0.714f, 0.98f, 0.263f)

    /** Returns linear-ish RGB 0..1 for one shaded point. [hl] 0..1 = highlight amount. */
    fun shade(n: Vec3, view: Vec3, ao: Float, hl: Float, base: FloatArray, out: FloatArray) {
        val dk = max(0f, n dot KEY)
        val df = max(0f, n dot FILL)
        val occl = 0.35f + 0.65f * ao
        val h = (KEY + view).normalized()
        val spec = max(0f, n dot h).pow(28f) * 0.16f * occl
        val rim = (1f - abs(n dot view)).pow(3f) * 0.22f
        val light = (0.30f + 0.78f * dk) * occl + 0.18f * df
        for (c in 0..2) {
            var v = base[c] * light + spec + rim * 0.9f
            if (hl > 0f) {
                val lit = LIME[c] * (0.45f + 0.75f * dk) * occl + LIME[c] * 0.18f
                v = v + (lit - v) * (0.88f * hl) + LIME[c] * 0.08f * hl
            }
            out[c] = v
        }
    }
}

/** Identity skinning: the mesh exactly as modelled. */
fun Avatar.restPose() = AvatarPose(FloatArray(bones.size * 16) { if (it % 16 in setOf(0, 5, 10, 15)) 1f else 0f }, emptyList())

/** CPU skinning + z-buffer rasteriser of the avatar (thumbnails, tests, previews). */
class AvatarRaster(private val avatar: Avatar) {
    private val retarget = AvatarRetargeter(avatar)

    /**
     * Renders one frame to ARGB pixels. [ss] = supersampling factor (anti-aliasing).
     * [background] false leaves the background transparent.
     */
    fun render(
        frame: com.volyarx.fitness.engine.trainer.BodyFrame, cam: Camera, width: Int, height: Int,
        highlightMask: Int = 0, pulse: Float = 1f, background: Boolean = true, ss: Int = 2,
        /** Debug: paint every muscle zone in its own colour. */
        zonePalette: Boolean = false,
        /** Use this pose instead of retargeting [frame] (e.g. the rest pose). */
        poseOverride: AvatarPose? = null,
    ): IntArray {
        val w = width * ss; val h = height * ss
        val pose = poseOverride ?: retarget.pose(frame)
        val pr = SceneBuilder.Projector(cam, w.toFloat(), h.toFloat())
        val color = FloatArray(w * h * 3)
        val alpha = FloatArray(w * h)
        val zbuf = FloatArray(w * h) { Float.MAX_VALUE }
        if (background) for (y in 0 until h) {
            val t = y / (h - 1f)
            for (x in 0 until w) { val i = (y * w + x) * 3; color[i] = lerp(0.125f, 0.03f, t); color[i + 1] = lerp(0.141f, 0.035f, t); color[i + 2] = lerp(0.165f, 0.043f, t); alpha[y * w + x] = 1f }
        }
        shadow(frame, pr, w, h, color, alpha)

        // ---- skin vertices
        val nv = avatar.vertexCount
        val sx = FloatArray(nv); val sy = FloatArray(nv); val sz = FloatArray(nv)
        val rgb = FloatArray(nv * 3)
        val m = pose.matrices
        val tmp = FloatArray(3)
        val camPos = pr.cameraPos
        for (v in 0 until nv) {
            var px = 0f; var py = 0f; var pz = 0f; var nx = 0f; var ny = 0f; var nz = 0f
            val ox = avatar.positions[v * 3]; val oy = avatar.positions[v * 3 + 1]; val oz = avatar.positions[v * 3 + 2]
            val qx = avatar.normals[v * 3]; val qy = avatar.normals[v * 3 + 1]; val qz = avatar.normals[v * 3 + 2]
            for (k in 0..3) {
                val wt = avatar.weights[v * 4 + k]
                if (wt <= 0f) continue
                val b = (avatar.joints[v * 4 + k].toInt() and 0xFF) * 16
                px += wt * (m[b] * ox + m[b + 4] * oy + m[b + 8] * oz + m[b + 12])
                py += wt * (m[b + 1] * ox + m[b + 5] * oy + m[b + 9] * oz + m[b + 13])
                pz += wt * (m[b + 2] * ox + m[b + 6] * oy + m[b + 10] * oz + m[b + 14])
                nx += wt * (m[b] * qx + m[b + 4] * qy + m[b + 8] * qz)
                ny += wt * (m[b + 1] * qx + m[b + 5] * qy + m[b + 9] * qz)
                nz += wt * (m[b + 2] * qx + m[b + 6] * qy + m[b + 10] * qz)
            }
            val p = Vec3(px, py, pz)
            val s = pr.project(p)
            sx[v] = s.x; sy[v] = s.y; sz[v] = pr.depth(p)
            val n = Vec3(nx, ny, nz).normalized()
            val mu = avatar.muscle[v].toInt()
            val hl = if (mu >= 0 && (highlightMask shr mu) and 1 == 1) avatar.strength[v] * pulse else 0f
            val base = if (zonePalette && mu >= 0) PALETTE[mu % PALETTE.size] else AvatarLook.SKIN
            AvatarLook.shade(n, (camPos - p).normalized(), avatar.ao[v], hl, base, tmp)
            rgb[v * 3] = tmp[0]; rgb[v * 3 + 1] = tmp[1]; rgb[v * 3 + 2] = tmp[2]
        }
        val idx = avatar.indices
        for (t in 0 until idx.size / 3) raster(idx[t * 3], idx[t * 3 + 1], idx[t * 3 + 2], sx, sy, sz, rgb, w, h, color, alpha, zbuf)

        // ---- kettlebells
        for (kb in pose.kettlebells) drawBell(kb, pr, camPos, w, h, color, alpha, zbuf)

        // ---- resolve supersampling
        val out = IntArray(width * height)
        val inv = 1f / (ss * ss)
        for (y in 0 until height) for (x in 0 until width) {
            var r = 0f; var g = 0f; var b = 0f; var a = 0f
            for (dy in 0 until ss) for (dx in 0 until ss) {
                val i = (y * ss + dy) * w + x * ss + dx
                r += color[i * 3]; g += color[i * 3 + 1]; b += color[i * 3 + 2]; a += alpha[i]
            }
            a *= inv
            val k = if (a > 0f) inv / a else 0f
            out[y * width + x] = (to8(a) shl 24) or (to8(gamma(r * k)) shl 16) or (to8(gamma(g * k)) shl 8) or to8(gamma(b * k))
        }
        return out
    }

    private fun raster(a: Int, b: Int, c: Int, sx: FloatArray, sy: FloatArray, sz: FloatArray, rgb: FloatArray,
                       w: Int, h: Int, color: FloatArray, alpha: FloatArray, zbuf: FloatArray) {
        val x0 = sx[a]; val y0 = sy[a]; val x1 = sx[b]; val y1 = sy[b]; val x2 = sx[c]; val y2 = sy[c]
        val area = (x1 - x0) * (y2 - y0) - (x2 - x0) * (y1 - y0)
        if (abs(area) < 1e-6f) return
        val minX = max(0, min(x0, min(x1, x2)).toInt()); val maxX = min(w - 1, max(x0, max(x1, x2)).toInt() + 1)
        val minY = max(0, min(y0, min(y1, y2)).toInt()); val maxY = min(h - 1, max(y0, max(y1, y2)).toInt() + 1)
        val inv = 1f / area
        for (y in minY..maxY) {
            val py = y + 0.5f
            for (x in minX..maxX) {
                val px = x + 0.5f
                val w0 = ((x1 - px) * (y2 - py) - (x2 - px) * (y1 - py)) * inv
                val w1 = ((x2 - px) * (y0 - py) - (x0 - px) * (y2 - py)) * inv
                val w2 = 1f - w0 - w1
                if (w0 < 0f || w1 < 0f || w2 < 0f) continue
                val z = w0 * sz[a] + w1 * sz[b] + w2 * sz[c]
                val i = y * w + x
                if (z >= zbuf[i]) continue
                zbuf[i] = z
                color[i * 3] = w0 * rgb[a * 3] + w1 * rgb[b * 3] + w2 * rgb[c * 3]
                color[i * 3 + 1] = w0 * rgb[a * 3 + 1] + w1 * rgb[b * 3 + 1] + w2 * rgb[c * 3 + 1]
                color[i * 3 + 2] = w0 * rgb[a * 3 + 2] + w1 * rgb[b * 3 + 2] + w2 * rgb[c * 3 + 2]
                alpha[i] = 1f
            }
        }
    }

    private fun drawBell(kb: Kettlebell, pr: SceneBuilder.Projector, camPos: Vec3, w: Int, h: Int, color: FloatArray, alpha: FloatArray, zbuf: FloatArray) {
        val mesh = KettlebellMesh.build(kb)
        val nv = mesh.positions.size / 3
        val sx = FloatArray(nv); val sy = FloatArray(nv); val sz = FloatArray(nv); val rgb = FloatArray(nv * 3)
        val tmp = FloatArray(3)
        for (v in 0 until nv) {
            val p = Vec3(mesh.positions[v * 3], mesh.positions[v * 3 + 1], mesh.positions[v * 3 + 2])
            val n = Vec3(mesh.normals[v * 3], mesh.normals[v * 3 + 1], mesh.normals[v * 3 + 2])
            val s = pr.project(p); sx[v] = s.x; sy[v] = s.y; sz[v] = pr.depth(p)
            AvatarLook.shade(n, (camPos - p).normalized(), 1f, 0f, AvatarLook.IRON, tmp)
            rgb[v * 3] = tmp[0] + 0.02f; rgb[v * 3 + 1] = tmp[1] + 0.02f; rgb[v * 3 + 2] = tmp[2] + 0.02f
        }
        for (t in 0 until mesh.indices.size / 3) raster(mesh.indices[t * 3], mesh.indices[t * 3 + 1], mesh.indices[t * 3 + 2], sx, sy, sz, rgb, w, h, color, alpha, zbuf)
    }

    private fun shadow(f: com.volyarx.fitness.engine.trainer.BodyFrame, pr: SceneBuilder.Projector, w: Int, h: Int, color: FloatArray, alpha: FloatArray) {
        val pel = f[com.volyarx.fitness.engine.trainer.Joint.PELVIS]
        val c3 = Vec3(pel.x, 0f, pel.z)
        val c = pr.project(c3)
        val rx = abs(pr.project(c3 + Vec3(0.5f, 0f, 0f)).x - c.x).coerceAtLeast(abs(pr.project(c3 + Vec3(0f, 0f, 0.5f)).x - c.x)) + 4f
        val ry = abs(pr.project(c3 + Vec3(0f, 0f, 0.35f)).y - c.y).coerceAtLeast(abs(pr.project(c3 + Vec3(0.35f, 0f, 0f)).y - c.y)).coerceAtLeast(rx * 0.12f) + 2f
        for (y in max(0, (c.y - ry).toInt()) until min(h, (c.y + ry).toInt() + 1)) for (x in max(0, (c.x - rx).toInt()) until min(w, (c.x + rx).toInt() + 1)) {
            val dx = (x - c.x) / rx; val dy = (y - c.y) / ry
            val d = dx * dx + dy * dy
            if (d >= 1f) continue
            val k = 0.6f * (1f - d) * (1f - d)
            val i = y * w + x
            for (ch in 0..2) color[i * 3 + ch] *= (1f - k)
            alpha[i] = max(alpha[i], k)
        }
    }

    private val PALETTE = arrayOf(
        floatArrayOf(0.9f, 0.2f, 0.2f), floatArrayOf(0.2f, 0.4f, 0.95f), floatArrayOf(0.95f, 0.6f, 0.1f), floatArrayOf(0.6f, 0.2f, 0.9f),
        floatArrayOf(0.1f, 0.8f, 0.8f), floatArrayOf(0.95f, 0.3f, 0.7f), floatArrayOf(0.5f, 0.35f, 0.15f), floatArrayOf(0.2f, 0.7f, 0.3f),
        floatArrayOf(0.95f, 0.95f, 0.2f), floatArrayOf(0.4f, 0.4f, 0.4f), floatArrayOf(0.9f, 0.45f, 0.45f), floatArrayOf(0.3f, 0.9f, 0.5f),
        floatArrayOf(0.5f, 0.6f, 0.95f), floatArrayOf(0.85f, 0.75f, 0.55f), floatArrayOf(0.1f, 0.3f, 0.5f), floatArrayOf(0.7f, 0.9f, 0.2f),
        floatArrayOf(0.55f, 0.1f, 0.25f), floatArrayOf(0.98f, 0.5f, 0.0f), floatArrayOf(0.0f, 0.55f, 0.55f),
    )

    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
    private fun gamma(v: Float) = v.coerceIn(0f, 1f)
    private fun to8(v: Float) = (v.coerceIn(0f, 1f) * 255f + 0.5f).toInt()
}

/** Procedural cast-iron kettlebell (body sphere with flat base + handle torus) in world space. */
class KettlebellMesh(val positions: FloatArray, val normals: FloatArray, val indices: IntArray) {
    companion object {
        fun build(kb: Kettlebell, seg: Int = 18, rings: Int = 12): KettlebellMesh {
            val up = (kb.handle - kb.center).normalized().let { if (it.length < 0.5f) Vec3.Y else it }
            val side = (if (abs(up.x) < 0.9f) Vec3.X else Vec3.Z).let { (it - up * (it dot up)).normalized() }
            val fwd = side cross up
            val pos = ArrayList<Float>(); val nrm = ArrayList<Float>(); val idx = ArrayList<Int>()
            fun vert(p: Vec3, n: Vec3) { pos += p.x; pos += p.y; pos += p.z; nrm += n.x; nrm += n.y; nrm += n.z }
            val r = kb.radius
            // bell body
            for (i in 0..rings) {
                val th = Math.PI * i / rings
                for (j in 0..seg) {
                    val ph = 2 * Math.PI * j / seg
                    val n = up * cos(th).toFloat() + (side * cos(ph).toFloat() + fwd * sin(ph).toFloat()) * sin(th).toFloat()
                    var p = kb.center + n * r
                    val flat = kb.center - up * (r * 0.86f)
                    if (((p - flat) dot up) < 0f) p = p - up * ((p - flat) dot up)
                    vert(p, n)
                }
            }
            for (i in 0 until rings) for (j in 0 until seg) {
                val a = i * (seg + 1) + j; val b = a + seg + 1
                idx += a; idx += b; idx += a + 1; idx += a + 1; idx += b; idx += b + 1
            }
            // handle: half torus above the bell
            val base = pos.size / 3
            val hc = kb.center + up * (r * 0.78f)
            val big = r * 0.62f; val small = (r * 0.13f).coerceAtLeast(0.012f)
            val hs = 14; val ts = 8
            for (i in 0..hs) {
                val a = Math.PI * i / hs
                val dir = side * cos(a).toFloat() + up * sin(a).toFloat()
                val c = hc + dir * big
                for (j in 0..ts) {
                    val b = 2 * Math.PI * j / ts
                    val n = dir * cos(b).toFloat() + fwd * sin(b).toFloat()
                    vert(c + n * small, n)
                }
            }
            for (i in 0 until hs) for (j in 0 until ts) {
                val a = base + i * (ts + 1) + j; val b = a + ts + 1
                idx += a; idx += b; idx += a + 1; idx += a + 1; idx += b; idx += b + 1
            }
            return KettlebellMesh(pos.toFloatArray(), nrm.toFloatArray(), idx.toIntArray())
        }
    }
}

