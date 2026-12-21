package com.example.engine

import android.opengl.GLES20
import com.example.model.CarBodyStyle
import com.example.model.CarSpec
import com.example.model.TrafficType
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Interleaved vertex format: [px, py, pz, nx, ny, nz, r, g, b] (9 floats = 36 bytes per vertex).
 */
class GlMesh(data: FloatArray) {
  val vertexCount: Int = data.size / FLOATS_PER_VERTEX
  val buffer: FloatBuffer = ByteBuffer.allocateDirect(data.size * 4)
    .order(ByteOrder.nativeOrder())
    .asFloatBuffer()
    .apply {
      put(data)
      position(0)
    }

  fun draw(shader: ShaderProgram.LitShader) {
    if (vertexCount == 0) return
    val stride = FLOATS_PER_VERTEX * 4
    buffer.position(0)
    GLES20.glEnableVertexAttribArray(shader.aPosition)
    GLES20.glVertexAttribPointer(shader.aPosition, 3, GLES20.GL_FLOAT, false, stride, buffer)

    buffer.position(3)
    GLES20.glEnableVertexAttribArray(shader.aNormal)
    GLES20.glVertexAttribPointer(shader.aNormal, 3, GLES20.GL_FLOAT, false, stride, buffer)

    buffer.position(6)
    GLES20.glEnableVertexAttribArray(shader.aColor)
    GLES20.glVertexAttribPointer(shader.aColor, 3, GLES20.GL_FLOAT, false, stride, buffer)

    GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
  }

  companion object {
    const val FLOATS_PER_VERTEX = 9
  }
}

class MeshAccumulator(initialFloats: Int = 4096) {
  private var data = FloatArray(initialFloats)
  private var count = 0

  fun clear() {
    count = 0
  }

  private fun ensure(extra: Int) {
    if (count + extra > data.size) {
      data = data.copyOf(maxOf(data.size * 2, count + extra + 1024))
    }
  }

  fun vert(px: Float, py: Float, pz: Float, nx: Float, ny: Float, nz: Float, r: Float, g: Float, b: Float) {
    ensure(9)
    data[count++] = px
    data[count++] = py
    data[count++] = pz
    data[count++] = nx
    data[count++] = ny
    data[count++] = nz
    data[count++] = r
    data[count++] = g
    data[count++] = b
  }

  fun tri(
    ax: Float, ay: Float, az: Float,
    bx: Float, by: Float, bz: Float,
    cx: Float, cy: Float, cz: Float,
    r: Float, g: Float, b: Float
  ) {
    val ux = bx - ax
    val uy = by - ay
    val uz = bz - az
    val vx = cx - ax
    val vy = cy - ay
    val vz = cz - az
    var nx = uy * vz - uz * vy
    var ny = uz * vx - ux * vz
    var nz = ux * vy - uy * vx
    val len = sqrt(nx * nx + ny * ny + nz * nz)
    if (len > 0.00001f) {
      nx /= len
      ny /= len
      nz /= len
    } else {
      ny = 1f
    }
    vert(ax, ay, az, nx, ny, nz, r, g, b)
    vert(bx, by, bz, nx, ny, nz, r, g, b)
    vert(cx, cy, cz, nx, ny, nz, r, g, b)
  }

  fun quad(
    ax: Float, ay: Float, az: Float,
    bx: Float, by: Float, bz: Float,
    cx: Float, cy: Float, cz: Float,
    dx: Float, dy: Float, dz: Float,
    r: Float, g: Float, b: Float
  ) {
    tri(ax, ay, az, bx, by, bz, cx, cy, cz, r, g, b)
    tri(ax, ay, az, cx, cy, cz, dx, dy, dz, r, g, b)
  }

  fun quadWithNormal(
    ax: Float, ay: Float, az: Float,
    bx: Float, by: Float, bz: Float,
    cx: Float, cy: Float, cz: Float,
    dx: Float, dy: Float, dz: Float,
    nx: Float, ny: Float, nz: Float,
    r: Float, g: Float, b: Float
  ) {
    vert(ax, ay, az, nx, ny, nz, r, g, b)
    vert(bx, by, bz, nx, ny, nz, r, g, b)
    vert(cx, cy, cz, nx, ny, nz, r, g, b)
    vert(ax, ay, az, nx, ny, nz, r, g, b)
    vert(cx, cy, cz, nx, ny, nz, r, g, b)
    vert(dx, dy, dz, nx, ny, nz, r, g, b)
  }

