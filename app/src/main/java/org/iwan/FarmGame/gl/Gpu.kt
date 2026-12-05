package org.iwan.FarmGame.gl

import android.opengl.GLES30 as GL
import java.nio.ByteBuffer
import java.nio.ByteOrder

class Mesh(b: MeshBuilder) {
    private val vbo: Int
    val count = b.vertexCount

    init {
        val ids = IntArray(1)
        GL.glGenBuffers(1, ids, 0)
        vbo = ids[0]
        if (count > 0) {
            val buf = ByteBuffer.allocateDirect(b.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
            buf.put(b.data, 0, b.size).position(0)
            GL.glBindBuffer(GL.GL_ARRAY_BUFFER, vbo)
            GL.glBufferData(GL.GL_ARRAY_BUFFER, b.size * 4, buf, GL.GL_STATIC_DRAW)
            GL.glBindBuffer(GL.GL_ARRAY_BUFFER, 0)
        }
    }

    fun draw() {
        if (count == 0) return
        GL.glBindBuffer(GL.GL_ARRAY_BUFFER, vbo)
        GL.glEnableVertexAttribArray(0)
        GL.glEnableVertexAttribArray(1)
        GL.glEnableVertexAttribArray(2)
        GL.glVertexAttribPointer(0, 3, GL.GL_FLOAT, false, STRIDE * 4, 0)
        GL.glVertexAttribPointer(1, 3, GL.GL_FLOAT, false, STRIDE * 4, 12)
        GL.glVertexAttribPointer(2, 4, GL.GL_FLOAT, false, STRIDE * 4, 24)
        GL.glDrawArrays(GL.GL_TRIANGLES, 0, count)
    }

    fun release() {
        GL.glDeleteBuffers(1, intArrayOf(vbo), 0)
    }
}

class Shader {
    val program: Int
    val uVP: Int
    val uModel: Int
    val uMode: Int
    val uTime: Int
    val uSunDir: Int
    val uSunCol: Int
    val uSkyCol: Int
    val uGroundCol: Int
    val uFogCol: Int
    val uFog: Int
    val uCam: Int
    val uTint: Int
    val uHorizon: Int
    val uZenith: Int
    val uCenter: Int

    init {
        val vs = compile(GL.GL_VERTEX_SHADER, VERTEX)
        val fs = compile(GL.GL_FRAGMENT_SHADER, FRAGMENT)
        program = GL.glCreateProgram()
        GL.glAttachShader(program, vs)
        GL.glAttachShader(program, fs)
        GL.glBindAttribLocation(program, 0, "aPos")
        GL.glBindAttribLocation(program, 1, "aNor")
        GL.glBindAttribLocation(program, 2, "aCol")
        GL.glLinkProgram(program)
        val ok = IntArray(1)
        GL.glGetProgramiv(program, GL.GL_LINK_STATUS, ok, 0)
        if (ok[0] == 0) throw RuntimeException("Link shader gagal: " + GL.glGetProgramInfoLog(program))
        fun u(n: String) = GL.glGetUniformLocation(program, n)
        uVP = u("uVP"); uModel = u("uModel"); uMode = u("uMode"); uTime = u("uTime")
        uSunDir = u("uSunDir"); uSunCol = u("uSunCol"); uSkyCol = u("uSkyCol")
        uGroundCol = u("uGroundCol"); uFogCol = u("uFogCol"); uFog = u("uFog")
        uCam = u("uCam"); uTint = u("uTint"); uHorizon = u("uHorizon"); uZenith = u("uZenith")
        uCenter = u("uCenter")
    }

    private fun compile(type: Int, src: String): Int {
        val s = GL.glCreateShader(type)
        GL.glShaderSource(s, src)
        GL.glCompileShader(s)
        val ok = IntArray(1)
        GL.glGetShaderiv(s, GL.GL_COMPILE_STATUS, ok, 0)
        if (ok[0] == 0) throw RuntimeException("Compile shader gagal: " + GL.glGetShaderInfoLog(s))
        return s
    }

