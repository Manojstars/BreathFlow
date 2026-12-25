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

    // Parsed-history cache: the raw stored string is the cache key, so any
    // write (here or after a reset) invalidates automatically. This replaces
    // re-parsing the whole history for every stat (streak, totals, today).
    private val historyCache = BoundedCache<String, List<SessionRecord>>(maxEntries = 1)
    private val recordGuard = IdempotencyGuard()
    private val recordLimiter = RateLimiter(maxEvents = 30, windowMs = 60 * 60 * 1000L)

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

    /**
     * Records one finished practice. [idempotencyKey] identifies the practice
     * run, so the completion effect and the End button reporting the same run
     * store it exactly once. Returns true when a session was stored.
     */
    fun recordSession(
        techniqueId: String,
        seconds: Int,
        rounds: Int,
        idempotencyKey: String? = null
    ): Boolean {
        if (seconds < 20) return false  // a tap in and out is not a practice
        if (idempotencyKey != null && !recordGuard.claim(idempotencyKey)) {
            LocalLog.event("session_record_duplicate_ignored")
            return false
        }
        if (!recordLimiter.tryAcquire()) {
            LocalLog.event("session_record_rate_limited")
            return false
        }
        val records = HistoryCodec.decode(sp.getString(KEY_HISTORY, "") ?: "") +
            SessionRecord(todayEpochDay(), techniqueId, seconds, rounds)
        sp.edit().putString(KEY_HISTORY, HistoryCodec.encode(records)).apply()
        historyCache.clear()
        LocalLog.event("session_recorded", mapOf("sessions" to records.size.toString()))
        return true
    }

    /** Newest-first history, parsed once and cached until the stored value changes. */
    fun history(): List<SessionRecord> {
        val raw = sp.getString(KEY_HISTORY, "") ?: ""
        historyCache.get(raw)?.let { return it }
        val parsed = localPerf.measure("history_parse") { HistoryCodec.decode(raw).reversed() }
        historyCache.put(raw, parsed)
        return parsed
    }

    /** All headline stats from a single pass over the (cached) history. */
    fun stats(): HistoryStats = historyStats(history(), todayEpochDay())

    /** Consecutive days practised, counting today (or yesterday if today is still to come). */
    fun streakDays(): Int = stats().streakDays

    fun practisedToday(): Boolean = stats().practisedToday

    fun totalSessions(): Int = stats().totalSessions

    fun totalMinutes(): Int = stats().totalMinutes

    /** Deletes every recorded session and streak. Settings are kept. */
    fun deleteHistory() {
        sp.edit().remove(KEY_HISTORY).apply()
        historyCache.clear()
        LocalLog.event("history_deleted")
    }

    /** Deletes all local BreathFlow data: history, streaks and settings. */
    fun deleteAllData() {
        sp.edit().clear().apply()
        historyCache.clear()
        LocalLog.event("all_data_deleted")
    }

    /** Machine-readable JSON backup, for the system share sheet. */
    fun exportHistoryJson(): String = HistoryCodec.exportJson(history().reversed())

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
