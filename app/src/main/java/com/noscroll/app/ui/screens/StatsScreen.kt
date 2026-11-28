package com.noscroll.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.noscroll.app.data.AppSettings
import com.noscroll.app.data.DayRecord
import com.noscroll.app.data.SocialApp
import com.noscroll.app.data.SocialRule
import com.noscroll.app.data.StatsSnapshot
import com.noscroll.app.ui.components.NsCard
import com.noscroll.app.ui.components.NsEmptyState
import com.noscroll.app.ui.components.NsIconButton
import com.noscroll.app.ui.components.NsPageHeader
import com.noscroll.app.ui.components.NsSection
import com.noscroll.app.ui.components.NsSegmentedControl
import com.noscroll.app.ui.components.NsStatCard
import com.noscroll.app.ui.components.NsStatusBadge
import com.noscroll.app.ui.components.NsStatusType
import com.noscroll.app.ui.theme.NsTheme
import com.noscroll.app.util.Formatters
import com.noscroll.app.util.LocalLanguage
import com.noscroll.app.util.t
import com.noscroll.app.util.tf
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.max

@Composable
fun StatsScreen(
    settings: AppSettings,
    stats: StatsSnapshot,
    onOpenSettings: () -> Unit
) {
    val colors = NsTheme.colors
    var period by rememberSaveable { mutableIntStateOf(0) }
    val days = when (period) {
        1 -> 7
        2 -> 30
        else -> 1
    }
    val record = stats.aggregate(days)
    val periodLabel = when (period) {
        1 -> t("7 giorni")
        2 -> t("30 giorni")
        else -> t("Oggi")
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
                title = t("Attività"),
                modifier = Modifier.padding(top = 20.dp, bottom = 12.dp),
                action = {
                    NsIconButton(
                        icon = Icons.Outlined.Settings,
                        contentDescription = t("Impostazioni"),
                        onClick = onOpenSettings,
                        size = 40.dp
                    )
                }
            )

            NsSegmentedControl(
                options = listOf(t("Oggi"), t("7 giorni"), t("30 giorni")),
                selected = period,
                onSelected = { period = it }
            )
            Spacer(Modifier.height(20.dp))

            NsCard(inverted = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = t("Video bloccati"),
                        style = NsTheme.type.bodySmall,
                        color = colors.background.copy(alpha = 0.7f)
                    )
                    Spacer(Modifier.weight(1f))
                    NsStatusBadge(
                        text = periodLabel,
                        type = NsStatusType.Neutral,
                        inverted = true
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "${record.blocked}",
                    style = NsTheme.type.display,
                    color = colors.background
                )
                Text(
                    text = if (record.blocked == 1) t("blocco") else t("blocchi"),
                    style = NsTheme.type.caption,
                    color = colors.background.copy(alpha = 0.65f)
                )
            }

            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NsStatCard(
                    icon = Icons.Outlined.Timer,
                    label = t("Tempo social"),
                    value = Formatters.duration(record.seconds),
                    tint = colors.info,
                    modifier = Modifier.weight(1f)
                )
                NsStatCard(
                    icon = Icons.Outlined.Videocam,
                    label = t("Video avviati"),
                    value = "${record.videos}",
                    tint = colors.warning,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(24.dp))
            NsSection(t("Social di oggi")) {
                val activeSocials = settings.activeSocials
                if (activeSocials.isEmpty()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            t("Nessun social attivo."),
                            style = NsTheme.type.bodyMedium,
                            color = colors.foreground
                        )
                        Text(
                            t("Abilita un social nelle Impostazioni."),
                            style = NsTheme.type.caption,
                            color = colors.mutedForeground
                        )
                    }
                } else {
                    activeSocials.forEachIndexed { index, app ->
                        val rule = settings.rule(app)
                        val usage = stats.targetToday(app)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    app.label,
                                    style = NsTheme.type.bodyMedium,
                                    color = colors.foreground
                                )
                                Text(
                                    ruleSummary(rule),
                                    style = NsTheme.type.caption,
                                    color = colors.mutedForeground
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    usageLabel(rule, usage),
                                    style = NsTheme.type.bodySmall,
                                    color = if (isOver(rule, usage)) colors.danger else colors.foreground
                                )
                                Text(
                                    "${usage.blocked} ${t("blocchi")}",
                                    style = NsTheme.type.caption,
                                    color = colors.mutedForeground
                                )
                            }
                        }
                        if (index != activeSocials.lastIndex) {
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
            }

            Spacer(Modifier.height(24.dp))
            NsSection(t("Ultimi 7 giorni")) {
                WeeklyBars(stats)
            }

            Spacer(Modifier.height(24.dp))
            NsSection(t("Ultimi blocchi")) {
                if (stats.recentBlocks.isEmpty()) {
                    NsEmptyState(
                        icon = Icons.Outlined.Block,
                        title = t("Nessun blocco"),
                        body = t("Quando NoScroll ferma un video, lo vedi qui.")
                    )
                } else {
                    stats.recentBlocks.takeLast(8).reversed().forEachIndexed { index, event ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier
                                    .size(32.dp)
                                    .background(colors.danger.copy(alpha = 0.10f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.Block,
                                    contentDescription = null,
                                    tint = colors.danger,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    t(event.reason),
                                    style = NsTheme.type.bodySmall,
                                    color = colors.foreground
                                )
                                Text(
                                    "${event.target?.label ?: t("Video")} · ${Formatters.time(event.at)}",
                                    style = NsTheme.type.caption,
                                    color = colors.mutedForeground
                                )
                            }
                        }
                        if (index != stats.recentBlocks.takeLast(8).lastIndex) {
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
            }
        }
    }
}

