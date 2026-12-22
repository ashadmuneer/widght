package com.stickmanme.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

private val Context.stickmanDataStore by preferencesDataStore(name = "stickman_me_prefs")

data class StickmanPrefsData(
    val githubUsername: String = "ashadmuneer",
    val workStartHour: Int = 9,
    val workEndHour: Int = 18,
    val showSpeechBubbles: Boolean = true,
    val forceDarkPaper: Boolean = false,
    val enableWeekendStates: Boolean = true,
    val enableRainyState: Boolean = false,
    val weatherLatitude: Double = 28.6139,
    val weatherLongitude: Double = 77.2090,
    val tapLineIndex: Int = -1,
    val lastTapTimestamp: Long = 0L,
    val forcedDebugState: String? = null,
    val cachedGitHubJson: String? = null,
    val cachedIsRaining: Boolean = false
)

object StickmanPreferences {
    private val KEY_USERNAME = stringPreferencesKey("github_username")
    private val KEY_WORK_START = intPreferencesKey("work_start_hour")
    private val KEY_WORK_END = intPreferencesKey("work_end_hour")
    private val KEY_SHOW_SPEECH = booleanPreferencesKey("show_speech_bubbles")
    private val KEY_DARK_PAPER = booleanPreferencesKey("force_dark_paper")
    private val KEY_WEEKEND = booleanPreferencesKey("enable_weekend_states")
    private val KEY_RAINY = booleanPreferencesKey("enable_rainy_state")
    private val KEY_TAP_INDEX = intPreferencesKey("tap_line_index")
    private val KEY_LAST_TAP = longPreferencesKey("last_tap_ts")
    private val KEY_DEBUG_STATE = stringPreferencesKey("forced_debug_state")
    private val KEY_GH_CACHE = stringPreferencesKey("cached_github_json")
    private val KEY_RAIN_CACHE = booleanPreferencesKey("cached_is_raining")

    suspend fun read(context: Context): StickmanPrefsData {
        val prefs = context.stickmanDataStore.data.first()
        return StickmanPrefsData(
            githubUsername = prefs[KEY_USERNAME] ?: "ashadmuneer",
            workStartHour = prefs[KEY_WORK_START] ?: 9,
            workEndHour = prefs[KEY_WORK_END] ?: 18,
            showSpeechBubbles = prefs[KEY_SHOW_SPEECH] ?: true,
            forceDarkPaper = prefs[KEY_DARK_PAPER] ?: false,
            enableWeekendStates = prefs[KEY_WEEKEND] ?: true,
            enableRainyState = prefs[KEY_RAINY] ?: false,
            tapLineIndex = prefs[KEY_TAP_INDEX] ?: -1,
            lastTapTimestamp = prefs[KEY_LAST_TAP] ?: 0L,
            forcedDebugState = prefs[KEY_DEBUG_STATE],
            cachedGitHubJson = prefs[KEY_GH_CACHE],
            cachedIsRaining = prefs[KEY_RAIN_CACHE] ?: false
        )
    }

    suspend fun saveSettings(
        context: Context,
        username: String,
        workStart: Int,
        workEnd: Int,
        showSpeech: Boolean,
        darkPaper: Boolean,
        enableWeekend: Boolean,
        enableRainy: Boolean
    ) {
        context.stickmanDataStore.edit { prefs ->
            prefs[KEY_USERNAME] = username.trim().ifBlank { "ashadmuneer" }
            prefs[KEY_WORK_START] = workStart
            prefs[KEY_WORK_END] = workEnd
            prefs[KEY_SHOW_SPEECH] = showSpeech
            prefs[KEY_DARK_PAPER] = darkPaper
            prefs[KEY_WEEKEND] = enableWeekend
            prefs[KEY_RAINY] = enableRainy
        }
    }

    suspend fun recordTap(context: Context) {
        context.stickmanDataStore.edit { prefs ->
            val nextIdx = ((prefs[KEY_TAP_INDEX] ?: -1) + 1) % DEV_ONE_LINERS.size
            prefs[KEY_TAP_INDEX] = nextIdx
            prefs[KEY_LAST_TAP] = System.currentTimeMillis()
        }
    }

    suspend fun setDebugState(context: Context, state: StickmanState?) {
        context.stickmanDataStore.edit { prefs ->
            if (state == null) prefs.remove(KEY_DEBUG_STATE)
            else prefs[KEY_DEBUG_STATE] = state.name
        }
    }

    suspend fun saveGitHubCache(context: Context, snapshot: GitHubSnapshot) {
        val daysArray = JSONArray().apply {
            snapshot.last7Days.forEach { d ->
                put(JSONObject().apply {
                    put("dateKey", d.dateKey)
                    put("dayLetter", d.dayLetter)
                    put("count", d.count)
                })
            }
        }
        val root = JSONObject().apply {
            put("username", snapshot.username)
            put("todayCommits", snapshot.todayCommits)
            put("streakDays", snapshot.streakDays)
            put("last7Days", daysArray)
        }
        context.stickmanDataStore.edit { it[KEY_GH_CACHE] = root.toString() }
    }

    suspend fun saveRainCache(context: Context, isRaining: Boolean) {
        context.stickmanDataStore.edit { it[KEY_RAIN_CACHE] = isRaining }
    }

    fun parseGitHubCache(raw: String?, fallbackUsername: String): GitHubSnapshot {
        if (raw.isNullOrBlank()) {
            return GitHubSnapshot(username = fallbackUsername, isOffline = true)
        }
        return runCatching {
            val obj = JSONObject(raw)
            val arr = obj.optJSONArray("last7Days") ?: JSONArray()
            val days = (0 until arr.length()).map { i ->
                val item = arr.getJSONObject(i)
                DayContribution(
                    dateKey = item.optString("dateKey"),
                    dayLetter = item.optString("dayLetter"),
                    count = item.optInt("count")
                )
            }
            GitHubSnapshot(
                username = obj.optString("username", fallbackUsername),
                todayCommits = obj.optInt("todayCommits"),
                streakDays = obj.optInt("streakDays"),
                last7Days = days,
                isOffline = true
            )
        }.getOrElse { GitHubSnapshot(username = fallbackUsername, isOffline = true) }
    }
}
