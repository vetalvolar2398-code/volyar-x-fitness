package com.volyarx.fitness.engine.trainer

import org.junit.Assert.assertEquals
import org.junit.Test

class ProjectorTest {
    /** The OpenGL matrix must place points exactly where the 2D projector (and auto-framing) expects them. */
    @Test fun viewProjMatchesProject() {
        val pr = SceneBuilder.Projector(Camera(yaw = 37f, pitch = 12f, distance = 3.3f, targetY = 0.9f), 400f, 700f)
        val m = pr.viewProj()
        for (p in listOf(Vec3(0f, 0f, 0f), Vec3(0.3f, 1.7f, -0.2f), Vec3(-0.5f, 0.4f, 0.6f))) {
            val x = m[0] * p.x + m[4] * p.y + m[8] * p.z + m[12]
            val y = m[1] * p.x + m[5] * p.y + m[9] * p.z + m[13]
            val z = m[2] * p.x + m[6] * p.y + m[10] * p.z + m[14]
            val w = m[3] * p.x + m[7] * p.y + m[11] * p.z + m[15]
            val s = pr.project(p)
            assertEquals(s.x, (x / w + 1f) * 200f, 0.01f)
            assertEquals(s.y, (1f - y / w) * 350f, 0.01f)
            assertEquals(pr.depth(p), w, 1e-4f)
            assert(z / w > -1f && z / w < 1f)
        }
    }
}
