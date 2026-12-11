package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Adjust
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.audio.ArcadeSoundEngine
import com.example.game.GameEngine
import com.example.game.GamePhase
import com.example.game.GameWorldCanvas
import com.example.game.HudSnapshot
import com.example.game.RunSummary
import com.example.model.GameCatalog
import com.example.model.PlayerProgress
import com.example.ui.components.ArcadePrimaryButton
import com.example.ui.theme.CocoaInk
import com.example.ui.theme.CocoaMuted
import com.example.ui.theme.CoinGold
import com.example.ui.theme.CoinGoldBorder
import com.example.ui.theme.DangerRed
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.StrawberryPink

@Composable
fun GameScreen(
  levelId: Int,
  sessionNonce: Long,
  progress: PlayerProgress,
  soundEngine: ArcadeSoundEngine,
  onRunFinished: (RunSummary) -> Unit,
  onRestart: () -> Unit,
  onNextLevel: (Int) -> Unit,
  onOpenShop: () -> Unit,
  onToggleLeftHanded: (Boolean) -> Unit,
  onToggleTapToJump: (Boolean) -> Unit,
  onExitToMenu: () -> Unit,
) {
  val haptic = LocalHapticFeedback.current

  val engine =
    remember(levelId, sessionNonce) {
      GameEngine(
        levelId = levelId,
        progress = progress,
        soundEngine = soundEngine,
        onHaptic = { strong ->
          haptic.performHapticFeedback(
            if (strong) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
          )
        },
        onRunFinished = onRunFinished,
      )
    }

  var hud by remember(engine) { mutableStateOf(engine.snapshotHud()) }
  var frameTick by remember(engine) { mutableLongStateOf(0L) }
  var visibleWorldWidth by remember { mutableStateOf(460f) }

  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner, engine) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_PAUSE) {
        engine.pauseIfPlaying()
        hud = engine.snapshotHud()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  BackHandler {
    if (hud.phase == GamePhase.PLAYING || hud.phase == GamePhase.PAUSED) {
      engine.togglePause()
      hud = engine.snapshotHud()
    } else {
      onExitToMenu()
    }
  }

  // 60fps Game Loop
  LaunchedEffect(engine) {
    var lastNanos = 0L
    while (true) {
      withFrameNanos { nanos ->
        if (lastNanos != 0L) {
          val dt = (nanos - lastNanos) / 1_000_000_000f
          engine.update(dt, visibleWorldWidth)
          hud = engine.snapshotHud()
          frameTick++
        }
        lastNanos = nanos
      }
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val density = LocalDensity.current
    val widthPx = with(density) { maxWidth.toPx() }
    val heightPx = with(density) { maxHeight.toPx() }
    val isPortrait = widthPx < heightPx
    val scale = if (isPortrait) widthPx / 460f else heightPx / 470f
    visibleWorldWidth = (widthPx / scale.coerceAtLeast(0.1f))

    // 2D World Canvas
    GameWorldCanvas(
      engine = engine,
      skin = progress.equippedSkin,
      frameTick = frameTick,
      modifier = Modifier.fillMaxSize(),
    )

    // Tap-anywhere-to-jump layer (sits behind HUD & movement buttons)
    if (hud.phase == GamePhase.PLAYING && progress.tapToJump) {
      Box(
        modifier =
          Modifier.fillMaxSize()
            .testTag("tap_to_jump_surface")
            .pointerInput(engine) {
              awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                engine.onJumpPressed()
                waitForUpOrCancellation()
                engine.onJumpReleased()
              }
            }
      )
    }

    // Top HUD
    GameTopHud(
      hud = hud,
      levelName = GameCatalog.getLevel(levelId).name,
      onPause = {
        engine.togglePause()
        hud = engine.snapshotHud()
      },
      modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().fillMaxWidth(),
    )

    // Bottom Multi-Touch Arcade Controls (visible while playing)
    if (hud.phase == GamePhase.PLAYING) {
      Row(
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .navigationBarsPadding()
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
      ) {
        val movementControls: @Composable () -> Unit = {
          Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            ArcadeControlPadButton(
              icon = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = "W lewo",
              bgColor = Color.White.copy(alpha = 0.85f),
              iconTint = CocoaInk,
              onPressChanged = { pressed -> engine.moveLeftHeld = pressed },
              modifier = Modifier.size(68.dp).testTag("control_left"),
            )
            ArcadeControlPadButton(
              icon = Icons.AutoMirrored.Rounded.ArrowForward,
              contentDescription = "W prawo",
              bgColor = Color.White.copy(alpha = 0.85f),
              iconTint = CocoaInk,
              onPressChanged = { pressed -> engine.moveRightHeld = pressed },
              modifier = Modifier.size(68.dp).testTag("control_right"),
            )
          }
        }

        val jumpControlOrHint: @Composable () -> Unit = {
          if (progress.tapToJump) {
            if (engine.worldTime < 4.5f) {
              Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.border(2.dp, StrawberryPink, RoundedCornerShape(16.dp)),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.TouchApp,
                    contentDescription = null,
                    tint = StrawberryPink,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = "Dotknij ekranu, aby skoczyć!",
                    style = MaterialTheme.typography.labelLarge,
                    color = CocoaInk,
                  )
                }
              }
            } else {
              Spacer(modifier = Modifier.width(1.dp))
            }
          } else {
            ArcadeControlPadButton(
              icon = Icons.Rounded.ArrowUpward,
              contentDescription = "Skok",
              bgColor = StrawberryPink.copy(alpha = 0.92f),
              iconTint = Color.White,
              onPressChanged = { pressed ->
                if (pressed) engine.onJumpPressed() else engine.onJumpReleased()
              },
              modifier = Modifier.size(80.dp).testTag("control_jump"),
            )
          }
        }

        if (progress.leftHandedControls) {
          jumpControlOrHint()
          movementControls()
        } else {
          movementControls()
          jumpControlOrHint()
        }
      }
    }

    // Pause / Victory / Game Over Overlays
    when (hud.phase) {
      GamePhase.PAUSED -> {
        PauseOverlay(
          leftHandedControls = progress.leftHandedControls,
          tapToJump = progress.tapToJump,
          onToggleLeftHanded = onToggleLeftHanded,
          onToggleTapToJump = onToggleTapToJump,
          onResume = {
            engine.togglePause()
            hud = engine.snapshotHud()
          },
          onRestart = onRestart,
          onMenu = onExitToMenu,
        )
      }
      GamePhase.VICTORY -> {
        VictoryOverlay(
          levelId = levelId,
          hud = hud,
          hasNextLevel = levelId in 1..4,
          onNextLevel = { onNextLevel(levelId + 1) },
          onReplay = onRestart,
          onMenu = onExitToMenu,
        )
      }
      GamePhase.GAME_OVER -> {
        GameOverOverlay(
          hud = hud,
          onRetry = onRestart,
          onShop = onOpenShop,
          onMenu = onExitToMenu,
        )
      }
      GamePhase.PLAYING -> Unit
    }
  }
}