  fun box(
    cx: Float, cy: Float, cz: Float,
    sx: Float, sy: Float, sz: Float,
    r: Float, g: Float, b: Float
  ) {
    val hx = sx * 0.5f
    val hy = sy * 0.5f
    val hz = sz * 0.5f
    val x0 = cx - hx; val x1 = cx + hx
    val y0 = cy - hy; val y1 = cy + hy
    val z0 = cz - hz; val z1 = cz + hz

    // Front (-Z)
    quadWithNormal(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0f, 0f, -1f, r, g, b)
    // Back (+Z)
    quadWithNormal(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0f, 0f, 1f, r, g, b)
    // Top (+Y)
    quadWithNormal(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0f, 1f, 0f, r, g, b)
    // Bottom (-Y)
    quadWithNormal(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0f, -1f, 0f, r * 0.6f, g * 0.6f, b * 0.6f)
    // Right (+X)
    quadWithNormal(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1f, 0f, 0f, r, g, b)
    // Left (-X)
    quadWithNormal(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1f, 0f, 0f, r, g, b)
  }

  /**
   * Tapered trapezoid box (perfect for sleek sloped car hoods, windshields, cabins, and spoilers).
   */
  fun prism(
    cx: Float, yBottom: Float, yTop: Float, cz: Float,
    wBottomFront: Float, wBottomBack: Float, zBottomFront: Float, zBottomBack: Float,
    wTopFront: Float, wTopBack: Float, zTopFront: Float, zTopBack: Float,
    r: Float, g: Float, b: Float
  ) {
    val bflx = cx - wBottomFront * 0.5f; val bfrx = cx + wBottomFront * 0.5f; val bfz = cz - zBottomFront
    val bblx = cx - wBottomBack * 0.5f; val bbrx = cx + wBottomBack * 0.5f; val bbz = cz + zBottomBack
    val tflx = cx - wTopFront * 0.5f; val tfrx = cx + wTopFront * 0.5f; val tfz = cz - zTopFront
    val tblx = cx - wTopBack * 0.5f; val tbrx = cx + wTopBack * 0.5f; val tbz = cz + zTopBack

    // Top
    quad(tblx, yTop, tbz, tbrx, yTop, tbz, tfrx, yTop, tfz, tflx, yTop, tfz, r, g, b)
    // Front sloped
    quad(bfrx, yBottom, bfz, bflx, yBottom, bfz, tflx, yTop, tfz, tfrx, yTop, tfz, r, g, b)
    // Back sloped
    quad(bblx, yBottom, bbz, bbrx, yBottom, bbz, tbrx, yTop, tbz, tblx, yTop, tbz, r, g, b)
    // Right
    quad(bbrx, yBottom, bbz, bfrx, yBottom, bfz, tfrx, yTop, tfz, tbrx, yTop, tbz, r, g, b)
    // Left
    quad(bflx, yBottom, bfz, bblx, yBottom, bbz, tblx, yTop, tbz, tflx, yTop, tfz, r, g, b)
  }

  /**
   * Cylinder oriented along X axis (used for wheels & tires).
   */
  fun wheel(
    cx: Float, cy: Float, cz: Float,
    radius: Float, width: Float, segments: Int,
    tireR: Float, tireG: Float, tireB: Float,
    rimR: Float, rimG: Float, rimB: Float
  ) {
    val x0 = cx - width * 0.5f
    val x1 = cx + width * 0.5f
    val rimRadius = radius * 0.60f
    for (i in 0 until segments) {
      val a0 = (2.0 * PI * i / segments).toFloat()
      val a1 = (2.0 * PI * (i + 1) / segments).toFloat()
      val c0 = cos(a0); val s0 = sin(a0)
      val c1 = cos(a1); val s1 = sin(a1)
      val y0 = cy + s0 * radius; val z0 = cz + c0 * radius
      val y1 = cy + s1 * radius; val z1 = cz + c1 * radius
      // Tire tread
      quad(x0, y0, z0, x1, y0, z0, x1, y1, z1, x0, y1, z1, tireR, tireG, tireB)
      // Side caps
      val midS = (s0 + s1) * 0.5f
      val midC = (c0 + c1) * 0.5f
      val isSpoke = i % 2 == 0
      val cr = if (isSpoke) rimR else rimR * 0.45f
      val cg = if (isSpoke) rimG else rimG * 0.45f
      val cb = if (isSpoke) rimB else rimB * 0.45f
      val ry0 = cy + s0 * rimRadius; val rz0 = cz + c0 * rimRadius
      val ry1 = cy + s1 * rimRadius; val rz1 = cz + c1 * rimRadius
      // Outer right face (+X)
      tri(x1, cy, cz, x1, ry0, rz0, x1, ry1, rz1, cr, cg, cb)
      quad(x1, ry0, rz0, x1, y0, z0, x1, y1, z1, x1, ry1, rz1, tireR, tireG, tireB)
      // Outer left face (-X)
      tri(x0, cy, cz, x0, ry1, rz1, x0, ry0, rz0, cr, cg, cb)
      quad(x0, ry1, rz1, x0, y1, z1, x0, y0, z0, x0, ry0, rz0, tireR, tireG, tireB)
      // Small visual hub highlight
      if (i % 3 == 0 && width > 0.1f) {
        val hx = if (cx >= 0f) x1 + 0.008f else x0 - 0.008f
        val nx = if (cx >= 0f) 1f else -1f
        vert(hx, cy + midS * 0.08f, cz + midC * 0.08f, nx, 0f, 0f, 1f, 1f, 1f)
        vert(hx, cy + s0 * rimRadius * 0.45f, cz + c0 * rimRadius * 0.45f, nx, 0f, 0f, rimR, rimG, rimB)
        vert(hx, cy + s1 * rimRadius * 0.45f, cz + c1 * rimRadius * 0.45f, nx, 0f, 0f, rimR, rimG, rimB)
      }
    }
  }

