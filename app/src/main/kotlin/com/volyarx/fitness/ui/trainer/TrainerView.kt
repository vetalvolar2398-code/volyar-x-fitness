package com.volyarx.fitness.ui.trainer

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.viewinterop.AndroidView
import com.volyarx.fitness.core.model.Muscle
import com.volyarx.fitness.engine.trainer.Camera
import com.volyarx.fitness.engine.trainer.Motion
import com.volyarx.fitness.engine.trainer.MotionLibrary
import com.volyarx.fitness.engine.trainer.SceneBuilder
import com.volyarx.fitness.engine.trainer.avatar.Avatar
import com.volyarx.fitness.engine.trainer.avatar.AvatarRaster
import com.volyarx.fitness.engine.trainer.avatar.toMask
import com.volyarx.fitness.ui.theme.VX
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.sin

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

/** The skinned 3D mannequin (assets/avatar/mannequin.glb), loaded once. */
object AvatarStore {
    const val ASSET = "avatar/mannequin.glb"
    @Volatile var cached: Avatar? = null
        private set
    private var raster: AvatarRaster? = null

    fun get(context: Context): Avatar = cached ?: synchronized(this) {
        cached ?: context.assets.open(ASSET).use { Avatar.parseGlb(it.readBytes()) }.also { cached = it }
    }

    private fun raster(context: Context): AvatarRaster = synchronized(this) { raster ?: AvatarRaster(get(context)).also { raster = it } }

    private val thumbs = object : LinkedHashMap<String, Bitmap>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Bitmap>?) = size > 80
    }

    /** Still image of a motion phase (thumbnails, screenshot tests). Thread-safe; cached. */
    fun still(context: Context, motion: Motion, phase: Float, size: IntSize, cam: Camera, mask: Int, kbKg: Int, background: Boolean): Bitmap {
        val key = "${motion.id}|$phase|${size.width}x${size.height}|${cam.yaw}|$mask|$kbKg|$background"
        synchronized(thumbs) { thumbs[key]?.let { return it } }
        val r = raster(context)
        val px = synchronized(r) { r.render(motion.frameAt(phase, kbKg), cam, size.width, size.height, mask, 0.85f, background) }
        val bmp = Bitmap.createBitmap(px, size.width, size.height, Bitmap.Config.ARGB_8888)
        synchronized(thumbs) { thumbs[key] = bmp }
        return bmp
    }
}

/**
 * The 3D trainer: an anatomical skinned mannequin driven by the validated motion engine.
 * Live views are drawn with OpenGL ES 3.0 (GPU skinning); still frames (thumbnails, `playing = false` with a
 * fixed phase, screenshot tests) use the identical CPU renderer.
 * @param playing animate the loop; when false the motion freezes at the current phase.
 * @param speed playback speed multiplier.
 * @param highlighted muscles shown in green.
 * @param rotatable drag horizontally to orbit the camera, vertically to tilt.
 * @param background draw the graphite gradient; otherwise the view is filled with [clearColor].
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
    clearColor: Color = VX.Black,
) {
    if (motion == null) { Box(modifier); return }
    val context = LocalContext.current
    val animationsOn = LocalTrainerAnimation.current
    var size by remember { mutableStateOf(IntSize.Zero) }
    val sizedModifier = modifier.onSizeChanged { size = it }
    val still = !animationsOn || (!playing && fixedPhase != null)
    if (still) {
        StillTrainer(motion, sizedModifier, size, fixedPhase ?: 0.3f, highlighted, kbKg, background, fill, sync = !animationsOn)
        return
    }
    val avatar by produceState(AvatarStore.cached, context) { value = withContext(Dispatchers.IO) { AvatarStore.get(context) } }
    var phase by remember(motion.id) { mutableFloatStateOf(fixedPhase ?: 0f) }
    var time by remember { mutableLongStateOf(0L) }
    var yawOffset by remember { mutableFloatStateOf(0f) }
    var pitchOffset by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(motion.id, playing, speed, fixedPhase) {
        if (fixedPhase != null) { phase = fixedPhase; return@LaunchedEffect }
        var last = withFrameMillis { it }
        while (true) {
            val now = withFrameMillis { it }
            val dt = (now - last).coerceIn(0, 100)
            last = now
            if (playing) phase = (phase + dt * speed / motion.cycleMs) % 1f
            time += dt // keeps the muscle highlight pulsing while paused
        }
    }
    // Auto-framing: the whole motion (all phases) is fitted once per motion and view size, so the athlete is large
    // and never leaves the frame; orbiting keeps the same distance.
    val fitted = remember(motion.id, size, kbKg, fill) {
        SceneBuilder.fitCamera(motion, Camera(motion.camera.yaw, motion.camera.pitch), size.width.toFloat(), size.height.toFloat(), kbKg, fill)
    }
    val mask = remember(highlighted) { highlighted.toMask() }
    Box(sizedModifier) {
        val a = avatar
        if (a != null) {
            AndroidView(
                factory = { AvatarGlView(it, a) },
                modifier = Modifier.fillMaxSize(),
                update = { view ->
                    val cam = fitted.copy(yaw = motion.camera.yaw + yawOffset, pitch = (motion.camera.pitch + pitchOffset).coerceIn(-5f, 50f))
                    val pulse = if (mask == 0) 0f else 0.72f + 0.28f * sin(time / 260.0).toFloat()
                    view.show(AvatarScene(motion.frameAt(phase, kbKg), cam, mask, pulse, background, clearColor.toArgb()))
                },
            )
        }
        if (rotatable) Box(Modifier.fillMaxSize().pointerInput(motion.id) {
            detectDragGestures { _, drag ->
                yawOffset = (yawOffset - drag.x * 0.4f) % 360f
                pitchOffset = (pitchOffset + drag.y * 0.2f).coerceIn(-5f, 45f)
            }
        })
    }
}

@Composable
private fun StillTrainer(
    motion: Motion, modifier: Modifier, size: IntSize, phase: Float, highlighted: Set<Muscle>, kbKg: Int,
    background: Boolean, fill: Float, sync: Boolean,
) {
    val context = LocalContext.current
    val mask = remember(highlighted) { highlighted.toMask() }
    // render at most ~360 px on the long side; the image is scaled up smoothly
    val target = remember(size) {
        if (size.width <= 0 || size.height <= 0) IntSize.Zero else {
            val k = minOf(1f, 360f / maxOf(size.width, size.height))
            IntSize((size.width * k).toInt().coerceAtLeast(1), (size.height * k).toInt().coerceAtLeast(1))
        }
    }
    fun draw(): ImageBitmap? {
        if (target == IntSize.Zero) return null
        val cam = SceneBuilder.fitCamera(motion, Camera(motion.camera.yaw, motion.camera.pitch), target.width.toFloat(), target.height.toFloat(), kbKg, fill)
        return AvatarStore.still(context, motion, phase, target, cam, mask, kbKg, background).asImageBitmap()
    }
    val image = if (sync) remember(motion.id, phase, target, mask, kbKg, background) { draw() }
    else produceState<ImageBitmap?>(null, motion.id, phase, target, mask, kbKg, background) { value = withContext(Dispatchers.Default) { draw() } }.value
    Box(modifier) {
        if (image != null) Image(image, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
    }
}
