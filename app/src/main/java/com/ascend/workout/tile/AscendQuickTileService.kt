package com.ascend.workout.tile

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.core.service.quicksettings.PendingIntentActivityWrapper
import androidx.core.service.quicksettings.TileServiceCompat
import com.ascend.workout.AscendApplication
import com.ascend.workout.domain.util.RoutineSorter
import com.ascend.workout.widget.AscendWidgetIntents
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AscendQuickTileService : TileService() {

    private val job = SupervisorJob()
    private val scope = CoroutineScope(job + Dispatchers.IO)
    private var listenJob: Job? = null
    @Volatile
    private var nextRoutineId: Long? = null

    override fun onStartListening() {
        super.onStartListening()
        listenJob?.cancel()
        listenJob = scope.launch {
            val container = (applicationContext as AscendApplication).container
            val tile = qsTile ?: return@launch
            if (container.preferences.settings.value.appLockEnabled) {
                nextRoutineId = null
                tile.state = Tile.STATE_INACTIVE
                tile.label = "Ascend"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = "Locked"
                }
                tile.updateTile()
                return@launch
            }
            container.repository.ensureSeeded()
            val active = container.repository.getActiveSessionOnce()
            val nextRoutine = RoutineSorter.sortByDay(container.repository.getRoutinesOnce()).firstOrNull()
            nextRoutineId = if (active == null) nextRoutine?.routine?.id else null

            if (active != null) {
                tile.state = Tile.STATE_ACTIVE
                tile.label = "Ascend Live"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = active.session.name
                }
            } else {
                tile.state = Tile.STATE_INACTIVE
                tile.label = "Start Workout"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = nextRoutine?.routine?.name ?: "Quick Workout"
                }
            }
            tile.updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent().setClassName(this, AscendWidgetIntents.SHORTCUT_ACTIVITY).apply {
            setPackage(packageName)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            val locked = (applicationContext as AscendApplication).container.preferences.settings.value.appLockEnabled
            val routineId = nextRoutineId.takeUnless { locked }
            if (routineId != null) {
                putExtra(AscendWidgetIntents.EXTRA_ACTION, AscendWidgetIntents.ACTION_START_ROUTINE)
                putExtra(AscendWidgetIntents.EXTRA_ROUTINE_ID, routineId)
            } else {
                putExtra(AscendWidgetIntents.EXTRA_ACTION, AscendWidgetIntents.ACTION_OPEN_WORKOUT)
            }
        }

        val wrapper = PendingIntentActivityWrapper(
            this,
            TILE_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT,
            false
        )
        TileServiceCompat.startActivityAndCollapse(this, wrapper)
    }

    override fun onDestroy() {
        job.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TILE_REQUEST_CODE = 2041
    }
}
