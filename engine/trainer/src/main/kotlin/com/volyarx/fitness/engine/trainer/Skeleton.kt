package com.volyarx.fitness.engine.trainer

import kotlin.math.max

/** How the kettlebell(s) are held for a whole motion. */
enum class KbHold { NONE, RIGHT, LEFT, BOTH, TWO_HAND, GOBLET;
    fun mirrored() = when (this) { RIGHT -> LEFT; LEFT -> RIGHT; else -> this }
}

/** Which body point stays fixed horizontally (prevents feet from sliding). */
enum class Anchor { FEET, RIGHT_FOOT, LEFT_FOOT, PELVIS;
    fun mirrored() = when (this) { RIGHT_FOOT -> LEFT_FOOT; LEFT_FOOT -> RIGHT_FOOT; else -> this }
}

enum class Joint {
    PELVIS, NECK, HEAD, R_SHOULDER, R_ELBOW, R_WRIST, R_HAND, L_SHOULDER, L_ELBOW, L_WRIST, L_HAND,
    R_HIP, R_KNEE, R_ANKLE, R_HEEL, R_TOE, L_HIP, L_KNEE, L_ANKLE, L_HEEL, L_TOE,
}

data class Kettlebell(val center: Vec3, val handle: Vec3, val radius: Float)

/** Fully resolved mannequin frame in world coordinates (metres, floor at y = 0). */
class BodyFrame(
    val joints: Map<Joint, Vec3>,
    val trunkUp: Vec3,
    val trunkLateral: Vec3,
    val trunkForward: Vec3,
    val kettlebells: List<Kettlebell>,
    /** Flexion axis of each limb, keyed by its proximal joint (shoulders, hips). Used for muscle shading. */
    val limbAxes: Map<Joint, Vec3> = emptyMap(),
    /** Pelvis (root) orientation: up and lateral axes. The trunk can pitch relative to it (hip hinge). */
    val rootUp: Vec3 = trunkUp,
    val rootLat: Vec3 = trunkLateral,
) {
    operator fun get(j: Joint): Vec3 = joints.getValue(j)
}

/**
 * Anthropometric proportions for a 1.80 m athlete (segment ratios after Winter, Biomechanics and
 * Motor Control of Human Movement). Forward kinematics guarantee constant bone lengths.
 */
object Anthro {
    const val HIP_HALF = 0.09f
    const val SPINE = 0.52f
    const val SHOULDER_HALF = 0.19f
    const val HEAD = 0.21f
    const val UPPER_ARM = 0.33f
    const val FOREARM = 0.26f
    const val HAND = 0.07f
    const val THIGH = 0.44f
    const val SHIN = 0.43f
    const val ANKLE_H = 0.075f
    const val FOOT = 0.26f
    const val HEEL_BACK = 0.05f
    const val BODY_MASS = 80f

    fun kbRadius(kg: Int): Float = 0.082f + 0.0016f * kg
}

object Skeleton {

