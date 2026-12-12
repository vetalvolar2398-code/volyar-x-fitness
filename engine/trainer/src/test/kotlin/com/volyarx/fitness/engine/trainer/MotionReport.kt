package com.volyarx.fitness.engine.trainer

import org.junit.Test

/** Diagnostic dump used while authoring motions (always passes). */
class MotionReport {
    @Test fun report() {
        val only = System.getProperty("motion")?.takeIf { it.isNotBlank() }
        for (m in MotionLibrary.all.filter { only == null || it.id == only }) {
            println("=== ${m.id}")
            for (k in m.keys) {
                val f = m.frameAt(k.t)
                val com = BodyModel.centerOfMass(f, 16)
                val kb = f.kettlebells.joinToString { "kb c=(%.2f,%.2f,%.2f) bottom=%.3f".format(it.center.x, it.center.y, it.center.z, it.center.y - it.radius) }
                println("t=%.2f pelvis=(%.2f,%.2f) neck=(%.2f,%.2f) rHand=(%.2f,%.2f,%.2f) rKnee=(%.2f,%.2f) rToe z=%.2f rHeel z=%.2f com=(%.2f,%.2f) %s".format(
                    k.t, f[Joint.PELVIS].y, f[Joint.PELVIS].z, f[Joint.NECK].y, f[Joint.NECK].z,
                    f[Joint.R_HAND].x, f[Joint.R_HAND].y, f[Joint.R_HAND].z, f[Joint.R_KNEE].y, f[Joint.R_KNEE].z,
                    f[Joint.R_TOE].z, f[Joint.R_HEEL].z, com.x, com.z, kb))
            }
            MotionValidator.validate(m).forEach { println("  ! $it") }
            if (m.unilateral) MotionValidator.validate(m.mirrored()).forEach { println("  ! mirrored $it") }
        }
    }
}
