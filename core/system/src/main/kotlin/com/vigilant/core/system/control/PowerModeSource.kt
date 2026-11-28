package com.vigilant.core.system.control

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject
import javax.inject.Singleton

/** Port: the phone's own battery saver. Reading needs no permission; turning it on needs Shizuku. */
interface PowerModeSource {
    fun isBatterySaverOn(): Boolean
    /** Current state first, then every change (from the quick settings tile, a schedule, Vigilant…). */
    val batterySaverChanges: Flow<Boolean>
}

@Singleton
internal class AndroidPowerModeSource @Inject constructor(
    @ApplicationContext private val context: Context,
) : PowerModeSource {
    private val pm = context.getSystemService(PowerManager::class.java)

    override fun isBatterySaverOn() = pm.isPowerSaveMode

    override val batterySaverChanges: Flow<Boolean> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) { trySend(pm.isPowerSaveMode) }
        }
        ContextCompat.registerReceiver(
            context, receiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        trySend(pm.isPowerSaveMode)
        awaitClose { context.unregisterReceiver(receiver) }
    }.distinctUntilChanged()
}