    fun solve(
        pose: Pose, hold: KbHold, anchor: Anchor, groundAll: Boolean, kbKg: Int = 16, turnout: Float = 10f,
        /** Hip abduction of the stance (from the motion's first key) used to place planted feet. */
        stanceAbd: Pair<Float, Float>? = null,
        stanceZ: Pair<Float, Float> = 0f to 0f,
    ): BodyFrame {
        val root = Mat3.rx(pose.rootPitch) * Mat3.rz(-pose.rootRoll)
        val trunk = root * Mat3.rx(pose.trunkPitch) * Mat3.rz(-pose.trunkSide) * Mat3.ry(pose.trunkTwist)
        val tUp = trunk * Vec3.Y
        val tLat = trunk * Vec3.X
        val tFwd = trunk * Vec3.Z

        val j = HashMap<Joint, Vec3>()
        val pelvis = Vec3.ZERO
        j[Joint.PELVIS] = pelvis
        val neck = pelvis + tUp * Anthro.SPINE
        j[Joint.NECK] = neck
        j[Joint.HEAD] = neck + Mat3.rotate(tUp, tLat, pose.headPitch) * Anthro.HEAD * 0.62f

        val forearmDirs = HashMap<Joint, Vec3>()
        val axes = HashMap<Joint, Vec3>()
        fun arm(left: Boolean, flex: Float, abd: Float, elbow: Float) {
            val sign = if (left) 1f else -1f
            val sh = neck + tLat * (Anthro.SHOULDER_HALF * sign) - tUp * 0.03f
            val local = Mat3.rx(-flex) * Mat3.rz(abd * sign)
            val upper = trunk * (local * Vec3(0f, -1f, 0f))
            val axis = trunk * (local * Vec3.X)
            val fore = Mat3.rotate(upper, axis, -elbow)
            axes[if (left) Joint.L_SHOULDER else Joint.R_SHOULDER] = axis
            val el = sh + upper * Anthro.UPPER_ARM
            val wr = el + fore * Anthro.FOREARM
            val hand = wr + fore * Anthro.HAND
            if (left) { j[Joint.L_SHOULDER] = sh; j[Joint.L_ELBOW] = el; j[Joint.L_WRIST] = wr; j[Joint.L_HAND] = hand; forearmDirs[Joint.L_HAND] = fore }
            else { j[Joint.R_SHOULDER] = sh; j[Joint.R_ELBOW] = el; j[Joint.R_WRIST] = wr; j[Joint.R_HAND] = hand; forearmDirs[Joint.R_HAND] = fore }
        }
        arm(false, pose.rShFlex, pose.rShAbd, pose.rElbow)
        arm(true, pose.lShFlex, pose.lShAbd, pose.lElbow)

        fun leg(left: Boolean, flex: Float, abd: Float, knee: Float, footPitch: Float) {
            val sign = if (left) 1f else -1f
            val rLat = root * Vec3.X
            val hip = pelvis + rLat * (Anthro.HIP_HALF * sign)
            val local = Mat3.rx(-flex) * Mat3.rz(abd * sign)
            val thigh = root * (local * Vec3(0f, -1f, 0f))
            val axis = root * (local * Vec3.X)
            val shin = Mat3.rotate(thigh, axis, knee)
            axes[if (left) Joint.L_HIP else Joint.R_HIP] = axis
            val kn = hip + thigh * Anthro.THIGH
            val an = kn + shin * Anthro.SHIN
            // Foot orientation is defined in the world (yaw-only) frame so planted feet stay flat.
            val fwd = Mat3.ry(turnout * sign) * Vec3.Z
            val pr = Math.toRadians(footPitch.toDouble())
            val cp = kotlin.math.cos(pr).toFloat(); val sp = kotlin.math.sin(pr).toFloat()
            val footDir = (fwd * cp + Vec3(0f, -sp, 0f)).normalized()
            val footUp = (fwd * sp + Vec3(0f, cp, 0f)).normalized()
            val heel = an - footUp * Anthro.ANKLE_H - footDir * Anthro.HEEL_BACK
            val toe = heel + footDir * Anthro.FOOT
            if (left) { j[Joint.L_HIP] = hip; j[Joint.L_KNEE] = kn; j[Joint.L_ANKLE] = an; j[Joint.L_HEEL] = heel; j[Joint.L_TOE] = toe }
            else { j[Joint.R_HIP] = hip; j[Joint.R_KNEE] = kn; j[Joint.R_ANKLE] = an; j[Joint.R_HEEL] = heel; j[Joint.R_TOE] = toe }
        }
        leg(false, pose.rHipFlex, pose.rHipAbd, pose.rKnee, pose.rFootPitch)
        leg(true, pose.lHipFlex, pose.lHipAbd, pose.lKnee, pose.lFootPitch)

        // ---- grounding & anchoring ----
        val contact = if (groundAll) j.values.toList()
        else listOf(Joint.R_HEEL, Joint.R_TOE, Joint.L_HEEL, Joint.L_TOE).map { j.getValue(it) } +
            listOf(Joint.R_KNEE, Joint.L_KNEE).map { j.getValue(it) - Vec3(0f, KNEE_SURFACE, 0f) }
        val minY = contact.minOf { it.y }
        val anchorPt = when (anchor) {
            Anchor.FEET -> (j.getValue(Joint.R_ANKLE) + j.getValue(Joint.L_ANKLE)) * 0.5f
            Anchor.RIGHT_FOOT -> j.getValue(Joint.R_ANKLE) + Vec3(Anthro.HIP_HALF + 0.07f, 0f, 0f)
            Anchor.LEFT_FOOT -> j.getValue(Joint.L_ANKLE) - Vec3(Anthro.HIP_HALF + 0.07f, 0f, 0f)
            Anchor.PELVIS -> pelvis
        }
        val shift = Vec3(-anchorPt.x, -minY + if (groundAll) BODY_SURFACE else 0f, -anchorPt.z)
        var world: Map<Joint, Vec3> = j.mapValues { it.value + shift }

        // ---- planted feet: two-bone IK keeps feet fixed and knees tracking over the toes ----
        if (!groundAll && stanceAbd != null) {
            val planted = when (anchor) {
                Anchor.FEET -> listOf(false, true)
                Anchor.RIGHT_FOOT -> listOf(false)
                Anchor.LEFT_FOOT -> listOf(true)
                Anchor.PELVIS -> emptyList()
            }
            if (planted.isNotEmpty()) world = plantFeet(world, planted, stanceAbd, turnout, pose, stanceZ)

        }

        // ---- kettlebells ----
        val r = Anthro.kbRadius(kbKg)
        fun bellFor(hand: Joint, a: Float, b: Float, c: Float, outwardSign: Float): Kettlebell {
            val h = world.getValue(hand)
            val f = forearmDirs.getValue(hand)
            var center = h + f * a + tLat * (b * outwardSign) - tFwd * c
            center = pushOutOfSegment(center, world.getValue(if (hand == Joint.R_HAND) Joint.R_ELBOW else Joint.L_ELBOW), h, r + 0.035f)
            return Kettlebell(center, h, r)
        }
        val bells = when (hold) {
            KbHold.NONE -> emptyList()
            KbHold.RIGHT -> listOf(bellFor(Joint.R_HAND, pose.rKbA, pose.rKbB, pose.rKbC, -1f))
            KbHold.LEFT -> listOf(bellFor(Joint.L_HAND, pose.lKbA, pose.lKbB, pose.lKbC, 1f))
            KbHold.BOTH -> listOf(bellFor(Joint.R_HAND, pose.rKbA, pose.rKbB, pose.rKbC, -1f), bellFor(Joint.L_HAND, pose.lKbA, pose.lKbB, pose.lKbC, 1f))
            KbHold.TWO_HAND -> {
                val h = (world.getValue(Joint.R_HAND) + world.getValue(Joint.L_HAND)) * 0.5f
                val f = (forearmDirs.getValue(Joint.R_HAND) + forearmDirs.getValue(Joint.L_HAND)).normalized()
                listOf(Kettlebell(h + f * pose.rKbA - tFwd * pose.rKbC, h, r))
            }
            KbHold.GOBLET -> {
                // held by the horns, bell bottom-down in front of the sternum
                val h = (world.getValue(Joint.R_HAND) + world.getValue(Joint.L_HAND)) * 0.5f
                listOf(Kettlebell(h + Vec3(0f, -(r * 0.55f), 0f) + tFwd * 0.02f, h + Vec3(0f, 0.02f, 0f), r))
            }
        }
        return BodyFrame(world, tUp, tLat, tFwd, bells, axes, root * Vec3.Y, root * Vec3.X)
    }

