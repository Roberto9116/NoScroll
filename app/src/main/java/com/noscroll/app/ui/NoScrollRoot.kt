package com.noscroll.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.noscroll.app.data.AppGraph
import com.noscroll.app.data.AppSettings
import com.noscroll.app.service.ProtectionGuardService
import com.noscroll.app.ui.components.NsBottomNav
import com.noscroll.app.ui.components.NsNavItem
import com.noscroll.app.ui.components.SheetVisibility
import com.noscroll.app.ui.screens.HomeScreen
import com.noscroll.app.ui.screens.OnboardingScreen
import com.noscroll.app.ui.screens.SettingsScreen
import com.noscroll.app.ui.screens.StatsScreen
import com.noscroll.app.ui.theme.NoScrollTheme
import com.noscroll.app.util.AccessibilityUtils
import com.noscroll.app.util.LocalLanguage
import com.noscroll.app.util.t
import kotlinx.coroutines.delay

@Composable
fun NoScrollRoot() {
    val context = LocalContext.current
    val settings by AppGraph.settings.flow.collectAsStateWithLifecycle()
    val stats by AppGraph.stats.flow.collectAsStateWithLifecycle()
    val serviceEnabled = rememberServiceEnabled()
    var showOnboarding by rememberSaveable { mutableStateOf(!settings.onboardingDone) }
    var tab by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(settings.enabled) {
        ProtectionGuardService.sync(context, settings.enabled)
    }

    val systemDark = isSystemInDarkTheme()
    val dark = if (settings.theme == "invert") !systemDark else systemDark

    CompositionLocalProvider(LocalLanguage provides settings.language) {
        NoScrollTheme(darkTheme = dark) {
        if (showOnboarding) {
            OnboardingScreen(
                serviceEnabled = serviceEnabled,
                onOpenAccessibility = { AccessibilityUtils.openAccessibilityServiceDetails(context) },
                onOpenAppDetails = { AccessibilityUtils.openAppDetails(context) },
                onOpenBattery = { AccessibilityUtils.openBatterySettings(context) },
                onDone = {
                    AppGraph.settings.setOnboardingDone(true)
                    showOnboarding = false
                }
            )
            return@NoScrollTheme
        }

        val sheetOpen = SheetVisibility.isOpen
        Scaffold(
            modifier = Modifier.blur(if (sheetOpen) 6.dp else 0.dp),
            containerColor = com.noscroll.app.ui.theme.NsTheme.colors.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                NsBottomNav(
                    items = listOf(
                        NsNavItem(t("Home"), Icons.Outlined.Home),
                        NsNavItem(t("Attività"), Icons.Outlined.BarChart),
                        NsNavItem(t("Impostazioni"), Icons.Outlined.Settings)
                    ),
                    selected = tab,
                    onSelected = { tab = it }
                )
            }
        ) { inner ->
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(inner)
                    .statusBarsPadding()
            ) {
                when {
                    tab == 1 -> StatsScreen(
                        settings = settings,
                        stats = stats,
                        onOpenSettings = { tab = 2 }
                    )

                    tab == 2 -> SettingsScreen(
                        settings = settings,
                        stats = stats,
                        serviceEnabled = serviceEnabled
                    )

                    else -> HomeScreen(
                        settings = settings,
                        stats = stats,
                        serviceEnabled = serviceEnabled
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun rememberServiceEnabled(): Boolean {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(AccessibilityUtils.isServiceEnabled(context)) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                enabled = AccessibilityUtils.isServiceEnabled(context)
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(context) {
        while (true) {
            enabled = AccessibilityUtils.isServiceEnabled(context)
            delay(1_500L)
        }
    }
    return enabled
}
