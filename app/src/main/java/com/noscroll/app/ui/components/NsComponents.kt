package com.noscroll.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.noscroll.app.ui.theme.NsTheme
import com.noscroll.app.util.t

/**
 * Lets the app blur the screen behind a modal sheet. The sheet itself lives in a separate dialog
 * window, so a real RenderEffect can be applied to the activity content underneath.
 */
object SheetVisibility {
    var count by mutableStateOf(0)
        private set

    val isOpen: Boolean get() = count > 0

    fun acquire() {
        count++
    }

    fun release() {
        if (count > 0) count--
    }
}

fun Modifier.pressFeedback(
    enabled: Boolean = true,
    inverse: Boolean = false,
    onClick: () -> Unit
): Modifier = composed {
    val colors = NsTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.98f else 1f,
        animationSpec = tween(120),
        label = "press-scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            onClick = onClick
        )
        .drawWithContent {
            drawContent()
            if (pressed && enabled) {
                val overlay = if (inverse) colors.pressOverlayInverse else colors.pressOverlay
                val opacity = if (inverse) colors.pressOpacityInverse else colors.pressOpacity
                drawRect(color = overlay.copy(alpha = opacity))
            }
        }
}

@Composable
fun NsCard(
    modifier: Modifier = Modifier,
    inverted: Boolean = false,
    padding: Dp = 20.dp,
    shape: RoundedCornerShape = NsTheme.shapes.card,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = NsTheme.colors
    val bg = if (inverted) colors.foreground else colors.card
    Column(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .then(if (inverted) Modifier else Modifier.border(1.dp, colors.border, shape))
            .padding(padding),
        content = content
    )
}

enum class NsButtonVariant { Default, Outline, Ghost, Muted, Danger, DangerOutline, Success }
enum class NsButtonSize(val height: Dp, val horizontal: Dp) {
    Default(56.dp, 24.dp),
    Small(40.dp, 16.dp),
    Large(64.dp, 32.dp)
}

@Composable
fun NsButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: NsButtonVariant = NsButtonVariant.Default,
    size: NsButtonSize = NsButtonSize.Default,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    shape: RoundedCornerShape = NsTheme.shapes.button,
    trailing: (@Composable () -> Unit)? = null
) {
    val colors = NsTheme.colors
    val bg = when (variant) {
        NsButtonVariant.Default -> colors.foreground
        NsButtonVariant.Outline, NsButtonVariant.Ghost -> Color.Transparent
        NsButtonVariant.Muted -> colors.muted
        NsButtonVariant.Danger -> colors.danger
        NsButtonVariant.DangerOutline -> colors.danger.copy(alpha = 0.10f)
        NsButtonVariant.Success -> colors.success
    }
    val fg = when (variant) {
        NsButtonVariant.Default -> colors.background
        NsButtonVariant.Outline, NsButtonVariant.Ghost, NsButtonVariant.Muted -> colors.foreground
        NsButtonVariant.Danger -> Color.White
        NsButtonVariant.DangerOutline -> colors.danger
        NsButtonVariant.Success -> colors.background
    }
    val inverse = variant == NsButtonVariant.Default ||
        variant == NsButtonVariant.Success ||
        variant == NsButtonVariant.Danger
    Row(
        modifier = modifier
            .height(size.height)
            .clip(shape)
            .pressFeedback(enabled = enabled, inverse = inverse, onClick = onClick)
            .background(bg)
            .then(
                if (variant == NsButtonVariant.Outline) {
                    Modifier.border(1.dp, colors.border, shape)
                } else Modifier
            )
            .padding(horizontal = size.horizontal),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = if (size == NsButtonSize.Small) NsTheme.type.bodySmall else NsTheme.type.bodyMedium,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun NsIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    background: Color? = null,
    tint: Color? = null,
    border: Boolean = false,
    enabled: Boolean = true
) {
    val colors = NsTheme.colors
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .pressFeedback(
                enabled = enabled,
                inverse = background == colors.foreground
            ) { onClick() }
            .background(background ?: colors.muted)
            .then(if (border) Modifier.border(1.dp, colors.border, CircleShape) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = tint ?: colors.foreground,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun NsToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = NsTheme.colors
    val track by animateColorAsState(
        if (checked) colors.switchOn else colors.switchOff,
        tween(200),
        label = "toggle-track"
    )
    val thumb by animateColorAsState(
        if (checked) colors.switchThumbOn else colors.switchThumbOff,
        tween(200),
        label = "toggle-thumb"
    )
    val knob by animateDpAsState(
        if (checked) 23.875.dp else 3.875.dp,
        tween(200),
        label = "toggle-knob"
    )
    Box(
        modifier = modifier
            .width(46.75.dp)
            .height(26.75.dp)
            .clip(CircleShape)
            .pressFeedback(enabled = enabled) { onCheckedChange(!checked) }
            .background(track)
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(knob.roundToPx(), 0) }
                .size(19.dp)
                .clip(CircleShape)
                .background(thumb)
                .align(Alignment.CenterStart)
        )
    }
}

