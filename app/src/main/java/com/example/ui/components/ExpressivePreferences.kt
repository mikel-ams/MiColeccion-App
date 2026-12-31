package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.ViewQuilt
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.GlassProfile
import com.example.ui.theme.LocalGlassSettings
import com.example.ui.theme.LocalMotionTokens
import com.example.ui.theme.glassTopHighlight
import kotlin.math.roundToInt

/**
 * Lightweight synchronized mirror of DataStore visual preferences (kept in sync by MiColeccionTheme).
 * Do NOT persist directly from UI code; write via ExportAndSettingsViewModel -> PreferencesRepository.
 */
internal object VisualPrefs {
    var profile by mutableStateOf(GlassProfile.FROSTED)
    var lighting by mutableStateOf(true)
    var blur by mutableStateOf(true)
    var reduced by mutableStateOf(false)
    var speed by mutableFloatStateOf(1f)
    var tactile by mutableStateOf(true)
    val sections = linkedMapOf(
        "groups" to "Grupos",
        "daily" to "Sugerencias",
        "new" to "Nuevos",
        "used" to "Usados"
    )
    var hidden by mutableStateOf(emptySet<String>())

    fun ms(value: Int): Int {
        if (reduced) return 0
        val safeSpeed = speed.coerceIn(0.75f, 1.5f)
        return (value / safeSpeed).roundToInt().coerceAtLeast(16)
    }
}

/**
 * Native Material 3 Expressive organic burst shape (replaces manual sinusoidal GenericShape).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun bloomShape(): Shape = MaterialShapes.SoftBurst.toShape()

/**
 * Mornye-inspired inset grouped list geometry: 24.dp outer corners, 8.dp inner corners.
 */
internal fun insetItemShape(
    index: Int,
    count: Int,
    outerCorner: Dp = 24.dp,
    innerCorner: Dp = 8.dp
): RoundedCornerShape {
    if (count <= 1) return RoundedCornerShape(outerCorner)
    return when (index) {
        0 -> RoundedCornerShape(
            topStart = outerCorner,
            topEnd = outerCorner,
            bottomStart = innerCorner,
            bottomEnd = innerCorner
        )
        count - 1 -> RoundedCornerShape(
            topStart = innerCorner,
            topEnd = innerCorner,
            bottomStart = outerCorner,
            bottomEnd = outerCorner
        )
        else -> RoundedCornerShape(innerCorner)
    }
}

/**
 * Grouped column with Mornye's characteristic 3.dp tight vertical rhythm between inset items.
 */
@Composable
internal fun InsetGroupColumn(
    modifier: Modifier = Modifier,
    spacing: Dp = 3.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing),
        content = content
    )
}

/**
 * Subtle physical press-bounce micro-interaction calibrated to the active MotionTokens.
 */
@Composable
internal fun Modifier.pressBounce(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    targetScale: Float = 0.965f
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val reduced = LocalMotionTokens.current.reduced
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed) targetScale else 1f,
        animationSpec = if (reduced) snap() else GelMotion.snappy(),
        label = "press_bounce_scale"
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
internal fun Modifier.pressBounceClickable(
    enabled: Boolean = true,
    targetScale: Float = 0.965f,
    hapticOnTap: Boolean = true,
    role: Role? = null,
    onClick: () -> Unit
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val glass = LocalGlassSettings.current
    return this
        .pressBounce(interactionSource, enabled = enabled, targetScale = targetScale)
        .clickable(
            interactionSource = interactionSource,
            indication = androidx.compose.material3.ripple(),
            enabled = enabled,
            role = role,
            onClick = {
                if (hapticOnTap && glass.hapticsEnabled) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onClick()
            }
        )
}

@Composable
internal fun responsiveTitle(state: LazyListState): androidx.compose.ui.text.TextStyle {
    val threshold = with(LocalDensity.current) { 28.dp.roundToPx() }
    val small by remember(state, threshold) {
        derivedStateOf {
            state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > threshold
        }
    }
    val value by animateFloatAsState(
        targetValue = if (small) 22f else 28f,
        animationSpec = if (LocalGlassSettings.current.reduceMotion) snap() else GelMotion.smooth(),
        label = "header_title_size"
    )
    return MaterialTheme.typography.headlineMedium.copy(fontSize = value.sp)
}

@Composable
internal fun choiceWeight(selected: Boolean): Float = animateFloatAsState(
    targetValue = if (selected) 1.18f else 1f,
    animationSpec = if (LocalGlassSettings.current.reduceMotion) snap() else GelMotion.snappy(),
    label = "choice_weight"
).value

@Composable
internal fun selectionPulse(selected: Boolean): Modifier {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.12f else 1f,
        animationSpec = if (LocalGlassSettings.current.reduceMotion) snap() else GelMotion.bouncy(),
        label = "selection_pulse"
    )
    return Modifier.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Tactile expressive switch with animated vector icon inside the thumb (replaces plain text glyphs).
 */
