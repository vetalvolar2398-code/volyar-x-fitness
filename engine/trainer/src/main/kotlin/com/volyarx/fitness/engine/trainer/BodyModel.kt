package com.volyarx.fitness.engine.trainer

import com.volyarx.fitness.core.model.Muscle

/** A drawable limb/torso part: tapered capsule between two joints. */
data class BodyPart(val name: String, val from: Joint, val to: Joint, val r0: Float, val r1: Float, val flatten: Boolean = false)

/** A muscle patch drawn on top of a limb. [normal] decides from which side it is visible. */
data class MusclePatch(val muscle: Muscle, val a: Vec3, val b: Vec3, val r0: Float, val r1: Float, val normal: Vec3, val part: String)

object BodyModel {
    val parts = listOf(
        BodyPart("r_thigh", Joint.R_HIP, Joint.R_KNEE, 0.095f, 0.062f),
        BodyPart("l_thigh", Joint.L_HIP, Joint.L_KNEE, 0.095f, 0.062f),
        BodyPart("r_shin", Joint.R_KNEE, Joint.R_ANKLE, 0.062f, 0.04f),
        BodyPart("l_shin", Joint.L_KNEE, Joint.L_ANKLE, 0.062f, 0.04f),
        BodyPart("r_foot", Joint.R_HEEL, Joint.R_TOE, 0.04f, 0.032f),
        BodyPart("l_foot", Joint.L_HEEL, Joint.L_TOE, 0.04f, 0.032f),
        BodyPart("torso", Joint.PELVIS, Joint.NECK, 0.155f, 0.215f, flatten = true),
        BodyPart("neck", Joint.NECK, Joint.HEAD, 0.062f, 0.055f),
        BodyPart("head", Joint.HEAD, Joint.HEAD, 0.1f, 0.1f),
        BodyPart("r_upperarm", Joint.R_SHOULDER, Joint.R_ELBOW, 0.066f, 0.05f),
        BodyPart("l_upperarm", Joint.L_SHOULDER, Joint.L_ELBOW, 0.066f, 0.05f),
        BodyPart("r_forearm", Joint.R_ELBOW, Joint.R_WRIST, 0.05f, 0.034f),
        BodyPart("l_forearm", Joint.L_ELBOW, Joint.L_WRIST, 0.05f, 0.034f),
        BodyPart("r_hand", Joint.R_WRIST, Joint.R_HAND, 0.036f, 0.038f),
        BodyPart("l_hand", Joint.L_WRIST, Joint.L_HAND, 0.036f, 0.038f),
        BodyPart("r_delt", Joint.R_SHOULDER, Joint.R_SHOULDER, 0.075f, 0.075f),
        BodyPart("l_delt", Joint.L_SHOULDER, Joint.L_SHOULDER, 0.075f, 0.075f),
        BodyPart("pelvis", Joint.R_HIP, Joint.L_HIP, 0.11f, 0.11f),
    )

