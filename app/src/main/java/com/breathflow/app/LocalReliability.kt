package com.breathflow.app

/**
 * Local production-hardening primitives for a fully offline app.
 *
 * BreathFlow has no server, account, network, SQL or cookies (the manifest
 * requests no INTERNET permission), so the server-side items from a typical
 * production checklist map to on-device equivalents here: a bounded cache
 * instead of Redis, idempotency keys + a rate limiter around session
 * recording, a circuit breaker around the device TTS engine, structured
 * on-device logging instead of shipped telemetry, and a local p95 tracker
 * instead of server latency monitoring. Nothing in this file leaves the
 * phone; log fields must stay counts/enums, never personal data.
 */

/** Bounded least-recently-used cache (the on-device stand-in for a cache tier). */
class BoundedCache<K, V>(private val maxEntries: Int) {
    init { require(maxEntries > 0) { "maxEntries must be positive" } }

    private val map = object : LinkedHashMap<K, V>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>?): Boolean =
            size > maxEntries
    }

    @Synchronized fun get(key: K): V? = map[key]

    @Synchronized fun put(key: K, value: V) { map[key] = value }

    @Synchronized fun clear() = map.clear()

    @Synchronized fun size(): Int = map.size
}

/** Normalises a search query so debounced lookups compare cleanly. */
fun normalizeSearchQuery(raw: String): String =
    raw.trim().lowercase().replace(Regex("\\s+"), " ")

/** Case-insensitive technique search over name, origin and summary. */
fun searchTechniques(query: String, catalogue: List<Technique> = allTechniques): List<Technique> {
    val q = normalizeSearchQuery(query)
    if (q.isEmpty()) return catalogue
    val terms = q.split(" ")
    return catalogue.filter { technique ->
        val haystack = "${technique.name} ${technique.origin} ${technique.summary}".lowercase()
        terms.all { it in haystack }
    }
}

/** One page of a local list (the on-device stand-in for API pagination). */
fun <T> pageOf(items: List<T>, visibleCount: Int): List<T> =
    if (visibleCount <= 0) emptyList() else items.take(visibleCount)

/** Nearest-rank percentile; null when there are no samples. */
fun percentile(samples: List<Long>, percent: Double): Long? {
    if (samples.isEmpty()) return null
    val sorted = samples.sorted()
    val rank = kotlin.math.ceil(percent / 100.0 * sorted.size).toInt().coerceIn(1, sorted.size)
    return sorted[rank - 1]
}

/**
 * Bounded in-memory latency tracker (local p95 monitoring). Samples are
 * durations only — no user data — and are never persisted or sent anywhere.
 */
class PerfTracker(private val maxSamplesPerOperation: Int = 200) {
    private val samples = HashMap<String, ArrayDeque<Long>>()

    @Synchronized
    fun record(operation: String, durationMs: Long) {
        val deque = samples.getOrPut(operation) { ArrayDeque() }
        deque.addLast(durationMs.coerceAtLeast(0))
        while (deque.size > maxSamplesPerOperation) deque.removeFirst()
    }

    @Synchronized
    fun p95(operation: String): Long? = percentile(samples[operation]?.toList() ?: emptyList(), 95.0)

    @Synchronized
    fun sampleCount(operation: String): Int = samples[operation]?.size ?: 0

    /** Times [block], records it under [operation], and returns its result. */
    inline fun <T> measure(operation: String, block: () -> T): T {
        val start = System.nanoTime()
        try {
            return block()
        } finally {
            record(operation, (System.nanoTime() - start) / 1_000_000)
        }
    }
}

/** Process-wide tracker for local operations (history parse, search, …). */
val localPerf = PerfTracker()

/**
 * Structured, bounded, on-device event log (the offline stand-in for
 * structured logging / OpenTelemetry). Events are `name + key=value` pairs
 * rendered as one JSON object per line; callers pass only counts and enum
 * names. The ring buffer is memory-only and capped.
 */
object LocalLog {
    private const val MAX_ENTRIES = 100
    private val entries = ArrayDeque<String>()

    @Synchronized
    fun event(name: String, fields: Map<String, String> = emptyMap()) {
        val rendered = buildString {
            append("{\"event\":").append(jsonString(name))
            fields.forEach { (key, value) ->
                append(",").append(jsonString(key)).append(":").append(jsonString(value))
            }
            append("}")
        }
        entries.addLast(rendered)
        while (entries.size > MAX_ENTRIES) entries.removeFirst()
    }

    @Synchronized
    fun snapshot(): List<String> = entries.toList()

    @Synchronized
    fun clear() = entries.clear()

    internal fun jsonString(value: String): String = buildString {
        append('"')
        value.forEach { c ->
            when (c) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (c < ' ') append("\\u%04x".format(c.code)) else append(c)
            }
        }
        append('"')
    }
}

/**
 * Circuit breaker for a flaky local dependency (the device TTS engine):
 * after [failureThreshold] consecutive failures it opens for [cooldownMs],
 * during which calls are skipped and the fallback (chimes + on-screen cues)
 * carries the session. One trial call is allowed after the cooldown.
 */
