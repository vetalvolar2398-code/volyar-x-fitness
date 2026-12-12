package com.volyarx.fitness.engine.trainer

import org.junit.Test

/** Offline authoring aid: grid search for floor-touch bottom positions. Runs only with -Dsearch=1. */
class PoseSearch {
    private fun eval(m: Motion, pose: Pose): Double? {
        val f = Skeleton.solve(pose, m.hold, m.anchor, m.groundAll, 16, m.turnout, m.stance)
        val kb = f.kettlebells.first()
        val bottom = kb.center.y - kb.radius
        if (bottom < 0f || bottom > 0.025f) return null
        val ank = (f[Joint.R_ANKLE] + f[Joint.L_ANKLE]) * 0.5f
        val dz = kb.center.z - (ank.z + 0.06f)
        if (m.hold == KbHold.TWO_HAND && kotlin.math.abs(dz) > 0.1f) return null
        val com = BodyModel.centerOfMass(f, 16)
        val contacts = listOf(Joint.R_HEEL, Joint.R_TOE, Joint.L_HEEL, Joint.L_TOE).map { f[it] }.filter { it.y < 0.03f }
        if (contacts.size < 4) return null
        if (MotionValidator.distanceOutsideHull(com.x to com.z, contacts.map { it.x to it.z }, 0.05f) > 0.02f) return null
        for (part in BodyModel.parts.filter { it.name in setOf("r_thigh", "l_thigh", "r_shin", "l_shin", "torso") }) {
            val a = f[part.from]; val b = f[part.to]; val ab = b - a
            val t = (((kb.center - a) dot ab) / (ab dot ab)).coerceIn(0f, 1f)
            val d = (kb.center - (a + ab * t)).length
            if (d < kb.radius + (part.r0 + (part.r1 - part.r0) * t) * (if (part.flatten) 0.75f else 1f) - 0.01f) return null
        }
        return kotlin.math.abs(bottom - 0.01) * 10 + kotlin.math.abs(dz) + 0.0005 * pose.rKnee + 0.004 * pose.trunkPitch
    }

    @Test fun search() {
        if (System.getProperty("search").isNullOrBlank()) return
        for (id in listOf("kb_sumo_deadlift", "kb_suitcase_deadlift")) {
            val m = MotionLibrary.byId(id)!!
            val mid = m.keys[1].pose
            var best: Pair<Double, Pose>? = null
            for (trunk in 40..46 step 2) for (thigh in 35..95 step 3) for (knee in 50..125 step 3) for (d in -14..4 step 2) {
                var p = mid.copy(trunkPitch = trunk.toFloat()).legs(thigh.toFloat(), knee.toFloat(), abd = mid.rHipAbd)
                p = if (m.hold == KbHold.TWO_HAND) p.copy(rShFlex = trunk + d.toFloat(), lShFlex = trunk + d.toFloat())
                else p.copy(rShFlex = trunk + d.toFloat())
                val score = eval(m, p) ?: continue
                if (best == null || score < best.first) best = score to p
            }
            println("SEARCH $id -> ${best?.second?.let { "trunk=${it.trunkPitch} thigh=${it.rHipFlex} knee=${it.rKnee} armR=${it.rShFlex}" }} score=${best?.first}")
        }
    }
}
