package com.example.game

import com.example.model.GameCatalog
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

class LevelGenerator(private val levelId: Int) {
  private val isEndless = levelId == 0
  private val definition = GameCatalog.getLevel(levelId)
  private val random = Random(if (isEndless) System.currentTimeMillis() else (levelId * 7919L + 1337L))

  private var nextEntityId = 1
  private fun nextId(): Int = nextEntityId++

  var generatedUntilX: Float = 0f
    private set

  private var lastY: Float = 380f
  private var chunkIndex: Int = 0
  val goalX: Float =
    if (isEndless) Float.MAX_VALUE else definition.targetDistanceMeters * PIXELS_PER_METER

  fun generateInitial(
    clouds: MutableList<CloudPlatform>,
    blocks: MutableList<MysteryBlock>,
    coins: MutableList<CoinEntity>,
    enemies: MutableList<EnemyEntity>,
  ) {
    clouds +=
      CloudPlatform(
        id = nextId(),
        x = 20f,
        y = 380f,
        width = 270f,
        height = 34f,
        type = CloudType.NORMAL,
      )
    for (i in 0 until 3) {
      coins +=
        CoinEntity(
          id = nextId(),
          x = 175f + i * 34f,
          y = 335f,
          spinPhase = i * 0.6f,
        )
    }
    generatedUntilX = 290f
    lastY = 380f
    extendWorldUpTo(1800f, clouds, blocks, coins, enemies)
  }

  fun extendWorldUpTo(
    targetX: Float,
    clouds: MutableList<CloudPlatform>,
    blocks: MutableList<MysteryBlock>,
    coins: MutableList<CoinEntity>,
    enemies: MutableList<EnemyEntity>,
  ) {
    while (generatedUntilX < targetX) {
      if (!isEndless && generatedUntilX >= goalX - 180f) {
        if (clouds.none { it.type == CloudType.GOAL }) {
          val goalCloudY = lastY.coerceIn(260f, 390f)
          clouds +=
            CloudPlatform(
              id = nextId(),
              x = goalX - 40f,
              y = goalCloudY,
              width = 340f,
              height = 38f,
              type = CloudType.GOAL,
            )
          for (i in 0 until 5) {
            coins +=
              CoinEntity(
                id = nextId(),
                x = goalX + 10f + i * 32f,
                y = goalCloudY - 46f,
                spinPhase = i * 0.4f,
              )
          }
          generatedUntilX = goalX + 350f
        }
        break
      }

      generateNextChunk(clouds, blocks, coins, enemies)
      chunkIndex++
    }
  }

