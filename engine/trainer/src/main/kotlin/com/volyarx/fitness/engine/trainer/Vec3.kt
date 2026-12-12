package com.volyarx.fitness.engine.trainer

import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Minimal 3D vector. World: x = character's left, y = up, z = character's forward (towards default camera). */
data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    operator fun unaryMinus() = Vec3(-x, -y, -z)
    infix fun dot(o: Vec3) = x * o.x + y * o.y + z * o.z
    infix fun cross(o: Vec3) = Vec3(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x)
    val length: Float get() = sqrt(x * x + y * y + z * z)
    fun normalized(): Vec3 { val l = length; return if (l < 1e-6f) this else this * (1f / l) }

    companion object {
        val ZERO = Vec3(0f, 0f, 0f)
        val X = Vec3(1f, 0f, 0f)
        val Y = Vec3(0f, 1f, 0f)
        val Z = Vec3(0f, 0f, 1f)
        fun lerp(a: Vec3, b: Vec3, t: Float) = a + (b - a) * t
    }
}

/** Row-major 3x3 rotation matrix. */
class Mat3(private val m: FloatArray) {
    operator fun times(v: Vec3) = Vec3(
        m[0] * v.x + m[1] * v.y + m[2] * v.z,
        m[3] * v.x + m[4] * v.y + m[5] * v.z,
        m[6] * v.x + m[7] * v.y + m[8] * v.z,
    )

    operator fun times(o: Mat3): Mat3 {
        val r = FloatArray(9)
        for (i in 0..2) for (j in 0..2) {
            var s = 0f
            for (k in 0..2) s += m[i * 3 + k] * o.m[k * 3 + j]
            r[i * 3 + j] = s
        }
        return Mat3(r)
    }

    companion object {
        val IDENTITY = Mat3(floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f))
        private fun rad(deg: Float) = Math.toRadians(deg.toDouble())

        /** Positive angle moves +y towards +z (pitch forward). */
        fun rx(deg: Float): Mat3 { val a = rad(deg); val c = cos(a).toFloat(); val s = sin(a).toFloat()
            return Mat3(floatArrayOf(1f, 0f, 0f, 0f, c, -s, 0f, s, c)) }

        /** Positive angle moves +z towards +x (turn to the character's left). */
        fun ry(deg: Float): Mat3 { val a = rad(deg); val c = cos(a).toFloat(); val s = sin(a).toFloat()
            return Mat3(floatArrayOf(c, 0f, s, 0f, 1f, 0f, -s, 0f, c)) }

        /** Positive angle moves +y towards -x. */
        fun rz(deg: Float): Mat3 { val a = rad(deg); val c = cos(a).toFloat(); val s = sin(a).toFloat()
            return Mat3(floatArrayOf(c, -s, 0f, s, c, 0f, 0f, 0f, 1f)) }

        /** Rodrigues rotation of [v] around unit [axis]. */
        fun rotate(v: Vec3, axis: Vec3, deg: Float): Vec3 {
            val a = rad(deg); val c = cos(a).toFloat(); val s = sin(a).toFloat()
            val k = axis.normalized()
            return v * c + (k cross v) * s + k * ((k dot v) * (1 - c))
        }
    }
}
