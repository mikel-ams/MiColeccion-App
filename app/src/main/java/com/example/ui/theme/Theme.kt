package com.example.ui.theme

import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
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

enum class AccentColorVariant(
    val label: String,
    val shortLabel: String,
    val swatch: Color,
    val onSwatch: Color,
    val secondarySwatch: Color,
    val tertiarySwatch: Color,
    val dailyGlowBorder: Color
) {
    OBSIDIANA_AMBAR(
        label = "Obsidiana & Ámbar",
        shortLabel = "Obsidiana",
        swatch = ObsidianaPrimary,
        onSwatch = ObsidianaOnPrimary,
        secondarySwatch = ObsidianaSecondary,
        tertiarySwatch = ObsidianaTertiary,
        dailyGlowBorder = ObsidianaGlowBorder
    ),
    TERRACOTA_REFINADA(
        label = "Terracota Refinada",
        shortLabel = "Terracota",
        swatch = TerracotaPrimary,
        onSwatch = TerracotaOnPrimary,
        secondarySwatch = TerracotaSecondary,
        tertiarySwatch = TerracotaTertiary,
        dailyGlowBorder = TerracotaGlowBorder
    ),
    PLATINO_COBALTO(
        label = "Platino & Cobalto Sereno",
        shortLabel = "Cobalto",
        swatch = PlatinoPrimary,
        onSwatch = PlatinoOnPrimary,
        secondarySwatch = PlatinoSecondary,
        tertiarySwatch = PlatinoTertiary,
        dailyGlowBorder = PlatinoGlowBorder
    );

    companion object {
        fun fromStoredName(raw: String?): AccentColorVariant = when (raw?.trim()) {
            OBSIDIANA_AMBAR.name, "MUSTARD", "SAGE" -> OBSIDIANA_AMBAR
            TERRACOTA_REFINADA.name, "ORANGE" -> TERRACOTA_REFINADA
            PLATINO_COBALTO.name, "COBALT" -> PLATINO_COBALTO
            else -> OBSIDIANA_AMBAR
        }
    }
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

enum class GlassProfile(
    val label: String,
    val shortLabel: String,
    val description: String,
    val navBlurDp: Float,
    val headerBlurDp: Float,
    val drawerBlurDp: Float,
    val rimIntensity: Float,
    val auraEnabled: Boolean,
    val fullAura: Boolean
) {
    FLAT(
        label = "Plano",
        shortLabel = "Plano",
        description = "Opaco y veloz, sin desenfoque GPU.",
        navBlurDp = 0f,
        headerBlurDp = 0f,
        drawerBlurDp = 0f,
        rimIntensity = 0f,
        auraEnabled = false,
        fullAura = false
    ),
    FROSTED(
        label = "Esmerilado",
        shortLabel = "Esmerilado",
        description = "Equilibrio nítido con blur suave y buena lectura.",
        navBlurDp = 24f,
        headerBlurDp = 12f,
        drawerBlurDp = 26f,
        rimIntensity = 0.65f,
        auraEnabled = true,
        fullAura = false
    ),
    LIQUID(
        label = "Líquido",
        shortLabel = "Líquido",
        description = "Mayor desenfoque, reflejo especular y aura viva.",
        navBlurDp = 34f,
        headerBlurDp = 18f,
        drawerBlurDp = 36f,
        rimIntensity = 1.0f,
        auraEnabled = true,
        fullAura = true
    );

    companion object {
        fun fromStoredName(raw: String?): GlassProfile = when (raw?.trim()?.uppercase()) {
            FLAT.name -> FLAT
            LIQUID.name -> LIQUID
            else -> FROSTED
        }

        fun fromLegacyFlags(blur: Boolean, lighting: Boolean): GlassProfile = when {
            !blur -> FLAT
            blur && lighting -> LIQUID
            else -> FROSTED
        }
    }
}

@Immutable
data class GlassSettings(
    val isDark: Boolean,
    val reduceTransparency: Boolean,
    val reduceMotion: Boolean,
    val supportsHardwareBlur: Boolean,
    val lighting: Boolean = true,
    val blur: Boolean = true,
    val profile: GlassProfile = GlassProfile.FROSTED,
    val animationSpeed: Float = 1.0f,
    val hapticsEnabled: Boolean = true
) {
    val effectiveProfile: GlassProfile
        get() = when {
            reduceTransparency || !blur -> GlassProfile.FLAT
            else -> profile
        }

    val useGlassEffect: Boolean
        get() = effectiveProfile != GlassProfile.FLAT && supportsHardwareBlur

    val useRimHighlight: Boolean
        get() = lighting && effectiveProfile != GlassProfile.FLAT

    val effectiveRimIntensity: Float
        get() = if (useRimHighlight) effectiveProfile.rimIntensity else 0f
}

@Immutable
data class MotionTokens(
    val speed: Float = 1.0f,
    val reduced: Boolean = false
) {
    private val safeSpeed: Float get() = speed.coerceIn(0.75f, 1.5f)
    fun ms(baseMillis: Int): Int = if (reduced) 0 else (baseMillis / safeSpeed).toInt().coerceAtLeast(16)
    fun stiffness(base: Float): Float = base * safeSpeed * safeSpeed
}

val LocalSemanticColors = staticCompositionLocalOf {
    SemanticColors(
        available = ObsidianaTertiary,
        availableContainer = ObsidianaTertiaryContainerDark,
        outOfStock = StatusOutOfStockDark,
        outOfStockContainer = StatusOutOfStockContainerDark,
        onOrder = StatusOnOrderDark,
        onOrderContainer = StatusOnOrderContainerDark
    )
}

val LocalDailyGlowColor = staticCompositionLocalOf {
    ObsidianaGlowBorder
}

val LocalGlassSettings = staticCompositionLocalOf {
    GlassSettings(
        isDark = true,
        reduceTransparency = false,
        reduceMotion = false,
        supportsHardwareBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    )
}

val LocalMotionTokens = staticCompositionLocalOf { MotionTokens() }

fun buildDarkColorScheme(variant: AccentColorVariant): ColorScheme = when (variant) {
    AccentColorVariant.OBSIDIANA_AMBAR -> darkColorScheme(
        primary = ObsidianaPrimary,
        onPrimary = Color(0xFF141210),
        primaryContainer = ObsidianaPrimaryContainerDark,
        onPrimaryContainer = ObsidianaOnPrimaryContainerDark,
        secondary = ObsidianaSecondary,
        onSecondary = ObsidianaOnPrimary,
        secondaryContainer = ObsidianaSecondaryContainerDark,
        onSecondaryContainer = ObsidianaOnSecondaryContainerDark,
        tertiary = Color(0xFF8ED5B4),
        onTertiary = Color(0xFF06261B),
        tertiaryContainer = ObsidianaTertiaryContainerDark,
        onTertiaryContainer = Color(0xFF8ED5B4),
        background = EditorialDarkBackgroundWarm,
        onBackground = EditorialDarkText,
        surface = EditorialDarkSurface,
        onSurface = EditorialDarkText,
        surfaceVariant = EditorialDarkSurfaceHighest,
        onSurfaceVariant = EditorialDarkMutedText,
        surfaceContainerLowest = EditorialDarkSurfaceLowest,
        surfaceContainerLow = EditorialDarkSurface,
        surfaceContainer = EditorialDarkSurface,
        surfaceContainerHigh = EditorialDarkSurfaceHigh,
        surfaceContainerHighest = EditorialDarkSurfaceHighest,
        outline = EditorialDarkOutline,
        outlineVariant = EditorialDarkOutlineVariant,
        error = ErrorDark,
        onError = OnErrorDark,
        errorContainer = ErrorContainerDark,
        onErrorContainer = OnErrorContainerDark
    )
    AccentColorVariant.TERRACOTA_REFINADA -> darkColorScheme(
        primary = Color(0xFFF2A18A),
        onPrimary = Color(0xFF141210),
        primaryContainer = TerracotaPrimaryContainerDark,
        onPrimaryContainer = TerracotaOnPrimaryContainerDark,
        secondary = TerracotaSecondary,
        onSecondary = Color(0xFF281B0E),
        secondaryContainer = TerracotaSecondaryContainerDark,
        onSecondaryContainer = TerracotaOnSecondaryContainerDark,
        tertiary = Color(0xFF8ED5B4),
        onTertiary = Color(0xFF06261B),
        tertiaryContainer = TerracotaTertiaryContainerDark,
        onTertiaryContainer = Color(0xFF8ED5B4),
        background = EditorialDarkBackgroundWarm,
        onBackground = EditorialDarkText,
        surface = EditorialDarkSurface,
        onSurface = EditorialDarkText,
        surfaceVariant = EditorialDarkSurfaceHighest,
        onSurfaceVariant = EditorialDarkMutedText,
        surfaceContainerLowest = EditorialDarkSurfaceLowest,
        surfaceContainerLow = EditorialDarkSurface,
        surfaceContainer = EditorialDarkSurface,
        surfaceContainerHigh = EditorialDarkSurfaceHigh,
        surfaceContainerHighest = EditorialDarkSurfaceHighest,
        outline = EditorialDarkOutline,
        outlineVariant = EditorialDarkOutlineVariant,
        error = ErrorDark,
        onError = OnErrorDark,
        errorContainer = ErrorContainerDark,
        onErrorContainer = OnErrorContainerDark
    )
    AccentColorVariant.PLATINO_COBALTO -> darkColorScheme(
        primary = Color(0xFF9DBBFF),
        onPrimary = Color(0xFF141210),
        primaryContainer = PlatinoPrimaryContainerDark,
        onPrimaryContainer = PlatinoOnPrimaryContainerDark,
        secondary = PlatinoSecondary,
        onSecondary = Color(0xFF141821),
        secondaryContainer = PlatinoSecondaryContainerDark,
        onSecondaryContainer = PlatinoOnSecondaryContainerDark,
        tertiary = Color(0xFF8ED5B4),
        onTertiary = Color(0xFF06261B),
        tertiaryContainer = PlatinoTertiaryContainerDark,
        onTertiaryContainer = Color(0xFF8ED5B4),
        background = EditorialDarkBackgroundCool,
        onBackground = EditorialDarkText,
        surface = EditorialDarkSurface,
        onSurface = EditorialDarkText,
        surfaceVariant = EditorialDarkSurfaceHighest,
        onSurfaceVariant = EditorialDarkMutedText,
        surfaceContainerLowest = EditorialDarkSurfaceLowest,
        surfaceContainerLow = EditorialDarkSurface,
        surfaceContainer = EditorialDarkSurface,
        surfaceContainerHigh = EditorialDarkSurfaceHigh,
        surfaceContainerHighest = EditorialDarkSurfaceHighest,
        outline = EditorialDarkOutline,
        outlineVariant = EditorialDarkOutlineVariant,
        error = ErrorDark,
        onError = OnErrorDark,
        errorContainer = ErrorContainerDark,
        onErrorContainer = OnErrorContainerDark
    )
}

fun buildLightColorScheme(variant: AccentColorVariant): ColorScheme = when (variant) {
    AccentColorVariant.OBSIDIANA_AMBAR -> lightColorScheme(
        primary = ObsidianaPrimaryLight,
        onPrimary = ObsidianaOnPrimaryLight,
        primaryContainer = ObsidianaPrimaryContainerLight,
        onPrimaryContainer = ObsidianaOnPrimaryContainerLight,
        secondary = ObsidianaSecondaryLight,
        onSecondary = ObsidianaOnSecondaryLight,
        secondaryContainer = ObsidianaSecondaryContainerLight,
        onSecondaryContainer = ObsidianaOnSecondaryContainerLight,
        tertiary = Color(0xFF145D46),
        onTertiary = Color.White,
        tertiaryContainer = ObsidianaTertiaryContainerLight,
        onTertiaryContainer = Color(0xFF124533),
        background = EditorialLightBackground,
        onBackground = EditorialLightText,
        surface = EditorialLightSurface,
        onSurface = EditorialLightText,
        surfaceVariant = EditorialLightSurfaceHigh,
        onSurfaceVariant = EditorialLightMutedText,
        surfaceContainerLowest = EditorialLightSurface,
        surfaceContainerLow = EditorialLightSurface,
        surfaceContainer = EditorialLightSurface,
        surfaceContainerHigh = EditorialLightSurfaceHigh,
        surfaceContainerHighest = EditorialLightSurfaceHighest,
        outline = EditorialLightOutline,
        outlineVariant = EditorialLightOutlineVariant,
        error = ErrorLight,
        onError = OnErrorLight,
        errorContainer = ErrorContainerLight,
        onErrorContainer = OnErrorContainerLight
    )
    AccentColorVariant.TERRACOTA_REFINADA -> lightColorScheme(
        primary = Color(0xFFA73D21),
        onPrimary = Color.White,
        primaryContainer = TerracotaPrimaryContainerLight,
        onPrimaryContainer = TerracotaOnPrimaryContainerLight,
        secondary = Color(0xFF795538),
        onSecondary = Color.White,
        secondaryContainer = TerracotaSecondaryContainerLight,
        onSecondaryContainer = TerracotaOnSecondaryContainerLight,
        tertiary = Color(0xFF145D46),
        onTertiary = Color.White,
        tertiaryContainer = TerracotaTertiaryContainerLight,
        onTertiaryContainer = Color(0xFF0E3D2C),
        background = EditorialLightBackground,
        onBackground = EditorialLightText,
        surface = EditorialLightSurface,
        onSurface = EditorialLightText,
        surfaceVariant = EditorialLightSurfaceHigh,
        onSurfaceVariant = EditorialLightMutedText,
        surfaceContainerLowest = EditorialLightSurface,
        surfaceContainerLow = EditorialLightSurface,
        surfaceContainer = EditorialLightSurface,
        surfaceContainerHigh = EditorialLightSurfaceHigh,
        surfaceContainerHighest = EditorialLightSurfaceHighest,
        outline = EditorialLightOutline,
        outlineVariant = EditorialLightOutlineVariant,
        error = ErrorLight,
        onError = OnErrorLight,
        errorContainer = ErrorContainerLight,
        onErrorContainer = OnErrorContainerLight
    )
    AccentColorVariant.PLATINO_COBALTO -> lightColorScheme(
        primary = Color(0xFF355CA6),
        onPrimary = Color.White,
        primaryContainer = PlatinoPrimaryContainerLight,
        onPrimaryContainer = PlatinoOnPrimaryContainerLight,
        secondary = Color(0xFF52637F),
        onSecondary = Color.White,
        secondaryContainer = PlatinoSecondaryContainerLight,
        onSecondaryContainer = PlatinoOnSecondaryContainerLight,
        tertiary = Color(0xFF145D46),
        onTertiary = Color.White,
        tertiaryContainer = PlatinoTertiaryContainerLight,
        onTertiaryContainer = Color(0xFF0B4932),
        background = EditorialLightBackground,
        onBackground = EditorialLightText,
        surface = EditorialLightSurface,
        onSurface = EditorialLightText,
        surfaceVariant = EditorialLightSurfaceHigh,
        onSurfaceVariant = EditorialLightMutedText,
        surfaceContainerLowest = EditorialLightSurface,
        surfaceContainerLow = EditorialLightSurface,
        surfaceContainer = EditorialLightSurface,
        surfaceContainerHigh = EditorialLightSurfaceHigh,
        surfaceContainerHighest = EditorialLightSurfaceHighest,
        outline = EditorialLightOutline,
        outlineVariant = EditorialLightOutlineVariant,
        error = ErrorLight,
        onError = OnErrorLight,
        errorContainer = ErrorContainerLight,
        onErrorContainer = OnErrorContainerLight
    )
}

fun buildSemanticColors(variant: AccentColorVariant, darkTheme: Boolean): SemanticColors {
    val availableColor = if (darkTheme) Color(0xFF8ED5B4) else Color(0xFF145D46)
    val availableContainer = when (variant) {
        AccentColorVariant.OBSIDIANA_AMBAR ->
            if (darkTheme) ObsidianaTertiaryContainerDark else ObsidianaTertiaryContainerLight
        AccentColorVariant.TERRACOTA_REFINADA ->
            if (darkTheme) TerracotaTertiaryContainerDark else TerracotaTertiaryContainerLight
        AccentColorVariant.PLATINO_COBALTO ->
            if (darkTheme) PlatinoTertiaryContainerDark else PlatinoTertiaryContainerLight
    }
    return if (darkTheme) {
        SemanticColors(
            available = availableColor,
            availableContainer = availableContainer,
            outOfStock = StatusOutOfStockDark,
            outOfStockContainer = StatusOutOfStockContainerDark,
            onOrder = StatusOnOrderDark,
            onOrderContainer = StatusOnOrderContainerDark
        )
    } else {
        SemanticColors(
            available = availableColor,
            availableContainer = availableContainer,
            outOfStock = StatusOutOfStockLight,
            outOfStockContainer = StatusOutOfStockContainerLight,
            onOrder = StatusOnOrderLight,
            onOrderContainer = StatusOnOrderContainerLight
        )
    }
}

val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun MiColeccionTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentVariant: AccentColorVariant = AccentColorVariant.OBSIDIANA_AMBAR,
    dynamicColor: Boolean = false,
    reduceTransparency: Boolean = false,
    glassProfile: GlassProfile = GlassProfile.FROSTED,
    animationSpeed: Float = 1.0f,
    reduceMotionPreference: Boolean = false,
    hapticsEnabled: Boolean = true,
    hiddenHomeSections: Set<String> = emptySet(),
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
        darkTheme -> remember(accentVariant) { buildDarkColorScheme(accentVariant) }
        else -> remember(accentVariant) { buildLightColorScheme(accentVariant) }
    }

    val semanticColors = remember(accentVariant, darkTheme) {
        buildSemanticColors(accentVariant, darkTheme)
    }

    val dailyGlowColor = remember(accentVariant, dynamicColor, colorScheme.primary) {
        if (dynamicColor) colorScheme.primary.copy(alpha = 0.35f) else accentVariant.dailyGlowBorder
    }

    val systemReduceMotion = remember(context) {
        runCatching {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale == 0f
        }.getOrDefault(false)
    }
    val reduceMotion = systemReduceMotion || reduceMotionPreference
    val safeSpeed = animationSpeed.coerceIn(0.75f, 1.5f)
    val effectiveBlur = !reduceTransparency && glassProfile != GlassProfile.FLAT
    val effectiveLighting = !reduceTransparency && glassProfile != GlassProfile.FLAT

    // Keep VisualPrefs synchronized as a lightweight mirror of DataStore (single source of truth).
    val visual = com.example.ui.components.VisualPrefs
    visual.lighting = effectiveLighting
    visual.blur = effectiveBlur
    visual.reduced = reduceMotion
    visual.speed = safeSpeed
    visual.tactile = hapticsEnabled
    visual.hidden = hiddenHomeSections
    visual.profile = if (reduceTransparency) GlassProfile.FLAT else glassProfile

    val glassSettings = remember(darkTheme, reduceTransparency, reduceMotion, glassProfile, safeSpeed, hapticsEnabled) {
        GlassSettings(
            isDark = darkTheme,
            reduceTransparency = reduceTransparency,
            reduceMotion = reduceMotion,
            lighting = effectiveLighting,
            blur = effectiveBlur,
            profile = glassProfile,
            animationSpeed = safeSpeed,
            hapticsEnabled = hapticsEnabled,
            supportsHardwareBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        )
    }

    val motionTokens = remember(safeSpeed, reduceMotion) {
        MotionTokens(speed = safeSpeed, reduced = reduceMotion)
    }

    CompositionLocalProvider(
        LocalSemanticColors provides semanticColors,
        LocalDailyGlowColor provides dailyGlowColor,
        LocalGlassSettings provides glassSettings,
        LocalMotionTokens provides motionTokens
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
