package com.breathflow.app

import android.content.Context
import java.util.TimeZone

/** One finished practice, kept on-device only. Nothing ever leaves the phone. */
data class SessionRecord(
    val epochDay: Long,
    val techniqueId: String,
    val seconds: Int,
    val rounds: Int
)

/** Remembers the user's settings, streak and session history between launches. */
class Prefs(context: Context) {

    private val sp = context.getSharedPreferences("breathflow", Context.MODE_PRIVATE)

    var lastTechniqueId: String?
        get() = sp.getString("last_technique", null)
        set(value) { sp.edit().putString("last_technique", value).apply() }

    var pace: Pace
        get() = Pace.entries.getOrElse(sp.getInt("pace", 1)) { Pace.NORMAL }
        set(value) { sp.edit().putInt("pace", value.ordinal).apply() }

    /** Session length in minutes. 0 means open-ended. */
    var lengthMinutes: Int
        get() = sp.getInt("length", 0)
        set(value) { sp.edit().putInt("length", value).apply() }

    var voiceOn: Boolean
        get() = sp.getBoolean("voice", true)
        set(value) { sp.edit().putBoolean("voice", value).apply() }

    var soundOn: Boolean
        get() = sp.getBoolean("sound", true)
        set(value) { sp.edit().putBoolean("sound", value).apply() }

    var hapticsOn: Boolean
        get() = sp.getBoolean("haptics", true)
        set(value) { sp.edit().putBoolean("haptics", value).apply() }

    // ---- Streaks & history (light, on-device) ----

    fun recordSession(techniqueId: String, seconds: Int, rounds: Int) {
        if (seconds < 20) return  // a tap in and out is not a practice
        val entry = "${todayEpochDay()}|$techniqueId|$seconds|$rounds"
        val existing = sp.getString(KEY_HISTORY, "") ?: ""
        val joined = if (existing.isEmpty()) entry else "$existing;$entry"
        // Keep the most recent 400 sessions — years of daily practice.
        val trimmed = joined.split(";").takeLast(400).joinToString(";")
        sp.edit().putString(KEY_HISTORY, trimmed).apply()
    }

    fun history(): List<SessionRecord> {
        val raw = sp.getString(KEY_HISTORY, "") ?: ""
        if (raw.isEmpty()) return emptyList()
        return raw.split(";").mapNotNull { part ->
            val f = part.split("|")
            if (f.size != 4) null
            else SessionRecord(
                epochDay = f[0].toLongOrNull() ?: return@mapNotNull null,
                techniqueId = f[1],
                seconds = f[2].toIntOrNull() ?: 0,
                rounds = f[3].toIntOrNull() ?: 0
            )
        }.reversed()  // newest first
    }

    /** Consecutive days practised, counting today (or yesterday if today is still to come). */
    fun streakDays(): Int {
        val days = history().map { it.epochDay }.toSet()
        if (days.isEmpty()) return 0
        var day = todayEpochDay()
        if (day !in days) {
            day -= 1  // today not practised yet — the streak is alive until midnight
            if (day !in days) return 0
        }
        var streak = 0
        while (day in days) {
            streak++
            day--
        }
        return streak
    }

    fun practisedToday(): Boolean =
        history().any { it.epochDay == todayEpochDay() }

    fun totalSessions(): Int = history().size

    fun totalMinutes(): Int = history().sumOf { it.seconds } / 60

    /** Deletes every recorded session and streak. Settings are kept. */
    fun deleteHistory() {
        sp.edit().remove(KEY_HISTORY).apply()
    }

    /** Deletes all local BreathFlow data: history, streaks and settings. */
    fun deleteAllData() {
        sp.edit().clear().apply()
    }

    /**
     * A portable copy of the practice history as plain text, for the
     * system share sheet. Nothing is uploaded anywhere by the app itself.
     */
    fun exportHistoryText(): String {
        val records = history().reversed() // oldest first
        if (records.isEmpty()) return "BreathFlow practice history\n\nNo sessions recorded yet."
        val names = allTechniques.associate { it.id to it.name }
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }
        val lines = records.map { r ->
            val date = fmt.format(java.util.Date(r.epochDay * 86_400_000L))
            val name = names[r.techniqueId] ?: r.techniqueId
            "$date · $name · ${r.seconds / 60}:${"%02d".format(r.seconds % 60)} · ${r.rounds} rounds"
        }
        return "BreathFlow practice history\n" +
            "${records.size} sessions · ${totalMinutes()} minutes total\n\n" +
            lines.joinToString("\n")
    }

    private companion object {
        const val KEY_HISTORY = "history_v1"

        /** Days since the epoch for *today in the phone's own timezone*. */
        fun todayEpochDay(): Long {
            val now = System.currentTimeMillis()
            val offset = TimeZone.getDefault().getOffset(now)
            return Math.floorDiv(now + offset, 86_400_000L)
        }
    }
}
