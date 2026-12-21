package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import com.example.R
import com.example.model.HudSnapshot
import com.example.model.SteeringMode
import com.example.ui.components.CoinBadge
import com.example.ui.components.GlassPill
import com.example.ui.components.HudIconButton
import com.example.ui.components.NitroMeter
import com.example.ui.components.SpeedLinesOverlay
import com.example.ui.components.SpeedometerGauge
import com.example.ui.theme.ApexCrimson
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonGlass
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.MistSlate
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.ShieldEmerald
import com.example.ui.theme.SolarGold

@Composable
fun RacingHud(
  hud: HudSnapshot,
  steeringMode: SteeringMode,
  onPause: () -> Unit,
  onCycleCamera: () -> Unit,
  onSteerLeft: (Boolean) -> Unit,
  onSteerRight: (Boolean) -> Unit,
  onBrake: (Boolean) -> Unit,
  onNitro: (Boolean) -> Unit,
  onDragSteer: (Float) -> Unit
) {
  BackHandler { onPause() }

  // Full-screen drag steering layer behind controls (always works nicely in TOUCH & DRAG modes)
  Box(
    modifier = Modifier
      .fillMaxSize()
      .then(
        if (steeringMode != SteeringMode.TILT) {
          Modifier.pointerInput(steeringMode) {
            detectDragGestures(
              onDragStart = { onDragSteer(0f) },
              onDragEnd = { onDragSteer(0f) },
              onDragCancel = { onDragSteer(0f) },
              onDrag = { change, dragAmount ->
                change.consume()
                val normalized = (dragAmount.x / 22f).coerceIn(-1f, 1f)
                onDragSteer(normalized)
              }
            )
          }
        } else Modifier
      )
  ) {
    // Radial edge speed streaks during high speed & nitro!
    SpeedLinesOverlay(speedKmh = hud.speedKmh, isNitroActive = hud.isNitroActive)

    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 14.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.SpaceBetween
    ) {
      // TOP HUD BAR
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
      ) {
        // Left: Score, Distance & Active Combo
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          GlassPill(borderColor = CarbonBorder) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              Column {
                Text(
                  text = stringResource(R.string.label_score),
                  style = MaterialTheme.typography.labelSmall,
                  color = MistSlate
                )
                Text(
                  text = "${hud.score}",
                  style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp),
                  color = if (hud.isNewBest) SolarGold else CrispWhite
                )
              }
              Column {
                Text(
                  text = stringResource(R.string.label_distance),
                  style = MaterialTheme.typography.labelSmall,
                  color = MistSlate
                )
                Text(
                  text = "${hud.distanceMeters}m",
                  style = MaterialTheme.typography.titleLarge.copy(fontSize = 14.sp),
                  color = NitroCyan
                )
              }
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CoinBadge(amount = hud.runCoins)
            if (hud.hasShield) {
              GlassPill(borderColor = ShieldEmerald.copy(alpha = 0.8f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = "Shield active",
                    tint = ShieldEmerald,
                    modifier = Modifier.size(16.dp)
                  )
                  Spacer(Modifier.width(4.dp))
                  Text(
                    text = stringResource(R.string.label_shield_active),
                    style = MaterialTheme.typography.labelSmall,
                    color = ShieldEmerald
                  )
                }
              }
            }
          }
        }

        // Right: Camera toggle + Pause
        Row(verticalAlignment = Alignment.CenterVertically) {
          HudIconButton(
            icon = Icons.Rounded.Videocam,
            contentDescription = stringResource(R.string.label_camera_toggle),
            onClick = onCycleCamera,
            tint = CrispWhite,
            testTag = "hud_camera_button"
          )
          HudIconButton(
            icon = Icons.Rounded.Pause,
            contentDescription = stringResource(R.string.btn_pause),
            onClick = onPause,
            tint = CrispWhite,
            testTag = "hud_pause_button"
          )
        }
      }

      // CENTER POPUP: Near Miss & Combo Burst
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f),
        contentAlignment = Alignment.TopCenter
      ) {
        androidx.compose.animation.AnimatedVisibility(
          visible = hud.nearMissBannerText.isNotEmpty(),
          enter = fadeIn() + scaleIn(initialScale = 0.8f),
          exit = fadeOut() + scaleOut(targetScale = 1.1f),
          modifier = Modifier.padding(top = 18.dp)
        ) {
          GlassPill(
            borderColor = SolarGold.copy(alpha = 0.85f),
            backgroundColor = Color(0xCC1A1305)
          ) {
            Text(
              text = hud.nearMissBannerText,
              style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
              color = SolarGold
            )
          }
        }
      }

      // BOTTOM CONTROLS & INSTRUMENT CLUSTER
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        // Instrument row: Speedometer + Nitro bar
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Bottom
        ) {
          SpeedometerGauge(
            speedKmh = hud.speedKmh,
            isNitroActive = hud.isNitroActive
          )
          Spacer(Modifier.width(12.dp))
          Column(
            modifier = Modifier
              .weight(1f)
              .padding(bottom = 12.dp),
            horizontalAlignment = Alignment.End
          ) {
            if (hud.combo > 1) {
              Text(
                text = "COMBO x${hud.combo}",
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                color = SolarGold
              )
              Spacer(Modifier.height(4.dp))
            }
            NitroMeter(
              fraction = hud.nitroFraction,
              isActive = hud.isNitroActive,
              modifier = Modifier.fillMaxWidth()
            )
          }
        }

        // Thumb Controls Row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          if (steeringMode == SteeringMode.TOUCH) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              HoldActionButton(
                onPressChanged = onSteerLeft,
                modifier = Modifier
                  .size(72.dp)
                  .testTag("steer_left_button"),
                backgroundColor = CarbonGlass,
                pressedColor = NitroCyan.copy(alpha = 0.45f),
                borderColor = CrispWhite.copy(alpha = 0.35f)
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                  contentDescription = stringResource(R.string.btn_steer_left),
                  tint = CrispWhite,
                  modifier = Modifier.size(38.dp)
                )
              }
              HoldActionButton(
                onPressChanged = onSteerRight,
                modifier = Modifier
                  .size(72.dp)
                  .testTag("steer_right_button"),
                backgroundColor = CarbonGlass,
                pressedColor = NitroCyan.copy(alpha = 0.45f),
                borderColor = CrispWhite.copy(alpha = 0.35f)
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                  contentDescription = stringResource(R.string.btn_steer_right),
                  tint = CrispWhite,
                  modifier = Modifier.size(38.dp)
                )
              }
            }
          } else {
            GlassPill(modifier = Modifier.height(52.dp)) {
              Text(
                text = stringResource(
                  if (steeringMode == SteeringMode.TILT) R.string.hint_tilt_to_steer else R.string.hint_drag_to_steer
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MistSlate
              )
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            // Brake Pedal
            HoldActionButton(
              onPressChanged = onBrake,
              modifier = Modifier
                .width(66.dp)
                .height(66.dp)
                .testTag("brake_button"),
              backgroundColor = Color(0xBB2A0A12),
              pressedColor = ApexCrimson.copy(alpha = 0.72f),
              borderColor = ApexCrimson.copy(alpha = 0.65f)
            ) {
              Text(
                text = "BRK",
                style = MaterialTheme.typography.labelMedium,
                color = CrispWhite
              )
            }

            // Nitro Boost Trigger
            HoldActionButton(
              onPressChanged = onNitro,
              modifier = Modifier
                .size(76.dp)
                .testTag("nitro_button"),
              backgroundColor = if (hud.nitroFraction > 0.08f) Color(0xCC00394D) else CarbonGlass,
              pressedColor = NitroCyan.copy(alpha = 0.85f),
              borderColor = if (hud.nitroFraction > 0.08f) NitroCyan else CarbonBorder,
              isCircle = true
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                  imageVector = Icons.Rounded.Bolt,
                  contentDescription = stringResource(R.string.btn_nitro),
                  tint = if (hud.nitroFraction > 0.08f) NitroCyan else MistSlate,
                  modifier = Modifier.size(28.dp)
                )
                Text(
                  text = "NOS",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (hud.nitroFraction > 0.08f) CrispWhite else MistSlate
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HoldActionButton(
  onPressChanged: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  backgroundColor: Color,
  pressedColor: Color,
  borderColor: Color,
  isCircle: Boolean = false,
  content: @Composable () -> Unit
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()

  LaunchedEffect(isPressed) {
    onPressChanged(isPressed)
  }
  DisposableEffect(Unit) {
    onDispose { onPressChanged(false) }
  }

  val shape = if (isCircle) CircleShape else RoundedCornerShape(18.dp)
  Box(
    modifier = modifier
      .clip(shape)
      .background(
        if (isPressed) Brush.radialGradient(listOf(pressedColor, pressedColor.copy(alpha = 0.6f)))
        else Brush.radialGradient(listOf(backgroundColor, backgroundColor))
      )
      .border(if (isPressed) 2.5.dp else 1.5.dp, if (isPressed) CrispWhite else borderColor, shape)
      .clickable(
        interactionSource = interactionSource,
        indication = null,
        onClick = {}
      ),
    contentAlignment = Alignment.Center
  ) {
    content()
  }
}