  /**
   * Vertical cylinder along Y axis (palm trunks, poles, boosters).
   */
  fun cylinderY(
    cx: Float, y0: Float, y1: Float, cz: Float,
    rBottom: Float, rTop: Float, segments: Int,
    r: Float, g: Float, b: Float
  ) {
    for (i in 0 until segments) {
      val a0 = (2.0 * PI * i / segments).toFloat()
      val a1 = (2.0 * PI * (i + 1) / segments).toFloat()
      val c0 = cos(a0); val s0 = sin(a0)
      val c1 = cos(a1); val s1 = sin(a1)
      quad(
        cx + c0 * rBottom, y0, cz + s0 * rBottom,
        cx + c1 * rBottom, y0, cz + s1 * rBottom,
        cx + c1 * rTop, y1, cz + s1 * rTop,
        cx + c0 * rTop, y1, cz + s0 * rTop,
        r, g, b
      )
      // Top cap
      tri(cx, y1, cz, cx + c0 * rTop, y1, cz + s0 * rTop, cx + c1 * rTop, y1, cz + s1 * rTop, r, g, b)
    }
  }

  /**
   * Octagonal / cylindrical cone (pine trees, flame spikes).
   */
  fun cone(
    cx: Float, yBase: Float, yTip: Float, cz: Float,
    radius: Float, segments: Int,
    r: Float, g: Float, b: Float
  ) {
    for (i in 0 until segments) {
      val a0 = (2.0 * PI * i / segments).toFloat()
      val a1 = (2.0 * PI * (i + 1) / segments).toFloat()
      tri(
        cx + cos(a0) * radius, yBase, cz + sin(a0) * radius,
        cx + cos(a1) * radius, yBase, cz + sin(a1) * radius,
        cx, yTip, cz,
        r, g, b
      )
    }
  }

  fun toMesh(): GlMesh = GlMesh(data.copyOf(count))
  fun rawData(): FloatArray = data
  fun floatCount(): Int = count
}

/**
 * Built 3D playable car meshes separated into solid body, glowing lights/trim, spinning wheel,
 * and nitro exhaust flame cones so each animates crisply.
 */
class CarMeshSet(
  val bodyMesh: GlMesh,
  val emissiveMesh: GlMesh,
  val wheelMesh: GlMesh,
  val flameMesh: GlMesh,
  val shadowMesh: GlMesh
)

object MeshBuilder {

