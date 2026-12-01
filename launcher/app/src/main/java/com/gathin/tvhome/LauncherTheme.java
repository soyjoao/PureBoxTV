package com.gathin.tvhome;

import android.content.SharedPreferences;

/**
 * Built-in PureBoxTV visual presets. Applying a preset writes standard launcher preferences so
 * external cleanyourtv config.json themes in external files remain 100% compatible.
 */
public final class LauncherTheme {

    public static final String ID_DEFAULT = "default";
    public static final String ID_FROSTED_GLASS = "frosted_glass";
    public static final String ID_CINEMATIC = "cinematic";
    public static final String ID_MINIMAL = "minimal";
    public static final String ID_LIVE_SKY = "live_sky";

    public static final class Preset {
        public final String id;
        public final int nameRes;
        public final int descRes;
        public final boolean spotlightEnabled;
        public final int spotlightElements;
        public final int gridDensity;
        public final boolean dockBand;
        public final int dockOpacity;
        public final boolean dockGlass;
        public final boolean ambientGlow;
        public final boolean showGreeting;
        public final int skyIntensity;

        Preset(String id, int nameRes, int descRes, boolean spotlightEnabled, int spotlightElements,
               int gridDensity, boolean dockBand, int dockOpacity, boolean dockGlass,
               boolean ambientGlow, boolean showGreeting, int skyIntensity) {
            this.id = id;
            this.nameRes = nameRes;
            this.descRes = descRes;
            this.spotlightEnabled = spotlightEnabled;
            this.spotlightElements = spotlightElements;
            this.gridDensity = gridDensity;
            this.dockBand = dockBand;
            this.dockOpacity = dockOpacity;
            this.dockGlass = dockGlass;
            this.ambientGlow = ambientGlow;
            this.showGreeting = showGreeting;
            this.skyIntensity = skyIntensity;
        }
    }

    public static final Preset[] PRESETS = {
            new Preset(ID_DEFAULT, R.string.theme_preset_default, R.string.theme_preset_default_desc,
                    true, Config.SPOTLIGHT_ELEMENTS_FULL, Config.GRID_DENSITY_COMFORTABLE,
                    true, 100, false, true, true, 0),
            new Preset(ID_FROSTED_GLASS, R.string.theme_preset_frosted, R.string.theme_preset_frosted_desc,
                    true, Config.SPOTLIGHT_ELEMENTS_TITLE_ONLY, Config.GRID_DENSITY_COMFORTABLE,
                    true, 50, true, true, true, 0),
            new Preset(ID_CINEMATIC, R.string.theme_preset_cinematic, R.string.theme_preset_cinematic_desc,
                    true, Config.SPOTLIGHT_ELEMENTS_COVERS_ONLY, Config.GRID_DENSITY_COMFORTABLE,
                    true, 30, true, true, true, 0),
            new Preset(ID_MINIMAL, R.string.theme_preset_minimal, R.string.theme_preset_minimal_desc,
                    false, Config.SPOTLIGHT_ELEMENTS_FULL, Config.GRID_DENSITY_COMPACT,
                    false, 100, false, true, false, 0),
            new Preset(ID_LIVE_SKY, R.string.theme_preset_live_sky, R.string.theme_preset_live_sky_desc,
                    false, Config.SPOTLIGHT_ELEMENTS_FULL, Config.GRID_DENSITY_COMFORTABLE,
                    true, 50, true, true, true, 75)
    };

    private LauncherTheme() { }

    public static Preset byId(String id) {
        if (id != null) {
            for (Preset p : PRESETS) {
                if (p.id.equals(id)) return p;
            }
        }
        return PRESETS[0];
    }

    public static void apply(Preset preset, SharedPreferences.Editor ed) {
        if (preset == null || ed == null) return;
        ed.putString(Config.THEME_PRESET_KEY, preset.id)
                .putBoolean(Config.SPOTLIGHT_ENABLED_KEY, preset.spotlightEnabled)
                .putInt(Config.SPOTLIGHT_ELEMENTS_KEY, preset.spotlightElements)
                .remove(Config.SPOTLIGHT_ELEMENTS_PREV_KEY)
                .putInt(Config.GRID_DENSITY_KEY, preset.gridDensity)
                .remove(Config.ROWS_BELOW_DOCK_KEY)
                .putBoolean(Config.DOCK_BAND_KEY, preset.dockBand)
                .putInt(Config.DOCK_OPACITY_KEY, preset.dockOpacity)
                .putBoolean(Config.DOCK_GLASS_KEY, preset.dockGlass)
                .putBoolean(Config.AMBIENT_GLOW_KEY, preset.ambientGlow)
                .putBoolean(Config.SHOW_GREETING_KEY, preset.showGreeting)
                .putInt(Config.SKY_INTENSITY_KEY, preset.skyIntensity);
        if (!preset.spotlightEnabled) {
            // Ensure wallpaper doesn't override Live Sky or Minimal dark background unless explicitly picked later
            ed.putString(Config.WALLPAPER_CHOICE_KEY, "none");
        }
    }
}
