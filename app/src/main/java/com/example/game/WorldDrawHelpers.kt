package com.example.game

import android.graphics.Paint
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import com.example.model.SkyTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

fun DrawScope.drawParallaxBackdrop(
  theme: SkyTheme,
  cameraX: Float,
  visibleWidth: Float,
  visibleHeight: Float,
  worldTime: Float,
) {
  val sunCenter = Offset(visibleWidth * 0.82f, 88f)
  drawCircle(color = Color(0x44FFF59D), radius = 56f + sin(worldTime * 2f) * 3f, center = sunCenter)
  drawCircle(color = Color(0xFFFFE066), radius = 34f, center = sunCenter)

  val rainbowCenterX = (visibleWidth * 0.55f - (cameraX * 0.04f) % (visibleWidth + 300f))
  val rainbowColors =
    listOf(Color(0x44FF6B6B), Color(0x44FFD93D), Color(0x446BCB77), Color(0x444D96FF))
  rainbowColors.forEachIndexed { idx, col ->
    val r = 135f - idx * 9f
    drawArc(
      color = col,
      startAngle = 180f,
      sweepAngle = 180f,
      useCenter = false,
      topLeft = Offset(rainbowCenterX - r, visibleHeight * 0.34f - r),
      size = Size(r * 2f, r * 2f),
      style = Stroke(width = 8f),
    )
  }

  val cloudSpacing = 220f
  val scrollFar = (cameraX * 0.14f) % cloudSpacing
  for (i in -1..(visibleWidth / cloudSpacing).toInt() + 2) {
    val cx = i * cloudSpacing - scrollFar
    val cy = 115f + (abs(i) % 3) * 42f
    drawCircle(color = Color.White.copy(alpha = 0.42f), radius = 24f, center = Offset(cx, cy))
    drawCircle(color = Color.White.copy(alpha = 0.42f), radius = 30f, center = Offset(cx + 24f, cy - 8f))
    drawCircle(color = Color.White.copy(alpha = 0.42f), radius = 22f, center = Offset(cx + 50f, cy))
  }

  val hillSpacing = 260f
  val scrollHill = (cameraX * 0.25f) % hillSpacing
  val hillBaseY = visibleHeight + 30f
  for (i in -1..(visibleWidth / hillSpacing).toInt() + 2) {
    val hx = i * hillSpacing - scrollHill
    drawCircle(
      color = theme.hillBackColor.copy(alpha = 0.55f),
      radius = 145f,
      center = Offset(hx + 70f, hillBaseY),
    )
    drawCircle(
      color = theme.hillFrontColor.copy(alpha = 0.6f),
      radius = 115f,
      center = Offset(hx + 185f, hillBaseY + 12f),
    )
  }
}

