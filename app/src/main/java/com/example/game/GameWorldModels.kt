package com.example.game

import androidx.compose.ui.graphics.Color

const val PIXELS_PER_METER = 16f
const val ABYSS_Y = 600f

enum class CloudType {
  NORMAL,
  BOUNCY,
  MOVING_H,
  MOVING_V,
  CRUMBLING,
  GOAL,
}

enum class MysteryReward {
  COINS_BURST,
  SHIELD,
  MAGNET,
  HEART,
}

enum class EnemyType {
  GRUMPY_CROISSANT,
  STORM_CLOUD,
  FLYING_PRETZEL,
}

enum class PowerUpType {
  SHIELD,
  MAGNET,
  HEART,
}

enum class GamePhase {
  PLAYING,
  PAUSED,
  VICTORY,
  GAME_OVER,
}

data class CloudPlatform(
  val id: Int,
  var x: Float,
  var y: Float,
  val baseX: Float = x,
  val baseY: Float = y,
  val width: Float,
  val height: Float = 30f,
  val type: CloudType = CloudType.NORMAL,
  val moveRange: Float = 0f,
  val moveSpeed: Float = 1.6f,
  val phase: Float = 0f,
  var prevX: Float = x,
  var prevY: Float = y,
  var isCrumbling: Boolean = false,
  var crumbleTimer: Float = 0f,
  var isGone: Boolean = false,
  var respawnTimer: Float = 0f,
  var bounceAnim: Float = 0f,
  val hasSpike: Boolean = false,
  val spikeOffsetX: Float = 0f,
)

data class MysteryBlock(
  val id: Int,
  val x: Float,
  val y: Float,
  val size: Float = 38f,
  var isHit: Boolean = false,
  var bounceOffset: Float = 0f,
  val reward: MysteryReward = MysteryReward.COINS_BURST,
)

data class CoinEntity(
  val id: Int,
  var x: Float,
  var y: Float,
  val radius: Float = 13f,
  var collected: Boolean = false,
  val value: Int = 1,
  var spinPhase: Float = 0f,
  val dynamic: Boolean = false,
  var vx: Float = 0f,
  var vy: Float = 0f,
  var life: Float = 0f,
)

data class EnemyEntity(
  val id: Int,
  var x: Float,
  var y: Float,
  val width: Float,
  val height: Float,
  val type: EnemyType,
  val minX: Float,
  val maxX: Float,
  val baseY: Float,
  var vx: Float,
  var phase: Float = 0f,
  var squashed: Boolean = false,
  var squashTimer: Float = 0f,
)

data class PowerUpEntity(
  val id: Int,
  var x: Float,
  var y: Float,
  var vx: Float = 0f,
  var vy: Float = -180f,
  val type: PowerUpType,
  var collected: Boolean = false,
  var bobPhase: Float = 0f,
)

data class Particle(
  var x: Float,
  var y: Float,
  var vx: Float,
  var vy: Float,
  val size: Float,
  val color: Color,
  var life: Float,
  val maxLife: Float,
  val isStar: Boolean = false,
)

data class FloatingText(
  var x: Float,
  var y: Float,
  var vy: Float = -55f,
  val text: String,
  val color: Color,
  var life: Float,
  val maxLife: Float = 0.85f,
)

data class PlayerEntity(
  var x: Float = 120f,
  var y: Float = 320f,
  var vx: Float = 0f,
  var vy: Float = 0f,
  val radius: Float = 21f,
  var facingRight: Boolean = true,
  var onGround: Boolean = false,
  var standingCloudId: Int? = null,
  var coyoteTimer: Float = 0f,
  var jumpBufferTimer: Float = 0f,
  var airJumpsRemaining: Int = 1,
  var invulnerableTimer: Float = 0f,
  var shieldActive: Boolean = false,
  var magnetTimer: Float = 0f,
  var scaleX: Float = 1f,
  var scaleY: Float = 1f,
  var tiltAngle: Float = 0f,
)

data class HudSnapshot(
  val phase: GamePhase = GamePhase.PLAYING,
  val hearts: Int = 3,
  val maxHearts: Int = 3,
  val coinsCollected: Int = 0,
  val score: Int = 0,
  val distanceMeters: Int = 0,
  val targetMeters: Int = 180,
  val isEndless: Boolean = false,
  val shieldActive: Boolean = false,
  val magnetSecondsLeft: Int = 0,
  val starsEarned: Int = 0,
  val completionBonusCoins: Int = 0,
)

data class RunSummary(
  val levelId: Int,
  val completed: Boolean,
  val coinsEarned: Int,
  val score: Int,
  val distanceMeters: Int,
  val stars: Int,
)
