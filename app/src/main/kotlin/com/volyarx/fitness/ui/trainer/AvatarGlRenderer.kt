package com.volyarx.fitness.ui.trainer

import android.content.Context
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.util.Log
import com.volyarx.fitness.engine.trainer.BodyFrame
import com.volyarx.fitness.engine.trainer.Camera
import com.volyarx.fitness.engine.trainer.Joint
import com.volyarx.fitness.engine.trainer.SceneBuilder
import com.volyarx.fitness.engine.trainer.Vec3
import com.volyarx.fitness.engine.trainer.avatar.Avatar
import com.volyarx.fitness.engine.trainer.avatar.AvatarLook
import com.volyarx.fitness.engine.trainer.avatar.AvatarRetargeter
import com.volyarx.fitness.engine.trainer.avatar.KettlebellMesh
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs

/** What the GL thread should draw next. Written by Compose, read by the renderer. */
class AvatarScene(
    val frame: BodyFrame,
    val camera: Camera,
    val highlightMask: Int,
    val pulse: Float,
    val background: Boolean,
    /** Colour the view is cleared with when there is no gradient background (ARGB). */
    val clearArgb: Int,
)

/**
 * OpenGL ES 3.0 renderer of the skinned avatar: GPU skinning (up to 24 bones), per-pixel lighting identical to
 * [AvatarLook], green highlight of the working muscles, procedural kettlebells and a soft floor shadow.
 */
class AvatarGlRenderer(private val avatar: Avatar) : GLSurfaceView.Renderer {
    @Volatile var scene: AvatarScene? = null
    private val retarget = AvatarRetargeter(avatar)
    private var width = 1
    private var height = 1

    private var skinProg = 0
    private var flatProg = 0
    private var bodyVbo = 0
    private var bodyIbo = 0
    private var dynVbo = 0
    private var dynIbo = 0
    private var bodyVao = 0
    private var dynVao = 0
    private var flatVbo = 0
    private var flatVao = 0

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        skinProg = program(SKIN_VS, SKIN_FS)
        flatProg = program(FLAT_VS, FLAT_FS)
        val ids = IntArray(5)
        GLES30.glGenBuffers(5, ids, 0)
        bodyVbo = ids[0]; bodyIbo = ids[1]; dynVbo = ids[2]; dynIbo = ids[3]; flatVbo = ids[4]
        val vaos = IntArray(3)
        GLES30.glGenVertexArrays(3, vaos, 0)
        bodyVao = vaos[0]; dynVao = vaos[1]; flatVao = vaos[2]

