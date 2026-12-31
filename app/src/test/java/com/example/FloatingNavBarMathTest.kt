package com.example

import com.example.ui.components.FloatingNavBarMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FloatingNavBarMathTest {

    @Test
    fun standardPhone_staysAtLeast88PercentWideAndBalancesInactiveSlots() {
        val screenWidth = 412f
        val zips = FloatingNavBarMath.compute(
            containerWidthDp = screenWidth,
            itemCount = 4,
            selectedIndex = 1,
            activeLabelWidthDp = 26f
        )
        val services = FloatingNavBarMath.compute(
            containerWidthDp = screenWidth,
            itemCount = 4,
            selectedIndex = 2,
            activeLabelWidthDp = 58f
        )

        // Bar stays wide (~88% of 412 dp = 362.56 dp) and stable across short/long labels.
        assertEquals(screenWidth * FloatingNavBarMath.MIN_BAR_WIDTH_FRACTION, zips.outerWidthDp, 0.01f)
        assertEquals(zips.outerWidthDp, services.outerWidthDp, 0.01f)

        // Short label keeps balanced minimum width; longer label expands smoothly.
        assertEquals(FloatingNavBarMath.ACTIVE_MIN_WIDTH_DP, zips.activeWidthDp, 0.01f)
        assertEquals(58f + FloatingNavBarMath.ACTIVE_CHROME_DP, services.activeWidthDp, 0.01f)

        // Inactive slots absorb remaining width evenly and stay well above 48 dp.
        assertTrue("Expected spacious inactive slots for Zips", zips.inactiveWidthDp > 80f)
        assertTrue("Expected spacious inactive slots for Servicios", services.inactiveWidthDp > 75f)
        assertEquals(
            zips.innerWidthDp,
            zips.activeWidthDp + zips.inactiveWidthDp * 3f,
            0.01f
        )
        assertEquals(
            services.innerWidthDp,
            services.activeWidthDp + services.inactiveWidthDp * 3f,
            0.01f
        )

        // Pill offset matches inactiveWidth * selectedIndex identically.
        assertEquals(zips.inactiveWidthDp * 1f, zips.pillOffsetDp, 0.01f)
        assertEquals(services.inactiveWidthDp * 2f, services.pillOffsetDp, 0.01f)
    }

    @Test
    fun compactPhoneAndWideTablet_respectBoundsAndMinTouchTarget() {
        val compact = FloatingNavBarMath.compute(
            containerWidthDp = 360f,
            itemCount = 4,
            selectedIndex = 0,
            activeLabelWidthDp = 58f
        )
        assertEquals(360f * FloatingNavBarMath.MIN_BAR_WIDTH_FRACTION, compact.outerWidthDp, 0.01f)
        assertTrue(compact.inactiveWidthDp >= FloatingNavBarMath.MIN_INACTIVE_WIDTH_DP)
        assertEquals(0f, compact.pillOffsetDp, 0.01f)
        assertEquals(compact.innerWidthDp, compact.activeWidthDp + compact.inactiveWidthDp * 3f, 0.01f)

        val tablet = FloatingNavBarMath.compute(
            containerWidthDp = 720f,
            itemCount = 4,
            selectedIndex = 3,
            activeLabelWidthDp = 52f
        )
        assertEquals(FloatingNavBarMath.MAX_BAR_WIDTH_DP, tablet.outerWidthDp, 0.01f)
        assertEquals(tablet.innerWidthDp, tablet.activeWidthDp + tablet.inactiveWidthDp * 3f, 0.01f)
        assertEquals(tablet.innerWidthDp - tablet.activeWidthDp, tablet.pillOffsetDp, 0.01f)
    }

    @Test
    fun largeFontScaleAndUltraNarrowWindow_preserveMinInactiveTouchAndSumInvariant() {
        val largeFont = FloatingNavBarMath.compute(
            containerWidthDp = 360f,
            itemCount = 4,
            selectedIndex = 2,
            activeLabelWidthDp = 98f
        )
        assertTrue(largeFont.outerWidthDp <= 360f - FloatingNavBarMath.OUTER_MARGIN_DP * 2f + 0.01f)
        assertTrue(largeFont.inactiveWidthDp >= FloatingNavBarMath.MIN_INACTIVE_WIDTH_DP - 0.01f)
        assertEquals(largeFont.innerWidthDp, largeFont.activeWidthDp + largeFont.inactiveWidthDp * 3f, 0.01f)

        val narrow = FloatingNavBarMath.compute(
            containerWidthDp = 240f,
            itemCount = 4,
            selectedIndex = 1,
            activeLabelWidthDp = 72f
        )
        assertEquals(240f - FloatingNavBarMath.OUTER_MARGIN_DP * 2f, narrow.outerWidthDp, 0.01f)
        assertTrue(narrow.inactiveWidthDp >= FloatingNavBarMath.MIN_INACTIVE_WIDTH_DP - 0.01f)
        assertEquals(narrow.innerWidthDp, narrow.activeWidthDp + narrow.inactiveWidthDp * 3f, 0.01f)
    }

    @Test
    fun degenerateInputs_returnSafeBounds() {
        val empty = FloatingNavBarMath.compute(412f, itemCount = 0, selectedIndex = 0, activeLabelWidthDp = 40f)
        assertEquals(0f, empty.outerWidthDp, 0.001f)

        val single = FloatingNavBarMath.compute(412f, itemCount = 1, selectedIndex = 5, activeLabelWidthDp = 40f)
        assertEquals(single.innerWidthDp, single.activeWidthDp, 0.001f)
        assertEquals(0f, single.pillOffsetDp, 0.001f)
    }
}