    /** Lying bodies rest on the surface of the back/limbs rather than on joint centres. */
    private const val BODY_SURFACE = 0.07f
    /** Distance from the knee joint centre to the floor when kneeling. */
    const val KNEE_SURFACE = 0.05f

    private val LEG = Anthro.THIGH + Anthro.SHIN

    /** Fixed ankle position of a planted foot for a stance with the given hip abduction. */
    fun stanceAnkle(left: Boolean, abd: Float): Vec3 {
        val sign = if (left) 1f else -1f
        val x = sign * (Anthro.HIP_HALF + LEG * kotlin.math.sin(Math.toRadians(abd.toDouble())).toFloat())
        return Vec3(x, Anthro.ANKLE_H, 0f)
    }

    private fun plantFeet(src: Map<Joint, Vec3>, planted: List<Boolean>, stanceAbd: Pair<Float, Float>, turnout: Float, pose: Pose, stanceZ: Pair<Float, Float>): Map<Joint, Vec3> {
        val w = HashMap(src)
        // anchor offset: single-foot anchors keep that foot at its own stance position
        var drop = 0f
        val targets = planted.associateWith { left ->
            val base = stanceAnkle(left, if (left) stanceAbd.second else stanceAbd.first)
            // a foot standing on its toes (footPitch > 0) keeps the toe on the floor
            val p = Math.toRadians((if (left) pose.lFootPitch else pose.rFootPitch).toDouble())
            val y = if (p > 0.01) (kotlin.math.cos(p) * Anthro.ANKLE_H + kotlin.math.sin(p) * (Anthro.FOOT - Anthro.HEEL_BACK)).toFloat() else Anthro.ANKLE_H
            Vec3(base.x, y, if (left) stanceZ.second else stanceZ.first)
        }
        for ((left, target) in targets) {
            val hip = w.getValue(if (left) Joint.L_HIP else Joint.R_HIP)
            val d = (target - hip).length
            val over = d - (LEG - 0.002f)
            if (over > drop) drop = over
        }
        if (drop > 0f) {
            // the pelvis cannot reach the planted foot: lower the whole body (except planted legs, solved below)
            val down = Vec3(0f, -drop, 0f)
            for (k in w.keys.toList()) w[k] = w.getValue(k) + down
        }
        for ((left, target) in targets) {
            val sign = if (left) 1f else -1f
            val hipJ = if (left) Joint.L_HIP else Joint.R_HIP
            val hip = w.getValue(hipJ)
            val toTarget = target - hip
            val d = toTarget.length.coerceAtMost(LEG - 0.001f)
            val u = toTarget.normalized()
            val a = Anthro.THIGH; val b = Anthro.SHIN
            val cosA = ((a * a + d * d - b * b) / (2 * a * d)).coerceIn(-1f, 1f)
            val sinA = kotlin.math.sqrt(1 - cosA * cosA)
            val footFwd = Mat3.ry(turnout * sign) * Vec3.Z
            val pole = (footFwd + Vec3(0f, 0.15f, 0f)).normalized()
            val v = (pole - u * (pole dot u)).normalized()
            val knee = hip + u * (a * cosA) + v * (a * sinA)
            val ankle = hip + u * d
            val fp = if (left) pose.lFootPitch else pose.rFootPitch
            val pr = Math.toRadians(fp.toDouble())
            val cp = kotlin.math.cos(pr).toFloat(); val sp = kotlin.math.sin(pr).toFloat()
            val footDir = (footFwd * cp + Vec3(0f, -sp, 0f)).normalized()
            val footUp = (footFwd * sp + Vec3(0f, cp, 0f)).normalized()
            val heel = ankle - footUp * Anthro.ANKLE_H - footDir * Anthro.HEEL_BACK
            if (left) { w[Joint.L_KNEE] = knee; w[Joint.L_ANKLE] = ankle; w[Joint.L_HEEL] = heel; w[Joint.L_TOE] = heel + footDir * Anthro.FOOT }
            else { w[Joint.R_KNEE] = knee; w[Joint.R_ANKLE] = ankle; w[Joint.R_HEEL] = heel; w[Joint.R_TOE] = heel + footDir * Anthro.FOOT }
        }
        return w
    }

    /** Keeps the bell from being drawn through the forearm it hangs from. */
    private fun pushOutOfSegment(p: Vec3, a: Vec3, b: Vec3, minDist: Float): Vec3 {
        val ab = b - a
        val t = (((p - a) dot ab) / max(ab dot ab, 1e-6f)).coerceIn(0f, 1f)
        val closest = a + ab * t
        val d = p - closest
        val len = d.length
        if (len >= minDist || t >= 0.999f) return p
        return closest + d.normalized() * minDist
    }
}
