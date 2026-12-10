package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.GameScreen
import com.example.ui.screens.LevelSelectScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.SkinsScreen
import com.example.ui.screens.UpgradesScreen
import com.example.ui.theme.PaczekJumpTheme
import com.example.viewmodel.AppScreen
import com.example.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      PaczekJumpTheme {
        val viewModel: GameViewModel = viewModel()
        val screen by viewModel.currentScreen.collectAsStateWithLifecycle()
        val progress by viewModel.progress.collectAsStateWithLifecycle()
        val levelRecords by viewModel.levelRecords.collectAsStateWithLifecycle()
        val activeLevelId by viewModel.activeLevelId.collectAsStateWithLifecycle()
        val gameSessionNonce by viewModel.gameSessionNonce.collectAsStateWithLifecycle()
        val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

        Crossfade(
          targetState = screen,
          animationSpec = tween(durationMillis = 220),
          label = "screen_transition",
        ) { target ->
          when (target) {
            AppScreen.MENU -> {
              MainMenuScreen(
                progress = progress,
                onPlayLevels = { viewModel.navigateTo(AppScreen.LEVEL_SELECT) },
                onPlayEndless = { viewModel.startLevel(0) },
                onOpenSkins = { viewModel.navigateTo(AppScreen.SKINS) },
                onOpenUpgrades = { viewModel.navigateTo(AppScreen.UPGRADES) },
                onToggleSound = { viewModel.toggleSound() },
              )
            }
            AppScreen.LEVEL_SELECT -> {
              LevelSelectScreen(
                progress = progress,
                levelRecords = levelRecords,
                onSelectLevel = { levelId -> viewModel.startLevel(levelId) },
                onBack = { viewModel.navigateTo(AppScreen.MENU) },
              )
            }
            AppScreen.GAME -> {
              GameScreen(
                levelId = activeLevelId,
                sessionNonce = gameSessionNonce,
                progress = progress,
                soundEngine = viewModel.soundEngine,
                onRunFinished = { summary -> viewModel.onRunFinished(summary) },
                onRestart = { viewModel.restartCurrentLevel() },
                onNextLevel = { nextId -> viewModel.startLevel(nextId) },
                onOpenShop = { viewModel.navigateTo(AppScreen.UPGRADES) },
                onExitToMenu = { viewModel.navigateTo(AppScreen.MENU) },
              )
            }
            AppScreen.SKINS -> {
              SkinsScreen(
                progress = progress,
                toastMessage = toastMessage,
                onClearToast = { viewModel.clearToast() },
                onSelectSkin = { skin -> viewModel.selectOrBuySkin(skin) },
                onBack = { viewModel.navigateTo(AppScreen.MENU) },
              )
            }
            AppScreen.UPGRADES -> {
              UpgradesScreen(
                progress = progress,
                toastMessage = toastMessage,
                onClearToast = { viewModel.clearToast() },
                onPurchaseUpgrade = { type -> viewModel.purchaseUpgrade(type) },
                onBack = { viewModel.navigateTo(AppScreen.MENU) },
              )
            }
          }
        }
      }
    }
  }
}
