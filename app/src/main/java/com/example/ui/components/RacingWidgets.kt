package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ApexCrimson
import com.example.ui.theme.ApexCrimsonDark
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonGlass
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.MistSlate
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.NitroCyanDark
import com.example.ui.theme.SolarGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GlassPill(
  modifier: Modifier = Modifier,
  borderColor: Color = CarbonBorder,
  backgroundColor: Color = CarbonGlass,
  content: @Composable () -> Unit
) {
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .background(backgroundColor)
      .border(1.dp, borderColor, RoundedCornerShape(14.dp))
      .padding(horizontal = 12.dp, vertical = 7.dp),
    contentAlignment = Alignment.Center
  ) {
    content()
  }
}

@Composable
fun CoinBadge(
  amount: Int,
  modifier: Modifier = Modifier
) {
  GlassPill(
    modifier = modifier,
    borderColor = SolarGold.copy(alpha = 0.45f)
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(
        imageVector = Icons.Rounded.MonetizationOn,
        contentDescription = "Coins",
        tint = SolarGold,
        modifier = Modifier.size(18.dp)
      )
      Spacer(Modifier.width(6.dp))
      Text(
        text = "$amount",
        style = MaterialTheme.typography.titleLarge.copy(fontSize = 14.sp),
        color = SolarGold
      )
    }
  }
}

@Composable
fun HudIconButton(
  icon: ImageVector,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  tint: Color = CrispWhite,
  borderColor: Color = CarbonBorder,
  testTag: String
) {
  // Keep IconButton unsized to preserve full >=48dp minimum touch target
  IconButton(
    onClick = onClick,
    modifier = modifier.testTag(testTag)
  ) {
    Box(
      modifier = Modifier
        .size(40.dp)
        .clip(CircleShape)
        .background(CarbonGlass)
        .border(1.dp, borderColor, CircleShape),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = tint,
        modifier = Modifier.size(21.dp)
      )
    }
  }
}

@Composable
fun MotorsportButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  primaryColor: Color = ApexCrimson,
  secondaryColor: Color = ApexCrimsonDark,
  contentColor: Color = CrispWhite,
  height: Dp = 56.dp,
  testTag: String = "motorsport_button"
) {
  Surface(
    modifier = modifier
      .height(height)
      .clip(RoundedCornerShape(16.dp))
      .background(
        Brush.horizontalGradient(listOf(primaryColor, secondaryColor))
      )
      .border(1.dp, CrispWhite.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .testTag(testTag),
    color = Color.Transparent
  ) {
    Row(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 20.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center
    ) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = contentColor,
          modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(8.dp))
      }
      Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.Black),
        color = contentColor
      )
    }
  }
}

@Composable
fun StatBar(
  label: String,
  value: Float,
  accentColor: Color,
  modifier: Modifier = Modifier
) {
  val animated by animateFloatAsState(
    targetValue = value.coerceIn(0f, 1f),
    animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f),
    label = "stat_bar"
  )
  Column(modifier = modifier) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MistSlate
      )
      Text(
        text = "${(animated * 100).toInt()}",
        style = MaterialTheme.typography.labelMedium,
        color = CrispWhite
      )
    }
    Spacer(Modifier.height(5.dp))
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(7.dp)
        .clip(RoundedCornerShape(4.dp))
        .background(CrispWhite.copy(alpha = 0.14f))
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth(animated)
          .height(7.dp)
          .clip(RoundedCornerShape(4.dp))
          .background(Brush.horizontalGradient(listOf(accentColor.copy(alpha = 0.75f), accentColor)))
      )
    }
  }
}

