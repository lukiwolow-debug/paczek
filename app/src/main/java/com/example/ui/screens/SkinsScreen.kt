package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.game.DonutPreviewCanvas
import com.example.model.DonutSkin
import com.example.model.PlayerProgress
import com.example.ui.components.ScreenTopBar
import com.example.ui.components.StatusToastBanner
import com.example.ui.theme.CocoaInk
import com.example.ui.theme.CocoaMuted
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CoinGoldBorder
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.StrawberryPink
import kotlin.math.PI
import kotlinx.coroutines.delay

@Composable
fun SkinsScreen(
  progress: PlayerProgress,
  toastMessage: String?,
  onClearToast: () -> Unit,
  onSelectSkin: (DonutSkin) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  LaunchedEffect(toastMessage) {
    if (toastMessage != null) {
      delay(2200)
      onClearToast()
    }
  }

  val infiniteTransition = rememberInfiniteTransition(label = "skin_bob")
  val bobPhase by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 2f * PI.toFloat(),
      animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
      label = "skin_bob_phase",
    )

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(Color(0xFFFFE4EF), Color(0xFFFFFBF5))
          )
        )
  ) {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .statusBarsPadding()
          .navigationBarsPadding()
          .widthIn(max = 620.dp)
          .align(Alignment.TopCenter)
    ) {
      ScreenTopBar(title = "Skiny Pączusia", coins = progress.coins, onBack = onBack)

      // Active Skin Showcase Card
      val equipped = progress.equippedSkin
      Surface(
        modifier =
          Modifier.fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .border(2.5.dp, CocoaInk, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        shadowElevation = 4.dp,
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          DonutPreviewCanvas(
            skin = equipped,
            bobPhase = bobPhase,
            modifier = Modifier.size(94.dp),
          )
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "AKTYWNY SKIN",
              style = MaterialTheme.typography.labelMedium,
              color = StrawberryPink,
            )
            Text(
              text = equipped.displayName,
              style = MaterialTheme.typography.headlineMedium,
              color = CocoaInk,
            )
            Text(
              text = equipped.description,
              style = MaterialTheme.typography.bodyMedium,
              color = CocoaMuted,
            )
          }
        }
      }

      // Skins Grid
      LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 156.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        items(DonutSkin.entries, key = { it.id }) { skin ->
          val owned = progress.unlockedSkins.contains(skin.id)
          val isEquipped = progress.equippedSkinId == skin.id
          val canAfford = progress.coins >= skin.price

          SkinCard(
            skin = skin,
            owned = owned,
            isEquipped = isEquipped,
            canAfford = canAfford,
            onClick = { onSelectSkin(skin) },
          )
        }
      }
    }

    StatusToastBanner(
      message = toastMessage,
      modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 18.dp),
    )
  }
}

@Composable
private fun SkinCard(
  skin: DonutSkin,
  owned: Boolean,
  isEquipped: Boolean,
  canAfford: Boolean,
  onClick: () -> Unit,
) {
  val borderColor =
    when {
      isEquipped -> StrawberryPink
      owned -> MintEmerald
      else -> CocoaInk.copy(alpha = 0.7f)
    }

  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .testTag("skin_card_${skin.id}")
        .clip(RoundedCornerShape(22.dp))
        .border(if (isEquipped) 3.dp else 2.dp, borderColor, RoundedCornerShape(22.dp))
        .clickable(onClick = onClick),
    shape = RoundedCornerShape(22.dp),
    color = if (isEquipped) Color(0xFFFFF0F6) else Color.White,
    shadowElevation = 4.dp,
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      DonutPreviewCanvas(
        skin = skin,
        bobPhase = 0f,
        modifier = Modifier.size(86.dp),
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = skin.displayName,
        style = MaterialTheme.typography.titleMedium,
        color = CocoaInk,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(8.dp))

      when {
        isEquipped -> {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(StrawberryPink)
                .padding(vertical = 7.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.CheckCircle,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
              text = "ZAŁOŻONY",
              style = MaterialTheme.typography.labelMedium,
              color = Color.White,
            )
          }
        }
        owned -> {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MintEmerald.copy(alpha = 0.16f))
                .padding(vertical = 7.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "ZAŁÓŻ",
              style = MaterialTheme.typography.labelMedium,
              color = MintEmerald,
            )
          }
        }
        else -> {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (canAfford) CoinGold else Color(0xFFE5E7EB))
                .padding(vertical = 7.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.MonetizationOn,
              contentDescription = null,
              tint = if (canAfford) CocoaInk else CocoaMuted,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "${skin.price}",
              style = MaterialTheme.typography.labelLarge,
              color = if (canAfford) CocoaInk else CocoaMuted,
            )
          }
        }
      }
    }
  }
}
