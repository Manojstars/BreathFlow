package com.breathflow.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Guards the local production-hardening primitives (offline equivalents). */
class LocalReliabilityTest {

    @Test
    fun boundedCacheEvictsLeastRecentlyUsed() {
        val cache = BoundedCache<String, Int>(maxEntries = 2)
        cache.put("a", 1); cache.put("b", 2)
        assertEquals(1, cache.get("a")) // a now most-recent
        cache.put("c", 3)
        assertNull(cache.get("b"))
        assertEquals(1, cache.get("a"))
        assertEquals(3, cache.get("c"))
        assertEquals(2, cache.size())
    }

    @Test
    fun searchIsNormalisedAndMultiTerm() {
        assertEquals(allTechniques.size, searchTechniques("   ").size)
        assertTrue(searchTechniques("BOX").any { it.id == "box" })
        assertTrue(searchTechniques("  yoga   breath ").isNotEmpty())
        assertTrue(searchTechniques("zzzz-not-a-practice").isEmpty())
        assertEquals("box breathing", normalizeSearchQuery("  Box   Breathing "))
    }

    @Test
    fun paginationReturnsOnePage() {
        val items = (1..100).toList()
        assertEquals(30, pageOf(items, 30).size)
        assertEquals(100, pageOf(items, 500).size)
        assertTrue(pageOf(items, 0).isEmpty())
    }

    @Test
    fun percentileAndP95() {
        assertNull(percentile(emptyList(), 95.0))
        assertEquals(95L, percentile((1L..100L).toList(), 95.0))
        val tracker = PerfTracker(maxSamplesPerOperation = 3)
        repeat(10) { tracker.record("op", it.toLong()) }
        assertEquals(3, tracker.sampleCount("op"))
        assertEquals(9L, tracker.p95("op"))
        assertNull(tracker.p95("never-measured"))
    }

    @Test
    fun structuredLogEscapesAndIsBounded() {
        LocalLog.clear()
        LocalLog.event("test_event", mapOf("note" to "a\"b\\c\nd"))
        val line = LocalLog.snapshot().single()
        assertTrue(line.startsWith("{\"event\":\"test_event\""))
        assertTrue(line.contains("\\\""))
        assertFalse(line.contains("\n"))
        repeat(150) { LocalLog.event("filler") }
        assertEquals(100, LocalLog.snapshot().size)
        LocalLog.clear()
    }

    @Test
    fun circuitBreakerOpensAndRecoversAfterCooldown() {
        var now = 0L
        val breaker = CircuitBreaker(failureThreshold = 3, cooldownMs = 60_000) { now }
        assertTrue(breaker.allowRequest())
        repeat(3) { breaker.recordFailure() }
        assertTrue(breaker.isOpen())
        assertFalse(breaker.allowRequest())
        now += 60_000
        assertTrue(breaker.allowRequest()) // trial call after cooldown
        breaker.recordSuccess()
        assertFalse(breaker.isOpen())
    }

    @Test
    fun idempotencyGuardClaimsOnce() {
        val guard = IdempotencyGuard(maxKeys = 2)
        assertTrue(guard.claim("run-1"))
        assertFalse(guard.claim("run-1"))
        assertFalse(guard.claim(""))
        assertTrue(guard.claim("run-2"))
        assertTrue(guard.claim("run-3")) // evicts run-1, still bounded
    }

    @Test
    fun rateLimiterEnforcesSlidingWindow() {
        var now = 0L
        val limiter = RateLimiter(maxEvents = 2, windowMs = 1_000) { now }
        assertTrue(limiter.tryAcquire())
        assertTrue(limiter.tryAcquire())
        assertFalse(limiter.tryAcquire())
        now += 1_000
        assertTrue(limiter.tryAcquire())
    }

    @Test
    fun historyStatsSinglePass() {
        val today = 20_000L
        val records = listOf(
            SessionRecord(today, "box", 300, 4),
            SessionRecord(today - 1, "box", 300, 4),
            SessionRecord(today - 2, "sigh", 120, 2),
            SessionRecord(today - 5, "sigh", 60, 1)
        )
        val stats = historyStats(records, today)
        assertEquals(3, stats.streakDays)
        assertEquals(4, stats.totalSessions)
        assertEquals(13, stats.totalMinutes)
        assertTrue(stats.practisedToday)
        // Streak survives until midnight when today is not practised yet.
        val yesterdayOnly = historyStats(listOf(SessionRecord(today - 1, "box", 300, 4)), today)
        assertEquals(1, yesterdayOnly.streakDays)
        assertFalse(yesterdayOnly.practisedToday)
        assertEquals(HistoryStats(0, 0, 0, false), historyStats(emptyList(), today))
    }

    @Test
    fun historyCodecRoundTripsAndRejectsCorruption() {
        val records = listOf(
            SessionRecord(20_000, "box", 300, 4),
            SessionRecord(20_001, "478", 240, 4)
        )
        assertEquals(records, HistoryCodec.decode(HistoryCodec.encode(records)))
        assertTrue(HistoryCodec.decode("").isEmpty())
        // Corrupt / out-of-bounds entries are dropped, valid ones survive.
        val mixed = "garbage;20000|box|300|4;-1|box|300|4;20001|BAD ID!|300|4;" +
            "20002|box|999999|4;20003|box|300|999999;20004|sigh|120|2"
        assertEquals(
            listOf(SessionRecord(20_000, "box", 300, 4), SessionRecord(20_004, "sigh", 120, 2)),
            HistoryCodec.decode(mixed)
        )
        // Cap keeps only the most recent sessions.
        val many = (1..500).map { SessionRecord(20_000L + it, "box", 60, 1) }
        assertEquals(HistoryCodec.MAX_SESSIONS, HistoryCodec.decode(HistoryCodec.encode(many)).size)
    }

    @Test
    fun jsonBackupIsWellFormed() {
        val json = HistoryCodec.exportJson(listOf(SessionRecord(20_000, "box", 300, 4)))
        assertTrue(json.startsWith("{\"app\":\"BreathFlow\",\"backupVersion\":1"))
        assertTrue(json.contains("\"techniqueId\":\"box\""))
        assertTrue(json.endsWith("]}"))
        assertTrue(HistoryCodec.exportJson(emptyList()).contains("\"sessions\":[]"))
    }
}