@Composable
private fun GameTopHud(
  hud: HudSnapshot,
  levelName: String,
  onPause: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      // Hearts + Active Power-Ups
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier =
          Modifier.clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.88f))
            .border(2.dp, CocoaInk, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
      ) {
        for (i in 1..hud.maxHearts) {
          Icon(
            imageVector = if (i <= hud.hearts) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = null,
            tint = if (i <= hud.hearts) DangerRed else CocoaMuted,
            modifier = Modifier.size(20.dp),
          )
        }
        if (hud.shieldActive) {
          Spacer(modifier = Modifier.width(4.dp))
          Icon(
            imageVector = Icons.Rounded.Shield,
            contentDescription = "Tarcza aktywna",
            tint = SkyBlue,
            modifier = Modifier.size(18.dp),
          )
        }
        if (hud.magnetSecondsLeft > 0) {
          Spacer(modifier = Modifier.width(4.dp))
          Icon(
            imageVector = Icons.Rounded.Adjust,
            contentDescription = "Magnes aktywny",
            tint = StrawberryPink,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = "${hud.magnetSecondsLeft}s",
            style = MaterialTheme.typography.labelMedium,
            color = StrawberryPink,
          )
        }
      }

      // Coins & Score pill + Pause button
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
          modifier =
            Modifier.clip(RoundedCornerShape(50))
              .background(Color.White.copy(alpha = 0.90f))
              .border(2.dp, CoinGoldBorder, RoundedCornerShape(50))
              .padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.MonetizationOn,
            contentDescription = "Monety w rundzie",
            tint = CoinGoldBorder,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = "${hud.coinsCollected}",
            style = MaterialTheme.typography.titleMedium,
            color = CocoaInk,
          )
        }

        IconButton(
          onClick = onPause,
          modifier =
            Modifier.testTag("pause_button")
              .minimumInteractiveComponentSize()
              .clip(CircleShape)
              .background(Color.White.copy(alpha = 0.90f))
              .border(2.dp, CocoaInk, CircleShape),
        ) {
          Icon(
            imageVector = Icons.Rounded.Pause,
            contentDescription = "Pauza",
            tint = CocoaInk,
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(6.dp))

    // Distance / Level Progress Bar
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = Color.White.copy(alpha = 0.84f),
      modifier = Modifier.fillMaxWidth().border(1.5.dp, CocoaInk.copy(alpha = 0.7f), RoundedCornerShape(14.dp)),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = levelName,
          style = MaterialTheme.typography.labelMedium,
          color = CocoaInk,
        )
        if (!hud.isEndless && hud.targetMeters > 0) {
          val fraction = (hud.distanceMeters.toFloat() / hud.targetMeters).coerceIn(0f, 1f)
          LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)),
            color = StrawberryPink,
            trackColor = Color(0xFFE5E7EB),
          )
          Icon(
            imageVector = Icons.Rounded.Flag,
            contentDescription = null,
            tint = StrawberryPink,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = "${hud.distanceMeters}/${hud.targetMeters} m",
            style = MaterialTheme.typography.labelMedium,
            color = CocoaInk,
          )
        } else {
          Spacer(modifier = Modifier.weight(1f))
          Text(
            text = "${hud.distanceMeters} m • ${hud.score} pkt",
            style = MaterialTheme.typography.labelMedium,
            color = StrawberryPink,
          )
        }
      }
    }
  }
}

