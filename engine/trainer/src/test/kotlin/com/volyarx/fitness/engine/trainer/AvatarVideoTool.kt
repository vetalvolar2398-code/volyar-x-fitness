package com.volyarx.fitness.engine.trainer

import com.volyarx.fitness.core.model.Muscle
import com.volyarx.fitness.engine.trainer.avatar.Avatar
import com.volyarx.fitness.engine.trainer.avatar.AvatarRaster
import com.volyarx.fitness.engine.trainer.avatar.toMask
import org.junit.Test
import java.awt.Color
import java.awt.Font
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.sin

/** Writes PNG frames of a demo reel: -Davatar=<glb> -Dvideo=<dir> (assemble with ffmpeg). */
class AvatarVideoTool {
    @Test fun frames() {
        val glb = System.getProperty("avatar")?.takeIf { it.isNotBlank() } ?: return
        val dir = File(System.getProperty("video")?.takeIf { it.isNotBlank() } ?: return).also { it.mkdirs() }
        val raster = AvatarRaster(Avatar.parseGlb(File(glb).readBytes()))
        val w = 540; val h = 960; val fps = 30
        val clips = listOf(
            Triple("kb_swing_2h", "Мах гирей двумя руками", setOf(Muscle.GLUTES, Muscle.HAMSTRINGS)),
            Triple("kb_goblet_squat", "Гоблет-присед", setOf(Muscle.QUADRICEPS, Muscle.GLUTES)),
            Triple("kb_clean_and_press", "Взятие и жим", setOf(Muscle.FRONT_DELTS, Muscle.SIDE_DELTS, Muscle.TRICEPS)),
            Triple("kb_romanian_deadlift", "Румынская тяга", setOf(Muscle.HAMSTRINGS, Muscle.GLUTES, Muscle.LOWER_BACK)),
        )
        var n = 0
        for ((id, title, muscles) in clips) {
            val m = MotionLibrary.all.first { it.id == id }
            val secs = maxOf(4.5f, 2f * m.cycleMs / 1000f)
            val frames = (secs * fps).toInt()
            val base = SceneBuilder.fitCamera(m, Camera(m.camera.yaw, m.camera.pitch), w.toFloat(), h * 0.82f, fill = 0.9f)
            for (i in 0 until frames) {
                val t = i / fps.toFloat()
                val phase = (t * 1000f / m.cycleMs) % 1f
                val cam = base.copy(yaw = m.camera.yaw - 25f + 50f * i / frames)
                val pulse = 0.72f + 0.28f * sin(t * 1000 / 260.0).toFloat()
                val px = raster.render(m.frameAt(phase), cam, w, (h * 0.82f).toInt(), muscles.toMask(), pulse, ss = 2)
                val img = BufferedImage(w, h, BufferedImage.TYPE_INT_RGB)
                val g = img.createGraphics()
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
                g.color = Color(0x08, 0x09, 0x0B); g.fillRect(0, 0, w, h)
                g.drawImage(BufferedImage(w, (h * 0.82f).toInt(), BufferedImage.TYPE_INT_ARGB).also { it.setRGB(0, 0, w, (h * 0.82f).toInt(), px, 0, w) }, 0, (h * 0.1f).toInt(), null)
                g.color = Color(0xB6, 0xFA, 0x43); g.font = Font(Font.SANS_SERIF, Font.BOLD, 30); g.drawString("VOLYAR X", 28, 58)
                g.color = Color.WHITE; g.font = Font(Font.SANS_SERIF, Font.BOLD, 34); g.drawString(title, 28, h - 92)
                g.color = Color(0x9C, 0xA3, 0xAF); g.font = Font(Font.SANS_SERIF, Font.PLAIN, 22)
                g.drawString("Зелёным — рабочие мышцы", 28, h - 52)
                g.dispose()
                ImageIO.write(img, "png", File(dir, "f%05d.png".format(n++)))
            }
        }
        println("frames: $n")
    }
}
