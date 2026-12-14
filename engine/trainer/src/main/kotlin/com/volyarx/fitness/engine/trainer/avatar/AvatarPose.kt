package com.volyarx.fitness.engine.trainer.avatar

import com.volyarx.fitness.engine.trainer.BodyFrame
import com.volyarx.fitness.engine.trainer.Joint
import com.volyarx.fitness.engine.trainer.Kettlebell
import com.volyarx.fitness.engine.trainer.Vec3

/**
 * Skinning pose of the avatar for one frame of the motion engine.
 * [matrices] holds one column-major 4x4 matrix per bone (rest pose -> posed world), ready for a uniform upload.
 */
class AvatarPose(val matrices: FloatArray, val kettlebells: List<Kettlebell>)

/**
 * Retargets the validated procedural skeleton ([BodyFrame]) onto the avatar's bones.
 * Each bone gets the rotation that turns its rest direction into the frame's segment direction (twist from the
 * limb's flexion axis); legs are pinned to the frame's joints (planted feet stay planted), the trunk follows the
 * pelvis/trunk orientation, arms hang from the mesh's own shoulders and the kettlebells follow the mesh's hands.
 */
class AvatarRetargeter(private val avatar: Avatar) {
    private val b = avatar.bones.associateBy { it.name }
    private fun rest(name: String) = b.getValue(name)

    fun pose(f: BodyFrame): AvatarPose {
        val out = FloatArray(avatar.bones.size * 16)
        fun put(name: String, r: FloatArray, p: Vec3, restHead: Vec3) {
            val i = b[name]?.index ?: return
            writeMatrix(out, i * 16, r, p - mul(r, restHead))
        }
        val pelvisRest = rest("pelvis").head
        val pel = f[Joint.PELVIS]
        val rootR = basis(f.rootUp, f.rootLat)
        val trunkR = basis(f.trunkUp, f.trunkLateral)
        put("pelvis", rootR, pel, pelvisRest)
        fun trunkPoint(p: Vec3) = pel + mul(trunkR, p - pelvisRest)
        for (n in listOf("spine", "chest", "clavicle_l", "clavicle_r")) put(n, trunkR, pel, pelvisRest)

        // neck & head: rotate about the (trunk-attached) base of the neck
        val neckRest = rest("neck")
        val headDir = (f[Joint.HEAD] - f[Joint.NECK]).normalized()
        val headR = rotFor(neckRest.tail - neckRest.head, Vec3.X, headDir, f.trunkLateral)
        val neckPos = trunkPoint(neckRest.head)
        put("neck", headR, neckPos, neckRest.head)
        put("head", headR, neckPos, neckRest.head)

        // arms: forward kinematics from the mesh's shoulders with the frame's segment directions
        val gripShift = HashMap<Boolean, Vec3>()
        for (left in listOf(true, false)) {
            val s = if (left) "l" else "r"
            fun j(l: Joint, r: Joint) = f[if (left) l else r]
            val axis = f.limbAxes[if (left) Joint.L_SHOULDER else Joint.R_SHOULDER] ?: f.trunkLateral
            val ua = rest("upperarm_$s"); val fa = rest("forearm_$s"); val hd = rest("hand_$s")
            val shoulder = trunkPoint(ua.head)
            val rU = rotFor(ua.tail - ua.head, Vec3.X, j(Joint.L_ELBOW, Joint.R_ELBOW) - j(Joint.L_SHOULDER, Joint.R_SHOULDER), axis)
            put("upperarm_$s", rU, shoulder, ua.head)
            val elbow = shoulder + mul(rU, fa.head - ua.head)
            val rF = rotFor(fa.tail - fa.head, Vec3.X, j(Joint.L_WRIST, Joint.R_WRIST) - j(Joint.L_ELBOW, Joint.R_ELBOW), axis)
            put("forearm_$s", rF, elbow, fa.head)
            val wrist = elbow + mul(rF, hd.head - fa.head)
            val rH = rotFor(hd.tail - hd.head, Vec3.X, j(Joint.L_HAND, Joint.R_HAND) - j(Joint.L_WRIST, Joint.R_WRIST), axis)
            put("hand_$s", rH, wrist, hd.head)
            gripShift[left] = wrist - j(Joint.L_WRIST, Joint.R_WRIST)
        }

        // legs: pinned to the frame's hip/knee/ankle so planted feet do not slide
        for (left in listOf(true, false)) {
            val s = if (left) "l" else "r"
            fun j(l: Joint, r: Joint) = f[if (left) l else r]
            val hip = j(Joint.L_HIP, Joint.R_HIP); val knee = j(Joint.L_KNEE, Joint.R_KNEE); val ankle = j(Joint.L_ANKLE, Joint.R_ANKLE)
            val limbAxis = f.limbAxes[if (left) Joint.L_HIP else Joint.R_HIP] ?: f.rootLat
            // after the planted-foot IK the real flexion axis is the normal of the hip-knee-ankle plane
            val plane = (knee - hip) cross (ankle - knee)
            val axis = if (plane.length > 0.01f) plane.normalized().let { if ((it dot limbAxis) < 0f) -it else it } else limbAxis
            val th = rest("thigh_$s"); val sh = rest("shin_$s"); val ft = rest("foot_$s")
            put("thigh_$s", rotFor(th.tail - th.head, Vec3.X, knee - hip, axis), hip, th.head)
            put("shin_$s", rotFor(sh.tail - sh.head, Vec3.X, ankle - knee, axis), knee, sh.head)
            put("foot_$s", rotFor(ft.tail - ft.head, Vec3.X, j(Joint.L_TOE, Joint.R_TOE) - ankle, limbAxis), ankle, ft.head)
        }

        val l = gripShift.getValue(true); val r = gripShift.getValue(false)
        val bells = f.kettlebells.map { kb ->
            val dl = (kb.handle - f[Joint.L_HAND]).length; val dr = (kb.handle - f[Joint.R_HAND]).length
            val shift = when {
                dl < 0.06f && dr < 0.06f -> (l + r) * 0.5f
                dl < dr -> l
                dr < 0.25f -> r
                else -> (l + r) * 0.5f
            }
            Kettlebell(kb.center + shift, kb.handle + shift, kb.radius)
        }
        return AvatarPose(out, bells)
    }

