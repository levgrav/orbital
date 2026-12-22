package com.levieby.orbital

import android.content.*
import android.util.Log
import kotlinx.coroutines.*

open class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext as OrbitalApplication
        app.worker.launch {
            try {
                if (app.library.load().alarmFailed) Log.w("Orbital", "Alarm restoration failed")
            } catch (_: Exception) {
                Log.w("Orbital", "Saved celebrations unavailable")
            } finally {
                pending.finish()
            }
        }
    }
}

// Preserve the manifest component name across package upgrades.
class BootReceiver : ReminderReceiver()
