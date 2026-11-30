package com.gathin.tvhome;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Unit tests for UpdateChecker version comparison and Spotlight service badge letters/colors. */
public class UpdateCheckerTest {

    @Test
    public void versionComparisonHandlesDevSuffixAndLetterRevisions() {
        assertFalse(UpdateChecker.isNewerVersion("v3.6.0.2211a", "3.6.0.2211a-dev"));
        assertFalse(UpdateChecker.isNewerVersion("v3.6.0.2211", "3.6.0.2211a"));
        assertTrue(UpdateChecker.isNewerVersion("v3.6.0.2211a", "3.6.0.2211"));
        assertTrue(UpdateChecker.isNewerVersion("v3.6.0.2211b", "3.6.0.2211a-dev"));
        assertTrue(UpdateChecker.isNewerVersion("v3.6.0.2212", "3.6.0.2211a"));
        assertTrue(UpdateChecker.isNewerVersion("v3.7.0", "3.6.0.2211a"));
        assertFalse(UpdateChecker.isNewerVersion("v3.5.9.9999", "3.6.0.2211a"));
    }

    @Test
    public void serviceBadgeLettersMatchOfficialMapping() {
        assertEquals("N", SpotlightManager.badgeLetterForService("NETFLIX", "Netflix"));
        assertEquals("D", SpotlightManager.badgeLetterForService("DISNEY+", "Disney+"));
        assertEquals("H", SpotlightManager.badgeLetterForService("HBO MAX", "HBO Max"));
        assertEquals("P", SpotlightManager.badgeLetterForService("PRIME VIDEO", "Prime Video"));
        assertEquals("A", SpotlightManager.badgeLetterForService("APPLE TV+", "Apple TV+"));
        assertEquals("G", SpotlightManager.badgeLetterForService("GLOBOPLAY", "Globoplay"));
        assertEquals("N", SpotlightManager.badgeLetterForService("NUVIO", "Nuvio"));
        assertEquals(0xFFE50914, SpotlightManager.badgeColorForService("NETFLIX"));
        assertEquals(0xFF113CCF, SpotlightManager.badgeColorForService("DISNEY+"));
        assertEquals(0xFF002BE7, SpotlightManager.badgeColorForService("HBO MAX"));
        assertEquals(0xFF0082DC, SpotlightManager.badgeColorForService("PRIME VIDEO"));
    }
}