    companion object {
        /** Row-major 3x3 orthonormal basis: columns = (lateral, along, lateral x along). */
        fun basis(along: Vec3, lateral: Vec3): FloatArray {
            val y = along.normalized()
            var x = lateral - y * (lateral dot y)
            if (x.length < 1e-4f) x = (if (kotlin.math.abs(y.x) < 0.9f) Vec3.X else Vec3.Z) - y * (y dot (if (kotlin.math.abs(y.x) < 0.9f) Vec3.X else Vec3.Z))
            x = x.normalized()
            val z = x cross y
            return floatArrayOf(x.x, y.x, z.x, x.y, y.y, z.y, x.z, y.z, z.z)
        }

        /** Rotation taking a bone with rest direction/lateral to the posed direction/lateral. */
        fun rotFor(restAlong: Vec3, restLat: Vec3, along: Vec3, lat: Vec3): FloatArray =
            mulT(basis(along, lat), basis(restAlong, restLat))

        /** a * b^T for row-major 3x3. */
        private fun mulT(a: FloatArray, b: FloatArray): FloatArray {
            val r = FloatArray(9)
            for (i in 0..2) for (j in 0..2) {
                var s = 0f
                for (k in 0..2) s += a[i * 3 + k] * b[j * 3 + k]
                r[i * 3 + j] = s
            }
            return r
        }

        fun mul(r: FloatArray, v: Vec3) = Vec3(
            r[0] * v.x + r[1] * v.y + r[2] * v.z,
            r[3] * v.x + r[4] * v.y + r[5] * v.z,
            r[6] * v.x + r[7] * v.y + r[8] * v.z,
        )

        /** Column-major 4x4 from a row-major rotation and a translation. */
        private fun writeMatrix(o: FloatArray, at: Int, r: FloatArray, t: Vec3) {
            o[at] = r[0]; o[at + 1] = r[3]; o[at + 2] = r[6]; o[at + 3] = 0f
            o[at + 4] = r[1]; o[at + 5] = r[4]; o[at + 6] = r[7]; o[at + 7] = 0f
            o[at + 8] = r[2]; o[at + 9] = r[5]; o[at + 10] = r[8]; o[at + 11] = 0f
            o[at + 12] = t.x; o[at + 13] = t.y; o[at + 14] = t.z; o[at + 15] = 1f
        }
    }
}
