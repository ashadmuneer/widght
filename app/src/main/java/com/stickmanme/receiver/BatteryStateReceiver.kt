package com.stickmanme.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.stickmanme.worker.StickmanUpdateWorker

class BatteryStateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Trigger an immediate refresh so the stickman plugs in / sweats right away.
        StickmanUpdateWorker.runNow(context)
    }
}
