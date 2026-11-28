package com.noscroll.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.noscroll.app.ui.theme.NsTheme
import com.noscroll.app.util.t

@Composable
fun AccessibilityGuideSheet(
    open: Boolean,
    serviceEnabled: Boolean,
    onDismiss: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenAppInfo: () -> Unit
) {
    if (!open) return
    val colors = NsTheme.colors
    NsBottomSheet(
        open = open,
        onDismiss = onDismiss,
        title = t("Attiva Accessibilità")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 430.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(48.dp)
                        .background(colors.muted, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.AccessibilityNew,
                        contentDescription = null,
                        tint = colors.foreground,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = t("NoScroll — blocco video social"),
                        style = NsTheme.type.bodyMedium,
                        color = colors.foreground,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (serviceEnabled) t("Già attivo") else t("Da attivare nelle impostazioni"),
                        style = NsTheme.type.bodySmall,
                        color = if (serviceEnabled) colors.success else colors.mutedForeground
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            GuideStep(
                number = "1",
                title = t("Apri Accessibilità"),
                body = t("Usa il pulsante qui sotto. Se non si apre la pagina giusta, apri Impostazioni e cerca “Accessibilità” o “NoScroll”.")
            )
            GuideStep(
                number = "2",
                title = t("Samsung / One UI"),
                body = t("Scorri fino a “Applicazioni installate” → NoScroll — blocco video social → attiva l'interruttore. Quando Samsung chiede il “controllo totale”, tocca Consenti.")
            )
            GuideStep(
                number = "3",
                title = t("Android stock / altri"),
                body = t("Scorri fino a “App installate” / “Servizi scaricati” → NoScroll - blocco video social → attiva.")
            )
            GuideStep(
                number = "4",
                title = t("Android 13+"),
                body = t("Se il toggle è bloccato: Impostazioni → App → NoScroll → menu ⋮ → Consenti impostazioni limitate. Se l'opzione non c'è, disattiva Sicurezza e privacy → Blocco automatico.")
            )
            GuideStep(
                number = "5",
                title = t("Torna in NoScroll"),
                body = t("Lo stato in alto deve diventare “Attivo”. Se resta “Da attivare”, riapri questa guida.")
            )

            Spacer(Modifier.height(8.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(colors.muted.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = colors.mutedForeground,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = t("NoScroll legge solo la struttura delle schermate dei social supportati. Non legge video, commenti o testo. Nessun dato lascia il telefono."),
                    style = NsTheme.type.caption,
                    color = colors.mutedForeground
                )
            }

            Spacer(Modifier.height(18.dp))
            NsButton(
                text = t("Apri Accessibilità"),
                onClick = {
                    onDismiss()
                    onOpenAccessibility()
                },
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Outlined.AccessibilityNew
            )
            Spacer(Modifier.height(10.dp))
            NsButton(
                text = t("Apri info app"),
                onClick = {
                    onDismiss()
                    onOpenAppInfo()
                },
                modifier = Modifier.fillMaxWidth(),
                variant = NsButtonVariant.Outline,
                icon = Icons.Outlined.Info
            )
            Spacer(Modifier.height(8.dp))
            NsButton(
                text = t("Ho attivato"),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                variant = NsButtonVariant.Ghost
            )
        }
    }
}

@Composable
private fun GuideStep(
    number: String,
    title: String,
    body: String
) {
    val colors = NsTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            Modifier
                .size(24.dp)
                .background(colors.foreground, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                style = NsTheme.type.caption,
                color = colors.background,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = NsTheme.type.bodyMedium,
                color = colors.foreground,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = body,
                style = NsTheme.type.bodySmall,
                color = colors.mutedForeground
            )
        }
    }
}
