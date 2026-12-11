package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.signOut
import com.example.model.PlayerProgress
import com.example.ui.components.ArcadePrimaryButton
import com.example.ui.components.ScreenTopBar
import com.example.ui.components.StatusToastBanner
import com.example.ui.theme.CocoaInk
import com.example.ui.theme.CocoaMuted
import com.example.ui.theme.DangerRed
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.StrawberryPink
import kotlinx.coroutines.delay

@Composable
fun SettingsScreen(
  progress: PlayerProgress,
  userEmail: String?,
  isSyncing: Boolean,
  toastMessage: String?,
  onClearToast: () -> Unit,
  onSaveDisplayName: (String) -> Unit,
  onSetLeftHandedControls: (Boolean) -> Unit,
  onSetTapToJump: (Boolean) -> Unit,
  onToggleSound: () -> Unit,
  onSyncNow: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var nicknameInput by remember(progress.displayName) { mutableStateOf(progress.displayName) }

  LaunchedEffect(toastMessage) {
    if (toastMessage != null) {
      delay(2400)
      onClearToast()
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
          .widthIn(max = 620.dp)
          .align(Alignment.TopCenter)
    ) {
      ScreenTopBar(
        title = "Ustawienia",
        coins = progress.coins,
        onBack = onBack,
        modifier = Modifier.fillMaxWidth(),
      )

      Column(
        modifier =
          Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // 1. Controls Card
        Surface(
          shape = RoundedCornerShape(24.dp),
          color = Color.White.copy(alpha = 0.96f),
          shadowElevation = 4.dp,
          modifier = Modifier.fillMaxWidth().border(2.5.dp, CocoaInk, RoundedCornerShape(24.dp)),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Text(
              text = "Sterowanie w grze",
              style = MaterialTheme.typography.headlineSmall,
              color = CocoaInk,
            )

            SettingSwitchRow(
              icon = Icons.Rounded.SwapHoriz,
              iconTint = SkyBlue,
              title = "Zamień strony sterowania",
              subtitle =
                if (progress.leftHandedControls) {
                  "Skok po LEWEJ stronie, ruch po PRAWEJ"
                } else {
                  "Ruch po LEWEJ stronie, skok po PRAWEJ"
                },
              checked = progress.leftHandedControls,
              onCheckedChange = onSetLeftHandedControls,
              testTag = "switch_left_handed",
            )

            // Live control layout preview strip
            ControlsLayoutPreview(
              leftHanded = progress.leftHandedControls,
              tapToJump = progress.tapToJump,
            )

            SettingSwitchRow(
              icon = Icons.Rounded.TouchApp,
              iconTint = StrawberryPink,
              title = "Skok dotknięciem ekranu",
              subtitle =
                "Dotknij dowolnego miejsca nad chmurkami, aby skoczyć (ukrywa przycisk skoku).",
              checked = progress.tapToJump,
              onCheckedChange = onSetTapToJump,
              testTag = "switch_tap_to_jump",
            )
          }
        }

        // 2. Sound Card
        Surface(
          shape = RoundedCornerShape(24.dp),
          color = Color.White.copy(alpha = 0.96f),
          shadowElevation = 4.dp,
          modifier = Modifier.fillMaxWidth().border(2.5.dp, CocoaInk, RoundedCornerShape(24.dp)),
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            SettingSwitchRow(
              icon = Icons.AutoMirrored.Rounded.VolumeUp,
              iconTint = MintEmerald,
              title = "Efekty dźwiękowe",
              subtitle = "Dźwięki skoków, monet i pokonywania przeszkód",
              checked = progress.soundEnabled,
              onCheckedChange = { onToggleSound() },
              testTag = "switch_sound",
            )
          }
        }

        // 3. Leaderboard Nickname Card
        Surface(
          shape = RoundedCornerShape(24.dp),
          color = Color.White.copy(alpha = 0.96f),
          shadowElevation = 4.dp,
          modifier = Modifier.fillMaxWidth().border(2.5.dp, CocoaInk, RoundedCornerShape(24.dp)),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = null,
                tint = StrawberryPink,
              )
              Text(
                text = "Nick w rankingu graczy",
                style = MaterialTheme.typography.headlineSmall,
                color = CocoaInk,
              )
            }
            OutlinedTextField(
              value = nicknameInput,
              onValueChange = { nicknameInput = it.take(30) },
              label = { Text("Twój publiczny nick") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("nickname_input"),
            )
            ArcadePrimaryButton(
              text = "ZAPISZ NICK",
              icon = Icons.Rounded.Check,
              onClick = { onSaveDisplayName(nicknameInput) },
              containerColor = StrawberryPink,
              shadowColor = Color(0xFFB31B54),
              modifier = Modifier.fillMaxWidth(),
              testTag = "save_nickname_button",
            )
          }
        }

        // 4. Cloud & Google Account Card
        Surface(
          shape = RoundedCornerShape(24.dp),
          color = Color.White.copy(alpha = 0.96f),
          shadowElevation = 4.dp,
          modifier = Modifier.fillMaxWidth().border(2.5.dp, CocoaInk, RoundedCornerShape(24.dp)),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.CloudDone,
                contentDescription = null,
                tint = MintEmerald,
              )
              Column {
                Text(
                  text = "Konto Google & Chmura Firebase",
                  style = MaterialTheme.typography.titleLarge,
                  color = CocoaInk,
                )
                Text(
                  text = userEmail ?: "Zalogowano przez Google",
                  style = MaterialTheme.typography.bodySmall,
                  color = CocoaMuted,
                )
              }
            }

            ArcadePrimaryButton(
              text = if (isSyncing) "SYNCHRONIZACJA..." else "SYNCHRONIZUJ TERAZ",
              icon = Icons.Rounded.CloudSync,
              enabled = !isSyncing,
              onClick = onSyncNow,
              containerColor = SkyBlue,
              shadowColor = Color(0xFF0284C7),
              modifier = Modifier.fillMaxWidth(),
              testTag = "settings_sync_button",
            )

            ArcadePrimaryButton(
              text = "WYLOGUJ SIĘ",
              icon = Icons.AutoMirrored.Rounded.Logout,
              onClick = { signOut(credentialManager = credentialManager, scope = scope) },
              containerColor = DangerRed,
              shadowColor = Color(0xFF991B1B),
              modifier = Modifier.fillMaxWidth(),
              testTag = "sign_out_button",
            )
          }
        }

        Spacer(modifier = Modifier.height(20.dp))
      }
    }

    StatusToastBanner(
      message = toastMessage,
      modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 18.dp),
    )
  }
}

