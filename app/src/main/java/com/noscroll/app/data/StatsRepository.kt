package com.noscroll.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

data class DayRecord(
    val day: String,
    val seconds: Long,
    val videos: Int,
    val blocked: Int
)

data class BlockEvent(
    val at: Long,
    val reason: String,
    val target: SocialApp? = null
)

data class StatsSnapshot(
    val today: DayRecord,
    val todayByTarget: Map<SocialApp, DayRecord>,
    val history: List<DayRecord>,
    val lifetimeBlocked: Int,
    val totalSeconds: Long,
    val totalVideos: Int,
    val recentBlocks: List<BlockEvent>,
    val eventsAnalyzed: Long,
    val detections: Long,
    val lastMatch: String?,
    val lastMatchAt: Long,
    val lastTarget: SocialApp?,
    val lastBlockAt: Long
) {
    fun aggregate(days: Int): DayRecord {
        val start = LocalDate.now().minusDays((days - 1).coerceAtLeast(0).toLong()).toString()
        val chosen = (history.filter { it.day >= start } + today).distinctBy { it.day }
        return DayRecord(
            day = today.day,
            seconds = chosen.sumOf { it.seconds },
            videos = chosen.sumOf { it.videos },
            blocked = chosen.sumOf { it.blocked }
        )
    }

    fun targetToday(app: SocialApp): DayRecord =
        todayByTarget[app] ?: DayRecord(today.day, 0L, 0, 0)
}

class StatsRepository(context: Context) {

    private val prefs = context.getSharedPreferences("noscroll_stats", Context.MODE_PRIVATE)
    private val lock = Any()
    private var lastPersistAt = 0L

    private var history: MutableList<DayRecord> = mutableListOf()
    private var recentBlocks: MutableList<BlockEvent> = mutableListOf()
    private var lifetimeBlocked = 0
    private var totalSeconds = 0L
    private var totalVideos = 0
    private var eventsAnalyzed = 0L
    private var detections = 0L
    private var lastMatch: String? = null
    private var lastMatchAt = 0L
    private var lastTarget: SocialApp? = null
    private var lastBlockAt = 0L
    private var today = emptyToday()
    private var todayByTarget: MutableMap<SocialApp, DayRecord> = mutableMapOf()

    private val _flow = MutableStateFlow(loadAndSnapshot())
    val flow: StateFlow<StatsSnapshot> = _flow.asStateFlow()

    fun get(): StatsSnapshot = _flow.value

    fun ensureDay() {
        synchronized(lock) {
            val nowDay = LocalDate.now().toString()
            if (today.day == nowDay) return
            rotateToday()
            publish(force = true)
        }
    }

    fun addSeconds(app: SocialApp, delta: Long) {
        if (delta <= 0) return
        synchronized(lock) {
            ensureDayLocked()
            today = today.copy(seconds = today.seconds + delta)
            val target = targetRecordLocked(app)
            todayByTarget[app] = target.copy(seconds = target.seconds + delta)
            totalSeconds += delta
            publish(force = System.currentTimeMillis() - lastPersistAt > 5_000L)
        }
    }

    fun addVideo(app: SocialApp) {
        synchronized(lock) {
            ensureDayLocked()
            today = today.copy(videos = today.videos + 1)
            val target = targetRecordLocked(app)
            todayByTarget[app] = target.copy(videos = target.videos + 1)
            totalVideos += 1
            publish(force = true)
        }
    }

    fun addBlock(app: SocialApp, reason: String) {
        synchronized(lock) {
            ensureDayLocked()
            today = today.copy(blocked = today.blocked + 1)
            val target = targetRecordLocked(app)
            todayByTarget[app] = target.copy(blocked = target.blocked + 1)
            lifetimeBlocked += 1
            lastBlockAt = System.currentTimeMillis()
            recentBlocks.add(BlockEvent(lastBlockAt, reason, app))
            while (recentBlocks.size > 50) recentBlocks.removeAt(0)
            publish(force = true)
        }
    }

