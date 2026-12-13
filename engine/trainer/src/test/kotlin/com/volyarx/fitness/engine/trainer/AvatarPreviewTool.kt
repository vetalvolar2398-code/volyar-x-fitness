package com.volyarx.fitness.engine.trainer

import com.volyarx.fitness.core.model.Muscle
import com.volyarx.fitness.engine.trainer.avatar.Avatar
import com.volyarx.fitness.engine.trainer.avatar.AvatarRaster
import com.volyarx.fitness.engine.trainer.avatar.toMask
import com.volyarx.fitness.engine.trainer.avatar.restPose
import org.junit.Test
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/** Renders review sheets of a built avatar GLB: -Davatar=<glb> -Dpreviews=<dir>. */
class AvatarPreviewTool {
    @Test fun sheets() {
        val glb = System.getProperty("avatar")?.takeIf { it.isNotBlank() } ?: return
        val dir = File(System.getProperty("previews")?.takeIf { it.isNotBlank() } ?: return)
        dir.mkdirs()
        val avatar = Avatar.parseGlb(File(glb).readBytes())
        println("avatar: ${avatar.vertexCount} verts, ${avatar.triangleCount} tris, bones ${avatar.bones.map { it.name }}")
        val raster = AvatarRaster(avatar)
        val cell = 300
        fun img(px: IntArray, w: Int, h: Int) = BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB).also { it.setRGB(0, 0, w, h, px, 0, w) }
        fun sheet(name: String, items: List<(Int) -> IntArray>, cols: Int) {
            val rows = (items.size + cols - 1) / cols
            val out = BufferedImage(cell * cols, cell * rows, BufferedImage.TYPE_INT_RGB)
            val g = out.createGraphics()
            items.forEachIndexed { i, f -> g.drawImage(img(f(cell), cell, cell), (i % cols) * cell, (i / cols) * cell, null) }
            g.dispose(); ImageIO.write(out, "png", File(dir, name))
        }
        val stand = MotionLibrary.all.first { it.id == "kb_goblet_squat" }
        val standFrame = stand.frameAt(0f)
        sheet("rest.png", listOf(0f, 90f, 180f).map { yaw -> { c: Int ->
            raster.render(standFrame, SceneBuilder.fitCamera(stand, Camera(yaw, 5f), c.toFloat(), c.toFloat()), c, c, zonePalette = true, poseOverride = avatar.restPose()) } }, 3)
        // zones from four sides
        sheet("zones.png", listOf(0f, 90f, 180f, 270f).map { yaw -> { c: Int ->
            raster.render(standFrame, SceneBuilder.fitCamera(stand, Camera(yaw, 8f), c.toFloat(), c.toFloat()), c, c, zonePalette = true) } }, 4)
        // highlight examples
        val sets = listOf(setOf(Muscle.QUADRICEPS, Muscle.GLUTES), setOf(Muscle.CHEST, Muscle.TRICEPS, Muscle.FRONT_DELTS), setOf(Muscle.ABS, Muscle.OBLIQUES), setOf(Muscle.HAMSTRINGS, Muscle.LOWER_BACK, Muscle.LATS))
        sheet("highlight.png", sets.mapIndexed { i, s -> { c: Int ->
            raster.render(standFrame, SceneBuilder.fitCamera(stand, Camera(if (i == 3) 200f else 25f, 8f), c.toFloat(), c.toFloat()), c, c, s.toMask()) } }, 4)
        // motions
        val ids = (System.getProperty("motion")?.takeIf { it.isNotBlank() }?.split(",")) ?: listOf("kb_swing_2h", "kb_goblet_squat", "kb_clean_and_press", "kb_deadlift", "kb_snatch", "kb_goblet_split_squat")
        for (id in ids) {
            val m = MotionLibrary.all.first { it.id == id }
            sheet("motion_$id.png", listOf(0f, 0.25f, 0.5f, 0.75f).map { ph -> { c: Int ->
                val cam = SceneBuilder.fitCamera(m, Camera(m.camera.yaw, m.camera.pitch), c.toFloat(), c.toFloat())
                raster.render(m.frameAt(ph), cam, c, c) } }, 4)
        }
    }
}
