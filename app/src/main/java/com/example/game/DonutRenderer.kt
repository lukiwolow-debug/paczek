package com.example.game

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import com.example.model.DonutSkin
import com.example.model.SkinSprinkleStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun DonutPreviewCanvas(
  skin: DonutSkin,
  modifier: Modifier = Modifier,
  bobPhase: Float = 0f,
  hasShield: Boolean = false,
) {
  Canvas(modifier = modifier) {
    val radius = size.minDimension * 0.34f
    val bobOffset = sin(bobPhase) * (size.minDimension * 0.03f)
    drawDonutCharacter(
      center = Offset(size.width * 0.5f, size.height * 0.54f + bobOffset),
      radius = radius,
      skin = skin,
      scaleX = 1f,
      scaleY = 1f,
      tiltAngle = sin(bobPhase * 0.7f) * 5f,
      facingRight = true,
      hasShield = hasShield,
      time = bobPhase,
    )
  }
}

fun DrawScope.drawDonutCharacter(
  center: Offset,
  radius: Float,
  skin: DonutSkin,
  scaleX: Float = 1f,
  scaleY: Float = 1f,
  tiltAngle: Float = 0f,
  facingRight: Boolean = true,
  hasShield: Boolean = false,
  magnetActive: Boolean = false,
  time: Float = 0f,
  alpha: Float = 1f,
) {
  val outlineColor = Color(0xFF3B1E26).copy(alpha = alpha)

  if (magnetActive) {
    val pulse = (time * 2.5f) % 1f
    drawCircle(
      color = Color(0xFFFF4D8D).copy(alpha = (1f - pulse) * 0.45f),
      radius = radius * (1.35f + pulse * 0.9f),
      center = center,
      style = Stroke(width = 3f),
    )
  }

  if (skin.hasHalo) {
    drawCircle(
      color = Color(0xFFFFF59D).copy(alpha = (0.35f + 0.15f * sin(time * 4f)) * alpha),
      radius = radius * 1.32f,
      center = center,
    )
  }

  rotate(degrees = tiltAngle, pivot = center) {
    scale(scaleX = scaleX, scaleY = scaleY, pivot = center) {
      drawCircle(
        color = outlineColor,
        radius = radius + 2.5f,
        center = center,
      )
      drawCircle(
        color = skin.doughColor.copy(alpha = alpha),
        radius = radius,
        center = center,
      )
      drawArc(
        color = skin.doughShadow.copy(alpha = 0.75f * alpha),
        startAngle = 15f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(center.x - radius * 0.85f, center.y - radius * 0.85f),
        size = Size(radius * 1.7f, radius * 1.7f),
        style = Stroke(width = radius * 0.25f, cap = StrokeCap.Round),
      )

      val icingPath = Path()
      val lobes = 10
      for (i in 0..lobes * 6) {
        val t = (i.toFloat() / (lobes * 6)) * 2f * PI.toFloat()
        val wave = sin(t * lobes) * (radius * 0.08f)
        val r = radius * 0.84f + wave + (if (sin(t) > 0f) radius * 0.06f else 0f)
        val px = center.x + cos(t) * r
        val py = center.y + sin(t) * r * 0.95f - radius * 0.03f
        if (i == 0) icingPath.moveTo(px, py) else icingPath.lineTo(px, py)
      }
      icingPath.close()
      drawPath(path = icingPath, color = skin.icingColor.copy(alpha = alpha))

      drawArc(
        color = skin.icingHighlight.copy(alpha = 0.7f * alpha),
        startAngle = 205f,
        sweepAngle = 80f,
        useCenter = false,
        topLeft = Offset(center.x - radius * 0.65f, center.y - radius * 0.70f),
        size = Size(radius * 1.3f, radius * 1.15f),
        style = Stroke(width = radius * 0.14f, cap = StrokeCap.Round),
      )

      drawSkinToppings(center, radius, skin, alpha)

      drawCircle(
        color = skin.doughShadow.copy(alpha = alpha),
        radius = radius * 0.28f,
        center = Offset(center.x, center.y + radius * 0.08f),
      )
      drawCircle(
        color = Color(0xFFB3E5FC).copy(alpha = 0.85f * alpha),
        radius = radius * 0.18f,
        center = Offset(center.x, center.y + radius * 0.08f),
      )

      val eyeLookOffset = if (facingRight) radius * 0.06f else -radius * 0.06f
      val eyeY = center.y - radius * 0.26f
      val eyeDx = radius * 0.26f
      val eyeRadius = radius * 0.14f

      for (side in listOf(-1f, 1f)) {
        val ex = center.x + side * eyeDx + eyeLookOffset * 0.5f
        drawCircle(color = Color.White.copy(alpha = alpha), radius = eyeRadius, center = Offset(ex, eyeY))
        drawCircle(
          color = outlineColor,
          radius = eyeRadius * 0.62f,
          center = Offset(ex + eyeLookOffset * 0.45f, eyeY),
        )
        drawCircle(
          color = Color.White.copy(alpha = alpha),
          radius = eyeRadius * 0.24f,
          center = Offset(ex - eyeRadius * 0.22f, eyeY - eyeRadius * 0.24f),
        )
      }

      drawCircle(
        color = Color(0xFFFF8A80).copy(alpha = 0.65f * alpha),
        radius = radius * 0.10f,
        center = Offset(center.x - radius * 0.44f, eyeY + radius * 0.15f),
      )
      drawCircle(
        color = Color(0xFFFF8A80).copy(alpha = 0.65f * alpha),
        radius = radius * 0.10f,
        center = Offset(center.x + radius * 0.44f, eyeY + radius * 0.15f),
      )

      drawArc(
        color = outlineColor,
        startAngle = 15f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(center.x - radius * 0.12f, eyeY + radius * 0.02f),
        size = Size(radius * 0.24f, radius * 0.14f),
        style = Stroke(width = radius * 0.06f, cap = StrokeCap.Round),
      )

      if (skin.hasCrown) {
        val crownPath = Path().apply {
          val cy = center.y - radius * 0.92f
          moveTo(center.x - radius * 0.32f, cy + radius * 0.14f)
          lineTo(center.x - radius * 0.36f, cy - radius * 0.18f)
          lineTo(center.x - radius * 0.12f, cy)
          lineTo(center.x, cy - radius * 0.28f)
          lineTo(center.x + radius * 0.12f, cy)
          lineTo(center.x + radius * 0.36f, cy - radius * 0.18f)
          lineTo(center.x + radius * 0.32f, cy + radius * 0.14f)
          close()
        }
        drawPath(crownPath, color = Color(0xFFFFD700).copy(alpha = alpha))
        drawPath(crownPath, color = outlineColor, style = Stroke(width = 2f))
      }
    }
  }

  if (hasShield) {
    drawCircle(
      color = Color(0xFF38BDF8).copy(alpha = 0.24f),
      radius = radius * 1.42f,
      center = center,
    )
    drawCircle(
      color = Color(0xFF7DD3FC).copy(alpha = 0.85f),
      radius = radius * 1.42f,
      center = center,
      style = Stroke(width = 3f),
    )
  }
}

