package com.volyarx.fitness.ui.trainer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import com.volyarx.fitness.core.model.Muscle
import com.volyarx.fitness.engine.trainer.BellPrim
import com.volyarx.fitness.engine.trainer.Camera
import com.volyarx.fitness.engine.trainer.CapsulePrim
import com.volyarx.fitness.engine.trainer.Motion
import com.volyarx.fitness.engine.trainer.MotionLibrary
import com.volyarx.fitness.engine.trainer.Prim
import com.volyarx.fitness.engine.trainer.SceneBuilder
import com.volyarx.fitness.engine.trainer.ShadowPrim
import com.volyarx.fitness.engine.trainer.SpherePrim
import com.volyarx.fitness.engine.trainer.Tone
import com.volyarx.fitness.ui.theme.VX
import kotlin.math.atan2
import kotlin.math.sin
import kotlin.math.sqrt

/** Set to false (e.g. in screenshot tests) to render the trainer as a still frame. */
val LocalTrainerAnimation = androidx.compose.runtime.staticCompositionLocalOf { true }

/** Caches mirrored variants so left-side sets don't allocate a new motion every frame. */
object Motions {
    private val mirrored = HashMap<String, Motion>()
    fun forAsset(asset: String?, leftSide: Boolean = false): Motion? {
        val m = MotionLibrary.forAsset(asset) ?: return null
        return if (leftSide && m.unilateral) mirrored.getOrPut(m.id) { m.mirrored() } else m
    }
}

/**
 * Real-time procedural 3D trainer drawn on a Compose Canvas from the shared [SceneBuilder] primitives.
 * @param playing animate the loop; when false the motion freezes at the current phase.
 * @param speed playback speed multiplier.
 * @param rotatable drag horizontally to orbit the camera, vertically to tilt.
 */
@Composable
fun TrainerView(
    motion: Motion?,
    modifier: Modifier = Modifier,
    playing: Boolean = true,
    speed: Float = 1f,
    highlighted: Set<Muscle> = emptySet(),
    kbKg: Int = 16,
    rotatable: Boolean = false,
    background: Boolean = true,
    fixedPhase: Float? = null,
    /** Camera distance in metres; smaller values zoom in (thumbnails). */
    distance: Float = 4.0f,
) {
    if (motion == null) { Box(modifier); return }
    val animationsOn = LocalTrainerAnimation.current
    @Suppress("NAME_SHADOWING") val fixedPhase = fixedPhase ?: if (animationsOn) null else 0.3f
    var phase by remember(motion.id) { mutableFloatStateOf(fixedPhase ?: 0f) }
    var time by remember { mutableLongStateOf(0L) }
    var yawOffset by remember { mutableFloatStateOf(0f) }
    var pitchOffset by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(motion.id, playing, speed, fixedPhase) {
        if (fixedPhase != null) { phase = fixedPhase; return@LaunchedEffect }
        if (!playing) return@LaunchedEffect
        var last = withFrameMillis { it }
        while (true) {
            val now = withFrameMillis { it }
            val dt = (now - last).coerceIn(0, 100)
            last = now
            phase = (phase + dt * speed / motion.cycleMs) % 1f
            time += dt
        }
    }
    val frame = remember(motion.id, phase, kbKg) { motion.frameAt(phase, kbKg) }
    val pulse = if (highlighted.isEmpty()) 0f else 0.65f + 0.35f * sin(time / 260.0).toFloat()
    val gestures = if (rotatable) Modifier.pointerInput(motion.id) {
        detectDragGestures { _, drag ->
            yawOffset = (yawOffset - drag.x * 0.4f) % 360f
            pitchOffset = (pitchOffset + drag.y * 0.2f).coerceIn(-5f, 45f)
        }
    } else Modifier
    Canvas(modifier.then(gestures)) {
        if (background) drawRect(Brush.verticalGradient(listOf(VX.Surface, VX.Black)))
        val cam = Camera(distance = distance, yaw = motion.camera.yaw + yawOffset, pitch = (motion.camera.pitch + pitchOffset).coerceIn(-5f, 50f))
        // Fit the 1.8 m figure into the shortest side; SceneBuilder works in a square-ish viewport.
        val prims = SceneBuilder.build(frame, cam, size.width, size.height, highlighted, pulse)
        for (p in prims) drawPrim(p)
    }
}

private fun toneColors(t: Tone, shade: Float): Pair<Color, Color> {
    val base = when (t) { Tone.BODY -> 0x4A505A; Tone.BODY_DARK -> 0x30343B; Tone.MUSCLE -> 0x5A616C; Tone.HEAD -> 0x4E545E; Tone.VISOR -> 0x0E1012 }
    fun sc(k: Float): Color {
        val r = ((base shr 16 and 0xFF) * k).toInt().coerceIn(0, 255)
        val g = ((base shr 8 and 0xFF) * k).toInt().coerceIn(0, 255)
        val b = ((base and 0xFF) * k).toInt().coerceIn(0, 255)
        return Color(r, g, b)
    }
    return sc(0.75f + shade * 0.9f) to sc(0.35f + shade * 0.2f)
}

