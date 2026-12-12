package com.volyarx.fitness.engine.trainer

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Automated, geometry-based plausibility checks for a motion. Passing them means the animation is
 * physically consistent (constant bone lengths, grounded and non-sliding feet, balance over the base of
 * support, no kettlebell passing through the body, joint angles inside anatomical ranges, knees tracking
 * over the feet, seamless loop). It does NOT replace review of the technique by a qualified coach.
 */
object MotionValidator {

    data class Issue(val motionId: String, val phase: Float, val check: String, val detail: String) {
        override fun toString() = "$motionId @%.2f [$check] $detail".format(phase)
    }

    data class Limits(
        val kneeMax: Float = 150f, val elbowMax: Float = 160f,
        val hipFlexMin: Float = -35f, val hipFlexMax: Float = 135f,
        val shoulderMin: Float = -70f, val shoulderMax: Float = 190f,
        val trunkPitchMin: Float = -20f, val trunkPitchMax: Float = 100f,
        val trunkSideMax: Float = 55f, val trunkTwistMax: Float = 65f,
    )

    fun validate(m: Motion, samples: Int = 60, kbKg: Int = 16, limits: Limits = Limits()): List<Issue> {
        val feetPlanted = m.feetPlanted
        val issues = ArrayList<Issue>()
        fun issue(p: Float, c: String, d: String) { if (issues.count { it.check == c } < 3) issues += Issue(m.id, p, c, d) }

        // loop seam
        val first = m.keys.first().pose.toArray(); val last = m.keys.last().pose.toArray()
        if (first.indices.any { abs(first[it] - last[it]) > 0.01f }) issue(1f, "loop", "first and last key differ")

        m.kbFloorAt?.let { ph ->
            val f = m.frameAt(ph, kbKg)
            for (kb in f.kettlebells) {
                val bottom = kb.center.y - kb.radius
                if (bottom > 0.03f) issue(ph, "floor-contact", "bell should touch the floor, bottom=%.3f".format(bottom))
                val ankles = (f[Joint.R_ANKLE] + f[Joint.L_ANKLE]) * 0.5f
                if (m.hold == KbHold.TWO_HAND && kotlin.math.abs(kb.center.z - (ankles.z + 0.06f)) > 0.12f)
                    issue(ph, "bar-path", "bell not over mid-foot (dz=%.2f)".format(kb.center.z - ankles.z))
            }
        }
        var heelRef: Pair<Vec3, Vec3>? = null
        for (i in 0 until samples) {
            val ph = i.toFloat() / samples
            val pose = m.poseAt(ph)
            val f = Skeleton.solve(pose, m.hold, m.anchor, m.groundAll, kbKg, m.turnout, m.stance, m.stanceZ)

            // joint limits
            for ((name, v) in listOf("rKnee" to pose.rKnee, "lKnee" to pose.lKnee)) if (v < -2f || v > limits.kneeMax) issue(ph, "range", "$name=%.0f".format(v))
            for ((name, v) in listOf("rElbow" to pose.rElbow, "lElbow" to pose.lElbow)) if (v < -2f || v > limits.elbowMax) issue(ph, "range", "$name=%.0f".format(v))
            for ((name, v) in listOf("rHip" to pose.rHipFlex + pose.trunkPitch, "lHip" to pose.lHipFlex + pose.trunkPitch))
                if (v < limits.hipFlexMin || v > limits.hipFlexMax) issue(ph, "range", "$name anatomical flex=%.0f".format(v))
            for ((name, v) in listOf("rSh" to pose.rShFlex, "lSh" to pose.lShFlex)) if (v < limits.shoulderMin || v > limits.shoulderMax) issue(ph, "range", "$name=%.0f".format(v))
            val trunkMin = if (m.groundAll) -60f else limits.trunkPitchMin
            if (pose.trunkPitch < trunkMin || pose.trunkPitch > limits.trunkPitchMax) issue(ph, "range", "trunkPitch=%.0f".format(pose.trunkPitch))
            if (abs(pose.trunkSide) > limits.trunkSideMax) issue(ph, "range", "trunkSide=%.0f".format(pose.trunkSide))
            if (abs(pose.trunkTwist) > limits.trunkTwistMax) issue(ph, "range", "trunkTwist=%.0f".format(pose.trunkTwist))

            // bone lengths
            fun len(a: Joint, b: Joint) = (f[a] - f[b]).length
            val bones = listOf(Joint.R_HIP to Joint.R_KNEE to Anthro.THIGH, Joint.L_HIP to Joint.L_KNEE to Anthro.THIGH,
                Joint.R_KNEE to Joint.R_ANKLE to Anthro.SHIN, Joint.L_KNEE to Joint.L_ANKLE to Anthro.SHIN,
                Joint.R_SHOULDER to Joint.R_ELBOW to Anthro.UPPER_ARM, Joint.L_SHOULDER to Joint.L_ELBOW to Anthro.UPPER_ARM,
                Joint.R_ELBOW to Joint.R_WRIST to Anthro.FOREARM, Joint.L_ELBOW to Joint.L_WRIST to Anthro.FOREARM,
                Joint.PELVIS to Joint.NECK to Anthro.SPINE)
            for ((pair, l) in bones) if (abs(len(pair.first, pair.second) - l) > 0.001f) issue(ph, "bone", "${pair.first}-${pair.second}")

            // floor
            for ((jt, p) in f.joints) if (p.y < -0.005f) issue(ph, "floor", "$jt below floor y=%.3f".format(p.y))
            for (kb in f.kettlebells) if (kb.center.y - kb.radius < -0.008f) issue(ph, "floor", "kettlebell below floor by %.3f".format(kb.radius - kb.center.y))

            if (!m.groundAll) {
                // feet planted & not sliding
                if (feetPlanted && m.anchor == Anchor.FEET) {
                    val heels = f[Joint.R_HEEL] to f[Joint.L_HEEL]
                    if (heels.first.y > 0.02f || heels.second.y > 0.02f) issue(ph, "feet", "heel lifted r=%.3f l=%.3f".format(heels.first.y, heels.second.y))
                    val ref = heelRef ?: heels.also { heelRef = it }
                    val slip = max(horiz(heels.first - ref.first), horiz(heels.second - ref.second))
                    if (slip > 0.02f) issue(ph, "feet", "foot slides %.3f m".format(slip))
                } else {
                    if (m.anchor == Anchor.RIGHT_FOOT || m.anchor == Anchor.LEFT_FOOT) {
                        val anchorHeel = if (m.anchor == Anchor.LEFT_FOOT) f[Joint.L_HEEL] else f[Joint.R_HEEL]
                        if (anchorHeel.y > 0.02f) issue(ph, "feet", "anchor heel lifted %.3f".format(anchorHeel.y))
                    }
                }

                // balance: COM over base of support
                val contacts = listOf(Joint.R_HEEL, Joint.R_TOE, Joint.L_HEEL, Joint.L_TOE).map { f[it] }.filter { it.y < 0.03f } +
                    listOf(Joint.R_KNEE, Joint.L_KNEE).map { f[it] }.filter { it.y < Skeleton.KNEE_SURFACE + 0.03f }
                val com = BodyModel.centerOfMass(f, kbKg)
                if (contacts.isEmpty()) issue(ph, "balance", "no ground contact")
                else {
                    val d = distanceOutsideHull(Pair(com.x, com.z), contacts.map { it.x to it.z }, 0.05f)
                    val margin = if (m.ballistic) 0.12f else 0.04f
                    if (d > margin) issue(ph, "balance", "COM outside support by %.3f m".format(d))
                }

                // knees track over toes (frontal plane): knee should not cave in medially
                for (left in listOf(false, true)) {
                    val s = if (left) 1f else -1f
                    val hip = f[if (left) Joint.L_HIP else Joint.R_HIP]; val knee = f[if (left) Joint.L_KNEE else Joint.R_KNEE]
                    val toe = f[if (left) Joint.L_TOE else Joint.R_TOE]; val ankle = f[if (left) Joint.L_ANKLE else Joint.R_ANKLE]
                    val footLine = minOf(ankle.x * s, toe.x * s, hip.x * s)
                    if (knee.x * s < footLine - 0.035f) issue(ph, "knee", "${if (left) "left" else "right"} knee caves in by %.3f".format(footLine - knee.x * s))
                }
            }

            // kettlebell vs body
            val tolerance = if (m.hold == KbHold.GOBLET) 0.05f else 0.02f
            for (kb in f.kettlebells) for (part in collisionParts) {
                val a = f[part.from]; val b = f[part.to]
                val ab = b - a
                val t = (((kb.center - a) dot ab) / max(ab dot ab, 1e-6f)).coerceIn(0f, 1f)
                val d = (kb.center - (a + ab * t)).length
                val r = part.r0 + (part.r1 - part.r0) * t
                val allowed = kb.radius + r * (if (part.flatten) 0.75f else 1f) - tolerance
                if (d < allowed) issue(ph, "collision", "bell intersects ${part.name} by %.3f".format(allowed - d))
            }
        }
        return issues
    }

