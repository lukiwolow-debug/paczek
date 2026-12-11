package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.authStateFlow
import com.example.data.FirestoreSyncRepository
import com.example.data.PaczekDatabase
import com.example.data.ProgressRepository
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.LevelSelectScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SkinsScreen
import com.example.ui.screens.UpgradesScreen
import com.example.ui.theme.PaczekJumpTheme
import com.example.viewmodel.AppScreen
import com.example.viewmodel.GameViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      PaczekJumpTheme {
        AppNavigation()
      }
    }
  }
}

@Composable
private fun AppNavigation() {
  val auth = Firebase.auth
  val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
  val user = currentUser

  if (user == null) {
    AuthScreen(onAuthSuccess = { /* authStateFlow emits signed-in user */ })
  } else {
    val uid = user.uid
    key(uid) {
      AuthenticatedGameApp(currentUser = user)
    }
  }
}

@Composable
private fun AuthenticatedGameApp(currentUser: FirebaseUser) {
  val uid = currentUser.uid
  val defaultDisplayName =
    currentUser.displayName?.trim()?.take(40)?.ifBlank { "Lukrowy Pączek" } ?: "Lukrowy Pączek"

  val viewModel: GameViewModel =
    viewModel(
      key = uid,
      factory =
        viewModelFactory {
          initializer {
            val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
            val databaseId = app.getString(R.string.firestore_database_id)
            val firestore = FirebaseFirestore.getInstance(databaseId)
            val dao = PaczekDatabase.getInstance(app).progressDao()
            GameViewModel(
              repository = ProgressRepository(dao),
              firestoreSync = FirestoreSyncRepository(firestore),
              currentUserId = uid,
              defaultDisplayName = defaultDisplayName,
            )
          }
        },
    )

  val screen by viewModel.currentScreen.collectAsStateWithLifecycle()
  val progress by viewModel.progress.collectAsStateWithLifecycle()
  val levelRecords by viewModel.levelRecords.collectAsStateWithLifecycle()
  val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
  val activeLevelId by viewModel.activeLevelId.collectAsStateWithLifecycle()
  val gameSessionNonce by viewModel.gameSessionNonce.collectAsStateWithLifecycle()
  val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
  val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()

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
          onOpenLeaderboard = { viewModel.navigateTo(AppScreen.LEADERBOARD) },
          onOpenSkins = { viewModel.navigateTo(AppScreen.SKINS) },
          onOpenUpgrades = { viewModel.navigateTo(AppScreen.UPGRADES) },
          onOpenSettings = { viewModel.navigateTo(AppScreen.SETTINGS) },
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
          onToggleLeftHanded = { enabled -> viewModel.setLeftHandedControls(enabled) },
          onToggleTapToJump = { enabled -> viewModel.setTapToJump(enabled) },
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
      AppScreen.LEADERBOARD -> {
        LeaderboardScreen(
          progress = progress,
          currentUserId = uid,
          leaderboardState = leaderboardState,
          isSyncing = isSyncing,
          onSyncNow = { viewModel.syncNow() },
          onBack = { viewModel.navigateTo(AppScreen.MENU) },
        )
      }
      AppScreen.SETTINGS -> {
        SettingsScreen(
          progress = progress,
          userEmail = currentUser.email,
          isSyncing = isSyncing,
          toastMessage = toastMessage,
          onClearToast = { viewModel.clearToast() },
          onSaveDisplayName = { newName -> viewModel.updateDisplayName(newName) },
          onSetLeftHandedControls = { enabled -> viewModel.setLeftHandedControls(enabled) },
          onSetTapToJump = { enabled -> viewModel.setTapToJump(enabled) },
          onToggleSound = { viewModel.toggleSound() },
          onSyncNow = { viewModel.syncNow() },
          onBack = { viewModel.navigateTo(AppScreen.MENU) },
        )
      }
    }
  }
}
