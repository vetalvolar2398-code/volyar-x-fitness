package com.volyarx.fitness.engine.trainer

/**
 * Joint-angle description of the mannequin, degrees.
 *
 * Conventions (authored for the RIGHT side as the working side of unilateral drills):
 *  - root*: whole-body orientation (rootPitch > 0 tips forward, -90 = lying on the back).
 *  - trunkPitch: forward lean of the rigid (neutral) spine relative to the root vertical.
 *    The spine is modelled as one rigid segment: the trainer always demonstrates a neutral spine.
 *  - shoulder flex: 0 = arm along the trunk, 90 = forward horizontal, 180 = overhead.
 *    Arm vertical in the world during a hinge => flex == trunkPitch.
 *  - shoulder abd: away from the body midline.  elbow/knee: 0 = straight.
 *  - hipFlex: thigh angle forward from the root vertical (NOT relative to the trunk).
 *  - footPitch: toes-down angle of the foot relative to the world horizontal (0 = flat).
 *  - kb A/B/C: kettlebell centre offset from the hand along forearm / outward / backward (m).
 */
data class Pose(
    val rootPitch: Float = 0f, val rootRoll: Float = 0f,
    val trunkPitch: Float = 0f, val trunkSide: Float = 0f, val trunkTwist: Float = 0f, val headPitch: Float = 0f,
    val rShFlex: Float = 0f, val rShAbd: Float = 8f, val rElbow: Float = 5f,
    val lShFlex: Float = 0f, val lShAbd: Float = 8f, val lElbow: Float = 5f,
    val rHipFlex: Float = 0f, val rHipAbd: Float = 5f, val rKnee: Float = 0f, val rFootPitch: Float = 0f,
    val lHipFlex: Float = 0f, val lHipAbd: Float = 5f, val lKnee: Float = 0f, val lFootPitch: Float = 0f,
    val rKbA: Float = KB_HANG, val rKbB: Float = 0f, val rKbC: Float = 0f,
    val lKbA: Float = KB_HANG, val lKbB: Float = 0f, val lKbC: Float = 0f,
) {
    fun toArray(): FloatArray = floatArrayOf(
        rootPitch, rootRoll, trunkPitch, trunkSide, trunkTwist, headPitch,
        rShFlex, rShAbd, rElbow, lShFlex, lShAbd, lElbow,
        rHipFlex, rHipAbd, rKnee, rFootPitch, lHipFlex, lHipAbd, lKnee, lFootPitch,
        rKbA, rKbB, rKbC, lKbA, lKbB, lKbC,
    )

    /** Mirror left/right (used to demonstrate the second side of unilateral drills). */
    fun mirrored(): Pose = copy(
        rootRoll = -rootRoll, trunkSide = -trunkSide, trunkTwist = -trunkTwist,
        rShFlex = lShFlex, rShAbd = lShAbd, rElbow = lElbow, lShFlex = rShFlex, lShAbd = rShAbd, lElbow = rElbow,
        rHipFlex = lHipFlex, rHipAbd = lHipAbd, rKnee = lKnee, rFootPitch = lFootPitch,
        lHipFlex = rHipFlex, lHipAbd = rHipAbd, lKnee = rKnee, lFootPitch = rFootPitch,
        rKbA = lKbA, rKbB = lKbB, rKbC = lKbC, lKbA = rKbA, lKbB = rKbB, lKbC = rKbC,
    )

    // ---- authoring helpers ----
    fun arms(flex: Float, abd: Float = 8f, elbow: Float = 5f) =
        copy(rShFlex = flex, rShAbd = abd, rElbow = elbow, lShFlex = flex, lShAbd = abd, lElbow = elbow)
    fun rArm(flex: Float, abd: Float = 8f, elbow: Float = 5f) = copy(rShFlex = flex, rShAbd = abd, rElbow = elbow)
    fun lArm(flex: Float, abd: Float = 8f, elbow: Float = 5f) = copy(lShFlex = flex, lShAbd = abd, lElbow = elbow)
    fun legs(hipFlex: Float, knee: Float, abd: Float = rHipAbd, foot: Float = 0f) =
        copy(rHipFlex = hipFlex, rKnee = knee, rHipAbd = abd, rFootPitch = foot, lHipFlex = hipFlex, lKnee = knee, lHipAbd = abd, lFootPitch = foot)
    fun rLeg(hipFlex: Float, knee: Float, abd: Float = rHipAbd, foot: Float = 0f) = copy(rHipFlex = hipFlex, rKnee = knee, rHipAbd = abd, rFootPitch = foot)
    fun lLeg(hipFlex: Float, knee: Float, abd: Float = lHipAbd, foot: Float = 0f) = copy(lHipFlex = hipFlex, lKnee = knee, lHipAbd = abd, lFootPitch = foot)
    fun rKb(a: Float, b: Float = 0f, c: Float = 0f) = copy(rKbA = a, rKbB = b, rKbC = c)
    fun lKb(a: Float, b: Float = 0f, c: Float = 0f) = copy(lKbA = a, lKbB = b, lKbC = c)
    fun bothKb(a: Float, b: Float = 0f, c: Float = 0f) = rKb(a, b, c).lKb(a, b, c)

    companion object {
        const val KB_HANG = 0.165f
        /** Indices (in [toArray]) of rElbow, lElbow, rKnee, lKnee. */
        val HINGE_JOINT_INDICES = intArrayOf(8, 11, 14, 18)
        val STAND = Pose()

        fun fromArray(a: FloatArray) = Pose(
            a[0], a[1], a[2], a[3], a[4], a[5], a[6], a[7], a[8], a[9], a[10], a[11],
            a[12], a[13], a[14], a[15], a[16], a[17], a[18], a[19], a[20], a[21], a[22], a[23], a[24], a[25],
        )
    }
}

/** Kettlebell offset presets (along forearm, outward, backward). */
object KbOffset {
    val HANG = Triple(Pose.KB_HANG, 0f, 0f)
    /** Front rack: bell on the outside/back of the forearm, handle across the palm. */
    val RACK = Triple(-0.05f, 0.085f, 0.0f)
    /** Overhead lockout: bell rests on the back of the forearm behind the wrist. */
    val OVERHEAD = Triple(-0.03f, 0.04f, 0.11f)
}

fun Pose.rKb(o: Triple<Float, Float, Float>) = rKb(o.first, o.second, o.third)
fun Pose.lKb(o: Triple<Float, Float, Float>) = lKb(o.first, o.second, o.third)
fun Pose.bothKb(o: Triple<Float, Float, Float>) = bothKb(o.first, o.second, o.third)
