package com.example.model

import androidx.annotation.ColorInt
import androidx.compose.runtime.Immutable

enum class GameScreen {
  HOME,
  GARAGE,
  PLAYING,
  PAUSED,
  GAME_OVER
}

enum class SteeringMode(val labelResName: String) {
  TOUCH("TOUCH"),
  DRAG("DRAG"),
  TILT("TILT")
}

enum class CameraView {
  CHASE,
  CLOSE,
  HOOD
}

enum class CarBodyStyle {
  COUPE,
  AERO,
  HYPER,
  STEALTH
}

@Immutable
data class CarSpec(
  val id: String,
  val name: String,
  val tagline: String,
  val unlockCost: Int,
  val maxSpeedKmh: Int,
  val speedRating: Float,
  val handlingRating: Float,
  val nitroRating: Float,
  val bodyStyle: CarBodyStyle,
  val primaryRgb: FloatArray,
  val accentRgb: FloatArray,
  val stripeRgb: FloatArray,
  val glowRgb: FloatArray,
  @param:ColorInt val swatchColor: Int
) {
  override fun equals(other: Any?): Boolean = other is CarSpec && other.id == id
  override fun hashCode(): Int = id.hashCode()
}

@Immutable
data class TrackTheme(
  val id: String,
  val name: String,
  val subtitle: String,
  @param:ColorInt val accentColor: Int,
  val skyTopRgb: FloatArray,
  val skyMidRgb: FloatArray,
  val skyHorizonRgb: FloatArray,
  val fogRgb: FloatArray,
  val sunRgb: FloatArray,
  val roadRgb: FloatArray,
  val roadAltRgb: FloatArray,
  val laneLineRgb: FloatArray,
  val shoulderRgb: FloatArray,
  val kerbARgb: FloatArray,
  val kerbBRgb: FloatArray,
  val groundRgb: FloatArray,
  val groundAltRgb: FloatArray,
  val guardrailRgb: FloatArray,
  val sceneryPrimaryRgb: FloatArray,
  val scenerySecondaryRgb: FloatArray,
  val lightDir: FloatArray,
  val lightColorRgb: FloatArray,
  val ambientRgb: FloatArray,
  val fogDensity: Float,
  val sunHeight: Float,
  val hasNeonArches: Boolean,
  val isNight: Boolean,
  val isAlpine: Boolean
) {
  override fun equals(other: Any?): Boolean = other is TrackTheme && other.id == id
  override fun hashCode(): Int = id.hashCode()
}

object GameCatalog {
  val CARS: List<CarSpec> = listOf(
    CarSpec(
      id = "viper_gt",
      name = "VIPER GT",
      tagline = "Balanced Street Weapon",
      unlockCost = 0,
      maxSpeedKmh = 290,
      speedRating = 0.72f,
      handlingRating = 0.78f,
      nitroRating = 0.70f,
      bodyStyle = CarBodyStyle.COUPE,
      primaryRgb = floatArrayOf(0.96f, 0.16f, 0.28f),
      accentRgb = floatArrayOf(0.11f, 0.12f, 0.16f),
      stripeRgb = floatArrayOf(0.98f, 0.98f, 1.0f),
      glowRgb = floatArrayOf(1.0f, 0.35f, 0.20f),
      swatchColor = 0xFFFF2E54.toInt()
    ),
    CarSpec(
      id = "volt_rs",
      name = "VOLT RS",
      tagline = "Razor Cornering & Boost",
      unlockCost = 180,
      maxSpeedKmh = 315,
      speedRating = 0.82f,
      handlingRating = 0.92f,
      nitroRating = 0.88f,
      bodyStyle = CarBodyStyle.AERO,
      primaryRgb = floatArrayOf(0.0f, 0.82f, 0.98f),
      accentRgb = floatArrayOf(0.08f, 0.13f, 0.22f),
      stripeRgb = floatArrayOf(0.98f, 0.78f, 0.10f),
      glowRgb = floatArrayOf(0.0f, 0.95f, 1.0f),
      swatchColor = 0xFF00E5FF.toInt()
    ),
    CarSpec(
      id = "solar_x",
      name = "SOLAR X",
      tagline = "V12 Top-Speed Hypercar",
      unlockCost = 420,
      maxSpeedKmh = 345,
      speedRating = 0.95f,
      handlingRating = 0.84f,
      nitroRating = 0.86f,
      bodyStyle = CarBodyStyle.HYPER,
      primaryRgb = floatArrayOf(1.0f, 0.68f, 0.04f),
      accentRgb = floatArrayOf(0.12f, 0.10f, 0.10f),
      stripeRgb = floatArrayOf(0.10f, 0.10f, 0.14f),
      glowRgb = floatArrayOf(1.0f, 0.82f, 0.18f),
      swatchColor = 0xFFFFB800.toInt()
    ),
    CarSpec(
      id = "phantom_z",
      name = "PHANTOM Z",
      tagline = "Elite Stealth Drift King",
      unlockCost = 750,
      maxSpeedKmh = 365,
      speedRating = 1.0f,
      handlingRating = 0.96f,
      nitroRating = 1.0f,
      bodyStyle = CarBodyStyle.STEALTH,
      primaryRgb = floatArrayOf(0.14f, 0.15f, 0.24f),
      accentRgb = floatArrayOf(0.92f, 0.22f, 0.92f),
      stripeRgb = floatArrayOf(0.0f, 0.94f, 1.0f),
      glowRgb = floatArrayOf(0.95f, 0.25f, 0.96f),
      swatchColor = 0xFFD946EF.toInt()
    )
  )

