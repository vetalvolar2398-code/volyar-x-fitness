package com.volyarx.fitness.engine.trainer

import org.junit.Test
import java.io.File

/** Writes review contact sheets to build/previews when run with -Dpreviews=<dir>. */
class ContactSheetTool {
    @Test fun sheets() {
        val dir = System.getProperty("previews")?.takeIf { it.isNotBlank() } ?: return
        val phases = listOf(0f, 0.25f, 0.5f, 0.75f)
        MotionLibrary.all.chunked(6).forEachIndexed { i, chunk ->
            PreviewRenderer.contactSheet(chunk, phases, 260, { Camera(it.camera.yaw, it.camera.pitch) }, File(dir, "sheet_$i.png"))
        }
    }
}
