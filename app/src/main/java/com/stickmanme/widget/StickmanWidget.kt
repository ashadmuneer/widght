package com.stickmanme.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import com.stickmanme.data.BatteryHelper
import com.stickmanme.data.DEV_ONE_LINERS
import com.stickmanme.data.GitHubRepository
import com.stickmanme.data.StateResolver
import com.stickmanme.data.StickmanPreferences
import com.stickmanme.data.StickmanSnapshot
import com.stickmanme.render.StickmanCanvasRenderer
import java.time.LocalDateTime

class StickmanWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = buildSnapshot(context)
        val bitmap = StickmanCanvasRenderer.render(context, snapshot, isLarge = true)

        provideContent {
            StickmanWidgetContent(bitmap, snapshot.github.username)
        }
    }

    @Composable
    private fun StickmanWidgetContent(bitmap: android.graphics.Bitmap, username: String) {
        val profileIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://github.com/$username")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        Box(modifier = GlanceModifier.fillMaxSize()) {
            Image(
                provider = ImageProvider(bitmap),
                contentDescription = "Stickman Me widget",
                contentScale = ContentScale.Fit,
                modifier = GlanceModifier.fillMaxSize()
            )
            // Invisible split hit zones: left taps stickman, right opens GitHub profile
            Row(modifier = GlanceModifier.fillMaxSize()) {
                Box(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .fillMaxHeight()
                        .clickable(actionRunCallback<TapStickmanAction>())
                ) {}
                Box(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .fillMaxHeight()
                        .clickable(actionStartActivity(profileIntent))
                ) {}
            }
        }
    }

    companion object {
        suspend fun buildSnapshot(context: Context): StickmanSnapshot {
            val prefs = StickmanPreferences.read(context)
            val now = LocalDateTime.now()
            val battery = BatteryHelper.read(context)
            val github = GitHubRepository.fetchActivity(context, prefs.githubUsername)
            val state = StateResolver.resolve(
                now = now,
                battery = battery,
                github = github,
                isRaining = prefs.cachedIsRaining,
                prefs = prefs
            )
            val recentlyTapped = (System.currentTimeMillis() - prefs.lastTapTimestamp) < 8_000L
            val speech = if (recentlyTapped && prefs.tapLineIndex >= 0) {
                DEV_ONE_LINERS[prefs.tapLineIndex % DEV_ONE_LINERS.size]
            } else {
                state.pickSpeech(now.minute / 15)
            }

            return StickmanSnapshot(
                state = state,
                speechText = speech,
                greeting = StateResolver.greetingForHour(now.hour),
                github = github,
                battery = battery,
                showSpeechBubbles = prefs.showSpeechBubbles,
                darkPaper = prefs.forceDarkPaper,
                isWaving = recentlyTapped
            )
        }
    }
}
