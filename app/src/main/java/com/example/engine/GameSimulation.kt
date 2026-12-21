package com.example.engine

import com.example.model.CarSpec
import com.example.model.GameCatalog
import com.example.model.GameEvent
import com.example.model.GameScreen
import com.example.model.HudSnapshot
import com.example.model.PickupItem
import com.example.model.PickupType
import com.example.model.SparkParticle
import com.example.model.TrafficCar
import com.example.model.TrafficType
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * Pure Kotlin 3D highway racing simulation.
 * Thread-safe snapshot export via volatile fields and lock-free pooled entity lists.
 */
class GameSimulation(
  private val onEvent: (GameEvent) -> Unit
) {
  companion object {
    const val MAX_TRAFFIC = 18
    const val MAX_PICKUPS = 32
    const val MAX_PARTICLES = 64
    private const val PLAYER_HALF_WIDTH = 0.96f
    private const val PLAYER_HALF_LENGTH = 2.18f
    private const val MAX_PLAYER_X = RoadMath.HALF_ROAD_WIDTH - 1.15f
    private const val METERS_PER_SECOND_BASE = 24f
    private const val KMH_SCALE = 3.6f * 1.48f // Feels punchy & thrilling like an arcade racer
  }

  // Mutable live state (owned exclusively by simulation/GL tick thread with synchronized reset)
  private val lock = Any()

  @Volatile var screen: GameScreen = GameScreen.HOME
  @Volatile var carSpec: CarSpec = GameCatalog.CARS.first()
  @Volatile var currentBestScore: Int = 0

  // Player kinematics
  var distance: Float = 0f
    private set
  var playerX: Float = 0f
    private set
  var playerVx: Float = 0f
    private set
  var speedMps: Float = 32f
    private set
  var steerVisual: Float = 0f
    private set
  var rollAngle: Float = 0f
    private set
  var pitchAngle: Float = 0f
    private set
  var wheelSpin: Float = 0f
    private set
  var nitroFraction: Float = 0.55f
    private set
  var isNitroActive: Boolean = false
    private set
  var isBraking: Boolean = false
    private set
  var hasShield: Boolean = false
    private set
  var invulnerableTimer: Float = 0f
    private set

  // Camera juice
  var shakeIntensity: Float = 0f
    private set
  var fovBoost: Float = 0f
    private set
  var garageOrbitAngle: Float = 0.65f
    private set
  var timeElapsed: Float = 0f
    private set

  // Score & combo
  var score: Float = 0f
    private set
  var runCoins: Int = 0
    private set
  var combo: Int = 1
    private set
  var maxCombo: Int = 1
    private set
  var comboTimer: Float = 0f
    private set
  var nearMissCount: Int = 0
    private set
  var nearMissBannerText: String = ""
    private set
  var nearMissBannerId: Long = 0L
    private set
  var isNewBest: Boolean = false
    private set

  // Input flags (written by UI thread)
  @Volatile var inputLeft: Boolean = false
  @Volatile var inputRight: Boolean = false
  @Volatile var inputBrake: Boolean = false
  @Volatile var inputNitro: Boolean = false
  @Volatile var inputDragSteer: Float = 0f // -1f..1f
  @Volatile var inputTiltSteer: Float = 0f // -1f..1f

  // Pools
  val traffic: Array<TrafficCar> = Array(MAX_TRAFFIC) { TrafficCar() }
  val pickups: Array<PickupItem> = Array(MAX_PICKUPS) { PickupItem() }
  val particles: Array<SparkParticle> = Array(MAX_PARTICLES) { SparkParticle() }

  private var nextWaveZ: Float = 55f
  private var nextPickupZ: Float = 36f
  private var eventSeq: Long = 0L
  private var hitFreezeTimer: Float = 0f
  private var lastMilestoneKmh: Int = 0
  private var rng = Random(System.currentTimeMillis())

  private val trafficPalette = arrayOf(
    floatArrayOf(0.88f, 0.90f, 0.94f), // Pearl White
    floatArrayOf(0.20f, 0.56f, 0.94f), // Cobalt Blue
    floatArrayOf(0.96f, 0.72f, 0.14f), // Taxi Yellow
    floatArrayOf(0.16f, 0.76f, 0.56f), // Mint Teal
    floatArrayOf(0.96f, 0.36f, 0.18f), // Burnt Orange
    floatArrayOf(0.56f, 0.62f, 0.72f), // Steel Silver
    floatArrayOf(0.68f, 0.24f, 0.88f), // Electric Violet
    floatArrayOf(0.84f, 0.16f, 0.26f)  // Cherry Red
  )

  init {
    seedInitialHighway()
  }

  private fun seedInitialHighway() {
    for (t in traffic) t.active = false
    for (p in pickups) p.active = false
    for (pt in particles) pt.active = false
    nextWaveZ = distance + 55f
    nextPickupZ = distance + 30f
    // Pre-populate road ahead so first frame feels alive right away
    while (nextWaveZ < distance + 210f) {
      spawnTrafficWave(nextWaveZ, isDemo = screen != GameScreen.PLAYING)
      nextWaveZ += rng.nextFloat() * 14f + 26f
    }
    while (nextPickupZ < distance + 190f) {
      spawnPickupSequence(nextPickupZ)
      nextPickupZ += rng.nextFloat() * 18f + 34f
    }
  }

  fun startRace(selectedCar: CarSpec, bestScore: Int) {
    synchronized(lock) {
      carSpec = selectedCar
      currentBestScore = bestScore
      screen = GameScreen.PLAYING
      distance = 0f
      playerX = 0f
      playerVx = 0f
      speedMps = METERS_PER_SECOND_BASE * 1.05f
      steerVisual = 0f
      rollAngle = 0f
      pitchAngle = 0f
      nitroFraction = 0.50f + selectedCar.nitroRating * 0.20f
      isNitroActive = false
      isBraking = false
      hasShield = false
      invulnerableTimer = 1.2f
      shakeIntensity = 0f
      fovBoost = 0f
      score = 0f
      runCoins = 0
      combo = 1
      maxCombo = 1
      comboTimer = 0f
      nearMissCount = 0
      nearMissBannerText = ""
      isNewBest = false
      hitFreezeTimer = 0f
      lastMilestoneKmh = 0
      inputLeft = false
      inputRight = false
      inputBrake = false
      inputNitro = false
      inputDragSteer = 0f
      rng = Random(System.nanoTime())
      seedInitialHighway()
    }
  }

  fun setMode(newScreen: GameScreen) {
    synchronized(lock) {
      screen = newScreen
      if (newScreen == GameScreen.HOME) {
        inputLeft = false
        inputRight = false
        inputBrake = false
        inputNitro = false
        inputDragSteer = 0f
        speedMps = 30f
        shakeIntensity = 0f
        isNitroActive = false
      }
      if (newScreen == GameScreen.GARAGE) {
        garageOrbitAngle = 0.62f
        playerX = 0f
        playerVx = 0f
        rollAngle = 0f
        pitchAngle = 0f
        steerVisual = 0f
        isNitroActive = false
        shakeIntensity = 0f
      }
    }
  }

  fun setCar(selectedCar: CarSpec) {
    synchronized(lock) {
      carSpec = selectedCar
    }
  }

  fun orbitGarageBy(deltaRadians: Float) {
    garageOrbitAngle += deltaRadians
  }

  fun step(rawDt: Float) {
    val dt = rawDt.coerceIn(0.001f, 0.05f)
    synchronized(lock) {
      timeElapsed += dt

      when (screen) {
        GameScreen.PAUSED -> return
        GameScreen.GARAGE -> {
          garageOrbitAngle += dt * 0.42f
          wheelSpin += dt * 1.4f
          updateParticles(dt)
          return
        }
        GameScreen.GAME_OVER -> {
          // Slow coast / smoke particles after crash
          speedMps = max(0f, speedMps - dt * 28f)
          shakeIntensity = max(0f, shakeIntensity - dt * 2.8f)
          fovBoost += (0f - fovBoost) * min(1f, dt * 6f)
          updateParticles(dt)
          return
        }
        GameScreen.HOME -> {
          stepAutopilot(dt)
          return
        }
        GameScreen.PLAYING -> {
          if (hitFreezeTimer > 0f) {
            hitFreezeTimer -= dt
            shakeIntensity = max(0f, shakeIntensity - dt * 1.2f)
            updateParticles(dt)
            return
          }
          stepActiveRace(dt)
        }
      }
    }
  }

  private fun stepAutopilot(dt: Float) {
    val cruiseSpeed = 30f
    speedMps += (cruiseSpeed - speedMps) * min(1f, dt * 3f)
    distance += speedMps * dt
    wheelSpin += speedMps * dt * 2.1f
    isNitroActive = false
    isBraking = false
    fovBoost += (0f - fovBoost) * min(1f, dt * 5f)
    shakeIntensity = max(0f, shakeIntensity - dt * 4f)

    // Simple smart lane choice to dodge traffic cleanly on home screen!
    var targetLane = 1
    var bestClear = -1f
    for (lane in 0 until RoadMath.LANE_COUNT) {
      val lx = RoadMath.laneCenter(lane)
      var minGap = 200f
      for (t in traffic) {
        if (!t.active) continue
        val relZ = t.worldZ - distance
        if (relZ > -4f && relZ < 90f && abs(t.x - lx) < 2.2f) {
          minGap = min(minGap, relZ)
        }
      }
      // Prefer center lanes slightly
      val centerBonus = if (lane == 1 || lane == 2) 6f else 0f
      if (minGap + centerBonus > bestClear) {
        bestClear = minGap + centerBonus
        targetLane = lane
      }
    }
    val desiredX = RoadMath.laneCenter(targetLane)
    val dx = desiredX - playerX
    val steer = (dx * 0.45f).coerceIn(-1f, 1f)
    playerVx += (steer * 10f - playerVx) * min(1f, dt * 6f)
    playerX = (playerX + playerVx * dt).coerceIn(-MAX_PLAYER_X, MAX_PLAYER_X)
    steerVisual += (steer - steerVisual) * min(1f, dt * 10f)
    rollAngle += (-steer * 0.08f - rollAngle) * min(1f, dt * 8f)
    pitchAngle *= 0.9f

    updateTraffic(dt, checkCollision = false)
    updatePickups(dt, collect = false)
    updateParticles(dt)
    maintainStreams(isDemo = true)
  }

  private fun stepActiveRace(dt: Float) {
    val difficulty = (distance / 2600f).coerceIn(0f, 1f)
    val maxNormalSpeed = (44f + carSpec.speedRating * 14f) + difficulty * 12f
    val maxNitroSpeed = maxNormalSpeed * (1.28f + carSpec.nitroRating * 0.14f)

    // Nitro handling
    val wantsNitro = inputNitro && nitroFraction > 0.04f && !inputBrake
    isNitroActive = wantsNitro
    if (isNitroActive) {
      val drainRate = 0.28f - carSpec.nitroRating * 0.06f
      nitroFraction = max(0f, nitroFraction - dt * drainRate)
      if (nitroFraction <= 0.01f) {
        isNitroActive = false
      }
    } else {
      // Gentle passive regen so nitro stays fun and frequent
      nitroFraction = min(1f, nitroFraction + dt * 0.030f)
    }

    isBraking = inputBrake
    val targetSpeed = when {
      isNitroActive -> maxNitroSpeed
      isBraking -> max(16f, maxNormalSpeed * 0.42f)
      else -> maxNormalSpeed
    }

    val accelRate = when {
      isNitroActive -> 28f
      isBraking -> 34f
      else -> 7.5f + carSpec.speedRating * 3.5f
    }
    speedMps += (targetSpeed - speedMps).coerceIn(-accelRate * dt, accelRate * dt)

    // Dynamic FOV punch
    val targetFovBoost = when {
      isNitroActive -> 13f
      isBraking -> -3.5f
      else -> ((speedMps - 30f) / 36f).coerceIn(0f, 1f) * 6.5f
    }
    fovBoost += (targetFovBoost - fovBoost) * min(1f, dt * 6.5f)

    // Combined steering input (-1 = left, +1 = right)
    var steerInput = 0f
    if (inputLeft) steerInput -= 1f
    if (inputRight) steerInput += 1f
    if (abs(inputDragSteer) > 0.01f) steerInput = (steerInput + inputDragSteer).coerceIn(-1f, 1f)
    if (abs(inputTiltSteer) > 0.04f) steerInput = (steerInput + inputTiltSteer).coerceIn(-1f, 1f)

    val lateralAgility = 14.5f + carSpec.handlingRating * 6.5f
    val curvePush = RoadMath.currentCurvature(distance) * speedMps * 22f // Very subtle outward drift sensation on curves
    val targetVx = steerInput * lateralAgility + curvePush
    playerVx += (targetVx - playerVx) * min(1f, dt * (11f + carSpec.handlingRating * 5f))
    playerX += playerVx * dt

    // Soft guardrail bounce instead of unfair instant wall crash
    if (playerX < -MAX_PLAYER_X) {
      playerX = -MAX_PLAYER_X
      if (playerVx < -2f) {
        spawnSparks(-RoadMath.HALF_ROAD_WIDTH, 0.5f, 0.5f, 1f, 0.65f, 0.2f, 5)
        shakeIntensity = max(shakeIntensity, 0.22f)
      }
      playerVx = abs(playerVx) * 0.25f
    } else if (playerX > MAX_PLAYER_X) {
      playerX = MAX_PLAYER_X
      if (playerVx > 2f) {
        spawnSparks(RoadMath.HALF_ROAD_WIDTH, 0.5f, 0.5f, 1f, 0.65f, 0.2f, 5)
        shakeIntensity = max(shakeIntensity, 0.22f)
      }
      playerVx = -abs(playerVx) * 0.25f
    }

    // Visual body lean & pitch
    steerVisual += (steerInput - steerVisual) * min(1f, dt * 14f)
    rollAngle += (-steerInput * 0.115f - rollAngle) * min(1f, dt * 10f)
    val targetPitch = when {
      isNitroActive -> 0.045f
      isBraking -> -0.055f
      else -> 0.01f
    }
    pitchAngle += (targetPitch - pitchAngle) * min(1f, dt * 9f)

    // Advance forward
    distance += speedMps * dt
    wheelSpin += speedMps * dt * 2.2f

    // Continuous score gain scaled by speed + combo + nitro multiplier
    val nitroMult = if (isNitroActive) 1.6f else 1.0f
    score += speedMps * dt * 0.95f * nitroMult
    if (score.toInt() > currentBestScore && currentBestScore > 0 && !isNewBest) {
      isNewBest = true
    }

    // Speed milestone event
    val kmh = (speedMps * KMH_SCALE).toInt()
    if (kmh >= 250 && lastMilestoneKmh < 250) {
      lastMilestoneKmh = 250
      onEvent(GameEvent.SpeedMilestone(250, ++eventSeq))
    }

    // Combo decay timer
    if (comboTimer > 0f) {
      comboTimer -= dt
      if (comboTimer <= 0f) {
        combo = 1
      }
    }

    if (invulnerableTimer > 0f) {
      invulnerableTimer = max(0f, invulnerableTimer - dt)
    }

    // Nitro exhaust spark trail
    if (isNitroActive && rng.nextFloat() < 0.72f) {
      val side = if (rng.nextBoolean()) -0.46f else 0.46f
      spawnSingleParticle(
        x = playerX + side + (rng.nextFloat() - 0.5f) * 0.14f,
        y = 0.34f + rng.nextFloat() * 0.10f,
        z = 2.6f,
        vx = (rng.nextFloat() - 0.5f) * 2.2f,
        vy = rng.nextFloat() * 1.4f,
        vz = 14f + rng.nextFloat() * 10f,
        life = 0.18f + rng.nextFloat() * 0.12f,
        size = 0.15f,
        r = 0.1f, g = 0.90f, b = 1.0f
      )
    }

    shakeIntensity = max(0f, shakeIntensity - dt * 3.0f)

    updateTraffic(dt, checkCollision = true)
    updatePickups(dt, collect = true)
    updateParticles(dt)
    maintainStreams(isDemo = false)
  }

  private fun updateTraffic(dt: Float, checkCollision: Boolean) {
    val difficulty = (distance / 2800f).coerceIn(0f, 1f)
    for (t in traffic) {
      if (!t.active) continue
      t.worldZ += t.speed * dt
      t.wheelSpin += t.speed * dt * 1.9f
      // Gentle lane drift for higher-difficulty cars
      if (t.x != t.targetX) {
        val diff = t.targetX - t.x
        val step = (2.4f + difficulty * 1.5f) * dt
        if (abs(diff) <= step) t.x = t.targetX else t.x += if (diff > 0f) step else -step
      }

      val relZ = t.worldZ - distance // + ahead, - behind
      if (relZ < -26f) {
        t.active = false
        continue
      }

      if (!checkCollision) continue

      val carHalfW = t.type.width * 0.45f
      val carHalfL = t.type.length * 0.46f
      val dx = abs(playerX - t.x)
      val dz = abs(relZ)

      // Actual collision check
      if (dx < PLAYER_HALF_WIDTH + carHalfW - 0.16f && dz < PLAYER_HALF_LENGTH + carHalfL - 0.24f) {
        if (hasShield) {
          hasShield = false
          invulnerableTimer = 1.4f
          t.active = false
          shakeIntensity = 0.65f
          hitFreezeTimer = 0.05f
          spawnSparks(t.x, 0.9f, -relZ, 0.12f, 0.98f, 0.62f, 22)
          onEvent(GameEvent.ShieldBreak(++eventSeq))
          continue
        } else if (invulnerableTimer > 0f) {
          continue
        } else {
          // Dramatic crash!
          screen = GameScreen.GAME_OVER
          isNitroActive = false
          shakeIntensity = 1.0f
          hitFreezeTimer = 0.06f
          spawnSparks(playerX, 0.8f, 0f, 1.0f, 0.50f, 0.12f, 34)
          spawnSparks(t.x, 0.9f, -relZ, 1.0f, 0.92f, 0.55f, 18)
          onEvent(GameEvent.Crash(++eventSeq))
          return
        }
      }

      // Near-miss bonus check: passing right beside a traffic car without hitting it!
      if (!t.nearMissAwarded && relZ < -0.5f && relZ > -5.5f && dx < PLAYER_HALF_WIDTH + carHalfW + 1.15f) {
        t.nearMissAwarded = true
        nearMissCount++
        combo = min(10, combo + 1)
        maxCombo = max(maxCombo, combo)
        comboTimer = 4.2f
        val bonus = 100 * combo
        score += bonus
        nitroFraction = min(1f, nitroFraction + 0.16f)
        nearMissBannerText = if (combo > 1) "NEAR MISS x$combo  +$bonus" else "NEAR MISS  +$bonus"
        nearMissBannerId = ++eventSeq
        shakeIntensity = max(shakeIntensity, 0.20f)
        spawnSparks((playerX + t.x) * 0.5f, 0.6f, 0.5f, 1.0f, 0.88f, 0.24f, 10)
        onEvent(GameEvent.NearMiss(bonus, combo, nearMissBannerId))
      }
    }
  }

  private fun updatePickups(dt: Float, collect: Boolean) {
    for (p in pickups) {
      if (!p.active) continue
      p.phase += dt * 3.8f
      val relZ = p.worldZ - distance
      if (relZ < -14f) {
        p.active = false
        continue
      }
      if (!collect) continue

      val dx = abs(playerX - p.x)
      val dz = abs(relZ)
      if (dx < 1.85f && dz < 2.85f) {
        p.active = false
        when (p.type) {
          PickupType.COIN -> {
            runCoins += 1
            score += 25f * combo
            spawnSparks(p.x, 0.9f, -relZ, 1.0f, 0.86f, 0.14f, 8)
            onEvent(GameEvent.CoinPickup(++eventSeq))
          }
          PickupType.NITRO -> {
            nitroFraction = min(1f, nitroFraction + 0.42f)
            score += 60f
            spawnSparks(p.x, 0.9f, -relZ, 0.0f, 0.92f, 1.0f, 14)
            onEvent(GameEvent.NitroPickup(++eventSeq))
          }
          PickupType.SHIELD -> {
            hasShield = true
            score += 75f
            spawnSparks(p.x, 0.9f, -relZ, 0.10f, 0.98f, 0.58f, 16)
            onEvent(GameEvent.ShieldPickup(++eventSeq))
          }
        }
      }
    }
  }

  private fun updateParticles(dt: Float) {
    for (pt in particles) {
      if (!pt.active) continue
      pt.life -= dt
      if (pt.life <= 0f) {
        pt.active = false
        continue
      }
      pt.x += pt.vx * dt
      pt.y += pt.vy * dt
      pt.z += pt.vz * dt
      pt.vy -= 12f * dt
      if (pt.y < 0.05f) {
        pt.y = 0.05f
        pt.vy = abs(pt.vy) * 0.4f
      }
    }
  }

  private fun maintainStreams(isDemo: Boolean) {
    val difficulty = (distance / 2600f).coerceIn(0f, 1f)
    while (nextWaveZ < distance + 215f) {
      spawnTrafficWave(nextWaveZ, isDemo)
      val minGap = 24f - difficulty * 7.5f
      val maxGap = 39f - difficulty * 11f
      nextWaveZ += rng.nextFloat() * (maxGap - minGap) + minGap
    }
    while (nextPickupZ < distance + 200f) {
      spawnPickupSequence(nextPickupZ)
      nextPickupZ += rng.nextFloat() * 18f + 32f
    }
  }

  private fun spawnTrafficWave(worldZ: Float, isDemo: Boolean) {
    val difficulty = (distance / 2600f).coerceIn(0f, 1f)
    // ALWAYS guarantee at least 1 completely open lane (usually 2 early on)
    val maxCarsInWave = when {
      isDemo -> 2
      difficulty < 0.25f -> 2
      rng.nextFloat() < 0.45f + difficulty * 0.25f -> 3
      else -> 2
    }
    val openLane = rng.nextInt(RoadMath.LANE_COUNT)
    val candidateLanes = (0 until RoadMath.LANE_COUNT).filter { it != openLane }.shuffled(rng)
    val count = min(maxCarsInWave, candidateLanes.size)

    for (i in 0 until count) {
      val slot = traffic.firstOrNull { !it.active } ?: return
      val lane = candidateLanes[i]
      val typeRoll = rng.nextFloat()
      val type = when {
        typeRoll < 0.42f -> TrafficType.SEDAN
        typeRoll < 0.66f -> TrafficType.HATCH
        typeRoll < 0.86f -> TrafficType.SUV
        else -> TrafficType.TRUCK
      }
      val col = trafficPalette[rng.nextInt(trafficPalette.size)]
      slot.active = true
      slot.worldZ = worldZ + rng.nextFloat() * 9f
      slot.lane = lane
      slot.x = RoadMath.laneCenter(lane)
      slot.targetX = slot.x
      slot.type = type
      // Slightly varied speeds per lane (faster in inner lanes)
      val baseSpeed = when (type) {
        TrafficType.TRUCK -> 13f
        TrafficType.SUV -> 16f
        else -> 18f
      }
      slot.speed = baseSpeed + (if (lane == 1 || lane == 2) 3.5f else 0f) + rng.nextFloat() * 5f
      slot.r = col[0]
      slot.g = col[1]
      slot.b = col[2]
      slot.nearMissAwarded = false
      slot.wheelSpin = rng.nextFloat() * 10f
    }
  }

  private fun spawnPickupSequence(worldZ: Float) {
    val lane = rng.nextInt(RoadMath.LANE_COUNT)
    val x = RoadMath.laneCenter(lane)
    val roll = rng.nextFloat()
    when {
      roll < 0.14f -> spawnSinglePickup(worldZ, x, PickupType.NITRO)
      roll < 0.21f && !hasShield -> spawnSinglePickup(worldZ, x, PickupType.SHIELD)
      else -> {
        // Line of 3-5 shiny gold coins along the lane!
        val count = 3 + rng.nextInt(3)
        for (i in 0 until count) {
          spawnSinglePickup(worldZ + i * 4.6f, x, PickupType.COIN)
        }
      }
    }
  }

  private fun spawnSinglePickup(worldZ: Float, x: Float, type: PickupType) {
    val slot = pickups.firstOrNull { !it.active } ?: return
    slot.active = true
    slot.worldZ = worldZ
    slot.x = x
    slot.type = type
    slot.phase = rng.nextFloat() * 6.28f
  }

  private fun spawnSparks(x: Float, y: Float, z: Float, r: Float, g: Float, b: Float, count: Int) {
    for (i in 0 until count) {
      spawnSingleParticle(
        x = x + (rng.nextFloat() - 0.5f) * 0.6f,
        y = y + (rng.nextFloat() - 0.5f) * 0.4f,
        z = z + (rng.nextFloat() - 0.5f) * 0.6f,
        vx = (rng.nextFloat() - 0.5f) * 14f,
        vy = 2.5f + rng.nextFloat() * 8f,
        vz = (rng.nextFloat() - 0.5f) * 14f,
        life = 0.25f + rng.nextFloat() * 0.35f,
        size = 0.14f + rng.nextFloat() * 0.16f,
        r = r, g = g, b = b
      )
    }
  }

  private fun spawnSingleParticle(
    x: Float, y: Float, z: Float,
    vx: Float, vy: Float, vz: Float,
    life: Float, size: Float,
    r: Float, g: Float, b: Float
  ) {
    val pt = particles.firstOrNull { !it.active } ?: return
    pt.active = true
    pt.x = x; pt.y = y; pt.z = z
    pt.vx = vx; pt.vy = vy; pt.vz = vz
    pt.life = life; pt.maxLife = life
    pt.size = size
    pt.r = r; pt.g = g; pt.b = b
  }

  fun snapshotHud(): HudSnapshot {
    val kmh = (speedMps * KMH_SCALE).toInt().coerceAtLeast(0)
    return HudSnapshot(
      score = score.toInt(),
      distanceMeters = distance.toInt(),
      speedKmh = kmh,
      runCoins = runCoins,
      nitroFraction = nitroFraction,
      isNitroActive = isNitroActive,
      isBraking = isBraking,
      hasShield = hasShield,
      combo = combo,
      maxCombo = maxCombo,
      nearMissCount = nearMissCount,
      nearMissBannerText = if (comboTimer > 2.2f) nearMissBannerText else "",
      nearMissBannerId = nearMissBannerId,
      isNewBest = isNewBest
    )
  }
}
