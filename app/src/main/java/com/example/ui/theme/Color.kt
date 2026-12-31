package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Shared Editorial Dark Surfaces
val EditorialDarkBackgroundWarm = Color(0xFF121110)
val EditorialDarkBackgroundCool = Color(0xFF141416)
val EditorialDarkSurface = Color(0xFF1E1D1B)
val EditorialDarkSurfaceLowest = Color(0xFF161513)
val EditorialDarkSurfaceHigh = Color(0xFF282623)
val EditorialDarkSurfaceHighest = Color(0xFF33302C)

val EditorialDarkText = Color(0xFFFFF8F0)
val EditorialDarkMutedText = Color(0xFFC8BFB5)
val EditorialDarkOutline = Color(0xFF8A8179)
val EditorialDarkOutlineVariant = Color(0xFF34312C)

// Shared Light Mode Surfaces
val EditorialLightBackground = Color(0xFFFFF8F0)
val EditorialLightSurface = Color(0xFFFFFFFF)
val EditorialLightSurfaceHigh = Color(0xFFF5ECE2)
val EditorialLightSurfaceHighest = Color(0xFFEDE2D6)
val EditorialLightText = Color(0xFF2B2B2B)
val EditorialLightMutedText = Color(0xFF5E5650)
val EditorialLightOutline = Color(0xFF91857A)
val EditorialLightOutlineVariant = Color(0xFFE6DDD3)

// 1. Variante "Obsidiana & Ámbar" (por defecto)
val ObsidianaPrimary = Color(0xFFE5B567)
val ObsidianaOnPrimary = Color(0xFF141210)
val ObsidianaSecondary = Color(0xFFA68A56)
val ObsidianaTertiary = Color(0xFF3A9B7A)
val ObsidianaGlowBorder = ObsidianaPrimary.copy(alpha = 0.35f)

val ObsidianaPrimaryContainerDark = Color(0xFF473619)
val ObsidianaOnPrimaryContainerDark = Color(0xFFFCE6BE)
val ObsidianaSecondaryContainerDark = Color(0xFF3B301D)
val ObsidianaOnSecondaryContainerDark = Color(0xFFEAD9BA)
val ObsidianaTertiaryContainerDark = Color(0xFF16382C)
val ObsidianaPrimaryLight = Color(0xFFD89B2B)
val ObsidianaOnPrimaryLight = Color(0xFF1B1408)
val ObsidianaSecondaryLight = Color(0xFFB88B3A)
val ObsidianaOnSecondaryLight = Color(0xFF1B1408)
val ObsidianaPrimaryContainerLight = Color(0xFFFCECC9)
val ObsidianaOnPrimaryContainerLight = Color(0xFF3A2807)
val ObsidianaSecondaryContainerLight = Color(0xFFF5E8CE)
val ObsidianaOnSecondaryContainerLight = Color(0xFF3A2A10)
val ObsidianaTertiaryContainerLight = Color(0xFFD7F2E8)

// 2. Variante "Terracota Refinada"
val TerracotaPrimary = Color(0xFFD96B43)
val TerracotaOnPrimary = Color(0xFFFFFFFF)
val TerracotaSecondary = Color(0xFFC49A6C)
val TerracotaTertiary = Color(0xFF2D8A68)
val TerracotaGlowBorder = TerracotaSecondary.copy(alpha = 0.35f)

val TerracotaPrimaryContainerDark = Color(0xFF4B2214)
val TerracotaOnPrimaryContainerDark = Color(0xFFFFDDD0)
val TerracotaSecondaryContainerDark = Color(0xFF3F3122)
val TerracotaOnSecondaryContainerDark = Color(0xFFF3DFC8)
val TerracotaTertiaryContainerDark = Color(0xFF133327)
val TerracotaPrimaryContainerLight = Color(0xFFFCE0D5)
val TerracotaOnPrimaryContainerLight = Color(0xFF45190A)
val TerracotaSecondaryContainerLight = Color(0xFFF4E6D6)
val TerracotaOnSecondaryContainerLight = Color(0xFF3D2A15)
val TerracotaTertiaryContainerLight = Color(0xFFD3EFE4)

// 3. Variante "Platino & Cobalto Sereno"
val PlatinoPrimary = Color(0xFF4C82F7)
val PlatinoOnPrimary = Color(0xFFFFFFFF)
val PlatinoSecondary = Color(0xFF7C8AA6)
val PlatinoTertiary = Color(0xFF2EB886)
val PlatinoGlowBorder = PlatinoPrimary.copy(alpha = 0.35f)

val PlatinoPrimaryContainerDark = Color(0xFF172D5C)
val PlatinoOnPrimaryContainerDark = Color(0xFFD9E6FF)
val PlatinoSecondaryContainerDark = Color(0xFF29303D)
val PlatinoOnSecondaryContainerDark = Color(0xFFD6DFEE)
val PlatinoTertiaryContainerDark = Color(0xFF11392B)
val PlatinoPrimaryContainerLight = Color(0xFFDDE7FF)
val PlatinoOnPrimaryContainerLight = Color(0xFF0A245B)
val PlatinoSecondaryContainerLight = Color(0xFFE4E9F2)
val PlatinoOnSecondaryContainerLight = Color(0xFF242D40)
val PlatinoTertiaryContainerLight = Color(0xFFD2F5E8)

// Error & non-positive semantic tokens
val ErrorDark = Color(0xFFFFB4AB)
val OnErrorDark = Color(0xFF690005)
val ErrorContainerDark = Color(0xFF93000A)
val OnErrorContainerDark = Color(0xFFFFDAD6)

val ErrorLight = Color(0xFFBA1A1A)
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFFFDAD6)
val OnErrorContainerLight = Color(0xFF410002)

// Semantic status tokens (out of stock / overdue & on order / due soon)
val StatusAvailableDark = ObsidianaTertiary
val StatusAvailableContainerDark = ObsidianaTertiaryContainerDark
val StatusAvailableLight = ObsidianaTertiary
val StatusAvailableContainerLight = ObsidianaTertiaryContainerLight

val StatusOutOfStockDark = Color(0xFFFF9B8D)
val StatusOutOfStockContainerDark = Color(0xFF4D1E19)
val StatusOutOfStockLight = Color(0xFFA6291F)
val StatusOutOfStockContainerLight = Color(0xFFFFDAD4)

val StatusOnOrderDark = Color(0xFFF2CA6B)
val StatusOnOrderContainerDark = Color(0xFF47360E)
val StatusOnOrderLight = Color(0xFF7D5800)
val StatusOnOrderContainerLight = Color(0xFFFFE5A6)

// Legacy compatibility aliases mapped to Obsidiana & Ámbar defaults
val GraphiteBackground = EditorialDarkBackgroundWarm
val GraphiteSurface = EditorialDarkSurface
val CreamBackgroundLight = EditorialLightBackground
val CreamSurfaceLight = EditorialLightSurface
val InkTextLight = EditorialLightText
val CreamTextDark = EditorialDarkText
val GlowAmber = ObsidianaPrimary
val GlowTerracotta = ObsidianaSecondary
val GlowCream = EditorialDarkText
