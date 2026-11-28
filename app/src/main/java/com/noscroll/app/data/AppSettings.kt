package com.noscroll.app.data

enum class BlockMode(val key: String) {
    RIGID("rigid"),
    TIME("time"),
    VIDEOS("videos");

    companion object {
        fun fromKey(value: String?): BlockMode =
            entries.firstOrNull { it.key == value } ?: RIGID
    }
}

data class AppSettings(
    val enabled: Boolean = true,
    val socials: Map<SocialApp, SocialRule> = SocialApp.defaultRules(),
    val overlayEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val theme: String = "system",
    val language: AppLanguage = AppLanguage.ITALIAN,
    val onboardingDone: Boolean = false
) {
    fun rule(app: SocialApp): SocialRule = socials[app] ?: SocialRule(enabled = app == SocialApp.YOUTUBE)

    val activeSocials: List<SocialApp>
        get() = SocialApp.entries.filter { rule(it).enabled }
}
