package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.model.DonutSkin
import com.example.model.LeaderboardEntry
import com.example.model.LevelRecord
import com.example.model.LevelRecordDoc
import com.example.model.PlayerProgress
import com.example.model.UserSaveDoc
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
  CREATE("create"),
  UPDATE("update"),
  DELETE("delete"),
  LIST("list"),
  GET("get"),
  WRITE("write"),
}

fun handleFirestoreError(
  exception: Throwable,
  operationType: OperationType,
  path: String?,
): String {
  val causes = generateSequence(exception) { it.cause }
  val rootError =
    causes.firstOrNull { it is FirebaseFirestoreException }
      ?: causes.firstOrNull { it !is CancellationException }
      ?: exception

  val auth = Firebase.auth
  val currentUser = auth.currentUser

  val providerInfoList =
    currentUser?.providerData?.map { provider ->
      JSONObject().apply {
        put("providerId", provider.providerId)
        put("email", provider.email)
      }
    } ?: emptyList()

  val authInfoJson =
    JSONObject().apply {
      put("userId", currentUser?.uid)
      put("email", currentUser?.email)
      put("emailVerified", currentUser?.isEmailVerified)
      put("tenantId", currentUser?.tenantId)
      put("providerInfo", JSONArray(providerInfoList))
    }

  val errorInfoJson =
    JSONObject().apply {
      put("error", rootError.message ?: rootError.toString())
      put("operationType", operationType.value)
      put("path", path)
      put("authInfo", authInfoJson)
    }

  val jsonString = errorInfoJson.toString()
  Log.e("FirestoreError", "Firestore Error: $jsonString")
  return jsonString
}

class FirestoreSyncRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(
    context: Context
  ) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String {
    val uid = auth.currentUser?.uid
    if (uid.isNullOrBlank()) {
      throw IllegalStateException("Użytkownik musi być zalogowany przez Google.")
    }
    return uid
  }

  fun observeLeaderboard(): Flow<List<LeaderboardEntry>> = flow {
    val uid = requireUserId()
    val path = "leaderboard"
    emitAll(
      db.collection(path)
        .whereEqualTo("visibility", "public")
        .limit(200)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            LeaderboardEntry::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun fetchCloudState(userId: String): Result<Pair<UserSaveDoc?, List<LevelRecordDoc>>> {
    val userPath = "users/$userId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Niezgodny identyfikator użytkownika." }

      val userSnap = db.collection("users").document(uid).get().await()
      val userSave =
        if (userSnap.exists()) {
          userSnap.toObject(
            UserSaveDoc::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
        } else {
          null
        }

      val recordsSnap = db.collection("users").document(uid).collection("levelRecords").get().await()
      val records =
        recordsSnap.toObjects(
          LevelRecordDoc::class.java,
          DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
        )

      Result.success(userSave to records)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, userPath)
      Result.failure(e)
    }
  }

  suspend fun syncFullProgress(
    userId: String,
    progress: PlayerProgress,
    records: Map<Int, LevelRecord>,
  ): Result<Unit> {
    var currentPath = "users/$userId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Niezgodny identyfikator użytkownika." }

      val sanitizedName = progress.displayName.trim().take(40).ifBlank { "Lukrowy Pączek" }
      val skinsList =
        progress.unlockedSkins
          .map { it.trim() }
          .filter { it.isNotEmpty() }
          .distinct()
          .ifEmpty { listOf(DonutSkin.STRAWBERRY.id) }
          .take(20)
      val equippedSkin = progress.equippedSkinId.trim().take(30).ifBlank { DonutSkin.STRAWBERRY.id }

      // 1. Save /users/{uid}
      val userRef = db.collection("users").document(uid)
      val existingUserSnap = userRef.get().await()
      if (!existingUserSnap.exists()) {
        val createPayload =
          mapOf(
            "userId" to uid,
            "displayName" to sanitizedName,
            "coins" to progress.coins.coerceIn(0, 100_000_000),
            "bestEndlessScore" to progress.bestEndlessScore.coerceIn(0, 10_000_000),
            "bestEndlessDistance" to progress.bestEndlessDistance.coerceIn(0, 1_000_000),
            "totalCoinsCollected" to progress.totalCoinsCollected.coerceIn(0, 100_000_000),
            "highestUnlockedLevel" to progress.highestUnlockedLevel.coerceIn(1, 5),
            "unlockedSkins" to skinsList,
            "equippedSkinId" to equippedSkin,
            "jumpLevel" to progress.jumpLevel.coerceIn(0, 5),
            "doubleJumpLevel" to progress.doubleJumpLevel.coerceIn(0, 5),
            "magnetLevel" to progress.magnetLevel.coerceIn(0, 5),
            "heartLevel" to progress.heartLevel.coerceIn(0, 5),
            "coinMultiplierLevel" to progress.coinMultiplierLevel.coerceIn(0, 5),
            "soundEnabled" to progress.soundEnabled,
            "leftHandedControls" to progress.leftHandedControls,
            "tapToJump" to progress.tapToJump,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        userRef.set(createPayload).await()
      } else {
        val updatePayload =
          mapOf(
            "displayName" to sanitizedName,
            "coins" to progress.coins.coerceIn(0, 100_000_000),
            "bestEndlessScore" to progress.bestEndlessScore.coerceIn(0, 10_000_000),
            "bestEndlessDistance" to progress.bestEndlessDistance.coerceIn(0, 1_000_000),
            "totalCoinsCollected" to progress.totalCoinsCollected.coerceIn(0, 100_000_000),
            "highestUnlockedLevel" to progress.highestUnlockedLevel.coerceIn(1, 5),
            "unlockedSkins" to skinsList,
            "equippedSkinId" to equippedSkin,
            "jumpLevel" to progress.jumpLevel.coerceIn(0, 5),
            "doubleJumpLevel" to progress.doubleJumpLevel.coerceIn(0, 5),
            "magnetLevel" to progress.magnetLevel.coerceIn(0, 5),
            "heartLevel" to progress.heartLevel.coerceIn(0, 5),
            "coinMultiplierLevel" to progress.coinMultiplierLevel.coerceIn(0, 5),
            "soundEnabled" to progress.soundEnabled,
            "leftHandedControls" to progress.leftHandedControls,
            "tapToJump" to progress.tapToJump,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        userRef.update(updatePayload).await()
      }

      // 2. Save /users/{uid}/levelRecords/{levelId}
      for ((lvlId, rec) in records) {
        if (lvlId !in 1..5) continue
        val recPath = "users/$uid/levelRecords/$lvlId"
        currentPath = recPath
        val recRef = userRef.collection("levelRecords").document(lvlId.toString())
        val recSnap = recRef.get().await()
        if (!recSnap.exists()) {
          recRef
            .set(
              mapOf(
                "userId" to uid,
                "levelId" to lvlId,
                "completed" to rec.completed,
                "stars" to rec.stars.coerceIn(0, 3),
                "bestScore" to rec.bestScore.coerceIn(0, 10_000_000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              )
            )
            .await()
        } else {
          recRef
            .update(
              mapOf(
                "completed" to rec.completed,
                "stars" to rec.stars.coerceIn(0, 3),
                "bestScore" to rec.bestScore.coerceIn(0, 10_000_000),
                "updatedAt" to FieldValue.serverTimestamp(),
              )
            )
            .await()
        }
      }

      // 3. Save /leaderboard/{uid}
      currentPath = "leaderboard/$uid"
      val totalStars = records.values.sumOf { it.stars.coerceIn(0, 3) }.coerceIn(0, 15)
      val bestCampaignScore = records.values.maxOfOrNull { it.bestScore } ?: 0
      val overallBestScore =
        maxOf(progress.bestEndlessScore, bestCampaignScore).coerceIn(0, 10_000_000)

      val lbRef = db.collection("leaderboard").document(uid)
      val lbSnap = lbRef.get().await()
      if (!lbSnap.exists()) {
        lbRef
          .set(
            mapOf(
              "userId" to uid,
              "displayName" to sanitizedName,
              "skinId" to equippedSkin,
              "bestScore" to overallBestScore,
              "bestDistance" to progress.bestEndlessDistance.coerceIn(0, 1_000_000),
              "totalStars" to totalStars,
              "totalCoins" to progress.totalCoinsCollected.coerceIn(0, 100_000_000),
              "visibility" to "public",
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        lbRef
          .update(
            mapOf(
              "displayName" to sanitizedName,
              "skinId" to equippedSkin,
              "bestScore" to overallBestScore,
              "bestDistance" to progress.bestEndlessDistance.coerceIn(0, 1_000_000),
              "totalStars" to totalStars,
              "totalCoins" to progress.totalCoinsCollected.coerceIn(0, 100_000_000),
              "visibility" to "public",
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, currentPath)
      Result.failure(e)
    }
  }

  suspend fun updatePreferences(
    userId: String,
    displayName: String,
    soundEnabled: Boolean,
    leftHandedControls: Boolean,
    tapToJump: Boolean,
  ): Result<Unit> {
    val path = "users/$userId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Niezgodny identyfikator użytkownika." }
      val sanitizedName = displayName.trim().take(40).ifBlank { "Lukrowy Pączek" }

      val userRef = db.collection("users").document(uid)
      val snap = userRef.get().await()
      if (snap.exists()) {
        userRef
          .update(
            mapOf(
              "displayName" to sanitizedName,
              "soundEnabled" to soundEnabled,
              "leftHandedControls" to leftHandedControls,
              "tapToJump" to tapToJump,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }

      val lbRef = db.collection("leaderboard").document(uid)
      val lbSnap = lbRef.get().await()
      if (lbSnap.exists()) {
        lbRef
          .update(
            mapOf(
              "displayName" to sanitizedName,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }
}
