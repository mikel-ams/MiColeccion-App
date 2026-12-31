package com.example

import com.example.ui.theme.GlassProfile
import com.example.ui.theme.GlassSettings
import com.example.ui.theme.MotionTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassProfileAndMotionTest {

    @Test
    fun glassProfile_fromStoredName_parsesCaseInsensitivelyAndDefaultsToFrosted() {
        assertEquals(GlassProfile.FLAT, GlassProfile.fromStoredName("FLAT"))
        assertEquals(GlassProfile.FLAT, GlassProfile.fromStoredName("  flat "))
        assertEquals(GlassProfile.LIQUID, GlassProfile.fromStoredName("liquid"))
        assertEquals(GlassProfile.LIQUID, GlassProfile.fromStoredName("LIQUID"))
        assertEquals(GlassProfile.FROSTED, GlassProfile.fromStoredName("FROSTED"))
        assertEquals(GlassProfile.FROSTED, GlassProfile.fromStoredName(null))
        assertEquals(GlassProfile.FROSTED, GlassProfile.fromStoredName("unknown_value"))
    }

    @Test
    fun glassProfile_fromLegacyFlags_mapsCorrectly() {
        assertEquals(GlassProfile.FLAT, GlassProfile.fromLegacyFlags(blur = false, lighting = true))
        assertEquals(GlassProfile.FLAT, GlassProfile.fromLegacyFlags(blur = false, lighting = false))
        assertEquals(GlassProfile.LIQUID, GlassProfile.fromLegacyFlags(blur = true, lighting = true))
        assertEquals(GlassProfile.FROSTED, GlassProfile.fromLegacyFlags(blur = true, lighting = false))
    }

    @Test
    fun glassSettings_effectiveProfile_honorsReduceTransparencyAndBlurOff() {
        val liquidNormal = GlassSettings(
            isDark = true,
            reduceTransparency = false,
            reduceMotion = false,
            supportsHardwareBlur = true,
            lighting = true,
            blur = true,
            profile = GlassProfile.LIQUID
        )
        assertEquals(GlassProfile.LIQUID, liquidNormal.effectiveProfile)
        assertTrue(liquidNormal.useGlassEffect)
        assertTrue(liquidNormal.useRimHighlight)
        assertEquals(1.0f, liquidNormal.effectiveRimIntensity, 0.001f)

        val reducedTransparency = liquidNormal.copy(reduceTransparency = true)
        assertEquals(GlassProfile.FLAT, reducedTransparency.effectiveProfile)
        assertFalse(reducedTransparency.useGlassEffect)
        assertFalse(reducedTransparency.useRimHighlight)
        assertEquals(0f, reducedTransparency.effectiveRimIntensity, 0.001f)

        val blurDisabled = liquidNormal.copy(blur = false)
        assertEquals(GlassProfile.FLAT, blurDisabled.effectiveProfile)
        assertFalse(blurDisabled.useGlassEffect)
        assertFalse(blurDisabled.useRimHighlight)
    }

    @Test
    fun glassSettings_frostedProfile_usesBalancedBlurAndRimIntensity() {
        val frosted = GlassSettings(
            isDark = false,
            reduceTransparency = false,
            reduceMotion = false,
            supportsHardwareBlur = true,
            lighting = true,
            blur = true,
            profile = GlassProfile.FROSTED
        )
        assertEquals(GlassProfile.FROSTED, frosted.effectiveProfile)
        assertTrue(frosted.useGlassEffect)
        assertTrue(frosted.useRimHighlight)
        assertEquals(0.65f, frosted.effectiveRimIntensity, 0.001f)
        assertTrue(frosted.effectiveProfile.navBlurDp > 0f)
        assertTrue(frosted.effectiveProfile.navBlurDp < GlassProfile.LIQUID.navBlurDp)
        assertFalse(frosted.effectiveProfile.fullAura)
        assertTrue(GlassProfile.LIQUID.fullAura)
    }

    @Test
    fun motionTokens_scalesAndClampsSpeedAndZeroesDurationWhenReduced() {
        val normal = MotionTokens(speed = 1.0f, reduced = false)
        assertEquals(200, normal.ms(200))
        assertEquals(400f, normal.stiffness(400f), 0.001f)

        val fast = MotionTokens(speed = 1.5f, reduced = false)
        assertEquals(133, fast.ms(200))
        assertEquals(900f, fast.stiffness(400f), 0.001f)

        val tooFast = MotionTokens(speed = 5.0f, reduced = false)
        assertEquals(fast.ms(200), tooFast.ms(200))
        assertEquals(fast.stiffness(400f), tooFast.stiffness(400f), 0.001f)

        val tooSlow = MotionTokens(speed = 0.1f, reduced = false)
        val slow = MotionTokens(speed = 0.75f, reduced = false)
        assertEquals(slow.ms(200), tooSlow.ms(200))
        assertEquals(slow.stiffness(400f), tooSlow.stiffness(400f), 0.001f)

        val reduced = MotionTokens(speed = 1.25f, reduced = true)
        assertEquals(0, reduced.ms(200))
    }

    @Test
    fun scrollMorphMath_computesBalancedScaleCornersAndTilt() {
        val centerEdge = com.example.ui.components.ScrollMorphMath.edgeFactor(500f, 1000f)
        assertEquals(0f, centerEdge, 0.001f)
        assertEquals(1f, com.example.ui.components.ScrollMorphMath.scaleForEdge(centerEdge), 0.001f)
        assertEquals(28f, com.example.ui.components.ScrollMorphMath.cornerDpForEdge(centerEdge, 28f, 16f), 0.001f)

        val topEdge = com.example.ui.components.ScrollMorphMath.signedEdgeFactor(0f, 1000f)
        val bottomEdge = com.example.ui.components.ScrollMorphMath.signedEdgeFactor(1000f, 1000f)
        assertEquals(-1f, topEdge, 0.001f)
        assertEquals(1f, bottomEdge, 0.001f)
        assertEquals(16f, com.example.ui.components.ScrollMorphMath.cornerDpForEdge(1f, 28f, 16f), 0.001f)
        assertTrue(com.example.ui.components.ScrollMorphMath.scaleForEdge(1f) < 1f)
        assertTrue(com.example.ui.components.ScrollMorphMath.rotationXForSignedEdge(topEdge) > 0f)
        assertTrue(com.example.ui.components.ScrollMorphMath.rotationXForSignedEdge(bottomEdge) < 0f)
    }
}
