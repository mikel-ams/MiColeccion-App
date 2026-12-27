package com.example.ui.theme

import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

enum class ThemeMode {
    SYSTEM,
    DARK,
    LIGHT
}

@Immutable
data class SemanticColors(
    val available: Color,
    val availableContainer: Color,
    val outOfStock: Color,
    val outOfStockContainer: Color,
    val onOrder: Color,
    val onOrderContainer: Color
)

@Immutable
data class GlassSettings(
    val isDark: Boolean,
    val reduceTransparency: Boolean,
    val reduceMotion: Boolean,
    val supportsHardwareBlur: Boolean
) {
    val useGlassEffect: Boolean
        get() = !reduceTransparency
}

val LocalSemanticColors = staticCompositionLocalOf {
    SemanticColors(
        available = StatusAvailableDark,
        availableContainer = StatusAvailableContainerDark,
        outOfStock = StatusOutOfStockDark,
        outOfStockContainer = StatusOutOfStockContainerDark,
        onOrder = StatusOnOrderDark,
        onOrderContainer = StatusOnOrderContainerDark
    )
}

val LocalGlassSettings = staticCompositionLocalOf {
    GlassSettings(
        isDark = true,
        reduceTransparency = false,
        reduceMotion = false,
        supportsHardwareBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = AmberPrimaryDark,
    onPrimary = AmberOnPrimaryDark,
    primaryContainer = AmberPrimaryContainerDark,
    onPrimaryContainer = AmberOnPrimaryContainerDark,
    secondary = TerracottaSecondaryDark,
    onSecondary = TerracottaOnSecondaryDark,
    secondaryContainer = TerracottaSecondaryContainerDark,
    onSecondaryContainer = TerracottaOnSecondaryContainerDark,
    tertiary = WarmTertiaryDark,
    onTertiary = WarmOnTertiaryDark,
    tertiaryContainer = WarmTertiaryContainerDark,
    onTertiaryContainer = WarmOnTertiaryContainerDark,
    background = GraphiteBackground,
    onBackground = CreamTextDark,
    surface = GraphiteSurface,
    onSurface = CreamTextDark,
    surfaceVariant = GraphiteSurfaceContainerHigh,
    onSurfaceVariant = MutedTextDark,
    surfaceContainerLowest = GraphiteSurfaceContainerLowest,
    surfaceContainerLow = GraphiteSurfaceContainerLow,
    surfaceContainer = GraphiteSurfaceContainer,
    surfaceContainerHigh = GraphiteSurfaceContainerHigh,
    surfaceContainerHighest = GraphiteSurfaceContainerHighest,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark
)

private val LightColorScheme = lightColorScheme(
    primary = AmberPrimaryLight,
    onPrimary = AmberOnPrimaryLight,
    primaryContainer = AmberPrimaryContainerLight,
    onPrimaryContainer = AmberOnPrimaryContainerLight,
    secondary = TerracottaSecondaryLight,
    onSecondary = TerracottaOnSecondaryLight,
    secondaryContainer = TerracottaSecondaryContainerLight,
    onSecondaryContainer = TerracottaOnSecondaryContainerLight,
    tertiary = OliveTertiaryLight,
    onTertiary = OliveOnTertiaryLight,
    tertiaryContainer = OliveTertiaryContainerLight,
    onTertiaryContainer = OliveOnTertiaryContainerLight,
    background = CreamBackgroundLight,
    onBackground = InkTextLight,
    surface = CreamSurfaceLight,
    onSurface = InkTextLight,
    surfaceVariant = CreamSurfaceContainerHighLight,
    onSurfaceVariant = MutedTextLight,
    surfaceContainerLowest = CreamSurfaceContainerLowestLight,
    surfaceContainerLow = CreamSurfaceContainerLowLight,
    surfaceContainer = CreamSurfaceContainerLight,
    surfaceContainerHigh = CreamSurfaceContainerHighLight,
    surfaceContainerHighest = CreamSurfaceContainerHighestLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight
)

val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun MiColeccionTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    dynamicColor: Boolean = false,
    reduceTransparency: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val semanticColors = remember(darkTheme) {
        if (darkTheme) {
            SemanticColors(
                available = StatusAvailableDark,
                availableContainer = StatusAvailableContainerDark,
                outOfStock = StatusOutOfStockDark,
                outOfStockContainer = StatusOutOfStockContainerDark,
                onOrder = StatusOnOrderDark,
                onOrderContainer = StatusOnOrderContainerDark
            )
        } else {
            SemanticColors(
                available = StatusAvailableLight,
                availableContainer = StatusAvailableContainerLight,
                outOfStock = StatusOutOfStockLight,
                outOfStockContainer = StatusOutOfStockContainerLight,
                onOrder = StatusOnOrderLight,
                onOrderContainer = StatusOnOrderContainerLight
            )
        }
    }

    val reduceMotion = remember(context) {
        runCatching {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale == 0f
        }.getOrDefault(false)
    }

    val glassSettings = remember(darkTheme, reduceTransparency, reduceMotion) {
        GlassSettings(
            isDark = darkTheme,
            reduceTransparency = reduceTransparency,
            reduceMotion = reduceMotion,
            supportsHardwareBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        )
    }

    CompositionLocalProvider(
        LocalSemanticColors provides semanticColors,
        LocalGlassSettings provides glassSettings
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = if (reduceMotion) MotionScheme.standard() else MotionScheme.expressive(),
            shapes = ExpressiveShapes,
            typography = AppTypography,
            content = content
        )
    }
}
