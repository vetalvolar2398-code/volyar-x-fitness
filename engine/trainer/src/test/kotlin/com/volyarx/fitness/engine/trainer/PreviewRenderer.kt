package com.volyarx.fitness.engine.trainer

import com.volyarx.fitness.core.model.Muscle
import java.awt.BasicStroke
import java.awt.Color
import java.awt.GradientPaint
import java.awt.Graphics2D
import java.awt.RadialGradientPaint
import java.awt.RenderingHints
import java.awt.geom.Arc2D
import java.awt.geom.Ellipse2D
import java.awt.geom.Path2D
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Offline Java2D renderer of the same scene primitives the app draws. Used to produce contact sheets for
 * visual review and frame sequences for MP4 export (tools/render_previews.sh).
 */
object PreviewRenderer {
    private val BG_TOP = Color(0x20, 0x24, 0x2A); private val BG_BOTTOM = Color(0x08, 0x09, 0x0B)
    private val LIME = Color(0xB6, 0xFA, 0x43)

    fun render(m: Motion, phase: Float, w: Int, h: Int, cam: Camera, highlighted: Set<Muscle> = emptySet(), label: String? = null): BufferedImage {
        val img = BufferedImage(w, h, BufferedImage.TYPE_INT_RGB)
        val g = img.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.paint = GradientPaint(0f, 0f, BG_TOP, 0f, h.toFloat(), BG_BOTTOM)
        g.fillRect(0, 0, w, h)
        val prims = SceneBuilder.build(m.frameAt(phase), cam, w.toFloat(), h.toFloat(), highlighted)
        for (p in prims) draw(g, p)
        if (label != null) { g.color = Color(0x9C, 0xA3, 0xAF); g.drawString(label, 8, 16) }
        g.dispose()
        return img
    }

    private fun tone(t: Tone, shade: Float): Pair<Color, Color> {
        val base = when (t) { Tone.BODY -> 0x4A505A; Tone.BODY_DARK -> 0x30343B; Tone.MUSCLE -> 0x5A616C; Tone.HEAD -> 0x4E545E; Tone.VISOR -> 0x0E1012 }
        val c = Color(base)
        fun sc(k: Float) = Color((c.red * k).toInt().coerceIn(0, 255), (c.green * k).toInt().coerceIn(0, 255), (c.blue * k).toInt().coerceIn(0, 255))
        return sc(0.75f + shade * 0.9f) to sc(0.35f + shade * 0.2f)
    }

