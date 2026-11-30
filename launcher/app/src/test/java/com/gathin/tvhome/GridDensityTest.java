package com.gathin.tvhome;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** Unit tests for Grid Density (Comfortable/Compact/Dense), legacy fallback, Spotlight Elements rule, and responsive Bottom Zone sizing. */
public class GridDensityTest {

    @Test
    public void legacyRowsBelowDockFallbackMapsCorrectly() {
        assertEquals(Config.GRID_DENSITY_COMFORTABLE, Config.resolveGridDensity(false, 0, true, 0, 0));
        assertEquals(Config.GRID_DENSITY_COMPACT, Config.resolveGridDensity(false, 0, true, 1, 0));
        assertEquals(Config.GRID_DENSITY_COMPACT, Config.resolveGridDensity(false, 0, true, 2, 0));
        assertEquals(Config.GRID_DENSITY_COMPACT, Config.resolveGridDensity(false, 0, true, 3, 0));
    }

    @Test
    public void explicitGridDensityOverridesLegacyAndFallsBackWhenOutOfRange() {
        assertEquals(Config.GRID_DENSITY_COMFORTABLE, Config.resolveGridDensity(true, 0, true, 2, 1));
        assertEquals(Config.GRID_DENSITY_COMPACT, Config.resolveGridDensity(true, 1, true, 0, 0));
        assertEquals(Config.GRID_DENSITY_DENSE, Config.resolveGridDensity(true, 2, true, 0, 0));
        assertEquals(Config.GRID_DENSITY_COMFORTABLE, Config.resolveGridDensity(true, 99, true, 0, 0));
    }

    @Test
    public void densityRulesEnforceAllowedSpotlightElements() {
        // Comfortable allows all 3
        assertEquals(Config.SPOTLIGHT_ELEMENTS_FULL,
                Config.effectiveSpotlightElements(Config.GRID_DENSITY_COMFORTABLE, Config.SPOTLIGHT_ELEMENTS_FULL));
        assertEquals(Config.SPOTLIGHT_ELEMENTS_TITLE_ONLY,
                Config.effectiveSpotlightElements(Config.GRID_DENSITY_COMFORTABLE, Config.SPOTLIGHT_ELEMENTS_TITLE_ONLY));
        assertEquals(Config.SPOTLIGHT_ELEMENTS_COVERS_ONLY,
                Config.effectiveSpotlightElements(Config.GRID_DENSITY_COMFORTABLE, Config.SPOTLIGHT_ELEMENTS_COVERS_ONLY));
        // Compact blocks Full (maps to Title Only), allows Title Only and Covers Only
        assertEquals(Config.SPOTLIGHT_ELEMENTS_TITLE_ONLY,
                Config.effectiveSpotlightElements(Config.GRID_DENSITY_COMPACT, Config.SPOTLIGHT_ELEMENTS_FULL));
        assertEquals(Config.SPOTLIGHT_ELEMENTS_TITLE_ONLY,
                Config.effectiveSpotlightElements(Config.GRID_DENSITY_COMPACT, Config.SPOTLIGHT_ELEMENTS_TITLE_ONLY));
        assertEquals(Config.SPOTLIGHT_ELEMENTS_COVERS_ONLY,
                Config.effectiveSpotlightElements(Config.GRID_DENSITY_COMPACT, Config.SPOTLIGHT_ELEMENTS_COVERS_ONLY));
        // Dense forces Covers Only
        assertEquals(Config.SPOTLIGHT_ELEMENTS_COVERS_ONLY,
                Config.effectiveSpotlightElements(Config.GRID_DENSITY_DENSE, Config.SPOTLIGHT_ELEMENTS_FULL));
        assertEquals(Config.SPOTLIGHT_ELEMENTS_COVERS_ONLY,
                Config.effectiveSpotlightElements(Config.GRID_DENSITY_DENSE, Config.SPOTLIGHT_ELEMENTS_TITLE_ONLY));
        assertEquals(Config.SPOTLIGHT_ELEMENTS_COVERS_ONLY,
                Config.effectiveSpotlightElements(Config.GRID_DENSITY_DENSE, Config.SPOTLIGHT_ELEMENTS_COVERS_ONLY));
    }

    @Test
    public void bottomZoneFitsThreeRowsWithinSafeViewportShareAcrossResolutions() {
        // 720p @ 213dpi (tvdpi), 1080p @ 320dpi (xhdpi), 4K @ 480dpi (xxhdpi), 720p @ 160dpi (mdpi)
        int[][] displays = {
                {1280, 720, 213},
                {1920, 1080, 320},
                {3840, 2160, 480},
                {1280, 720, 160}
        };
        for (int[] disp : displays) {
            float d = disp[2] / 160f;
            int innerW = Math.round(disp[0] - (84 + 20) * d);
            int viewH = disp[1];
            for (int cols = 4; cols <= 7; cols++) {
                int wDense = AppAdapter.tileWidthForBottomZone(innerW, viewH, cols, Config.GRID_DENSITY_DENSE, d);
                int zoneH = AppAdapter.bottomZoneHeightPx(wDense, Config.GRID_DENSITY_DENSE, d);
                float totalBottomWithSafeMargin = zoneH + AppAdapter.BOTTOM_ZONE_BOTTOM_SAFE_DP * d;
                float maxAllowed = viewH * AppAdapter.DENSE_MAX_VIEWPORT_SHARE + 4f * d;
                assertTrue("Dense overflow at " + disp[0] + "x" + disp[1] + "@" + disp[2] + " cols=" + cols
                        + ": " + totalBottomWithSafeMargin + " > " + maxAllowed,
                        totalBottomWithSafeMargin <= maxAllowed);
            }
        }
    }

    @Test
    public void comfortableCompactDenseHeightsIncreaseMonotonically() {
        float d = 213f / 160f;
        int innerW = Math.round(1280 - 104 * d);
        int viewH = 720;
        int h0 = AppAdapter.bottomZoneHeightPx(
                AppAdapter.tileWidthForBottomZone(innerW, viewH, 5, Config.GRID_DENSITY_COMFORTABLE, d),
                Config.GRID_DENSITY_COMFORTABLE, d);
        int h1 = AppAdapter.bottomZoneHeightPx(
                AppAdapter.tileWidthForBottomZone(innerW, viewH, 5, Config.GRID_DENSITY_COMPACT, d),
                Config.GRID_DENSITY_COMPACT, d);
        int h2 = AppAdapter.bottomZoneHeightPx(
                AppAdapter.tileWidthForBottomZone(innerW, viewH, 5, Config.GRID_DENSITY_DENSE, d),
                Config.GRID_DENSITY_DENSE, d);
        assertTrue("Compact should be taller than Comfortable", h1 > h0);
        assertTrue("Dense should be taller than Compact", h2 > h1);
    }
}
