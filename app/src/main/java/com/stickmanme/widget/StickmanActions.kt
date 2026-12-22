package com.stickmanme.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.updateAll
import com.stickmanme.data.StickmanPreferences

class TapStickmanAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        StickmanPreferences.recordTap(context)
        StickmanWidget().updateAll(context)
        StickmanSmallWidget().updateAll(context)
    }
}