@Composable
private fun ArcadeControlPadButton(
  icon: ImageVector,
  contentDescription: String,
  bgColor: Color,
  iconTint: Color,
  onPressChanged: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  var isPressed by remember { mutableStateOf(false) }

  Box(
    modifier =
      modifier
        .clip(CircleShape)
        .background(if (isPressed) bgColor.copy(alpha = 1f) else bgColor)
        .border(3.dp, CocoaInk, CircleShape)
        .pointerInput(Unit) {
          awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            down.consume()
            isPressed = true
            onPressChanged(true)
            waitForUpOrCancellation()
            isPressed = false
            onPressChanged(false)
          }
        },
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = iconTint,
      modifier = Modifier.size(34.dp),
    )
  }
}

@Composable
private fun PauseOverlay(
  leftHandedControls: Boolean,
  tapToJump: Boolean,
  onToggleLeftHanded: (Boolean) -> Unit,
  onToggleTapToJump: (Boolean) -> Unit,
  onResume: () -> Unit,
  onRestart: () -> Unit,
  onMenu: () -> Unit,
) {
  Box(
    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.52f)),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      modifier =
        Modifier.padding(24.dp)
          .widthIn(max = 380.dp)
          .fillMaxWidth()
          .border(3.dp, CocoaInk, RoundedCornerShape(28.dp)),
      shape = RoundedCornerShape(28.dp),
      color = Color.White,
      shadowElevation = 10.dp,
    ) {
      Column(
        modifier = Modifier.padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text("PAUZA", style = MaterialTheme.typography.displayMedium, color = CocoaInk)

        Surface(
          shape = RoundedCornerShape(16.dp),
          color = Color(0xFFF9FAFB),
          modifier = Modifier.fillMaxWidth().border(1.5.dp, CocoaInk.copy(alpha = 0.25f), RoundedCornerShape(16.dp)),
        ) {
          Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "Zamień strony (L ↔ P)",
                style = MaterialTheme.typography.bodyMedium,
                color = CocoaInk,
              )
              Switch(
                checked = leftHandedControls,
                onCheckedChange = onToggleLeftHanded,
                colors = SwitchDefaults.colors(checkedTrackColor = StrawberryPink),
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "Skok dotknięciem ekranu",
                style = MaterialTheme.typography.bodyMedium,
                color = CocoaInk,
              )
              Switch(
                checked = tapToJump,
                onCheckedChange = onToggleTapToJump,
                colors = SwitchDefaults.colors(checkedTrackColor = StrawberryPink),
              )
            }
          }
        }

        ArcadePrimaryButton(
          text = "WZNÓW GRĘ",
          icon = Icons.Rounded.PlayArrow,
          onClick = onResume,
          containerColor = MintEmerald,
          shadowColor = Color(0xFF047857),
          modifier = Modifier.fillMaxWidth(),
          testTag = "resume_button",
        )
        ArcadePrimaryButton(
          text = "OD NOWA",
          icon = Icons.Rounded.Refresh,
          onClick = onRestart,
          containerColor = SkyBlue,
          shadowColor = Color(0xFF0284C7),
          modifier = Modifier.fillMaxWidth(),
          testTag = "restart_button",
        )
        ArcadePrimaryButton(
          text = "MENU GŁÓWNE",
          icon = Icons.Rounded.Home,
          onClick = onMenu,
          containerColor = StrawberryPink,
          shadowColor = Color(0xFFB31B54),
          modifier = Modifier.fillMaxWidth(),
          testTag = "menu_button",
        )
      }
    }
  }
}