fun DrawScope.drawCloudPlatform(cloud: CloudPlatform, worldTime: Float) {
  val shakeX = if (cloud.isCrumbling) sin(worldTime * 55f) * 3.5f else 0f
  val bounceDrop = sin(cloud.bounceAnim * PI.toFloat()) * 10f
  val x = cloud.x + shakeX
  val y = cloud.y + bounceDrop
  val w = cloud.width
  val h = cloud.height

  val bodyColor: Color
  val shadowColor: Color
  val outlineColor = Color(0xFF3B1E26)

  when (cloud.type) {
    CloudType.BOUNCY -> {
      bodyColor = Color(0xFFFF8EC7)
      shadowColor = Color(0xFFEC4899)
    }
    CloudType.MOVING_H,
    CloudType.MOVING_V -> {
      bodyColor = Color(0xFFA7F3D0)
      shadowColor = Color(0xFF34D399)
    }
    CloudType.CRUMBLING -> {
      bodyColor = Color(0xFFFEF08A)
      shadowColor = Color(0xFFEAB308)
    }
    CloudType.GOAL -> {
      bodyColor = Color(0xFFFFFFFF)
      shadowColor = Color(0xFFFDE047)
    }
    CloudType.NORMAL -> {
      bodyColor = Color(0xFFFFFFFF)
      shadowColor = Color(0xFFBAE6FD)
    }
  }

  drawRoundRect(
    color = shadowColor.copy(alpha = 0.85f),
    topLeft = Offset(x + 4f, y + 6f),
    size = Size(w - 8f, h),
    cornerRadius = CornerRadius(18f, 18f),
  )

  val puffCount = (w / 32f).toInt().coerceAtLeast(3)
  val step = w / puffCount
  for (i in 0..puffCount) {
    val px = (x + i * step).coerceIn(x + 14f, x + w - 14f)
    val r = if (i == 0 || i == puffCount) 15f else 19f
    drawCircle(color = outlineColor, radius = r + 2f, center = Offset(px, y + 10f))
  }
  drawRoundRect(
    color = outlineColor,
    topLeft = Offset(x - 2f, y - 2f),
    size = Size(w + 4f, h + 4f),
    cornerRadius = CornerRadius(18f, 18f),
  )

  drawRoundRect(
    color = bodyColor,
    topLeft = Offset(x, y),
    size = Size(w, h),
    cornerRadius = CornerRadius(16f, 16f),
  )
  for (i in 0..puffCount) {
    val px = (x + i * step).coerceIn(x + 14f, x + w - 14f)
    val r = if (i == 0 || i == puffCount) 14f else 18f
    drawCircle(color = bodyColor, radius = r, center = Offset(px, y + 10f))
  }

  when (cloud.type) {
    CloudType.BOUNCY -> {
      val cx = x + w * 0.5f
      val arrowY = y + 10f
      val chevron = Path().apply {
        moveTo(cx - 12f, arrowY + 4f)
        lineTo(cx, arrowY - 6f)
        lineTo(cx + 12f, arrowY + 4f)
      }
      drawPath(chevron, color = Color.White, style = Stroke(width = 4f, cap = StrokeCap.Round))
    }
    CloudType.CRUMBLING -> {
      val cx = x + w * 0.5f
      drawLine(Color(0xFFB45309), Offset(cx - 12f, y + 4f), Offset(cx - 3f, y + 18f), strokeWidth = 2.5f)
      drawLine(Color(0xFFB45309), Offset(cx + 10f, y + 6f), Offset(cx + 2f, y + 20f), strokeWidth = 2.5f)
    }
    CloudType.GOAL -> {
      drawRoundRect(
        brush =
          Brush.horizontalGradient(
            listOf(Color(0xFFFF4D8D), Color(0xFFFFD12E), Color(0xFF34D399), Color(0xFF38BDF8))
          ),
        topLeft = Offset(x + 8f, y + h - 10f),
        size = Size(w - 16f, 6f),
        cornerRadius = CornerRadius(4f, 4f),
      )
    }
    else -> Unit
  }

  if (cloud.hasSpike) {
    val sx = x + cloud.spikeOffsetX
    for (s in -1..1) {
      val tipX = sx + s * 10f
      val spikePath = Path().apply {
        moveTo(tipX - 6f, y)
        lineTo(tipX, y - 18f)
        lineTo(tipX + 6f, y)
        close()
      }
      drawPath(spikePath, color = Color(0xFF7F1D1D))
      drawPath(spikePath, color = Color(0xFFEF4444), style = Stroke(width = 2f))
    }
  }
}

fun DrawScope.drawMysteryBlock(block: MysteryBlock, paint: Paint) {
  val y = block.y + block.bounceOffset
  val s = block.size
  val fillColor = if (block.isHit) Color(0xFFD6B588) else Color(0xFFFFC82C)
  val borderColor = Color(0xFF5D3A00)

  drawRoundRect(
    color = borderColor,
    topLeft = Offset(block.x - 2f, y - 2f),
    size = Size(s + 4f, s + 4f),
    cornerRadius = CornerRadius(10f, 10f),
  )
  drawRoundRect(
    color = fillColor,
    topLeft = Offset(block.x, y),
    size = Size(s, s),
    cornerRadius = CornerRadius(8f, 8f),
  )
  if (!block.isHit) {
    drawRoundRect(
      color = Color(0xFFFFF59D),
      topLeft = Offset(block.x + 4f, y + 4f),
      size = Size(s - 8f, 6f),
      cornerRadius = CornerRadius(4f, 4f),
    )
    paint.textSize = 24f
    drawContext.canvas.nativeCanvas.drawText("?", block.x + s * 0.5f, y + s * 0.72f, paint)
  }
}

fun DrawScope.drawCoin(coin: CoinEntity) {
  val spinScale = abs(cos(coin.spinPhase)).coerceAtLeast(0.22f)
  val rx = coin.radius * spinScale
  val ry = coin.radius

  drawOval(
    color = Color(0xFFB45309),
    topLeft = Offset(coin.x - rx - 1.5f, coin.y - ry - 1.5f),
    size = Size((rx + 1.5f) * 2f, (ry + 1.5f) * 2f),
  )
  drawOval(
    color = Color(0xFFFFD700),
    topLeft = Offset(coin.x - rx, coin.y - ry),
    size = Size(rx * 2f, ry * 2f),
  )
  if (spinScale > 0.45f) {
    drawOval(
      color = Color(0xFFFFF59D),
      topLeft = Offset(coin.x - rx * 0.45f, coin.y - ry * 0.55f),
      size = Size(rx * 0.9f, ry * 1.1f),
    )
  }
}

fun DrawScope.drawPowerUp(pu: PowerUpEntity) {
  val bobY = pu.y + sin(pu.bobPhase) * 3f
  val bgColor =
    when (pu.type) {
      PowerUpType.SHIELD -> Color(0xFF38BDF8)
      PowerUpType.MAGNET -> Color(0xFFFF4D8D)
      PowerUpType.HEART -> Color(0xFFEF4444)
    }
  drawCircle(color = Color(0xFF3B1E26), radius = 16f, center = Offset(pu.x, bobY))
  drawCircle(color = bgColor, radius = 14f, center = Offset(pu.x, bobY))
  drawCircle(color = Color.White, radius = 6f, center = Offset(pu.x, bobY))
}

