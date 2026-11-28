package com.noscroll.app.service

import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import com.noscroll.app.util.YouTubePackages

data class DetectionResult(
    val isShorts: Boolean,
    val matchedId: String? = null,
    val confidence: Float = 0f
)

/**
 * Multi-signal detector. It only uses structural view IDs, never visible text or video content.
 *
 * Strong signals are stable Shorts-player IDs. `reel_time_bar` is deliberately ignored because the
 * normal watch player also has it. Feed shelves are ignored too: only the immersive player blocks.
 *
 * A full-screen Shorts player wins over the watch-page veto. YouTube can keep a small miniplayer
 * (or a stale watch page node) in the tree while the Shorts pager is in front; a full-screen
 * `reel_*` signal is more reliable than the presence of `watch_player`.
 */
class ShortsDetector {

    fun detect(
        root: AccessibilityNodeInfo?,
        screenHeight: Int,
        packageName: String? = null,
        fullScan: Boolean = true
    ): DetectionResult {
        if (root == null) return DetectionResult(false)
        val pkg = root.packageName?.toString() ?: packageName
        if (pkg != null && pkg !in YouTubePackages.all) return DetectionResult(false)
        if (screenHeight <= 0) return DetectionResult(false)

        val minHeight = (screenHeight * 0.55f).toInt()

        // Fast path: framework-resolved exact IDs. These always win over a watch-page node.
        for (id in STRONG_IDS) {
            val node = findVisible(root, pkg, id) ?: continue
            if (heightPx(node) >= minHeight) {
                return DetectionResult(true, id, 1f)
            }
        }

        // Normal watch player / watch page wins only when it is actually full-screen.
        // A miniplayer occupies a small corner and must not veto Shorts.
        if (isFullscreenVisible(root, pkg, "watch_player", minHeight)) {
            return DetectionResult(false)
        }
        if (isFullscreenVisible(root, pkg, "watch_list", minHeight)) {
            return DetectionResult(false)
        }

        // The watchdog calls this many times per second. Skip the expensive tree walk unless the
        // caller explicitly asks for a full scan (events, reconnect, every few seconds).
        if (!fullScan) return DetectionResult(false)

        // Bounded fallback for renamed prefixes or a transiently missing exact lookup.
        val queue = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
        queue.add(root to 0)
        var visited = 0
        var pagerFull = false
        var surfaceFull = false
        var shelfSeen = false
        var mediumFullScreen = false
        val mediumHits = linkedSetOf<String>()

        while (queue.isNotEmpty() && visited < MAX_NODES) {
            val (node, depth) = queue.removeFirst()
            visited++
            if (depth > MAX_DEPTH) continue

            val rawId = node.viewIdResourceName
            val id = rawId?.substringAfterLast('/')?.lowercase()
            if (id != null) {
                if (id in STRONG_IDS) {
                    if (node.isVisibleToUser && heightPx(node) >= minHeight) {
                        return DetectionResult(true, id, 1f)
                    }
                }
                if (id in MEDIUM_IDS && node.isVisibleToUser) {
                    mediumHits.add(id)
                    if (id in FULL_MEDIUM_IDS && heightPx(node) >= minHeight) {
                        mediumFullScreen = true
                    }
                }
                if (id in SHELF_IDS) shelfSeen = true
            }

            val className = node.className?.toString()?.lowercase().orEmpty()
            if (node.isVisibleToUser) {
                val h = heightPx(node)
                if ((className.contains("recyclerview") || className.contains("viewpager2")) &&
                    h >= screenHeight * 0.65f
                ) {
                    pagerFull = true
                }
                if ((className.contains("surfaceview") || className.contains("textureview")) &&
                    h >= minHeight
                ) {
                    surfaceFull = true
                }
            }

            for (i in 0 until node.childCount) {
                val child = node.getChild(i) ?: continue
                queue.add(child to depth + 1)
            }
        }

        // A Shorts shelf never justifies a block.
        if (shelfSeen) return DetectionResult(false)

        if (mediumFullScreen && mediumHits.size >= 2) {
            return DetectionResult(true, mediumHits.first(), 0.8f)
        }
        if (mediumHits.isNotEmpty() && pagerFull && surfaceFull) {
            return DetectionResult(true, mediumHits.first(), 0.65f)
        }
        if (pagerFull && surfaceFull) {
            // Last-resort structural match; still vetoed by a full-screen watch player above.
            return DetectionResult(true, "fullscreen_vertical_pager", 0.45f)
        }

        return DetectionResult(false)
    }

    private fun heightPx(node: AccessibilityNodeInfo): Int {
        val rect = Rect()
        node.getBoundsInScreen(rect)
        return rect.height()
    }

    private fun isFullscreenVisible(
        root: AccessibilityNodeInfo,
        pkg: String?,
        id: String,
        minHeight: Int
    ): Boolean {
        val node = findVisible(root, pkg, id) ?: return false
        return heightPx(node) >= minHeight
    }

    private fun findVisible(
        root: AccessibilityNodeInfo,
        pkg: String?,
        id: String
    ): AccessibilityNodeInfo? {
        val prefixes = buildList {
            if (pkg != null) add(pkg)
            add(YouTubePackages.STOCK)
        }.distinct()
        for (prefix in prefixes) {
            val nodes = runCatching {
                root.findAccessibilityNodeInfosByViewId("$prefix:id/$id")
            }.getOrNull().orEmpty()
            val visible = nodes.firstOrNull { it.isVisibleToUser }
            if (visible != null) return visible
        }
        return null
    }

    companion object {
        val STRONG_IDS = setOf(
            "reel_watch_fragment_root",
            "reel_recycler",
            "reel_watch_player",
            "reel_player_page_container",
            "reel_player_page"
        )

        val MEDIUM_IDS = setOf(
            "reel_a11y_controls",
            "reel_next_reel_button",
            "reel_play_pause_button",
            "reel_scrim_shorts_while_top",
            "reel_scrim_shorts_while_bottom_gradient",
            "reel_player_overlay_root",
            "reel_player_footer_container",
            "reel_watch_refresher",
            "reel_player_underlay"
        )

        val SHELF_IDS = setOf(
            "shorts_shelf",
            "reel_shelf",
            "shorts_grid",
            "shorts_video_cell",
            "inline_shorts"
        )

        val FULL_MEDIUM_IDS = setOf(
            "reel_a11y_controls",
            "reel_player_overlay_root",
            "reel_player_footer_container",
            "reel_player_underlay",
            "reel_watch_refresher"
        )

        private const val MAX_NODES = 1_500
        private const val MAX_DEPTH = 32
    }
}
