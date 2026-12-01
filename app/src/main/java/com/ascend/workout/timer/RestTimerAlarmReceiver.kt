package com.ascend.workout.timer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ascend.workout.AscendApplication

class RestTimerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext as? AscendApplication ?: return
        app.container.timerManager.onAlarmTriggered()
    }
}