private fun DrawScope.drawSkinToppings(
  center: Offset,
  radius: Float,
  skin: DonutSkin,
  alpha: Float,
) {
  val positions =
    listOf(
      Offset(-0.52f, -0.35f) to 25f,
      Offset(0.50f, -0.32f) to -35f,
      Offset(-0.58f, 0.15f) to 70f,
      Offset(0.56f, 0.18f) to -60f,
      Offset(-0.34f, 0.48f) to 15f,
      Offset(0.32f, 0.46f) to -20f,
      Offset(0.02f, -0.60f) to 5f,
    )
  val rainbow =
    listOf(
      Color(0xFFFFEB3B),
      Color(0xFF29B6F6),
      Color(0xFF66BB6A),
      Color(0xFFFF7043),
      Color(0xFFAB47BC),
    )

  when (skin.sprinkleStyle) {
    SkinSprinkleStyle.RAINBOW_SPRINKLES -> {
      positions.forEachIndexed { idx, (rel, angle) ->
        val p = Offset(center.x + rel.x * radius, center.y + rel.y * radius)
        rotate(angle, pivot = p) {
          drawRoundRect(
            color = rainbow[idx % rainbow.size].copy(alpha = alpha),
            topLeft = Offset(p.x - radius * 0.11f, p.y - radius * 0.035f),
            size = Size(radius * 0.22f, radius * 0.07f),
            cornerRadius = CornerRadius(4f, 4f),
          )
        }
      }
    }
    SkinSprinkleStyle.WHITE_DRIZZLE -> {
      for (i in -2..2) {
        val sx = center.x + i * radius * 0.26f
        drawLine(
          color = skin.accentColor.copy(alpha = 0.9f * alpha),
          start = Offset(sx - radius * 0.12f, center.y - radius * 0.52f),
          end = Offset(sx + radius * 0.14f, center.y + radius * 0.52f),
          strokeWidth = radius * 0.06f,
          cap = StrokeCap.Round,
        )
      }
    }
    SkinSprinkleStyle.PEARL_DOTS,
    SkinSprinkleStyle.SALT_CRUNCH -> {
      positions.forEach { (rel, _) ->
        val p = Offset(center.x + rel.x * radius, center.y + rel.y * radius)
        drawCircle(
          color = skin.accentColor.copy(alpha = 0.92f * alpha),
          radius = radius * 0.055f,
          center = p,
        )
      }
    }
    SkinSprinkleStyle.STAR_CONFETTI,
    SkinSprinkleStyle.GALAXY_STARS,
    SkinSprinkleStyle.GOLDEN_SPARKLE -> {
      positions.forEachIndexed { idx, (rel, _) ->
        val p = Offset(center.x + rel.x * radius, center.y + rel.y * radius)
        val c = if (idx % 2 == 0) skin.accentColor else Color(0xFFFFD12E)
        val s = radius * 0.08f
        drawLine(c.copy(alpha = alpha), Offset(p.x - s, p.y), Offset(p.x + s, p.y), strokeWidth = 2.5f)
        drawLine(c.copy(alpha = alpha), Offset(p.x, p.y - s), Offset(p.x, p.y + s), strokeWidth = 2.5f)
      }
    }
    SkinSprinkleStyle.PISTACHIO_CROWN -> {
      positions.forEachIndexed { idx, (rel, angle) ->
        val p = Offset(center.x + rel.x * radius, center.y + rel.y * radius)
        rotate(angle, pivot = p) {
          drawRoundRect(
            color = (if (idx % 2 == 0) Color(0xFF4E2A1E) else Color(0xFFFFF8E1)).copy(alpha = alpha),
            topLeft = Offset(p.x - radius * 0.09f, p.y - radius * 0.04f),
            size = Size(radius * 0.18f, radius * 0.08f),
            cornerRadius = CornerRadius(3f, 3f),
          )
        }
      }
    }
  }
}
