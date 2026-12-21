package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure Kotlin PCM synthesized arcade audio engine.
 * Requires zero external audio assets and plays crisp low-latency SFX safely on a background dispatcher.
 */
class SoundEngine {
  private val sampleRate = 22050
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

  @Volatile var enabled: Boolean = true

  fun playCoin(combo: Int = 1) {
    if (!enabled) return
    val baseFreq = 880f + (combo.coerceAtMost(8) - 1) * 75f
    playToneSequence(
      durationMs = 170,
      generator = { t, _ ->
        val freq = if (t < 0.065f) baseFreq else baseFreq * 1.498f
        val env = exp(-t * 15f)
        sin(2.0 * PI * freq * t).toFloat() * env * 0.34f
      }
    )
  }

  fun playNearMiss(combo: Int) {
    if (!enabled) return
    val startF = 340f + combo * 45f
    val rng = Random(System.nanoTime())
    playToneSequence(
      durationMs = 260,
      generator = { t, dur ->
        val p = (t / dur).coerceIn(0f, 1f)
        val env = sin(p * PI).toFloat()
        val freq = startF + (1f - p) * 280f
        val whoosh = (rng.nextFloat() * 2f - 1f) * 0.22f * env
        (sin(2.0 * PI * freq * t).toFloat() * 0.26f + whoosh) * env
      }
    )
  }

  fun playNitroPickup() {
    if (!enabled) return
    playToneSequence(
      durationMs = 310,
      generator = { t, dur ->
        val p = (t / dur).coerceIn(0f, 1f)
        val freq = 360f + p * 960f
        val env = (1f - p * 0.7f) * sin(p * PI).toFloat()
        sin(2.0 * PI * freq * t).toFloat() * env * 0.35f
      }
    )
  }

  fun playShieldPickup() {
    if (!enabled) return
    playToneSequence(
      durationMs = 340,
      generator = { t, dur ->
        val p = (t / dur).coerceIn(0f, 1f)
        val env = exp(-t * 6.5f)
        val s1 = sin(2.0 * PI * 523.25 * t).toFloat()
        val s2 = sin(2.0 * PI * 659.25 * t).toFloat()
        val s3 = sin(2.0 * PI * 783.99 * t).toFloat()
        ((s1 + s2 + s3) / 3f) * env * 0.36f * (1f - p * 0.2f)
      }
    )
  }

  fun playShieldBreak() {
    if (!enabled) return
    val rng = Random(System.nanoTime())
    playToneSequence(
      durationMs = 300,
      generator = { t, dur ->
        val env = exp(-t * 9f)
        val f = 920f - (t / dur) * 700f
        val ring = sin(2.0 * PI * f * t).toFloat() * 0.30f
        val grit = (rng.nextFloat() * 2f - 1f) * 0.24f
        (ring + grit) * env
      }
    )
  }

  fun playCrash() {
    if (!enabled) return
    val rng = Random(System.nanoTime())
    playToneSequence(
      durationMs = 480,
      generator = { t, dur ->
        val env = exp(-t * 5.2f)
        val bass = sin(2.0 * PI * (120f - (t / dur) * 75f) * t).toFloat() * 0.55f
        val noise = (rng.nextFloat() * 2f - 1f) * 0.45f
        (bass + noise) * env * 0.55f
      }
    )
  }

  fun playUiTap() {
    if (!enabled) return
    playToneSequence(
      durationMs = 55,
      generator = { t, _ ->
        val env = exp(-t * 48f)
        sin(2.0 * PI * 640f * t).toFloat() * env * 0.20f
      }
    )
  }

  private fun playToneSequence(durationMs: Int, generator: (t: Float, dur: Float) -> Float) {
    scope.launch {
      try {
        val sampleCount = (sampleRate * durationMs) / 1000
        val durSec = durationMs / 1000f
        val pcm = ShortArray(sampleCount)
        for (i in 0 until sampleCount) {
          val t = i.toFloat() / sampleRate
          val v = generator(t, durSec).coerceIn(-1f, 1f)
          pcm[i] = (v * Short.MAX_VALUE).toInt().toShort()
        }
        val track = AudioTrack.Builder()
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
          .setTransferMode(AudioTrack.MODE_STATIC)
          .setBufferSizeInBytes(pcm.size * 2)
          .build()
        track.write(pcm, 0, pcm.size)
        track.play()
        // Wait briefly then cleanly release native AudioTrack buffer
        kotlinx.coroutines.delay(durationMs + 80L)
        track.stop()
        track.release()
      } catch (_: Throwable) {
        // Ignore audio hardware unavailability silently (e.g. headless emulator/tests)
      }
    }
  }

  fun release() {
    scope.cancel()
  }
}
