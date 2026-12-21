package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.GameCatalog
import com.example.model.PersistentProgress
import com.example.model.SteeringMode
import com.example.model.TrackTheme
import com.example.ui.components.CoinBadge
import com.example.ui.components.GlassPill
import com.example.ui.components.HudIconButton
import com.example.ui.components.MotorsportButton
import com.example.ui.theme.ApexCrimson
import com.example.ui.theme.ApexCrimsonDark
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonGlass
import com.example.ui.theme.CarbonSurfaceHigh
import com.example.ui.theme.CarbonVoid
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.MistSlate
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.SolarGold

@Composable
fun HomeScreen(
  progress: PersistentProgress,
  onPlay: () -> Unit,
  onOpenGarage: () -> Unit,
  onSelectTrack: (TrackTheme) -> Unit,
  onToggleSound: () -> Unit,
  onCycleSteering: () -> Unit
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          0f to CarbonVoid.copy(alpha = 0.65f),
          0.32f to Color.Transparent,
          0.62f to Color.Transparent,
          1f to CarbonVoid.copy(alpha = 0.88f)
        )
      )
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 20.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween
    ) {
      // Top Bar: Best Score, Coins, Audio & Steering Mode
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 600.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassPill(borderColor = SolarGold.copy(alpha = 0.40f)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Rounded.EmojiEvents,
                  contentDescription = "Best score",
                  tint = SolarGold,
                  modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                  text = "${progress.bestScore}",
                  style = MaterialTheme.typography.titleLarge.copy(fontSize = 14.sp),
                  color = CrispWhite
                )
              }
            }
            CoinBadge(amount = progress.totalCoins)
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            HudIconButton(
              icon = Icons.Rounded.Tune,
              contentDescription = stringResource(R.string.btn_controls),
              onClick = onCycleSteering,
              tint = NitroCyan,
              testTag = "home_steering_button"
            )
            HudIconButton(
              icon = if (progress.soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
              contentDescription = stringResource(if (progress.soundEnabled) R.string.btn_sound_on else R.string.btn_sound_off),
              onClick = onToggleSound,
              tint = if (progress.soundEnabled) CrispWhite else MistSlate,
              testTag = "home_sound_button"
            )
          }
        }

        Spacer(Modifier.height(14.dp))

        // Bold Floating Title Mark
        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Text(
            text = "APEX RUSH",
            style = MaterialTheme.typography.displayLarge.copy(
              fontSize = 38.sp,
              letterSpacing = 3.sp
            ),
            color = CrispWhite
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Box(
              modifier = Modifier
                .width(24.dp)
                .height(3.dp)
                .background(ApexCrimson, RoundedCornerShape(2.dp))
            )
            Text(
              text = stringResource(R.string.game_subtitle),
              style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 3.sp),
              color = NitroCyan
            )
            Box(
              modifier = Modifier
                .width(24.dp)
                .height(3.dp)
                .background(ApexCrimson, RoundedCornerShape(2.dp))
            )
          }
        }
      }

      // Bottom Dock: Track Selector, Current Car Pill, RACE & GARAGE actions
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 560.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        // Track selector chips (>=48dp touch height)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          GameCatalog.TRACKS.forEach { track ->
            val selected = track.id == progress.selectedTrackId
            val accent = Color(track.accentColor)
            val borderColor by animateColorAsState(
              if (selected) accent else CarbonBorder,
              label = "track_border"
            )
            Box(
              modifier = Modifier
                .weight(1f)
                .height(50.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (selected) accent.copy(alpha = 0.22f) else CarbonGlass)
                .border(if (selected) 2.dp else 1.dp, borderColor, RoundedCornerShape(14.dp))
                .clickable { onSelectTrack(track) }
                .testTag("track_chip_${track.id}"),
              contentAlignment = Alignment.Center
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                  text = track.name,
                  style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                  color = if (selected) CrispWhite else MistSlate
                )
                Text(
                  text = track.subtitle,
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                  color = if (selected) accent else MistSlate.copy(alpha = 0.7f),
                  maxLines = 1
                )
              }
            }
          }
        }

        Spacer(Modifier.height(10.dp))

        // Steering mode indicator strip
        val steeringLabel = when (progress.steeringMode) {
          SteeringMode.TOUCH -> "STEER: TOUCH + DRAG"
          SteeringMode.DRAG -> "STEER: DRAG ONLY"
          SteeringMode.TILT -> "STEER: TILT SENSOR"
        }
        val activeCar = GameCatalog.findCar(progress.selectedCarId)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color(activeCar.swatchColor))
            )
            Spacer(Modifier.width(7.dp))
            Text(
              text = "${activeCar.name}  •  ${activeCar.maxSpeedKmh} KM/H",
              style = MaterialTheme.typography.labelMedium,
              color = CrispWhite
            )
          }
          Text(
            text = steeringLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MistSlate
          )
        }

        Spacer(Modifier.height(12.dp))

        // Primary CTAs: GARAGE + RACE
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          MotorsportButton(
            text = stringResource(R.string.btn_garage),
            onClick = onOpenGarage,
            icon = Icons.Rounded.DirectionsCar,
            primaryColor = CarbonSurfaceHigh,
            secondaryColor = CarbonGlass,
            contentColor = CrispWhite,
            height = 58.dp,
            modifier = Modifier.weight(0.9f),
            testTag = "home_garage_button"
          )
          MotorsportButton(
            text = stringResource(R.string.btn_play),
            onClick = onPlay,
            icon = Icons.Rounded.PlayArrow,
            primaryColor = ApexCrimson,
            secondaryColor = ApexCrimsonDark,
            contentColor = CrispWhite,
            height = 58.dp,
            modifier = Modifier.weight(1.35f),
            testTag = "home_race_button"
          )
        }
      }
    }
  }
}
