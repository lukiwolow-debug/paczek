package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Adjust
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.model.PlayerProgress
import com.example.model.UpgradeType
import com.example.ui.components.ArcadePrimaryButton
import com.example.ui.components.ScreenTopBar
import com.example.ui.components.StatusToastBanner
import com.example.ui.theme.CocoaInk
import com.example.ui.theme.CocoaMuted
import com.example.ui.theme.CoinGold
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.StrawberryPink
import kotlinx.coroutines.delay

@Composable
fun UpgradesScreen(
  progress: PlayerProgress,
  toastMessage: String?,
  onClearToast: () -> Unit,
  onPurchaseUpgrade: (UpgradeType) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  LaunchedEffect(toastMessage) {
    if (toastMessage != null) {
      delay(2200)
      onClearToast()
    }
  }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(Color(0xFFD1FAE5), Color(0xFFFFFBF5))
          )
        )
  ) {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .statusBarsPadding()
          .navigationBarsPadding()
          .widthIn(max = 600.dp)
          .align(Alignment.TopCenter)
    ) {
      ScreenTopBar(title = "Ulepszenia Pączusia", coins = progress.coins, onBack = onBack)

      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        items(UpgradeType.entries, key = { it.id }) { upgrade ->
          val level = progress.upgradeLevel(upgrade)
          val nextCost = upgrade.nextCost(level)
          UpgradeCard(
            type = upgrade,
            level = level,
            nextCost = nextCost,
            canAfford = nextCost != null && progress.coins >= nextCost,
            onPurchase = { onPurchaseUpgrade(upgrade) },
          )
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
      }
    }

    StatusToastBanner(
      message = toastMessage,
      modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 18.dp),
    )
  }
}

@Composable
private fun UpgradeCard(
  type: UpgradeType,
  level: Int,
  nextCost: Int?,
  canAfford: Boolean,
  onPurchase: () -> Unit,
) {
  val (icon, accent) = upgradeVisuals(type)

  Surface(
    modifier = Modifier.fillMaxWidth().border(2.5.dp, CocoaInk, RoundedCornerShape(24.dp)),
    shape = RoundedCornerShape(24.dp),
    color = Color.White,
    shadowElevation = 4.dp,
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier =
            Modifier.size(50.dp)
              .clip(CircleShape)
              .background(accent.copy(alpha = 0.16f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = type.title,
            tint = accent,
            modifier = Modifier.size(28.dp),
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = type.title,
            style = MaterialTheme.typography.titleLarge,
            color = CocoaInk,
          )
          Text(
            text = type.subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = CocoaMuted,
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Level pips (1..5)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        for (i in 1..type.maxLevel) {
          Box(
            modifier =
              Modifier.weight(1f)
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(if (i <= level) accent else Color(0xFFE5E7EB))
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Poz. $level/${type.maxLevel}",
          style = MaterialTheme.typography.labelLarge,
          color = CocoaInk,
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = type.bonusDescription(level),
          style = MaterialTheme.typography.labelLarge,
          color = accent,
          modifier = Modifier.weight(1f).padding(end = 8.dp),
        )

        if (nextCost != null) {
          ArcadePrimaryButton(
            text = "$nextCost",
            icon = Icons.Rounded.MonetizationOn,
            onClick = onPurchase,
            enabled = canAfford,
            containerColor = if (canAfford) CoinGold else Color(0xFFE5E7EB),
            shadowColor = if (canAfford) Color(0xFFB45309) else Color(0xFF9CA3AF),
            contentColor = CocoaInk,
            testTag = "upgrade_buy_${type.id}",
          )
        } else {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MintEmerald.copy(alpha = 0.16f),
          ) {
            Text(
              text = "MAKS!",
              style = MaterialTheme.typography.labelLarge,
              color = MintEmerald,
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
          }
        }
      }
    }
  }
}

private fun upgradeVisuals(type: UpgradeType): Pair<ImageVector, Color> =
  when (type) {
    UpgradeType.JUMP_POWER -> Icons.Rounded.Bolt to StrawberryPink
    UpgradeType.DOUBLE_JUMP -> Icons.Rounded.FlightTakeoff to SkyBlue
    UpgradeType.COIN_MAGNET -> Icons.Rounded.Adjust to Color(0xFF8B5CF6)
    UpgradeType.EXTRA_HEARTS -> Icons.Rounded.Favorite to Color(0xFFEF4444)
    UpgradeType.COIN_MULTIPLIER -> Icons.Rounded.AutoAwesome to Color(0xFFD97706)
  }
