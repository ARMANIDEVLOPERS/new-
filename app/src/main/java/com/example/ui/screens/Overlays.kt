package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.HudSnapshot
import com.example.model.SteeringMode
import com.example.ui.components.GlassPill
import com.example.ui.components.MotorsportButton
import com.example.ui.theme.ApexCrimson
import com.example.ui.theme.ApexCrimsonDark
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonGlass
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CarbonSurfaceHigh
import com.example.ui.theme.CarbonVoid
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.MistSlate
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.SolarGold

@Composable
fun PauseOverlay(
  steeringMode: SteeringMode,
  onSelectSteering: (SteeringMode) -> Unit,
  onResume: () -> Unit,
  onRestart: () -> Unit,
  onHome: () -> Unit
) {
  BackHandler { onResume() }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(CarbonVoid.copy(alpha = 0.72f))
      .padding(24.dp),
    contentAlignment = Alignment.Center
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 420.dp)
        .clip(RoundedCornerShape(24.dp))
        .background(CarbonSurface.copy(alpha = 0.96f))
        .border(1.dp, CarbonBorder, RoundedCornerShape(24.dp))
        .padding(22.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Text(
        text = stringResource(R.string.label_paused),
        style = MaterialTheme.typography.displaySmall,
        color = CrispWhite
      )

      Spacer(Modifier.height(18.dp))

      Text(
        text = stringResource(R.string.label_control_mode),
        style = MaterialTheme.typography.labelMedium,
        color = MistSlate
      )
      Spacer(Modifier.height(8.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        SteeringMode.entries.forEach { mode ->
          val selected = mode == steeringMode
          Box(
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(if (selected) NitroCyan.copy(alpha = 0.22f) else CarbonGlass)
              .border(if (selected) 1.5.dp else 1.dp, if (selected) NitroCyan else CarbonBorder, RoundedCornerShape(12.dp))
              .clickable { onSelectSteering(mode) }
              .testTag("pause_steer_${mode.name.lowercase()}"),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = mode.labelResName,
              style = MaterialTheme.typography.labelMedium,
              color = if (selected) NitroCyan else MistSlate
            )
          }
        }
      }

      Spacer(Modifier.height(20.dp))

      MotorsportButton(
        text = stringResource(R.string.btn_resume),
        onClick = onResume,
        icon = Icons.Rounded.PlayArrow,
        primaryColor = ApexCrimson,
        secondaryColor = ApexCrimsonDark,
        modifier = Modifier.fillMaxWidth(),
        testTag = "pause_resume_button"
      )
      Spacer(Modifier.height(10.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        MotorsportButton(
          text = stringResource(R.string.btn_menu),
          onClick = onHome,
          icon = Icons.Rounded.Home,
          primaryColor = CarbonSurfaceHigh,
          secondaryColor = CarbonGlass,
          height = 50.dp,
          modifier = Modifier.weight(1f),
          testTag = "pause_home_button"
        )
        MotorsportButton(
          text = "RETRY",
          onClick = onRestart,
          icon = Icons.Rounded.Replay,
          primaryColor = CarbonSurfaceHigh,
          secondaryColor = CarbonGlass,
          height = 50.dp,
          modifier = Modifier.weight(1f),
          testTag = "pause_restart_button"
        )
      }
    }
  }
}

@Composable
fun GameOverOverlay(
  hud: HudSnapshot,
  bestScore: Int,
  onRestart: () -> Unit,
  onGarage: () -> Unit,
  onHome: () -> Unit
) {
  BackHandler { onHome() }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(CarbonVoid.copy(alpha = 0.78f))
      .padding(24.dp),
    contentAlignment = Alignment.Center
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 430.dp)
        .clip(RoundedCornerShape(24.dp))
        .background(CarbonSurface.copy(alpha = 0.96f))
        .border(1.5.dp, if (hud.isNewBest) SolarGold.copy(alpha = 0.75f) else ApexCrimson.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
        .padding(22.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      if (hud.isNewBest) {
        GlassPill(borderColor = SolarGold) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.EmojiEvents,
              contentDescription = "New best",
              tint = SolarGold,
              modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = stringResource(R.string.label_new_best),
              style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
              color = SolarGold
            )
          }
        }
        Spacer(Modifier.height(10.dp))
      }

      Text(
        text = stringResource(R.string.label_game_over),
        style = MaterialTheme.typography.displaySmall,
        color = ApexCrimson
      )

      Spacer(Modifier.height(6.dp))

      Text(
        text = "${hud.score}",
        style = MaterialTheme.typography.displayLarge.copy(fontSize = 46.sp),
        color = CrispWhite
      )
      Text(
        text = "${stringResource(R.string.label_best)}: $bestScore",
        style = MaterialTheme.typography.labelMedium,
        color = MistSlate
      )

      Spacer(Modifier.height(18.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        ResultStatTile(
          label = stringResource(R.string.label_distance),
          value = "${hud.distanceMeters}m",
          accent = NitroCyan,
          modifier = Modifier.weight(1f)
        )
        ResultStatTile(
          label = stringResource(R.string.label_run_coins),
          value = "+${hud.runCoins}",
          accent = SolarGold,
          modifier = Modifier.weight(1f)
        )
        ResultStatTile(
          label = stringResource(R.string.label_max_combo),
          value = "x${hud.maxCombo}",
          accent = ApexCrimson,
          modifier = Modifier.weight(1f)
        )
      }

      Spacer(Modifier.height(20.dp))

      MotorsportButton(
        text = stringResource(R.string.btn_restart),
        onClick = onRestart,
        icon = Icons.Rounded.Replay,
        primaryColor = ApexCrimson,
        secondaryColor = ApexCrimsonDark,
        modifier = Modifier.fillMaxWidth(),
        testTag = "gameover_restart_button"
      )
      Spacer(Modifier.height(10.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        MotorsportButton(
          text = stringResource(R.string.btn_menu),
          onClick = onHome,
          icon = Icons.Rounded.Home,
          primaryColor = CarbonSurfaceHigh,
          secondaryColor = CarbonGlass,
          height = 50.dp,
          modifier = Modifier.weight(1f),
          testTag = "gameover_home_button"
        )
        MotorsportButton(
          text = stringResource(R.string.btn_garage),
          onClick = onGarage,
          icon = Icons.Rounded.DirectionsCar,
          primaryColor = CarbonSurfaceHigh,
          secondaryColor = CarbonGlass,
          height = 50.dp,
          modifier = Modifier.weight(1f),
          testTag = "gameover_garage_button"
        )
      }
    }
  }
}

@Composable
private fun ResultStatTile(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .background(CarbonGlass)
      .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
      .padding(vertical = 10.dp, horizontal = 6.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
      color = MistSlate,
      maxLines = 1
    )
    Spacer(Modifier.height(4.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.titleLarge.copy(fontSize = 15.sp),
      color = accent
    )
  }
}
