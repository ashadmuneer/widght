package com.stickmanme.ui

import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.glance.appwidget.updateAll
import com.stickmanme.data.StickmanPreferences
import com.stickmanme.data.StickmanState
import com.stickmanme.render.StickmanCanvasRenderer
import com.stickmanme.widget.StickmanSmallWidget
import com.stickmanme.widget.StickmanWidget
import com.stickmanme.worker.StickmanUpdateWorker
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        StickmanUpdateWorker.schedulePeriodic(this)
        setContent {
            MaterialTheme {
                SettingsScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var username by remember { mutableStateOf("ashadmuneer") }
    var showSpeech by remember { mutableStateOf(true) }
    var darkPaper by remember { mutableStateOf(false) }
    var weekendStates by remember { mutableStateOf(true) }
    var rainyState by remember { mutableStateOf(false) }
    var titleTaps by remember { mutableIntStateOf(0) }
    var debugUnlocked by remember { mutableStateOf(false) }
    var forcedState by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val prefs = StickmanPreferences.read(context)
        username = prefs.githubUsername
        showSpeech = prefs.showSpeechBubbles
        darkPaper = prefs.forceDarkPaper
        weekendStates = prefs.enableWeekendStates
        rainyState = prefs.enableRainyState
        forcedState = prefs.forcedDebugState
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Stickman Me",
                        modifier = Modifier.clickable {
                            titleTaps++
                            if (titleTaps >= 5) debugUnlocked = true
                        }
                    )
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("GitHub username") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            SettingSwitch("Show speech bubbles", showSpeech) { showSpeech = it }
            SettingSwitch("Dark paper (#1E1E24)", darkPaper) { darkPaper = it }
            SettingSwitch("Weekend poses (Sat/Sun)", weekendStates) { weekendStates = it }
            SettingSwitch("Rainy-day umbrella state", rainyState) { rainyState = it }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = {
                        scope.launch {
                            StickmanPreferences.saveSettings(
                                context, username, 9, 18,
                                showSpeech, darkPaper, weekendStates, rainyState
                            )
                            StickmanUpdateWorker.runNow(context)
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Save & Refresh")
                }

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val snap = StickmanWidget.buildSnapshot(context)
                            val bmp = StickmanCanvasRenderer.render(context, snap, isLarge = true)
                            shareWidgetPng(context, bmp)
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Share PNG")
                }
            }

            // Hidden Debug Menu unlocked by tapping "Stickman Me" title 5 times
            if (debugUnlocked) {
                Spacer(Modifier.height(12.dp))
                Text("Demo Recorder Debug Menu", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = {
                    scope.launch {
                        StickmanPreferences.setDebugState(context, null)
                        forcedState = null
                        StickmanWidget().updateAll(context)
                        StickmanSmallWidget().updateAll(context)
                    }
                }) { Text("Auto (live sensors)") }

                StickmanState.entries.forEach { state ->
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                StickmanPreferences.setDebugState(context, state)
                                forcedState = state.name
                                StickmanWidget().updateAll(context)
                                StickmanSmallWidget().updateAll(context)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val mark = if (forcedState == state.name) "✓ " else ""
                        Text("$mark${state.displayName}")
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

private fun shareWidgetPng(context: android.content.Context, bitmap: Bitmap) {
    val dir = File(context.cacheDir, "shared_widgets").apply { mkdirs() }
    val file = File(dir, "stickman_me_widget.png")
    FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share Stickman Me widget"))
}
