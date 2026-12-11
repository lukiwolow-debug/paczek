package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.DonutPreviewCanvas
import com.example.model.LeaderboardCategory
import com.example.model.LeaderboardEntry
import com.example.model.PlayerProgress
import com.example.model.UiState
import com.example.ui.components.ArcadePrimaryButton
import com.example.ui.components.ScreenTopBar
import com.example.ui.theme.CocoaInk
import com.example.ui.theme.CocoaMuted
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CoinGoldBorder
import com.example.ui.theme.DangerRed
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.StrawberryPink

@Composable
fun LeaderboardScreen(
  progress: PlayerProgress,
  currentUserId: String,
  leaderboardState: UiState<List<LeaderboardEntry>>,
  isSyncing: Boolean,
  onSyncNow: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  var selectedCategory by remember { mutableStateOf(LeaderboardCategory.SCORE) }

  Box(modifier = Modifier.fillMaxSize()) {
    Image(
      painter = painterResource(id = R.drawable.img_sky_bakery_bg_1796919693540),
      contentDescription = null,
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize().alpha(0.32f),
    )
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFFFFFBF5).copy(alpha = 0.72f)))

    Column(
      modifier =
        Modifier.fillMaxSize()
          .statusBarsPadding()
          .navigationBarsPadding()
          .widthIn(max = 640.dp)
          .align(Alignment.TopCenter)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ScreenTopBar(
          title = "Ranking Graczy",
          coins = progress.coins,
          onBack = onBack,
          modifier = Modifier.weight(1f),
        )
        IconButton(
          onClick = onSyncNow,
          enabled = !isSyncing,
          modifier =
            Modifier.padding(end = 14.dp)
              .testTag("sync_leaderboard_button")
              .minimumInteractiveComponentSize()
              .clip(CircleShape)
              .background(Color.White.copy(alpha = 0.92f))
              .border(2.dp, CocoaInk, CircleShape),
        ) {
          if (isSyncing) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
          } else {
            Icon(
              imageVector = Icons.Rounded.CloudSync,
              contentDescription = "Synchronizuj wynik",
              tint = SkyBlue,
            )
          }
        }
      }

      // Category Tabs
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        LeaderboardCategory.entries.forEach { category ->
          val selected = selectedCategory == category
          Surface(
            modifier =
              Modifier.weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .border(
                  2.dp,
                  if (selected) CocoaInk else CocoaInk.copy(alpha = 0.35f),
                  RoundedCornerShape(16.dp),
                )
                .clickable { selectedCategory = category }
                .testTag("leaderboard_tab_${category.name.lowercase()}"),
            shape = RoundedCornerShape(16.dp),
            color = if (selected) StrawberryPink else Color.White.copy(alpha = 0.90f),
            shadowElevation = if (selected) 4.dp else 1.dp,
          ) {
            Row(
              modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector =
                  when (category) {
                    LeaderboardCategory.SCORE -> Icons.Rounded.EmojiEvents
                    LeaderboardCategory.DISTANCE -> Icons.Rounded.Straighten
                    LeaderboardCategory.STARS -> Icons.Rounded.Star
                  },
                contentDescription = null,
                tint = if (selected) Color.White else CocoaInk,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(5.dp))
              Text(
                text = category.label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color.White else CocoaInk,
                maxLines = 1,
              )
            }
          }
        }
      }

      when (leaderboardState) {
        is UiState.Loading -> {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              CircularProgressIndicator(color = StrawberryPink)
              Spacer(modifier = Modifier.height(12.dp))
              Text(
                text = "Ładowanie rankingu z chmury...",
                style = MaterialTheme.typography.bodyLarge,
                color = CocoaMuted,
              )
            }
          }
        }

        is UiState.Error -> {
          Box(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center,
          ) {
            Surface(
              shape = RoundedCornerShape(24.dp),
              color = Color.White,
              modifier = Modifier.border(2.5.dp, CocoaInk, RoundedCornerShape(24.dp)),
            ) {
              Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Text(
                  text = "Nie udało się pobrać rankingu",
                  style = MaterialTheme.typography.headlineMedium,
                  color = DangerRed,
                  textAlign = TextAlign.Center,
                )
                Text(
                  text = leaderboardState.message,
                  style = MaterialTheme.typography.bodyMedium,
                  color = CocoaMuted,
                  textAlign = TextAlign.Center,
                )
                ArcadePrimaryButton(
                  text = "SPRÓBUJ PONOWNIE",
                  icon = Icons.Rounded.Refresh,
                  onClick = onSyncNow,
                  containerColor = SkyBlue,
                  shadowColor = Color(0xFF0284C7),
                  testTag = "retry_leaderboard_button",
                )
              }
            }
          }
        }

        is UiState.Success -> {
          val sorted =
            remember(leaderboardState.data, selectedCategory) {
              when (selectedCategory) {
                LeaderboardCategory.SCORE ->
                  leaderboardState.data.sortedWith(
                    compareByDescending<LeaderboardEntry> { it.bestScore }
                      .thenByDescending { it.bestDistance }
                  )
                LeaderboardCategory.DISTANCE ->
                  leaderboardState.data.sortedWith(
                    compareByDescending<LeaderboardEntry> { it.bestDistance }
                      .thenByDescending { it.bestScore }
                  )
                LeaderboardCategory.STARS ->
                  leaderboardState.data.sortedWith(
                    compareByDescending<LeaderboardEntry> { it.totalStars }
                      .thenByDescending { it.bestScore }
                  )
              }
            }

          if (sorted.isEmpty()) {
            Box(
              modifier = Modifier.fillMaxSize().padding(24.dp),
              contentAlignment = Alignment.Center,
            ) {
              Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                modifier = Modifier.border(2.5.dp, CocoaInk, RoundedCornerShape(24.dp)),
              ) {
                Column(
                  modifier = Modifier.padding(24.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = CoinGoldBorder,
                    modifier = Modifier.size(48.dp),
                  )
                  Text(
                    text = "Ranking jest jeszcze pusty!",
                    style = MaterialTheme.typography.headlineMedium,
                    color = CocoaInk,
                    textAlign = TextAlign.Center,
                  )
                  Text(
                    text = "Zagraj rundę lub zsynchronizuj swój wynik, aby objąć prowadzenie.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CocoaMuted,
                    textAlign = TextAlign.Center,
                  )
                }
              }
            }
          } else {
            val myRankIndex = sorted.indexOfFirst { it.userId == currentUserId }
            val myEntry = if (myRankIndex >= 0) sorted[myRankIndex] else null

            if (myEntry != null) {
              Surface(
                modifier =
                  Modifier.fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .border(2.5.dp, MintEmerald, RoundedCornerShape(18.dp)),
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFFECFDF5),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = "Twoja pozycja: #${myRankIndex + 1} z ${sorted.size}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MintEmerald,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = metricLabel(myEntry, selectedCategory),
                    style = MaterialTheme.typography.titleMedium,
                    color = CocoaInk,
                    fontWeight = FontWeight.ExtraBold,
                  )
                }
              }
            }

            LazyColumn(
              contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.fillMaxSize(),
            ) {
              itemsIndexed(sorted, key = { _, item -> item.userId.ifBlank { item.id } }) {
                index,
                entry ->
                LeaderboardRowCard(
                  rank = index + 1,
                  entry = entry,
                  isCurrentUser = entry.userId == currentUserId,
                  category = selectedCategory,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun LeaderboardRowCard(
  rank: Int,
  entry: LeaderboardEntry,
  isCurrentUser: Boolean,
  category: LeaderboardCategory,
) {
  val rankBg =
    when (rank) {
      1 -> CoinGold
      2 -> Color(0xFFE5E7EB)
      3 -> Color(0xFFF59E0B).copy(alpha = 0.42f)
      else -> Color(0xFFF3F4F6)
    }

  val borderColor = if (isCurrentUser) MintEmerald else CocoaInk

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = if (isCurrentUser) Color(0xFFF0FDF4) else Color.White.copy(alpha = 0.96f),
    shadowElevation = if (rank <= 3) 5.dp else 2.dp,
    modifier = Modifier.fillMaxWidth().border(2.dp, borderColor, RoundedCornerShape(22.dp)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.size(38.dp)
            .clip(CircleShape)
            .background(rankBg)
            .border(1.5.dp, CocoaInk, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "#$rank",
          style = MaterialTheme.typography.titleMedium,
          color = CocoaInk,
          fontWeight = FontWeight.ExtraBold,
        )
      }

      DonutPreviewCanvas(
        skin = entry.skin,
        bobPhase = rank.toFloat(),
        modifier = Modifier.size(48.dp),
      )

      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = entry.displayName.ifBlank { "Lukrowy Pączek" },
            style = MaterialTheme.typography.titleMedium,
            color = CocoaInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          if (isCurrentUser) {
            Text(
              text = "TY",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
              modifier =
                Modifier.clip(RoundedCornerShape(8.dp))
                  .background(MintEmerald)
                  .padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }
        Text(
          text = "${entry.bestScore} pkt • ${entry.bestDistance} m • ${entry.totalStars}★",
          style = MaterialTheme.typography.bodySmall,
          color = CocoaMuted,
        )
      }

      Surface(
        shape = RoundedCornerShape(14.dp),
        color = StrawberryPink.copy(alpha = 0.12f),
      ) {
        Text(
          text = metricLabel(entry, category),
          style = MaterialTheme.typography.titleMedium,
          color = StrawberryPink,
          fontWeight = FontWeight.ExtraBold,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
      }
    }
  }
}

private fun metricLabel(entry: LeaderboardEntry, category: LeaderboardCategory): String =
  when (category) {
    LeaderboardCategory.SCORE -> "${entry.bestScore} pkt"
    LeaderboardCategory.DISTANCE -> "${entry.bestDistance} m"
    LeaderboardCategory.STARS -> "${entry.totalStars}/15 ★"
  }
