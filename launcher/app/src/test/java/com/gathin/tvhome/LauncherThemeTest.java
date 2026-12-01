package com.gathin.tvhome;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Unit tests for built-in PureBoxTV theme presets. */
public class LauncherThemeTest {

    @Test
    public void presetLookupFallsBackToDefault() {
        assertEquals(LauncherTheme.ID_DEFAULT, LauncherTheme.byId(null).id);
        assertEquals(LauncherTheme.ID_DEFAULT, LauncherTheme.byId("unknown").id);
        assertEquals(LauncherTheme.ID_FROSTED_GLASS, LauncherTheme.byId(LauncherTheme.ID_FROSTED_GLASS).id);
        assertEquals(LauncherTheme.ID_LIVE_SKY, LauncherTheme.byId(LauncherTheme.ID_LIVE_SKY).id);
    }

    @Test
    public void presetsCarryExpectedVisualProfiles() {
        LauncherTheme.Preset frosted = LauncherTheme.byId(LauncherTheme.ID_FROSTED_GLASS);
        assertTrue(frosted.dockGlass);
        assertEquals(50, frosted.dockOpacity);
        assertEquals(Config.SPOTLIGHT_ELEMENTS_TITLE_ONLY, frosted.spotlightElements);

        LauncherTheme.Preset cinematic = LauncherTheme.byId(LauncherTheme.ID_CINEMATIC);
        assertTrue(cinematic.spotlightEnabled);
        assertEquals(Config.SPOTLIGHT_ELEMENTS_COVERS_ONLY, cinematic.spotlightElements);
        assertEquals(30, cinematic.dockOpacity);

        LauncherTheme.Preset minimal = LauncherTheme.byId(LauncherTheme.ID_MINIMAL);
        assertFalse(minimal.spotlightEnabled);
        assertFalse(minimal.dockBand);
        assertEquals(Config.GRID_DENSITY_COMPACT, minimal.gridDensity);

        LauncherTheme.Preset liveSky = LauncherTheme.byId(LauncherTheme.ID_LIVE_SKY);
        assertFalse(liveSky.spotlightEnabled);
        assertTrue(liveSky.skyIntensity > 0);
        assertTrue(liveSky.dockGlass);
    }
}
