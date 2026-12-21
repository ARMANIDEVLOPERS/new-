package com.example.engine

import android.opengl.GLES20
import android.util.Log

/**
 * Lightweight, rock-solid OpenGL ES 2.0 shader programs compatible with hardware GPUs
 * and software SwiftShader emulators alike.
 */
object ShaderProgram {
  private const val TAG = "ShaderProgram"

  // Lit + emissive + hemisphere ambient + exponential atmospheric fog vertex-color shader
  private const val LIT_VERTEX_SHADER = """
    uniform mat4 uMVPMatrix;
    uniform mat4 uModelMatrix;
    uniform vec3 uLightDir;
    uniform vec3 uLightColor;
    uniform vec3 uAmbientColor;
    uniform vec3 uTintColor;
    uniform float uEmissive;
    uniform float uAlpha;

    attribute vec3 aPosition;
    attribute vec3 aNormal;
    attribute vec3 aColor;

    varying vec3 vColor;
    varying float vFogDist;
    varying float vAlpha;

    void main() {
      vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
      gl_Position = uMVPMatrix * vec4(aPosition, 1.0);
      vec3 wn = uModelMatrix[0].xyz * aNormal.x + uModelMatrix[1].xyz * aNormal.y + uModelMatrix[2].xyz * aNormal.z;
      float nLen = max(length(wn), 0.0001);
      vec3 worldNormal = wn / nLen;
      float lLen = max(length(uLightDir), 0.0001);
      float ndl = max(dot(worldNormal, uLightDir / lLen), 0.0);
      // Subtle rim / sky hemisphere wrap so shadow sides retain crisp readable form
      float hemi = worldNormal.y * 0.22 + 0.78;
      vec3 lit = aColor * uTintColor * (uAmbientColor * hemi + uLightColor * ndl * 0.92);
      vec3 emissiveCol = aColor * uTintColor * (1.0 + uEmissive * 0.45);
      vColor = mix(lit, emissiveCol, clamp(uEmissive, 0.0, 1.0));
      vFogDist = gl_Position.w;
      vAlpha = uAlpha;
    }
  """

  private const val LIT_FRAGMENT_SHADER = """
    precision mediump float;
    uniform vec3 uFogColor;
    uniform float uFogDensity;

    varying vec3 vColor;
    varying float vFogDist;
    varying float vAlpha;

    void main() {
      float fd = max(vFogDist, 0.0) * uFogDensity;
      float f = exp(-fd * fd);
      float fogFactor = clamp(1.0 - f, 0.0, 1.0);
      vec3 finalCol = mix(vColor, uFogColor, fogFactor);
      gl_FragColor = vec4(finalCol, vAlpha);
    }
  """

  // Full-screen vertical sky gradient shader (with sun horizon glow baked cleanly)
  private const val SKY_VERTEX_SHADER = """
    attribute vec2 aPosition;
    varying vec2 vUv;
    void main() {
      vUv = aPosition * 0.5 + 0.5;
      gl_Position = vec4(aPosition, 0.9999, 1.0);
    }
  """

  private const val SKY_FRAGMENT_SHADER = """
    precision mediump float;
    uniform vec3 uSkyTop;
    uniform vec3 uSkyMid;
    uniform vec3 uSkyHorizon;
    uniform vec3 uSunColor;
    uniform vec2 uSunPos;
    uniform float uAspect;
    uniform float uHorizonY;

    varying vec2 vUv;

    void main() {
      float t = clamp((vUv.y - uHorizonY) / max(1.0 - uHorizonY, 0.01), 0.0, 1.0);
      vec3 col = t < 0.42
        ? mix(uSkyHorizon, uSkyMid, t / 0.42)
        : mix(uSkyMid, uSkyTop, (t - 0.42) / 0.58);
      if (vUv.y < uHorizonY) {
        col = uSkyHorizon;
      }
      vec2 diff = vec2((vUv.x - uSunPos.x) * uAspect, vUv.y - uSunPos.y);
      float dist = length(diff);
      float glow = exp(-dist * 4.2) * 0.55;
      float disc = smoothstep(0.105, 0.092, dist);
      col += uSunColor * glow;
      col = mix(col, uSunColor * 1.15, disc * 0.95);
      gl_FragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
    }
  """

  class LitShader(val program: Int) {
    val uMVPMatrix = GLES20.glGetUniformLocation(program, "uMVPMatrix")
    val uModelMatrix = GLES20.glGetUniformLocation(program, "uModelMatrix")
    val uLightDir = GLES20.glGetUniformLocation(program, "uLightDir")
    val uLightColor = GLES20.glGetUniformLocation(program, "uLightColor")
    val uAmbientColor = GLES20.glGetUniformLocation(program, "uAmbientColor")
    val uTintColor = GLES20.glGetUniformLocation(program, "uTintColor")
    val uEmissive = GLES20.glGetUniformLocation(program, "uEmissive")
    val uAlpha = GLES20.glGetUniformLocation(program, "uAlpha")
    val uFogColor = GLES20.glGetUniformLocation(program, "uFogColor")
    val uFogDensity = GLES20.glGetUniformLocation(program, "uFogDensity")

    val aPosition = GLES20.glGetAttribLocation(program, "aPosition")
    val aNormal = GLES20.glGetAttribLocation(program, "aNormal")
    val aColor = GLES20.glGetAttribLocation(program, "aColor")
  }

  class SkyShader(val program: Int) {
    val uSkyTop = GLES20.glGetUniformLocation(program, "uSkyTop")
    val uSkyMid = GLES20.glGetUniformLocation(program, "uSkyMid")
    val uSkyHorizon = GLES20.glGetUniformLocation(program, "uSkyHorizon")
    val uSunColor = GLES20.glGetUniformLocation(program, "uSunColor")
    val uSunPos = GLES20.glGetUniformLocation(program, "uSunPos")
    val uAspect = GLES20.glGetUniformLocation(program, "uAspect")
    val uHorizonY = GLES20.glGetUniformLocation(program, "uHorizonY")
    val aPosition = GLES20.glGetAttribLocation(program, "aPosition")
  }

  fun createLitShader(): LitShader = LitShader(linkProgram(LIT_VERTEX_SHADER, LIT_FRAGMENT_SHADER))
  fun createSkyShader(): SkyShader = SkyShader(linkProgram(SKY_VERTEX_SHADER, SKY_FRAGMENT_SHADER))

  private fun linkProgram(vertSrc: String, fragSrc: String): Int {
    val vert = compileShader(GLES20.GL_VERTEX_SHADER, vertSrc)
    val frag = compileShader(GLES20.GL_FRAGMENT_SHADER, fragSrc)
    val program = GLES20.glCreateProgram()
    GLES20.glAttachShader(program, vert)
    GLES20.glAttachShader(program, frag)
    GLES20.glLinkProgram(program)
    val linkStatus = IntArray(1)
    GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linkStatus, 0)
    if (linkStatus[0] == 0) {
      Log.e(TAG, "Program link error: ${GLES20.glGetProgramInfoLog(program)}")
    }
    GLES20.glDeleteShader(vert)
    GLES20.glDeleteShader(frag)
    return program
  }

  private fun compileShader(type: Int, source: String): Int {
    val shader = GLES20.glCreateShader(type)
    GLES20.glShaderSource(shader, source)
    GLES20.glCompileShader(shader)
    val status = IntArray(1)
    GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
    if (status[0] == 0) {
      Log.e(TAG, "Shader compile error: ${GLES20.glGetShaderInfoLog(shader)}")
    }
    return shader
  }
}