  private fun generateNextChunk(
    clouds: MutableList<CloudPlatform>,
    blocks: MutableList<MysteryBlock>,
    coins: MutableList<CoinEntity>,
    enemies: MutableList<EnemyEntity>,
  ) {
    val difficulty =
      if (isEndless) (1 + (generatedUntilX / 1200f).toInt()).coerceAtMost(5) else levelId

    val minGap = 52f
    val maxGap = (92f + difficulty * 9f).coerceAtMost(132f)
    val gap = minGap + random.nextFloat() * (maxGap - minGap)
    val startX = generatedUntilX + gap

    val pattern =
      when {
        chunkIndex % 7 == 3 -> 3
        chunkIndex % 5 == 2 && difficulty >= 2 -> 2
        chunkIndex % 4 == 1 && difficulty >= 2 -> 1
        chunkIndex % 6 == 4 && difficulty >= 3 -> 4
        else -> 0
      }

    when (pattern) {
      1 -> {
        val y = (lastY + (random.nextFloat() - 0.5f) * 90f).coerceIn(210f, 415f)
        val isVertical = difficulty >= 3 && random.nextBoolean()
        val width = (108f - difficulty * 4f).coerceAtLeast(86f)
        val range = if (isVertical) 48f else 56f
        val cloudX = if (isVertical) startX else startX + range * 0.4f
        clouds +=
          CloudPlatform(
            id = nextId(),
            x = cloudX,
            y = y,
            baseX = cloudX,
            baseY = y,
            width = width,
            type = if (isVertical) CloudType.MOVING_V else CloudType.MOVING_H,
            moveRange = range,
            moveSpeed = 1.4f + difficulty * 0.16f,
            phase = random.nextFloat() * (2f * PI.toFloat()),
          )
        addCoinArc(coins, startX - gap * 0.45f, lastY - 45f, cloudX + width * 0.5f, y - 48f, 3)

        if (difficulty >= 3 && random.nextFloat() < 0.45f) {
          enemies +=
            EnemyEntity(
              id = nextId(),
              x = cloudX + width + 45f,
              y = y - 65f,
              width = 42f,
              height = 30f,
              type = EnemyType.STORM_CLOUD,
              minX = cloudX + width + 20f,
              maxX = cloudX + width + 90f,
              baseY = y - 65f,
              vx = 38f,
              phase = random.nextFloat() * 6f,
            )
        }
        lastY = y
        generatedUntilX = cloudX + width + (if (isVertical) 0f else range * 0.5f)
      }
      2 -> {
        val bounceY = (lastY + 25f).coerceIn(300f, 430f)
        val bounceW = 105f
        clouds +=
          CloudPlatform(
            id = nextId(),
            x = startX,
            y = bounceY,
            width = bounceW,
            type = CloudType.BOUNCY,
          )
        val highX = startX + bounceW + 75f
        val highY = (bounceY - 145f).coerceIn(145f, 250f)
        val highW = 155f
        clouds +=
          CloudPlatform(
            id = nextId(),
            x = highX,
            y = highY,
            width = highW,
            type = CloudType.NORMAL,
          )
        for (i in 0 until 5) {
          val t = i / 4f
          val cx = startX + bounceW * 0.5f + t * (highX - startX)
          val cy = bounceY - 50f - sin(t * PI.toFloat()) * 170f - t * 65f
          coins += CoinEntity(id = nextId(), x = cx, y = cy, spinPhase = i * 0.5f)
        }
        val lowX = startX + bounceW + 65f
        val lowY = (bounceY - 20f).coerceIn(300f, 420f)
        clouds +=
          CloudPlatform(
            id = nextId(),
            x = lowX,
            y = lowY,
            width = 120f,
            type = CloudType.NORMAL,
          )
        lastY = highY
        generatedUntilX = maxOf(highX + highW, lowX + 120f)
      }
      3 -> {
        val y = (lastY + (random.nextFloat() - 0.5f) * 80f).coerceIn(250f, 410f)
        val width = 185f
        clouds +=
          CloudPlatform(
            id = nextId(),
            x = startX,
            y = y,
            width = width,
            type = CloudType.NORMAL,
          )
        val reward =
          when (random.nextInt(4)) {
            0 -> MysteryReward.SHIELD
            1 -> MysteryReward.MAGNET
            2 -> MysteryReward.HEART
            else -> MysteryReward.COINS_BURST
          }
        blocks +=
          MysteryBlock(
            id = nextId(),
            x = startX + width * 0.5f - 19f,
            y = y - 102f,
            reward = reward,
          )
        coins += CoinEntity(id = nextId(), x = startX + 34f, y = y - 34f, spinPhase = 0.2f)
        coins += CoinEntity(id = nextId(), x = startX + width - 34f, y = y - 34f, spinPhase = 1.2f)

        if (difficulty >= 2) {
          enemies +=
            EnemyEntity(
              id = nextId(),
              x = startX + width * 0.35f,
              y = y - 28f,
              width = 34f,
              height = 28f,
              type = EnemyType.GRUMPY_CROISSANT,
              minX = startX + 14f,
              maxX = startX + width - 48f,
              baseY = y - 28f,
              vx = 52f + difficulty * 8f,
            )
        }
        lastY = y
        generatedUntilX = startX + width
      }
      4 -> {
        var curX = startX
        var curY = (lastY - 20f).coerceIn(220f, 390f)
        for (step in 0 until 2) {
          val w = 96f
          clouds +=
            CloudPlatform(
              id = nextId(),
              x = curX,
              y = curY,
              width = w,
              type = CloudType.CRUMBLING,
            )
          coins += CoinEntity(id = nextId(), x = curX + w * 0.5f, y = curY - 40f)
          curX += w + 68f
          curY = (curY + (random.nextFloat() - 0.5f) * 60f).coerceIn(210f, 405f)
        }
        lastY = curY
        generatedUntilX = curX - 68f
      }
      else -> {
        val deltaY = (random.nextFloat() - 0.52f) * 115f
        val y = (lastY + deltaY).coerceIn(195f, 425f)
        val width = (120f + random.nextFloat() * 95f - difficulty * 5f).coerceIn(95f, 215f)
        val putSpike = difficulty >= 2 && width >= 150f && random.nextFloat() < 0.38f
        val spikeOffset = width * 0.52f

        clouds +=
          CloudPlatform(
            id = nextId(),
            x = startX,
            y = y,
            width = width,
            type = CloudType.NORMAL,
            hasSpike = putSpike,
            spikeOffsetX = spikeOffset,
          )

        addCoinArc(coins, startX - gap * 0.55f, lastY - 40f, startX + 26f, y - 42f, 3)

        if (!putSpike && width >= 145f && random.nextFloat() < (0.35f + difficulty * 0.08f)) {
          enemies +=
            EnemyEntity(
              id = nextId(),
              x = startX + width * 0.5f,
              y = y - 28f,
              width = 34f,
              height = 28f,
              type = EnemyType.GRUMPY_CROISSANT,
              minX = startX + 12f,
              maxX = startX + width - 46f,
              baseY = y - 28f,
              vx = (50f + difficulty * 9f) * if (random.nextBoolean()) 1f else -1f,
            )
        } else if (difficulty >= 3 && random.nextFloat() < 0.35f) {
          enemies +=
            EnemyEntity(
              id = nextId(),
              x = startX + width * 0.5f,
              y = y - 92f,
              width = 36f,
              height = 28f,
              type = EnemyType.FLYING_PRETZEL,
              minX = startX - 20f,
              maxX = startX + width + 20f,
              baseY = y - 92f,
              vx = 68f + difficulty * 7f,
              phase = random.nextFloat() * 5f,
            )
        }
        lastY = y
        generatedUntilX = startX + width
      }
    }
  }

  private fun addCoinArc(
    coins: MutableList<CoinEntity>,
    x0: Float,
    y0: Float,
    x1: Float,
    y1: Float,
    count: Int,
  ) {
    for (i in 0 until count) {
      val t = (i + 1).toFloat() / (count + 1).toFloat()
      val x = x0 + (x1 - x0) * t
      val linearY = y0 + (y1 - y0) * t
      val arcLift = sin(t * PI.toFloat()) * 42f
      coins +=
        CoinEntity(
          id = nextId(),
          x = x,
          y = (linearY - arcLift).coerceAtLeast(110f),
          spinPhase = i * 0.5f,
        )
    }
  }
}