  fun buildPlayerCar(spec: CarSpec): CarMeshSet {
    val pr = spec.primaryRgb[0]; val pg = spec.primaryRgb[1]; val pb = spec.primaryRgb[2]
    val ar = spec.accentRgb[0]; val ag = spec.accentRgb[1]; val ab = spec.accentRgb[2]
    val sr = spec.stripeRgb[0]; val sg = spec.stripeRgb[1]; val sb = spec.stripeRgb[2]
    val gr = spec.glowRgb[0]; val gg = spec.glowRgb[1]; val gb = spec.glowRgb[2]

    val m = MeshAccumulator()
    // Lower carbon chassis skirt / splitter
    m.box(0f, 0.30f, 0f, 1.98f, 0.16f, 4.46f, ar, ag, ab)
    // Front splitter lip
    m.box(0f, 0.23f, -2.30f, 2.04f, 0.08f, 0.32f, ar * 0.9f, ag * 0.9f, ab * 0.9f)
    // Rear diffuser
    m.box(0f, 0.27f, 2.26f, 1.90f, 0.18f, 0.22f, ar * 0.8f, ag * 0.8f, ab * 0.8f)

    // Main sculpted lower body shell
    val bodyWidth = when (spec.bodyStyle) {
      CarBodyStyle.HYPER -> 2.02f
      CarBodyStyle.STEALTH -> 2.06f
      else -> 1.94f
    }
    m.prism(
      cx = 0f, yBottom = 0.36f, yTop = 0.78f, cz = 0f,
      wBottomFront = bodyWidth * 0.94f, wBottomBack = bodyWidth,
      zBottomFront = 2.26f, zBottomBack = 2.18f,
      wTopFront = bodyWidth * 0.86f, wTopBack = bodyWidth * 0.96f,
      zTopFront = 2.05f, zTopBack = 2.08f,
      r = pr, g = pg, b = pb
    )

    // Side muscular fenders / intake pods
    m.box(-bodyWidth * 0.49f, 0.54f, -1.25f, 0.18f, 0.38f, 1.15f, pr * 0.96f, pg * 0.96f, pb * 0.96f)
    m.box(bodyWidth * 0.49f, 0.54f, -1.25f, 0.18f, 0.38f, 1.15f, pr * 0.96f, pg * 0.96f, pb * 0.96f)
    m.box(-bodyWidth * 0.50f, 0.56f, 1.12f, 0.22f, 0.44f, 1.32f, pr, pg, pb)
    m.box(bodyWidth * 0.50f, 0.56f, 1.12f, 0.22f, 0.44f, 1.32f, pr, pg, pb)

    // Center racing stripe running over hood & roof
    m.box(0f, 0.785f, -1.26f, 0.34f, 0.025f, 1.50f, sr, sg, sb)
    m.box(0f, 0.79f, 1.58f, 0.34f, 0.025f, 0.95f, sr, sg, sb)

    // Tinted glass cockpit greenhouse
    val cabinTopY = if (spec.bodyStyle == CarBodyStyle.HYPER || spec.bodyStyle == CarBodyStyle.STEALTH) 1.17f else 1.24f
    m.prism(
      cx = 0f, yBottom = 0.76f, yTop = cabinTopY, cz = 0.16f,
      wBottomFront = 1.56f, wBottomBack = 1.52f,
      zBottomFront = 1.08f, zBottomBack = 1.24f,
      wTopFront = 1.18f, wTopBack = 1.14f,
      zTopFront = 0.44f, zTopBack = 0.62f,
      r = 0.08f, g = 0.14f, b = 0.24f
    )
    // Painted roof cap
    m.box(0f, cabinTopY + 0.02f, 0.25f, 1.16f, 0.06f, 1.04f, pr, pg, pb)
    // Roof stripe
    m.box(0f, cabinTopY + 0.055f, 0.25f, 0.30f, 0.015f, 1.00f, sr, sg, sb)

    // Side mirrors
    m.box(-0.96f, 0.84f, -0.45f, 0.22f, 0.10f, 0.18f, pr, pg, pb)
    m.box(0.96f, 0.84f, -0.45f, 0.22f, 0.10f, 0.18f, pr, pg, pb)

    // Aggressive rear GT spoiler wing
    val wingY = when (spec.bodyStyle) {
      CarBodyStyle.AERO -> 1.22f
      CarBodyStyle.HYPER -> 1.16f
      CarBodyStyle.STEALTH -> 1.18f
      CarBodyStyle.COUPE -> 1.06f
    }
    m.box(-0.62f, (0.78f + wingY) * 0.5f, 1.98f, 0.08f, wingY - 0.74f, 0.24f, ar, ag, ab)
    m.box(0.62f, (0.78f + wingY) * 0.5f, 1.98f, 0.08f, wingY - 0.74f, 0.24f, ar, ag, ab)
    m.box(0f, wingY, 2.02f, 2.08f, 0.07f, 0.42f, if (spec.bodyStyle == CarBodyStyle.AERO) sr else ar, if (spec.bodyStyle == CarBodyStyle.AERO) sg else ag, if (spec.bodyStyle == CarBodyStyle.AERO) sb else ab)
    // Spoiler endplates
    m.box(-1.04f, wingY - 0.02f, 2.02f, 0.05f, 0.24f, 0.48f, pr, pg, pb)
    m.box(1.04f, wingY - 0.02f, 2.02f, 0.05f, 0.24f, 0.48f, pr, pg, pb)

    // Dual chrome exhaust pipes
    m.box(-0.46f, 0.34f, 2.34f, 0.20f, 0.14f, 0.22f, 0.65f, 0.68f, 0.74f)
    m.box(0.46f, 0.34f, 2.34f, 0.20f, 0.14f, 0.22f, 0.65f, 0.68f, 0.74f)

    // Emissive lights & accent strips (headlights, glowing taillights, neon underglow trim)
    val e = MeshAccumulator()
    // Taillight signature bar (iconic crimson LED strip)
    e.box(0f, 0.64f, 2.16f, 1.72f, 0.11f, 0.12f, 1.0f, 0.08f, 0.14f)
    e.box(-0.68f, 0.64f, 2.18f, 0.42f, 0.14f, 0.10f, 1.0f, 0.24f, 0.24f)
    e.box(0.68f, 0.64f, 2.18f, 0.42f, 0.14f, 0.10f, 1.0f, 0.24f, 0.24f)
    // Front LED headlights
    e.box(-0.66f, 0.56f, -2.18f, 0.44f, 0.13f, 0.14f, 0.85f, 0.96f, 1.0f)
    e.box(0.66f, 0.56f, -2.18f, 0.44f, 0.13f, 0.14f, 0.85f, 0.96f, 1.0f)
    // Side underglow neon accents
    e.box(-0.98f, 0.22f, 0.0f, 0.07f, 0.05f, 2.8f, gr, gg, gb)
    e.box(0.98f, 0.22f, 0.0f, 0.07f, 0.05f, 2.8f, gr, gg, gb)
    e.box(0f, 0.20f, 2.28f, 1.56f, 0.05f, 0.08f, gr, gg, gb)

    // Individual spinning wheel mesh centered at origin
    val w = MeshAccumulator()
    w.wheel(0f, 0f, 0f, radius = 0.36f, width = 0.30f, segments = 12,
      tireR = 0.10f, tireG = 0.10f, tireB = 0.12f,
      rimR = 0.80f, rimG = 0.84f, rimB = 0.92f)

    // Nitro exhaust flame cones (drawn at both exhausts when boosting!)
    val f = MeshAccumulator()
    f.cone(0f, 0f, 1.35f, 0f, 0.16f, 8, 0.10f, 0.90f, 1.0f)
    f.cone(0f, 0f, 0.82f, 0f, 0.11f, 8, 1.0f, 0.92f, 0.35f)

    // Dark soft contact shadow under the car
    val sh = MeshAccumulator()
    sh.quadWithNormal(-1.18f, 0.03f, -2.42f, 1.18f, 0.03f, -2.42f, 1.18f, 0.03f, 2.42f, -1.18f, 0.03f, 2.42f, 0f, 1f, 0f, 0.02f, 0.02f, 0.05f)

    return CarMeshSet(m.toMesh(), e.toMesh(), w.toMesh(), f.toMesh(), sh.toMesh())
  }

