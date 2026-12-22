package com.stickmanme.data

import java.time.DayOfWeek
import java.time.LocalDateTime

/**
 * Every mood & activity the stickman can display on your home screen.
 * Each state maps to a hand-drawn vector pose in StickmanCanvasRenderer.
 */
enum class StickmanState(
    val displayName: String,
    val speechLines: List<String>
) {
    SLEEPING("Sleeping", listOf("bug can wait till morning")),
    CHAI_TIME("Chai time", listOf("chai first, code later", "good morning, ship something")),
    DEEP_WORK("Deep work", listOf("in the zone, do not disturb")),
    LUNCH("Lunch", listOf("refuelling…")),
    DEBUGGING("Debugging", listOf("it worked on my machine", "one more console.log")),
    SIDE_PROJECT("Side project", listOf("building in public", "side project o'clock")),
    WIND_DOWN("Wind down", listOf("one last commit…")),
    COMMIT_CELEBRATION("Commit shipped", listOf("commit shipped ✓")),
    NO_COMMITS_LATE("No commits yet", listOf("no commits today… yet")),
    LOW_BATTERY("Low battery", listOf("I'm dying… charge me")),
    CHARGING("Charging", listOf("charging my powers")),
    WEEKEND_GAMING("Weekend gaming", listOf("ranked match, brb", "just one more round")),
    WEEKEND_HAMMOCK("Weekend hammock", listOf("zero tickets, pure bliss")),
    RAINY_DAY("Rainy day", listOf("deploying in the rain"));

    fun pickSpeech(seed: Int): String = speechLines[seed.mod(speechLines.size)]
}

/** Funny developer one-liners cycled on every tap. */
val DEV_ONE_LINERS = listOf(
    "works on my machine",
    "I don't always test, but when I do, I do it in production",
    "99 bugs in the code…",
    "it is a feature, not a bug",
    "just one quick refactor",
    "git push --force (pray)",
    "TODO: fix this later (2023)"
)

data class DayContribution(
    val dateKey: String,
    val dayLetter: String,
    val count: Int
)

data class GitHubSnapshot(
    val username: String = "ashadmuneer",
    val todayCommits: Int = 0,
    val streakDays: Int = 0,
    val last7Days: List<DayContribution> = emptyList(),
    val isOffline: Boolean = false
)

data class BatterySnapshot(
    val levelPct: Int = 80,
    val isCharging: Boolean = false
)

data class StickmanSnapshot(
    val state: StickmanState,
    val speechText: String,
    val greeting: String,
    val github: GitHubSnapshot,
    val battery: BatterySnapshot,
    val showSpeechBubbles: Boolean,
    val darkPaper: Boolean,
    val isWaving: Boolean = false
)

/**
 * Resolves the stickman's current state using a strict priority order:
 * 1. Debug override (for LinkedIn demo recordings)
 * 2. Charging or low battery (< 20%)
 * 3. Rainy-day weather nice-to-have
 * 4. Today's GitHub commit celebration / late-night empty box
 * 5. Weekend personality states (Saturday gaming, Sunday hammock)
 * 6. Time-of-day schedule
 */
object StateResolver {

    fun resolve(
        now: LocalDateTime,
        battery: BatterySnapshot,
        github: GitHubSnapshot,
        isRaining: Boolean,
        prefs: StickmanPrefsData
    ): StickmanState {
        prefs.forcedDebugState?.let { forcedName ->
            StickmanState.entries.firstOrNull { it.name == forcedName }?.let { return it }
        }

        if (battery.isCharging) return StickmanState.CHARGING
        if (battery.levelPct < 20) return StickmanState.LOW_BATTERY
        if (prefs.enableRainyState && isRaining) return StickmanState.RAINY_DAY

        val hour = now.hour
        if (github.todayCommits > 0 && hour in 9..21) {
            return StickmanState.COMMIT_CELEBRATION
        }
        if (github.todayCommits == 0 && hour >= 20) {
            return StickmanState.NO_COMMITS_LATE
        }

        if (prefs.enableWeekendStates && hour in 9..20) {
            when (now.dayOfWeek) {
                DayOfWeek.SATURDAY -> return StickmanState.WEEKEND_GAMING
                DayOfWeek.SUNDAY -> return StickmanState.WEEKEND_HAMMOCK
                else -> Unit
            }
        }

        return when (hour) {
            in 0..5 -> StickmanState.SLEEPING
            in 6..8 -> StickmanState.CHAI_TIME
            in 9..12 -> StickmanState.DEEP_WORK
            13 -> StickmanState.LUNCH
            in 14..17 -> StickmanState.DEBUGGING
            in 18..20 -> StickmanState.SIDE_PROJECT
            else -> StickmanState.WIND_DOWN
        }
    }

    fun greetingForHour(hour: Int): String = when {
        hour < 6 -> "late night"
        hour < 12 -> "good morning"
        hour < 17 -> "good afternoon"
        hour < 21 -> "good evening"
        else -> "winding down"
    }
}