@Composable
internal fun effectSwitch(
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentDescriptionText: String? = null
) {
    val haptic = LocalHapticFeedback.current
    val glass = LocalGlassSettings.current
    val iconRotation by animateFloatAsState(
        targetValue = if (checked) 0f else -45f,
        animationSpec = if (glass.reduceMotion) snap() else GelMotion.bouncy(),
        label = "switch_icon_rot"
    )

    Switch(
        checked = checked,
        enabled = enabled,
        onCheckedChange = { next ->
            if (glass.hapticsEnabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            onChange(next)
        },
        modifier = modifier
            .heightIn(min = 48.dp)
            .then(
                if (contentDescriptionText != null) {
                    Modifier.semantics { contentDescription = contentDescriptionText }
                } else {
                    Modifier
                }
            ),
        colors = SwitchDefaults.colors(
            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
            checkedTrackColor = MaterialTheme.colorScheme.primary,
            checkedIconColor = MaterialTheme.colorScheme.primary,
            uncheckedIconColor = MaterialTheme.colorScheme.surfaceContainerHighest
        ),
        thumbContent = {
            AnimatedContent(
                targetState = checked,
                transitionSpec = {
                    if (glass.reduceMotion) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        (scaleIn(GelMotion.bouncy(), initialScale = 0.6f) + fadeIn(tween(120))) togetherWith
                            (scaleOut(tween(90), targetScale = 0.6f) + fadeOut(tween(90)))
                    }
                },
                label = "switch_thumb_icon"
            ) { isChecked ->
                Icon(
                    imageVector = if (isChecked) Icons.Rounded.Check else Icons.Rounded.Close,
                    contentDescription = null,
                    modifier = Modifier
                        .size(SwitchDefaults.IconSize)
                        .rotate(iconRotation)
                        .then(selectionPulse(isChecked))
                )
            }
        }
    )
}

