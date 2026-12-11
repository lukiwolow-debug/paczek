package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.DonutPreviewCanvas
import com.example.model.PlayerProgress
import com.example.ui.components.ArcadePrimaryButton
import com.example.ui.components.CoinPill
import com.example.ui.theme.CocoaInk
import com.example.ui.theme.CocoaMuted
import com.example.ui.theme.CoinGold
import com.example.ui.theme.GoldenDough
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.StrawberryPink
import kotlin.math.PI

@Composable
fun MainMenuScreen(
  progress: PlayerProgress,
  onPlayLevels: () -> Unit,
  onPlayEndless: () -> Unit,
  onOpenLeaderboard: () -> Unit,
  onOpenSkins: () -> Unit,
  onOpenUpgrades: () -> Unit,
  onOpenSettings: () -> Unit,
  onToggleSound: () -> Unit,
) {
  val infiniteTransition = rememberInfiniteTransition(label = "donut_bob")
  val bobPhase by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = (2f * PI.toFloat()),
      animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
      label = "bob_phase",
    )

  Box(modifier = Modifier.fillMaxSize()) {
    Image(
      painter = painterResource(id = R.drawable.img_sky_bakery_bg_1796919693540),
      contentDescription = "Tło nieba i chmurek",
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )

    // Soft readability gradient veil
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors =
                listOf(
                  Color.White.copy(alpha = 0.14f),
                  Color.White.copy(alpha = 0.08f),
                  Color(0xFFFFFBF5).copy(alpha = 0.72f),
                )
            )
          )
    )

    Column(
      modifier =
        Modifier.fillMaxSize()
          .statusBarsPadding()
          .navigationBarsPadding()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 14.dp)
          .widthIn(max = 560.dp)
          .align(Alignment.Center),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Top HUD: Coins, Best Record, Sound Toggle, Settings
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        CoinPill(coins = progress.coins)

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(50),
            color = Color.White.copy(alpha = 0.92f),
            shadowElevation = 2.dp,
          ) {
            Row(
              modifier =
                Modifier.border(2.dp, CocoaInk.copy(alpha = 0.75f), RoundedCornerShape(50))
                  .padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = "Rekord",
                tint = GoldenDough,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = "${progress.bestEndlessDistance} m",
                style = MaterialTheme.typography.labelLarge,
                color = CocoaInk,
              )
            }
          }

          IconButton(
            onClick = onToggleSound,
            modifier =
              Modifier.testTag("sound_toggle_button")
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.92f))
                .border(2.dp, CocoaInk, CircleShape),
          ) {
            Icon(
              imageVector =
                if (progress.soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp
                else Icons.AutoMirrored.Rounded.VolumeOff,
              contentDescription = if (progress.soundEnabled) "Wycisz dźwięk" else "Włącz dźwięk",
              tint = CocoaInk,
            )
          }

          IconButton(
            onClick = onOpenSettings,
            modifier =
              Modifier.testTag("settings_button")
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.92f))
                .border(2.dp, CocoaInk, CircleShape),
          ) {
            Icon(
              imageVector = Icons.Rounded.Settings,
              contentDescription = "Ustawienia",
              tint = CocoaInk,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Title Badge
      Surface(
        shape = RoundedCornerShape(28.dp),
        color = Color.White.copy(alpha = 0.90f),
        shadowElevation = 6.dp,
        modifier = Modifier.border(3.dp, CocoaInk, RoundedCornerShape(28.dp)),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 26.dp, vertical = 14.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = "PĄCZEK JUMP",
            style = MaterialTheme.typography.displayLarge,
            color = StrawberryPink,
            textAlign = TextAlign.Center,
          )
          Text(
            text = "Skacz po chmurkach, zbieraj monety i podbij niebo!",
            style = MaterialTheme.typography.bodyMedium,
            color = CocoaMuted,
            textAlign = TextAlign.Center,
          )
        }
      }

      // Live Animated Mascot Preview
      DonutPreviewCanvas(
        skin = progress.equippedSkin,
        bobPhase = bobPhase,
        modifier = Modifier.size(175.dp).padding(vertical = 4.dp),
      )

      Text(
        text = "${progress.displayName} • ${progress.equippedSkin.displayName}",
        style = MaterialTheme.typography.labelLarge,
        color = CocoaInk,
        modifier =
          Modifier.clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.85f))
            .padding(horizontal = 14.dp, vertical = 5.dp),
      )

      Spacer(modifier = Modifier.height(18.dp))

      // Primary Play CTA
      ArcadePrimaryButton(
        text = "POZIOMY PRZYGODY",
        onClick = onPlayLevels,
        icon = Icons.Rounded.PlayArrow,
        containerColor = StrawberryPink,
        shadowColor = Color(0xFFB31B54),
        modifier = Modifier.fillMaxWidth(),
        testTag = "play_levels_button",
      )

      Spacer(modifier = Modifier.height(10.dp))

      ArcadePrimaryButton(
        text = "TRYB NIESKOŃCZONY",
        onClick = onPlayEndless,
        icon = Icons.Rounded.AllInclusive,
        containerColor = SkyBlue,
        shadowColor = Color(0xFF0284C7),
        modifier = Modifier.fillMaxWidth(),
        testTag = "play_endless_button",
      )

      Spacer(modifier = Modifier.height(10.dp))

      ArcadePrimaryButton(
        text = "RANKING GRACZY",
        onClick = onOpenLeaderboard,
        icon = Icons.Rounded.Leaderboard,
        containerColor = CoinGold,
        shadowColor = Color(0xFFB45309),
        contentColor = CocoaInk,
        modifier = Modifier.fillMaxWidth(),
        testTag = "leaderboard_button",
      )

      Spacer(modifier = Modifier.height(16.dp))

      // Shop & Upgrades Row
      val totalUpgrades =
        progress.jumpLevel +
          progress.doubleJumpLevel +
          progress.magnetLevel +
          progress.heartLevel +
          progress.coinMultiplierLevel

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        MenuFeatureCard(
          title = "SKINY",
          subtitle = "${progress.unlockedSkins.size}/8 odblok.",
          icon = Icons.Rounded.Palette,
          accentColor = StrawberryPink,
          onClick = onOpenSkins,
          modifier = Modifier.weight(1f).testTag("skins_button"),
        )
        MenuFeatureCard(
          title = "ULEPSZENIA",
          subtitle = "Poziom mocy: $totalUpgrades",
          icon = Icons.Rounded.Bolt,
          accentColor = MintEmerald,
          onClick = onOpenUpgrades,
          modifier = Modifier.weight(1f).testTag("upgrades_button"),
        )
      }

      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

@Composable
private fun MenuFeatureCard(
  title: String,
  subtitle: String,
  icon: ImageVector,
  accentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier =
      modifier
        .clip(RoundedCornerShape(22.dp))
        .border(2.5.dp, CocoaInk, RoundedCornerShape(22.dp))
        .clickable(onClick = onClick),
    shape = RoundedCornerShape(22.dp),
    color = Color.White.copy(alpha = 0.95f),
    shadowElevation = 4.dp,
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        modifier =
          Modifier.size(46.dp)
            .clip(CircleShape)
            .background(accentColor.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = accentColor,
          modifier = Modifier.size(26.dp),
        )
      }
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = CocoaInk,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = CocoaMuted,
      )
    }
  }
}
