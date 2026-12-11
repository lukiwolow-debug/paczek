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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.model.LevelRecord
import com.example.model.PlayerProgress
import com.example.ui.components.ArcadePrimaryButton
import com.example.ui.components.ScreenTopBar
import com.example.ui.components.StatusToastBanner
import com.example.ui.theme.CocoaInk
import com.example.ui.theme.CocoaMuted
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CoinGoldBorder
import com.example.ui.theme.DangerRed
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.StrawberryPink
import kotlinx.coroutines.delay

@Composable
fun LeaderboardScreen(
  progress: PlayerProgress,
  levelRecords: Map<Int, LevelRecord>,
  entries: List<LeaderboardEntry>,
  toastMessage: String?,
  onClearToast: () -> Unit,
  onClearLeaderboard: () -> Unit,
  onPlayNow: () -> Unit,
  onOpenSettings: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  var selectedCategory by remember { mutableStateOf(LeaderboardCategory.SCORE) }
  var showClearConfirm by remember { mutableStateOf(false) }

  LaunchedEffect(toastMessage) {
    if (toastMessage != null) {
      delay(2200)
      onClearToast()
    }
  }

  val totalStars = remember(levelRecords) { levelRecords.values.sumOf { it.stars.coerceIn(0, 3) } }

  val sorted =
    remember(entries, selectedCategory) {
      when (selectedCategory) {
        LeaderboardCategory.SCORE ->
          entries.sortedWith(
            compareByDescending<LeaderboardEntry> { it.score }
              .thenByDescending { it.distanceMeters }
              .thenByDescending { it.achievedAtMillis }
          )
        LeaderboardCategory.DISTANCE ->
          entries.sortedWith(
            compareByDescending<LeaderboardEntry> { it.distanceMeters }
              .thenByDescending { it.score }
              .thenByDescending { it.achievedAtMillis }
          )
        LeaderboardCategory.COINS ->
          entries.sortedWith(
            compareByDescending<LeaderboardEntry> { it.coinsEarned }
              .thenByDescending { it.score }
              .thenByDescending { it.achievedAtMillis }
          )
      }
    }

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
        if (entries.isNotEmpty()) {
          IconButton(
            onClick = { showClearConfirm = true },
            modifier =
              Modifier.padding(end = 14.dp)
                .testTag("clear_leaderboard_button")
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.92f))
                .border(2.dp, CocoaInk, CircleShape),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = "Wyczyść tablicę wyników",
              tint = DangerRed,
            )
          }
        }
      }

      // Local player stats & pass-and-play nickname banner
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White.copy(alpha = 0.92f),
        modifier =
          Modifier.fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .border(2.dp, CocoaInk, RoundedCornerShape(20.dp)),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Tablica lokalna • ${progress.displayName}",
              style = MaterialTheme.typography.titleMedium,
              color = CocoaInk,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text =
                "Rekord: ${progress.bestEndlessScore} pkt • ${progress.bestEndlessDistance} m • $totalStars/15 ★",
              style = MaterialTheme.typography.bodySmall,
              color = CocoaMuted,
            )
          }
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = SkyBlue.copy(alpha = 0.14f),
            modifier =
              Modifier.clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onOpenSettings)
                .testTag("leaderboard_change_nick_button"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = "Zmień nick",
                tint = SkyBlue,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = "Nick",
                style = MaterialTheme.typography.labelLarge,
                color = SkyBlue,
              )
            }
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
                    LeaderboardCategory.COINS -> Icons.Rounded.MonetizationOn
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
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = null,
                tint = CoinGoldBorder,
                modifier = Modifier.size(52.dp),
              )
              Text(
                text = "Tablica wyników jest pusta!",
                style = MaterialTheme.typography.headlineMedium,
                color = CocoaInk,
                textAlign = TextAlign.Center,
              )
              Text(
                text =
                  "Zagraj dowolną rundę, aby zapisać swój wynik. Możesz też zmieniać nick w Ustawieniach i rywalizować ze znajomymi na jednym telefonie!",
                style = MaterialTheme.typography.bodyMedium,
                color = CocoaMuted,
                textAlign = TextAlign.Center,
              )
              ArcadePrimaryButton(
                text = "ZAGRAJ TERAZ",
                icon = Icons.Rounded.PlayArrow,
                onClick = onPlayNow,
                containerColor = StrawberryPink,
                shadowColor = Color(0xFFB31B54),
                testTag = "leaderboard_play_now_button",
              )
            }
          }
        }
      } else {
        val myBestIndex =
          sorted.indexOfFirst { it.displayName.equals(progress.displayName, ignoreCase = true) }
        val myBestEntry = if (myBestIndex >= 0) sorted[myBestIndex] else null

        if (myBestEntry != null) {
          Surface(
            modifier =
              Modifier.fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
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
                text = "Najlepszy Twój bieg: #${myBestIndex + 1} z ${sorted.size}",
                style = MaterialTheme.typography.titleMedium,
                color = MintEmerald,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = metricLabel(myBestEntry, selectedCategory),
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
          itemsIndexed(sorted, key = { index, item -> if (item.id > 0L) item.id else index.toLong() }) {
            index,
            entry ->
            LeaderboardRowCard(
              rank = index + 1,
              entry = entry,
              isCurrentPlayer = entry.displayName.equals(progress.displayName, ignoreCase = true),
              category = selectedCategory,
            )
          }
        }
      }
    }

    StatusToastBanner(
      message = toastMessage,
      modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 18.dp),
    )

    if (showClearConfirm) {
      AlertDialog(
        onDismissRequest = { showClearConfirm = false },
        title = { Text("Wyczyścić tablicę wyników?") },
        text = {
          Text(
            "Usunie to zapisaną listę biegów w rankingu lokalnym. Twoje monety, skiny i ulepszenia pozostaną nietknięte."
          )
        },
        confirmButton = {
          TextButton(
            onClick = {
              showClearConfirm = false
              onClearLeaderboard()
            },
            colors = ButtonDefaults.textButtonColors(contentColor = DangerRed),
          ) {
            Text("Wyczyść")
          }
        },
        dismissButton = {
          TextButton(onClick = { showClearConfirm = false }) { Text("Anuluj") }
        },
      )
    }
  }
}

@Composable
private fun LeaderboardRowCard(
  rank: Int,
  entry: LeaderboardEntry,
  isCurrentPlayer: Boolean,
  category: LeaderboardCategory,
) {
  val rankBg =
    when (rank) {
      1 -> CoinGold
      2 -> Color(0xFFE5E7EB)
      3 -> Color(0xFFF59E0B).copy(alpha = 0.42f)
      else -> Color(0xFFF3F4F6)
    }

  val borderColor = if (isCurrentPlayer) MintEmerald else CocoaInk

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = if (isCurrentPlayer) Color(0xFFF0FDF4) else Color.White.copy(alpha = 0.96f),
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
          if (isCurrentPlayer) {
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
          text =
            buildString {
              append(entry.modeLabel)
              if (entry.starsEarned > 0) append(" • ${entry.starsEarned}★")
              append(" • ${entry.distanceMeters} m")
            },
          style = MaterialTheme.typography.bodySmall,
          color = CocoaMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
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
    LeaderboardCategory.SCORE -> "${entry.score} pkt"
    LeaderboardCategory.DISTANCE -> "${entry.distanceMeters} m"
    LeaderboardCategory.COINS -> "${entry.coinsEarned} monet"
  }
