package com.noscroll.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.noscroll.app.data.AppGraph
import com.noscroll.app.data.AppLanguage
import com.noscroll.app.data.AppSettings
import com.noscroll.app.data.AppUpdate
import com.noscroll.app.data.BlockMode
import com.noscroll.app.data.SocialApp
import com.noscroll.app.data.SocialRule
import com.noscroll.app.data.StatsSnapshot
import com.noscroll.app.data.UpdateCheck
import com.noscroll.app.data.UpdateRepository
import com.noscroll.app.service.AccessibilityHealer
import com.noscroll.app.ui.components.AccessibilityGuideSheet
import com.noscroll.app.ui.components.NsBottomSheet
import com.noscroll.app.ui.components.NsButton
import com.noscroll.app.ui.components.NsButtonSize
import com.noscroll.app.ui.components.NsButtonVariant
import com.noscroll.app.ui.components.NsCard
import com.noscroll.app.ui.components.NsConfirmDialog
import com.noscroll.app.ui.components.NsPageHeader
import com.noscroll.app.ui.components.NsSection
import com.noscroll.app.ui.components.NsSettingRow
import com.noscroll.app.ui.components.NsEditableStepper
import com.noscroll.app.ui.components.NsStatusBadge
import com.noscroll.app.ui.components.NsStatusType
import com.noscroll.app.ui.components.NsToggle
import com.noscroll.app.ui.components.NoScrollLogo
import com.noscroll.app.ui.components.SocialBrandLogo
import com.noscroll.app.ui.components.pressFeedback
import com.noscroll.app.ui.theme.NsTheme
import com.noscroll.app.util.AccessibilityUtils
import com.noscroll.app.util.ShareUtils
import com.noscroll.app.util.t
import com.noscroll.app.util.tf
import java.io.File
import kotlinx.coroutines.launch

private enum class Picker { Theme, Language, Privacy, ResetToday, ResetAll, AutoHeal, Share }

private sealed interface UpdateUi {
    data object Idle : UpdateUi
    data object Checking : UpdateUi
    data object UpToDate : UpdateUi
    data object NoReleases : UpdateUi
    data class Available(val update: AppUpdate) : UpdateUi
    data class NeedsPermission(val update: AppUpdate) : UpdateUi
    data class Downloading(val progress: Int) : UpdateUi
    data class Ready(val file: File) : UpdateUi
    data class Error(val kind: UpdateError, val detail: String? = null) : UpdateUi
}

private enum class UpdateError { NoApk, Network, Http, Download, Install }