private fun capsulePath(ax: Float, ay: Float, bx: Float, by: Float, ra: Float, rb: Float): Path {
    val path = Path()
    val dx = bx - ax; val dy = by - ay
    val len = sqrt(dx * dx + dy * dy)
    if (len < 1e-3f) { path.addOval(androidx.compose.ui.geometry.Rect(ax - ra, ay - ra, ax + ra, ay + ra)); return path }
    val ang = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
    val nx = -dy / len; val ny = dx / len
    path.moveTo(ax + nx * ra, ay + ny * ra)
    path.lineTo(bx + nx * rb, by + ny * rb)
    path.arcTo(androidx.compose.ui.geometry.Rect(bx - rb, by - rb, bx + rb, by + rb), ang + 90f, -180f, false)
    path.lineTo(ax - nx * ra, ay - ny * ra)
    path.arcTo(androidx.compose.ui.geometry.Rect(ax - ra, ay - ra, ax + ra, ay + ra), ang - 90f, -180f, false)
    path.close()
    return path
}

private fun DrawScope.drawPrim(p: Prim) {
    when (p) {
        is ShadowPrim -> {
            if (p.rx < 1f) return
            drawOval(
                Brush.radialGradient(listOf(Color(0x96000000), Color.Transparent), center = Offset(p.c.x, p.c.y), radius = p.rx),
                topLeft = Offset(p.c.x - p.rx, p.c.y - p.ry), size = Size(p.rx * 2, p.ry * 2),
            )
        }
        is CapsulePrim -> {
            val path = capsulePath(p.a.x, p.a.y, p.b.x, p.b.y, p.ra, p.rb)
            val (lit, dark) = toneColors(p.tone, p.shade)
            val nx = -(p.b.y - p.a.y); val ny = p.b.x - p.a.x
            val l = sqrt(nx * nx + ny * ny).coerceAtLeast(1e-3f)
            val sgn = if ((nx * p.lightDir.x + ny * p.lightDir.y) < 0) 1f else -1f
            val mx = (p.a.x + p.b.x) / 2; val my = (p.a.y + p.b.y) / 2; val r = (p.ra + p.rb) / 2
            val start = Offset(mx + sgn * nx / l * r, my + sgn * ny / l * r)
            val end = Offset(mx - sgn * nx / l * r, my - sgn * ny / l * r)
            when (p.tone) {
                Tone.VISOR -> {
                    drawPath(path, Color(0xFF0B0C0E))
                    drawPath(path, VX.Lime.copy(alpha = 0.8f), style = Stroke(width = 1.2f * density / 2f + 0.6f))
                }
                Tone.MUSCLE -> {
                    val a = (0.24f + 0.47f * p.shade).coerceIn(0f, 1f)
                    drawPath(path, Brush.linearGradient(listOf(lit.copy(alpha = a), dark.copy(alpha = a / 2)), start, end))
                    if (p.highlight > 0f) drawPath(path, VX.Lime.copy(alpha = (0.67f * p.highlight).coerceIn(0f, 1f)))
                }
                else -> drawPath(path, Brush.linearGradient(listOf(lit, dark), start, end))
            }
        }
        is SpherePrim -> {
            val (lit, dark) = toneColors(p.tone, p.shade)
            drawCircle(
                Brush.radialGradient(listOf(lit, dark), center = Offset(p.c.x + p.lightDir.x * p.r * 0.4f, p.c.y + p.lightDir.y * p.r * 0.4f - p.r * 0.3f), radius = p.r * 1.3f),
                radius = p.r, center = Offset(p.c.x, p.c.y),
            )
        }
        is BellPrim -> {
            val dxh = p.handleTop.x - p.c.x; val dyh = p.handleTop.y - p.c.y
            val ang = Math.toDegrees(atan2(dyh.toDouble(), dxh.toDouble())).toFloat()
            val dist = sqrt(dxh * dxh + dyh * dyh)
            val hx = p.c.x + dxh * 0.55f; val hy = p.c.y + dyh * 0.55f
            val rr = dist * 0.5f
            rotate(ang + 90f, Offset(hx, hy)) {
                drawArc(Color(0xFF2A2D33), 180f, 180f, false, Offset(hx - p.handleHalfWidth, hy - rr), Size(p.handleHalfWidth * 2, rr * 2),
                    style = Stroke(width = p.stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
            }
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFF707680), Color(0xFF24272C), Color(0xFF0C0D10)), center = Offset(p.c.x - p.r * 0.35f, p.c.y - p.r * 0.4f), radius = p.r * 1.4f),
                radius = p.r, center = Offset(p.c.x, p.c.y),
            )
        }
    }
}
