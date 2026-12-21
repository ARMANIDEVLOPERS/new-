package com.example.engine

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.os.SystemClock
import com.example.model.CameraView
import com.example.model.CarSpec
import com.example.model.GameCatalog
import com.example.model.GameScreen
import com.example.model.PickupType
import com.example.model.TrackTheme
import com.example.model.TrafficType
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/**
 * High-performance OpenGL ES 2.0 3D highway renderer.
 * Renders sky gradient + glowing sun, rolling/curving 4-lane highway, guardrails,
 * track-themed scenery (palms/towers/pines/arches/mountains), traffic, spinning pickups,
 * sculpted multi-part player supercar with nitro flames & shield dome, and spark particles.
 */
class HighwayRenderer(
  private val sim: GameSimulation,
  private val onHudFrame: () -> Unit
) : GLSurfaceView.Renderer {

  @Volatile var trackTheme: TrackTheme = GameCatalog.TRACKS.first()
  @Volatile var cameraView: CameraView = CameraView.CHASE

  private lateinit var litShader: ShaderProgram.LitShader
  private lateinit var skyShader: ShaderProgram.SkyShader
  private lateinit var skyQuadBuffer: FloatBuffer

  // Cached car meshes keyed by car id
  private val carMeshes = HashMap<String, CarMeshSet>()

  // Shared environment & entity meshes
  private val trafficBodies = HashMap<TrafficType, GlMesh>()
  private val trafficLights = HashMap<TrafficType, GlMesh>()
  private val trafficWheels = HashMap<TrafficType, GlMesh>()
  private lateinit var coinMesh: GlMesh
  private lateinit var nitroMesh: GlMesh
  private lateinit var shieldOrbMesh: GlMesh
  private lateinit var shieldBubbleMesh: GlMesh
  private lateinit var sparkCubeMesh: GlMesh
  private lateinit var shadowMesh: GlMesh
  private lateinit var palmMesh: GlMesh
  private lateinit var pineMesh: GlMesh
  private lateinit var towerMesh: GlMesh
  private lateinit var mountainMesh: GlMesh
  private lateinit var streetLightWarm: GlMesh
  private lateinit var streetLightNeon: GlMesh
  private lateinit var archStandard: GlMesh
  private lateinit var archNeon: GlMesh

  // Pre-allocated dynamic road ribbon buffer (zero GC per frame!)
  private val roadAccum = MeshAccumulator(64000)
  private var roadBuffer: FloatBuffer = ByteBuffer.allocateDirect(64000 * 4)
    .order(ByteOrder.nativeOrder())
    .asFloatBuffer()

  // Reusable 4x4 matrices
  private val projMatrix = FloatArray(16)
  private val viewMatrix = FloatArray(16)
  private val vpMatrix = FloatArray(16)
  private val modelMatrix = FloatArray(16)
  private val mvpMatrix = FloatArray(16)

  private var aspectRatio = 0.56f
  private var lastFrameNanos = 0L
  private var lastHudDispatchMs = 0L
  private var smoothCamX = 0f
  private var smoothCamRoll = 0f
  private var currentFov = 58f
  private var ready = false

  override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
    GLES20.glClearColor(0.05f, 0.08f, 0.16f, 1.0f)
    GLES20.glEnable(GLES20.GL_DEPTH_TEST)
    GLES20.glDepthFunc(GLES20.GL_LEQUAL)
    GLES20.glDisable(GLES20.GL_CULL_FACE)
    GLES20.glEnable(GLES20.GL_BLEND)
    GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

    litShader = ShaderProgram.createLitShader()
    skyShader = ShaderProgram.createSkyShader()

    val skyVerts = floatArrayOf(
      -1f, -1f,
      1f, -1f,
      -1f, 1f,
      1f, 1f
    )
    skyQuadBuffer = ByteBuffer.allocateDirect(skyVerts.size * 4)
      .order(ByteOrder.nativeOrder())
      .asFloatBuffer()
      .apply {
        put(skyVerts)
        position(0)
      }

    carMeshes.clear()
    for (car in GameCatalog.CARS) {
      carMeshes[car.id] = MeshBuilder.buildPlayerCar(car)
    }

    trafficBodies.clear()
    trafficLights.clear()
    trafficWheels.clear()
    for (t in TrafficType.entries) {
      trafficBodies[t] = MeshBuilder.buildTrafficBody(t)
      trafficLights[t] = MeshBuilder.buildTrafficLights(t)
      trafficWheels[t] = MeshBuilder.buildTrafficWheels(t)
    }

    coinMesh = MeshBuilder.buildCoin()
    nitroMesh = MeshBuilder.buildNitroCan()
    shieldOrbMesh = MeshBuilder.buildShieldOrb()
    shieldBubbleMesh = MeshBuilder.buildShieldBubble()
    sparkCubeMesh = MeshBuilder.buildSparkCube()
    shadowMesh = MeshBuilder.buildContactShadow()
    palmMesh = MeshBuilder.buildPalmTree()
    pineMesh = MeshBuilder.buildPineTree()
    towerMesh = MeshBuilder.buildTower()
    mountainMesh = MeshBuilder.buildMountain()
    streetLightWarm = MeshBuilder.buildStreetLight(false)
    streetLightNeon = MeshBuilder.buildStreetLight(true)
    archStandard = MeshBuilder.buildHighwayArch(false)
    archNeon = MeshBuilder.buildHighwayArch(true)

    lastFrameNanos = System.nanoTime()
    ready = true
  }

  override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
    val safeW = width.coerceAtLeast(1)
    val safeH = height.coerceAtLeast(1)
    GLES20.glViewport(0, 0, safeW, safeH)
    aspectRatio = safeW.toFloat() / safeH.toFloat()
  }

  override fun onDrawFrame(gl: GL10?) {
    if (!ready) return

    val nowNanos = System.nanoTime()
    val dt = if (lastFrameNanos == 0L) 0.016f else ((nowNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
    lastFrameNanos = nowNanos

    sim.step(dt)

    val theme = trackTheme
    GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

    // 1. Setup projection & camera
    val isGarage = sim.screen == GameScreen.GARAGE
    val targetFov = when {
      isGarage -> 44f
      cameraView == CameraView.HOOD -> 68f + sim.fovBoost
      cameraView == CameraView.CLOSE -> 64f + sim.fovBoost
      else -> 58f + sim.fovBoost
    }
    currentFov += (targetFov - currentFov) * (dt * 7f).coerceIn(0f, 1f)
    Matrix.perspectiveM(projMatrix, 0, currentFov, aspectRatio, 0.6f, 280f)

    setupCamera(dt, isGarage)
    Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

    // 2. Render full-screen atmospheric sky gradient + sun glow
    drawSky(theme, isGarage)

    // 3. Configure lit shader uniforms
    GLES20.glUseProgram(litShader.program)
    GLES20.glUniform3f(litShader.uLightDir, theme.lightDir[0], theme.lightDir[1], theme.lightDir[2])
    GLES20.glUniform3f(litShader.uLightColor, theme.lightColorRgb[0], theme.lightColorRgb[1], theme.lightColorRgb[2])
    GLES20.glUniform3f(litShader.uAmbientColor, theme.ambientRgb[0], theme.ambientRgb[1], theme.ambientRgb[2])
    GLES20.glUniform3f(litShader.uFogColor, theme.fogRgb[0], theme.fogRgb[1], theme.fogRgb[2])
    GLES20.glUniform1f(litShader.uFogDensity, theme.fogDensity)
    GLES20.glUniform1f(litShader.uAlpha, 1.0f)

    // 4. Distant mountain horizon ring
    drawHorizonMountains(theme)

    // 5. Dynamic curving & rolling 3D road ribbon
    drawRoadRibbon(theme)

    // 6. Trackside scenery (trees, skyscrapers, streetlights, overhead highway arches)
    drawScenery(theme)

    // 7. Traffic vehicles (skipped when showcasing in garage so hero car steals the frame)
    if (!isGarage) {
      drawTraffic()
      drawPickups()
    }

    // 8. Sculpted playable hero car (hidden in hood view except minimal hood feel, shown everywhere else)
    if (isGarage || cameraView != CameraView.HOOD) {
      drawPlayerCar(sim.carSpec, isGarage)
    }

    // 9. Spark / nitro flame / crash particles
    drawParticles()

    // Throttle HUD callback to ~24Hz so Compose never stalls the 60fps GL thread
    val nowMs = SystemClock.uptimeMillis()
    if (nowMs - lastHudDispatchMs >= 42L) {
      lastHudDispatchMs = nowMs
      onHudFrame()
    }
  }

  private fun setupCamera(dt: Float, isGarage: Boolean) {
    val shakeX = if (sim.shakeIntensity > 0f) (sin(sim.timeElapsed * 73f) * sim.shakeIntensity * 0.45f) else 0f
    val shakeY = if (sim.shakeIntensity > 0f) (cos(sim.timeElapsed * 91f) * sim.shakeIntensity * 0.35f) else 0f

    if (isGarage) {
      val radius = if (aspectRatio > 1.2f) 6.8f else 8.1f
      val angle = sim.garageOrbitAngle
      val camX = sin(angle) * radius
      val camZ = cos(angle) * radius
      val camY = 2.45f + sin(angle * 0.5f) * 0.18f
      Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, 0f, 0.72f, -0.15f, 0f, 1f, 0f)
      smoothCamRoll = 0f
      return
    }

    val targetCamX = when (cameraView) {
      CameraView.HOOD -> sim.playerX
      else -> sim.playerX * 0.80f
    }
    smoothCamX += (targetCamX - smoothCamX) * (dt * 10f).coerceIn(0f, 1f)

    val lookAheadZ = 34f
    val curveLookX = RoadMath.curveOffsetX(sim.distance + lookAheadZ, sim.distance) * 0.42f
    val hillLookY = RoadMath.hillOffsetY(sim.distance + lookAheadZ, sim.distance) * 0.35f

    val targetRoll = -sim.steerVisual * 0.055f + RoadMath.currentCurvature(sim.distance) * 6.5f
    smoothCamRoll += (targetRoll - smoothCamRoll) * (dt * 6f).coerceIn(0f, 1f)
    val upX = sin(smoothCamRoll)
    val upY = cos(smoothCamRoll)

    when (cameraView) {
      CameraView.CHASE -> {
        val eyeZ = 8.4f + if (sim.isNitroActive) 0.9f else 0f
        val eyeY = if (sim.screen == GameScreen.HOME) 3.9f else 3.75f
        Matrix.setLookAtM(
          viewMatrix, 0,
          smoothCamX + shakeX, eyeY + shakeY, eyeZ,
          sim.playerX * 0.72f + curveLookX, 1.35f + hillLookY, -lookAheadZ,
          upX, upY, 0f
        )
      }
      CameraView.CLOSE -> {
        val eyeZ = 6.2f + if (sim.isNitroActive) 0.6f else 0f
        Matrix.setLookAtM(
          viewMatrix, 0,
          smoothCamX + shakeX, 2.55f + shakeY, eyeZ,
          sim.playerX * 0.85f + curveLookX, 1.25f + hillLookY, -lookAheadZ,
          upX, upY, 0f
        )
      }
      CameraView.HOOD -> {
        Matrix.setLookAtM(
          viewMatrix, 0,
          sim.playerX + shakeX, 1.48f + shakeY, -0.8f,
          sim.playerX + curveLookX * 1.15f, 1.15f + hillLookY, -lookAheadZ - 12f,
          upX, upY, 0f
        )
      }
    }
  }

  private fun drawSky(theme: TrackTheme, isGarage: Boolean) {
    GLES20.glDepthMask(false)
    GLES20.glDisableVertexAttribArray(litShader.aNormal)
    GLES20.glDisableVertexAttribArray(litShader.aColor)
    GLES20.glUseProgram(skyShader.program)
    GLES20.glUniform3f(skyShader.uSkyTop, theme.skyTopRgb[0], theme.skyTopRgb[1], theme.skyTopRgb[2])
    GLES20.glUniform3f(skyShader.uSkyMid, theme.skyMidRgb[0], theme.skyMidRgb[1], theme.skyMidRgb[2])
    GLES20.glUniform3f(skyShader.uSkyHorizon, theme.skyHorizonRgb[0], theme.skyHorizonRgb[1], theme.skyHorizonRgb[2])
    GLES20.glUniform3f(skyShader.uSunColor, theme.sunRgb[0], theme.sunRgb[1], theme.sunRgb[2])
    val sunShiftX = if (isGarage) 0.50f else (0.50f + RoadMath.currentCurvature(sim.distance) * 30f).coerceIn(0.28f, 0.72f)
    val horizonY = if (isGarage) 0.42f else 0.50f
    GLES20.glUniform2f(skyShader.uSunPos, sunShiftX, horizonY + theme.sunHeight)
    GLES20.glUniform1f(skyShader.uAspect, aspectRatio)
    GLES20.glUniform1f(skyShader.uHorizonY, horizonY)

    skyQuadBuffer.position(0)
    GLES20.glEnableVertexAttribArray(skyShader.aPosition)
    GLES20.glVertexAttribPointer(skyShader.aPosition, 2, GLES20.GL_FLOAT, false, 8, skyQuadBuffer)
    GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
    GLES20.glDepthMask(true)
  }

  private fun drawHorizonMountains(theme: TrackTheme) {
    val peakCount = 12
    val baseR = when {
      theme.isAlpine -> 0.42f
      theme.isNight -> 0.14f
      else -> 0.30f
    }
    val baseG = when {
      theme.isAlpine -> 0.52f
      theme.isNight -> 0.08f
      else -> 0.18f
    }
    val baseB = when {
      theme.isAlpine -> 0.66f
      theme.isNight -> 0.28f
      else -> 0.32f
    }
    setLitTint(baseR, baseG, baseB, emissive = if (theme.isNight) 0.25f else 0.10f)
    for (i in 0 until peakCount) {
      val angle = -1.25f + (i.toFloat() / (peakCount - 1)) * 2.50f
      val dist = 165f
      val mx = sin(angle) * dist + RoadMath.curveOffsetX(sim.distance + dist, sim.distance) * 0.45f
      val mz = -cos(angle) * dist
      val heightScale = 0.85f + (sin(i * 2.37f) * 0.5f + 0.5f) * 1.45f
      val widthScale = 1.15f + (cos(i * 1.91f) * 0.5f + 0.5f) * 0.7f
      drawMeshAt(mountainMesh, mx, -2.5f, mz, sx = widthScale, sy = heightScale, sz = widthScale)
    }
  }

  private fun drawRoadRibbon(theme: TrackTheme) {
    roadAccum.clear()
    val d = sim.distance
    val segLen = RoadMath.SEGMENT_LENGTH
    val firstIndex = floor(d / segLen).toInt() - RoadMath.BEHIND_SEGMENTS
    val lastIndex = firstIndex + RoadMath.VISIBLE_SEGMENTS + RoadMath.BEHIND_SEGMENTS

    val halfRoad = RoadMath.HALF_ROAD_WIDTH
    val kerbOut = halfRoad + RoadMath.KERB_WIDTH
    val railX = RoadMath.GUARDRAIL_X
    val groundOut = 64f

    for (idx in firstIndex until lastIndex) {
      val wz0 = idx * segLen
      val wz1 = (idx + 1) * segLen
      val rz0 = -(wz0 - d)
      val rz1 = -(wz1 - d)

      val cx0 = RoadMath.curveOffsetX(wz0, d)
      val cx1 = RoadMath.curveOffsetX(wz1, d)
      val cy0 = RoadMath.hillOffsetY(wz0, d)
      val cy1 = RoadMath.hillOffsetY(wz1, d)

      val bandEven = (idx and 1) == 0
      val road = if (bandEven) theme.roadRgb else theme.roadAltRgb
      val gnd = if (bandEven) theme.groundRgb else theme.groundAltRgb
      val kerb = if (bandEven) theme.kerbARgb else theme.kerbBRgb

      // Wide outer ground plane left & right
      roadAccum.quadWithNormal(
        cx0 - groundOut, cy0 - 0.08f, rz0,
        cx0 - kerbOut, cy0 - 0.08f, rz0,
        cx1 - kerbOut, cy1 - 0.08f, rz1,
        cx1 - groundOut, cy1 - 0.08f, rz1,
        0f, 1f, 0f, gnd[0], gnd[1], gnd[2]
      )
      roadAccum.quadWithNormal(
        cx0 + kerbOut, cy0 - 0.08f, rz0,
        cx0 + groundOut, cy0 - 0.08f, rz0,
        cx1 + groundOut, cy1 - 0.08f, rz1,
        cx1 + kerbOut, cy1 - 0.08f, rz1,
        0f, 1f, 0f, gnd[0], gnd[1], gnd[2]
      )

      // Asphalt highway deck
      roadAccum.quadWithNormal(
        cx0 - halfRoad, cy0, rz0,
        cx0 + halfRoad, cy0, rz0,
        cx1 + halfRoad, cy1, rz1,
        cx1 - halfRoad, cy1, rz1,
        0f, 1f, 0f, road[0], road[1], road[2]
      )

      // Rumble kerbs left & right
      roadAccum.quadWithNormal(
        cx0 - kerbOut, cy0 + 0.02f, rz0,
        cx0 - halfRoad, cy0 + 0.02f, rz0,
        cx1 - halfRoad, cy1 + 0.02f, rz1,
        cx1 - kerbOut, cy1 + 0.02f, rz1,
        0f, 1f, 0f, kerb[0], kerb[1], kerb[2]
      )
      roadAccum.quadWithNormal(
        cx0 + halfRoad, cy0 + 0.02f, rz0,
        cx0 + kerbOut, cy0 + 0.02f, rz0,
        cx1 + kerbOut, cy1 + 0.02f, rz1,
        cx1 + halfRoad, cy1 + 0.02f, rz1,
        0f, 1f, 0f, kerb[0], kerb[1], kerb[2]
      )

      // Continuous glowing shoulder strips
      val sh = theme.shoulderRgb
      val shW = 0.19f
      roadAccum.quadWithNormal(
        cx0 - halfRoad + 0.10f, cy0 + 0.03f, rz0,
        cx0 - halfRoad + 0.10f + shW, cy0 + 0.03f, rz0,
        cx1 - halfRoad + 0.10f + shW, cy1 + 0.03f, rz1,
        cx1 - halfRoad + 0.10f, cy1 + 0.03f, rz1,
        0f, 1f, 0f, sh[0], sh[1], sh[2]
      )
      roadAccum.quadWithNormal(
        cx0 + halfRoad - 0.10f - shW, cy0 + 0.03f, rz0,
        cx0 + halfRoad - 0.10f, cy0 + 0.03f, rz0,
        cx1 + halfRoad - 0.10f, cy1 + 0.03f, rz1,
        cx1 + halfRoad - 0.10f - shW, cy1 + 0.03f, rz1,
        0f, 1f, 0f, sh[0], sh[1], sh[2]
      )

      // Dashed white/cyan lane dividers
      if (idx % 2 == 0) {
        val ln = theme.laneLineRgb
        val lw = 0.10f
        for (divider in 1 until RoadMath.LANE_COUNT) {
          val lx = -halfRoad + divider * RoadMath.LANE_WIDTH
          roadAccum.quadWithNormal(
            cx0 + lx - lw, cy0 + 0.03f, rz0,
            cx0 + lx + lw, cy0 + 0.03f, rz0,
            cx1 + lx + lw, cy1 + 0.03f, rz1,
            cx1 + lx - lw, cy1 + 0.03f, rz1,
            0f, 1f, 0f, ln[0], ln[1], ln[2]
          )
        }
      }

      // Low steel guardrails on both sides
      val gr = theme.guardrailRgb
      val grTop = 0.72f
      val grBot = 0.34f
      roadAccum.quadWithNormal(
        cx0 - railX, cy0 + grBot, rz0,
        cx0 - railX, cy0 + grTop, rz0,
        cx1 - railX, cy1 + grTop, rz1,
        cx1 - railX, cy1 + grBot, rz1,
        1f, 0f, 0f, gr[0], gr[1], gr[2]
      )
      roadAccum.quadWithNormal(
        cx0 + railX, cy0 + grTop, rz0,
        cx0 + railX, cy0 + grBot, rz0,
        cx1 + railX, cy1 + grBot, rz1,
        cx1 + railX, cy1 + grTop, rz1,
        -1f, 0f, 0f, gr[0], gr[1], gr[2]
      )
    }

    // Grow buffer if ever needed
    val floatCount = roadAccum.floatCount()
    if (floatCount > roadBuffer.capacity()) {
      roadBuffer = ByteBuffer.allocateDirect(floatCount * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
    }
    roadBuffer.position(0)
    roadBuffer.put(roadAccum.rawData(), 0, floatCount)
    roadBuffer.position(0)

    Matrix.setIdentityM(modelMatrix, 0)
    Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
    GLES20.glUniformMatrix4fv(litShader.uModelMatrix, 1, false, modelMatrix, 0)
    GLES20.glUniformMatrix4fv(litShader.uMVPMatrix, 1, false, mvpMatrix, 0)
    setLitTint(1f, 1f, 1f, emissive = if (theme.isNight) 0.38f else 0.16f)

    val stride = GlMesh.FLOATS_PER_VERTEX * 4
    roadBuffer.position(0)
    GLES20.glEnableVertexAttribArray(litShader.aPosition)
    GLES20.glVertexAttribPointer(litShader.aPosition, 3, GLES20.GL_FLOAT, false, stride, roadBuffer)
    roadBuffer.position(3)
    GLES20.glEnableVertexAttribArray(litShader.aNormal)
    GLES20.glVertexAttribPointer(litShader.aNormal, 3, GLES20.GL_FLOAT, false, stride, roadBuffer)
    roadBuffer.position(6)
    GLES20.glEnableVertexAttribArray(litShader.aColor)
    GLES20.glVertexAttribPointer(litShader.aColor, 3, GLES20.GL_FLOAT, false, stride, roadBuffer)
    GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, floatCount / GlMesh.FLOATS_PER_VERTEX)
  }

  private fun drawScenery(theme: TrackTheme) {
    val d = sim.distance
    val segLen = RoadMath.SEGMENT_LENGTH
    val firstIndex = floor(d / segLen).toInt() - 2
    val lastIndex = firstIndex + RoadMath.VISIBLE_SEGMENTS

    val lightMesh = if (theme.isNight) streetLightNeon else streetLightWarm
    val archMesh = if (theme.hasNeonArches) archNeon else archStandard

    for (idx in firstIndex..lastIndex) {
      val wz = idx * segLen
      val rz = -(wz - d)
      val cx = RoadMath.curveOffsetX(wz, d)
      val cy = RoadMath.hillOffsetY(wz, d)

      // Overhead speed arches / gantries
      val archStep = if (theme.hasNeonArches) 12 else 18
      if (idx > 0 && idx % archStep == 0) {
        setLitTint(1f, 1f, 1f, emissive = if (theme.hasNeonArches) 0.55f else 0.18f)
        drawMeshAt(archMesh, cx, cy, rz)
      }

      // Streetlights every 5 segments on alternating sides
      if (idx % 5 == 0) {
        setLitTint(1f, 1f, 1f, emissive = if (theme.isNight) 0.50f else 0.16f)
        drawMeshAt(lightMesh, cx - RoadMath.GUARDRAIL_X - 0.8f, cy, rz, rotYDeg = 0f)
        drawMeshAt(lightMesh, cx + RoadMath.GUARDRAIL_X + 0.8f, cy, rz, rotYDeg = 180f)
      }

      // Track-specific rich roadside props
      if (idx % 3 == 0) {
        val hash = abs(idx * 2654435761L).toInt()
        val leftDist = RoadMath.GUARDRAIL_X + 4.5f + (hash % 5) * 1.4f
        val rightDist = RoadMath.GUARDRAIL_X + 4.5f + ((hash / 7) % 5) * 1.4f
        val scaleVar = 0.86f + ((hash % 11) / 22f)

        when {
          theme.isAlpine -> {
            setLitTint(1f, 1f, 1f, emissive = 0.0f)
            drawMeshAt(pineMesh, cx - leftDist, cy, rz, sx = scaleVar, sy = scaleVar, sz = scaleVar)
            drawMeshAt(pineMesh, cx + rightDist, cy, rz, sx = scaleVar * 1.08f, sy = scaleVar * 1.12f, sz = scaleVar * 1.08f)
          }
          theme.isNight -> {
            val hScale = 0.7f + ((hash % 13) / 10f)
            val tintAlt = (idx / 3) % 2 == 0
            if (tintAlt) {
              setLitTint(0.18f, 0.16f, 0.36f, emissive = 0.18f)
            } else {
              setLitTint(0.12f, 0.24f, 0.42f, emissive = 0.20f)
            }
            drawMeshAt(towerMesh, cx - leftDist - 3.5f, cy, rz, sx = 1.0f, sy = hScale, sz = 1.0f)
            val hScaleR = 0.7f + (((hash / 5) % 13) / 10f)
            setLitTint(0.24f, 0.14f, 0.38f, emissive = 0.22f)
            drawMeshAt(towerMesh, cx + rightDist + 3.5f, cy, rz, sx = 1.0f, sy = hScaleR, sz = 1.0f)
          }
          else -> {
            // Sunset coastal highway: palm trees close + sunset towers further out!
            setLitTint(1f, 1f, 1f, emissive = 0.05f)
            drawMeshAt(palmMesh, cx - leftDist, cy, rz, rotYDeg = (hash % 360).toFloat(), sx = scaleVar, sy = scaleVar, sz = scaleVar)
            drawMeshAt(palmMesh, cx + rightDist, cy, rz, rotYDeg = ((hash + 140) % 360).toFloat(), sx = scaleVar, sy = scaleVar, sz = scaleVar)
            if (idx % 9 == 0) {
              val hScale = 0.65f + ((hash % 9) / 8f)
              setLitTint(0.26f, 0.16f, 0.30f, emissive = 0.10f)
              drawMeshAt(towerMesh, cx - leftDist - 12f, cy, rz, sx = 1.2f, sy = hScale, sz = 1.2f)
              drawMeshAt(towerMesh, cx + rightDist + 12f, cy, rz, sx = 1.2f, sy = hScale * 0.9f, sz = 1.2f)
            }
          }
        }
      }
    }
  }

  private fun drawTraffic() {
    val d = sim.distance
    for (t in sim.traffic) {
      if (!t.active) continue
      val relZ = t.worldZ - d
      if (relZ < -14f || relZ > 215f) continue

      val rz = -relZ
      val roadX = RoadMath.curveOffsetX(t.worldZ, d)
      val roadY = RoadMath.hillOffsetY(t.worldZ, d)
      val px = roadX + t.x

      // Soft ground shadow
      setLitTint(0.02f, 0.02f, 0.05f, emissive = 0.0f)
      drawMeshAt(shadowMesh, px, roadY, rz, sx = t.type.width * 0.56f, sy = 1f, sz = t.type.length * 0.54f)

      // Tinted traffic body
      val body = trafficBodies[t.type] ?: continue
      setLitTint(t.r, t.g, t.b, emissive = if (trackTheme.isNight) 0.16f else 0.05f)
      drawMeshAt(body, px, roadY, rz)

      // Wheels
      val wheels = trafficWheels[t.type]
      if (wheels != null) {
        setLitTint(1f, 1f, 1f, emissive = 0.0f)
        drawMeshAt(wheels, px, roadY, rz)
      }

      // Glowing red taillights
      val lights = trafficLights[t.type]
      if (lights != null) {
        setLitTint(1f, 1f, 1f, emissive = 0.95f)
        drawMeshAt(lights, px, roadY, rz)
      }
    }
  }

  private fun drawPickups() {
    val d = sim.distance
    for (p in sim.pickups) {
      if (!p.active) continue
      val relZ = p.worldZ - d
      if (relZ < -10f || relZ > 195f) continue

      val rz = -relZ
      val roadX = RoadMath.curveOffsetX(p.worldZ, d)
      val roadY = RoadMath.hillOffsetY(p.worldZ, d)
      val px = roadX + p.x
      val bobY = roadY + 0.95f + sin(p.phase) * 0.22f
      val rotY = p.phase * 58f

      when (p.type) {
        PickupType.COIN -> {
          setLitTint(1.0f, 0.90f, 0.35f, emissive = 0.72f)
          drawMeshAt(coinMesh, px, bobY, rz, rotYDeg = rotY)
        }
        PickupType.NITRO -> {
          setLitTint(0.2f, 0.96f, 1.0f, emissive = 0.85f)
          drawMeshAt(nitroMesh, px, bobY + 0.1f, rz, rotYDeg = rotY * 0.8f, rotZDeg = 18f)
        }
        PickupType.SHIELD -> {
          setLitTint(0.2f, 1.0f, 0.65f, emissive = 0.85f)
          drawMeshAt(shieldOrbMesh, px, bobY + 0.05f, rz, rotYDeg = -rotY * 0.9f)
        }
      }
    }
  }

  private fun drawPlayerCar(spec: CarSpec, isGarage: Boolean) {
    val meshSet = carMeshes[spec.id] ?: return
    val x = if (isGarage) 0f else sim.playerX
    val z = 0f
    val y = if (isGarage) 0f else 0f

    // Ground contact shadow
    setLitTint(0.02f, 0.02f, 0.05f, emissive = 0.0f)
    drawMeshAt(meshSet.shadowMesh, x, y, z)

    val rollDeg = Math.toDegrees(sim.rollAngle.toDouble()).toFloat()
    val pitchDeg = Math.toDegrees(sim.pitchAngle.toDouble()).toFloat()
    val yawDeg = -sim.steerVisual * 7.5f

    // Build shared car transform matrix
    Matrix.setIdentityM(modelMatrix, 0)
    Matrix.translateM(modelMatrix, 0, x, y, z)
    Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
    Matrix.rotateM(modelMatrix, 0, rollDeg, 0f, 0f, 1f)
    Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)

    // Blink briefly when invulnerable after shield break
    val flicker = sim.invulnerableTimer > 0f && !isGarage && ((sim.timeElapsed * 18f).toInt() % 2 == 0)
    val bodyTint = if (flicker) 1.35f else 1.0f

    Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
    GLES20.glUniformMatrix4fv(litShader.uModelMatrix, 1, false, modelMatrix, 0)
    GLES20.glUniformMatrix4fv(litShader.uMVPMatrix, 1, false, mvpMatrix, 0)
    setLitTint(bodyTint, bodyTint, bodyTint, emissive = if (trackTheme.isNight) 0.22f else 0.08f)
    meshSet.bodyMesh.draw(litShader)

    // Emissive taillights, headlights, neon underglow
    val brakeGlow = if (sim.isBraking) 1.45f else 1.0f
    setLitTint(brakeGlow, 1.0f, 1.0f, emissive = if (sim.isBraking) 1.0f else 0.88f)
    meshSet.emissiveMesh.draw(litShader)

    // 4 Spinning (and front-steering!) 3D wheels
    val wheelDeg = -Math.toDegrees(sim.wheelSpin.toDouble()).toFloat() % 360f
    val steerWheelDeg = -sim.steerVisual * 22f
    val wxPositions = floatArrayOf(-0.96f, 0.96f, -0.96f, 0.96f)
    val wzPositions = floatArrayOf(-1.38f, -1.38f, 1.38f, 1.38f)
    setLitTint(1f, 1f, 1f, emissive = 0.05f)
    for (i in 0..3) {
      Matrix.setIdentityM(modelMatrix, 0)
      Matrix.translateM(modelMatrix, 0, x, y, z)
      Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
      Matrix.rotateM(modelMatrix, 0, rollDeg, 0f, 0f, 1f)
      Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)
      Matrix.translateM(modelMatrix, 0, wxPositions[i], 0.36f, wzPositions[i])
      if (i < 2) {
        Matrix.rotateM(modelMatrix, 0, steerWheelDeg, 0f, 1f, 0f)
      }
      Matrix.rotateM(modelMatrix, 0, wheelDeg, 1f, 0f, 0f)
      Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
      GLES20.glUniformMatrix4fv(litShader.uModelMatrix, 1, false, modelMatrix, 0)
      GLES20.glUniformMatrix4fv(litShader.uMVPMatrix, 1, false, mvpMatrix, 0)
      meshSet.wheelMesh.draw(litShader)
    }

    // Dual Nitro Boost Exhaust Flames!
    if (sim.isNitroActive) {
      val pulse = 0.85f + sin(sim.timeElapsed * 55f) * 0.25f
      setLitTint(1f, 1f, 1f, emissive = 1.0f)
      for (side in floatArrayOf(-0.46f, 0.46f)) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, rollDeg, 0f, 0f, 1f)
        Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)
        Matrix.translateM(modelMatrix, 0, side, 0.34f, 2.40f)
        Matrix.rotateM(modelMatrix, 0, 90f, 1f, 0f, 0f)
        Matrix.scaleM(modelMatrix, 0, 1.0f, pulse * 1.45f, 1.0f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(litShader.uModelMatrix, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(litShader.uMVPMatrix, 1, false, mvpMatrix, 0)
        meshSet.flameMesh.draw(litShader)
      }
    }

    // Translucent emerald Shield Energy Bubble when shield pickup is active
    if (sim.hasShield && !isGarage) {
      GLES20.glDepthMask(false)
      GLES20.glUniform1f(litShader.uAlpha, 0.28f + sin(sim.timeElapsed * 7f) * 0.08f)
      setLitTint(0.2f, 1.0f, 0.65f, emissive = 0.95f)
      drawMeshAt(shieldBubbleMesh, x, y, z, rotYDeg = sim.timeElapsed * 28f)
      GLES20.glUniform1f(litShader.uAlpha, 1.0f)
      GLES20.glDepthMask(true)
    }
  }

  private fun drawParticles() {
    var anyActive = false
    for (pt in sim.particles) {
      if (!pt.active) continue
      anyActive = true
      val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
      val s = pt.size * (0.5f + alpha * 0.7f)
      GLES20.glUniform1f(litShader.uAlpha, alpha)
      setLitTint(pt.r, pt.g, pt.b, emissive = 1.0f)
      drawMeshAt(sparkCubeMesh, pt.x, pt.y, pt.z, sx = s, sy = s, sz = s)
    }
    if (anyActive) {
      GLES20.glUniform1f(litShader.uAlpha, 1.0f)
    }
  }

  private fun setLitTint(r: Float, g: Float, b: Float, emissive: Float) {
    GLES20.glUniform3f(litShader.uTintColor, r, g, b)
    GLES20.glUniform1f(litShader.uEmissive, emissive)
  }

  private fun drawMeshAt(
    mesh: GlMesh,
    tx: Float, ty: Float, tz: Float,
    rotYDeg: Float = 0f,
    rotZDeg: Float = 0f,
    sx: Float = 1f, sy: Float = 1f, sz: Float = 1f
  ) {
    Matrix.setIdentityM(modelMatrix, 0)
    Matrix.translateM(modelMatrix, 0, tx, ty, tz)
    if (rotYDeg != 0f) Matrix.rotateM(modelMatrix, 0, rotYDeg, 0f, 1f, 0f)
    if (rotZDeg != 0f) Matrix.rotateM(modelMatrix, 0, rotZDeg, 0f, 0f, 1f)
    if (sx != 1f || sy != 1f || sz != 1f) Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
    Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
    GLES20.glUniformMatrix4fv(litShader.uModelMatrix, 1, false, modelMatrix, 0)
    GLES20.glUniformMatrix4fv(litShader.uMVPMatrix, 1, false, mvpMatrix, 0)
    mesh.draw(litShader)
  }
}
