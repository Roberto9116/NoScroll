package com.noscroll.app.data

enum class SocialApp(
    val key: String,
    val label: String,
    val beta: Boolean,
    val packages: Set<String>
) {
    YOUTUBE(
        "youtube",
        "YouTube",
        false,
        setOf(
            "com.google.android.youtube",
            "app.revanced.android.youtube",
            "app.morphe.android.youtube"
        )
    ),
    TIKTOK(
        "tiktok",
        "TikTok",
        true,
        setOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill")
    ),
    INSTAGRAM(
        "instagram",
        "Instagram",
        true,
        setOf("com.instagram.android")
    ),
    FACEBOOK(
        "facebook",
        "Facebook",
        true,
        setOf("com.facebook.katana")
    ),
    X(
        "x",
        "X",
        true,
        setOf("com.twitter.android")
    );

    val primaryPackage: String get() = packages.first()

    val blockTitle: String
        get() = when (this) {
            YOUTUBE -> "Shorts bloccati"
            TIKTOK -> "TikTok bloccato"
            INSTAGRAM -> "Reels bloccati"
            FACEBOOK -> "Reels bloccati"
            X -> "Video bloccato"
        }

    companion object {
        val allPackages: Set<String> = entries.flatMap { it.packages }.toSet()

        fun fromPackage(packageName: String?): SocialApp? {
            if (packageName == null) return null
            return entries.firstOrNull { packageName in it.packages }
        }

        fun defaultRules(): Map<SocialApp, SocialRule> =
            entries.associateWith { SocialRule(enabled = it == YOUTUBE) }
    }
}

data class SocialRule(
    val enabled: Boolean = false,
    val mode: BlockMode = BlockMode.RIGID,
    val dailyMinutes: Int = 10,
    val dailyVideos: Int = 20
) {
    fun normalized(): SocialRule = copy(
        dailyMinutes = dailyMinutes.coerceIn(1, 240),
        dailyVideos = dailyVideos.coerceIn(1, 500)
    )

    fun limitLabel(): String = when (mode) {
        BlockMode.RIGID -> "Rigido"
        BlockMode.TIME -> "$dailyMinutes min"
        BlockMode.VIDEOS -> "$dailyVideos video"
    }
}
