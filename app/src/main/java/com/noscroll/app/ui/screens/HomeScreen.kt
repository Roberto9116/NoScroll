package com.noscroll.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.noscroll.app.data.AppSettings
import com.noscroll.app.data.SocialApp
import com.noscroll.app.data.StatsSnapshot
import com.noscroll.app.service.AccessibilityHealer
import com.noscroll.app.ui.components.AccessibilityGuideSheet
import com.noscroll.app.ui.components.NsButton
import com.noscroll.app.ui.components.NsButtonVariant
import com.noscroll.app.ui.components.NsCard
import com.noscroll.app.ui.components.NsIconButton
import com.noscroll.app.ui.components.NsSection
import com.noscroll.app.ui.components.NsSettingRow
import com.noscroll.app.ui.components.SocialBrandLogo
import com.noscroll.app.ui.theme.NsTheme
import com.noscroll.app.util.AccessibilityUtils
import com.noscroll.app.util.Formatters
import com.noscroll.app.util.ShareUtils
import com.noscroll.app.util.t

@Composable
fun HomeScreen(
    settings: AppSettings,
    stats: StatsSnapshot,
    serviceEnabled: Boolean
) {
    val colors = NsTheme.colors
    val context = LocalContext.current
    val today = stats.today
    val active = settings.enabled && serviceEnabled
    val activeSocials = settings.activeSocials.filter { app ->
        app.packages.any { AccessibilityUtils.isPackageInstalled(context, it) }
    }
    var guideOpen by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 448.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("NoScroll", style = NsTheme.type.h1, color = colors.foreground)
                Spacer(Modifier.weight(1f))
                NsIconButton(
                    icon = Icons.Outlined.Share,
                    contentDescription = t("Condividi NoScroll"),
                    onClick = { ShareUtils.shareApk(context) },
                    background = colors.muted,
                    tint = colors.foreground,
                    size = 44.dp
                )
            }

            Text(
                text = t("I tuoi social, senza scroll infinito 🌿"),
                style = NsTheme.type.h3,
                color = colors.foreground
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (serviceEnabled) {
                    t("Decidi tu quanto e quando. Al resto pensa NoScroll.")
                } else {
                    t("Attiva la protezione e riprendi il controllo.")
                },
                style = NsTheme.type.bodySmall,
                color = colors.mutedForeground
            )
            Spacer(Modifier.height(20.dp))

            if (!serviceEnabled) {
                NsCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(40.dp)
                                .background(
                                    colors.danger.copy(alpha = 0.12f),
                                    RoundedCornerShape(8.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = colors.danger,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = t("Accessibilità disattivata"),
                                style = NsTheme.type.bodyMedium,
                                color = colors.foreground
                            )
                            Text(
                                text = t("Il blocco non è attivo. Riattivala per continuare."),
                                style = NsTheme.type.caption,
                                color = colors.mutedForeground
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    NsButton(
                        text = t("Riattiva ora"),
                        onClick = {
                            if (!AccessibilityHealer.ensureEnabled(context)) {
                                guideOpen = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        variant = NsButtonVariant.Danger
                    )
                }
                Spacer(Modifier.height(16.dp))
            }

            NsCard(
                inverted = active,
                shape = NsTheme.shapes.section
            ) {
                if (activeSocials.isEmpty()) {
                    Text(
                        text = t("Nessun social attivo"),
                        style = NsTheme.type.bodySmall,
                        color = if (active) {
                            colors.background.copy(alpha = 0.65f)
                        } else {
                            colors.mutedForeground
                        }
                    )
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        activeSocials.forEach { app ->
                            SocialBrandLogo(app = app, size = 34.dp)
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = t("Video bloccati"),
                    style = NsTheme.type.bodySmall,
                    color = if (active) colors.background.copy(alpha = 0.65f) else colors.mutedForeground
                )
                Text(
                    text = "${today.blocked}",
                    style = NsTheme.type.heroNumber,
                    color = if (active) colors.background else colors.foreground
                )
                Spacer(Modifier.height(18.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HeroStat(
                        label = t("Tempo"),
                        value = Formatters.duration(today.seconds),
                        inverted = active,
                        modifier = Modifier.weight(1f)
                    )
                    HeroDivider(inverted = active)
                    HeroStat(
                        label = t("Video"),
                        value = "${today.videos}",
                        inverted = active,
                        modifier = Modifier.weight(1f)
                    )
                    HeroDivider(inverted = active)
                    HeroStat(
                        label = t("Social"),
                        value = "${activeSocials.size}/${SocialApp.entries.size}",
                        inverted = active,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            NsSection(t("Servizio")) {
                NsSettingRow(
                    icon = Icons.Outlined.AccessibilityNew,
                    label = t("Accessibilità"),
                    value = if (serviceEnabled) t("Attiva") else t("Disattivata"),
                    valueColor = if (serviceEnabled) colors.success else colors.danger,
                    onClick = { guideOpen = true },
                    isLast = true
                )
            }
        }
    }

    AccessibilityGuideSheet(
        open = guideOpen,
        serviceEnabled = serviceEnabled,
        onDismiss = { guideOpen = false },
        onOpenAccessibility = { AccessibilityUtils.openAccessibilityServiceDetails(context) },
        onOpenAppInfo = { AccessibilityUtils.openAppDetails(context) }
    )
}

@Composable
private fun HeroStat(
    label: String,
    value: String,
    inverted: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = NsTheme.colors
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = NsTheme.type.caption,
            color = if (inverted) colors.background.copy(alpha = 0.6f) else colors.mutedForeground
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = NsTheme.type.bodySmall,
            color = if (inverted) colors.background else colors.foreground,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun HeroDivider(inverted: Boolean) {
    val colors = NsTheme.colors
    Box(
        Modifier
            .width(1.dp)
            .height(28.dp)
            .background(
                if (inverted) colors.background.copy(alpha = 0.2f) else colors.border
            )
    )
}