enum class NsStatusType { Success, Warning, Danger, Info, Neutral }

@Composable
fun NsStatusBadge(
    text: String,
    type: NsStatusType = NsStatusType.Neutral,
    modifier: Modifier = Modifier,
    inverted: Boolean = false
) {
    val colors = NsTheme.colors
    val color = when (type) {
        NsStatusType.Success -> colors.success
        NsStatusType.Warning -> colors.warning
        NsStatusType.Danger -> colors.danger
        NsStatusType.Info -> colors.info
        NsStatusType.Neutral -> colors.mutedForeground
    }
    val fg = if (inverted) colors.background else color
    val bg = if (inverted) colors.background.copy(alpha = 0.15f) else color.copy(alpha = 0.10f)
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(fg)
        )
        Spacer(Modifier.width(6.dp))
        Text(text, style = NsTheme.type.caption, color = fg, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun NsProgress(
    value: Float,
    modifier: Modifier = Modifier,
    color: Color? = null,
    trackColor: Color? = null,
    height: Dp = 6.dp
) {
    val colors = NsTheme.colors
    val fraction = value.coerceIn(0f, 1f)
    val fill = color ?: colors.foreground
    val track = trackColor ?: colors.border
    Canvas(
        modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val radius = size.height / 2f
        drawRoundRect(color = track, cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius))
        if (fraction > 0f) {
            drawRoundRect(
                color = fill,
                size = Size(size.width * fraction, size.height),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius)
            )
        }
    }
}

@Composable
fun NsCircularProgress(
    value: Float,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    stroke: Dp = 8.dp,
    color: Color? = null,
    trackColor: Color? = null,
    center: @Composable ColumnScope.() -> Unit
) {
    val colors = NsTheme.colors
    val fraction = value.coerceIn(0f, 1f)
    val fill = color ?: colors.foreground
    val track = trackColor ?: colors.border
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val strokePx = stroke.toPx()
            val inset = strokePx / 2f
            drawArc(
                color = track,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(this.size.width - strokePx, this.size.height - strokePx),
                style = Stroke(strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = fill,
                startAngle = -90f,
                sweepAngle = 360f * fraction,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(this.size.width - strokePx, this.size.height - strokePx),
                style = Stroke(strokePx, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, content = center)
    }
}

@Composable
fun NsSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier) {
        Text(
            text = title,
            style = NsTheme.type.label,
            color = NsTheme.colors.mutedForeground,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(NsTheme.shapes.section)
                .background(NsTheme.colors.card),
            content = content
        )
    }
}

@Composable
fun NsSettingRow(
    icon: ImageVector?,
    label: String,
    modifier: Modifier = Modifier,
    value: String? = null,
    valueColor: Color? = null,
    action: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    isLast: Boolean = false,
    danger: Boolean = false
) {
    val colors = NsTheme.colors
    Column(modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .then(
                    if (onClick != null) {
                        Modifier.pressFeedback { onClick() }
                    } else Modifier
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (danger) colors.danger else colors.mutedForeground,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(12.dp))
            }
            Text(
                text = label,
                style = NsTheme.type.bodyMedium,
                color = if (danger) colors.danger else colors.foreground,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (value != null) {
                Text(
                    text = value,
                    style = NsTheme.type.bodySmall,
                    color = valueColor ?: colors.mutedForeground,
                    maxLines = 1
                )
                Spacer(Modifier.width(6.dp))
            }
            if (action != null) {
                action()
            } else if (onClick != null) {
                Icon(
                    Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = colors.mutedForeground,
                    modifier = Modifier.size(20.dp)
                )
            }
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
fun NsPageHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    action: (@Composable () -> Unit)? = null
) {
    val colors = NsTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.width(44.dp), contentAlignment = Alignment.CenterStart) {
            if (onBack != null) {
                NsIconButton(
                    icon = Icons.Outlined.ArrowBack,
                    contentDescription = t("Indietro"),
                    onClick = onBack,
                    size = 44.dp,
                    background = Color.Transparent,
                    border = false
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = NsTheme.type.title,
                color = colors.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = NsTheme.type.caption,
                    color = colors.mutedForeground,
                    maxLines = 1
                )
            }
        }
        Box(
            Modifier.width(44.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            action?.invoke()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NsBottomSheet(
    open: Boolean,
    onDismiss: () -> Unit,
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    DisposableEffect(open) {
        if (open) SheetVisibility.acquire()
        onDispose {
            if (open) SheetVisibility.release()
        }
    }
    if (!open) return
    val colors = NsTheme.colors
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = colors.background.copy(alpha = 0.92f),
        contentColor = colors.foreground,
        shape = NsTheme.shapes.sheet,
        scrimColor = Color.Black.copy(alpha = if (colors.isDark) 0.58f else 0.28f),
        dragHandle = null,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.card)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = NsTheme.type.bodyMedium,
                color = colors.foreground,
                modifier = Modifier.weight(1f)
            )
            NsIconButton(
                icon = Icons.Outlined.Close,
                contentDescription = t("Chiudi"),
                onClick = onDismiss,
                size = 36.dp,
                background = colors.foreground.copy(alpha = 0.10f),
                tint = colors.foreground,
                border = false
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            colors.card.copy(alpha = if (colors.isDark) 0.55f else 0.62f),
                            colors.background.copy(alpha = 0.96f)
                        )
                    )
                )
                .padding(horizontal = 20.dp)
                .padding(top = 16.dp, bottom = 28.dp),
            content = content
        )
    }
}