@Composable
private fun WeeklyBars(stats: StatsSnapshot) {
    val colors = NsTheme.colors
    val locale = Locale.forLanguageTag(LocalLanguage.current.key)
    val days = lastSevenDays(stats)
    val maxValue = max(1, days.maxOfOrNull { it.blocked } ?: 1)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        days.forEach { day ->
            val fraction = day.blocked.toFloat() / maxValue
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Text(
                    text = if (day.blocked > 0) "${day.blocked}" else "",
                    style = NsTheme.type.caption,
                    color = colors.mutedForeground
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.56f)
                        .height(96.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(fraction.coerceAtLeast(if (day.blocked > 0) 0.08f else 0.02f))
                            .background(
                                if (day.day == LocalDate.now().toString()) colors.foreground
                                else colors.foreground.copy(alpha = 0.18f),
                                RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)
                            )
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = LocalDate.parse(day.day)
                        .dayOfWeek
                        .getDisplayName(TextStyle.NARROW, locale),
                    style = NsTheme.type.caption,
                    color = colors.mutedForeground,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun ruleSummary(rule: SocialRule): String = when (rule.mode) {
    com.noscroll.app.data.BlockMode.RIGID -> t("Rigido")
    com.noscroll.app.data.BlockMode.TIME -> tf("Tempo · %d min", rule.dailyMinutes)
    com.noscroll.app.data.BlockMode.VIDEOS -> tf("Video · %d al giorno", rule.dailyVideos)
}

@Composable
private fun usageLabel(rule: SocialRule, usage: DayRecord): String = when (rule.mode) {
    com.noscroll.app.data.BlockMode.RIGID -> tf("%d video", usage.videos)
    com.noscroll.app.data.BlockMode.TIME ->
        "${Formatters.durationLong(usage.seconds)} / ${rule.dailyMinutes} min"
    com.noscroll.app.data.BlockMode.VIDEOS -> tf("%d / %d video", usage.videos, rule.dailyVideos)
}

private fun isOver(rule: SocialRule, usage: DayRecord): Boolean = when (rule.mode) {
    com.noscroll.app.data.BlockMode.RIGID -> false
    com.noscroll.app.data.BlockMode.TIME -> usage.seconds >= rule.dailyMinutes * 60L
    com.noscroll.app.data.BlockMode.VIDEOS -> usage.videos >= rule.dailyVideos
}

private fun lastSevenDays(stats: StatsSnapshot): List<DayRecord> {
    val today = LocalDate.now()
    val byDay = (stats.history + stats.today).associateBy { it.day }
    return (6 downTo 0).map { offset ->
        val day = today.minusDays(offset.toLong()).toString()
        byDay[day] ?: DayRecord(day, 0L, 0, 0)
    }
}
