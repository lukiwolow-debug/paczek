package com.example.game

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.example.model.DonutSkin
import com.example.model.GameCatalog
import com.example.model.SkyTheme

@Composable
fun GameWorldCanvas(
  engine: GameEngine,
  skin: DonutSkin,
  frameTick: Long,
  modifier: Modifier = Modifier,
) {
  val levelDef = remember(engine.levelId) { GameCatalog.getLevel(engine.levelId) }

  val blockTextPaint = remember {
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color(0xFF5D3A00).toArgb()
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
  }

  val floatingTextPaint = remember {
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      setShadowLayer(4f, 0f, 2f, Color(0xAA3B1E26).toArgb())
    }
  }

  Canvas(modifier = modifier) {
    @Suppress("UNUSED_EXPRESSION") frameTick

    val isPortrait = size.width < size.height
    val scale = if (isPortrait) size.width / 460f else size.height / 470f
    val visibleWidth = size.width / scale
    val visibleHeight = size.height / scale

    val activeTheme =
      if (engine.levelId == 0) {
        val themes = SkyTheme.entries
        themes[(engine.maxDistanceMeters / 160) % themes.size]
      } else {
        levelDef.skyTheme
      }

    drawRect(
      brush =
        Brush.verticalGradient(
          colors = listOf(activeTheme.topColor, activeTheme.midColor, activeTheme.bottomColor)
        ),
      size = size,
    )

    withTransform({ scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero) }) {
      drawParallaxBackdrop(
        theme = activeTheme,
        cameraX = engine.cameraX,
        visibleWidth = visibleWidth,
        visibleHeight = visibleHeight,
        worldTime = engine.worldTime,
      )

      val worldOffsetY = (visibleHeight * 0.68f - 390f).coerceAtLeast(35f) - engine.cameraYOffset
      translate(left = -engine.cameraX, top = worldOffsetY) {
        val minVisX = engine.cameraX - 160f
        val maxVisX = engine.cameraX + visibleWidth + 160f

        for (cloud in engine.clouds) {
          if (cloud.isGone || cloud.x + cloud.width < minVisX || cloud.x > maxVisX) continue
          drawCloudPlatform(cloud, engine.worldTime)
        }

        val goalCloud = engine.clouds.firstOrNull { it.type == CloudType.GOAL }
        if (goalCloud != null && goalCloud.x + goalCloud.width >= minVisX && goalCloud.x <= maxVisX) {
          drawGoalFlagpole(goalCloud.x + 150f, goalCloud.y, engine.worldTime)
        }

        for (block in engine.blocks) {
          if (block.x + block.size < minVisX || block.x > maxVisX) continue
          drawMysteryBlock(block, blockTextPaint)
        }

        for (coin in engine.coins) {
          if (coin.collected || coin.x + 30f < minVisX || coin.x - 30f > maxVisX) continue
          drawCoin(coin)
        }

        for (pu in engine.powerUps) {
          if (pu.collected || pu.x + 30f < minVisX || pu.x - 30f > maxVisX) continue
          drawPowerUp(pu)
        }

        for (enemy in engine.enemies) {
          if (enemy.x + enemy.width < minVisX || enemy.x > maxVisX) continue
          drawEnemy(enemy, engine.worldTime)
        }

        val p = engine.player
        val blinkAlpha =
          if (p.invulnerableTimer > 0f && ((p.invulnerableTimer * 14f).toInt() % 2 == 0)) 0.45f
          else 1f
        drawDonutCharacter(
          center = Offset(p.x, p.y),
          radius = p.radius,
          skin = skin,
          scaleX = p.scaleX,
          scaleY = p.scaleY,
          tiltAngle = p.tiltAngle,
          facingRight = p.facingRight,
          hasShield = p.shieldActive,
          magnetActive = p.magnetTimer > 0f,
          time = engine.worldTime,
          alpha = blinkAlpha,
        )

        for (particle in engine.particles) {
          val a = (particle.life / particle.maxLife).coerceIn(0f, 1f)
          drawCircle(
            color = particle.color.copy(alpha = a),
            radius = particle.size * (0.5f + a * 0.5f),
            center = Offset(particle.x, particle.y),
          )
        }

        floatingTextPaint.textSize = 16f
        for (ft in engine.floatingTexts) {
          val a = (ft.life / ft.maxLife).coerceIn(0f, 1f)
          floatingTextPaint.color = ft.color.copy(alpha = a).toArgb()
          drawContext.canvas.nativeCanvas.drawText(ft.text, ft.x, ft.y, floatingTextPaint)
        }
      }
    }
  }
}
