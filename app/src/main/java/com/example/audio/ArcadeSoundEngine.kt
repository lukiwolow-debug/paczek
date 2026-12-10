package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

enum class SoundEffect {
  JUMP,
  DOUBLE_JUMP,
  BOUNCE,
  COIN,
  STOMP,
  BLOCK_HIT,
  POWER_UP,
  HURT,
  VICTORY,
  GAME_OVER,
  CLICK,
}

class ArcadeSoundEngine {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  @Volatile var enabled: Boolean = true

  fun play(effect: SoundEffect) {
    if (!enabled) return
    scope.launch {
      runCatching {
        when (effect) {
          SoundEffect.JUMP -> playSweep(320f, 660f, 95)
          SoundEffect.DOUBLE_JUMP -> playSweep(480f, 920f, 100)
          SoundEffect.BOUNCE -> playSweep(260f, 980f, 150)
          SoundEffect.COIN -> {
            playTone(987.77f, 55)
            playTone(1318.51f, 110)
          }
          SoundEffect.STOMP -> playSweep(520f, 190f, 110)
          SoundEffect.BLOCK_HIT -> {
            playTone(440f, 50)
            playTone(660f, 70)
          }
          SoundEffect.POWER_UP -> {
            playTone(523.25f, 60)
            playTone(659.25f, 60)
            playTone(783.99f, 60)
            playTone(1046.5f, 110)
          }
          SoundEffect.HURT -> playSweep(340f, 110f, 190)
          SoundEffect.VICTORY -> {
            playTone(523.25f, 90)
            playTone(659.25f, 90)
            playTone(783.99f, 90)
            playTone(1046.5f, 220)
          }
          SoundEffect.GAME_OVER -> {
            playTone(392.0f, 120)
            playTone(349.23f, 120)
            playTone(329.63f, 140)
            playTone(261.63f, 260)
          }
          SoundEffect.CLICK -> playTone(620f, 35)
        }
      }
    }
  }

  private fun playTone(freqHz: Float, durationMs: Int) {
    playSweep(freqHz, freqHz, durationMs)
  }

  private fun playSweep(startFreq: Float, endFreq: Float, durationMs: Int) {
    val sampleRate = 22050
    val numSamples = (sampleRate * durationMs) / 1000
    if (numSamples <= 0) return

    val buffer = ShortArray(numSamples)
    var phase = 0.0
    for (i in 0 until numSamples) {
      val t = i.toFloat() / numSamples
      val freq = startFreq + (endFreq - startFreq) * t
      val env = if (t < 0.1f) t / 0.1f else (1f - t).coerceAtLeast(0f)
      phase += 2.0 * PI * freq / sampleRate
      val wave = sin(phase) * 0.75 + sin(phase * 2.0) * 0.15
      buffer[i] =
        (wave * env * 12000).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }

    val track =
      AudioTrack.Builder()
        .setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        )
        .setAudioFormat(
          AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(sampleRate)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        )
        .setBufferSizeInBytes(buffer.size * 2)
        .setTransferMode(AudioTrack.MODE_STATIC)
        .build()

    try {
      track.write(buffer, 0, buffer.size)
      track.play()
      Thread.sleep(durationMs.toLong() + 15L)
    } finally {
      runCatching { track.stop() }
      runCatching { track.release() }
    }
  }
}