  val TRACKS: List<TrackTheme> = listOf(
    TrackTheme(
      id = "sunset_strip",
      name = "SUNSET",
      subtitle = "Coastal Highway",
      accentColor = 0xFFFF6B35.toInt(),
      skyTopRgb = floatArrayOf(0.09f, 0.18f, 0.42f),
      skyMidRgb = floatArrayOf(0.55f, 0.24f, 0.46f),
      skyHorizonRgb = floatArrayOf(1.0f, 0.50f, 0.26f),
      fogRgb = floatArrayOf(0.98f, 0.50f, 0.28f),
      sunRgb = floatArrayOf(1.0f, 0.90f, 0.46f),
      roadRgb = floatArrayOf(0.16f, 0.16f, 0.22f),
      roadAltRgb = floatArrayOf(0.19f, 0.19f, 0.25f),
      laneLineRgb = floatArrayOf(0.98f, 0.92f, 0.78f),
      shoulderRgb = floatArrayOf(1.0f, 0.65f, 0.25f),
      kerbARgb = floatArrayOf(0.98f, 0.22f, 0.28f),
      kerbBRgb = floatArrayOf(0.97f, 0.96f, 0.92f),
      groundRgb = floatArrayOf(0.32f, 0.19f, 0.28f),
      groundAltRgb = floatArrayOf(0.25f, 0.16f, 0.24f),
      guardrailRgb = floatArrayOf(0.84f, 0.80f, 0.86f),
      sceneryPrimaryRgb = floatArrayOf(0.16f, 0.12f, 0.24f),
      scenerySecondaryRgb = floatArrayOf(0.96f, 0.44f, 0.32f),
      lightDir = floatArrayOf(0.22f, 0.52f, -0.82f),
      lightColorRgb = floatArrayOf(1.0f, 0.82f, 0.64f),
      ambientRgb = floatArrayOf(0.40f, 0.30f, 0.46f),
      fogDensity = 0.0085f,
      sunHeight = 0.16f,
      hasNeonArches = false,
      isNight = false,
      isAlpine = false
    ),
    TrackTheme(
      id = "neon_night",
      name = "NEON",
      subtitle = "Cyber Expressway",
      accentColor = 0xFFD946EF.toInt(),
      skyTopRgb = floatArrayOf(0.03f, 0.03f, 0.12f),
      skyMidRgb = floatArrayOf(0.12f, 0.05f, 0.28f),
      skyHorizonRgb = floatArrayOf(0.36f, 0.10f, 0.48f),
      fogRgb = floatArrayOf(0.26f, 0.08f, 0.40f),
      sunRgb = floatArrayOf(0.96f, 0.28f, 0.85f),
      roadRgb = floatArrayOf(0.09f, 0.10f, 0.17f),
      roadAltRgb = floatArrayOf(0.11f, 0.12f, 0.21f),
      laneLineRgb = floatArrayOf(0.0f, 0.94f, 1.0f),
      shoulderRgb = floatArrayOf(0.98f, 0.20f, 0.85f),
      kerbARgb = floatArrayOf(0.0f, 0.90f, 1.0f),
      kerbBRgb = floatArrayOf(0.14f, 0.12f, 0.28f),
      groundRgb = floatArrayOf(0.06f, 0.06f, 0.15f),
      groundAltRgb = floatArrayOf(0.08f, 0.07f, 0.19f),
      guardrailRgb = floatArrayOf(0.45f, 0.56f, 0.78f),
      sceneryPrimaryRgb = floatArrayOf(0.10f, 0.11f, 0.24f),
      scenerySecondaryRgb = floatArrayOf(0.0f, 0.90f, 1.0f),
      lightDir = floatArrayOf(-0.28f, 0.65f, -0.70f),
      lightColorRgb = floatArrayOf(0.75f, 0.82f, 1.0f),
      ambientRgb = floatArrayOf(0.24f, 0.20f, 0.42f),
      fogDensity = 0.0095f,
      sunHeight = 0.14f,
      hasNeonArches = true,
      isNight = true,
      isAlpine = false
    ),
    TrackTheme(
      id = "alpine_rush",
      name = "ALPINE",
      subtitle = "Mountain Pass",
      accentColor = 0xFF38BDF8.toInt(),
      skyTopRgb = floatArrayOf(0.14f, 0.44f, 0.82f),
      skyMidRgb = floatArrayOf(0.36f, 0.66f, 0.92f),
      skyHorizonRgb = floatArrayOf(0.78f, 0.90f, 0.98f),
      fogRgb = floatArrayOf(0.76f, 0.88f, 0.97f),
      sunRgb = floatArrayOf(1.0f, 0.98f, 0.86f),
      roadRgb = floatArrayOf(0.20f, 0.22f, 0.26f),
      roadAltRgb = floatArrayOf(0.23f, 0.25f, 0.29f),
      laneLineRgb = floatArrayOf(0.98f, 0.99f, 1.0f),
      shoulderRgb = floatArrayOf(0.98f, 0.76f, 0.16f),
      kerbARgb = floatArrayOf(0.94f, 0.24f, 0.24f),
      kerbBRgb = floatArrayOf(0.96f, 0.97f, 0.99f),
      groundRgb = floatArrayOf(0.22f, 0.44f, 0.30f),
      groundAltRgb = floatArrayOf(0.18f, 0.38f, 0.26f),
      guardrailRgb = floatArrayOf(0.88f, 0.91f, 0.95f),
      sceneryPrimaryRgb = floatArrayOf(0.15f, 0.34f, 0.24f),
      scenerySecondaryRgb = floatArrayOf(0.94f, 0.96f, 1.0f),
      lightDir = floatArrayOf(0.42f, 0.72f, -0.55f),
      lightColorRgb = floatArrayOf(1.0f, 0.98f, 0.92f),
      ambientRgb = floatArrayOf(0.46f, 0.54f, 0.64f),
      fogDensity = 0.0070f,
      sunHeight = 0.26f,
      hasNeonArches = false,
      isNight = false,
      isAlpine = true
    )
  )

