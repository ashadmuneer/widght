package com.stickmanme.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.stickmanme.worker.StickmanUpdateWorker

class StickmanWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = StickmanWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        StickmanUpdateWorker.schedulePeriodic(context)
    }
}

class StickmanSmallWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = StickmanSmallWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        StickmanUpdateWorker.schedulePeriodic(context)
    }
}