  /**
   * Builds a traffic vehicle mesh using white/neutral primary body color tinted per car at draw time!
   */
  fun buildTrafficBody(type: TrafficType): GlMesh {
    val m = MeshAccumulator()
    val w = type.width
    val l = type.length
    val h = type.height
    when (type) {
      TrafficType.TRUCK -> {
        // Dark chassis
        m.box(0f, 0.40f, 0f, w * 0.92f, 0.24f, l * 0.96f, 0.12f, 0.12f, 0.16f)
        // Cargo box (tintable white)
        m.box(0f, 1.56f, 0.56f, w, h - 0.62f, l * 0.72f, 0.96f, 0.96f, 0.98f)
        // Cab front
        m.box(0f, 1.08f, -l * 0.34f, w * 0.92f, 1.10f, l * 0.26f, 0.86f, 0.88f, 0.92f)
        // Windshield (dark glass)
        m.box(0f, 1.32f, -l * 0.475f, w * 0.82f, 0.54f, 0.08f, 0.09f, 0.14f, 0.22f)
      }
      TrafficType.SUV -> {
        m.box(0f, 0.34f, 0f, w * 0.96f, 0.22f, l * 0.96f, 0.12f, 0.13f, 0.16f)
        m.box(0f, 0.76f, 0f, w, 0.66f, l, 1f, 1f, 1f)
        m.prism(0f, 1.08f, h, 0.24f, w * 0.90f, w * 0.88f, 1.36f, 1.85f, w * 0.78f, w * 0.78f, 0.82f, 1.48f, 0.10f, 0.16f, 0.26f)
        m.box(0f, h + 0.02f, 0.30f, w * 0.76f, 0.08f, 2.28f, 0.95f, 0.95f, 0.95f)
      }
      TrafficType.HATCH -> {
        m.box(0f, 0.28f, 0f, w * 0.96f, 0.18f, l * 0.96f, 0.12f, 0.12f, 0.16f)
        m.box(0f, 0.62f, 0f, w, 0.52f, l, 1f, 1f, 1f)
        m.prism(0f, 0.86f, h, 0.22f, w * 0.86f, w * 0.84f, 1.04f, 1.34f, w * 0.74f, w * 0.74f, 0.48f, 0.96f, 0.09f, 0.14f, 0.24f)
        m.box(0f, h + 0.02f, 0.22f, w * 0.72f, 0.06f, 1.42f, 0.95f, 0.95f, 0.95f)
      }
      TrafficType.SEDAN -> {
        m.box(0f, 0.28f, 0f, w * 0.96f, 0.18f, l * 0.96f, 0.12f, 0.13f, 0.17f)
        m.box(0f, 0.60f, 0f, w, 0.48f, l, 1f, 1f, 1f)
        m.prism(0f, 0.82f, h, 0.10f, w * 0.86f, w * 0.84f, 1.18f, 1.28f, w * 0.72f, w * 0.70f, 0.54f, 0.78f, 0.08f, 0.14f, 0.24f)
        m.box(0f, h + 0.02f, 0.12f, w * 0.70f, 0.06f, 1.30f, 0.95f, 0.95f, 0.95f)
      }
    }
    return m.toMesh()
  }

