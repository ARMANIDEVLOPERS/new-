package com.example.engine

import kotlin.math.sin

/**
 * Shared highway geometry constants and smooth procedural curve/hill math.
 * Player drives toward +worldZ internally; renderer maps relative Z = -(worldZ - distance)
 * so the camera looks down -Z with zero floating-point drift on long runs.
 */
object RoadMath {
  const val LANE_COUNT = 4
  const val LANE_WIDTH = 3.25f
  const val HALF_ROAD_WIDTH = (LANE_COUNT * LANE_WIDTH) / 2f // 6.5m
  const val SHOULDER_WIDTH = 1.4f
  const val KERB_WIDTH = 0.55f
  const val GUARDRAIL_X = HALF_ROAD_WIDTH + KERB_WIDTH + 0.55f // 7.6m

  const val SEGMENT_LENGTH = 5.0f
  const val VISIBLE_SEGMENTS = 44 // ~220m view horizon
  const val BEHIND_SEGMENTS = 4

  val LANE_CENTERS: FloatArray = floatArrayOf(
    -1.5f * LANE_WIDTH, // -4.875
    -0.5f * LANE_WIDTH, // -1.625
    0.5f * LANE_WIDTH,  // +1.625
    1.5f * LANE_WIDTH   // +4.875
  )

  fun laneCenter(lane: Int): Float = LANE_CENTERS[lane.coerceIn(0, LANE_COUNT - 1)]

  /**
   * Horizontal curvature offset at absolute distance Z (in meters),
   * relative to the player's current distance so road always anchors at (0, 0) under the player!
   */
  fun curveOffsetX(worldZ: Float, playerDistance: Float): Float {
    val rel = (worldZ - playerDistance).coerceAtLeast(0f)
    if (rel <= 0f) return 0f
    // Blend gentle sweeping highway S-curves that stay readable and fun to race
    val c1 = sin(worldZ * 0.0085f) * 0.0020f + sin(worldZ * 0.0031f + 1.3f) * 0.0014f
    val c0 = sin(playerDistance * 0.0085f) * 0.0020f + sin(playerDistance * 0.0031f + 1.3f) * 0.0014f
    val curvature = c1 * 0.72f + c0 * 0.28f
    return curvature * rel * rel * 0.34f
  }

  /**
   * Vertical rolling-hill elevation at absolute distance Z, relative to player's current distance.
   */
  fun hillOffsetY(worldZ: Float, playerDistance: Float): Float {
    val rel = (worldZ - playerDistance).coerceAtLeast(0f)
    if (rel <= 0f) return 0f
    val hWorld = sin(worldZ * 0.014f) * 2.1f + sin(worldZ * 0.0057f + 0.8f) * 1.6f
    val hPlayer = sin(playerDistance * 0.014f) * 2.1f + sin(playerDistance * 0.0057f + 0.8f) * 1.6f
    val fade = (rel / 28f).coerceIn(0f, 1f)
    return (hWorld - hPlayer) * fade
  }

  /**
   * Tangent slope factor for banking/centrifugal feel on curves.
   */
  fun currentCurvature(playerDistance: Float): Float {
    return sin(playerDistance * 0.0085f) * 0.0020f + sin(playerDistance * 0.0031f + 1.3f) * 0.0014f
  }
}