  fun findCar(id: String): CarSpec = CARS.firstOrNull { it.id == id } ?: CARS.first()
  fun findTrack(id: String): TrackTheme = TRACKS.firstOrNull { it.id == id } ?: TRACKS.first()
}

enum class TrafficType(val length: Float, val width: Float, val height: Float) {
  SEDAN(4.2f, 1.88f, 1.38f),
  SUV(4.6f, 2.04f, 1.72f),
  HATCH(3.6f, 1.80f, 1.44f),
  TRUCK(6.0f, 2.22f, 2.65f)
}

class TrafficCar(
  var active: Boolean = false,
  var worldZ: Float = 0f,
  var lane: Int = 0,
  var x: Float = 0f,
  var targetX: Float = 0f,
  var speed: Float = 0f,
  var type: TrafficType = TrafficType.SEDAN,
  var r: Float = 0.8f,
  var g: Float = 0.2f,
  var b: Float = 0.2f,
  var nearMissAwarded: Boolean = false,
  var wheelSpin: Float = 0f
)

enum class PickupType {
  COIN,
  NITRO,
  SHIELD
}

class PickupItem(
  var active: Boolean = false,
  var worldZ: Float = 0f,
  var x: Float = 0f,
  var type: PickupType = PickupType.COIN,
  var phase: Float = 0f
)

class SparkParticle(
  var active: Boolean = false,
  var x: Float = 0f,
  var y: Float = 0f,
  var z: Float = 0f,
  var vx: Float = 0f,
  var vy: Float = 0f,
  var vz: Float = 0f,
  var life: Float = 0f,
  var maxLife: Float = 0.4f,
  var size: Float = 0.16f,
  var r: Float = 1f,
  var g: Float = 0.8f,
  var b: Float = 0.2f
)

sealed interface GameEvent {
  data class NearMiss(val bonus: Int, val combo: Int, val id: Long) : GameEvent
  data class CoinPickup(val id: Long) : GameEvent
  data class NitroPickup(val id: Long) : GameEvent
  data class ShieldPickup(val id: Long) : GameEvent
  data class ShieldBreak(val id: Long) : GameEvent
  data class SpeedMilestone(val kmh: Int, val id: Long) : GameEvent
  data class Crash(val id: Long) : GameEvent
}

@Immutable
data class HudSnapshot(
  val score: Int = 0,
  val distanceMeters: Int = 0,
  val speedKmh: Int = 0,
  val runCoins: Int = 0,
  val nitroFraction: Float = 0.45f,
  val isNitroActive: Boolean = false,
  val isBraking: Boolean = false,
  val hasShield: Boolean = false,
  val combo: Int = 1,
  val maxCombo: Int = 1,
  val nearMissCount: Int = 0,
  val nearMissBannerText: String = "",
  val nearMissBannerId: Long = 0L,
  val isNewBest: Boolean = false,
  val crashReason: Boolean = false
)

@Immutable
data class PersistentProgress(
  val bestScore: Int = 0,
  val totalCoins: Int = 0,
  val unlockedCarIds: Set<String> = setOf("viper_gt"),
  val selectedCarId: String = "viper_gt",
  val selectedTrackId: String = "sunset_strip",
  val soundEnabled: Boolean = true,
  val steeringMode: SteeringMode = SteeringMode.TOUCH,
  val cameraView: CameraView = CameraView.CHASE
)