    private val collisionParts = BodyModel.parts.filter { it.name in setOf("r_thigh", "l_thigh", "r_shin", "l_shin", "torso", "head", "pelvis") }

    private fun horiz(v: Vec3) = sqrt(v.x * v.x + v.z * v.z)

    fun segDist(p: Vec3, a: Vec3, b: Vec3): Float {
        val ab = b - a
        val t = (((p - a) dot ab) / max(ab dot ab, 1e-6f)).coerceIn(0f, 1f)
        return (p - (a + ab * t)).length
    }

    /** Distance from point to convex hull of [pts] (0 if inside); points are inflated by [pad]. */
    fun distanceOutsideHull(p: Pair<Float, Float>, pts: List<Pair<Float, Float>>, pad: Float): Float {
        val hull = convexHull(pts)
        if (hull.size == 1) return max(0f, dist(p, hull[0]) - pad)
        if (hull.size == 2) return max(0f, segDist2(p, hull[0], hull[1]) - pad)
        var inside = true
        for (i in hull.indices) {
            val a = hull[i]; val b = hull[(i + 1) % hull.size]
            val cross = (b.first - a.first) * (p.second - a.second) - (b.second - a.second) * (p.first - a.first)
            if (cross < 0) { inside = false; break }
        }
        if (inside) return 0f
        val d = hull.indices.minOf { segDist2(p, hull[it], hull[(it + 1) % hull.size]) }
        return max(0f, d - pad)
    }

