package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.audio.ArcadeSoundEngine
import com.example.audio.SoundEffect
import com.example.model.GameCatalog
import com.example.model.PlayerProgress
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

class GameEngine(
  val levelId: Int,
  private val progress: PlayerProgress,
  private val soundEngine: ArcadeSoundEngine,
  private val onHaptic: (strong: Boolean) -> Unit,
  private val onRunFinished: (RunSummary) -> Unit,
) {
  private val isEndless = levelId == 0
  private val levelDef = GameCatalog.getLevel(levelId)
  private val generator = LevelGenerator(levelId)

  val clouds = mutableListOf<CloudPlatform>()
  val blocks = mutableListOf<MysteryBlock>()
  val coins = mutableListOf<CoinEntity>()
  val enemies = mutableListOf<EnemyEntity>()
  val powerUps = mutableListOf<PowerUpEntity>()
  val particles = mutableListOf<Particle>()
  val floatingTexts = mutableListOf<FloatingText>()

  val player =
    PlayerEntity(
      x = 110f,
      y = 330f,
      airJumpsRemaining = if (progress.doubleJumpLevel > 0) 1 else 0,
    )

  var phase: GamePhase = GamePhase.PLAYING
    private set

  var cameraX: Float = 0f
    private set

  var cameraYOffset: Float = 0f
    private set

  var worldTime: Float = 0f
    private set

  var hearts: Int = progress.maxHearts
    private set

  val maxHearts: Int = progress.maxHearts
  var coinsCollected: Int = 0
    private set

  var score: Int = 0
    private set

  var maxDistanceMeters: Int = 0
    private set

  private var completionBonusCoins: Int = 0
  private var starsEarned: Int = 0
  private var finishedDispatched = false
  private var dynamicIdSeed = 500_000
  private var stompCombo: Int = 0
  private var stompComboTimer: Float = 0f

  var moveLeftHeld: Boolean = false
  var moveRightHeld: Boolean = false
  var jumpHeld: Boolean = false

  private val baseGravity = 1320f
  private val jumpVelocity = -575f * (1f + progress.jumpLevel * 0.06f)
  private val doubleJumpVelocity =
    -505f * (0.85f + (progress.doubleJumpLevel - 1).coerceAtLeast(0) * 0.06f)
  private val maxSpeedX = 248f
  private val magnetRadius =
    if (progress.magnetLevel > 0) 48f + progress.magnetLevel * 22f else 0f

  init {
    generator.generateInitial(clouds, blocks, coins, enemies)
  }

  fun onJumpPressed() {
    if (phase != GamePhase.PLAYING) return
    jumpHeld = true
    player.jumpBufferTimer = 0.13f

    if (player.onGround || player.coyoteTimer > 0f) {
      executeGroundJump()
    } else if (progress.doubleJumpLevel > 0 && player.airJumpsRemaining > 0) {
      executeDoubleJump()
    }
  }

  fun onJumpReleased() {
    jumpHeld = false
    if (player.vy < -210f) {
      player.vy *= 0.56f
    }
  }

  fun togglePause() {
    moveLeftHeld = false
    moveRightHeld = false
    jumpHeld = false
    phase =
      when (phase) {
        GamePhase.PLAYING -> GamePhase.PAUSED
        GamePhase.PAUSED -> GamePhase.PLAYING
        else -> phase
      }
  }

  fun pauseIfPlaying() {
    if (phase == GamePhase.PLAYING) {
      moveLeftHeld = false
      moveRightHeld = false
      jumpHeld = false
      phase = GamePhase.PAUSED
    }
  }

  fun update(rawDt: Float, visibleWorldWidth: Float) {
    if (phase != GamePhase.PLAYING) return
    val dt = rawDt.coerceIn(0.001f, 0.032f)
    worldTime += dt
    if (stompComboTimer > 0f) {
      stompComboTimer = (stompComboTimer - dt).coerceAtLeast(0f)
      if (stompComboTimer == 0f) stompCombo = 0
    }

    generator.extendWorldUpTo(cameraX + visibleWorldWidth + 900f, clouds, blocks, coins, enemies)

    updateClouds(dt)
    updateBlocks(dt)
    updatePlayer(dt)
    updateCoins(dt)
    updatePowerUps(dt)
    updateEnemies(dt)
    updateParticlesAndTexts(dt)

    val targetCamX = (player.x - visibleWorldWidth * 0.30f).coerceAtLeast(0f)
    cameraX += (targetCamX - cameraX) * (1f - kotlin.math.exp(-8f * dt))

    val targetCamY = ((player.y - 290f) * 0.45f).coerceIn(-120f, 35f)
    cameraYOffset += (targetCamY - cameraYOffset) * (1f - kotlin.math.exp(-6f * dt))

    val currentMeters = ((player.x - 110f).coerceAtLeast(0f) / PIXELS_PER_METER).toInt()
    if (currentMeters > maxDistanceMeters) {
      score += (currentMeters - maxDistanceMeters) * 2
      maxDistanceMeters = currentMeters
    }

    if (!isEndless && player.x >= generator.goalX + 115f) {
      triggerVictory()
    }

    if (isEndless) {
      val cutoff = cameraX - 500f
      clouds.removeAll { it.x + it.width < cutoff }
      blocks.removeAll { it.x + it.size < cutoff }
      coins.removeAll { it.collected || it.x < cutoff }
      enemies.removeAll { it.x + it.width < cutoff }
      powerUps.removeAll { it.collected || it.x < cutoff }
    }
  }

  private fun updateClouds(dt: Float) {
    for (cloud in clouds) {
      cloud.prevX = cloud.x
      cloud.prevY = cloud.y

      if (cloud.bounceAnim > 0f) {
        cloud.bounceAnim = (cloud.bounceAnim - dt * 4f).coerceAtLeast(0f)
      }

      when (cloud.type) {
        CloudType.MOVING_H -> {
          cloud.x =
            cloud.baseX + sin(worldTime * cloud.moveSpeed + cloud.phase) * cloud.moveRange
        }
        CloudType.MOVING_V -> {
          cloud.y =
            cloud.baseY + sin(worldTime * cloud.moveSpeed + cloud.phase) * cloud.moveRange
        }
        CloudType.CRUMBLING -> {
          if (cloud.isGone) {
            cloud.respawnTimer -= dt
            if (cloud.respawnTimer <= 0f) {
              cloud.isGone = false
              cloud.isCrumbling = false
              cloud.crumbleTimer = 0f
            }
          } else if (cloud.isCrumbling) {
            cloud.crumbleTimer -= dt
            if (cloud.crumbleTimer <= 0f) {
              cloud.isGone = true
              cloud.respawnTimer = 3.0f
              spawnBurst(cloud.x + cloud.width * 0.5f, cloud.y + 10f, Color.White, 10)
            }
          }
        }
        else -> Unit
      }
    }
  }

  private fun updateBlocks(dt: Float) {
    for (block in blocks) {
      if (block.bounceOffset < 0f) {
        block.bounceOffset = (block.bounceOffset + dt * 95f).coerceAtMost(0f)
      }
    }
  }

  private fun updatePlayer(dt: Float) {
    if (player.coyoteTimer > 0f) player.coyoteTimer -= dt
    if (player.jumpBufferTimer > 0f) player.jumpBufferTimer -= dt
    if (player.invulnerableTimer > 0f) player.invulnerableTimer -= dt
    if (player.magnetTimer > 0f) player.magnetTimer -= dt

    player.scaleX += (1f - player.scaleX) * (1f - kotlin.math.exp(-14f * dt))
    player.scaleY += (1f - player.scaleY) * (1f - kotlin.math.exp(-14f * dt))

    val standingId = player.standingCloudId
    if (player.onGround && standingId != null) {
      val cloud = clouds.firstOrNull { it.id == standingId && !it.isGone }
      if (cloud != null) {
        player.x += (cloud.x - cloud.prevX)
        player.y += (cloud.y - cloud.prevY)
      }
    }

    val inputDir = (if (moveRightHeld) 1f else 0f) - (if (moveLeftHeld) 1f else 0f)
    if (inputDir != 0f) {
      player.facingRight = inputDir > 0f
      val accel = if (player.onGround) 1900f else 1350f
      player.vx = (player.vx + inputDir * accel * dt).coerceIn(-maxSpeedX, maxSpeedX)
    } else {
      val friction = if (player.onGround) 1700f else 520f
      if (abs(player.vx) <= friction * dt) {
        player.vx = 0f
      } else {
        player.vx -= kotlin.math.sign(player.vx) * friction * dt
      }
    }

    val prevY = player.y
    val prevBottom = prevY + player.radius
    val prevTop = prevY - player.radius

    player.vy = (player.vy + baseGravity * dt).coerceAtMost(760f)
    player.x = (player.x + player.vx * dt).coerceAtLeast(player.radius + 8f)
    player.y += player.vy * dt
    player.tiltAngle = (player.vx / maxSpeedX) * 12f

    val wasOnGround = player.onGround
    player.onGround = false
    player.standingCloudId = null

    val currBottom = player.y + player.radius
    val currTop = player.y - player.radius

    for (block in blocks) {
      val overlapX =
        player.x + player.radius * 0.72f > block.x &&
          player.x - player.radius * 0.72f < block.x + block.size
      if (!overlapX) continue

      if (
        player.vy < 0f &&
          prevTop >= block.y + block.size - 10f &&
          currTop <= block.y + block.size
      ) {
        player.y = block.y + block.size + player.radius
        player.vy = 120f
        bonkMysteryBlock(block)
      } else if (
        player.vy >= 0f && prevBottom <= block.y + 10f && currBottom >= block.y
      ) {
        player.y = block.y - player.radius
        player.vy = 0f
        player.onGround = true
        player.coyoteTimer = 0.11f
        player.airJumpsRemaining = if (progress.doubleJumpLevel > 0) 1 else 0
      }
    }

    if (player.vy >= 0f && !player.onGround) {
      for (cloud in clouds) {
        if (cloud.isGone) continue
        val halfFoot = player.radius * 0.65f
        val withinX =
          player.x + halfFoot > cloud.x + 4f && player.x - halfFoot < cloud.x + cloud.width - 4f
        if (withinX && prevBottom <= cloud.y + 12f && currBottom >= cloud.y) {
          player.y = cloud.y - player.radius
          if (cloud.type == CloudType.BOUNCY) {
            player.vy = -805f * (1f + progress.jumpLevel * 0.045f)
            player.onGround = false
            player.airJumpsRemaining = if (progress.doubleJumpLevel > 0) 1 else 0
            player.scaleX = 0.78f
            player.scaleY = 1.28f
            cloud.bounceAnim = 1f
            soundEngine.play(SoundEffect.BOUNCE)
            onHaptic(false)
            spawnBurst(player.x, cloud.y, Color(0xFFFF80AB), 10)
          } else {
            if (!wasOnGround && player.vy > 180f) {
              player.scaleX = 1.22f
              player.scaleY = 0.80f
              spawnBurst(player.x, cloud.y, Color.White, 5)
            }
            player.vy = 0f
            player.onGround = true
            player.standingCloudId = cloud.id
            player.coyoteTimer = 0.11f
            player.airJumpsRemaining = if (progress.doubleJumpLevel > 0) 1 else 0
            if (cloud.type == CloudType.CRUMBLING && !cloud.isCrumbling) {
              cloud.isCrumbling = true
              cloud.crumbleTimer = 0.65f
            }
          }
          break
        }
      }
    }

    if (player.onGround && player.jumpBufferTimer > 0f) {
      executeGroundJump()
    }

    for (cloud in clouds) {
      if (!cloud.hasSpike || cloud.isGone) continue
      val spikeCenterX = cloud.x + cloud.spikeOffsetX
      val spikeTopY = cloud.y - 18f
      if (
        abs(player.x - spikeCenterX) < 16f &&
          player.y + player.radius * 0.8f > spikeTopY &&
          player.y - player.radius * 0.5f < cloud.y
      ) {
        damagePlayer(knockUp = true)
      }
    }

    if (player.y > ABYSS_Y) {
      if (hearts > 1) {
        hearts -= 1
        soundEngine.play(SoundEffect.HURT)
        onHaptic(true)
        respawnOnNearestSafeCloud()
      } else {
        hearts = 0
        triggerGameOver()
      }
    }
  }

  private fun executeGroundJump() {
    player.vy = jumpVelocity
    player.onGround = false
    player.standingCloudId = null
    player.coyoteTimer = 0f
    player.jumpBufferTimer = 0f
    player.scaleX = 0.80f
    player.scaleY = 1.24f
    soundEngine.play(SoundEffect.JUMP)
    onHaptic(false)
    spawnBurst(player.x, player.y + player.radius, Color.White, 6)
  }

  private fun executeDoubleJump() {
    player.vy = doubleJumpVelocity
    player.airJumpsRemaining -= 1
    player.jumpBufferTimer = 0f
    player.scaleX = 0.78f
    player.scaleY = 1.25f
    soundEngine.play(SoundEffect.DOUBLE_JUMP)
    onHaptic(false)
    spawnBurst(player.x, player.y + player.radius, Color(0xFFFFD12E), 9, isStar = true)
  }

  private fun bonkMysteryBlock(block: MysteryBlock) {
    block.bounceOffset = -12f
    if (block.isHit) {
      soundEngine.play(SoundEffect.CLICK)
      return
    }
    block.isHit = true
    soundEngine.play(SoundEffect.BLOCK_HIT)
    onHaptic(false)
    spawnBurst(block.x + block.size * 0.5f, block.y, Color(0xFFFFD12E), 10, isStar = true)

    when (block.reward) {
      MysteryReward.COINS_BURST -> {
        for (i in -1..1) {
          coins +=
            CoinEntity(
              id = ++dynamicIdSeed,
              x = block.x + block.size * 0.5f,
              y = block.y - 10f,
              value = 2,
              dynamic = true,
              vx = i * 65f,
              vy = -260f - abs(i) * 20f,
            )
        }
        addFloatingText(block.x + 18f, block.y - 14f, "+MONETY!", Color(0xFFFFD12E))
      }
      MysteryReward.SHIELD -> {
        powerUps +=
          PowerUpEntity(
            id = ++dynamicIdSeed,
            x = block.x + block.size * 0.5f,
            y = block.y - 14f,
            vx = 45f,
            vy = -210f,
            type = PowerUpType.SHIELD,
          )
      }
      MysteryReward.MAGNET -> {
        powerUps +=
          PowerUpEntity(
            id = ++dynamicIdSeed,
            x = block.x + block.size * 0.5f,
            y = block.y - 14f,
            vx = 45f,
            vy = -210f,
            type = PowerUpType.MAGNET,
          )
      }
      MysteryReward.HEART -> {
        powerUps +=
          PowerUpEntity(
            id = ++dynamicIdSeed,
            x = block.x + block.size * 0.5f,
            y = block.y - 14f,
            vx = 40f,
            vy = -210f,
            type = PowerUpType.HEART,
          )
      }
    }
  }

  private fun updateCoins(dt: Float) {
    val activeMagnet =
      if (player.magnetTimer > 0f) maxOf(magnetRadius, 185f) else magnetRadius

    for (coin in coins) {
      if (coin.collected) continue
      coin.spinPhase += dt * 5.2f

      if (coin.dynamic) {
        coin.vy += 680f * dt
        coin.x += coin.vx * dt
        coin.y += coin.vy * dt
        coin.life += dt
      }

      val dx = player.x - coin.x
      val dy = player.y - coin.y
      val dist = hypot(dx, dy)

      if (activeMagnet > 0f && dist < activeMagnet && dist > 1f) {
        val pull = 360f * dt
        coin.x += (dx / dist) * pull
        coin.y += (dy / dist) * pull
      }

      if (dist < player.radius + coin.radius + 3f) {
        coin.collected = true
        val bonusDouble =
          progress.coinMultiplierLevel > 0 &&
            Random.nextFloat() < (progress.coinMultiplierLevel * 0.18f)
        val amount = if (bonusDouble) coin.value * 2 else coin.value
        coinsCollected += amount
        score += amount * 15
        soundEngine.play(SoundEffect.COIN)
        spawnBurst(coin.x, coin.y, Color(0xFFFFD12E), 7, isStar = true)
        addFloatingText(
          coin.x,
          coin.y - 10f,
          if (amount > 1) "+$amount!" else "+1",
          Color(0xFFFFD12E),
        )
      }
    }
  }

  private fun updatePowerUps(dt: Float) {
    for (pu in powerUps) {
      if (pu.collected) continue
      pu.bobPhase += dt * 4f
      pu.vy = (pu.vy + 540f * dt).coerceAtMost(240f)
      pu.x += pu.vx * dt
      pu.y += pu.vy * dt

      for (cloud in clouds) {
        if (cloud.isGone) continue
        if (
          pu.vy >= 0f &&
            pu.x > cloud.x &&
            pu.x < cloud.x + cloud.width &&
            pu.y + 14f >= cloud.y &&
            pu.y + 14f <= cloud.y + 16f
        ) {
          pu.y = cloud.y - 14f
          pu.vy = 0f
          pu.vx *= 0.9f
        }
      }

      if (hypot(player.x - pu.x, player.y - pu.y) < player.radius + 18f) {
        pu.collected = true
        soundEngine.play(SoundEffect.POWER_UP)
        onHaptic(false)
        when (pu.type) {
          PowerUpType.SHIELD -> {
            player.shieldActive = true
            addFloatingText(pu.x, pu.y - 12f, "TARCZA!", Color(0xFF38BDF8))
          }
          PowerUpType.MAGNET -> {
            player.magnetTimer = 9.0f
            addFloatingText(pu.x, pu.y - 12f, "MAGNES!", Color(0xFFFF4D8D))
          }
          PowerUpType.HEART -> {
            if (hearts < maxHearts) {
              hearts += 1
              addFloatingText(pu.x, pu.y - 12f, "+1 SERCE!", Color(0xFFEF4444))
            } else {
              coinsCollected += 10
              addFloatingText(pu.x, pu.y - 12f, "+10 MONET!", Color(0xFFFFD12E))
            }
          }
        }
        spawnBurst(pu.x, pu.y, Color.White, 12, isStar = true)
      }
    }
  }

  private fun updateEnemies(dt: Float) {
    for (enemy in enemies) {
      if (enemy.squashed) {
        enemy.squashTimer -= dt
        continue
      }

      when (enemy.type) {
        EnemyType.GRUMPY_CROISSANT -> {
          enemy.x += enemy.vx * dt
          if (enemy.x <= enemy.minX) {
            enemy.x = enemy.minX
            enemy.vx = abs(enemy.vx)
          } else if (enemy.x >= enemy.maxX) {
            enemy.x = enemy.maxX
            enemy.vx = -abs(enemy.vx)
          }
        }
        EnemyType.STORM_CLOUD -> {
          enemy.phase += dt * 2.1f
          enemy.x += enemy.vx * dt
          if (enemy.x <= enemy.minX) {
            enemy.x = enemy.minX
            enemy.vx = abs(enemy.vx)
          } else if (enemy.x >= enemy.maxX) {
            enemy.x = enemy.maxX
            enemy.vx = -abs(enemy.vx)
          }
          enemy.y = enemy.baseY + sin(enemy.phase) * 14f
        }
        EnemyType.FLYING_PRETZEL -> {
          enemy.phase += dt * 3.0f
          enemy.x += enemy.vx * dt
          if (enemy.x <= enemy.minX) {
            enemy.x = enemy.minX
            enemy.vx = abs(enemy.vx)
          } else if (enemy.x >= enemy.maxX) {
            enemy.x = enemy.maxX
            enemy.vx = -abs(enemy.vx)
          }
          enemy.y = enemy.baseY + sin(enemy.phase) * 24f
        }
      }

      val ex = enemy.x + enemy.width * 0.5f
      val ey = enemy.y + enemy.height * 0.5f
      val dx = abs(player.x - ex)
      val dy = player.y - ey

      if (
        dx < enemy.width * 0.5f + player.radius * 0.72f &&
          abs(dy) < enemy.height * 0.5f + player.radius * 0.72f
      ) {
        val canStomp =
          enemy.type != EnemyType.STORM_CLOUD &&
            player.vy > 20f &&
            player.y < enemy.y + enemy.height * 0.35f

        if (canStomp) {
          enemy.squashed = true
          enemy.squashTimer = 0.45f
          player.vy = -440f
          player.airJumpsRemaining = if (progress.doubleJumpLevel > 0) 1 else 0
          player.scaleX = 1.25f
          player.scaleY = 0.78f
          stompCombo = (stompCombo + 1).coerceAtMost(5)
          stompComboTimer = 2.4f
          val coinReward = 5 + (stompCombo - 1) * 2
          coinsCollected += coinReward
          score += 120 * stompCombo
          soundEngine.play(SoundEffect.STOMP)
          onHaptic(false)
          spawnBurst(ex, ey, Color(0xFFFFA726), 12 + stompCombo * 2)
          val label =
            if (stompCombo > 1) "+$coinReward COMBO x$stompCombo!" else "+$coinReward SKOK!"
          addFloatingText(ex, enemy.y - 10f, label, Color(0xFFFFD12E))
        } else {
          damagePlayer(knockUp = true)
        }
      }
    }
    enemies.removeAll { it.squashed && it.squashTimer <= 0f }
  }

  private fun damagePlayer(knockUp: Boolean) {
    if (player.invulnerableTimer > 0f) return
    if (player.shieldActive) {
      player.shieldActive = false
      player.invulnerableTimer = 1.2f
      if (knockUp) player.vy = -340f
      soundEngine.play(SoundEffect.HURT)
      onHaptic(true)
      spawnBurst(player.x, player.y, Color(0xFF38BDF8), 14)
      addFloatingText(player.x, player.y - 24f, "TARCZA PĘKŁA!", Color(0xFF38BDF8))
      return
    }

    hearts -= 1
    player.invulnerableTimer = 1.4f + progress.heartLevel * 0.2f
    if (knockUp) player.vy = -380f
    soundEngine.play(SoundEffect.HURT)
    onHaptic(true)
    spawnBurst(player.x, player.y, Color(0xFFEF4444), 12)
    addFloatingText(player.x, player.y - 24f, "-1 SERCE", Color(0xFFEF4444))

    if (hearts <= 0) {
      hearts = 0
      triggerGameOver()
    }
  }

  private fun respawnOnNearestSafeCloud() {
    val safeCloud =
      clouds
        .filter { !it.isGone && it.type != CloudType.CRUMBLING && !it.hasSpike && it.x <= player.x + 120f }
        .minByOrNull { abs(it.x + it.width * 0.5f - player.x) }
        ?: clouds.firstOrNull()

    if (safeCloud != null) {
      player.x = safeCloud.x + safeCloud.width * 0.5f
      player.y = safeCloud.y - player.radius - 28f
      player.vx = 0f
      player.vy = 0f
      player.invulnerableTimer = 1.8f
      player.airJumpsRemaining = if (progress.doubleJumpLevel > 0) 1 else 0
    }
  }

  private fun triggerVictory() {
    if (finishedDispatched) return
    finishedDispatched = true
    phase = GamePhase.VICTORY
    soundEngine.play(SoundEffect.VICTORY)
    onHaptic(false)

    val stars =
      when {
        hearts >= maxHearts && coinsCollected >= 15 -> 3
        hearts >= 2 || coinsCollected >= 12 -> 2
        else -> 1
      }
    starsEarned = stars
    completionBonusCoins = 20 + levelId * 10 + stars * 5
    val totalEarned = coinsCollected + completionBonusCoins
    score += 500 + hearts * 150

    onRunFinished(
      RunSummary(
        levelId = levelId,
        completed = true,
        coinsEarned = totalEarned,
        score = score,
        distanceMeters = maxDistanceMeters,
        stars = stars,
      )
    )
  }

  private fun triggerGameOver() {
    if (finishedDispatched) return
    finishedDispatched = true
    phase = GamePhase.GAME_OVER
    soundEngine.play(SoundEffect.GAME_OVER)
    onHaptic(true)

    onRunFinished(
      RunSummary(
        levelId = levelId,
        completed = false,
        coinsEarned = coinsCollected,
        score = score,
        distanceMeters = maxDistanceMeters,
        stars = 0,
      )
    )
  }

  private fun updateParticlesAndTexts(dt: Float) {
    for (p in particles) {
      p.life -= dt
      p.x += p.vx * dt
      p.y += p.vy * dt
      p.vy += 320f * dt
    }
    particles.removeAll { it.life <= 0f }

    for (t in floatingTexts) {
      t.life -= dt
      t.y += t.vy * dt
    }
    floatingTexts.removeAll { it.life <= 0f }
  }

  private fun spawnBurst(x: Float, y: Float, color: Color, count: Int, isStar: Boolean = false) {
    for (i in 0 until count) {
      val angle = (i.toFloat() / count) * 2f * PI.toFloat() + Random.nextFloat() * 0.4f
      val speed = 60f + Random.nextFloat() * 140f
      particles +=
        Particle(
          x = x,
          y = y,
          vx = cos(angle) * speed,
          vy = sin(angle) * speed - 40f,
          size = 4f + Random.nextFloat() * 4f,
          color = color,
          life = 0.45f,
          maxLife = 0.45f,
          isStar = isStar,
        )
    }
  }

  private fun addFloatingText(x: Float, y: Float, text: String, color: Color) {
    floatingTexts += FloatingText(x = x, y = y, text = text, color = color, life = 0.85f)
  }

  fun snapshotHud(): HudSnapshot =
    HudSnapshot(
      phase = phase,
      hearts = hearts,
      maxHearts = maxHearts,
      coinsCollected = coinsCollected,
      score = score,
      distanceMeters = maxDistanceMeters,
      targetMeters = if (isEndless) 0 else levelDef.targetDistanceMeters,
      isEndless = isEndless,
      shieldActive = player.shieldActive,
      magnetSecondsLeft = player.magnetTimer.toInt().coerceAtLeast(0),
      starsEarned = starsEarned,
      completionBonusCoins = completionBonusCoins,
    )
}
