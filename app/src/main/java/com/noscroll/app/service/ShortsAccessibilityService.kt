package com.noscroll.app.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.noscroll.app.data.AppGraph
import com.noscroll.app.data.AppSettings
import com.noscroll.app.data.BlockMode
import com.noscroll.app.data.SocialApp
import com.noscroll.app.data.SocialRule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class ShortsAccessibilityService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val handler = Handler(Looper.getMainLooper())
    private val detector = SocialDetector()
    private val session = SessionTracker()

    private lateinit var overlay: BlockOverlay
    private lateinit var leaveController: LeaveController

    private var settings: AppSettings = AppSettings()
    private var settingsJob: Job? = null
    private var currentApp: SocialApp? = null
    private val pageTracker = PageTracker()
    private var lastIndexCheckAt = 0L

    private var lastEventScanAt = 0L
    private var lastWatchdogFullScanAt = 0L
    private var lastScrollCountAt = 0L
    private var lastSwipeCountAt = 0L
    private var ignoreScrollUntil = 0L
    private var suppressVideoUntil = 0L
    private var suppressApp: SocialApp? = null

    private val watchdog = object : Runnable {
        override fun run() {
            if (!isScreenInteractive()) {
                handler.postDelayed(this, 2_000L)
                return
            }

            ServiceHealth.onHeartbeat()
            ServiceHealth.onWatchdogTick()

            runCatching {
                val root = rootInActiveWindow
                val pkg = root?.packageName?.toString()
                val app = SocialApp.fromPackage(pkg)

                if (root != null && pkg != null && app != null) {
                    val rule = settings.rule(app)
                    if (rule.enabled) {
                        AppGraph.stats.ensureDay()
                        val now = SystemClock.elapsedRealtime()
                        val interval = if (app == SocialApp.YOUTUBE) {
                            YOUTUBE_FULL_SCAN_INTERVAL_MS
                        } else {
                            BETA_FULL_SCAN_INTERVAL_MS
                        }
                        val full = now - lastWatchdogFullScanAt >= interval
                        if (full) lastWatchdogFullScanAt = now
                        scanInternal(root, app, fullScan = full, addTime = true)
                    } else if (currentApp == app) {
                        session.reset()
                        currentApp = null
                    }
                } else if (pkg != null && pkg != packageName) {
                    session.reset()
                    currentApp = null
                }
            }.onFailure {
                Log.w(TAG, "watchdog scan failed", it)
            }

            handler.postDelayed(this, 1_000L)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        activeService = this
        settings = AppGraph.settings.get()
        overlay = BlockOverlay(this)
        leaveController = LeaveController(this, detector, overlay)
        ServiceHealth.onConnected()

        val info = AccessibilityServiceInfo().apply {
            eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or
                AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED or
                AccessibilityEvent.TYPE_VIEW_SCROLLED
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            flags = AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
            packageNames = SocialApp.allPackages.toTypedArray()
            notificationTimeout = 120L
        }
        serviceInfo = info

        settingsJob?.cancel()
        settingsJob = scope.launch {
            AppGraph.settings.flow.collect { latest ->
                val wasEnabled = settings.enabled
                settings = latest
                if (!latest.enabled) {
                    session.reset()
                    currentApp = null
                } else if (!wasEnabled) {
                    scanNow()
                }
            }
        }

        startWatchdog()
        handler.postDelayed({ scanNow() }, 250L)
        Log.i(TAG, "Service connected: ${SocialApp.allPackages.size} packages")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        val app = SocialApp.fromPackage(pkg) ?: return
        if (!settings.enabled) return
        if (!settings.rule(app).enabled) return

        val now = SystemClock.elapsedRealtime()
        when (event.eventType) {
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> handleScroll(event, app)
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED,
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> {
                if (now - lastEventScanAt < EVENT_SCAN_INTERVAL_MS) return
                lastEventScanAt = now
                scanFromEvent(app)
            }
        }
    }

    private fun scanNow() {
        runCatching {
            val root = rootInActiveWindow ?: return
            val app = SocialApp.fromPackage(root.packageName?.toString()) ?: return
            if (!settings.enabled || !settings.rule(app).enabled) return
            AppGraph.stats.ensureDay()
            lastWatchdogFullScanAt = SystemClock.elapsedRealtime()
            scanInternal(root, app, fullScan = true, addTime = false)
        }.onFailure {
            Log.w(TAG, "scanNow failed", it)
        }
    }

    private fun scanFromEvent(expected: SocialApp) {
        runCatching {
            val root = rootInActiveWindow ?: return
            val app = SocialApp.fromPackage(root.packageName?.toString()) ?: return
            if (app != expected) return
            if (!settings.enabled || !settings.rule(app).enabled) return
            AppGraph.stats.ensureDay()
            AppGraph.stats.recordEvent()
            scanInternal(root, app, fullScan = true, addTime = false)
        }.onFailure {
            Log.w(TAG, "event scan failed", it)
        }
    }

    private fun scanInternal(
        root: AccessibilityNodeInfo,
        app: SocialApp,
        fullScan: Boolean,
        addTime: Boolean
    ) {
        val rule = settings.rule(app)
        if (!rule.enabled) return

        val result = detector.detect(
            root,
            resources.displayMetrics.heightPixels,
            app,
            fullScan = fullScan
        )
        ServiceHealth.onScan(result.isShorts)

        if (!result.isShorts) {
            if (fullScan && currentApp == app && session.onShortsMissing()) {
                currentApp = null
                pageTracker.reset()
                Log.d(TAG, "${app.label} session ended")
            }
            return
        }

        if (currentApp != app) {
            session.reset()
            pageTracker.reset()
            currentApp = app
            lastWatchdogFullScanAt = 0L
        }

        val wasActive = session.isActive
        session.onShortsVisible()
        if (addTime) AppGraph.stats.addSeconds(app, 1)

        val pageIndex = activePageIndex(root, app)
        if (!wasActive) {
            pageTracker.set(app, pageIndex)
            AppGraph.stats.recordDetection(app, result.matchedId)
            Log.d(TAG, "${app.label} detected: ${result.matchedId} (${result.confidence})")
            onEntry(app, rule)
        } else {
            if (pageTracker.observe(app, pageIndex)) {
                Log.d(TAG, "${app.label} page changed: $pageIndex")
                val reason = countSwipeVideoStart(
                    app,
                    rule,
                    SystemClock.elapsedRealtime()
                )
                if (reason != null) {
                    block(app, reason)
                    return
                }
            }
            enforceActive(app, rule)
        }
    }

    private fun onEntry(app: SocialApp, rule: SocialRule) {
        val now = SystemClock.elapsedRealtime()
        if (app == suppressApp && now < suppressVideoUntil) return
        lastScrollCountAt = 0L
        lastSwipeCountAt = now
        ignoreScrollUntil = now + SCROLL_SETTLE_MS
        val reason = countVideoStart(app, rule)
        if (reason != null) {
            block(app, reason)
        }
    }

    /**
     * A swipe can reach us twice: as a pager item-index change and as TYPE_VIEW_SCROLLED.
     * Count it once; whichever signal arrives first wins.
     */
    private fun countSwipeVideoStart(app: SocialApp, rule: SocialRule, now: Long): String? {
        if (app == suppressApp && now < suppressVideoUntil) return null
        if (now - lastSwipeCountAt < SWIPE_COUNT_DEDUPE_MS) return null
        lastSwipeCountAt = now
        return countVideoStart(app, rule)
    }

    /**
     * Counts the video that just appeared, also when strict mode is about to block it.
     * The daily video limit is evaluated before the increment, so the limit still allows
     * exactly `dailyVideos` videos; the blocked attempt is counted as a started video.
     */
    private fun countVideoStart(app: SocialApp, rule: SocialRule): String? {
        val reason = limitReason(app, rule)
        AppGraph.stats.addVideo(app)
        Log.d(TAG, "${app.label} video start: ${AppGraph.stats.get().targetToday(app).videos}")
        return reason
    }

    private fun enforceActive(app: SocialApp, rule: SocialRule) {
        when (rule.mode) {
            BlockMode.RIGID -> block(app, "Modalità rigida attiva")
            BlockMode.TIME -> {
                if (AppGraph.stats.get().targetToday(app).seconds >= rule.dailyMinutes * 60L) {
                    block(app, "Limite giornaliero raggiunto")
                }
            }
            BlockMode.VIDEOS -> Unit
        }
    }

    private fun limitReason(app: SocialApp, rule: SocialRule): String? {
        val today = AppGraph.stats.get().targetToday(app)
        return when (rule.mode) {
            BlockMode.RIGID -> "Modalità rigida attiva"
            BlockMode.TIME -> {
                if (today.seconds >= rule.dailyMinutes * 60L) {
                    "Limite giornaliero raggiunto"
                } else null
            }
            BlockMode.VIDEOS -> {
                if (today.videos >= rule.dailyVideos) {
                    "Limite video raggiunto"
                } else null
            }
        }
    }

    private fun handleScroll(event: AccessibilityEvent, app: SocialApp) {
        if (!isPagerScroll(event, app)) return

        val now = SystemClock.elapsedRealtime()
        if (now < ignoreScrollUntil) return
        if (now - lastScrollCountAt < 900L) return

        if (!session.isActive || currentApp != app) {
            if (now - lastEventScanAt >= SCROLL_SCAN_INTERVAL_MS) {
                lastEventScanAt = now
                scanFromEvent(app)
            }
            return
        }

        val rule = settings.rule(app)
        lastScrollCountAt = now
        AppGraph.stats.ensureDay()
        val reason = countSwipeVideoStart(app, rule, now)
        if (reason != null) {
            block(app, reason)
        }
    }

    private fun isPagerScroll(event: AccessibilityEvent, app: SocialApp): Boolean {
        // The Beta surfaces use different/obfuscated pager classes. While the detector has an
        // active video session, a vertical scroll is the swipe to the next video.
        if (app != SocialApp.YOUTUBE) return true

        var node: AccessibilityNodeInfo? = event.source
        var depth = 0
        while (node != null && depth < 12) {
            val id = node.viewIdResourceName?.substringAfterLast('/')?.lowercase()
            if (id != null) {
                if (id in YOUTUBE_PAGER_IDS) return true
                if (id.contains("comment") ||
                    id.contains("engagement") ||
                    id.contains("sheet") ||
                    id.contains("dialog")
                ) {
                    return false
                }
            }
            node = node.parent
            depth++
        }
        // Source unknown or not identifiable: while the Shorts session is active the only
        // vertical surface in front is the reel pager, so count it.
        return event.source == null || (currentApp == app && session.isActive)
    }

    private fun activePageIndex(root: AccessibilityNodeInfo, app: SocialApp): Int? {
        val now = SystemClock.elapsedRealtime()
        if (app != SocialApp.YOUTUBE && now - lastIndexCheckAt < PAGE_INDEX_CHECK_MS) {
            return pageTracker.current(app)
        }
        lastIndexCheckAt = now
        return findActivePageIndex(root, app)
    }

    /**
     * Reads only structural pager metadata. YouTube's reel pager exposes the current page as
     * CollectionItemInfo.rowIndex on reel_player_page_container; the other apps often expose
     * the same metadata on their vertical pager. No visible text or video content is read.
     */
    private fun findActivePageIndex(root: AccessibilityNodeInfo, app: SocialApp): Int? {
        val pkg = root.packageName?.toString() ?: return null
        val minHeight = (resources.displayMetrics.heightPixels * 0.55f).toInt()
        val pager = if (app == SocialApp.YOUTUBE) {
            runCatching {
                root.findAccessibilityNodeInfosByViewId("$pkg:id/reel_recycler")
            }.getOrNull().orEmpty().firstOrNull { it.isVisibleToUser }
        } else {
            null
        }
        return largestItemIndex(pager ?: root, minHeight)
    }

    private fun largestItemIndex(root: AccessibilityNodeInfo, minHeight: Int): Int? {
        val queue = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
        queue.add(root to 0)
        var visited = 0
        var bestIndex: Int? = null
        var bestArea = 0
        while (queue.isNotEmpty() && visited < PAGE_INDEX_MAX_NODES) {
            val (node, depth) = queue.removeFirst()
            visited++
            if (depth > PAGE_INDEX_MAX_DEPTH) continue
            val item = node.collectionItemInfo
            if (item != null && node.isVisibleToUser) {
                val rect = android.graphics.Rect()
                node.getBoundsInScreen(rect)
                if (rect.height() >= minHeight) {
                    val key = when {
                        item.rowIndex >= 0 -> item.rowIndex
                        item.columnIndex >= 0 -> item.columnIndex
                        else -> -1
                    }
                    if (key >= 0) {
                        val area = rect.width() * rect.height()
                        if (area > bestArea) {
                            bestArea = area
                            bestIndex = key
                        }
                    }
                }
            }
            for (i in 0 until node.childCount) {
                val child = node.getChild(i) ?: continue
                queue.add(child to depth + 1)
            }
        }
        return bestIndex
    }

    private class PageTracker {
        private var app: SocialApp? = null
        private var index: Int? = null

        fun current(forApp: SocialApp): Int? = if (app == forApp) index else null

        fun set(forApp: SocialApp, value: Int?) {
            app = forApp
            index = value
        }

        fun observe(forApp: SocialApp, value: Int?): Boolean {
            if (value == null) return false
            val changed = app == forApp && index != null && index != value
            app = forApp
            index = value
            return changed
        }

        fun reset() {
            app = null
            index = null
        }
    }

    private fun block(app: SocialApp, reason: String) {
        val accepted = leaveController.block(app, reason)
        ServiceHealth.onBlockAttempt(accepted)
        if (!accepted) {
            Log.d(TAG, "${app.label} block deferred: $reason")
            return
        }
        Log.i(TAG, "${app.label} blocked: $reason")
        AppGraph.stats.addBlock(app, reason)
        suppressApp = app
        suppressVideoUntil = SystemClock.elapsedRealtime() + BLOCK_SUPPRESS_MS
        session.reset()
        pageTracker.reset()
        currentApp = null
    }

    private fun isScreenInteractive(): Boolean {
        val power = getSystemService(PowerManager::class.java) ?: return true
        return power.isInteractive
    }

    private fun startWatchdog() {
        handler.removeCallbacks(watchdog)
        handler.post(watchdog)
    }

    private fun stopWatchdog() {
        handler.removeCallbacks(watchdog)
    }

    override fun onInterrupt() = Unit

    override fun onRebind(intent: Intent?) {
        super.onRebind(intent)
        activeService = this
        settings = AppGraph.settings.get()
        ServiceHealth.onConnected()
        startWatchdog()
        handler.postDelayed({ scanNow() }, 250L)
        Log.i(TAG, "Service rebound")
    }

    override fun onUnbind(intent: Intent?): Boolean {
        stopWatchdog()
        ServiceHealth.onDisconnected()
        Log.i(TAG, "Service unbound")
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        stopWatchdog()
        settingsJob?.cancel()
        if (activeService === this) activeService = null
        ServiceHealth.onDisconnected()
        if (::leaveController.isInitialized) leaveController.reset()
        if (::overlay.isInitialized) overlay.destroy()
        scope.cancel()
        super.onDestroy()
    }

    private fun dumpActiveRoot(reason: String) {
        val root = rootInActiveWindow
        if (root == null) {
            Log.i(DUMP_TAG, "$reason: root=null")
            return
        }
        Log.i(DUMP_TAG, "$reason: pkg=${root.packageName}")
        val queue = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
        queue.add(root to 0)
        var visited = 0
        while (queue.isNotEmpty() && visited < 3_000) {
            val (node, depth) = queue.removeFirst()
            visited++
            if (depth > 40) continue
            val id = node.viewIdResourceName?.substringAfterLast('/')
            val cls = node.className?.toString().orEmpty()
            val interesting = !id.isNullOrBlank() ||
                cls.contains("Surface", true) ||
                cls.contains("Texture", true) ||
                cls.contains("ViewPager", true) ||
                cls.contains("Recycler", true) ||
                cls.contains("Player", true)
            if (interesting) {
                val rect = android.graphics.Rect()
                node.getBoundsInScreen(rect)
                Log.i(
                    DUMP_TAG,
                    "${"  ".repeat(depth.coerceAtMost(12))}id=$id class=$cls " +
                        "bounds=$rect visible=${node.isVisibleToUser} " +
                        "scrollable=${node.isScrollable} clickable=${node.isClickable}"
                )
            }
            for (i in 0 until node.childCount) {
                val child = node.getChild(i) ?: continue
                queue.add(child to depth + 1)
            }
        }
        Log.i(DUMP_TAG, "$reason: nodes=$visited")
    }

    companion object {
        private const val TAG = "NoScrollService"
        private const val DUMP_TAG = "NoScrollDump"
        private const val EVENT_SCAN_INTERVAL_MS = 220L
        private const val SCROLL_SCAN_INTERVAL_MS = 350L
        private const val SCROLL_SETTLE_MS = 800L
        private const val SWIPE_COUNT_DEDUPE_MS = 700L
        private const val BLOCK_SUPPRESS_MS = 1_600L
        private const val PAGE_INDEX_CHECK_MS = 500L
        private const val PAGE_INDEX_MAX_NODES = 1_200
        private const val PAGE_INDEX_MAX_DEPTH = 24
        private const val YOUTUBE_FULL_SCAN_INTERVAL_MS = 4_000L
        private const val BETA_FULL_SCAN_INTERVAL_MS = 2_000L
        private val YOUTUBE_PAGER_IDS = setOf(
            "reel_recycler",
            "reel_watch_refresher",
            "reel_watch_fragment_root",
            "reel_watch_player",
            "reel_player_page_container",
            "reel_player_page",
            "reel_player_overlay_root",
            "reel_player_footer_container",
            "reel_player_underlay"
        )

        @Volatile
        private var activeService: ShortsAccessibilityService? = null

        fun dumpActiveRoot(reason: String) {
            activeService?.dumpActiveRoot(reason)
        }
    }
}