    private fun dist(a: Pair<Float, Float>, b: Pair<Float, Float>) = sqrt((a.first - b.first).let { it * it } + (a.second - b.second).let { it * it })
    private fun segDist2(p: Pair<Float, Float>, a: Pair<Float, Float>, b: Pair<Float, Float>): Float {
        val dx = b.first - a.first; val dy = b.second - a.second
        val l2 = dx * dx + dy * dy
        val t = if (l2 < 1e-9f) 0f else (((p.first - a.first) * dx + (p.second - a.second) * dy) / l2).coerceIn(0f, 1f)
        return dist(p, a.first + dx * t to a.second + dy * t)
    }

    /** Andrew's monotone chain, counter-clockwise. */
    private fun convexHull(points: List<Pair<Float, Float>>): List<Pair<Float, Float>> {
        val pts = points.distinct().sortedWith(compareBy({ it.first }, { it.second }))
        if (pts.size < 3) return pts
        fun cross(o: Pair<Float, Float>, a: Pair<Float, Float>, b: Pair<Float, Float>) =
            (a.first - o.first) * (b.second - o.second) - (a.second - o.second) * (b.first - o.first)
        val lower = ArrayList<Pair<Float, Float>>()
        for (p in pts) { while (lower.size >= 2 && cross(lower[lower.size - 2], lower.last(), p) <= 0) lower.removeAt(lower.size - 1); lower += p }
        val upper = ArrayList<Pair<Float, Float>>()
        for (p in pts.reversed()) { while (upper.size >= 2 && cross(upper[upper.size - 2], upper.last(), p) <= 0) upper.removeAt(upper.size - 1); upper += p }
        lower.removeAt(lower.size - 1); upper.removeAt(upper.size - 1)
        return lower + upper
    }
}