    fun recordEvent() {
        synchronized(lock) {
            eventsAnalyzed += 1
        }
    }

    fun recordDetection(app: SocialApp, matchedId: String?) {
        synchronized(lock) {
            detections += 1
            lastTarget = app
            if (matchedId != null) {
                lastMatch = matchedId
                lastMatchAt = System.currentTimeMillis()
            }
            _flow.value = snapshot()
            if (System.currentTimeMillis() - lastPersistAt > 10_000L) {
                persist()
                lastPersistAt = System.currentTimeMillis()
            }
        }
    }

    fun resetToday() {
        synchronized(lock) {
            today = emptyToday()
            todayByTarget = mutableMapOf()
            publish(force = true)
        }
    }

    fun resetAll() {
        synchronized(lock) {
            prefs.edit().clear().apply()
            history = mutableListOf()
            recentBlocks = mutableListOf()
            lifetimeBlocked = 0
            totalSeconds = 0L
            totalVideos = 0
            eventsAnalyzed = 0L
            detections = 0L
            lastMatch = null
            lastMatchAt = 0L
            lastTarget = null
            lastBlockAt = 0L
            today = emptyToday()
            todayByTarget = mutableMapOf()
            publish(force = true)
        }
    }

    private fun ensureDayLocked() {
        val nowDay = LocalDate.now().toString()
        if (today.day != nowDay) {
            rotateToday()
        }
    }

    private fun targetRecordLocked(app: SocialApp): DayRecord {
        val existing = todayByTarget[app]
        return if (existing != null && existing.day == today.day) {
            existing
        } else {
            DayRecord(today.day, 0L, 0, 0)
        }
    }

    private fun rotateToday() {
        if (today.seconds > 0 || today.videos > 0 || today.blocked > 0) {
            history.removeAll { it.day == today.day }
            history.add(today)
            history.sortBy { it.day }
            while (history.size > 30) history.removeAt(0)
        }
        today = emptyToday()
        todayByTarget = mutableMapOf()
    }

    private fun publish(force: Boolean) {
        _flow.value = snapshot()
        val now = System.currentTimeMillis()
        if (force || now - lastPersistAt > 5_000L) {
            lastPersistAt = now
            persist()
        }
    }

    private fun snapshot() = StatsSnapshot(
        today = today,
        todayByTarget = todayByTarget.toMap(),
        history = history.toList(),
        lifetimeBlocked = lifetimeBlocked,
        totalSeconds = totalSeconds,
        totalVideos = totalVideos,
        recentBlocks = recentBlocks.toList(),
        eventsAnalyzed = eventsAnalyzed,
        detections = detections,
        lastMatch = lastMatch,
        lastMatchAt = lastMatchAt,
        lastTarget = lastTarget,
        lastBlockAt = lastBlockAt
    )

    private fun loadAndSnapshot(): StatsSnapshot {
        today = DayRecord(
            day = prefs.getString("today_day", LocalDate.now().toString())
                ?: LocalDate.now().toString(),
            seconds = prefs.getLong("today_seconds", 0L),
            videos = prefs.getInt("today_videos", 0),
            blocked = prefs.getInt("today_blocked", 0)
        )
        history = parseHistory(prefs.getString("history", "[]"))
        recentBlocks = parseBlocks(prefs.getString("recent_blocks", "[]"))
        lifetimeBlocked = prefs.getInt("lifetime_blocked", 0)
        totalSeconds = prefs.getLong("total_seconds", 0L)
        totalVideos = prefs.getInt("total_videos", 0)
        eventsAnalyzed = prefs.getLong("events", 0L)
        detections = prefs.getLong("detections", 0L)
        lastMatch = prefs.getString("last_match", null)
        lastMatchAt = prefs.getLong("last_match_at", 0L)
        lastTarget = SocialApp.entries.firstOrNull {
            it.key == prefs.getString("last_target", null)
        }
        lastBlockAt = prefs.getLong("last_block_at", 0L)

        var migratedTargets = false
        if (prefs.contains("today_targets")) {
            todayByTarget = parseTargets(prefs.getString("today_targets", "[]"))
        } else {
            todayByTarget = mutableMapOf()
            if (today.seconds > 0 || today.videos > 0 || today.blocked > 0) {
                todayByTarget[SocialApp.YOUTUBE] = today
            }
            migratedTargets = true
        }

        if (today.day != LocalDate.now().toString()) {
            rotateToday()
            persist()
        } else if (migratedTargets) {
            persist()
        }
        return snapshot()
    }