  fun buildTrafficLights(type: TrafficType): GlMesh {
    val e = MeshAccumulator()
    val w = type.width
    val l = type.length
    val yLight = if (type == TrafficType.TRUCK) 0.72f else 0.68f
    // Glowing red taillights facing player (+Z)
    e.box(-w * 0.34f, yLight, l * 0.50f, 0.36f, 0.14f, 0.08f, 1.0f, 0.12f, 0.16f)
    e.box(w * 0.34f, yLight, l * 0.50f, 0.36f, 0.14f, 0.08f, 1.0f, 0.12f, 0.16f)
    if (type == TrafficType.TRUCK) {
      e.box(-w * 0.40f, type.height - 0.14f, l * 0.50f, 0.18f, 0.12f, 0.06f, 1.0f, 0.2f, 0.1f)
      e.box(w * 0.40f, type.height - 0.14f, l * 0.50f, 0.18f, 0.12f, 0.06f, 1.0f, 0.2f, 0.1f)
    }
    return e.toMesh()
  }

  fun buildTrafficWheels(type: TrafficType): GlMesh {
    val m = MeshAccumulator()
    val wx = type.width * 0.46f
    val wz = type.length * 0.31f
    val r = if (type == TrafficType.TRUCK) 0.46f else 0.34f
    m.wheel(-wx, r, -wz, r, 0.24f, 8, 0.09f, 0.09f, 0.11f, 0.72f, 0.76f, 0.82f)
    m.wheel(wx, r, -wz, r, 0.24f, 8, 0.09f, 0.09f, 0.11f, 0.72f, 0.76f, 0.82f)
    m.wheel(-wx, r, wz, r, 0.24f, 8, 0.09f, 0.09f, 0.11f, 0.72f, 0.76f, 0.82f)
    m.wheel(wx, r, wz, r, 0.24f, 8, 0.09f, 0.09f, 0.11f, 0.72f, 0.76f, 0.82f)
    return m.toMesh()
  }

  fun buildCoin(): GlMesh {
    val m = MeshAccumulator()
    // Thick glowing golden coin facing player along Z
    val segs = 12
    val r = 0.56f
    val halfThick = 0.12f
    for (i in 0 until segs) {
      val a0 = (2.0 * PI * i / segs).toFloat()
      val a1 = (2.0 * PI * (i + 1) / segs).toFloat()
      val x0 = cos(a0) * r; val y0 = sin(a0) * r
      val x1 = cos(a1) * r; val y1 = sin(a1) * r
      // Rim
      m.quad(x0, y0, -halfThick, x1, y1, -halfThick, x1, y1, halfThick, x0, y0, halfThick, 0.96f, 0.68f, 0.04f)
      // Faces
      m.tri(0f, 0f, halfThick, x0, y0, halfThick, x1, y1, halfThick, 1.0f, 0.84f, 0.14f)
      m.tri(0f, 0f, -halfThick, x1, y1, -halfThick, x0, y0, -halfThick, 1.0f, 0.84f, 0.14f)
    }
    // Star/diamond inner emblem
    m.box(0f, 0f, halfThick + 0.02f, 0.24f, 0.42f, 0.03f, 1.0f, 0.96f, 0.58f)
    m.box(0f, 0f, -halfThick - 0.02f, 0.24f, 0.42f, 0.03f, 1.0f, 0.96f, 0.58f)
    return m.toMesh()
  }