@Composable
fun SettingsScreen(
    settings: AppSettings,
    stats: StatsSnapshot,
    serviceEnabled: Boolean
) {
    val colors = NsTheme.colors
    val context = LocalContext.current
    var picker by remember { mutableStateOf<Picker?>(null) }
    var socialSheet by remember { mutableStateOf<SocialApp?>(null) }
    var guideOpen by remember { mutableStateOf(false) }
    val version = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "1.0.0"
    }
    var updateState by remember { mutableStateOf<UpdateUi>(UpdateUi.Idle) }
    val scope = rememberCoroutineScope()

    fun checkUpdates() {
        if (updateState is UpdateUi.Checking || updateState is UpdateUi.Downloading) return
        updateState = UpdateUi.Checking
        scope.launch {
            updateState = when (val result = UpdateRepository.check(version)) {
                is UpdateCheck.Available -> UpdateUi.Available(result.update)
                UpdateCheck.UpToDate -> UpdateUi.UpToDate
                UpdateCheck.NoReleases -> UpdateUi.NoReleases
                UpdateCheck.NoApk -> UpdateUi.Error(UpdateError.NoApk)
                UpdateCheck.NetworkError -> UpdateUi.Error(UpdateError.Network)
                is UpdateCheck.Failed -> UpdateUi.Error(UpdateError.Http, result.detail)
            }
        }
    }

    fun startUpdate(update: AppUpdate) {
        if (updateState is UpdateUi.Downloading) return
        if (!UpdateRepository.canInstall(context)) {
            UpdateRepository.openInstallPermission(context)
            updateState = UpdateUi.NeedsPermission(update)
            return
        }
        updateState = UpdateUi.Downloading(0)
        scope.launch {
            runCatching {
                UpdateRepository.download(context, update) { percent ->
                    updateState = UpdateUi.Downloading(percent)
                }
            }.onSuccess { file ->
                updateState = UpdateUi.Ready(file)
                runCatching { UpdateRepository.install(context, file) }
                    .onFailure { updateState = UpdateUi.Error(UpdateError.Install, it.message) }
            }.onFailure {
                updateState = UpdateUi.Error(UpdateError.Download, it.message)
            }
        }
    }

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
            NsPageHeader(
                title = t("Impostazioni"),
                modifier = Modifier.padding(top = 20.dp, bottom = 12.dp)
            )

            NsCard(padding = 16.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NoScrollLogo(size = 56.dp, radius = 16.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "NoScroll",
                            style = NsTheme.type.bodyMedium,
                            color = colors.foreground,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            t("Protezione social"),
                            style = NsTheme.type.bodySmall,
                            color = colors.mutedForeground
                        )
                    }
                    NsStatusBadge(
                        text = if (serviceEnabled) t("ATTIVO") else "OFF",
                        type = if (serviceEnabled) NsStatusType.Success else NsStatusType.Danger
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            NsSection(t("Social")) {
                SocialApp.entries.forEachIndexed { index, app ->
                    SocialSettingRow(
                        app = app,
                        rule = settings.rule(app),
                        installed = isSocialInstalled(context, app),
                        onClick = { socialSheet = app },
                        onToggle = { AppGraph.settings.setSocialEnabled(app, it) },
                        isLast = index == SocialApp.entries.lastIndex
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            NsSection(t("Dati")) {
                NsSettingRow(
                    icon = Icons.Outlined.Schedule,
                    label = t("Contatori di oggi"),
                    value = "${stats.today.blocked} ${t("blocchi")}",
                    onClick = { picker = Picker.ResetToday },
                    isLast = true
                )
            }

            Spacer(Modifier.height(24.dp))
            NsSection(t("Sistema")) {
                NsSettingRow(
                    icon = Icons.Outlined.AccessibilityNew,
                    label = t("Accessibilità"),
                    value = if (serviceEnabled) t("Attiva") else t("Disattivata"),
                    valueColor = if (serviceEnabled) colors.success else colors.danger,
                    onClick = { guideOpen = true }
                )
                NsSettingRow(
                    icon = Icons.Outlined.BatterySaver,
                    label = t("Ottimizzazione batteria"),
                    value = t("Apri"),
                    onClick = { AccessibilityUtils.openBatterySettings(context) }
                )
                NsSettingRow(
                    icon = Icons.Outlined.Autorenew,
                    label = t("Auto-ripristino"),
                    value = if (AccessibilityHealer.canWrite(context)) t("Attivo") else t("Manuale"),
                    valueColor = if (AccessibilityHealer.canWrite(context)) colors.success else colors.mutedForeground,
                    onClick = { picker = Picker.AutoHeal }
                )
                NsSettingRow(
                    icon = Icons.Outlined.Language,
                    label = t("Lingua"),
                    value = settings.language.label,
                    onClick = { picker = Picker.Language }
                )
                NsSettingRow(
                    icon = Icons.Outlined.DarkMode,
                    label = t("Tema"),
                    value = themeLabel(settings.theme),
                    onClick = { picker = Picker.Theme },
                    isLast = true
                )
            }

            Spacer(Modifier.height(24.dp))
            NsSection(t("Avvisi")) {
                NsSettingRow(
                    icon = Icons.Outlined.Notifications,
                    label = t("Overlay di blocco"),
                    action = {
                        NsToggle(
                            checked = settings.overlayEnabled,
                            onCheckedChange = { AppGraph.settings.setOverlay(it) }
                        )
                    }
                )
                NsSettingRow(
                    icon = Icons.Outlined.Vibration,
                    label = t("Vibrazione"),
                    action = {
                        NsToggle(
                            checked = settings.hapticsEnabled,
                            onCheckedChange = { AppGraph.settings.setHaptics(it) }
                        )
                    },
                    isLast = true
                )
            }

            Spacer(Modifier.height(24.dp))
            NsSection(t("Aggiornamenti")) {
                val state = updateState
                val busy = state is UpdateUi.Checking || state is UpdateUi.Downloading
                val onRowClick: (() -> Unit)? = if (busy) null else ({ checkUpdates() })
                NsSettingRow(
                    icon = Icons.Outlined.Download,
                    label = t("Aggiornamenti"),
                    value = when (state) {
                        UpdateUi.Idle -> t("Verifica")
                        UpdateUi.Checking -> t("Controllo…")
                        UpdateUi.UpToDate -> t("Aggiornato")
                        UpdateUi.NoReleases -> t("Nessuna release")
                        is UpdateUi.Available -> "v${state.update.versionName}"
                        is UpdateUi.NeedsPermission -> t("Da consentire")
                        is UpdateUi.Downloading -> "${state.progress}%"
                        is UpdateUi.Ready -> t("Pronto")
                        is UpdateUi.Error -> t("Errore")
                    },
                    valueColor = when (state) {
                        is UpdateUi.Available -> colors.success
                        is UpdateUi.NeedsPermission -> colors.warning
                        is UpdateUi.Error -> colors.danger
                        else -> null
                    },
                    onClick = onRowClick,
                    isLast = state is UpdateUi.Idle ||
                        state is UpdateUi.Checking ||
                        state is UpdateUi.UpToDate ||
                        state is UpdateUi.NoReleases
                )
                when (state) {
                    is UpdateUi.Available -> UpdateStatus(
                        message = tf("Nuova versione %s disponibile.", state.update.versionName),
                        actionLabel = t("Aggiorna"),
                        onAction = { startUpdate(state.update) }
                    )

                    is UpdateUi.NeedsPermission -> UpdateStatus(
                        message = t("Consenti a NoScroll di installare app, poi tocca Aggiorna."),
                        actionLabel = t("Aggiorna"),
                        danger = true,
                        onAction = { startUpdate(state.update) }
                    )

                    is UpdateUi.Downloading -> UpdateStatus(
                        message = tf("Download %d%%", state.progress)
                    )

                    is UpdateUi.Ready -> UpdateStatus(
                        message = t("Download completato."),
                        actionLabel = t("Installa"),
                        onAction = { UpdateRepository.install(context, state.file) }
                    )

                    is UpdateUi.Error -> UpdateStatus(
                        message = when (state.kind) {
                            UpdateError.NoApk -> t("APK non trovata nella release")
                            UpdateError.Network -> t("Errore di rete")
                            UpdateError.Http -> tf("Errore: %s", state.detail ?: "")
                            UpdateError.Download -> t("Download non riuscito")
                            UpdateError.Install -> t("Installazione non riuscita")
                        },
                        actionLabel = t("Riprova"),
                        danger = true,
                        onAction = { checkUpdates() }
                    )

                    else -> Unit
                }
            }

            Spacer(Modifier.height(24.dp))
            NsSection(t("Informazioni")) {
                NsSettingRow(
                    icon = Icons.Outlined.PrivacyTip,
                    label = t("Privacy"),
                    onClick = { picker = Picker.Privacy }
                )
                NsSettingRow(
                    icon = Icons.Outlined.Share,
                    label = t("Condividi NoScroll"),
                    value = "WhatsApp",
                    onClick = { picker = Picker.Share }
                )
                NsSettingRow(
                    icon = Icons.Outlined.Info,
                    label = t("Versione"),
                    value = version,
                    isLast = true
                )
            }

            Spacer(Modifier.height(20.dp))
            NsButton(
                text = t("Azzera tutti i dati"),
                onClick = { picker = Picker.ResetAll },
                modifier = Modifier.fillMaxWidth(),
                variant = NsButtonVariant.DangerOutline,
                icon = Icons.Outlined.Delete
            )
        }
    }

    socialSheet?.let { app ->
        val rule = settings.rule(app)
        val installed = isSocialInstalled(context, app)
        val today = stats.targetToday(app)
        NsBottomSheet(
            open = true,
            onDismiss = { socialSheet = null },
            title = app.label
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (installed) t("Social attivo") else t("App non installata"),
                        style = NsTheme.type.bodyMedium,
                        color = colors.foreground
                    )
                    Text(
                        text = if (installed) {
                            tf("Blocco e limiti valgono solo per %s.", app.label)
                        } else {
                            tf("Installa %s per attivare il blocco.", app.label)
                        },
                        style = NsTheme.type.caption,
                        color = colors.mutedForeground
                    )
                }
                NsToggle(
                    checked = installed && rule.enabled,
                    onCheckedChange = { AppGraph.settings.setSocialEnabled(app, it) },
                    enabled = installed
                )
            }

            Spacer(Modifier.height(18.dp))
            Text(
                t("Modalità"),
                style = NsTheme.type.label,
                color = colors.mutedForeground
            )
            Spacer(Modifier.height(4.dp))
            ChoiceRow(
                icon = Icons.Outlined.Block,
                title = t("Rigido"),
                description = t("Blocca ogni video, sempre."),
                selected = rule.mode == BlockMode.RIGID,
                onClick = { AppGraph.settings.setSocialMode(app, BlockMode.RIGID) }
            )
            ModeDivider()
            ChoiceRow(
                icon = Icons.Outlined.Timer,
                title = t("Tempo"),
                description = t("Minuti al giorno per questo social."),
                selected = rule.mode == BlockMode.TIME,
                onClick = { AppGraph.settings.setSocialMode(app, BlockMode.TIME) }
            )
            ModeDivider()
            ChoiceRow(
                icon = Icons.Outlined.Videocam,
                title = t("Video"),
                description = t("Numero di video al giorno per questo social."),
                selected = rule.mode == BlockMode.VIDEOS,
                onClick = { AppGraph.settings.setSocialMode(app, BlockMode.VIDEOS) }
            )

            when (rule.mode) {
                BlockMode.RIGID -> {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        t("La modalità rigida non ha limiti: ogni video viene bloccato."),
                        style = NsTheme.type.bodySmall,
                        color = colors.mutedForeground
                    )
                }

                BlockMode.TIME -> NsEditableStepper(
                    label = t("Minuti al giorno"),
                    value = rule.dailyMinutes,
                    range = 1..240,
                    suffix = "min",
                    onValueChange = { AppGraph.settings.setSocialMinutes(app, it) }
                )

                BlockMode.VIDEOS -> NsEditableStepper(
                    label = t("Video al giorno"),
                    value = rule.dailyVideos,
                    range = 1..500,
                    suffix = t("video"),
                    onValueChange = { AppGraph.settings.setSocialVideos(app, it) }
                )
            }

            Spacer(Modifier.height(12.dp))
            Text(
                tf(
                    "Oggi: %d video · %ds · %d blocchi",
                    today.videos,
                    today.seconds,
                    today.blocked
                ),
                style = NsTheme.type.caption,
                color = colors.mutedForeground
            )
        }
    }

    NsBottomSheet(
        open = picker == Picker.Language,
        onDismiss = { picker = null },
        title = t("Lingua")
    ) {
        AppLanguage.entries.forEach { language ->
            ChoiceRow(
                icon = Icons.Outlined.Language,
                title = language.label,
                description = "",
                selected = settings.language == language,
                onClick = {
                    AppGraph.settings.setLanguage(language)
                    picker = null
                }
            )
        }
    }

    NsBottomSheet(
        open = picker == Picker.Theme,
        onDismiss = { picker = null },
        title = t("Tema")
    ) {
        ChoiceRow(
            icon = Icons.Outlined.Schedule,
            title = t("Sistema"),
            description = t("Segue il tema del telefono."),
            selected = settings.theme == "system",
            onClick = {
                AppGraph.settings.setTheme("system")
                picker = null
            }
        )
        ChoiceRow(
            icon = Icons.Outlined.DarkMode,
            title = t("Inverti"),
            description = t("Capovolge chiaro e scuro."),
            selected = settings.theme == "invert",
            onClick = {
                AppGraph.settings.setTheme("invert")
                picker = null
            }
        )
    }

    NsBottomSheet(
        open = picker == Picker.Privacy,
        onDismiss = { picker = null },
        title = t("Privacy")
    ) {
        Text(
            t("NoScroll usa il servizio Accessibilità per leggere solo la struttura delle schermate dei social supportati: ID delle viste, dimensioni e stato di visibilità. Non legge titoli, commenti o contenuti dei video. Internet serve solo per controllare gli aggiornamenti da GitHub, quando lo richiedi. Non invia dati: tutto resta sul telefono."),
            style = NsTheme.type.bodySmall,
            color = colors.mutedForeground
        )
    }

    NsBottomSheet(
        open = picker == Picker.AutoHeal,
        onDismiss = { picker = null },
        title = t("Auto-ripristino Accessibilità")
    ) {
        Text(
            t(
                if (AccessibilityHealer.canWrite(context)) {
                    "Attivo. Se Android o HyperOS disattivano l'Accessibilità, NoScroll la riattiva all'avvio, dopo un aggiornamento e ogni 15 minuti. Nessun dato lascia il telefono."
                } else {
                    "Non disponibile: manca il permesso di scrittura delle impostazioni protette. Puoi concederlo una volta da PC con:\n\nadb shell pm grant com.noscroll.app android.permission.WRITE_SECURE_SETTINGS\n\nPoi riapri NoScroll. Senza questo permesso, dopo un aggiornamento dovrai riattivare l'Accessibilità a mano."
                }
            ),
            style = NsTheme.type.bodySmall,
            color = colors.mutedForeground
        )
    }

    NsBottomSheet(
        open = picker == Picker.Share,
        onDismiss = { picker = null },
        title = t("Condividi NoScroll")
    ) {
        Text(
            t("WhatsApp spesso blocca i file APK. Manda lo ZIP: chi lo riceve estrae l'APK e lo installa. In alternativa scegli un'altra app o invia solo il messaggio."),
            style = NsTheme.type.bodySmall,
            color = colors.mutedForeground
        )
        Spacer(Modifier.height(16.dp))
        NsButton(
            text = t("WhatsApp (ZIP)"),
            onClick = {
                ShareUtils.shareZipToWhatsApp(context)
                picker = null
            },
            modifier = Modifier.fillMaxWidth(),
            icon = Icons.Outlined.Share
        )
        Spacer(Modifier.height(10.dp))
        NsButton(
            text = t("Altre app (APK)"),
            onClick = {
                ShareUtils.shareApk(context)
                picker = null
            },
            modifier = Modifier.fillMaxWidth(),
            variant = NsButtonVariant.Outline
        )
        Spacer(Modifier.height(10.dp))
        NsButton(
            text = t("Solo messaggio"),
            onClick = {
                ShareUtils.shareMessage(context)
                picker = null
            },
            modifier = Modifier.fillMaxWidth(),
            variant = NsButtonVariant.Ghost
        )
    }

    NsConfirmDialog(
        open = picker == Picker.ResetToday,
        title = t("Azzerare i contatori di oggi?"),
        message = t("Tempo, video e blocchi di oggi tornano a zero. Lo storico resta."),
        confirmLabel = t("Azzera"),
        onDismiss = { picker = null },
        onConfirm = { AppGraph.stats.resetToday() }
    )

    NsConfirmDialog(
        open = picker == Picker.ResetAll,
        title = t("Azzerare tutti i dati?"),
        message = t("Statistiche, storico e contatori vengono eliminati. Le impostazioni restano."),
        confirmLabel = t("Azzera tutto"),
        onDismiss = { picker = null },
        onConfirm = { AppGraph.stats.resetAll() }
    )

    AccessibilityGuideSheet(
        open = guideOpen,
        serviceEnabled = serviceEnabled,
        onDismiss = { guideOpen = false },
        onOpenAccessibility = { AccessibilityUtils.openAccessibilityServiceDetails(context) },
        onOpenAppInfo = { AccessibilityUtils.openAppDetails(context) }
    )
}