    /** Muscle patches computed for a frame. */
    fun patches(f: BodyFrame): List<MusclePatch> {
        val out = ArrayList<MusclePatch>(40)
        val up = f.trunkUp; val lat = f.trunkLateral; val fwd = f.trunkForward
        val pel = f[Joint.PELVIS]; val neck = f[Joint.NECK]
        fun at(h: Float) = pel + up * (Anthro.SPINE * h)
        // torso front
        for (s in listOf(-1f, 1f)) {
            out += MusclePatch(Muscle.CHEST, at(0.79f) + lat * (0.03f * s) + fwd * 0.135f, at(0.83f) + lat * (0.135f * s) + fwd * 0.11f, 0.055f, 0.045f, fwd, "torso")
            out += MusclePatch(Muscle.OBLIQUES, at(0.3f) + lat * (0.12f * s) + fwd * 0.04f, at(0.55f) + lat * (0.14f * s) + fwd * 0.03f, 0.04f, 0.045f, (fwd + lat * s).normalized(), "torso")
            out += MusclePatch(Muscle.LATS, at(0.45f) + lat * (0.1f * s) - fwd * 0.07f, at(0.8f) + lat * (0.16f * s) - fwd * 0.06f, 0.05f, 0.065f, (-fwd + lat * (0.6f * s)).normalized(), "torso")
            out += MusclePatch(Muscle.GLUTES, pel + lat * (0.07f * s) - fwd * 0.1f - up * 0.09f, pel + lat * (0.075f * s) - fwd * 0.095f + up * 0.0f, 0.075f, 0.06f, -fwd, "pelvis")
        }
        // six-pack: three rows of paired blocks
        for (row in 0..2) for (s in listOf(-1f, 1f)) {
            val h0 = 0.2f + row * 0.135f
            out += MusclePatch(Muscle.ABS, at(h0) + lat * (0.032f * s) + fwd * 0.112f, at(h0 + 0.1f) + lat * (0.034f * s) + fwd * 0.118f, 0.03f, 0.031f, fwd, "torso")
        }
        out += MusclePatch(Muscle.UPPER_BACK, at(0.68f) - fwd * 0.1f, at(0.9f) - fwd * 0.09f, 0.08f, 0.09f, -fwd, "torso")
        out += MusclePatch(Muscle.TRAPS, at(0.92f) - fwd * 0.04f + lat * 0.05f, at(0.92f) - fwd * 0.04f - lat * 0.05f, 0.06f, 0.06f, (up - fwd).normalized(), "torso")
        out += MusclePatch(Muscle.LOWER_BACK, at(0.08f) - fwd * 0.09f, at(0.42f) - fwd * 0.09f, 0.055f, 0.05f, -fwd, "torso")
        for (left in listOf(false, true)) {
            val s = if (left) 1f else -1f
            val hip = f[if (left) Joint.L_HIP else Joint.R_HIP]; val knee = f[if (left) Joint.L_KNEE else Joint.R_KNEE]
            val ankle = f[if (left) Joint.L_ANKLE else Joint.R_ANKLE]
            val legAxis = f.limbAxes[if (left) Joint.L_HIP else Joint.R_HIP] ?: lat
            val thighDir = (knee - hip).normalized()
            val thighFront = (thighDir cross legAxis).normalized()
            val shinDir = (ankle - knee).normalized()
            val shinFront = (shinDir cross legAxis).normalized()
            val side = if (left) "l" else "r"
            out += MusclePatch(Muscle.QUADRICEPS, Vec3.lerp(hip, knee, 0.2f) + thighFront * 0.075f, Vec3.lerp(hip, knee, 0.85f) + thighFront * 0.05f, 0.055f, 0.04f, thighFront, "${side}_thigh")
            out += MusclePatch(Muscle.HAMSTRINGS, Vec3.lerp(hip, knee, 0.25f) - thighFront * 0.065f, Vec3.lerp(hip, knee, 0.85f) - thighFront * 0.045f, 0.055f, 0.04f, -thighFront, "${side}_thigh")
            val inner = (legAxis * -s)
            out += MusclePatch(Muscle.ADDUCTORS, Vec3.lerp(hip, knee, 0.1f) + inner * 0.04f, Vec3.lerp(hip, knee, 0.6f) + inner * 0.035f, 0.045f, 0.03f, inner, "${side}_thigh")
            out += MusclePatch(Muscle.HIP_FLEXORS, hip + thighFront * 0.05f + up * 0.04f, Vec3.lerp(hip, knee, 0.2f) + thighFront * 0.05f, 0.035f, 0.035f, thighFront, "${side}_thigh")
            out += MusclePatch(Muscle.CALVES, Vec3.lerp(knee, ankle, 0.12f) - shinFront * 0.03f, Vec3.lerp(knee, ankle, 0.55f) - shinFront * 0.025f, 0.045f, 0.03f, -shinFront, "${side}_shin")

            val sh = f[if (left) Joint.L_SHOULDER else Joint.R_SHOULDER]; val el = f[if (left) Joint.L_ELBOW else Joint.R_ELBOW]
            val wr = f[if (left) Joint.L_WRIST else Joint.R_WRIST]
            val armAxis = f.limbAxes[if (left) Joint.L_SHOULDER else Joint.R_SHOULDER] ?: lat
            val upperDir = (el - sh).normalized()
            val armFront = (upperDir cross armAxis).normalized()
            out += MusclePatch(Muscle.BICEPS, Vec3.lerp(sh, el, 0.3f) + armFront * 0.03f, Vec3.lerp(sh, el, 0.85f) + armFront * 0.025f, 0.035f, 0.03f, armFront, "${side}_upperarm")
            out += MusclePatch(Muscle.TRICEPS, Vec3.lerp(sh, el, 0.25f) - armFront * 0.03f, Vec3.lerp(sh, el, 0.85f) - armFront * 0.025f, 0.037f, 0.03f, -armFront, "${side}_upperarm")
            out += MusclePatch(Muscle.FOREARMS, Vec3.lerp(el, wr, 0.1f), Vec3.lerp(el, wr, 0.6f), 0.04f, 0.033f, armFront, "${side}_forearm")
            out += MusclePatch(Muscle.FRONT_DELTS, sh + fwd * 0.035f, sh + fwd * 0.03f - up * 0.04f, 0.045f, 0.035f, fwd, "${side}_delt")
            out += MusclePatch(Muscle.SIDE_DELTS, sh + lat * (0.035f * s), sh + lat * (0.035f * s) - up * 0.05f, 0.045f, 0.035f, lat * s, "${side}_delt")
            out += MusclePatch(Muscle.REAR_DELTS, sh - fwd * 0.035f, sh - fwd * 0.03f - up * 0.04f, 0.045f, 0.035f, -fwd, "${side}_delt")
        }
        return out
    }