  fun buildNitroCan(): GlMesh {
    val m = MeshAccumulator()
    m.cylinderY(0f, -0.58f, 0.58f, 0f, 0.36f, 0.36f, 10, 0.0f, 0.88f, 1.0f)
    m.cylinderY(0f, 0.58f, 0.78f, 0f, 0.36f, 0.16f, 10, 0.92f, 0.98f, 1.0f)
    m.box(0f, 0f, 0f, 0.80f, 0.16f, 0.80f, 0.05f, 0.25f, 0.48f)
    return m.toMesh()
  }

  fun buildShieldOrb(): GlMesh {
    val m = MeshAccumulator()
    val segs = 12
    val radius = 0.62f
    for (i in 0 until segs) {
      val a0 = (2.0 * PI * i / segs).toFloat()
      val a1 = (2.0 * PI * (i + 1) / segs).toFloat()
      val x0 = cos(a0) * radius; val y0 = sin(a0) * radius
      val x1 = cos(a1) * radius; val y1 = sin(a1) * radius
      m.quad(x0, y0, -0.14f, x1, y1, -0.14f, x1, y1, 0.14f, x0, y0, 0.14f, 0.08f, 0.96f, 0.56f)
      m.tri(0f, 0f, 0.20f, x0 * 0.7f, y0 * 0.7f, 0f, x1 * 0.7f, y1 * 0.7f, 0f, 0.45f, 1.0f, 0.78f)
      m.tri(0f, 0f, -0.20f, x1 * 0.7f, y1 * 0.7f, 0f, x0 * 0.7f, y0 * 0.7f, 0f, 0.45f, 1.0f, 0.78f)
    }
    return m.toMesh()
  }

  fun buildShieldBubble(): GlMesh {
    val m = MeshAccumulator()
    // Stylized hexagonal energy dome wrapping around player car
    val segs = 10
    val rx = 1.65f; val ry = 1.05f; val rz = 2.85f
    for (i in 0 until segs) {
      val a0 = (2.0 * PI * i / segs).toFloat()
      val a1 = (2.0 * PI * (i + 1) / segs).toFloat()
      val x0 = cos(a0) * rx; val z0 = sin(a0) * rz
      val x1 = cos(a1) * rx; val z1 = sin(a1) * rz
      m.quad(x0, 0.12f, z0, x1, 0.12f, z1, x1 * 0.78f, ry * 1.15f, z1 * 0.78f, x0 * 0.78f, ry * 1.15f, z0 * 0.78f, 0.10f, 0.96f, 0.60f)
      m.tri(0f, ry * 1.48f, 0f, x0 * 0.78f, ry * 1.15f, z0 * 0.78f, x1 * 0.78f, ry * 1.15f, z1 * 0.78f, 0.35f, 1.0f, 0.75f)
    }
    return m.toMesh()
  }

  fun buildStreetLight(isNeon: Boolean): GlMesh {
    val m = MeshAccumulator()
    m.cylinderY(0f, 0f, 6.2f, 0f, 0.14f, 0.09f, 6, 0.34f, 0.36f, 0.44f)
    m.box(1.1f, 6.1f, 0f, 2.4f, 0.14f, 0.18f, 0.38f, 0.40f, 0.48f)
    if (isNeon) {
      m.box(1.9f, 5.95f, 0f, 0.85f, 0.14f, 0.32f, 0.0f, 0.96f, 1.0f)
    } else {
      m.box(1.9f, 5.95f, 0f, 0.85f, 0.14f, 0.32f, 1.0f, 0.88f, 0.56f)
    }
    return m.toMesh()
  }