        // ---- avatar: interleaved pos(3) nrm(3) col(4) joints(4 floats) weights(4) = 18 floats
        val nv = avatar.vertexCount
        val buf = floatBuffer(nv * STRIDE_F)
        for (v in 0 until nv) {
            for (k in 0..2) buf.put(avatar.positions[v * 3 + k])
            for (k in 0..2) buf.put(avatar.normals[v * 3 + k])
            buf.put((avatar.muscle[v] + 1) / 64f); buf.put(avatar.strength[v]); buf.put(avatar.ao[v]); buf.put(1f)
            for (k in 0..3) buf.put((avatar.joints[v * 4 + k].toInt() and 0xFF).toFloat())
            for (k in 0..3) buf.put(avatar.weights[v * 4 + k])
        }
        buf.position(0)
        GLES30.glBindVertexArray(bodyVao)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, bodyVbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, nv * STRIDE_F * 4, buf, GLES30.GL_STATIC_DRAW)
        val ib = ByteBuffer.allocateDirect(avatar.indices.size * 4).order(ByteOrder.nativeOrder()).asIntBuffer()
        ib.put(avatar.indices).position(0)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, bodyIbo)
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, avatar.indices.size * 4, ib, GLES30.GL_STATIC_DRAW)
        skinAttributes()
        GLES30.glBindVertexArray(dynVao)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, dynVbo)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, dynIbo)
        skinAttributes()
        GLES30.glBindVertexArray(flatVao)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, flatVbo)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 7 * 4, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 4, GLES30.GL_FLOAT, false, 7 * 4, 3 * 4)
        GLES30.glBindVertexArray(0)
    }

    private fun skinAttributes() {
        val stride = STRIDE_F * 4
        GLES30.glEnableVertexAttribArray(0); GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1); GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 12)
        GLES30.glEnableVertexAttribArray(2); GLES30.glVertexAttribPointer(2, 4, GLES30.GL_FLOAT, false, stride, 24)
        GLES30.glEnableVertexAttribArray(3); GLES30.glVertexAttribPointer(3, 4, GLES30.GL_FLOAT, false, stride, 40)
        GLES30.glEnableVertexAttribArray(4); GLES30.glVertexAttribPointer(4, 4, GLES30.GL_FLOAT, false, stride, 56)
    }

    override fun onSurfaceChanged(gl: GL10?, w: Int, h: Int) {
        width = w.coerceAtLeast(1); height = h.coerceAtLeast(1)
        GLES30.glViewport(0, 0, width, height)
    }

    override fun onDrawFrame(gl: GL10?) {
        val s = scene
        val c = s?.clearArgb ?: 0xFF08090B.toInt()
        GLES30.glClearColor(((c shr 16) and 0xFF) / 255f, ((c shr 8) and 0xFF) / 255f, (c and 0xFF) / 255f, 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
        if (s == null) return
        val pr = SceneBuilder.Projector(s.camera, width.toFloat(), height.toFloat())
        val vp = pr.viewProj()
        GLES30.glDisable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        if (s.background) drawBackground()
        drawShadow(s.frame, vp)
        GLES30.glDisable(GLES30.GL_BLEND)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glDepthFunc(GLES30.GL_LEQUAL)
        GLES30.glDisable(GLES30.GL_CULL_FACE)

        val pose = retarget.pose(s.frame)
        GLES30.glUseProgram(skinProg)
        GLES30.glUniformMatrix4fv(uni(skinProg, "uViewProj"), 1, false, vp, 0)
        val cam = pr.cameraPos
        GLES30.glUniform3f(uni(skinProg, "uCam"), cam.x, cam.y, cam.z)
        GLES30.glUniform3f(uni(skinProg, "uKey"), AvatarLook.KEY.x, AvatarLook.KEY.y, AvatarLook.KEY.z)
        GLES30.glUniform3f(uni(skinProg, "uFill"), AvatarLook.FILL.x, AvatarLook.FILL.y, AvatarLook.FILL.z)
        GLES30.glUniform1i(uni(skinProg, "uMask"), s.highlightMask)
        GLES30.glUniform1f(uni(skinProg, "uPulse"), s.pulse)
        // body
        GLES30.glUniform1i(uni(skinProg, "uSkinned"), 1)
        GLES30.glUniform3f(uni(skinProg, "uBase"), AvatarLook.SKIN[0], AvatarLook.SKIN[1], AvatarLook.SKIN[2])
        GLES30.glUniformMatrix4fv(uni(skinProg, "uBones"), avatar.bones.size, false, pose.matrices, 0)
        GLES30.glBindVertexArray(bodyVao)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, avatar.indices.size, GLES30.GL_UNSIGNED_INT, 0)
        // kettlebells (world-space geometry rebuilt each frame; a few hundred vertices)
        if (pose.kettlebells.isNotEmpty()) {
            GLES30.glUniform1i(uni(skinProg, "uSkinned"), 0)
            GLES30.glUniform3f(uni(skinProg, "uBase"), AvatarLook.IRON[0] + 0.02f, AvatarLook.IRON[1] + 0.02f, AvatarLook.IRON[2] + 0.02f)
            GLES30.glUniform1i(uni(skinProg, "uMask"), 0)
            GLES30.glBindVertexArray(dynVao)
            for (kb in pose.kettlebells) {
                val m = KettlebellMesh.build(kb)
                val n = m.positions.size / 3
                val fb = floatBuffer(n * STRIDE_F)
                for (v in 0 until n) {
                    for (k in 0..2) fb.put(m.positions[v * 3 + k])
                    for (k in 0..2) fb.put(m.normals[v * 3 + k])
                    fb.put(0f); fb.put(0f); fb.put(1f); fb.put(1f)
                    fb.put(0f); fb.put(0f); fb.put(0f); fb.put(0f)
                    fb.put(1f); fb.put(0f); fb.put(0f); fb.put(0f)
                }
                fb.position(0)
                GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, dynVbo)
                GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, n * STRIDE_F * 4, fb, GLES30.GL_STREAM_DRAW)
                val ib = ByteBuffer.allocateDirect(m.indices.size * 4).order(ByteOrder.nativeOrder()).asIntBuffer()
                ib.put(m.indices).position(0)
                GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, dynIbo)
                GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, m.indices.size * 4, ib, GLES30.GL_STREAM_DRAW)
                GLES30.glDrawElements(GLES30.GL_TRIANGLES, m.indices.size, GLES30.GL_UNSIGNED_INT, 0)
            }
        }
        GLES30.glBindVertexArray(0)
        val err = GLES30.glGetError()
        if (err != GLES30.GL_NO_ERROR) Log.w("AvatarGl", "GL error $err")
    }

    private fun drawBackground() {
        // vertical gradient Surface (#20242A) -> AMOLED black (#08090B), in clip space
        val top = floatArrayOf(0x20 / 255f, 0x24 / 255f, 0x2A / 255f, 1f)
        val bottom = floatArrayOf(0x08 / 255f, 0x09 / 255f, 0x0B / 255f, 1f)
        val q = floatArrayOf(
            -1f, -1f, 0f, *bottom, 1f, -1f, 0f, *bottom, -1f, 1f, 0f, *top,
            1f, -1f, 0f, *bottom, 1f, 1f, 0f, *top, -1f, 1f, 0f, *top,
        )
        drawFlat(q, IDENTITY, GLES30.GL_TRIANGLES)
    }

    private fun drawShadow(f: BodyFrame, vp: FloatArray) {
        val pel = f[Joint.PELVIS]
        val feet = (f[Joint.L_ANKLE] + f[Joint.R_ANKLE]) * 0.5f
        val c = Vec3((pel.x + feet.x) / 2, 0.002f, (pel.z + feet.z) / 2)
        val rx = 0.42f + abs(f[Joint.L_ANKLE].x - f[Joint.R_ANKLE].x) * 0.5f
        val rz = 0.3f + abs(f[Joint.L_ANKLE].z - f[Joint.R_ANKLE].z) * 0.5f
        val seg = 32
        val list = ArrayList<Float>((seg + 2) * 7)
        fun v(p: Vec3, a: Float) { list += p.x; list += p.y; list += p.z; list += 0f; list += 0f; list += 0f; list += a }
        v(c, 0.55f)
        for (i in 0..seg) {
            val t = i * 2 * Math.PI / seg
            v(c + Vec3((kotlin.math.cos(t) * rx).toFloat(), 0f, (kotlin.math.sin(t) * rz).toFloat()), 0f)
        }
        drawFlat(list.toFloatArray(), vp, GLES30.GL_TRIANGLE_FAN)
    }

    private fun drawFlat(data: FloatArray, mvp: FloatArray, mode: Int) {
        GLES30.glUseProgram(flatProg)
        GLES30.glUniformMatrix4fv(uni(flatProg, "uMvp"), 1, false, mvp, 0)
        GLES30.glBindVertexArray(flatVao)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, flatVbo)
        val fb = floatBuffer(data.size); fb.put(data).position(0)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, data.size * 4, fb, GLES30.GL_STREAM_DRAW)
        GLES30.glDrawArrays(mode, 0, data.size / 7)
        GLES30.glBindVertexArray(0)
    }

    private val uniforms = HashMap<Pair<Int, String>, Int>()
    private fun uni(p: Int, name: String) = uniforms.getOrPut(p to name) { GLES30.glGetUniformLocation(p, name) }

    companion object {
        private const val STRIDE_F = 18
        private val IDENTITY = floatArrayOf(1f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 1f)

        private fun floatBuffer(n: Int): FloatBuffer = ByteBuffer.allocateDirect(n * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()

        private fun shader(type: Int, src: String): Int {
            val s = GLES30.glCreateShader(type)
            GLES30.glShaderSource(s, src)
            GLES30.glCompileShader(s)
            val ok = IntArray(1)
            GLES30.glGetShaderiv(s, GLES30.GL_COMPILE_STATUS, ok, 0)
            if (ok[0] == 0) Log.e("AvatarGl", "shader: " + GLES30.glGetShaderInfoLog(s))
            return s
        }

        private fun program(vs: String, fs: String): Int {
            val p = GLES30.glCreateProgram()
            GLES30.glAttachShader(p, shader(GLES30.GL_VERTEX_SHADER, vs))
            GLES30.glAttachShader(p, shader(GLES30.GL_FRAGMENT_SHADER, fs))
            GLES30.glLinkProgram(p)
            val ok = IntArray(1)
            GLES30.glGetProgramiv(p, GLES30.GL_LINK_STATUS, ok, 0)
            if (ok[0] == 0) Log.e("AvatarGl", "link: " + GLES30.glGetProgramInfoLog(p))
            return p
        }

        // Same lighting model as AvatarLook.shade (keep in sync).
        const val SKIN_VS = """#version 300 es
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNrm;
layout(location = 2) in vec4 aCol;
layout(location = 3) in vec4 aJnt;
layout(location = 4) in vec4 aWgt;
uniform mat4 uBones[24];
uniform mat4 uViewProj;
uniform int uSkinned;
uniform int uMask;
uniform float uPulse;
out vec3 vN;
out vec3 vP;
out float vAo;
out float vHl;
void main() {
    vec4 p = vec4(aPos, 1.0);
    vec3 n = aNrm;
    if (uSkinned == 1) {
        mat4 s = aWgt.x * uBones[int(aJnt.x)] + aWgt.y * uBones[int(aJnt.y)] + aWgt.z * uBones[int(aJnt.z)] + aWgt.w * uBones[int(aJnt.w)];
        p = s * p;
        n = mat3(s) * n;
    }
    int mu = int(aCol.r * 64.0 + 0.5) - 1;
    vHl = (mu >= 0 && ((uMask >> mu) & 1) == 1) ? aCol.g * uPulse : 0.0;
    vAo = aCol.b;
    vN = n;
    vP = p.xyz;
    gl_Position = uViewProj * p;
}
"""
        const val SKIN_FS = """#version 300 es
precision mediump float;
in vec3 vN;
in vec3 vP;
in float vAo;
in float vHl;
uniform vec3 uCam;
uniform vec3 uKey;
uniform vec3 uFill;
uniform vec3 uBase;
out vec4 frag;
void main() {
    vec3 n = normalize(vN);
    vec3 v = normalize(uCam - vP);
    float dk = max(0.0, dot(n, uKey));
    float df = max(0.0, dot(n, uFill));
    float occl = 0.35 + 0.65 * vAo;
    vec3 h = normalize(uKey + v);
    float spec = pow(max(0.0, dot(n, h)), 28.0) * 0.16 * occl;
    float rim = pow(1.0 - abs(dot(n, v)), 3.0) * 0.22;
    float light = (0.30 + 0.78 * dk) * occl + 0.18 * df;
    vec3 c = uBase * light + vec3(spec + rim * 0.9);
    vec3 lime = vec3(0.714, 0.98, 0.263);
    vec3 lit = lime * (0.45 + 0.75 * dk) * occl + lime * 0.18;
    c = c + (lit - c) * (0.88 * vHl) + lime * 0.08 * vHl;
    frag = vec4(clamp(c, 0.0, 1.0), 1.0);
}
"""
        const val FLAT_VS = """#version 300 es
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec4 aCol;
uniform mat4 uMvp;
out vec4 vCol;
void main() { vCol = aCol; gl_Position = uMvp * vec4(aPos, 1.0); }
"""
        const val FLAT_FS = """#version 300 es
precision mediump float;
in vec4 vCol;
out vec4 frag;
void main() { frag = vCol; }
"""
    }
}

/** GLSurfaceView hosting [AvatarGlRenderer]; redraws only when a new [AvatarScene] is posted. */
class AvatarGlView(context: Context, avatar: Avatar) : GLSurfaceView(context) {
    private val renderer = AvatarGlRenderer(avatar)
    init {
        setEGLContextClientVersion(3)
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        preserveEGLContextOnPause = true
        setRenderer(renderer)
        renderMode = RENDERMODE_WHEN_DIRTY
    }
    fun show(scene: AvatarScene) {
        renderer.scene = scene
        requestRender()
    }
}
