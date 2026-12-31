package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalGlassSettings
import com.example.ui.theme.glassTopHighlight

/**
 * Vertical rolling tabular text micro-interaction whenever a counter or KPI value changes.
 */
@Composable
fun RollingCounterText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = 1
) {
    val reduceMotion = LocalGlassSettings.current.reduceMotion
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            if (reduceMotion) {
                fadeIn(snap()) togetherWith fadeOut(snap())
            } else {
                (slideInVertically(GelMotion.snappy()) { it / 2 } + fadeIn(tween(150))) togetherWith
                    (slideOutVertically(tween(110)) { -it / 2 } + fadeOut(tween(100)))
            }
        },
        modifier = modifier,
        label = "rolling_counter_text"
    ) { value ->
        Text(
            text = value,
            style = style.copy(fontFeatureSettings = "tnum"),
            color = color,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Expressive floating accessory bar anchored directly above the soft keyboard (IME).
 * Offers quick paste, clear, custom suggestion chips, and a snappy Done pill.
 */
@Composable
fun ExpressiveImeAccessoryBar(
    visible: Boolean,
    quickChips: List<String> = emptyList(),
    onQuickChip: (String) -> Unit = {},
    onPaste: (() -> Unit)? = null,
    onClear: (() -> Unit)? = null,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassSettings.current
    val haptics = LocalHapticFeedback.current
    AnimatedVisibility(
        visible = visible,
        enter = if (glass.reduceMotion) fadeIn(snap())
        else slideInVertically(GelMotion.snappy()) { it } + fadeIn(tween(150)),
        exit = if (glass.reduceMotion) fadeOut(snap())
        else slideOutVertically(tween(120)) { it } + fadeOut(tween(100)),
        modifier = modifier
            .fillMaxWidth()
            .imePadding()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        val barShape = CircleShape
        Surface(
            shape = barShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(
                alpha = if (glass.reduceTransparency) 1f else 0.94f
            ),
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
            ),
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .glassTopHighlight(shape = barShape, strokeWidth = 1.dp, intensity = 0.8f)
                .testTag("expressive_ime_accessory_bar")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (onPaste != null) {
                        ImeMiniActionChip(
                            label = "Pegar",
                            leading = { Icon(Icons.Rounded.ContentPaste, null, Modifier.size(15.dp)) },
                            onClick = onPaste
                        )
                    }
                    if (onClear != null) {
                        ImeMiniActionChip(
                            label = "Limpiar",
                            leading = { Icon(Icons.Rounded.Close, null, Modifier.size(15.dp)) },
                            onClick = onClear
                        )
                    }
                    quickChips.forEach { chip ->
                        ImeMiniActionChip(
                            label = chip,
                            onClick = { onQuickChip(chip) }
                        )
                    }
                }
                val doneInteraction = remember { MutableInteractionSource() }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .pressBounce(doneInteraction, targetScale = 0.92f)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = doneInteraction,
                            indication = ripple(color = MaterialTheme.colorScheme.onPrimary),
                            role = Role.Button,
                            onClick = {
                                if (glass.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDone()
                            }
                        )
                        .testTag("ime_done_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                        Text(
                            "Listo",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ImeMiniActionChip(
    label: String,
    onClick: () -> Unit,
    leading: (@Composable () -> Unit)? = null
) {
    val glass = LocalGlassSettings.current
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier
            .heightIn(min = 38.dp)
            .pressBounce(interaction, targetScale = 0.92f)
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(),
                onClick = {
                    if (glass.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (leading != null) {
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.primary
                ) {
                    leading()
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

/**
 * Pure helper for Expressive numeric keypad input editing.
 */
object NumericPadMath {
    fun appendDigit(current: String, token: String, maxLength: Int = 10): String {
        if (token == ".") {
            if (current.contains(".")) return current
            return if (current.isEmpty()) "0." else "$current."
        }
        if (token.startsWith("+")) {
            val add = token.removePrefix("+").toDoubleOrNull() ?: return current
            val base = current.toDoubleOrNull() ?: 0.0
            val next = base + add
            val formatted = if (next % 1.0 == 0.0) next.toLong().toString()
            else String.format(java.util.Locale.US, "%.2f", next).trimEnd('0').trimEnd('.')
            return formatted.take(maxLength)
        }
        val clean = if (current == "0" && token != ".") token else current + token
        val dotIndex = clean.indexOf('.')
        if (dotIndex >= 0 && clean.length - dotIndex - 1 > 2) return current
        return clean.take(maxLength)
    }

    fun backspace(current: String): String =
        if (current.isEmpty()) "" else current.dropLast(1)
}

/**
 * Custom tactile M3 Expressive numeric keypad bottom sheet for fast price/amount editing
 * with organic pill keycaps, pressBounce, long-press clear, and rolling tabular display.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpressiveNumericPadSheet(
    title: String,
    initialValue: String,
    suffixLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val glass = LocalGlassSettings.current
    val haptics = LocalHapticFeedback.current
    val valueState = remember(initialValue) {
        androidx.compose.runtime.mutableStateOf(initialValue.replace(',', '.'))
    }
    val shakeOffset = remember { Animatable(0f) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Live animated readout
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { translationX = shakeOffset.value }
                    .glassTopHighlight(shape = RoundedCornerShape(24.dp), intensity = 0.6f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RollingCounterText(
                        text = valueState.value.ifEmpty { "0" },
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = com.example.ui.theme.SpaceMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (valueState.value.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.onSurface
                    )
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                        Text(
                            text = suffixLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Quick additive chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("+1", "+5", "+10", "+50").forEach { inc ->
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(CircleShape)
                            .clickable {
                                if (glass.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                valueState.value = NumericPadMath.appendDigit(valueState.value, inc)
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = inc,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = com.example.ui.theme.SpaceMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            // 4x3 expressive key grid
            val rows = listOf(
                listOf("7", "8", "9"),
                listOf("4", "5", "6"),
                listOf("1", "2", "3"),
                listOf(".", "0", "DEL")
            )
            rows.forEach { rowKeys ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowKeys.forEach { token ->
                        val isDel = token == "DEL"
                        val interaction = remember { MutableInteractionSource() }
                        val keyShape = if (isDel) CircleShape else RoundedCornerShape(22.dp)
                        Surface(
                            shape = keyShape,
                            color = if (isDel) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
                            else MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier
                                .weight(1f)
                                .height(58.dp)
                                .pressBounce(interaction, targetScale = 0.90f)
                                .clip(keyShape)
                                .semantics {
                                    contentDescription = if (isDel) "Borrar dígito (mantener para limpiar)" else "Tecla $token"
                                }
                                .combinedClickable(
                                    interactionSource = interaction,
                                    indication = ripple(),
                                    onClick = {
                                        if (glass.hapticsEnabled) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        valueState.value = if (isDel) {
                                            NumericPadMath.backspace(valueState.value)
                                        } else {
                                            NumericPadMath.appendDigit(valueState.value, token)
                                        }
                                    },
                                    onLongClick = {
                                        if (isDel) {
                                            if (glass.hapticsEnabled) {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            }
                                            valueState.value = ""
                                        }
                                    }
                                )
                                .testTag("numpad_key_$token")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isDel) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(22.dp)
                                    )
                                } else {
                                    Text(
                                        text = token,
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontFamily = com.example.ui.theme.SpaceMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(CircleShape)
                        .clickable { onDismiss() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Cancelar", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                Button(
                    onClick = {
                        if (glass.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onConfirm(valueState.value)
                        onDismiss()
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1.6f)
                        .height(52.dp)
                        .testTag("numpad_confirm_button")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Aplicar", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}