@Composable
fun SpeedometerGauge(
  speedKmh: Int,
  isNitroActive: Boolean,
  modifier: Modifier = Modifier
) {
  val targetSweep = (speedKmh / 380f).coerceIn(0f, 1f)
  val animatedSweep by animateFloatAsState(
    targetValue = targetSweep,
    animationSpec = spring(dampingRatio = 0.7f, stiffness = 220f),
    label = "speed_sweep"
  )
  val activeColor = if (isNitroActive) NitroCyan else if (speedKmh > 240) ApexCrimson else SolarGold

  Box(
    modifier = modifier.size(106.dp),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val strokeWidth = 8.dp.toPx()
      val pad = strokeWidth / 2f + 4.dp.toPx()
      val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
      val topLeft = Offset(pad, pad)

      // Translucent backing dial
      drawCircle(
        color = Color(0xAA0A1020),
        radius = size.minDimension * 0.48f
      )
      // Base track arc (135° to 405° = 270° sweep)
      drawArc(
        color = Color.White.copy(alpha = 0.16f),
        startAngle = 135f,
        sweepAngle = 270f,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
      )
      // Active glowing speed arc
      drawArc(
        color = activeColor,
        startAngle = 135f,
        sweepAngle = 270f * animatedSweep,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
      )
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = "$speedKmh",
        style = MaterialTheme.typography.displaySmall.copy(fontSize = 23.sp),
        color = if (isNitroActive) NitroCyan else CrispWhite
      )
      Text(
        text = "KM/H",
        style = MaterialTheme.typography.labelSmall,
        color = MistSlate
      )
    }
  }
}

@Composable
fun NitroMeter(
  fraction: Float,
  isActive: Boolean,
  modifier: Modifier = Modifier
) {
  val animated by animateFloatAsState(
    targetValue = fraction.coerceIn(0f, 1f),
    animationSpec = spring(dampingRatio = 0.8f, stiffness = 300f),
    label = "nitro_bar"
  )
  Column(modifier = modifier) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = "NITRO",
        style = MaterialTheme.typography.labelSmall,
        color = if (isActive) NitroCyan else MistSlate
      )
      Text(
        text = "${(animated * 100).toInt()}%",
        style = MaterialTheme.typography.labelSmall,
        color = NitroCyan
      )
    }
    Spacer(Modifier.height(4.dp))
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(9.dp)
        .clip(RoundedCornerShape(5.dp))
        .background(Color(0xAA0A1020))
        .border(1.dp, NitroCyan.copy(alpha = if (isActive) 0.9f else 0.35f), RoundedCornerShape(5.dp))
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth(animated)
          .height(9.dp)
          .clip(RoundedCornerShape(5.dp))
          .background(
            Brush.horizontalGradient(
              if (isActive) listOf(CrispWhite, NitroCyan, ApexCrimson)
              else listOf(NitroCyanDark, NitroCyan)
            )
          )
      )
    }
  }
}

@Composable
fun SpeedLinesOverlay(
  speedKmh: Int,
  isNitroActive: Boolean,
  modifier: Modifier = Modifier
) {
  val intensity = when {
    isNitroActive -> 0.65f
    speedKmh > 230 -> ((speedKmh - 230) / 140f).coerceIn(0f, 0.35f)
    else -> 0f
  }
  if (intensity <= 0.02f) return

  Canvas(modifier = modifier.fillMaxSize()) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.45f
    val outer = size.maxDimension * 0.72f
    val inner = size.minDimension * (if (isNitroActive) 0.44f else 0.54f)
    val streakColor = if (isNitroActive) NitroCyan else Color.White

    val count = 18
    for (i in 0 until count) {
      val angle = (2.0 * PI * i / count) + (i % 3) * 0.04
      val c = cos(angle).toFloat()
      val s = sin(angle).toFloat()
      val startLen = inner + (i % 4) * 24f
      drawLine(
        color = streakColor.copy(alpha = intensity * (0.25f + (i % 3) * 0.15f)),
        start = Offset(cx + c * startLen, cy + s * startLen),
        end = Offset(cx + c * outer, cy + s * outer),
        strokeWidth = if (isNitroActive) 3.5f else 2f,
        cap = StrokeCap.Round
      )
    }
  }
}