@Composable
fun NsConfirmDialog(
    open: Boolean,
    title: String,
    message: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    confirmLabel: String? = null,
    cancelLabel: String? = null,
    danger: Boolean = true
) {
    if (!open) return
    val colors = NsTheme.colors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                Modifier
                    .widthIn(max = 384.dp)
                    .fillMaxWidth()
                    .clip(NsTheme.shapes.dialog)
                    .background(colors.background)
                    .padding(24.dp)
            ) {
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background((if (danger) colors.danger else colors.info).copy(alpha = 0.10f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (danger) Icons.Outlined.Close else Icons.Outlined.Check,
                        contentDescription = null,
                        tint = if (danger) colors.danger else colors.info,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(title, style = NsTheme.type.title, color = colors.foreground)
                Spacer(Modifier.height(4.dp))
                Text(message, style = NsTheme.type.bodySmall, color = colors.mutedForeground)
                Spacer(Modifier.height(24.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NsButton(
                        text = cancelLabel ?: t("Annulla"),
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        variant = NsButtonVariant.Outline
                    )
                    NsButton(
                        text = confirmLabel ?: t("Conferma"),
                        onClick = {
                            onConfirm()
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f),
                        variant = if (danger) NsButtonVariant.Danger else NsButtonVariant.Default
                    )
                }
            }
        }
    }
}