@Composable
private fun UpdateStatus(
    message: String,
    actionLabel: String? = null,
    danger: Boolean = false,
    onAction: () -> Unit = {}
) {
    val colors = NsTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        Text(
            text = message,
            style = NsTheme.type.bodySmall,
            color = if (danger) colors.danger else colors.mutedForeground
        )
        if (actionLabel != null) {
            Spacer(Modifier.height(10.dp))
            NsButton(
                text = actionLabel,
                onClick = onAction,
                modifier = Modifier.fillMaxWidth(),
                size = NsButtonSize.Small
            )
        }
    }
}

@Composable
private fun SocialSettingRow(
    app: SocialApp,
    rule: SocialRule,
    installed: Boolean,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
    isLast: Boolean
) {
    val colors = NsTheme.colors
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .pressFeedback { onClick() }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SocialBrandLogo(app = app, size = 36.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    app.label,
                    style = NsTheme.type.bodyMedium,
                    color = colors.foreground
                )
                Text(
                    if (installed) ruleLabel(rule) else t("Non installata"),
                    style = NsTheme.type.caption,
                    color = if (installed) colors.mutedForeground else colors.danger
                )
            }
            Spacer(Modifier.width(8.dp))
            NsToggle(
                checked = installed && rule.enabled,
                onCheckedChange = onToggle,
                enabled = installed
            )
        }
        if (!isLast) {
            Box(
                Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.border)
            )
        }
    }
}

