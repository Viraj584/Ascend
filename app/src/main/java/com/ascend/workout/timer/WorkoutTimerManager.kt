package com.ascend.workout.timer

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.ascend.workout.R
import com.ascend.workout.data.preferences.UserPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class RestTimerState(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val totalSeconds: Int = 0,
    val remainingSeconds: Int = 0,
    val exerciseName: String = ""
) {
    val isActive: Boolean get() = isRunning || isPaused
    val progress: Float
        get() = if (totalSeconds > 0) remainingSeconds.toFloat() / totalSeconds.toFloat() else 0f
}

class WorkoutTimerManager(
    private val context: Context,
    private val preferences: UserPreferences
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickJob: Job? = null
    private var endElapsedRealtimeMs: Long = 0L

    private val _state = MutableStateFlow(RestTimerState())
    val state: StateFlow<RestTimerState> = _state.asStateFlow()

    init {
        createNotificationChannel()
    }

    fun start(seconds: Int, exerciseName: String = "") {
        val duration = seconds.coerceIn(5, 600)
        tickJob?.cancel()
        endElapsedRealtimeMs = SystemClock.elapsedRealtime() + duration * 1000L
        _state.value = RestTimerState(
            isRunning = true,
            isPaused = false,
            totalSeconds = duration,
            remainingSeconds = duration,
            exerciseName = exerciseName
        )
        launchTicker()
    }

    fun pauseOrResume() {
        val current = _state.value
        if (!current.isActive) return
        if (current.isRunning) {
            tickJob?.cancel()
            val rem = ((endElapsedRealtimeMs - SystemClock.elapsedRealtime() + 999L) / 1000L)
                .toInt()
                .coerceAtLeast(1)
            _state.value = current.copy(
                isRunning = false,
                isPaused = true,
                remainingSeconds = rem
            )
        } else {
            endElapsedRealtimeMs = SystemClock.elapsedRealtime() + current.remainingSeconds * 1000L
            _state.value = current.copy(isRunning = true, isPaused = false)
            launchTicker()
        }
    }

    fun adjustSeconds(deltaSeconds: Int) {
        val current = _state.value
        if (!current.isActive) return
        val newRemaining = (current.remainingSeconds + deltaSeconds).coerceIn(1, 900)
        val newTotal = maxOf(current.totalSeconds, newRemaining)
        if (current.isRunning) {
            endElapsedRealtimeMs = SystemClock.elapsedRealtime() + newRemaining * 1000L
        }
        _state.value = current.copy(
            totalSeconds = newTotal,
            remainingSeconds = newRemaining
        )
    }

    fun skip() {
        tickJob?.cancel()
        _state.value = RestTimerState()
    }

    private fun launchTicker() {
        tickJob = scope.launch {
            while (true) {
                val remainingMs = endElapsedRealtimeMs - SystemClock.elapsedRealtime()
                if (remainingMs <= 0L) {
                    val label = _state.value.exerciseName
                    _state.value = RestTimerState()
                    onTimerFinished(label)
                    break
                }
                val sec = ((remainingMs + 999L) / 1000L).toInt()
                val current = _state.value
                if (sec != current.remainingSeconds) {
                    _state.value = current.copy(remainingSeconds = sec)
                }
                // Sleep cleanly until the next second boundary to avoid redundant CPU wakeups
                val untilNextBoundaryMs = (remainingMs - (sec - 1) * 1000L).coerceIn(100L, 1000L)
                delay(untilNextBoundaryMs)
            }
        }
    }

    private fun onTimerFinished(exerciseName: String) {
        val settings = preferences.settings.value
        if (settings.timerVibrationEnabled) {
            vibrateCompletion()
        }
        if (settings.timerSoundEnabled) {
            playBeep()
        }
        postCompletionNotification(exerciseName)
    }

    private fun vibrateCompletion() {
        val pattern = longArrayOf(0, 180, 120, 220)
        val effect = VibrationEffect.createWaveform(pattern, -1)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator?.vibrate(effect)
        } else {
            @Suppress("DEPRECATION")
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            vibrator?.vibrate(effect)
        }
    }

    private fun playBeep() {
        scope.launch(Dispatchers.Default) {
            runCatching {
                val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 85)
                try {
                    tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 350)
                    delay(400L)
                } finally {
                    tone.release()
                }
            }
        }
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.rest_timer_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.rest_timer_channel_desc)
            enableVibration(true)
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.createNotificationChannel(channel)
    }

    private fun postCompletionNotification(exerciseName: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val subtitle = if (exerciseName.isNotBlank()) {
            "Rest complete for $exerciseName — time for your next set."
        } else {
            "Rest complete — time for your next set."
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Ascend Rest Timer")
            .setContentText(subtitle)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    companion object {
        private const val CHANNEL_ID = "ascend_rest_timer"
        private const val NOTIFICATION_ID = 1001
    }
}
