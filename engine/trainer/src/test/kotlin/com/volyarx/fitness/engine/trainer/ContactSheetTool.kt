package com.volyarx.fitness.engine.trainer

import org.junit.Test
import java.io.File

/** Writes review contact sheets to build/previews when run with -Dpreviews=<dir>. */
class ContactSheetTool {
    @Test fun sheets() {
        val dir = System.getProperty("previews")?.takeIf { it.isNotBlank() } ?: return
        val phases = listOf(0f, 0.25f, 0.5f, 0.75f)
        val m = MotionLibrary.all.first { it.id == "kb_goblet_squat" }
        PreviewRenderer.contactSheet(listOf(m), listOf(0f, 0.5f), 520, { Camera(it.camera.yaw, it.camera.pitch) }, File(dir, "hero.png"))
        val img = PreviewRenderer.render(m, 0.05f, 520, 720, Camera(0f, 6f), setOf(com.volyarx.fitness.core.model.Muscle.QUADRICEPS, com.volyarx.fitness.core.model.Muscle.GLUTES, com.volyarx.fitness.core.model.Muscle.ABS, com.volyarx.fitness.core.model.Muscle.CHEST))
        javax.imageio.ImageIO.write(img, "png", File(dir, "front_hl.png"))
        val img2 = PreviewRenderer.render(m, 0.05f, 520, 720, Camera(90f, 6f), setOf(com.volyarx.fitness.core.model.Muscle.QUADRICEPS, com.volyarx.fitness.core.model.Muscle.GLUTES))
        javax.imageio.ImageIO.write(img2, "png", File(dir, "side_hl.png"))
        val sw = MotionLibrary.all.first { it.id == "kb_swing_2h" }
        javax.imageio.ImageIO.write(PreviewRenderer.render(sw, 0.5f, 520, 520, Camera(sw.camera.yaw, sw.camera.pitch),
            setOf(com.volyarx.fitness.core.model.Muscle.GLUTES, com.volyarx.fitness.core.model.Muscle.HAMSTRINGS)), "png", File(dir, "swing_hl.png"))
        MotionLibrary.all.chunked(6).forEachIndexed { i, chunk ->
            PreviewRenderer.contactSheet(chunk, phases, 260, { Camera(it.camera.yaw, it.camera.pitch) }, File(dir, "sheet_$i.png"))
        }
    }
}