@Composable
private fun ChoiceRow(
    icon: ImageVector,
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = NsTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressFeedback { onClick() }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(40.dp)
                .background(colors.muted, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = colors.foreground, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = NsTheme.type.bodyMedium, color = colors.foreground)
            Text(description, style = NsTheme.type.caption, color = colors.mutedForeground)
        }
        Box(
            Modifier
                .size(24.dp)
                .then(
                    if (selected) {
                        Modifier.background(colors.foreground, CircleShape)
                    } else {
                        Modifier
                            .background(colors.background, CircleShape)
                            .border(1.dp, colors.border, CircleShape)
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    Icons.Outlined.Check,
                    contentDescription = null,
                    tint = colors.background,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun ModeDivider() {
    val colors = NsTheme.colors
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = 52.dp)
            .height(1.dp)
            .background(colors.border.copy(alpha = 0.65f))
    )
}

@Composable
private fun themeLabel(theme: String): String =
    if (theme == "invert") t("Inverti") else t("Sistema")

@Composable
private fun ruleLabel(rule: SocialRule): String = when (rule.mode) {
    BlockMode.RIGID -> t("Rigido")
    BlockMode.TIME -> "${rule.dailyMinutes} min"
    BlockMode.VIDEOS -> tf("%d video", rule.dailyVideos)
}

private fun isSocialInstalled(context: android.content.Context, app: SocialApp): Boolean =
    app.packages.any { AccessibilityUtils.isPackageInstalled(context, it) }
