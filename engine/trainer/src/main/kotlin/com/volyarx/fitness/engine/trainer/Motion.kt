package com.volyarx.fitness.engine.trainer

/** A key pose at normalized cycle time [t] (0..1). [hold] makes the motion settle on this key (zero velocity). */
data class Key(val t: Float, val pose: Pose, val hold: Boolean = false)

/** Suggested camera orbit angle (degrees, 0 = front, 90 = character's left side). */
enum class CameraPreset(val yaw: Float, val pitch: Float) {
    FRONT(0f, 8f), THREE_QUARTER(35f, 10f), SIDE(80f, 6f), HIGH_THREE_QUARTER(40f, 28f), SIDE_HIGH(70f, 24f)
}

/**
 * A looping exercise animation for the procedural trainer.
 * The first and last keys must describe the same pose so the loop is seamless.
 */
data class Motion(
    val id: String,
    val cycleMs: Long,
    val keys: List<Key>,
    val hold: KbHold,
    val anchor: Anchor = Anchor.FEET,
    val groundAll: Boolean = false,
    val camera: CameraPreset = CameraPreset.THREE_QUARTER,
    val turnout: Float = 10f,
    /** Ballistic drills get a wider balance tolerance (momentum is not modelled). */
    val ballistic: Boolean = false,
    /** Number of reps shown per cycle (normally 1). */
    val repsPerCycle: Int = 1,
    /** True when the drill is authored for the right side and mirrored for the left. */
    val unilateral: Boolean = false,
    /** Feet stay flat and fixed during the whole cycle (checked). False for marching / lunges. */
    val feetPlanted: Boolean = true,
    /** Phase at which the bell must rest on (touch) the floor, e.g. the bottom of a deadlift. */
    val kbFloorAt: Float? = null,
    /** Forward offsets (m) of the planted right/left feet for split stances (midpoint should be 0). */
    val stanceZ: Pair<Float, Float> = 0f to 0f,
) {
    init {
        require(keys.size >= 2) { "$id: needs at least two keys" }
        require(keys.first().t == 0f && keys.last().t == 1f) { "$id: keys must span 0..1" }
        require(keys.zipWithNext().all { (a, b) -> b.t > a.t }) { "$id: key times must increase" }
    }

    fun mirrored(): Motion = copy(
        keys = keys.map { it.copy(pose = it.pose.mirrored()) },
        hold = hold.mirrored(), anchor = anchor.mirrored(), stanceZ = stanceZ.second to stanceZ.first,
    )

    /** Pose at normalized phase [phase] (wraps). Cubic Hermite with Catmull-Rom tangents over the loop. */
    fun poseAt(phase: Float): Pose {
        val t = ((phase % 1f) + 1f) % 1f
        val i = keys.indexOfLast { it.t <= t }.coerceIn(0, keys.size - 2)
        val k0 = keys[i]; val k1 = keys[i + 1]
        val span = k1.t - k0.t
        val u = ((t - k0.t) / span).coerceIn(0f, 1f)
        val p0 = k0.pose.toArray(); val p1 = k1.pose.toArray()
        val m0 = tangent(i, span); val m1 = tangent(i + 1, span)
        val u2 = u * u; val u3 = u2 * u
        val h00 = 2 * u3 - 3 * u2 + 1; val h10 = u3 - 2 * u2 + u
        val h01 = -2 * u3 + 3 * u2; val h11 = u3 - u2
        val out = FloatArray(p0.size) { n -> h00 * p0[n] + h10 * m0[n] + h01 * p1[n] + h11 * m1[n] }
        // Hinge joints cannot hyper-extend: clamp spline overshoot of elbows and knees.
        for (n in Pose.HINGE_JOINT_INDICES) out[n] = out[n].coerceAtLeast(0f)
        return Pose.fromArray(out)
    }

    /** Tangent at key [i] scaled for a segment of length [span]; the loop is periodic (last key == first key). */
    private fun tangent(i: Int, span: Float): FloatArray {
        val n = keys.size - 1
        val p = i % n
        val size = keys[p].pose.toArray().size
        if (keys[i].hold || keys[p].hold) return FloatArray(size)
        val prevIdx = (p - 1 + n) % n
        val nextIdx = (p + 1) % n
        val prevT = keys[prevIdx].t - if (p == 0) 1f else 0f
        val nextT = keys[nextIdx].t + if (p + 1 == n) 1f else 0f
        val prev = keys[prevIdx].pose.toArray()
        val next = keys[nextIdx].pose.toArray()
        val denom = nextT - prevT
        return FloatArray(size) { k -> (next[k] - prev[k]) / denom * span }
    }

    /** Stance (hip abduction right/left) taken from the first key; planted feet stay at this stance. */
    val stance: Pair<Float, Float> get() = keys.first().pose.let { it.rHipAbd to it.lHipAbd }

    fun frameAt(phase: Float, kbKg: Int = 16): BodyFrame =
        Skeleton.solve(poseAt(phase), hold, anchor, groundAll, kbKg, turnout, stance, stanceZ)
}