class CircuitBreaker(
    private val failureThreshold: Int = 3,
    private val cooldownMs: Long = 60_000,
    private val clock: () -> Long = System::currentTimeMillis
) {
    private var consecutiveFailures = 0
    private var openedAtMs: Long? = null

    @Synchronized
    fun allowRequest(): Boolean {
        val openedAt = openedAtMs ?: return true
        return clock() - openedAt >= cooldownMs
    }

    @Synchronized
    fun recordSuccess() {
        consecutiveFailures = 0
        openedAtMs = null
    }

    @Synchronized
    fun recordFailure() {
        consecutiveFailures++
        if (consecutiveFailures >= failureThreshold) openedAtMs = clock()
    }

    @Synchronized
    fun isOpen(): Boolean = !allowRequest()
}

/**
 * Idempotency keys for session recording: the same finished practice can be
 * reported by both the completion effect and the End button, but is stored
 * exactly once per key. Bounded so keys cannot grow without limit.
 */
class IdempotencyGuard(private val maxKeys: Int = 64) {
    private val claimed = LinkedHashSet<String>()

    /** True the first time [key] is claimed, false for every repeat. */
    @Synchronized
    fun claim(key: String): Boolean {
        if (key.isBlank() || key in claimed) return false
        claimed.add(key)
        while (claimed.size > maxKeys) claimed.remove(claimed.first())
        return true
    }
}

/** Sliding-window rate limiter for local writes (session recording). */
class RateLimiter(
    private val maxEvents: Int,
    private val windowMs: Long,
    private val clock: () -> Long = System::currentTimeMillis
) {
    private val events = ArrayDeque<Long>()

    /** True (and counts the event) when under the limit, false when over it. */
    @Synchronized
    fun tryAcquire(): Boolean {
        val now = clock()
        while (events.isNotEmpty() && now - events.first() >= windowMs) events.removeFirst()
        if (events.size >= maxEvents) return false
        events.addLast(now)
        return true
    }
}

/** Aggregated practice stats, computed in one pass over the history. */
data class HistoryStats(
    val streakDays: Int,
    val totalSessions: Int,
    val totalMinutes: Int,
    val practisedToday: Boolean
)

/** Single-pass stats (replaces separate history parses per stat — the N+1 fix). */
fun historyStats(records: List<SessionRecord>, todayEpochDay: Long): HistoryStats {
    if (records.isEmpty()) return HistoryStats(0, 0, 0, false)
    val days = HashSet<Long>()
    var totalSeconds = 0
    records.forEach { record ->
        days.add(record.epochDay)
        totalSeconds += record.seconds
    }
    var day = todayEpochDay
    if (day !in days) day -= 1 // today not practised yet — streak alive until midnight
    var streak = 0
    while (day in days) {
        streak++
        day--
    }
    return HistoryStats(
        streakDays = streak,
        totalSessions = records.size,
        totalMinutes = totalSeconds / 60,
        practisedToday = todayEpochDay in days
    )
}

/**
 * Validated codec for the stored history string. Decoding rejects corrupt or
 * out-of-bounds entries instead of trusting stored text blindly (the local
 * stand-in for parameterised queries / input validation — there is no SQL).
 */
object HistoryCodec {
    const val MAX_SESSIONS = 400
    private val techniqueIdPattern = Regex("[a-z0-9_-]{1,40}")

    fun encode(records: List<SessionRecord>): String =
        records.takeLast(MAX_SESSIONS).joinToString(";") { record ->
            "${record.epochDay}|${record.techniqueId}|${record.seconds}|${record.rounds}"
        }

    /** Oldest-first records; malformed entries are dropped, never crash. */
    fun decode(raw: String): List<SessionRecord> {
        if (raw.isBlank()) return emptyList()
        return raw.split(";").mapNotNull { part ->
            val fields = part.split("|")
            if (fields.size != 4) return@mapNotNull null
            val epochDay = fields[0].toLongOrNull() ?: return@mapNotNull null
            val techniqueId = fields[1]
            val seconds = fields[2].toIntOrNull() ?: return@mapNotNull null
            val rounds = fields[3].toIntOrNull() ?: return@mapNotNull null
            if (epochDay !in 0..100_000) return@mapNotNull null
            if (!techniqueIdPattern.matches(techniqueId)) return@mapNotNull null
            if (seconds !in 0..86_400 || rounds !in 0..10_000) return@mapNotNull null
            SessionRecord(epochDay, techniqueId, seconds, rounds)
        }.takeLast(MAX_SESSIONS)
    }

    /** Machine-readable JSON backup of the history (user-initiated export). */
    fun exportJson(records: List<SessionRecord>): String = buildString {
        append("{\"app\":\"BreathFlow\",\"backupVersion\":1,\"sessions\":[")
        records.forEachIndexed { index, record ->
            if (index > 0) append(",")
            append("{\"epochDay\":").append(record.epochDay)
            append(",\"techniqueId\":").append(LocalLog.jsonString(record.techniqueId))
            append(",\"seconds\":").append(record.seconds)
            append(",\"rounds\":").append(record.rounds)
            append("}")
        }
        append("]}")
    }
}
