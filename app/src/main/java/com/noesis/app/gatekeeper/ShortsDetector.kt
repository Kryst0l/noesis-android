package com.noesis.app.gatekeeper

import android.view.accessibility.AccessibilityNodeInfo
import com.noesis.app.data.local.UserSettings

enum class ShortsPlatform(
    val id: String,
    val labelRu: String,
    val labelEn: String
) {
    YOUTUBE("youtube", "YouTube Shorts", "YouTube Shorts"),
    INSTAGRAM("instagram", "Instagram Reels", "Instagram Reels"),
    TIKTOK("tiktok", "TikTok", "TikTok"),
    VK("vk", "VK Клипы", "VK Clips"),
    FACEBOOK("facebook", "Facebook Reels", "Facebook Reels"),
    SNAPCHAT("snapchat", "Snapchat Spotlight", "Snapchat Spotlight")
}

/**
 * Ultra-lightweight O(1)-filtered detector for short-form vertical video feeds
 * (YouTube/ReVanced Shorts, Instagram Reels, VK Clips, TikTok, Facebook Reels, Snapchat Spotlight).
 * Completely independent from the main full-app blocker.
 */
object ShortsDetector {

    private val youtubeShortIds = listOf(
        "reel_recycler",
        "reel_player_page_container",
        "reel_watch_fragment_root",
        "reel_watch_player",
        "shorts_player",
        "reel_time_bar"
    )
    private val instagramReelIds = listOf(
        "clips_viewer_view_pager",
        "clips_video_container",
        "reel_viewer_root"
    )
    private val vkClipIds = listOf(
        "vk_clips",
        "clips_feed",
        "short_video_player"
    )
    private val fbReelIds = listOf(
        "fb_shorts",
        "reels_viewer"
    )
    private val snapSpotlightIds = listOf(
        "spotlight"
    )

    fun platformForPackage(packageName: String): ShortsPlatform? {
        val pkg = packageName.lowercase()
        return when {
            pkg == "com.google.android.youtube" ||
                pkg.contains("revanced") ||
                pkg.contains("rvx") ||
                pkg.contains("vanced") -> ShortsPlatform.YOUTUBE
            pkg == "com.instagram.android" -> ShortsPlatform.INSTAGRAM
            pkg == "com.zhiliaoapp.musically" || pkg == "com.ss.android.ugc.trill" -> ShortsPlatform.TIKTOK
            pkg == "com.vk.clips" || pkg == "com.vkontakte.android" -> ShortsPlatform.VK
            pkg == "com.facebook.katana" -> ShortsPlatform.FACEBOOK
            pkg == "com.snapchat.android" -> ShortsPlatform.SNAPCHAT
            else -> null
        }
    }

    fun isWholeAppShortFeed(packageName: String): Boolean {
        val pkg = packageName.lowercase()
        return pkg == "com.zhiliaoapp.musically" || pkg == "com.ss.android.ugc.trill" || pkg == "com.vk.clips"
    }

    fun isNodeTreeInShortFeed(packageName: String, root: AccessibilityNodeInfo?): Boolean {
        val platform = platformForPackage(packageName) ?: return false
        if (isWholeAppShortFeed(packageName)) return true
        if (root == null) return false

        val patterns = when (platform) {
            ShortsPlatform.YOUTUBE -> youtubeShortIds
            ShortsPlatform.INSTAGRAM -> instagramReelIds
            ShortsPlatform.VK -> vkClipIds
            ShortsPlatform.FACEBOOK -> fbReelIds
            ShortsPlatform.SNAPCHAT -> snapSpotlightIds
            ShortsPlatform.TIKTOK -> return true
        }

        // Fast bounded BFS (max 48 nodes -> < 1ms CPU)
        val queue = ArrayDeque<AccessibilityNodeInfo>(48)
        queue.add(root)
        var visited = 0
        while (queue.isNotEmpty() && visited < 48) {
            val node = queue.removeFirst()
            visited++
            val viewId = node.viewIdResourceName?.lowercase()
            if (viewId != null && patterns.any { viewId.contains(it) }) {
                return true
            }
            val childCount = node.childCount.coerceAtMost(12)
            for (i in 0 until childCount) {
                node.getChild(i)?.let { queue.addLast(it) }
            }
        }
        return false
    }

    fun isShortsBlockedNow(settings: UserSettings, hasDailyWorkUnlock: Boolean): Boolean {
        if (!settings.shortsBlockerEnabled) return false
        if (settings.activeExemptionReason() != null) return false
        return when (settings.shortsBlockMode) {
            "always" -> true
            "unlock_with_work" -> !hasDailyWorkUnlock
            "daily_allowance" -> settings.effectiveShortsUsedTodaySec >= settings.shortsDailyMinutes * 60
            else -> true
        }
    }
}
