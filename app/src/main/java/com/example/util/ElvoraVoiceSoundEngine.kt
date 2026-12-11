package com.example.util

import android.content.Context
import android.media.AudioManager
import android.media.RingtoneManager
import android.media.ToneGenerator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Notification Sound-Only Engine for ELVORA (spoken TTS voice intentionally removed).
 */
class ElvoraVoiceSoundEngine(context: Context) {
  private val appContext = context.applicationContext
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private val toneGenerator: ToneGenerator? = runCatching {
    ToneGenerator(AudioManager.STREAM_NOTIFICATION, 85)
  }.getOrNull()

  fun playNotificationSound(
    soundEnabled: Boolean,
    chimeType: Int = ToneGenerator.TONE_PROP_BEEP2,
  ) {
    if (!soundEnabled) return
    scope.launch {
      val playedRingtone = runCatching {
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val ringtone = RingtoneManager.getRingtone(appContext, uri)
        if (ringtone != null) {
          ringtone.play()
          true
        } else {
          false
        }
      }.getOrDefault(false)

      if (!playedRingtone) {
        runCatching { toneGenerator?.startTone(chimeType, 220) }
      }
    }
  }

  fun shutdown() {
    scope.cancel()
    runCatching {
      toneGenerator?.release()
    }
  }
}