fun DrawScope.drawEnemy(enemy: EnemyEntity, worldTime: Float) {
  val squashScaleY = if (enemy.squashed) 0.35f else 1f
  val cy = enemy.y + enemy.height * (if (enemy.squashed) 0.8f else 0.5f)
  val cx = enemy.x + enemy.width * 0.5f

  when (enemy.type) {
    EnemyType.GRUMPY_CROISSANT -> {
      val h = enemy.height * squashScaleY
      val w = enemy.width * (if (enemy.squashed) 1.25f else 1f)
      drawOval(
        color = Color(0xFF3B1E26),
        topLeft = Offset(cx - w * 0.5f - 2f, cy - h * 0.5f - 2f),
        size = Size(w + 4f, h + 4f),
      )
      drawOval(
        color = Color(0xFFD97706),
        topLeft = Offset(cx - w * 0.5f, cy - h * 0.5f),
        size = Size(w, h),
      )
      if (!enemy.squashed) {
        drawCircle(Color.White, radius = 4f, center = Offset(cx - 6f, cy - 2f))
        drawCircle(Color.White, radius = 4f, center = Offset(cx + 6f, cy - 2f))
        drawCircle(Color(0xFF3B1E26), radius = 2.2f, center = Offset(cx - 6f, cy - 2f))
        drawCircle(Color(0xFF3B1E26), radius = 2.2f, center = Offset(cx + 6f, cy - 2f))
        drawLine(Color(0xFF3B1E26), Offset(cx - 10f, cy - 7f), Offset(cx - 2f, cy - 4f), strokeWidth = 2.5f)
        drawLine(Color(0xFF3B1E26), Offset(cx + 10f, cy - 7f), Offset(cx + 2f, cy - 4f), strokeWidth = 2.5f)
      }
    }
    EnemyType.STORM_CLOUD -> {
      val pulse = 1f + sin(worldTime * 8f) * 0.05f
      drawCircle(Color(0xFF312E81), radius = 15f * pulse, center = Offset(cx - 9f, cy))
      drawCircle(Color(0xFF4338CA), radius = 18f * pulse, center = Offset(cx, cy - 4f))
      drawCircle(Color(0xFF312E81), radius = 14f * pulse, center = Offset(cx + 10f, cy))
      val bolt = Path().apply {
        moveTo(cx + 2f, cy + 6f)
        lineTo(cx - 5f, cy + 16f)
        lineTo(cx + 1f, cy + 16f)
        lineTo(cx - 4f, cy + 25f)
      }
      drawPath(bolt, color = Color(0xFFFDE047), style = Stroke(width = 3f, cap = StrokeCap.Round))
    }
    EnemyType.FLYING_PRETZEL -> {
      val wingY = sin(worldTime * 16f) * 6f
      drawOval(
        color = Color.White.copy(alpha = 0.9f),
        topLeft = Offset(cx - 22f, cy - 10f + wingY),
        size = Size(14f, 9f),
      )
      drawOval(
        color = Color.White.copy(alpha = 0.9f),
        topLeft = Offset(cx + 8f, cy - 10f + wingY),
        size = Size(14f, 9f),
      )
      drawCircle(Color(0xFF3B1E26), radius = 14f, center = Offset(cx, cy))
      drawCircle(Color(0xFF92400E), radius = 12f, center = Offset(cx, cy))
      drawCircle(Color(0xFFFEF3C7), radius = 4f, center = Offset(cx - 4f, cy + 2f))
      drawCircle(Color(0xFFFEF3C7), radius = 4f, center = Offset(cx + 4f, cy + 2f))
    }
  }
}

fun DrawScope.drawGoalFlagpole(x: Float, groundY: Float, worldTime: Float) {
  drawLine(
    color = Color(0xFF3B1E26),
    start = Offset(x, groundY),
    end = Offset(x, groundY - 135f),
    strokeWidth = 9f,
    cap = StrokeCap.Round,
  )
  drawLine(
    color = Color(0xFFFDE047),
    start = Offset(x, groundY),
    end = Offset(x, groundY - 135f),
    strokeWidth = 5f,
    cap = StrokeCap.Round,
  )
  drawCircle(color = Color(0xFFFFD700), radius = 10f, center = Offset(x, groundY - 138f))

  val wave = sin(worldTime * 5f) * 5f
  val flagPath = Path().apply {
    moveTo(x + 2f, groundY - 128f)
    lineTo(x + 56f, groundY - 114f + wave)
    lineTo(x + 2f, groundY - 94f)
    close()
  }
  drawPath(flagPath, color = Color(0xFFFF4D8D))
  drawPath(flagPath, color = Color(0xFF3B1E26), style = Stroke(width = 2.5f))
}
