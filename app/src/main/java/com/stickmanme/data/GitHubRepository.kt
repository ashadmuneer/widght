package com.stickmanme.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

/**
 * Fetches public GitHub activity with zero login and zero API keys.
 * Falls back gracefully to the last cached snapshot when offline or rate-limited.
 */
object GitHubRepository {

    suspend fun fetchActivity(context: Context, username: String): GitHubSnapshot =
        withContext(Dispatchers.IO) {
            val cleanUser = username.trim().replace(Regex("[^a-zA-Z0-9-]"), "").ifBlank { "ashadmuneer" }
            val prefs = StickmanPreferences.read(context)

            runCatching {
                val url = URL("https://api.github.com/users/$cleanUser/events/public?per_page=100")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 6_000
                    readTimeout = 6_000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "StickmanMe-AndroidWidget")
                }

                if (conn.responseCode !in 200..299) {
                    error("GitHub HTTP ${conn.responseCode}")
                }

                val body = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()

                val snapshot = parseEventsJson(cleanUser, body)
                StickmanPreferences.saveGitHubCache(context, snapshot)
                snapshot
            }.getOrElse {
                // Offline-first fallback: keep the stickman alive using the cached data.
                StickmanPreferences.parseGitHubCache(prefs.cachedGitHubJson, cleanUser)
            }
        }

    private fun parseEventsJson(username: String, json: String): GitHubSnapshot {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val countsByDate = mutableMapOf<LocalDate, Int>()
        val events = JSONArray(json)

        for (i in 0 until events.length()) {
            val ev = events.getJSONObject(i)
            val createdAt = ev.optString("created_at")
            if (createdAt.isBlank()) continue

            val eventDate = Instant.parse(createdAt).atZone(zone).toLocalDate()
            when (ev.optString("type")) {
                "PushEvent" -> {
                    val payload = ev.optJSONObject("payload")
                    val size = payload?.optInt("size", 0) ?: 0
                    val commitArr = payload?.optJSONArray("commits")?.length() ?: 0
                    val delta = when {
                        size > 0 -> size
                        commitArr > 0 -> commitArr
                        else -> 1
                    }
                    countsByDate[eventDate] = (countsByDate[eventDate] ?: 0) + delta
                }
                "PullRequestEvent", "CreateEvent", "IssuesEvent" -> {
                    countsByDate[eventDate] = (countsByDate[eventDate] ?: 0) + 1
                }
            }
        }

        val last7Days = (6 downTo 0).map { offset ->
            val day = today.minusDays(offset.toLong())
            DayContribution(
                dateKey = day.toString(),
                dayLetter = day.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                count = countsByDate[day] ?: 0
            )
        }

        // Streak counts consecutive active days ending today (or yesterday if today is open)
        var streak = 0
        var cursor = if ((countsByDate[today] ?: 0) > 0) today else today.minusDays(1)
        while (streak < 60 && (countsByDate[cursor] ?: 0) > 0) {
            streak++
            cursor = cursor.minusDays(1)
        }

        return GitHubSnapshot(
            username = username,
            todayCommits = countsByDate[today] ?: 0,
            streakDays = streak,
            last7Days = last7Days,
            isOffline = false
        )
    }
}
