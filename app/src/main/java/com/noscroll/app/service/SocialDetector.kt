package com.noscroll.app.service

import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import com.noscroll.app.data.SocialApp

/**
 * Dispatches detection to the mature YouTube detector or to the Beta video-surface detector.
 */
class SocialDetector {

    private val youtube = ShortsDetector()
    private val beta = BetaVideoDetector()

    fun detect(
        root: AccessibilityNodeInfo?,
        screenHeight: Int,
        app: SocialApp,
        fullScan: Boolean = true
    ): DetectionResult = when (app) {
        SocialApp.YOUTUBE -> youtube.detect(
            root,
            screenHeight,
            root?.packageName?.toString(),
            fullScan
        )

        else -> beta.detect(root, screenHeight, app, fullScan)
    }
}

/**
 * Best-effort detector for TikTok, Instagram Reels, Facebook Reels and the X full-screen player.
 *
 * It never reads visible text. Strong view IDs are calibrated per app; the fallback looks for a
 * full-screen video surface plus a full-screen pager/scroll container. A mini player or a video
 * inside the feed must stay below the full-screen thresholds.
 */
class BetaVideoDetector {

    fun detect(
        root: AccessibilityNodeInfo?,
        screenHeight: Int,
        app: SocialApp,
        fullScan: Boolean
    ): DetectionResult {
        if (root == null || screenHeight <= 0) return DetectionResult(false)
        val pkg = root.packageName?.toString() ?: return DetectionResult(false)
        if (pkg !in app.packages) return DetectionResult(false)

        val minHeight = (screenHeight * 0.55f).toInt()
        val fullHeight = (screenHeight * 0.80f).toInt()
        val fullWidth = (rootWidth(root) * 0.80f).toInt()

        // Calibrated strong IDs win immediately. They are checked every watchdog tick.
        // Match by suffix too: some apps (X) expose the resource name without the package prefix.
        for (id in STRONG_IDS[app].orEmpty()) {
            if (hasVisibleIdSuffix(root, id, minHeight)) {
                return DetectionResult(true, id, 1f)
            }
        }

        // Story surfaces are not Reels. Do not block them.
        for (id in EXCLUDE_IDS[app].orEmpty()) {
            if (hasVisibleIdSuffix(root, id, minHeight)) {
                return DetectionResult(false)
            }
        }

        if (!fullScan) return DetectionResult(false)

        val queue = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
        queue.add(root to 0)
        var visited = 0
        var videoSurfaceFull = false
        var pagerFull = false
        var scrollableFull = false
        var mediaIdFull = false
        var bottomProgress = false
        var storyVisible = false
        var matchedId: String? = null

        while (queue.isNotEmpty() && visited < MAX_NODES) {
            val (node, depth) = queue.removeFirst()
            visited++
            if (depth > MAX_DEPTH) continue

            val id = node.viewIdResourceName?.substringAfterLast('/')?.lowercase()
            val cls = node.className?.toString()?.lowercase().orEmpty()
            if (node.isVisibleToUser) {
                val rect = Rect()
                node.getBoundsInScreen(rect)
                val h = rect.height()
                val w = rect.width()
                val full = h >= fullHeight && w >= fullWidth

                if (id != null && (id.contains("story") || id.contains("stories"))) {
                    storyVisible = true
                }

                if (full && (
                        cls.contains("surfaceview") ||
                            cls.contains("textureview") ||
                            cls.contains("playerview") ||
                            cls.contains("videoview")
                        )
                ) {
                    videoSurfaceFull = true
                    if (matchedId == null) matchedId = id ?: cls
                }

                if (full && (cls.contains("viewpager") || cls.contains("recyclerview"))) {
                    pagerFull = true
                    if (matchedId == null) matchedId = id ?: cls
                }

                if (full && node.isScrollable) {
                    scrollableFull = true
                }

                if (full &&
                    id != null &&
                    !cls.contains("textview") &&
                    (id.contains("reel") ||
                        id.contains("clip") ||
                        id.contains("player") ||
                        id.contains("video") ||
                        id.contains("media"))
                ) {
                    mediaIdFull = true
                    if (matchedId == null) matchedId = id
                }

                if ((cls.contains("seekbar") || cls.contains("progressbar")) &&
                    w >= fullWidth &&
                    h in 1..(screenHeight * 0.12f).toInt() &&
                    rect.bottom >= (screenHeight * 0.85f).toInt()
                ) {
                    bottomProgress = true
                }
            }

            for (i in 0 until node.childCount) {
                val child = node.getChild(i) ?: continue
                queue.add(child to depth + 1)
            }
        }

        if (storyVisible) return DetectionResult(false)

        val isShorts = when (app) {
            SocialApp.X -> videoSurfaceFull
            SocialApp.TIKTOK -> videoSurfaceFull && (pagerFull || scrollableFull)
            SocialApp.INSTAGRAM,
            SocialApp.FACEBOOK -> (videoSurfaceFull && (pagerFull || scrollableFull || mediaIdFull)) ||
                (pagerFull && scrollableFull && bottomProgress)
            SocialApp.YOUTUBE -> false
        }

        return if (isShorts) {
            DetectionResult(true, matchedId ?: "beta_fullscreen_video", 0.6f)
        } else {
            DetectionResult(false)
        }
    }

    private fun rootWidth(root: AccessibilityNodeInfo): Int {
        val rect = Rect()
        root.getBoundsInScreen(rect)
        return rect.width().coerceAtLeast(1)
    }

    private fun heightPx(node: AccessibilityNodeInfo): Int {
        val rect = Rect()
        node.getBoundsInScreen(rect)
        return rect.height()
    }

    private fun widthPx(node: AccessibilityNodeInfo): Int {
        val rect = Rect()
        node.getBoundsInScreen(rect)
        return rect.width()
    }

    private fun hasVisibleIdSuffix(
        root: AccessibilityNodeInfo,
        id: String,
        minHeight: Int
    ): Boolean {
        val queue = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
        queue.add(root to 0)
        var visited = 0
        while (queue.isNotEmpty() && visited < MAX_NODES) {
            val (node, depth) = queue.removeFirst()
            visited++
            if (depth > MAX_DEPTH) continue
            if (node.isVisibleToUser &&
                node.viewIdResourceName?.substringAfterLast('/') == id &&
                heightPx(node) >= minHeight
            ) {
                return true
            }
            for (i in 0 until node.childCount) {
                val child = node.getChild(i) ?: continue
                queue.add(child to depth + 1)
            }
        }
        return false
    }

    companion object {
        private val STRONG_IDS = mapOf(
            SocialApp.TIKTOK to setOf("long_press_layout"),
            SocialApp.INSTAGRAM to setOf(
                "clips_viewer",
                "clips_viewer_view_pager",
                "clips_media_component",
                "clips_single_media_component",
                "clips_video_container"
            ),
            SocialApp.FACEBOOK to emptySet(),
            SocialApp.X to setOf("ImmersiveVideo")
        )

        private val EXCLUDE_IDS = mapOf(
            SocialApp.INSTAGRAM to setOf(
                "story_viewer",
                "stories_viewer",
                "reel_viewer",
                "reel_story_viewer",
                "feed_media_view"
            ),
            SocialApp.FACEBOOK to setOf(
                "story_viewer",
                "stories_viewer"
            )
        )

        private const val MAX_NODES = 2_000
        private const val MAX_DEPTH = 32
    }
}
