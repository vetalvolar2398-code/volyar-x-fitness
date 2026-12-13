package com.volyarx.fitness.engine.trainer.avatar

import com.volyarx.fitness.core.model.Muscle
import com.volyarx.fitness.engine.trainer.Vec3
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.float
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Bone of the avatar skeleton in the rest pose (world space, metres, y up, character facing +z). */
class AvatarBone(val name: String, val index: Int, val head: Vec3, val tail: Vec3, val parent: String?)

/**
 * Skinned anatomical mannequin loaded from the app's GLB (built by tools/character/build_avatar.py).
 * Vertex data is kept in flat arrays so it can be uploaded to OpenGL as is or skinned on the CPU.
 */
class Avatar(
    val positions: FloatArray,
    val normals: FloatArray,
    /** Per vertex: muscle index (-1 = none). */
    val muscle: ByteArray,
    /** Per vertex: zone strength 0..1 (soft highlight edges). */
    val strength: FloatArray,
    /** Per vertex: baked ambient occlusion 0..1. */
    val ao: FloatArray,
    /** 4 bone indices per vertex. */
    val joints: ByteArray,
    /** 4 weights per vertex. */
    val weights: FloatArray,
    val indices: IntArray,
    val bones: List<AvatarBone>,
) {
    val vertexCount get() = positions.size / 3
    val triangleCount get() = indices.size / 3
    fun bone(name: String) = bones.first { it.name == name }

    companion object {
        private const val GLB_MAGIC = 0x46546C67
        private const val JSON_CHUNK = 0x4E4F534A
        private const val BIN_CHUNK = 0x004E4942

        fun parseGlb(bytes: ByteArray): Avatar {
            val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            require(bb.int == GLB_MAGIC) { "not a GLB file" }
            bb.int; bb.int
            var json: JsonObject? = null
            var bin: ByteBuffer? = null
            while (bb.remaining() >= 8) {
                val len = bb.int; val type = bb.int
                val start = bb.position()
                when (type) {
                    JSON_CHUNK -> json = Json.parseToJsonElement(String(bytes, start, len, Charsets.UTF_8)).jsonObject
                    BIN_CHUNK -> bin = ByteBuffer.wrap(bytes, start, len).slice().order(ByteOrder.LITTLE_ENDIAN)
                }
                bb.position(start + len)
            }
            val g = requireNotNull(json) { "GLB has no JSON chunk" }
            val data = requireNotNull(bin) { "GLB has no BIN chunk" }
            val accessors = g["accessors"]!!.jsonArray
            val views = g["bufferViews"]!!.jsonArray

            fun floats(acc: Int): FloatArray {
                val a = accessors[acc].jsonObject
                val v = views[a.int("bufferView")].jsonObject
                val comps = when (a.str("type")) { "SCALAR" -> 1; "VEC2" -> 2; "VEC3" -> 3; "VEC4" -> 4; "MAT4" -> 16; else -> error("type") }
                val n = a.int("count") * comps
                val off = v.intOr("byteOffset", 0) + a.intOr("byteOffset", 0)
                val out = FloatArray(n)
                when (a.int("componentType")) {
                    5126 -> for (i in 0 until n) out[i] = data.getFloat(off + i * 4)
                    5121 -> for (i in 0 until n) out[i] = (data.get(off + i).toInt() and 0xFF).toFloat()
                    5123 -> for (i in 0 until n) out[i] = (data.getShort(off + i * 2).toInt() and 0xFFFF).toFloat()
                    5125 -> for (i in 0 until n) out[i] = data.getInt(off + i * 4).toFloat()
                    else -> error("component type")
                }
                return out
            }
            fun ints(acc: Int): IntArray {
                val a = accessors[acc].jsonObject
                val v = views[a.int("bufferView")].jsonObject
                val n = a.int("count") * (if (a.str("type") == "VEC4") 4 else 1)
                val off = v.intOr("byteOffset", 0) + a.intOr("byteOffset", 0)
                return IntArray(n) { i ->
                    when (a.int("componentType")) {
                        5121 -> data.get(off + i).toInt() and 0xFF
                        5123 -> data.getShort(off + i * 2).toInt() and 0xFFFF
                        5125 -> data.getInt(off + i * 4)
                        else -> error("index type")
                    }
                }
            }

            val prim = g["meshes"]!!.jsonArray[0].jsonObject["primitives"]!!.jsonArray[0].jsonObject
            val attr = prim["attributes"]!!.jsonObject
            val pos = floats(attr.int("POSITION"))
            val nrm = floats(attr.int("NORMAL"))
            val col = floats(attr.int("COLOR_0"))
            val jnt = ints(attr.int("JOINTS_0"))
            val wgt = floats(attr.int("WEIGHTS_0"))
            val idx = ints(prim.int("indices"))
            val nv = pos.size / 3
            val muscle = ByteArray(nv) { i -> (Math.round(col[i * 4] * 64f) - 1).toByte() }
            val strength = FloatArray(nv) { i -> col[i * 4 + 1] }
            val ao = FloatArray(nv) { i -> col[i * 4 + 2] }

            val nodes = g["nodes"]!!.jsonArray
            val skin = g["skins"]!!.jsonArray[0].jsonObject
            val bones = skin["joints"]!!.jsonArray.mapIndexed { bi, e ->
                val node = nodes[e.jsonPrimitive.int].jsonObject
                val t = node["translation"]!!.jsonArray.vec()
                val extras = node["extras"]!!.jsonObject
                AvatarBone(node.str("name"), bi, t, extras["tail"]!!.jsonArray.vec(),
                    extras["parent"]?.jsonPrimitive?.let { if (it.isString) it.content else null })
            }
            return Avatar(pos, nrm, muscle, strength, ao, ByteArray(jnt.size) { jnt[it].toByte() }, wgt, idx, bones)
        }

        private fun JsonObject.int(k: String) = this[k]!!.jsonPrimitive.int
        private fun JsonObject.intOr(k: String, d: Int) = this[k]?.jsonPrimitive?.int ?: d
        private fun JsonObject.str(k: String) = this[k]!!.jsonPrimitive.content
        private fun JsonArray.vec() = Vec3(this[0].jsonPrimitive.float, this[1].jsonPrimitive.float, this[2].jsonPrimitive.float)
    }
}

/** Bit mask of muscles for the highlight (bit = Muscle.ordinal). */
fun Set<Muscle>.toMask(): Int = fold(0) { m, mu -> m or (1 shl mu.ordinal) }
