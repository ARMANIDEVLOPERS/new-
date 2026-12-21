package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.R
import com.example.model.CarSpec
import com.example.model.GameCatalog
import com.example.model.PersistentProgress
import com.example.ui.components.CoinBadge
import com.example.ui.components.GlassPill
import com.example.ui.components.HudIconButton
import com.example.ui.components.MotorsportButton
import com.example.ui.components.StatBar
import com.example.ui.theme.ApexCrimson
import com.example.ui.theme.ApexCrimsonDark
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonGlass
import com.example.ui.theme.CarbonVoid
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.MistSlate
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.ShieldEmerald
import com.example.ui.theme.SolarGold
import com.example.ui.theme.SolarGoldDark
import kotlinx.coroutines.delay

@Composable
fun GarageScreen(
  progress: PersistentProgress,
  previewCar: CarSpec,
  feedbackMessage: String?,
  onClearFeedback: () -> Unit,
  onSelectPreview: (CarSpec) -> Unit,
  onEquipOrUnlock: (CarSpec) -> Unit,
  onOrbitDrag: (Float) -> Unit,
  onBack: () -> Unit,
  onRaceNow: () -> Unit
) {
  BackHandler { onBack() }

  LaunchedEffect(feedbackMessage) {
    if (feedbackMessage != null) {
      delay(2200)
      onClearFeedback()
    }
  }

  val isUnlocked = previewCar.id in progress.unlockedCarIds
  val isEquipped = previewCar.id == progress.selectedCarId
  val carAccent = Color(previewCar.swatchColor)

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          0f to CarbonVoid.copy(alpha = 0.55f),
          0.25f to Color.Transparent,
          0.55f to Color.Transparent,
          1f to CarbonVoid.copy(alpha = 0.94f)
        )
      )
  ) {
    // Invisible orbit drag zone over the live 3D car showcase
    Box(
      modifier = Modifier
        .fillMaxSize()
        .pointerInput(Unit) {
          detectHorizontalDragGestures { _, dragAmount ->
            onOrbitDrag(dragAmount)
          }
        }
    )

    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 20.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween
    ) {
      // Top Bar
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 600.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          HudIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = stringResource(R.string.btn_back),
            onClick = onBack,
            testTag = "garage_back_button"
          )
          Spacer(Modifier.width(4.dp))
          Text(
            text = stringResource(R.string.label_garage_title),
            style = MaterialTheme.typography.headlineMedium,
            color = CrispWhite
          )
        }
        CoinBadge(amount = progress.totalCoins)
      }

      // Bottom Spec Card + Car Selector + CTA
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 560.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        AnimatedVisibility(visible = feedbackMessage != null) {
          GlassPill(
            modifier = Modifier.padding(bottom = 8.dp),
            borderColor = ApexCrimson.copy(alpha = 0.7f),
            backgroundColor = CarbonVoid.copy(alpha = 0.85f)
          ) {
            Text(
              text = feedbackMessage ?: "",
              style = MaterialTheme.typography.labelMedium,
              color = ApexCrimson
            )
          }
        }

        Text(
          text = "DRAG TO ROTATE",
          style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp),
          color = CrispWhite.copy(alpha = 0.65f)
        )
        Spacer(Modifier.height(10.dp))

        // Specs Card
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(CarbonGlass)
            .border(1.dp, carAccent.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .padding(16.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text(
                text = previewCar.name,
                style = MaterialTheme.typography.displaySmall.copy(fontSize = 22.sp),
                color = CrispWhite
              )
              Text(
                text = previewCar.tagline,
                style = MaterialTheme.typography.bodyMedium,
                color = MistSlate
              )
            }
            GlassPill(borderColor = carAccent.copy(alpha = 0.6f)) {
              Text(
                text = "${previewCar.maxSpeedKmh} KM/H",
                style = MaterialTheme.typography.labelMedium,
                color = carAccent
              )
            }
          }

          Spacer(Modifier.height(12.dp))

          StatBar(
            label = stringResource(R.string.label_speed_stat),
            value = previewCar.speedRating,
            accentColor = ApexCrimson
          )
          Spacer(Modifier.height(8.dp))
          StatBar(
            label = stringResource(R.string.label_handling_stat),
            value = previewCar.handlingRating,
            accentColor = ShieldEmerald
          )
          Spacer(Modifier.height(8.dp))
          StatBar(
            label = stringResource(R.string.label_nitro_stat),
            value = previewCar.nitroRating,
            accentColor = NitroCyan
          )
        }

        Spacer(Modifier.height(12.dp))

        // Horizontal Car Selector Chips
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          GameCatalog.CARS.forEach { car ->
            val selected = car.id == previewCar.id
            val owned = car.id in progress.unlockedCarIds
            val swatch = Color(car.swatchColor)
            Box(
              modifier = Modifier
                .weight(1f)
                .height(54.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (selected) swatch.copy(alpha = 0.24f) else CarbonGlass)
                .border(if (selected) 2.dp else 1.dp, if (selected) swatch else CarbonBorder, RoundedCornerShape(14.dp))
                .clickable { onSelectPreview(car) }
                .testTag("garage_car_${car.id}"),
              contentAlignment = Alignment.Center
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                  modifier = Modifier
                    .width(24.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(swatch)
                )
                Spacer(Modifier.height(4.dp))
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                  if (!owned) {
                    Icon(
                      imageVector = Icons.Rounded.Lock,
                      contentDescription = "Locked",
                      tint = SolarGold,
                      modifier = Modifier.size(11.dp)
                    )
                  } else if (car.id == progress.selectedCarId) {
                    Icon(
                      imageVector = Icons.Rounded.CheckCircle,
                      contentDescription = "Equipped",
                      tint = ShieldEmerald,
                      modifier = Modifier.size(11.dp)
                    )
                  }
                  Text(
                    text = car.name.substringBefore(" "),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) CrispWhite else MistSlate,
                    maxLines = 1
                  )
                }
              }
            }
          }
        }

        Spacer(Modifier.height(12.dp))

        // Action CTA row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          when {
            isEquipped -> {
              MotorsportButton(
                text = stringResource(R.string.btn_play),
                onClick = onRaceNow,
                icon = Icons.Rounded.PlayArrow,
                primaryColor = ApexCrimson,
                secondaryColor = ApexCrimsonDark,
                height = 56.dp,
                modifier = Modifier.fillMaxWidth(),
                testTag = "garage_race_button"
              )
            }
            isUnlocked -> {
              MotorsportButton(
                text = stringResource(R.string.btn_select),
                onClick = { onEquipOrUnlock(previewCar) },
                icon = Icons.Rounded.CheckCircle,
                primaryColor = ShieldEmerald,
                secondaryColor = NitroCyan,
                contentColor = CarbonVoid,
                height = 56.dp,
                modifier = Modifier.fillMaxWidth(),
                testTag = "garage_select_button"
              )
            }
            else -> {
              MotorsportButton(
                text = "${stringResource(R.string.btn_unlock)}  •  ${previewCar.unlockCost}",
                onClick = { onEquipOrUnlock(previewCar) },
                icon = Icons.Rounded.Lock,
                primaryColor = SolarGold,
                secondaryColor = SolarGoldDark,
                contentColor = CarbonVoid,
                height = 56.dp,
                modifier = Modifier.fillMaxWidth(),
                testTag = "garage_unlock_button"
              )
            }
          }
        }
      }
    }
  }
}
