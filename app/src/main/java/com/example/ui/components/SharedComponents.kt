package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CocoaInk
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CoinGoldBorder

@Composable
fun CoinPill(
  coins: Int,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(50),
    color = Color.White.copy(alpha = 0.94f),
    shadowElevation = 3.dp,
  ) {
    Row(
      modifier =
        Modifier.border(2.dp, CoinGoldBorder, RoundedCornerShape(50))
          .padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.MonetizationOn,
        contentDescription = "Monety",
        tint = CoinGoldBorder,
        modifier = Modifier.size(20.dp),
      )
      Text(
        text = coins.toString(),
        style = MaterialTheme.typography.titleMedium,
        color = CocoaInk,
        fontWeight = FontWeight.ExtraBold,
      )
    }
  }
}

@Composable
fun ArcadePrimaryButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  containerColor: Color = MaterialTheme.colorScheme.primary,
  shadowColor: Color = Color(0xFFB31B54),
  contentColor: Color = Color.White,
  icon: ImageVector? = null,
  enabled: Boolean = true,
  testTag: String = "arcade_button",
) {
  val bg = if (enabled) containerColor else Color(0xFFD1D5DB)
  val lip = if (enabled) shadowColor else Color(0xFF9CA3AF)

  Box(
    modifier =
      modifier
        .testTag(testTag)
        .defaultMinSize(minHeight = 52.dp)
        .clip(RoundedCornerShape(20.dp))
        .background(lip)
        .padding(bottom = 5.dp)
        .clip(RoundedCornerShape(18.dp))
        .background(bg)
        .border(2.dp, CocoaInk.copy(alpha = if (enabled) 0.85f else 0.35f), RoundedCornerShape(18.dp))
        .clickable(enabled = enabled, onClick = onClick)
        .padding(horizontal = 20.dp, vertical = 12.dp),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = contentColor,
          modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
      }
      Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        color = contentColor,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

@Composable
fun ScreenTopBar(
  title: String,
  coins: Int,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.padding(horizontal = 16.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    IconButton(
      onClick = onBack,
      modifier =
        Modifier.testTag("back_button")
          .minimumInteractiveComponentSize()
          .clip(CircleShape)
          .background(Color.White.copy(alpha = 0.92f))
          .border(2.dp, CocoaInk, CircleShape),
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
        contentDescription = "Wstecz",
        tint = CocoaInk,
      )
    }
    Spacer(modifier = Modifier.width(12.dp))
    Text(
      text = title,
      style = MaterialTheme.typography.headlineMedium,
      color = CocoaInk,
      modifier = Modifier.weight(1f),
    )
    CoinPill(coins = coins)
  }
}

@Composable
fun StatusToastBanner(
  message: String?,
  modifier: Modifier = Modifier,
) {
  if (message == null) return
  Surface(
    modifier = modifier.padding(horizontal = 20.dp),
    shape = RoundedCornerShape(16.dp),
    color = CocoaInk,
    shadowElevation = 6.dp,
  ) {
    Text(
      text = message,
      style = MaterialTheme.typography.bodyLarge,
      color = CoinGold,
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
    )
  }
}
