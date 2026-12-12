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
import androidx.compose.runtime.mutableStateOf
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
import com.volyarx.fitness.engine.trainer.Motion
import com.volyarx.fitness.engine.trainer.MotionLibrary
import com.volyarx.fitness.engine.trainer.Prim
import com.volyarx.fitness.engine.trainer.SceneBuilder
import com.volyarx.fitness.engine.trainer.ShadowPrim
import com.volyarx.fitness.engine.trainer.PolyPrim
import com.volyarx.fitness.engine.trainer.Surface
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
    /** Fraction of the view height the whole motion should fill (auto-framing). */
    fill: Float = 0.86f,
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
    var viewSize by remember { mutableStateOf(Size.Zero) }
    // Auto-framing: the whole motion (all phases) is fitted once per motion and view size, so the athlete is large
    // and never leaves the frame; orbiting keeps the same distance.
    val fitted = remember(motion.id, viewSize, kbKg, fill) {
        SceneBuilder.fitCamera(motion, Camera(motion.camera.yaw, motion.camera.pitch), viewSize.width, viewSize.height, kbKg, fill)
    }
    Canvas(modifier.then(gestures)) {
        if (size != viewSize) viewSize = size
        if (background) drawRect(Brush.verticalGradient(listOf(VX.Surface, VX.Black)))
        val cam = fitted.copy(yaw = motion.camera.yaw + yawOffset, pitch = (motion.camera.pitch + pitchOffset).coerceIn(-5f, 50f))
        val prims = SceneBuilder.build(frame, cam, size.width, size.height, highlighted, pulse)
        for (p in prims) drawPrim(p)
    }
}

/** Lit/dark colours of the light grey mannequin for a light intensity 0..1 (kept in sync with PreviewRenderer). */
private fun skin(surface: Surface, shade: Float): Pair<Color, Color> {
    val k = if (surface == Surface.SKIN_DARK) 0.86f else 1f
    fun g(v: Float) = Color(((0xC9 * v * k).toInt()).coerceIn(0, 255), ((0xCD * v * k).toInt()).coerceIn(0, 255), ((0xD3 * v * k).toInt()).coerceIn(0, 255))
    return g(0.86f + 0.16f * shade) to g(0.42f + 0.12f * shade)
}

private val Outline = Color(0xC81C1F24)
private val HlLit = Color(0xFFD4FF7A)
private val HlDark = Color(0xFF7FC81E)
private val HlEdge = Color(0xFFE6FFA8)

private fun polyPath(xy: FloatArray): Path {
    val path = Path()
    path.moveTo(xy[0], xy[1])
    var i = 2
    while (i < xy.size) { path.lineTo(xy[i], xy[i + 1]); i += 2 }
    path.close()
    return path
}

private fun DrawScope.drawPrim(p: Prim) {
    when (p) {
        is ShadowPrim -> {
            if (p.rx < 1f) return
            drawOval(
                Brush.radialGradient(listOf(Color(0xAA000000), Color.Transparent), center = Offset(p.c.x, p.c.y), radius = p.rx),
                topLeft = Offset(p.c.x - p.rx, p.c.y - p.ry), size = Size(p.rx * 2, p.ry * 2),
            )
        }
        is PolyPrim -> {
            if (p.xy.size < 6) return
            val path = polyPath(p.xy)
            val start = Offset(p.g0.x, p.g0.y); val end = Offset(p.g1.x, p.g1.y)
            val stroke = Stroke(width = p.line.coerceAtLeast(0.8f), join = androidx.compose.ui.graphics.StrokeJoin.Round)
            if (p.surface == Surface.MUSCLE) {
                if (p.highlight > 0f) {
                    val a = (0.55f + 0.4f * p.highlight).coerceIn(0f, 1f)
                    // soft glow, then the lit muscle
                    drawPath(path, VX.Lime.copy(alpha = 0.25f * a), style = Stroke(width = p.line * 5f, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                    drawPath(path, Brush.linearGradient(listOf(HlLit.copy(alpha = a), HlDark.copy(alpha = a)), start, end))
                    drawPath(path, HlEdge.copy(alpha = 0.86f * a), style = stroke)
                } else {
                    drawPath(path, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.13f * p.shade), Color.Black.copy(alpha = 0.16f * p.shade)), start, end))
                    drawPath(path, Color(0xFF2A2E34).copy(alpha = (70 + 60 * p.shade) / 255f), style = stroke)
                }
            } else {
                val (lit, dark) = skin(p.surface, p.shade)
                drawPath(path, Brush.linearGradient(listOf(lit, dark), start, end))
                drawPath(path, Outline, style = stroke)
            }
        }
        is BellPrim -> {
            val dxh = p.handleTop.x - p.c.x; val dyh = p.handleTop.y - p.c.y
            val ang = Math.toDegrees(atan2(dyh.toDouble(), dxh.toDouble())).toFloat()
            val dist = sqrt(dxh * dxh + dyh * dyh)
            val hx = p.c.x + dxh * 0.55f; val hy = p.c.y + dyh * 0.55f
            val rr = dist * 0.5f
            rotate(ang + 90f, Offset(hx, hy)) {
                drawArc(Color(0xFF555A62), 180f, 180f, false, Offset(hx - p.handleHalfWidth, hy - rr), Size(p.handleHalfWidth * 2, rr * 2),
                    style = Stroke(width = p.stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
            }
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFFA8AEB6), Color(0xFF4A4F57), Color(0xFF1A1C20)), center = Offset(p.c.x - p.r * 0.35f, p.c.y - p.r * 0.4f), radius = p.r * 1.4f),
                radius = p.r, center = Offset(p.c.x, p.c.y),
            )
        }
    }
}
