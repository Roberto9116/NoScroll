package com.noscroll.app.service

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityNodeInfo
import com.noscroll.app.data.AppGraph
import com.noscroll.app.data.SocialApp
import com.noscroll.app.util.Localization

/**
 * Leaves the detected short-video surface: Back, Back, Home tab (YouTube only), system Home.
 * A short debounce prevents Back loops; there is no long blind pause, so the next watchdog tick
 * can try again while the video surface is still in front.
 */
class LeaveController(
    private val service: AccessibilityService,
    private val detector: SocialDetector,
    private val overlay: BlockOverlay
) {

    private val handler = Handler(Looper.getMainLooper())
    private var running = false
    private var step = 0
    private var lastAttemptAt = 0L
    private var uncertainRetries = 0
    private var target: SocialApp = SocialApp.YOUTUBE

    fun block(app: SocialApp, reason: String): Boolean {
        val now = SystemClock.elapsedRealtime()
        if (running || now - lastAttemptAt < DEBOUNCE_MS) return false
        running = true
        step = 1
        target = app
        uncertainRetries = 0
        lastAttemptAt = now
        ServiceHealth.onLeaveStep(step)
        val language = AppGraph.settings.get().language
        overlay.show(
            Localization.tr(language, app.blockTitle),
            Localization.tr(language, reason)
        )
        Log.d(TAG, "${app.label} leave step 1: Back")
        performBack()
        handler.postDelayed({ recheck() }, RECHECK_MS)
        return true
    }

    fun reset() {
        handler.removeCallbacksAndMessages(null)
        running = false
        step = 0
        uncertainRetries = 0
        lastAttemptAt = 0L
    }

    private fun recheck() {
        if (!running) return
        runCatching { recheckInternal() }.onFailure {
            Log.w(TAG, "recheck failed", it)
            performHome()
            finish(success = false)
        }
    }

    private fun recheckInternal() {
        val root = service.rootInActiveWindow
        val pkg = root?.packageName?.toString()

        // The accessibility overlay or a transition can briefly make the root unknown.
        // Never treat that as a successful exit.
        if (root == null || pkg == null || pkg == service.packageName) {
            uncertainRetries++
            if (uncertainRetries <= MAX_UNCERTAIN_RETRIES) {
                handler.postDelayed({ recheck() }, UNCERTAIN_RETRY_MS)
                return
            }
            Log.w(TAG, "${target.label} leave: root unknown after retries, fallback Home")
            performHome()
            finish(success = false)
            return
        }

        val rootApp = SocialApp.fromPackage(pkg)
        val stillShorts = if (rootApp == target) {
            detector.detect(
                root,
                service.resources.displayMetrics.heightPixels,
                target,
                fullScan = true
            ).isShorts
        } else {
            false
        }

        if (!stillShorts) {
            Log.d(TAG, "${target.label} leave success at step $step")
            if (target == SocialApp.YOUTUBE) {
                goToYouTubeHome()
            } else {
                finish(success = true)
            }
            return
        }

        when (step) {
            1 -> {
                step = 2
                ServiceHealth.onLeaveStep(step)
                Log.d(TAG, "${target.label} leave step 2: Back")
                performBack()
                handler.postDelayed({ recheck() }, RECHECK_MS)
            }

            2 -> {
                step = 3
                ServiceHealth.onLeaveStep(step)
                if (target == SocialApp.YOUTUBE) {
                    Log.d(TAG, "YouTube leave step 3: Home tab")
                    val clicked = clickHomeTab()
                    if (!clicked) {
                        step = 4
                        ServiceHealth.onLeaveStep(step)
                        performHome()
                    }
                } else {
                    step = 4
                    ServiceHealth.onLeaveStep(step)
                    Log.d(TAG, "${target.label} leave step 3: system Home")
                    performHome()
                }
                handler.postDelayed({ recheck() }, RECHECK_MS)
            }

            3 -> {
                step = 4
                ServiceHealth.onLeaveStep(step)
                Log.d(TAG, "${target.label} leave step 4: system Home")
                performHome()
                handler.postDelayed({ recheck() }, RECHECK_MS)
            }

            else -> {
                Log.w(TAG, "${target.label} leave failed, retry allowed after ${DEBOUNCE_MS}ms")
                performHome()
                finish(success = false)
            }
        }
    }

    private fun performBack() {
        service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
    }

    private fun performHome() {
        service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
    }

    private fun clickHomeTab(): Boolean {
        val root = service.rootInActiveWindow ?: return false
        val pkg = root.packageName?.toString() ?: return false
        val pivot = runCatching {
            root.findAccessibilityNodeInfosByViewId("$pkg:id/pivot_bar").firstOrNull()
        }.getOrNull() ?: return false
        for (i in 0 until pivot.childCount) {
            val child = pivot.getChild(i) ?: continue
            if (containsShortsLabel(child, 0)) continue
            val targetNode = firstClickable(child, 0) ?: continue
            if (targetNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
        }
        return false
    }

    /**
     * The product promise for YouTube is "back to YouTube Home", not merely "out of Shorts".
     * Other apps can simply return to their feed.
     */
    private fun goToYouTubeHome() {
        val root = service.rootInActiveWindow
        val pkg = root?.packageName?.toString()
        if (root == null || pkg !in SocialApp.YOUTUBE.packages) {
            finish(success = true)
            return
        }
        if (hasVisibleId(root, pkg, "watch_player") || hasVisibleId(root, pkg, "watch_list")) {
            Log.d(TAG, "Leave: watch page, one more Back for Home")
            performBack()
            handler.postDelayed({ finish(success = true) }, RECHECK_MS)
            return
        }
        // Home, search, channel, subscriptions: the Home tab is the first pivot item.
        clickHomeTab()
        finish(success = true)
    }

    private fun hasVisibleId(
        root: AccessibilityNodeInfo,
        pkg: String?,
        id: String
    ): Boolean {
        if (pkg == null) return false
        return runCatching {
            root.findAccessibilityNodeInfosByViewId("$pkg:id/$id").any { it.isVisibleToUser }
        }.getOrDefault(false)
    }

    private fun containsShortsLabel(node: AccessibilityNodeInfo, depth: Int): Boolean {
        if (depth > 5) return false
        val text = node.text?.toString()
        val desc = node.contentDescription?.toString()
        if (text?.contains("shorts", ignoreCase = true) == true ||
            desc?.contains("shorts", ignoreCase = true) == true
        ) {
            return true
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            if (containsShortsLabel(child, depth + 1)) return true
        }
        return false
    }

    private fun firstClickable(node: AccessibilityNodeInfo, depth: Int): AccessibilityNodeInfo? {
        if (depth > 6) return null
        if (node.isClickable) return node
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = firstClickable(child, depth + 1)
            if (found != null) return found
        }
        return null
    }

    private fun finish(success: Boolean) {
        running = false
        step = 0
        uncertainRetries = 0
        ServiceHealth.onLeaveResult(success)
        Log.d(TAG, "${target.label} leave finished: success=$success")
    }

    companion object {
        private const val TAG = "NoScrollLeave"
        const val RECHECK_MS = 700L
        private const val DEBOUNCE_MS = 1_200L
        private const val UNCERTAIN_RETRY_MS = 250L
        private const val MAX_UNCERTAIN_RETRIES = 2
    }
}
