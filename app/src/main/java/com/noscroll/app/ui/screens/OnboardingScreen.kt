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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.noscroll.app.ui.components.NsButton
import com.noscroll.app.ui.components.NsButtonSize
import com.noscroll.app.ui.components.NsButtonVariant
import com.noscroll.app.ui.components.AccessibilityGuideSheet
import com.noscroll.app.ui.components.NsStatusBadge
import com.noscroll.app.ui.components.NsStatusType
import com.noscroll.app.ui.components.NoScrollLogo
import com.noscroll.app.ui.components.pressFeedback
import com.noscroll.app.ui.theme.NsTheme
import com.noscroll.app.util.t

@Composable
fun OnboardingScreen(
    serviceEnabled: Boolean,
    onOpenAccessibility: () -> Unit,
    onOpenAppDetails: () -> Unit,
    onOpenBattery: () -> Unit,
    onDone: () -> Unit
) {
    val colors = NsTheme.colors
    var guideOpen by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 384.dp)
        ) {
            Spacer(Modifier.height(20.dp))
            NoScrollLogo(modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(24.dp))
            Text(
                text = t("I tuoi social, senza scroll infinito."),
                style = NsTheme.type.h1,
                color = colors.foreground,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = t("Blocca lo scroll infinito. Tieni i video lunghi. Scegli tu quanto, o blocca tutto."),
                style = NsTheme.type.body,
                color = colors.mutedForeground,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
            )
            Spacer(Modifier.height(32.dp))

            Column(Modifier.fillMaxWidth()) {
                OnboardingOption(
                    icon = Icons.Outlined.AccessibilityNew,
                    title = t("Accessibilità"),
                    description = t("Serve per riconoscere i video brevi e premere Indietro."),
                    status = if (serviceEnabled) t("Attivo") else t("Da attivare"),
                    statusType = if (serviceEnabled) NsStatusType.Success else NsStatusType.Warning,
                    onClick = { guideOpen = true }
                )
                OptionDivider()
                OnboardingOption(
                    icon = Icons.Outlined.Lock,
                    title = t("Restricted settings"),
                    description = t("Android 13+: consenti l'accesso per le app sideload."),
                    status = "Android 13+",
                    statusType = NsStatusType.Neutral,
                    onClick = onOpenAppDetails
                )
                OptionDivider()
                OnboardingOption(
                    icon = Icons.Outlined.BatterySaver,
                    title = t("Batteria"),
                    description = t("Evita che il sistema fermi il blocco in background."),
                    status = t("Consigliato"),
                    statusType = NsStatusType.Info,
                    onClick = onOpenBattery
                )
            }

            Spacer(Modifier.height(28.dp))
            NsButton(
                text = if (serviceEnabled) t("Inizia") else t("Attiva Accessibilità"),
                onClick = {
                    if (serviceEnabled) onDone() else guideOpen = true
                },
                modifier = Modifier.fillMaxWidth(),
                size = NsButtonSize.Large,
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(Modifier.height(10.dp))
            if (serviceEnabled) {
                NsButton(
                    text = t("Rivedi i permessi"),
                    onClick = { guideOpen = true },
                    modifier = Modifier.fillMaxWidth(),
                    variant = NsButtonVariant.Outline
                )
            } else {
                NsButton(
                    text = t("Continua senza attivare"),
                    onClick = onDone,
                    modifier = Modifier.fillMaxWidth(),
                    variant = NsButtonVariant.Outline
                )
            }
            Spacer(Modifier.height(24.dp))
            Text(
                text = t("NoScroll legge solo la struttura delle schermate dei social supportati. Non legge i video, non registra testo e non usa Internet. Internet serve solo per controllare gli aggiornamenti, quando lo richiedi."),
                style = NsTheme.type.caption,
                color = colors.mutedForeground,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(20.dp))
        }
    }

    AccessibilityGuideSheet(
        open = guideOpen,
        serviceEnabled = serviceEnabled,
        onDismiss = { guideOpen = false },
        onOpenAccessibility = onOpenAccessibility,
        onOpenAppInfo = onOpenAppDetails
    )
}

@Composable
private fun OnboardingOption(
    icon: ImageVector,
    title: String,
    description: String,
    status: String,
    statusType: NsStatusType,
    onClick: () -> Unit
) {
    val colors = NsTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressFeedback { onClick() }
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .background(colors.muted, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = colors.foreground, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = NsTheme.type.bodyMedium,
                    color = colors.foreground,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.weight(1f))
                NsStatusBadge(text = status, type = statusType)
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = description,
                style = NsTheme.type.bodySmall,
                color = colors.mutedForeground,
                maxLines = 2
            )
        }
        Spacer(Modifier.width(4.dp))
        Icon(
            Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = colors.mutedForeground,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun OptionDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(NsTheme.colors.border)
    )
}