    // ---- mass model (Winter) ----
    private data class MassSeg(val a: Joint, val b: Joint, val fraction: Float, val comFromA: Float)

    private val massSegments = listOf(
        MassSeg(Joint.NECK, Joint.HEAD, 0.081f, 1.0f),
        MassSeg(Joint.PELVIS, Joint.NECK, 0.497f, 0.5f),
        MassSeg(Joint.R_SHOULDER, Joint.R_ELBOW, 0.028f, 0.436f), MassSeg(Joint.L_SHOULDER, Joint.L_ELBOW, 0.028f, 0.436f),
        MassSeg(Joint.R_ELBOW, Joint.R_WRIST, 0.016f, 0.43f), MassSeg(Joint.L_ELBOW, Joint.L_WRIST, 0.016f, 0.43f),
        MassSeg(Joint.R_WRIST, Joint.R_HAND, 0.006f, 0.5f), MassSeg(Joint.L_WRIST, Joint.L_HAND, 0.006f, 0.5f),
        MassSeg(Joint.R_HIP, Joint.R_KNEE, 0.1f, 0.433f), MassSeg(Joint.L_HIP, Joint.L_KNEE, 0.1f, 0.433f),
        MassSeg(Joint.R_KNEE, Joint.R_ANKLE, 0.0465f, 0.433f), MassSeg(Joint.L_KNEE, Joint.L_ANKLE, 0.0465f, 0.433f),
        MassSeg(Joint.R_HEEL, Joint.R_TOE, 0.0145f, 0.5f), MassSeg(Joint.L_HEEL, Joint.L_TOE, 0.0145f, 0.5f),
    )

    /** Combined centre of mass of body + kettlebells. */
    fun centerOfMass(f: BodyFrame, kbKg: Int): Vec3 {
        var sum = Vec3.ZERO; var m = 0f
        for (s in massSegments) {
            val mass = s.fraction * Anthro.BODY_MASS
            sum += Vec3.lerp(f[s.a], f[s.b], s.comFromA) * mass; m += mass
        }
        for (kb in f.kettlebells) { sum += kb.center * kbKg.toFloat(); m += kbKg }
        return sum * (1f / m)
    }
}