    private fun persist() {
        val historyJson = JSONArray()
        history.forEach { d ->
            historyJson.put(JSONObject().apply {
                put("d", d.day)
                put("s", d.seconds)
                put("v", d.videos)
                put("b", d.blocked)
            })
        }
        val targetsJson = JSONArray()
        todayByTarget.forEach { (app, d) ->
            targetsJson.put(JSONObject().apply {
                put("a", app.key)
                put("d", d.day)
                put("s", d.seconds)
                put("v", d.videos)
                put("b", d.blocked)
            })
        }
        val blocksJson = JSONArray()
        recentBlocks.forEach { b ->
            blocksJson.put(JSONObject().apply {
                put("t", b.at)
                put("r", b.reason)
                put("a", b.target?.key)
            })
        }
        prefs.edit()
            .putString("today_day", today.day)
            .putLong("today_seconds", today.seconds)
            .putInt("today_videos", today.videos)
            .putInt("today_blocked", today.blocked)
            .putString("today_targets", targetsJson.toString())
            .putString("history", historyJson.toString())
            .putString("recent_blocks", blocksJson.toString())
            .putInt("lifetime_blocked", lifetimeBlocked)
            .putLong("total_seconds", totalSeconds)
            .putInt("total_videos", totalVideos)
            .putLong("events", eventsAnalyzed)
            .putLong("detections", detections)
            .putString("last_match", lastMatch)
            .putLong("last_match_at", lastMatchAt)
            .putString("last_target", lastTarget?.key)
            .putLong("last_block_at", lastBlockAt)
            .apply()
    }

    private fun parseHistory(raw: String?): MutableList<DayRecord> {
        val out = mutableListOf<DayRecord>()
        runCatching {
            val arr = JSONArray(raw ?: "[]")
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    DayRecord(
                        day = o.getString("d"),
                        seconds = o.optLong("s"),
                        videos = o.optInt("v"),
                        blocked = o.optInt("b")
                    )
                )
            }
        }
        return out
    }

    private fun parseTargets(raw: String?): MutableMap<SocialApp, DayRecord> {
        val out = mutableMapOf<SocialApp, DayRecord>()
        runCatching {
            val arr = JSONArray(raw ?: "[]")
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val app = SocialApp.entries.firstOrNull { it.key == o.optString("a") } ?: continue
                out[app] = DayRecord(
                    day = o.optString("d", LocalDate.now().toString()),
                    seconds = o.optLong("s"),
                    videos = o.optInt("v"),
                    blocked = o.optInt("b")
                )
            }
        }
        return out
    }

    private fun parseBlocks(raw: String?): MutableList<BlockEvent> {
        val out = mutableListOf<BlockEvent>()
        runCatching {
            val arr = JSONArray(raw ?: "[]")
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    BlockEvent(
                        at = o.optLong("t"),
                        reason = o.optString("r"),
                        target = SocialApp.entries.firstOrNull { it.key == o.optString("a") }
                    )
                )
            }
        }
        return out
    }

    private fun emptyToday(): DayRecord =
        DayRecord(LocalDate.now().toString(), 0L, 0, 0)
}