@Composable
private fun VictoryOverlay(
  levelId: Int,
  hud: HudSnapshot,
  hasNextLevel: Boolean,
  onNextLevel: () -> Unit,
  onReplay: () -> Unit,
  onMenu: () -> Unit,
) {
  Box(
    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.56f)),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      modifier =
        Modifier.padding(24.dp)
          .widthIn(max = 400.dp)
          .fillMaxWidth()
          .border(3.dp, CocoaInk, RoundedCornerShape(28.dp)),
      shape = RoundedCornerShape(28.dp),
      color = Color.White,
      shadowElevation = 12.dp,
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = "POZIOM $levelId UKOŃCZONY!",
          style = MaterialTheme.typography.headlineLarge,
          color = MintEmerald,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          for (i in 1..3) {
            Icon(
              imageVector = Icons.Rounded.Star,
              contentDescription = null,
              tint = if (i <= hud.starsEarned) CoinGold else Color(0xFFD1D5DB),
              modifier = Modifier.size(44.dp),
            )
          }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = "Zebrane monety: ${hud.coinsCollected} (+${hud.completionBonusCoins} bonus!)",
          style = MaterialTheme.typography.bodyLarge,
          color = CocoaInk,
        )
        Text(
          text = "Wynik: ${hud.score} pkt",
          style = MaterialTheme.typography.titleMedium,
          color = StrawberryPink,
        )
        Spacer(modifier = Modifier.height(18.dp))

        if (hasNextLevel) {
          ArcadePrimaryButton(
            text = "NASTĘPNY POZIOM",
            icon = Icons.Rounded.PlayArrow,
            onClick = onNextLevel,
            containerColor = MintEmerald,
            shadowColor = Color(0xFF047857),
            modifier = Modifier.fillMaxWidth(),
            testTag = "next_level_button",
          )
          Spacer(modifier = Modifier.height(10.dp))
        }
        ArcadePrimaryButton(
          text = "ZAGRAJ PONOWNIE",
          icon = Icons.Rounded.Refresh,
          onClick = onReplay,
          containerColor = SkyBlue,
          shadowColor = Color(0xFF0284C7),
          modifier = Modifier.fillMaxWidth(),
          testTag = "replay_button",
        )
        Spacer(modifier = Modifier.height(10.dp))
        ArcadePrimaryButton(
          text = "MENU GŁÓWNE",
          icon = Icons.Rounded.Home,
          onClick = onMenu,
          containerColor = StrawberryPink,
          shadowColor = Color(0xFFB31B54),
          modifier = Modifier.fillMaxWidth(),
          testTag = "victory_menu_button",
        )
      }
    }
  }
}

@Composable
private fun GameOverOverlay(
  hud: HudSnapshot,
  onRetry: () -> Unit,
  onShop: () -> Unit,
  onMenu: () -> Unit,
) {
  Box(
    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.58f)),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      modifier =
        Modifier.padding(24.dp)
          .widthIn(max = 400.dp)
          .fillMaxWidth()
          .border(3.dp, CocoaInk, RoundedCornerShape(28.dp)),
      shape = RoundedCornerShape(28.dp),
      color = Color.White,
      shadowElevation = 12.dp,
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = "UPS! PĄCZUŚ SPADŁ!",
          style = MaterialTheme.typography.headlineLarge,
          color = DangerRed,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = "Dystans: ${hud.distanceMeters} m  •  Wynik: ${hud.score} pkt",
          style = MaterialTheme.typography.bodyLarge,
          color = CocoaInk,
        )
        Text(
          text = "Zebrano monet: +${hud.coinsCollected}",
          style = MaterialTheme.typography.titleMedium,
          color = CoinGoldBorder,
        )
        Spacer(modifier = Modifier.height(18.dp))

        ArcadePrimaryButton(
          text = "SPRÓBUJ PONOWNIE",
          icon = Icons.Rounded.Refresh,
          onClick = onRetry,
          containerColor = StrawberryPink,
          shadowColor = Color(0xFFB31B54),
          modifier = Modifier.fillMaxWidth(),
          testTag = "retry_button",
        )
        Spacer(modifier = Modifier.height(10.dp))
        ArcadePrimaryButton(
          text = "ULEPSZ PĄCZUSIA",
          icon = Icons.Rounded.MonetizationOn,
          onClick = onShop,
          containerColor = CoinGold,
          shadowColor = Color(0xFFB45309),
          contentColor = CocoaInk,
          modifier = Modifier.fillMaxWidth(),
          testTag = "gameover_shop_button",
        )
        Spacer(modifier = Modifier.height(10.dp))
        ArcadePrimaryButton(
          text = "MENU GŁÓWNE",
          icon = Icons.Rounded.Home,
          onClick = onMenu,
          containerColor = SkyBlue,
          shadowColor = Color(0xFF0284C7),
          modifier = Modifier.fillMaxWidth(),
          testTag = "gameover_menu_button",
        )
      }
    }
  }
}
