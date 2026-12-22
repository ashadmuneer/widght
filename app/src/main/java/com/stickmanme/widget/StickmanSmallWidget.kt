package com.stickmanme.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import com.stickmanme.render.StickmanCanvasRenderer

class StickmanSmallWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = StickmanWidget.buildSnapshot(context)
        val bitmap = StickmanCanvasRenderer.render(context, snapshot, isLarge = false)

        provideContent {
            Image(
                provider = ImageProvider(bitmap),
                contentDescription = "Stickman Me compact widget",
                contentScale = ContentScale.Fit,
                modifier = GlanceModifier
                    .fillMaxSize()
                    .clickable(actionRunCallback<TapStickmanAction>())
            )
        }
    }
}
