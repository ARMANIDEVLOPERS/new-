package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.GameScreen
import com.example.model.SteeringMode
import com.example.ui.GameViewModel
import com.example.ui.components.GlGameView
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.GameOverOverlay
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PauseOverlay
import com.example.ui.screens.RacingHud
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
  private val viewModel: GameViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
    )
    setContent {
      MyApplicationTheme {
        val screen by viewModel.screen.collectAsStateWithLifecycle()
        val progress by viewModel.progress.collectAsStateWithLifecycle()
        val hud by viewModel.hud.collectAsStateWithLifecycle()
        val previewCar by viewModel.garagePreviewCar.collectAsStateWithLifecycle()
        val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()

        Box(modifier = Modifier.fillMaxSize()) {
          // Persistent full-bleed live 3D highway world across all screens
          GlGameView(
            renderer = viewModel.renderer,
            modifier = Modifier.fillMaxSize()
          )

          when (screen) {
            GameScreen.HOME -> {
              HomeScreen(
                progress = progress,
                onPlay = viewModel::startRace,
                onOpenGarage = viewModel::openGarage,
                onSelectTrack = viewModel::selectTrack,
                onToggleSound = viewModel::toggleSound,
                onCycleSteering = {
                  val modes = SteeringMode.entries
                  val next = modes[(modes.indexOf(progress.steeringMode) + 1) % modes.size]
                  viewModel.setSteeringMode(next)
                }
              )
            }
            GameScreen.GARAGE -> {
              GarageScreen(
                progress = progress,
                previewCar = previewCar,
                feedbackMessage = feedback,
                onClearFeedback = viewModel::clearFeedback,
                onSelectPreview = viewModel::previewGarageCar,
                onEquipOrUnlock = viewModel::equipOrUnlockCar,
                onOrbitDrag = viewModel::orbitGarage,
                onBack = viewModel::openHome,
                onRaceNow = viewModel::startRace
              )
            }
            GameScreen.PLAYING -> {
              RacingHud(
                hud = hud,
                steeringMode = progress.steeringMode,
                onPause = viewModel::pauseGame,
                onCycleCamera = viewModel::cycleCameraView,
                onSteerLeft = viewModel::setSteerLeft,
                onSteerRight = viewModel::setSteerRight,
                onBrake = viewModel::setBrake,
                onNitro = viewModel::setNitro,
                onDragSteer = viewModel::setDragSteer
              )
            }
            GameScreen.PAUSED -> {
              PauseOverlay(
                steeringMode = progress.steeringMode,
                onSelectSteering = viewModel::setSteeringMode,
                onResume = viewModel::resumeGame,
                onRestart = viewModel::startRace,
                onHome = viewModel::openHome
              )
            }
            GameScreen.GAME_OVER -> {
              GameOverOverlay(
                hud = hud,
                bestScore = progress.bestScore,
                onRestart = viewModel::startRace,
                onGarage = viewModel::openGarage,
                onHome = viewModel::openHome
              )
            }
          }
        }
      }
    }
  }

  override fun onPause() {
    super.onPause()
    viewModel.onAppPause()
  }
}