/**
 * Interactive Mornye-style Settings block backed directly by DataStore via callbacks.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun VisualOptions(
    glassProfile: GlassProfile,
    animationSpeed: Float,
    reduceMotion: Boolean,
    hapticsEnabled: Boolean,
    hiddenSections: Set<String>,
    onGlassProfile: (GlassProfile) -> Unit,
    onAnimationSpeed: (Float) -> Unit,
    onReduceMotion: (Boolean) -> Unit,
    onHapticsEnabled: (Boolean) -> Unit,
    onToggleSection: (String, Boolean) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val glass = LocalGlassSettings.current
    val speedOptions = remember { listOf(0.75f, 1.0f, 1.25f, 1.5f) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Glass & Performance Profile (Flat / Frosted / Liquid)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Layers,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Estilo de cristal y rendimiento",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                )
            }

            SegmentedSlider(
                options = GlassProfile.entries,
                selected = glassProfile,
                labelProvider = { it.shortLabel },
                onSelect = onGlassProfile,
                testTagPrefix = "settings_glass_profile"
            )

            GlassProfilePreviewCard(
                selectedProfile = glassProfile,
                effectiveProfile = glass.effectiveProfile
            )
        }

        // 2. Motion & Tactile Feedback
        InsetGroupColumn {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(insetItemShape(0, 3))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Speed,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Velocidad de animación",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = if (reduceMotion) "Desactivada por reducción de movimiento"
                        else "Ritmo actual: ${formatRate(animationSpeed)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Connected speed buttons (Material 3 Expressive ButtonGroup)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(insetItemShape(1, 3))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                verticalAlignment = Alignment.CenterVertically
            ) {
                speedOptions.forEachIndexed { index, rate ->
                    val isSelected = kotlin.math.abs(animationSpeed - rate) < 0.01f
                    val shapes = when (index) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        speedOptions.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                    ToggleButton(
                        checked = isSelected,
                        enabled = !reduceMotion,
                        onCheckedChange = {
                            if (!isSelected) {
                                if (hapticsEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onAnimationSpeed(rate)
                            }
                        },
                        shapes = shapes,
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                        colors = ToggleButtonDefaults.colors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            checkedContainerColor = MaterialTheme.colorScheme.primary,
                            checkedContentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(choiceWeight(isSelected))
                            .heightIn(min = 48.dp)
                            .semantics { role = Role.RadioButton }
                            .testTag("settings_speed_$index")
                    ) {
                        Text(
                            text = formatRate(rate),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }

            // Motion & haptics toggles grouped cleanly together
            InsetSwitchRow(
                title = "Reducir movimiento",
                detail = "Simplifica resortes y ondas para mayor calma",
                icon = Icons.Rounded.TouchApp,
                checked = reduceMotion,
                shape = insetItemShape(2, 3),
                testTag = "settings_reduce_motion_switch",
                onCheckedChange = onReduceMotion
            )
        }

        InsetGroupColumn {
            InsetSwitchRow(
                title = "Respuesta háptica",
                detail = "Vibración sutil al cambiar tabs, filtros y controles",
                icon = Icons.Rounded.Vibration,
                checked = hapticsEnabled,
                shape = insetItemShape(0, 1),
                testTag = "settings_haptics_switch",
                onCheckedChange = onHapticsEnabled
            )
        }

        // 3. Inicio visible sections with live miniature preview
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ViewQuilt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Secciones visibles en Inicio",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                )
            }

            HomeSectionsPreview(hiddenSections = hiddenSections)

            val entries = VisualPrefs.sections.entries.toList()
            InsetGroupColumn {
                entries.forEachIndexed { index, (key, name) ->
                    val isVisible = key !in hiddenSections
                    InsetSwitchRow(
                        title = name,
                        detail = if (isVisible) "Visible en la portada" else "Oculta en la portada",
                        icon = null,
                        checked = isVisible,
                        shape = insetItemShape(index, entries.size),
                        testTag = "settings_section_$key",
                        onCheckedChange = { visible -> onToggleSection(key, visible) }
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassProfilePreviewCard(
    selectedProfile: GlassProfile,
    effectiveProfile: GlassProfile
) {
    val reduced = LocalGlassSettings.current.reduceMotion
    val rimAlpha by animateFloatAsState(
        targetValue = selectedProfile.rimIntensity,
        animationSpec = if (reduced) snap() else GelMotion.smooth(),
        label = "preview_rim"
    )
    val surfaceAlpha by animateFloatAsState(
        targetValue = when (selectedProfile) {
            GlassProfile.FLAT -> 1.0f
            GlassProfile.FROSTED -> 0.86f
            GlassProfile.LIQUID -> 0.72f
        },
        animationSpec = if (reduced) snap() else GelMotion.smooth(),
        label = "preview_alpha"
    )
    val cornerRadius by animateDpAsState(
        targetValue = when (selectedProfile) {
            GlassProfile.FLAT -> 20.dp
            GlassProfile.FROSTED -> 24.dp
            GlassProfile.LIQUID -> 28.dp
        },
        animationSpec = if (reduced) snap() else GelMotion.snappy(),
        label = "preview_corner"
    )
    val shape = RoundedCornerShape(cornerRadius)
    val bgBrush = when (selectedProfile) {
        GlassProfile.FLAT -> Brush.linearGradient(
            listOf(
                MaterialTheme.colorScheme.surfaceContainerHigh,
                MaterialTheme.colorScheme.surfaceContainerHigh
            )
        )
        GlassProfile.FROSTED -> Brush.linearGradient(
            listOf(
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                MaterialTheme.colorScheme.surfaceContainerHigh,
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.20f)
            )
        )
        GlassProfile.LIQUID -> Brush.linearGradient(
            listOf(
                MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f),
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.30f)
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgBrush)
            .padding(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape((cornerRadius - 6.dp).coerceAtLeast(12.dp)),
            color = MaterialTheme.colorScheme.surface.copy(alpha = surfaceAlpha),
            border = BorderStroke(
                width = if (selectedProfile == GlassProfile.FLAT) 1.dp else 1.1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(
                    alpha = if (selectedProfile == GlassProfile.FLAT) 0.9f else 0.55f
                )
            ),
            modifier = Modifier
                .fillMaxWidth()
                .glassTopHighlight(
                    shape = RoundedCornerShape((cornerRadius - 6.dp).coerceAtLeast(12.dp)),
                    intensity = rimAlpha,
                    drawInnerSheen = selectedProfile != GlassProfile.FLAT
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(if (selectedProfile == GlassProfile.LIQUID) bloomShape() else CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = selectedProfile.label,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                        if (selectedProfile != effectiveProfile) {
                            Text(
                                text = "· Reducido",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                    Text(
                        text = selectedProfile.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeSectionsPreview(hiddenSections: Set<String>) {
    val visible = remember(hiddenSections) {
        VisualPrefs.sections.filterKeys { it !in hiddenSections }.values.toList()
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
            .padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (visible.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(13.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Solo catálogo",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            visible.forEach { label ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(13.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun InsetSwitchRow(
    title: String,
    detail: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    checked: Boolean,
    shape: RoundedCornerShape,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val rowBg by animateColorAsState(
        targetValue = if (checked) MaterialTheme.colorScheme.surfaceContainerHigh
        else MaterialTheme.colorScheme.surfaceContainer,
        animationSpec = if (LocalGlassSettings.current.reduceMotion) snap() else tween(160),
        label = "switch_row_bg"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(rowBg)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        effectSwitch(
            checked = checked,
            onChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            contentDescriptionText = title
        )
    }
}

private fun formatRate(rate: Float): String {
    val label = if (rate % 1f == 0f) rate.toInt().toString() else rate.toString()
    return "${label.replace('.', ',')}×"
}
