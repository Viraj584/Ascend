package com.ascend.workout.timer

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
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
import com.ascend.workout.domain.model.TimerMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class IntervalPhase(val label: String) {
    WORK("Work"),
    REST("Rest")
}

data class RestTimerState(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val totalSeconds: Int = 0,
    val remainingSeconds: Int = 0,
    val exerciseName: String = "",
    val mode: TimerMode = TimerMode.REST,
    val phase: IntervalPhase = IntervalPhase.REST,
    val currentRound: Int = 1,
    val totalRounds: Int = 1,
    val workSeconds: Int = 0,
    val restIntervalSeconds: Int = 0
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
            exerciseName = exerciseName,
            mode = TimerMode.REST,
            phase = IntervalPhase.REST
        )
        scheduleCompletionAlarm(endElapsedRealtimeMs)
        RestTimerService.sync(context)
        launchTicker()
    }

    fun startInterval(
        mode: TimerMode,
        workSeconds: Int,
        restSeconds: Int,
        totalRounds: Int,
        label: String = ""
    ) {
        val safeWork = workSeconds.coerceIn(10, 300)
        val safeRest = if (mode == TimerMode.EMOM) 0 else restSeconds.coerceIn(0, 300)
        val safeRounds = totalRounds.coerceIn(1, 30)
        tickJob?.cancel()
        endElapsedRealtimeMs = SystemClock.elapsedRealtime() + safeWork * 1000L
        val title = label.ifBlank { mode.displayName }
        _state.value = RestTimerState(
            isRunning = true,
            isPaused = false,
            totalSeconds = safeWork,
            remainingSeconds = safeWork,
            exerciseName = title,
            mode = mode,
            phase = IntervalPhase.WORK,
            currentRound = 1,
            totalRounds = safeRounds,
            workSeconds = safeWork,
            restIntervalSeconds = safeRest
        )
        scheduleCompletionAlarm(endElapsedRealtimeMs)
        RestTimerService.sync(context)
        launchTicker()
    }

    fun pauseOrResume() {
        val current = _state.value
        if (!current.isActive) return
        if (current.isRunning) {
            tickJob?.cancel()
            cancelCompletionAlarm()
            val rem = ((endElapsedRealtimeMs - SystemClock.elapsedRealtime() + 999L) / 1000L)
                .toInt()
                .coerceAtLeast(1)
            _state.value = current.copy(
                isRunning = false,
                isPaused = true,
                remainingSeconds = rem
            )
            RestTimerService.sync(context)
        } else {
            endElapsedRealtimeMs = SystemClock.elapsedRealtime() + current.remainingSeconds * 1000L
            _state.value = current.copy(isRunning = true, isPaused = false)
            scheduleCompletionAlarm(endElapsedRealtimeMs)
            RestTimerService.sync(context)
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
            scheduleCompletionAlarm(endElapsedRealtimeMs)
        }
        _state.value = current.copy(
            totalSeconds = newTotal,
            remainingSeconds = newRemaining
        )
        RestTimerService.sync(context)
    }

    fun skip() {
        tickJob?.cancel()
        cancelCompletionAlarm()
        _state.value = RestTimerState()
        RestTimerService.stop(context)
    }

    fun onAlarmTriggered() {
        val current = _state.value
        if (!current.isRunning) return
        handlePhaseElapsed(SystemClock.elapsedRealtime())
    }

    private fun launchTicker() {
        tickJob = scope.launch {
            while (true) {
                val now = SystemClock.elapsedRealtime()
                val remainingMs = endElapsedRealtimeMs - now
                if (remainingMs <= 0L) {
                    val keepTicking = handlePhaseElapsed(now)
                    if (!keepTicking) break
                    continue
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

    @Synchronized
    private fun handlePhaseElapsed(now: Long): Boolean {
        val current = _state.value
        if (!current.isRunning) return false
        if (endElapsedRealtimeMs - now > 250L) return true
        return if (current.mode == TimerMode.REST) {
            tickJob?.cancel()
            cancelCompletionAlarm()
            _state.value = RestTimerState()
            RestTimerService.stop(context)
            onTimerFinished(current.exerciseName, isIntervalComplete = false)
            false
        } else {
            val advanced = advanceIntervalPhase(current, now)
            if (advanced == null) {
                tickJob?.cancel()
                cancelCompletionAlarm()
                _state.value = RestTimerState()
                RestTimerService.stop(context)
                onTimerFinished(current.exerciseName, isIntervalComplete = true)
                false
            } else {
                playCueFeedback()
                _state.value = advanced
                scheduleCompletionAlarm(endElapsedRealtimeMs)
                RestTimerService.sync(context)
                true
            }
        }
    }

    private fun scheduleCompletionAlarm(triggerAtElapsedMs: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = alarmPendingIntent()
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
        runCatching {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    triggerAtElapsedMs,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    triggerAtElapsedMs,
                    pendingIntent
                )
            }
        }
    }

    private fun cancelCompletionAlarm() {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(alarmPendingIntent())
    }

    private fun alarmPendingIntent(): PendingIntent {
        val intent = Intent(context, RestTimerAlarmReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun advanceIntervalPhase(current: RestTimerState, nowMs: Long): RestTimerState? {
        return if (current.phase == IntervalPhase.WORK && current.restIntervalSeconds > 0) {
            endElapsedRealtimeMs = nowMs + current.restIntervalSeconds * 1000L
            current.copy(
                phase = IntervalPhase.REST,
                totalSeconds = current.restIntervalSeconds,
                remainingSeconds = current.restIntervalSeconds
            )
        } else if (current.currentRound < current.totalRounds) {
            val nextRound = current.currentRound + 1
            endElapsedRealtimeMs = nowMs + current.workSeconds * 1000L
            current.copy(
                phase = IntervalPhase.WORK,
                currentRound = nextRound,
                totalSeconds = current.workSeconds,
                remainingSeconds = current.workSeconds
            )
        } else {
            null
        }
    }

    private fun playCueFeedback() {
        val settings = preferences.settings.value
        if (settings.timerVibrationEnabled) {
            vibrateCompletion()
        }
        if (settings.timerSoundEnabled) {
            playBeep()
        }
    }

    private fun onTimerFinished(exerciseName: String, isIntervalComplete: Boolean) {
        playCueFeedback()
        postCompletionNotification(exerciseName, isIntervalComplete)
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

    private fun postCompletionNotification(exerciseName: String, isIntervalComplete: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val subtitle = when {
            isIntervalComplete && exerciseName.isNotBlank() -> "$exerciseName intervals finished!"
            isIntervalComplete -> "EMOM / Circuit session finished!"
            exerciseName.isNotBlank() -> "Rest complete for $exerciseName — time for your next set."
            else -> "Rest complete — time for your next set."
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
        private const val ALARM_REQUEST_CODE = 1003
    }
}
