package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.ArcadeSoundEngine
import com.example.audio.SoundEffect
import com.example.data.PaczekDatabase
import com.example.data.ProgressRepository
import com.example.game.RunSummary
import com.example.model.DonutSkin
import com.example.model.LevelRecord
import com.example.model.PlayerProgress
import com.example.model.UpgradeType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppScreen {
  MENU,
  LEVEL_SELECT,
  GAME,
  SKINS,
  UPGRADES,
}

class GameViewModel(application: Application) : AndroidViewModel(application) {
  private val repository: ProgressRepository
  val soundEngine = ArcadeSoundEngine()

  val progress: StateFlow<PlayerProgress>
  val levelRecords: StateFlow<Map<Int, LevelRecord>>

  private val _currentScreen = MutableStateFlow(AppScreen.MENU)
  val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

  private val _activeLevelId = MutableStateFlow(1)
  val activeLevelId: StateFlow<Int> = _activeLevelId.asStateFlow()

  private val _gameSessionNonce = MutableStateFlow(1L)
  val gameSessionNonce: StateFlow<Long> = _gameSessionNonce.asStateFlow()

  private val _toastMessage = MutableStateFlow<String?>(null)
  val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

  init {
    val dao = PaczekDatabase.getInstance(application).progressDao()
    repository = ProgressRepository(dao)

    progress =
      repository.progressFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PlayerProgress(),
      )

    levelRecords =
      repository.levelRecordsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyMap(),
      )

    viewModelScope.launch {
      repository.ensureInitialized()
      progress.collect { p -> soundEngine.enabled = p.soundEnabled }
    }
  }

  fun navigateTo(screen: AppScreen) {
    soundEngine.play(SoundEffect.CLICK)
    _toastMessage.value = null
    _currentScreen.value = screen
  }

  fun startLevel(levelId: Int) {
    soundEngine.play(SoundEffect.CLICK)
    _activeLevelId.value = levelId
    _gameSessionNonce.value = _gameSessionNonce.value + 1L
    _currentScreen.value = AppScreen.GAME
  }

  fun restartCurrentLevel() {
    soundEngine.play(SoundEffect.CLICK)
    _gameSessionNonce.value = _gameSessionNonce.value + 1L
  }

  fun onRunFinished(summary: RunSummary) {
    viewModelScope.launch {
      repository.recordRunResult(
        levelId = summary.levelId,
        earnedCoins = summary.coinsEarned,
        score = summary.score,
        distanceMeters = summary.distanceMeters,
        completed = summary.completed,
        stars = summary.stars,
      )
    }
  }

  fun selectOrBuySkin(skin: DonutSkin) {
    viewModelScope.launch {
      val alreadyOwned = progress.value.unlockedSkins.contains(skin.id)
      val ok = repository.unlockOrEquipSkin(skin)
      if (ok) {
        soundEngine.play(SoundEffect.POWER_UP)
        _toastMessage.value =
          if (alreadyOwned) "Założono skin: ${skin.displayName}"
          else "Odblokowano i założono: ${skin.displayName}!"
      } else {
        soundEngine.play(SoundEffect.HURT)
        _toastMessage.value = "Za mało monet! Potrzebujesz ${skin.price} monet."
      }
    }
  }

  fun purchaseUpgrade(type: UpgradeType) {
    viewModelScope.launch {
      val currentLevel = progress.value.upgradeLevel(type)
      val cost = type.nextCost(currentLevel)
      if (cost == null) {
        _toastMessage.value = "${type.title} jest już na maksymalnym poziomie!"
        return@launch
      }
      val ok = repository.purchaseUpgrade(type)
      if (ok) {
        soundEngine.play(SoundEffect.POWER_UP)
        _toastMessage.value = "Ulepszono: ${type.title} (Poz. ${currentLevel + 1})!"
      } else {
        soundEngine.play(SoundEffect.HURT)
        _toastMessage.value = "Potrzebujesz $cost monet, aby ulepszyć!"
      }
    }
  }

  fun toggleSound() {
    viewModelScope.launch { repository.toggleSound() }
  }

  fun clearToast() {
    _toastMessage.value = null
  }
}