@Composable
fun NsSegmentedControl(
    options: List<String>,
    selected: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NsTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(NsTheme.shapes.section)
            .background(colors.card)
            .padding(4.dp)
    ) {
        options.forEachIndexed { index, label ->
            val active = index == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(NsTheme.shapes.small)
                    .pressFeedback(inverse = active) { onSelected(index) }
                    .background(if (active) colors.foreground else Color.Transparent),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = NsTheme.type.bodySmall,
                    color = if (active) colors.background else colors.mutedForeground,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun NsStepper(
    label: String,
    value: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    canMinus: Boolean = true,
    canPlus: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = NsTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = NsTheme.type.bodySmall, color = colors.mutedForeground, modifier = Modifier.weight(1f))
        NsIconButton(
            icon = Icons.Outlined.Remove,
            contentDescription = t("Riduci"),
            onClick = onMinus,
            size = 36.dp,
            background = colors.muted,
            enabled = canMinus
        )
        Text(
            text = value,
            style = NsTheme.type.bodyMedium,
            color = colors.foreground,
            modifier = Modifier.widthIn(min = 72.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        NsIconButton(
            icon = Icons.Outlined.Add,
            contentDescription = t("Aumenta"),
            onClick = onPlus,
            size = 36.dp,
            background = colors.muted,
            enabled = canPlus
        )
    }
}

@Composable
fun NsEditableStepper(
    label: String,
    value: Int,
    range: IntRange,
    suffix: String,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NsTheme.colors
    var text by remember { mutableStateOf(value.toString()) }
    var focused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(value, focused) {
        if (!focused) text = value.toString()
    }

    fun parsedValue(): Int =
        text.toIntOrNull()?.coerceIn(range.first, range.last) ?: value

    fun commit() {
        val next = parsedValue()
        text = next.toString()
        if (next != value) onValueChange(next)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = NsTheme.type.bodySmall,
            color = colors.mutedForeground,
            modifier = Modifier.weight(1f)
        )
        NsIconButton(
            icon = Icons.Outlined.Remove,
            contentDescription = t("Riduci"),
            onClick = {
                val next = (parsedValue() - 1).coerceIn(range.first, range.last)
                text = next.toString()
                onValueChange(next)
                focusManager.clearFocus()
            },
            size = 36.dp,
            background = colors.muted,
            enabled = parsedValue() > range.first
        )
        Box(
            modifier = Modifier
                .width(100.dp)
                .height(36.dp)
                .padding(horizontal = 6.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.muted),
            contentAlignment = Alignment.Center
        ) {
            BasicTextField(
                value = text,
                onValueChange = { candidate ->
                    if (candidate.length <= 3 && candidate.all { it.isDigit() }) {
                        text = candidate
                    }
                },
                singleLine = true,
                textStyle = NsTheme.type.bodyMedium.copy(
                    color = colors.foreground,
                    textAlign = TextAlign.Center
                ),
                cursorBrush = SolidColor(colors.foreground),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        commit()
                        focusManager.clearFocus()
                    }
                ),
                decorationBox = { inner ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(Modifier.widthIn(min = 22.dp), contentAlignment = Alignment.Center) {
                            inner()
                        }
                        if (suffix.isNotBlank() && !focused) {
                            Spacer(Modifier.width(4.dp))
                            Text(
                                suffix,
                                style = NsTheme.type.bodyMedium,
                                color = colors.foreground
                            )
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onFocusChanged { state ->
                        if (state.isFocused) {
                            focused = true
                        } else {
                            if (focused) commit()
                            focused = false
                        }
                    }
            )
            if (!focused) {
                Box(
                    Modifier
                        .matchParentSize()
                        .clickable {
                            text = ""
                            focusRequester.requestFocus()
                        }
                )
            }
        }
        NsIconButton(
            icon = Icons.Outlined.Add,
            contentDescription = t("Aumenta"),
            onClick = {
                val next = (parsedValue() + 1).coerceIn(range.first, range.last)
                text = next.toString()
                onValueChange(next)
                focusManager.clearFocus()
            },
            size = 36.dp,
            background = colors.muted,
            enabled = parsedValue() < range.last
        )
    }
}

@Composable
fun NsTag(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = NsTheme.colors.info
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = NsTheme.type.caption.copy(fontSize = 10.sp),
            color = color,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun NsStatCard(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val colors = NsTheme.colors
    Column(
        modifier = modifier
            .clip(NsTheme.shapes.section)
            .background(colors.card)
            .padding(16.dp)
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(NsTheme.shapes.small)
                .background(tint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text(label, style = NsTheme.type.caption, color = colors.mutedForeground)
        Spacer(Modifier.height(2.dp))
        Text(value, style = NsTheme.type.title, color = colors.foreground)
    }
}

@Composable
fun NsEmptyState(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier
) {
    val colors = NsTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(colors.muted),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = colors.mutedForeground, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text(title, style = NsTheme.type.bodyMedium, color = colors.foreground)
        Spacer(Modifier.height(4.dp))
        Text(
            body,
            style = NsTheme.type.bodySmall,
            color = colors.mutedForeground,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

data class NsNavItem(
    val label: String,
    val icon: ImageVector
)

@Composable
fun NsBottomNav(
    items: List<NsNavItem>,
    selected: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NsTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.background.copy(alpha = 0.96f))
            .drawBehind {
                drawLine(
                    color = colors.border,
                    start = Offset(0f, 0f),
                    end = Offset(size.width, 0f),
                    strokeWidth = 1.dp.toPx()
                )
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .height(64.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, item ->
                val active = index == selected
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .pressFeedback(inverse = false) { onSelected(index) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        item.icon,
                        contentDescription = item.label,
                        tint = if (active) colors.foreground else colors.mutedForeground,
                        modifier = Modifier.size(if (active) 22.dp else 20.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = item.label,
                        style = if (active) NsTheme.type.label else NsTheme.type.caption,
                        color = if (active) colors.foreground else colors.mutedForeground,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun NoScrollLogo(
    modifier: Modifier = Modifier,
    size: Dp = 112.dp,
    radius: Dp = 24.dp
) {
    val colors = NsTheme.colors
    val shape = RoundedCornerShape(radius)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(colors.foreground)
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val path = Path().apply {
                moveTo(w * 0.37f, h * 0.28f)
                lineTo(w * 0.77f, h * 0.50f)
                lineTo(w * 0.37f, h * 0.72f)
                close()
            }
            drawPath(path, color = colors.background)
            drawLine(
                color = colors.foreground,
                start = Offset(w * 0.28f, h * 0.80f),
                end = Offset(w * 0.76f, h * 0.20f),
                strokeWidth = w * 0.09f,
                cap = StrokeCap.Round
            )
        }
    }
}
