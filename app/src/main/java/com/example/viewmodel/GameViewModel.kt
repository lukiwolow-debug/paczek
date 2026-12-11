package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.ArcadeSoundEngine
import com.example.audio.SoundEffect
import com.example.data.FirestoreSyncRepository
import com.example.data.ProgressRepository
import com.example.game.RunSummary
import com.example.model.DonutSkin
import com.example.model.LeaderboardEntry
import com.example.model.LevelRecord
import com.example.model.PlayerProgress
import com.example.model.UiState
import com.example.model.UpgradeType
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppScreen {
  MENU,
  LEVEL_SELECT,
  GAME,
  SKINS,
  UPGRADES,
  LEADERBOARD,
  SETTINGS,
}

class GameViewModel(
  private val repository: ProgressRepository,
  private val firestoreSync: FirestoreSyncRepository,
  val currentUserId: String,
  private val defaultDisplayName: String,
) : ViewModel() {

  val soundEngine = ArcadeSoundEngine()

  val progress: StateFlow<PlayerProgress> =
    repository.progressFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000L),
      initialValue = PlayerProgress(),
    )

  val levelRecords: StateFlow<Map<Int, LevelRecord>> =
    repository.levelRecordsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000L),
      initialValue = emptyMap(),
    )

  val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> =
    firestoreSync
      .observeLeaderboard()
      .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { entries ->
        UiState.Success(entries)
      }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        emit(UiState.Error(rootError.message ?: "Nie udało się pobrać rankingu."))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading,
      )

  private val _currentScreen = MutableStateFlow(AppScreen.MENU)
  val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

  private val _activeLevelId = MutableStateFlow(1)
  val activeLevelId: StateFlow<Int> = _activeLevelId.asStateFlow()

  private val _gameSessionNonce = MutableStateFlow(1L)
  val gameSessionNonce: StateFlow<Long> = _gameSessionNonce.asStateFlow()

  private val _toastMessage = MutableStateFlow<String?>(null)
  val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

  private val _isSyncing = MutableStateFlow(false)
  val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

  init {
    viewModelScope.launch {
      repository.ensureInitialized()
      initializeCloudSync()
    }
    viewModelScope.launch {
      progress.collect { p -> soundEngine.enabled = p.soundEnabled }
    }
  }

  private suspend fun initializeCloudSync() {
    _isSyncing.value = true
    try {
      val lastUid = repository.getLastSyncedUid()
      if (lastUid.isNotBlank() && lastUid != currentUserId) {
        repository.resetLocalForAccountSwitch(currentUserId, defaultDisplayName)
      }

      val cloudResult = firestoreSync.fetchCloudState(currentUserId)
      if (cloudResult.isSuccess) {
        val (cloudSave, cloudRecords) = cloudResult.getOrThrow()
        if (cloudSave != null) {
          val (mergedProgress, mergedRecords) =
            repository.applyCloudState(currentUserId, cloudSave, cloudRecords)
          firestoreSync.syncFullProgress(currentUserId, mergedProgress, mergedRecords)
        } else {
          val (localProgress, localRecords) = repository.getSnapshot()
          val initialName =
            if (
              localProgress.displayName == "Lukrowy Pączek" &&
                defaultDisplayName.isNotBlank()
            ) {
              defaultDisplayName.take(40)
            } else {
              localProgress.displayName
            }
          if (initialName != localProgress.displayName) {
            repository.updateControlSettings(displayName = initialName)
          }
          repository.setLastSyncedUid(currentUserId)
          val updatedSnapshot = repository.getSnapshot()
          firestoreSync.syncFullProgress(
            currentUserId,
            updatedSnapshot.first,
            updatedSnapshot.second,
          )
        }
      }
    } finally {
      _isSyncing.value = false
    }
  }

  fun syncNow(showFeedback: Boolean = true) {
    viewModelScope.launch {
      _isSyncing.value = true
      try {
        val (snapProgress, snapRecords) = repository.getSnapshot()
        val res = firestoreSync.syncFullProgress(currentUserId, snapProgress, snapRecords)
        if (showFeedback) {
          _toastMessage.value =
            if (res.isSuccess) "Zapisano postępy i wynik w chmurze Firebase!"
            else "Brak połączenia z chmurą — dane zapisane lokalnie."
        }
      } finally {
        _isSyncing.value = false
      }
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
      val (snapProgress, snapRecords) = repository.getSnapshot()
      firestoreSync.syncFullProgress(currentUserId, snapProgress, snapRecords)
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
        val (snapProgress, snapRecords) = repository.getSnapshot()
        firestoreSync.syncFullProgress(currentUserId, snapProgress, snapRecords)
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
        val (snapProgress, snapRecords) = repository.getSnapshot()
        firestoreSync.syncFullProgress(currentUserId, snapProgress, snapRecords)
      } else {
        soundEngine.play(SoundEffect.HURT)
        _toastMessage.value = "Potrzebujesz $cost monet, aby ulepszyć!"
      }
    }
  }

  fun toggleSound() {
    viewModelScope.launch {
      repository.toggleSound()
      val updated = repository.getSnapshot().first
      firestoreSync.updatePreferences(
        userId = currentUserId,
        displayName = updated.displayName,
        soundEnabled = updated.soundEnabled,
        leftHandedControls = updated.leftHandedControls,
        tapToJump = updated.tapToJump,
      )
    }
  }

  fun setLeftHandedControls(enabled: Boolean) {
    soundEngine.play(SoundEffect.CLICK)
    viewModelScope.launch {
      repository.updateControlSettings(leftHandedControls = enabled)
      val updated = repository.getSnapshot().first
      firestoreSync.updatePreferences(
        userId = currentUserId,
        displayName = updated.displayName,
        soundEnabled = updated.soundEnabled,
        leftHandedControls = updated.leftHandedControls,
        tapToJump = updated.tapToJump,
      )
    }
  }

  fun setTapToJump(enabled: Boolean) {
    soundEngine.play(SoundEffect.CLICK)
    viewModelScope.launch {
      repository.updateControlSettings(tapToJump = enabled)
      val updated = repository.getSnapshot().first
      firestoreSync.updatePreferences(
        userId = currentUserId,
        displayName = updated.displayName,
        soundEnabled = updated.soundEnabled,
        leftHandedControls = updated.leftHandedControls,
        tapToJump = updated.tapToJump,
      )
    }
  }

  fun updateDisplayName(newName: String) {
    val cleaned = newName.trim().take(30)
    if (cleaned.length < 2) {
      _toastMessage.value = "Nick musi mieć co najmniej 2 znaki."
      return
    }
    soundEngine.play(SoundEffect.CLICK)
    viewModelScope.launch {
      repository.updateControlSettings(displayName = cleaned)
      val (snapProgress, snapRecords) = repository.getSnapshot()
      val res = firestoreSync.syncFullProgress(currentUserId, snapProgress, snapRecords)
      _toastMessage.value =
        if (res.isSuccess) "Zmieniono nick w rankingu na: $cleaned"
        else "Zapisano nick lokalnie (synchronizacja po połączeniu)."
    }
  }

  fun clearToast() {
    _toastMessage.value = null
  }
}