  fun buildPalmTree(): GlMesh {
    val m = MeshAccumulator()
    // Slightly curved segmented trunk
    m.cylinderY(0f, 0f, 2.6f, 0f, 0.28f, 0.22f, 6, 0.42f, 0.28f, 0.18f)
    m.cylinderY(0.18f, 2.5f, 5.2f, 0.05f, 0.22f, 0.16f, 6, 0.46f, 0.31f, 0.20f)
    m.cylinderY(0.45f, 5.1f, 7.6f, 0.08f, 0.16f, 0.12f, 6, 0.50f, 0.34f, 0.22f)
    // Lush geometric palm fronds
    val topX = 0.45f; val topY = 7.55f; val topZ = 0.08f
    for (i in 0 until 6) {
      val a = (2.0 * PI * i / 6.0).toFloat()
      val dx = cos(a); val dz = sin(a)
      val tipX = topX + dx * 3.1f
      val tipZ = topZ + dz * 3.1f
      val sideX = -dz * 0.55f; val sideZ = dx * 0.55f
      m.tri(topX, topY, topZ, topX + dx * 1.4f + sideX, topY + 0.55f, topZ + dz * 1.4f + sideZ, tipX, topY - 0.85f, tipZ, 0.14f, 0.56f, 0.28f)
      m.tri(topX, topY, topZ, tipX, topY - 0.85f, tipZ, topX + dx * 1.4f - sideX, topY + 0.55f, topZ + dz * 1.4f - sideZ, 0.18f, 0.66f, 0.34f)
    }
    return m.toMesh()
  }

  fun buildPineTree(): GlMesh {
    val m = MeshAccumulator()
    m.cylinderY(0f, 0f, 2.2f, 0f, 0.30f, 0.22f, 6, 0.38f, 0.24f, 0.14f)
    m.cone(0f, 1.8f, 5.4f, 0f, 2.15f, 7, 0.10f, 0.38f, 0.22f)
    m.cone(0f, 3.8f, 7.2f, 0f, 1.65f, 7, 0.14f, 0.46f, 0.28f)
    m.cone(0f, 5.6f, 8.6f, 0f, 1.08f, 7, 0.86f, 0.92f, 0.98f) // Snow-dusted tip!
    return m.toMesh()
  }

  fun buildTower(): GlMesh {
    val m = MeshAccumulator()
    m.box(0f, 10f, 0f, 7.5f, 20f, 7.5f, 1f, 1f, 1f)
    // Rooftop crown
    m.box(0f, 20.6f, 0f, 5.2f, 1.2f, 5.2f, 0.72f, 0.76f, 0.86f)
    return m.toMesh()
  }

  fun buildHighwayArch(isNeon: Boolean): GlMesh {
    val m = MeshAccumulator()
    val pillarX = RoadMath.GUARDRAIL_X + 0.9f
    val colR = if (isNeon) 0.14f else 0.72f
    val colG = if (isNeon) 0.14f else 0.75f
    val colB = if (isNeon) 0.26f else 0.82f
    m.box(-pillarX, 4.6f, 0f, 0.85f, 9.2f, 0.85f, colR, colG, colB)
    m.box(pillarX, 4.6f, 0f, 0.85f, 9.2f, 0.85f, colR, colG, colB)
    m.box(0f, 8.6f, 0f, pillarX * 2f + 1.0f, 1.1f, 1.1f, colR, colG, colB)
    // Glowing accent strip underneath the overhead arch
    if (isNeon) {
      m.box(0f, 8.0f, 0.56f, pillarX * 1.92f, 0.26f, 0.18f, 0.98f, 0.18f, 0.88f)
      m.box(-pillarX + 0.45f, 4.4f, 0.46f, 0.18f, 8.4f, 0.18f, 0.0f, 0.95f, 1.0f)
      m.box(pillarX - 0.45f, 4.4f, 0.46f, 0.18f, 8.4f, 0.18f, 0.0f, 0.95f, 1.0f)
    } else {
      m.box(0f, 8.1f, 0.56f, pillarX * 1.80f, 0.30f, 0.16f, 1.0f, 0.65f, 0.18f)
    }
    return m.toMesh()
  }

  fun buildMountain(): GlMesh {
    val m = MeshAccumulator()
    m.cone(0f, -2f, 28f, 0f, 24f, 5, 1f, 1f, 1f)
    m.cone(0f, 16f, 28.4f, 0f, 10.4f, 5, 0.96f, 0.98f, 1.0f)
    return m.toMesh()
  }

  fun buildSparkCube(): GlMesh {
    val m = MeshAccumulator()
    m.box(0f, 0f, 0f, 1f, 1f, 1f, 1f, 1f, 1f)
    return m.toMesh()
  }

  fun buildContactShadow(): GlMesh {
    val m = MeshAccumulator()
    m.quadWithNormal(-1f, 0.03f, -1f, 1f, 0.03f, -1f, 1f, 0.03f, 1f, -1f, 0.03f, 1f, 0f, 1f, 0f, 0.03f, 0.03f, 0.06f)
    return m.toMesh()
  }
}
