package com.example.antitheft

import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Composable
fun AntiTheftAlarmEffect(active: Boolean) {
    val context = LocalContext.current
    DisposableEffect(active) {
        if (!active) {
            return@DisposableEffect onDispose {}
        }

        val ringtone: Ringtone? = runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            RingtoneManager.getRingtone(context, uri)?.apply {
                audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    isLooping = true
                }
                play()
            }
        }.getOrNull()

        val vibrator: Vibrator? = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Vibrator::class.java)
            }
        }.getOrNull()

        val loopJob: Job = CoroutineScope(Dispatchers.Main).launch {
            while (isActive) {
                runCatching {
                    if (ringtone != null && !ringtone.isPlaying) {
                        ringtone.play()
                    }
                }
                runCatching {
                    if (vibrator != null && vibrator.hasVibrator()) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            vibrator.vibrate(
                                VibrationEffect.createOneShot(450L, VibrationEffect.DEFAULT_AMPLITUDE),
                            )
                        } else {
                            @Suppress("DEPRECATION")
                            vibrator.vibrate(450L)
                        }
                    }
                }
                delay(1_100L)
            }
        }

        onDispose {
            loopJob.cancel()
            runCatching { ringtone?.stop() }
            runCatching { vibrator?.cancel() }
        }
    }
}