@Composable
private fun SettingSwitchRow(
  icon: ImageVector,
  iconTint: Color,
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier =
        Modifier.size(42.dp).clip(CircleShape).background(iconTint.copy(alpha = 0.14f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier.size(22.dp),
      )
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(text = title, style = MaterialTheme.typography.titleMedium, color = CocoaInk)
      Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = CocoaMuted)
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = Color.White,
          checkedTrackColor = StrawberryPink,
        ),
    )
  }
}

@Composable
private fun ControlsLayoutPreview(leftHanded: Boolean, tapToJump: Boolean) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = Color(0xFFF3F4F6),
    modifier = Modifier.fillMaxWidth().border(1.5.dp, CocoaInk.copy(alpha = 0.25f), RoundedCornerShape(16.dp)),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(
        text = "Podgląd układu przycisków:",
        style = MaterialTheme.typography.labelMedium,
        color = CocoaMuted,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val arrowsGroup: @Composable () -> Unit = {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MiniKeyBadge(Icons.AutoMirrored.Rounded.ArrowBack, Color.White, CocoaInk)
            MiniKeyBadge(Icons.AutoMirrored.Rounded.ArrowForward, Color.White, CocoaInk)
          }
        }
        val jumpGroup: @Composable () -> Unit = {
          if (tapToJump) {
            Text(
              text = "Dotknij ekranu = SKOK",
              style = MaterialTheme.typography.labelMedium,
              color = StrawberryPink,
              modifier =
                Modifier.clip(RoundedCornerShape(10.dp))
                  .background(StrawberryPink.copy(alpha = 0.14f))
                  .padding(horizontal = 10.dp, vertical = 6.dp),
            )
          } else {
            MiniKeyBadge(Icons.Rounded.ArrowUpward, StrawberryPink, Color.White)
          }
        }

        if (leftHanded) {
          jumpGroup()
          arrowsGroup()
        } else {
          arrowsGroup()
          jumpGroup()
        }
      }
    }
  }
}

@Composable
private fun MiniKeyBadge(icon: ImageVector, bg: Color, tint: Color) {
  Box(
    modifier =
      Modifier.size(32.dp)
        .clip(CircleShape)
        .background(bg)
        .border(1.5.dp, CocoaInk, CircleShape),
    contentAlignment = Alignment.Center,
  ) {
    Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
  }
}
