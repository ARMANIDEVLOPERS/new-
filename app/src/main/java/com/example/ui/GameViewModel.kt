package com.example.ui

import android.app.Application
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import com.example.audio.SoundEngine
import com.example.engine.GameSimulation
import com.example.engine.HighwayRenderer
import com.example.model.CameraView
import com.example.model.CarSpec
import com.example.model.GameCatalog
import com.example.model.GameEvent
import com.example.model.GameRepository
import com.example.model.GameScreen
import com.example.model.HudSnapshot
import com.example.model.PersistentProgress
import com.example.model.SteeringMode
import com.example.model.TrackTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class GameViewModel(application: Application) : AndroidViewModel(application), SensorEventListener {
  private val repository = GameRepository(application)
  val soundEngine = SoundEngine()

  private val _progress = MutableStateFlow(repository.load())
  val progress: StateFlow<PersistentProgress> = _progress.asStateFlow()

  private val _screen = MutableStateFlow(GameScreen.HOME)
  val screen: StateFlow<GameScreen> = _screen.asStateFlow()

  private val _hud = MutableStateFlow(HudSnapshot())
  val hud: StateFlow<HudSnapshot> = _hud.asStateFlow()

  private val _garagePreviewCar = MutableStateFlow(GameCatalog.findCar(_progress.value.selectedCarId))
  val garagePreviewCar: StateFlow<CarSpec> = _garagePreviewCar.asStateFlow()

  private val _feedbackMessage = MutableStateFlow<String?>(null)
  val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

  private val sensorManager = application.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
  private val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
  private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    (application.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
  } else {
    @Suppress("DEPRECATION")
    application.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
  }

  val simulation: GameSimulation = GameSimulation { event -> handleGameEvent(event) }
  val renderer: HighwayRenderer = HighwayRenderer(simulation) {
    _hud.value = simulation.snapshotHud()
  }

  private var runResultsSaved = false

  init {
    val initProgress = _progress.value
    soundEngine.enabled = initProgress.soundEnabled
    simulation.setCar(GameCatalog.findCar(initProgress.selectedCarId))
    simulation.currentBestScore = initProgress.bestScore
    renderer.trackTheme = GameCatalog.findTrack(initProgress.selectedTrackId)
    renderer.cameraView = initProgress.cameraView
  }

  private fun handleGameEvent(event: GameEvent) {
    when (event) {
      is GameEvent.CoinPickup -> {
        soundEngine.playCoin(simulation.combo)
        hapticTick(10L, 45)
      }
      is GameEvent.NearMiss -> {
        soundEngine.playNearMiss(event.combo)
        hapticTick(24L, 120)
      }
      is GameEvent.NitroPickup -> {
        soundEngine.playNitroPickup()
        hapticTick(30L, 140)
      }
      is GameEvent.ShieldPickup -> {
        soundEngine.playShieldPickup()
        hapticTick(30L, 120)
      }
      is GameEvent.ShieldBreak -> {
        soundEngine.playShieldBreak()
        hapticTick(80L, 200)
      }
      is GameEvent.SpeedMilestone -> {
        hapticTick(20L, 90)
      }
      is GameEvent.Crash -> {
        soundEngine.playCrash()
        hapticTick(140L, 255)
        val snap = simulation.snapshotHud()
        _hud.value = snap
        persistRunResult(snap)
        _screen.value = GameScreen.GAME_OVER
        unregisterTilt()
      }
    }
  }

  private fun persistRunResult(snap: HudSnapshot) {
    if (runResultsSaved) return
    runResultsSaved = true
    _progress.update { current ->
      val updated = current.copy(
        bestScore = maxOf(current.bestScore, snap.score),
        totalCoins = current.totalCoins + snap.runCoins
      )
      repository.save(updated)
      updated
    }
  }

  fun startRace() {
    soundEngine.playUiTap()
    runResultsSaved = false
    val p = _progress.value
    val car = GameCatalog.findCar(p.selectedCarId)
    simulation.startRace(car, p.bestScore)
    renderer.trackTheme = GameCatalog.findTrack(p.selectedTrackId)
    renderer.cameraView = p.cameraView
    _hud.value = simulation.snapshotHud()
    _screen.value = GameScreen.PLAYING
    if (p.steeringMode == SteeringMode.TILT) registerTilt() else unregisterTilt()
  }

  fun pauseGame() {
    if (_screen.value != GameScreen.PLAYING) return
    soundEngine.playUiTap()
    simulation.setMode(GameScreen.PAUSED)
    _screen.value = GameScreen.PAUSED
    unregisterTilt()
  }

  fun resumeGame() {
    if (_screen.value != GameScreen.PAUSED) return
    soundEngine.playUiTap()
    simulation.setMode(GameScreen.PLAYING)
    _screen.value = GameScreen.PLAYING
    if (_progress.value.steeringMode == SteeringMode.TILT) registerTilt()
  }

  fun openHome() {
    soundEngine.playUiTap()
    if (_screen.value == GameScreen.PLAYING || _screen.value == GameScreen.PAUSED) {
      val snap = simulation.snapshotHud()
      if (snap.runCoins > 0 || snap.score > 0) {
        persistRunResult(snap)
      }
    }
    val selected = GameCatalog.findCar(_progress.value.selectedCarId)
    simulation.setCar(selected)
    simulation.setMode(GameScreen.HOME)
    _screen.value = GameScreen.HOME
    unregisterTilt()
  }

  fun openGarage() {
    soundEngine.playUiTap()
    val selected = GameCatalog.findCar(_progress.value.selectedCarId)
    _garagePreviewCar.value = selected
    simulation.setCar(selected)
    simulation.setMode(GameScreen.GARAGE)
    _screen.value = GameScreen.GARAGE
    unregisterTilt()
  }

  fun previewGarageCar(car: CarSpec) {
    soundEngine.playUiTap()
    _garagePreviewCar.value = car
    simulation.setCar(car)
  }

  fun orbitGarage(deltaX: Float) {
    simulation.orbitGarageBy(-deltaX * 0.0085f)
  }

  fun equipOrUnlockCar(car: CarSpec) {
    val p = _progress.value
    if (car.id in p.unlockedCarIds) {
      soundEngine.playUiTap()
      val updated = p.copy(selectedCarId = car.id)
      _progress.value = updated
      repository.save(updated)
      simulation.setCar(car)
      _feedbackMessage.value = null
    } else if (p.totalCoins >= car.unlockCost) {
      soundEngine.playShieldPickup()
      hapticTick(40L, 180)
      val updated = p.copy(
        totalCoins = p.totalCoins - car.unlockCost,
        unlockedCarIds = p.unlockedCarIds + car.id,
        selectedCarId = car.id
      )
      _progress.value = updated
      repository.save(updated)
      simulation.setCar(car)
      _feedbackMessage.value = null
    } else {
      soundEngine.playUiTap()
      val needed = car.unlockCost - p.totalCoins
      _feedbackMessage.value = "Need $needed more coins"
    }
  }

  fun clearFeedback() {
    _feedbackMessage.value = null
  }

  fun selectTrack(track: TrackTheme) {
    soundEngine.playUiTap()
    renderer.trackTheme = track
    _progress.update { current ->
      val updated = current.copy(selectedTrackId = track.id)
      repository.save(updated)
      updated
    }
  }

  fun toggleSound() {
    val next = !_progress.value.soundEnabled
    soundEngine.enabled = next
    if (next) soundEngine.playUiTap()
    _progress.update { current ->
      val updated = current.copy(soundEnabled = next)
      repository.save(updated)
      updated
    }
  }

  fun setSteeringMode(mode: SteeringMode) {
    soundEngine.playUiTap()
    _progress.update { current ->
      val updated = current.copy(steeringMode = mode)
      repository.save(updated)
      updated
    }
    if (mode == SteeringMode.TILT && _screen.value == GameScreen.PLAYING) {
      registerTilt()
    } else {
      unregisterTilt()
      simulation.inputTiltSteer = 0f
    }
  }

  fun cycleCameraView() {
    soundEngine.playUiTap()
    val views = CameraView.entries
    val next = views[(views.indexOf(_progress.value.cameraView) + 1) % views.size]
    renderer.cameraView = next
    _progress.update { current ->
      val updated = current.copy(cameraView = next)
      repository.save(updated)
      updated
    }
  }

  // Input forwarding
  fun setSteerLeft(pressed: Boolean) { simulation.inputLeft = pressed }
  fun setSteerRight(pressed: Boolean) { simulation.inputRight = pressed }
  fun setBrake(pressed: Boolean) { simulation.inputBrake = pressed }
  fun setNitro(pressed: Boolean) { simulation.inputNitro = pressed }
  fun setDragSteer(value: Float) { simulation.inputDragSteer = value.coerceIn(-1f, 1f) }

  private fun registerTilt() {
    accelerometer?.let {
      sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
    }
  }

  private fun unregisterTilt() {
    sensorManager?.unregisterListener(this)
    simulation.inputTiltSteer = 0f
  }

  override fun onSensorChanged(event: SensorEvent?) {
    if (event?.sensor?.type == Sensor.TYPE_ACCELEROMETER && _progress.value.steeringMode == SteeringMode.TILT) {
      // Negative X tilts phone right -> steer right
      val raw = (-event.values[0] / 4.2f).coerceIn(-1f, 1f)
      simulation.inputTiltSteer = if (kotlin.math.abs(raw) < 0.08f) 0f else raw
    }
  }

  override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

  private fun hapticTick(durationMs: Long, amplitude: Int) {
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vibrator?.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
      }
    } catch (_: Throwable) {
      // Safe fallback when vibration permission/hardware unavailable
    }
  }

  fun onAppPause() {
    if (_screen.value == GameScreen.PLAYING) {
      pauseGame()
    }
    unregisterTilt()
  }

  override fun onCleared() {
    unregisterTilt()
    soundEngine.release()
    super.onCleared()
  }
}
