package com.example.model

import android.content.Context
import androidx.core.content.edit

class GameRepository(context: Context) {
  private val prefs = context.getSharedPreferences("apex_rush_prefs", Context.MODE_PRIVATE)

  fun load(): PersistentProgress {
    val bestScore = prefs.getInt(KEY_BEST_SCORE, 0)
    val totalCoins = prefs.getInt(KEY_TOTAL_COINS, 0)
    val unlockedSet = prefs.getStringSet(KEY_UNLOCKED_CARS, null)?.toSet() ?: setOf("viper_gt")
    val selectedCarId = prefs.getString(KEY_SELECTED_CAR, "viper_gt") ?: "viper_gt"
    val selectedTrackId = prefs.getString(KEY_SELECTED_TRACK, "sunset_strip") ?: "sunset_strip"
    val soundEnabled = prefs.getBoolean(KEY_SOUND_ENABLED, true)
    val steeringName = prefs.getString(KEY_STEERING_MODE, SteeringMode.TOUCH.name)
    val steeringMode = SteeringMode.entries.firstOrNull { it.name == steeringName } ?: SteeringMode.TOUCH
    val camName = prefs.getString(KEY_CAMERA_VIEW, CameraView.CHASE.name)
    val cameraView = CameraView.entries.firstOrNull { it.name == camName } ?: CameraView.CHASE

    return PersistentProgress(
      bestScore = bestScore,
      totalCoins = totalCoins,
      unlockedCarIds = unlockedSet + "viper_gt",
      selectedCarId = if (selectedCarId in unlockedSet || selectedCarId == "viper_gt") selectedCarId else "viper_gt",
      selectedTrackId = selectedTrackId,
      soundEnabled = soundEnabled,
      steeringMode = steeringMode,
      cameraView = cameraView
    )
  }

  fun save(progress: PersistentProgress) {
    prefs.edit {
      putInt(KEY_BEST_SCORE, progress.bestScore)
      putInt(KEY_TOTAL_COINS, progress.totalCoins)
      putStringSet(KEY_UNLOCKED_CARS, progress.unlockedCarIds)
      putString(KEY_SELECTED_CAR, progress.selectedCarId)
      putString(KEY_SELECTED_TRACK, progress.selectedTrackId)
      putBoolean(KEY_SOUND_ENABLED, progress.soundEnabled)
      putString(KEY_STEERING_MODE, progress.steeringMode.name)
      putString(KEY_CAMERA_VIEW, progress.cameraView.name)
    }
  }

  companion object {
    private const val KEY_BEST_SCORE = "best_score"
    private const val KEY_TOTAL_COINS = "total_coins"
    private const val KEY_UNLOCKED_CARS = "unlocked_cars"
    private const val KEY_SELECTED_CAR = "selected_car"
    private const val KEY_SELECTED_TRACK = "selected_track"
    private const val KEY_SOUND_ENABLED = "sound_enabled"
    private const val KEY_STEERING_MODE = "steering_mode"
    private const val KEY_CAMERA_VIEW = "camera_view"
  }
}
