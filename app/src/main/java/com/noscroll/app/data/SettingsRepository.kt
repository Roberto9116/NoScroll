package com.noscroll.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsRepository(context: Context) {

    private val prefs = context.getSharedPreferences("noscroll_settings", Context.MODE_PRIVATE)

    private val _flow = MutableStateFlow(load())
    val flow: StateFlow<AppSettings> = _flow.asStateFlow()

    fun get(): AppSettings = _flow.value

    fun setEnabled(value: Boolean) = update { it.copy(enabled = value) }

    fun setSocialEnabled(app: SocialApp, value: Boolean) = updateSocial(app) {
        it.copy(enabled = value)
    }

    fun setSocialMode(app: SocialApp, value: BlockMode) = updateSocial(app) {
        it.copy(mode = value)
    }

    fun setSocialMinutes(app: SocialApp, value: Int) = updateSocial(app) {
        it.copy(dailyMinutes = value.coerceIn(1, 240))
    }

    fun setSocialVideos(app: SocialApp, value: Int) = updateSocial(app) {
        it.copy(dailyVideos = value.coerceIn(1, 500))
    }

    fun setOverlay(value: Boolean) = update { it.copy(overlayEnabled = value) }

    fun setHaptics(value: Boolean) = update { it.copy(hapticsEnabled = value) }

    fun setTheme(value: String) = update { it.copy(theme = value) }

    fun setLanguage(value: AppLanguage) = update { it.copy(language = value) }

    fun setOnboardingDone(value: Boolean) = update { it.copy(onboardingDone = value) }

    private fun updateSocial(
        app: SocialApp,
        transform: (SocialRule) -> SocialRule
    ) {
        update { settings ->
            val next = transform(settings.rule(app)).normalized()
            settings.copy(socials = settings.socials + (app to next))
        }
    }

    private fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(_flow.value)
        val editor = prefs.edit()
            .putBoolean("enabled", next.enabled)
            .putBoolean("overlay", next.overlayEnabled)
            .putBoolean("haptics", next.hapticsEnabled)
            .putString("theme", next.theme)
            .putString("language", next.language.key)
            .putBoolean("onboarding_done", next.onboardingDone)

        SocialApp.entries.forEach { app ->
            val rule = next.rule(app).normalized()
            val prefix = "social_${app.key}_"
            editor.putBoolean("${prefix}enabled", rule.enabled)
            editor.putString("${prefix}mode", rule.mode.key)
            editor.putInt("${prefix}minutes", rule.dailyMinutes)
            editor.putInt("${prefix}videos", rule.dailyVideos)
        }

        // Keep legacy YouTube keys aligned for older builds.
        val youtube = next.rule(SocialApp.YOUTUBE)
        editor
            .putString("mode", youtube.mode.key)
            .putInt("daily_minutes", youtube.dailyMinutes)
            .putInt("daily_videos", youtube.dailyVideos)
            .apply()
        _flow.value = next
    }

    private fun load(): AppSettings {
        val legacyMode = BlockMode.fromKey(prefs.getString("mode", BlockMode.RIGID.key))
        val legacyMinutes = prefs.getInt("daily_minutes", 10).coerceIn(1, 240)
        val legacyVideos = prefs.getInt("daily_videos", 20).coerceIn(1, 500)

        val socials = SocialApp.entries.associateWith { app ->
            val prefix = "social_${app.key}_"
            if (prefs.contains("${prefix}mode")) {
                SocialRule(
                    enabled = prefs.getBoolean("${prefix}enabled", app == SocialApp.YOUTUBE),
                    mode = BlockMode.fromKey(prefs.getString("${prefix}mode", BlockMode.RIGID.key)),
                    dailyMinutes = prefs.getInt("${prefix}minutes", 10).coerceIn(1, 240),
                    dailyVideos = prefs.getInt("${prefix}videos", 20).coerceIn(1, 500)
                )
            } else if (app == SocialApp.YOUTUBE) {
                SocialRule(
                    enabled = true,
                    mode = legacyMode,
                    dailyMinutes = legacyMinutes,
                    dailyVideos = legacyVideos
                )
            } else {
                SocialRule(enabled = false)
            }
        }

        return AppSettings(
            // The master toggle was removed from Home; protection is always on and is controlled
            // per-social from Settings.
            enabled = true,
            socials = socials,
            overlayEnabled = prefs.getBoolean("overlay", true),
            hapticsEnabled = prefs.getBoolean("haptics", true),
            theme = if (prefs.getString("theme", "system") == "invert") "invert" else "system",
            language = AppLanguage.fromKey(prefs.getString("language", AppLanguage.ITALIAN.key)),
            onboardingDone = prefs.getBoolean("onboarding_done", false)
        )
    }
}