    private fun draw(g: Graphics2D, p: Prim) {
        when (p) {
            is ShadowPrim -> {
                g.paint = RadialGradientPaint(p.c.x, p.c.y, p.rx.coerceAtLeast(1f), floatArrayOf(0f, 1f), arrayOf(Color(0, 0, 0, 150), Color(0, 0, 0, 0)))
                g.fill(Ellipse2D.Float(p.c.x - p.rx, p.c.y - p.ry, p.rx * 2, p.ry * 2))
            }
            is CapsulePrim -> {
                val path = capsule(p.a, p.b, p.ra, p.rb)
                val (lit, dark) = tone(p.tone, p.shade)
                val nx = -(p.b.y - p.a.y); val ny = p.b.x - p.a.x
                val l = sqrt(nx * nx + ny * ny).coerceAtLeast(1e-3f)
                val sgn = if ((nx * p.lightDir.x + ny * p.lightDir.y) < 0) 1f else -1f
                val mx = (p.a.x + p.b.x) / 2; val my = (p.a.y + p.b.y) / 2; val r = (p.ra + p.rb) / 2
                if (p.tone == Tone.VISOR) {
                    g.color = Color(0x0B, 0x0C, 0x0E); g.fill(path)
                    g.stroke = BasicStroke(1.2f); g.color = Color(LIME.red, LIME.green, LIME.blue, 200); g.draw(path)
                } else if (p.tone == Tone.MUSCLE) {
                    val alpha = (60 + 120 * p.shade).toInt().coerceIn(0, 255)
                    g.paint = GradientPaint(mx + sgn * nx / l * r, my + sgn * ny / l * r, Color(lit.red, lit.green, lit.blue, alpha),
                        mx - sgn * nx / l * r, my - sgn * ny / l * r, Color(dark.red, dark.green, dark.blue, alpha / 2))
                    g.fill(path)
                    if (p.highlight > 0f) {
                        g.color = Color(LIME.red, LIME.green, LIME.blue, (170 * p.highlight).toInt().coerceIn(0, 255))
                        g.fill(path)
                    }
                } else {
                    g.paint = GradientPaint(mx + sgn * nx / l * r, my + sgn * ny / l * r, lit, mx - sgn * nx / l * r, my - sgn * ny / l * r, dark)
                    g.fill(path)
                }
            }
            is SpherePrim -> {
                val (lit, dark) = tone(p.tone, p.shade)
                g.paint = RadialGradientPaint(p.c.x - p.lightDir.x * -p.r * 0.4f, p.c.y + p.lightDir.y * p.r * 0.4f - p.r * 0.3f, p.r * 1.3f, floatArrayOf(0f, 1f), arrayOf(lit, dark))
                g.fill(Ellipse2D.Float(p.c.x - p.r, p.c.y - p.r, p.r * 2, p.r * 2))
            }
            is BellPrim -> {
                val ang = atan2((p.handleTop.y - p.c.y).toDouble(), (p.handleTop.x - p.c.x).toDouble())
                val dist = sqrt((p.handleTop.x - p.c.x) * (p.handleTop.x - p.c.x) + (p.handleTop.y - p.c.y) * (p.handleTop.y - p.c.y))
                // handle: arc around the handle top
                g.stroke = BasicStroke(p.stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
                g.color = Color(0x2A, 0x2D, 0x33)
                val hx = p.c.x + cos(ang).toFloat() * (dist * 0.55f); val hy = p.c.y + sin(ang).toFloat() * (dist * 0.55f)
                val rr = dist * 0.5f
                val arc = Arc2D.Float(hx - p.handleHalfWidth, hy - rr, p.handleHalfWidth * 2, rr * 2, 0f, 360f, Arc2D.OPEN)
                val tx = g.transform
                g.rotate(ang + Math.PI / 2, hx.toDouble(), hy.toDouble())
                g.draw(Arc2D.Float(hx - p.handleHalfWidth, hy - rr, p.handleHalfWidth * 2, rr * 2, 0f, 180f, Arc2D.OPEN))
                g.transform = tx
                @Suppress("UNUSED_VARIABLE") val unused = arc
                g.paint = RadialGradientPaint(p.c.x - p.r * 0.35f, p.c.y - p.r * 0.4f, p.r * 1.4f, floatArrayOf(0f, 0.5f, 1f),
                    arrayOf(Color(0x70, 0x76, 0x80), Color(0x24, 0x27, 0x2C), Color(0x0C, 0x0D, 0x10)))
                g.fill(Ellipse2D.Float(p.c.x - p.r, p.c.y - p.r, p.r * 2, p.r * 2))
            }
        }
    }

    private fun capsule(a: P2, b: P2, ra: Float, rb: Float): Path2D.Float {
        val dx = b.x - a.x; val dy = b.y - a.y
        val len = sqrt(dx * dx + dy * dy)
        val path = Path2D.Float()
        if (len < 1e-3f) { path.append(Ellipse2D.Float(a.x - ra, a.y - ra, ra * 2, ra * 2), false); return path }
        val ang = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble()))
        val nx = -dy / len; val ny = dx / len
        path.moveTo(a.x + nx * ra, a.y + ny * ra)
        path.lineTo(b.x + nx * rb, b.y + ny * rb)
        path.append(Arc2D.Float(b.x - rb, b.y - rb, rb * 2, rb * 2, (-ang - 90).toFloat(), 180f, Arc2D.OPEN), true)
        path.lineTo(a.x - nx * ra, a.y - ny * ra)
        path.append(Arc2D.Float(a.x - ra, a.y - ra, ra * 2, ra * 2, (-ang + 90).toFloat(), 180f, Arc2D.OPEN), true)
        path.closePath()
        return path
    }

    /** Contact sheet: rows = motions, columns = phases. */
    fun contactSheet(motions: List<Motion>, phases: List<Float>, cell: Int, cam: (Motion) -> Camera, file: File) {
        val img = BufferedImage(cell * phases.size, cell * motions.size, BufferedImage.TYPE_INT_RGB)
        val g = img.createGraphics()
        motions.forEachIndexed { r, m -> phases.forEachIndexed { c, ph ->
            g.drawImage(render(m, ph, cell, cell, cam(m), label = if (c == 0) m.id else "%.2f".format(ph)), c * cell, r * cell, null)
        } }
        g.dispose()
        file.parentFile.mkdirs()
        ImageIO.write(img, "png", file)
    }
}