    companion object {
        // uMode: 0 = diterangi, 1 = langit, 2 = tanpa cahaya (bayangan, awan), 3 = air beriak,
        // 4 = air terjun mengalir (tirai air mancur, berputar di sekitar uCenter)
        private const val VERTEX = """#version 300 es
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNor;
layout(location = 2) in vec4 aCol;
uniform mat4 uVP;
uniform mat4 uModel;
uniform int uMode;
uniform float uTime;
out vec3 vNor;
out vec4 vCol;
out vec3 vWorld;
out float vH;
void main() {
    vec4 w = uModel * vec4(aPos, 1.0);
    if (uMode == 3) {
        w.y += sin(uTime * 1.7 + w.x * 2.1) * 0.015 + cos(uTime * 1.3 + w.z * 2.7) * 0.015;
    }
    vWorld = w.xyz;
    vNor = mat3(uModel) * aNor;
    vCol = aCol;
    vH = aPos.y;
    gl_Position = uVP * w;
}
"""

        private const val FRAGMENT = """#version 300 es
precision highp float;
precision highp int;
in vec3 vNor;
in vec4 vCol;
in vec3 vWorld;
in float vH;
uniform int uMode;
uniform float uTime;
uniform vec3 uSunDir;
uniform vec3 uSunCol;
uniform vec3 uSkyCol;
uniform vec3 uGroundCol;
uniform vec3 uFogCol;
uniform vec2 uFog;
uniform vec3 uCam;
uniform vec4 uTint;
uniform vec3 uHorizon;
uniform vec3 uZenith;
uniform vec3 uCenter;
out vec4 outColor;
void main() {
    if (uMode == 4) {
        vec2 d = vWorld.xz - uCenter.xz;
        float ang = atan(d.y, d.x);
        float streak = 0.5 + 0.5 * sin(ang * 23.0 + sin(ang * 5.0 + uTime * 0.7) * 2.5);
        float flow = fract(vH * 2.4 + uTime * 1.9 + streak * 0.4);
        float band = smoothstep(0.0, 0.2, flow) * (1.0 - smoothstep(0.45, 0.9, flow));
        float foam = 1.0 - smoothstep(0.36, 0.6, vH);
        vec3 lit = vCol.rgb * (uSkyCol * 1.3 + uSunCol * 0.7);
        vec3 c = mix(lit, vec3(1.0), clamp(band * 0.5 + foam * 0.45, 0.0, 1.0));
        float a = vCol.a * (0.3 + 0.45 * streak + 0.25 * band + 0.3 * foam);
        float dist = length(uCam - vWorld);
        float f = clamp((dist - uFog.x) / (uFog.y - uFog.x), 0.0, 1.0);
        c = mix(c * uTint.rgb, uFogCol, f * f * (3.0 - 2.0 * f));
        outColor = vec4(c, clamp(a, 0.0, 1.0) * uTint.a);
        return;
    }
    if (uMode == 1) {
        float t = clamp(vH, 0.0, 1.0);
        vec3 c = mix(uHorizon, uZenith, pow(t, 0.55));
        outColor = vec4(c, 1.0);
        return;
    }
    if (uMode == 2) {
        outColor = vec4(vCol.rgb * uTint.rgb, vCol.a * uTint.a);
        return;
    }
    vec3 n = normalize(vNor);
    vec3 v = normalize(uCam - vWorld);
    float ndl = dot(n, uSunDir);
    float wrap = max((ndl + 0.3) / 1.3, 0.0);
    vec3 amb = mix(uGroundCol, uSkyCol, n.y * 0.5 + 0.5);
    vec3 c = vCol.rgb * (amb + uSunCol * wrap);
    if (uMode == 3) {
        vec3 h = normalize(uSunDir + v);
        float spec = pow(max(dot(vec3(0.0, 1.0, 0.0), h), 0.0), 60.0);
        c += uSunCol * spec * 0.6;
    }
    float rim = pow(1.0 - max(dot(n, v), 0.0), 3.0);
    c += uSkyCol * rim * 0.12;
    float dist = length(uCam - vWorld);
    float f = clamp((dist - uFog.x) / (uFog.y - uFog.x), 0.0, 1.0);
    c = mix(c * uTint.rgb, uFogCol, f * f * (3.0 - 2.0 * f));
    outColor = vec4(c, vCol.a * uTint.a);
}
"""
    }
}
