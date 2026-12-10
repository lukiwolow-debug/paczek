package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.GameCatalog
import com.example.model.LevelDefinition
import com.example.model.LevelRecord
import com.example.model.PlayerProgress
import com.example.ui.components.ScreenTopBar
import com.example.ui.theme.CocoaInk
import com.example.ui.theme.CocoaMuted
import com.example.ui.theme.CoinGold
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SkyTop
import com.example.ui.theme.StrawberryPink

@Composable
fun LevelSelectScreen(
  progress: PlayerProgress,
  levelRecords: Map<Int, LevelRecord>,
  onSelectLevel: (Int) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(Color(0xFFBDEFFF), Color(0xFFFFFBF5))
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
      ScreenTopBar(
        title = "Wybierz Poziom",
        coins = progress.coins,
        onBack = onBack,
      )

      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Endless Arcade Banner Card
        item {
          Surface(
            modifier =
              Modifier.fillMaxWidth()
                .testTag("level_card_endless")
                .clip(RoundedCornerShape(24.dp))
                .border(2.5.dp, CocoaInk, RoundedCornerShape(24.dp))
                .clickable { onSelectLevel(0) },
            shape = RoundedCornerShape(24.dp),
            color = SkyBlue,
            shadowElevation = 5.dp,
          ) {
            Row(
              modifier = Modifier.padding(18.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier =
                  Modifier.size(54.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.AllInclusive,
                  contentDescription = "Tryb nieskończony",
                  tint = Color.White,
                  modifier = Modifier.size(30.dp),
                )
              }
              Spacer(modifier = Modifier.width(14.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Tryb Nieskończony",
                  style = MaterialTheme.typography.titleLarge,
                  color = Color.White,
                )
                Text(
                  text = "Rekord: ${progress.bestEndlessDistance} m • ${progress.bestEndlessScore} pkt",
                  style = MaterialTheme.typography.bodyMedium,
                  color = Color.White.copy(alpha = 0.92f),
                )
              }
              Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "Graj",
                tint = Color.White,
                modifier = Modifier.size(30.dp),
              )
            }
          }
        }

        items(GameCatalog.levels, key = { it.id }) { level ->
          val unlocked = level.id <= progress.highestUnlockedLevel
          val record = levelRecords[level.id]
          LevelCard(
            level = level,
            unlocked = unlocked,
            stars = record?.stars ?: 0,
            bestScore = record?.bestScore ?: 0,
            onClick = { if (unlocked) onSelectLevel(level.id) },
          )
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
      }
    }
  }
}

@Composable
private fun LevelCard(
  level: LevelDefinition,
  unlocked: Boolean,
  stars: Int,
  bestScore: Int,
  onClick: () -> Unit,
) {
  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .testTag("level_card_${level.id}")
        .clip(RoundedCornerShape(22.dp))
        .border(
          2.5.dp,
          if (unlocked) CocoaInk else CocoaInk.copy(alpha = 0.28f),
          RoundedCornerShape(22.dp),
        )
        .clickable(enabled = unlocked, onClick = onClick),
    shape = RoundedCornerShape(22.dp),
    color = if (unlocked) Color.White else Color(0xFFF3F4F6),
    shadowElevation = if (unlocked) 4.dp else 0.dp,
  ) {
    Row(
      modifier = Modifier.padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // Level Badge Number
      Box(
        modifier =
          Modifier.size(54.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
              if (unlocked) level.skyTheme.topColor else Color(0xFFD1D5DB)
            )
            .border(2.dp, CocoaInk.copy(alpha = if (unlocked) 0.9f else 0.3f), RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center,
      ) {
        if (unlocked) {
          Text(
            text = "${level.id}",
            style = MaterialTheme.typography.headlineLarge,
            color = Color.White,
          )
        } else {
          Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = "Zablokowany",
            tint = Color.White,
          )
        }
      }

      Spacer(modifier = Modifier.width(14.dp))

      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = level.name,
            style = MaterialTheme.typography.titleLarge,
            color = if (unlocked) CocoaInk else CocoaMuted,
          )
        }
        Text(
          text = level.subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = CocoaMuted,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "${level.targetDistanceMeters} m • ${level.difficultyLabel}",
            style = MaterialTheme.typography.labelMedium,
            color = if (unlocked) StrawberryPink else CocoaMuted,
            modifier =
              Modifier.clip(RoundedCornerShape(8.dp))
                .background(if (unlocked) Color(0xFFFFE4EF) else Color(0xFFE5E7EB))
                .padding(horizontal = 8.dp, vertical = 3.dp),
          )
          if (bestScore > 0) {
            Text(
              text = "$bestScore pkt",
              style = MaterialTheme.typography.labelMedium,
              color = SkyTop,
            )
          }
        }
      }

      // 3-star rating
      Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        for (i in 1..3) {
          Icon(
            imageVector = Icons.Rounded.Star,
            contentDescription = null,
            tint = if (i <= stars) CoinGold else Color(0xFFD1D5DB),
            modifier = Modifier.size(22.dp),
          )
        }
      }
    }
  }
}
