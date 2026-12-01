package com.gathin.tvhome;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.provider.Settings;
import android.graphics.Color;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.LinearLayout;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Remote-friendly settings owned by the launcher; system settings stay one row away. */
public final class LauncherSettingsActivity extends Activity {
    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(LauncherLocale.wrap(base));   // locale
    }

    static final String EXTRA_REORDER = "com.gathin.tvhome.extra.REORDER_FROM_SETTINGS";
    private static volatile java.lang.ref.WeakReference<android.graphics.Bitmap> liveBackdropSource;

    /** Stores a weak reference to the active Home Spotlight cover or Wallpaper for optional glass Settings backdrop. */
    static void setLiveBackdropSource(android.graphics.Bitmap bitmap) {
        liveBackdropSource = bitmap == null ? null : new java.lang.ref.WeakReference<>(bitmap);
    }

    private SharedPreferences choices;
    private android.widget.ImageView settingsGlassBgImage;
    private View settingsGlassScrim;
    private View settingsMainLayout;
    private TvSwitchView settingsGlassBackdropChoice;
    private boolean settingsGlassBackdrop;
    private android.graphics.Bitmap cachedGlassBitmap;
    private final TextView[] columnChoices = new TextView[4];
    private final TextView[] densityChoices = new TextView[3];
    private final TextView[] elementsChoices = new TextView[3];
    private TextView spotlightElementsDenseHint;
    private static final int[] DOCK_OPACITIES = {100, 70, 50, 30};
    private final TextView[] dockChoices = new TextView[DOCK_OPACITIES.length];
    private static final String[] CLOCK_FORMATS = {"system", "12", "24"};
    private final TextView[] clockChoices = new TextView[CLOCK_FORMATS.length];
    private static final int[] IDLE_CLOCK_MINUTES = {5, 15, 30, 60, 0};
    private final TextView[] idleClockChoices = new TextView[IDLE_CLOCK_MINUTES.length];
    private final TextView[] clockStyleChoices = new TextView[2];
    private TextView themePresetChoice;
    private TextView wallpaperChoice;
    private TvSwitchView spotlightEnabledChoice;
    private TvSwitchView spotlightWatchNextChoice;
    private LinearLayout spotlightServicesChoice;
    private TextView versionChoice;
    private boolean checkingUpdate;
    private TvSwitchView animationsChoice;
    private TvSwitchView advancedChoice;
    private TextView tmdbApiKeyChoice;
    private TextView fanartApiKeyChoice;
    private TextView tvdbApiKeyChoice;
    private TvSwitchView dockBandChoice;
    private TvSwitchView dockGlassChoice;
    private TvSwitchView alwaysShowNamesChoice;
    private TvSwitchView showGreetingChoice;
    private TextView greetingNameChoice;
    private TvSwitchView showStatsChoice;
    private TvSwitchView showWeatherChoice;
    private TextView weatherCityChoice;
    private TvSwitchView ambientGlowChoice;
    private TvSwitchView appGlowChoice;
    private TvSwitchView libraryButtonChoice;
    private TvSwitchView showLibraryPillChoice;
    private TextView followThemeChoice;
    private TextView openOnStartChoice;
    private TextView sectionTitle;
    private TextView contextualHintText;
    private android.widget.ScrollView settingsScroll;
    private TextView[] navItems;
    private View[] categoryPanels;
    private final int[] categoryTitleRes = {
            R.string.settings_cat_appearance,
            R.string.settings_cat_background,
            R.string.settings_cat_clock_weather,
            R.string.settings_cat_system,
            R.string.settings_cat_general
    };
    private int activeCategory = 0;
    private View focusedSettingsRow;
    private int columns;
    private int gridDensity;
    private int spotlightElements;
    private int dockOpacity;
    private String clockFormat;
    private int idleClockMinutes;
    private int clockStyle;
    private String themePreset;
    private boolean animations;
    private boolean advancedEffects;
    private boolean dockBand;
    private boolean dockGlass;
    private boolean alwaysShowNames;
    private boolean showGreeting;
    private String greetingName;
    private boolean showStats;
    private boolean showWeather;
    private String weatherCity;
    private boolean spotlightEnabled;
    private boolean spotlightWatchNext;
    private List<SpotlightManager.ServiceOption> detectedVideoServices = new ArrayList<>();
    private boolean ambientGlow;
    private boolean appGlow;
    private boolean libraryButton;
    private boolean showLibraryPill;

    private static int nearestDockOpacity(int value) {
        int best = DOCK_OPACITIES[0];
        int bestDiff = Math.abs(value - best);
        for (int candidate : DOCK_OPACITIES) {
            int diff = Math.abs(value - candidate);
            if (diff < bestDiff) {
                bestDiff = diff;
                best = candidate;
            }
        }
        return best;
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_launcher_settings);
        choices = getSharedPreferences(Config.SETTINGS_NAME, MODE_PRIVATE);
        Config config = Config.load(this);
        View reorderChoice = findViewById(R.id.reorderChoice);
        View reorderRow = findViewById(R.id.reorderRow);
        if (reorderRow != null) reorderRow.setVisibility(config.launcherSettingsButton ? View.VISIBLE : View.GONE);
        reorderChoice.setOnClickListener(v -> {
            setResult(RESULT_OK, new Intent().putExtra(EXTRA_REORDER, true));
            finish();
        });
        columns = config.columns;
        gridDensity = config.gridDensity;
        spotlightElements = config.spotlightElements;
        dockOpacity = nearestDockOpacity(config.dockOpacity);
        clockFormat = config.clockFormat;
        idleClockMinutes = config.homeIdleClockMinutes;
        clockStyle = Config.clockStyle(this);
        themePreset = Config.themePreset(this);
        animations = config.animations;
        advancedEffects = config.animations && config.advancedEffects;
        dockBand = config.dockBand;
        dockGlass = config.dockGlass;
        alwaysShowNames = config.alwaysShowNames;
        showGreeting = config.showGreeting;
        greetingName = config.greetingName;
        showStats = config.showStats;
        showWeather = config.showWeather;
        weatherCity = config.weatherCity;
        spotlightEnabled = config.spotlightEnabled;
        spotlightWatchNext = SpotlightManager.isWatchNextEnabled(this);
        detectedVideoServices = SpotlightManager.detectInstalledVideoServices(this);
        ambientGlow = config.ambientGlow;
        appGlow = config.appGlow;
        libraryButton = config.libraryButton;
        showLibraryPill = config.showLibraryPill;

        int[] ids = {R.id.columns4, R.id.columns5, R.id.columns6, R.id.columns7};
        for (int i = 0; i < ids.length; i++) {
            final int value = i + 4;
            columnChoices[i] = findViewById(ids[i]);
            columnChoices[i].setOnClickListener(v -> {
                if (columns == value) return;
                columns = value;
                choices.edit().putInt("columns", value).apply();
                changed();
                refresh();
            });
        }
        int[] densityIds = {R.id.densityComfortable, R.id.densityCompact, R.id.densityDense};
        for (int i = 0; i < densityIds.length; i++) {
            final int value = i;
            densityChoices[i] = findViewById(densityIds[i]);
            densityChoices[i].setOnClickListener(v -> {
                if (gridDensity == value) return;
                gridDensity = value;
                SharedPreferences.Editor ed = choices.edit()
                        .putInt(Config.GRID_DENSITY_KEY, value)
                        .remove(Config.ROWS_BELOW_DOCK_KEY);
                if (value == Config.GRID_DENSITY_DENSE) {
                    if (spotlightElements != Config.SPOTLIGHT_ELEMENTS_COVERS_ONLY) {
                        if (!choices.contains(Config.SPOTLIGHT_ELEMENTS_PREV_KEY)) {
                            ed.putInt(Config.SPOTLIGHT_ELEMENTS_PREV_KEY, spotlightElements);
                        }
                        spotlightElements = Config.SPOTLIGHT_ELEMENTS_COVERS_ONLY;
                        ed.putInt(Config.SPOTLIGHT_ELEMENTS_KEY, spotlightElements);
                    }
                } else if (value == Config.GRID_DENSITY_COMPACT) {
                    int candidate = choices.contains(Config.SPOTLIGHT_ELEMENTS_PREV_KEY)
                            ? choices.getInt(Config.SPOTLIGHT_ELEMENTS_PREV_KEY, spotlightElements)
                            : spotlightElements;
                    if (candidate == Config.SPOTLIGHT_ELEMENTS_FULL) {
                        if (!choices.contains(Config.SPOTLIGHT_ELEMENTS_PREV_KEY)) {
                            ed.putInt(Config.SPOTLIGHT_ELEMENTS_PREV_KEY, candidate);
                        }
                        spotlightElements = Config.SPOTLIGHT_ELEMENTS_TITLE_ONLY;
                        ed.putInt(Config.SPOTLIGHT_ELEMENTS_KEY, spotlightElements);
                    } else {
                        spotlightElements = candidate;
                        ed.putInt(Config.SPOTLIGHT_ELEMENTS_KEY, spotlightElements)
                                .remove(Config.SPOTLIGHT_ELEMENTS_PREV_KEY);
                    }
                } else if (choices.contains(Config.SPOTLIGHT_ELEMENTS_PREV_KEY)) {
                    spotlightElements = choices.getInt(Config.SPOTLIGHT_ELEMENTS_PREV_KEY, Config.SPOTLIGHT_ELEMENTS_FULL);
                    ed.putInt(Config.SPOTLIGHT_ELEMENTS_KEY, spotlightElements)
                            .remove(Config.SPOTLIGHT_ELEMENTS_PREV_KEY);
                }
                ed.apply();
                changed();
                refresh();
            });
        }
        int[] elementsIds = {R.id.elementsFull, R.id.elementsTitleOnly, R.id.elementsCoversOnly};
        for (int i = 0; i < elementsIds.length; i++) {
            final int value = i;
            elementsChoices[i] = findViewById(elementsIds[i]);
            elementsChoices[i].setOnClickListener(v -> {
                if (!spotlightEnabled) return;
                if (gridDensity == Config.GRID_DENSITY_DENSE && value != Config.SPOTLIGHT_ELEMENTS_COVERS_ONLY) return;
                if (gridDensity == Config.GRID_DENSITY_COMPACT && value == Config.SPOTLIGHT_ELEMENTS_FULL) return;
                if (spotlightElements == value) return;
                spotlightElements = value;
                choices.edit()
                        .putInt(Config.SPOTLIGHT_ELEMENTS_KEY, value)
                        .remove(Config.SPOTLIGHT_ELEMENTS_PREV_KEY)
                        .apply();
                changed();
                refresh();
            });
        }
        spotlightElementsDenseHint = findViewById(R.id.spotlightElementsDenseHint);
        int[] dockIds = {R.id.dock100, R.id.dock70, R.id.dock50, R.id.dock30};
        for (int i = 0; i < dockIds.length; i++) {
            final int value = DOCK_OPACITIES[i];
            dockChoices[i] = findViewById(dockIds[i]);
            dockChoices[i].setOnClickListener(v -> {
                if (dockOpacity == value) return;
                dockOpacity = value;
                choices.edit().putInt(Config.DOCK_OPACITY_KEY, value).apply();
                changed();
                refresh();
            });
        }
        int[] clockIds = {R.id.clockSystem, R.id.clock12, R.id.clock24};
        for (int i = 0; i < clockIds.length; i++) {
            final String value = CLOCK_FORMATS[i];
            clockChoices[i] = findViewById(clockIds[i]);
            clockChoices[i].setOnClickListener(v -> {
                if (value.equals(clockFormat)) return;
                clockFormat = value;
                choices.edit().putString(Config.CLOCK_FORMAT_KEY, value).apply();
                changed();
                refresh();
            });
        }
        int[] idleClockIds = {R.id.idleClock5, R.id.idleClock15, R.id.idleClock30, R.id.idleClock60, R.id.idleClockOff};
        for (int i = 0; i < idleClockIds.length; i++) {
            final int value = IDLE_CLOCK_MINUTES[i];
            idleClockChoices[i] = findViewById(idleClockIds[i]);
            idleClockChoices[i].setOnClickListener(v -> {
                if (idleClockMinutes == value) return;
                idleClockMinutes = value;
                choices.edit().putInt(Config.IDLE_CLOCK_MINUTES_KEY, value).apply();
                changed();
                refresh();
            });
        }
        int[] clockStyleIds = {R.id.clockStyleDefault, R.id.clockStyleFloating};
        for (int i = 0; i < clockStyleIds.length; i++) {
            final int value = i;
            clockStyleChoices[i] = findViewById(clockStyleIds[i]);
            clockStyleChoices[i].setOnClickListener(v -> {
                if (clockStyle == value) return;
                clockStyle = value;
                choices.edit().putInt(Config.CLOCK_STYLE_KEY, value).apply();
                changed();
                refresh();
            });
        }
        themePresetChoice = findViewById(R.id.themePresetChoice);
        if (themePresetChoice != null) {
            themePresetChoice.setOnClickListener(v -> showThemePresetDialog());
        }
        // Mirror text alignment without globally opting the launcher into RTL. Numeric rows
        // still need explicit ordering in Android's no-supportsRtl compatibility mode.
        if (getResources().getBoolean(R.bool.rtl_menu_bar))
            findViewById(android.R.id.content).setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        if (getResources().getBoolean(R.bool.rtl_app_grid)) {
            reverseRow(columnChoices);
            reverseRow(densityChoices);
            reverseRow(elementsChoices);
            reverseRow(dockChoices);
            reverseRow(clockChoices);
            reverseRow(idleClockChoices);
        }
        wallpaperChoice = findViewById(R.id.wallpaperChoice);
        wallpaperChoice.setOnClickListener(v -> showWallpaperPicker());
        spotlightEnabledChoice = findViewById(R.id.spotlightEnabledChoice);
        spotlightEnabledChoice.setOnClickListener(v -> {
            spotlightEnabled = !spotlightEnabled;
            choices.edit().putBoolean(Config.SPOTLIGHT_ENABLED_KEY, spotlightEnabled).apply();
            changed();
            refresh();
        });
        spotlightWatchNextChoice = findViewById(R.id.spotlightWatchNextChoice);
        spotlightWatchNextChoice.setOnClickListener(v -> {
            spotlightWatchNext = !spotlightWatchNext;
            choices.edit().putBoolean(Config.SPOTLIGHT_SHOW_WATCH_NEXT_KEY, spotlightWatchNext).apply();
            changed();
            refresh();
        });
        spotlightServicesChoice = findViewById(R.id.spotlightServicesChoice);
        spotlightServicesChoice.setOnClickListener(v -> showSpotlightServicesDialog());
        animationsChoice = findViewById(R.id.animationsChoice);
        animationsChoice.setOnClickListener(v -> {
            animations = !animations;
            if (!animations) advancedEffects = false;
            choices.edit().putBoolean("animations", animations)
                    .putBoolean("advanced_effects", advancedEffects).apply();
            changed();
            refresh();
        });
        advancedChoice = findViewById(R.id.advancedChoice);
        advancedChoice.setOnClickListener(v -> {
            if (advancedEffects) {
                setAdvanced(false);
            } else {
                new AlertDialog.Builder(this, R.style.Theme_PureBoxDialog)
                        .setTitle(R.string.advanced_effects)
                        .setMessage(R.string.advanced_effects_warning)
                        .setPositiveButton(R.string.enable, (dialog, which) -> setAdvanced(true))
                        .setNegativeButton(android.R.string.cancel, null)
                        .show();
            }
        });
        tmdbApiKeyChoice = findViewById(R.id.tmdbApiKeyChoice);
        tmdbApiKeyChoice.setOnClickListener(v -> showApiKeyDialog(
                R.string.tmdb_api_key_label,
                R.string.tmdb_api_key_saved,
                Config.TMDB_API_KEY,
                SpotlightManager.DEFAULT_TMDB_API_KEY,
                SpotlightManager.getTmdbApiKey(this)));
        fanartApiKeyChoice = findViewById(R.id.fanartApiKeyChoice);
        fanartApiKeyChoice.setOnClickListener(v -> showApiKeyDialog(
                R.string.fanart_api_key_label,
                R.string.fanart_api_key_saved,
                Config.FANART_API_KEY,
                SpotlightManager.DEFAULT_FANART_API_KEY,
                SpotlightManager.getFanartApiKey(this)));
        tvdbApiKeyChoice = findViewById(R.id.tvdbApiKeyChoice);
        tvdbApiKeyChoice.setOnClickListener(v -> showApiKeyDialog(
                R.string.tvdb_api_key_label,
                R.string.tvdb_api_key_saved,
                Config.TVDB_API_KEY,
                SpotlightManager.DEFAULT_TVDB_API_KEY,
                SpotlightManager.getTvdbApiKey(this)));
        dockBandChoice = findViewById(R.id.dockBandChoice);
        dockBandChoice.setOnClickListener(v -> {
            dockBand = !dockBand;
            choices.edit().putBoolean(Config.DOCK_BAND_KEY, dockBand).apply();
            changed();
            refresh();
        });
        dockGlassChoice = findViewById(R.id.dockGlassChoice);
        dockGlassChoice.setOnClickListener(v -> {
            dockGlass = !dockGlass;
            choices.edit().putBoolean(Config.DOCK_GLASS_KEY, dockGlass).apply();
            changed();
            refresh();
        });
        alwaysShowNamesChoice = findViewById(R.id.alwaysShowNamesChoice);
        alwaysShowNamesChoice.setOnClickListener(v -> {
            alwaysShowNames = !alwaysShowNames;
            choices.edit().putBoolean(Config.ALWAYS_SHOW_NAMES_KEY, alwaysShowNames).apply();
            changed();
            refresh();
        });
        showGreetingChoice = findViewById(R.id.showGreetingChoice);
        showGreetingChoice.setOnClickListener(v -> {
            showGreeting = !showGreeting;
            choices.edit().putBoolean(Config.SHOW_GREETING_KEY, showGreeting).apply();
            changed();
            refresh();
        });
        greetingNameChoice = findViewById(R.id.greetingNameChoice);
        greetingNameChoice.setOnClickListener(v -> showGreetingNameDialog());
        showStatsChoice = findViewById(R.id.showStatsChoice);
        showStatsChoice.setOnClickListener(v -> {
            showStats = !showStats;
            choices.edit().putBoolean(Config.SHOW_STATS_KEY, showStats).apply();
            changed();
            refresh();
        });
        showWeatherChoice = findViewById(R.id.showWeatherChoice);
        showWeatherChoice.setOnClickListener(v -> {
            showWeather = !showWeather;
            choices.edit().putBoolean(Config.SHOW_WEATHER_KEY, showWeather).apply();
            changed();
            refresh();
        });
        weatherCityChoice = findViewById(R.id.weatherCityChoice);
        weatherCityChoice.setOnClickListener(v -> showWeatherCityDialog());
        ambientGlowChoice = findViewById(R.id.ambientGlowChoice);
        ambientGlowChoice.setOnClickListener(v -> {
            ambientGlow = !ambientGlow;
            choices.edit().putBoolean(Config.AMBIENT_GLOW_KEY, ambientGlow).apply();
            changed();
            refresh();
        });
        appGlowChoice = findViewById(R.id.appGlowChoice);
        appGlowChoice.setOnClickListener(v -> {
            appGlow = !appGlow;
            choices.edit().putBoolean(Config.APP_GLOW_KEY, appGlow).apply();
            changed();
            refresh();
        });
        libraryButtonChoice = findViewById(R.id.libraryButtonChoice);
        libraryButtonChoice.setOnClickListener(v -> {
            libraryButton = !libraryButton;
            choices.edit().putBoolean(Config.LIBRARY_BUTTON_KEY, libraryButton).apply();
            changed();
            refresh();
        });
        showLibraryPillChoice = findViewById(R.id.showLibraryPillChoice);
        showLibraryPillChoice.setOnClickListener(v -> {
            showLibraryPill = !showLibraryPill;
            choices.edit().putBoolean(Config.SHOW_LIBRARY_PILL_KEY, showLibraryPill).apply();
            changed();
            refresh();
        });
        settingsGlassBgImage = findViewById(R.id.settingsGlassBgImage);
        settingsGlassScrim = findViewById(R.id.settingsGlassScrim);
        settingsMainLayout = findViewById(R.id.settingsMainLayout);
        settingsGlassBackdrop = Config.settingsGlassBackdrop(this);
        settingsGlassBackdropChoice = findViewById(R.id.settingsGlassBackdropChoice);
        if (settingsGlassBackdropChoice != null) {
            settingsGlassBackdropChoice.setOnClickListener(v -> {
                settingsGlassBackdrop = !settingsGlassBackdrop;
                choices.edit().putBoolean(Config.SETTINGS_GLASS_BACKDROP_KEY, settingsGlassBackdrop).apply();
                applySettingsGlassBackdrop();
                refresh();
            });
        }
        applySettingsGlassBackdrop();
        openOnStartChoice = findViewById(R.id.openOnStartChoice);
        View openOnStartRow = findViewById(R.id.openOnStartRow);
        if (config.openOnStartChoice) {
            if (openOnStartRow != null) openOnStartRow.setVisibility(View.VISIBLE);
            openOnStartChoice.setOnClickListener(v -> showOpenOnStartPicker());
        }
        followThemeChoice = findViewById(R.id.followThemeChoice);
        followThemeChoice.setOnClickListener(v -> {
            if (!hasOnTvChoices()) return;
            choices.edit().remove("columns").remove(Config.ROWS_BELOW_DOCK_KEY)
                    .remove(Config.GRID_DENSITY_KEY)
                    .remove(Config.SPOTLIGHT_ELEMENTS_KEY).remove(Config.SPOTLIGHT_ELEMENTS_PREV_KEY)
                    .remove(Config.THEME_PRESET_KEY).remove(Config.SKY_INTENSITY_KEY)
                    .remove(Config.CLOCK_STYLE_KEY)
                    .remove("animations")
                    .remove("advanced_effects").remove(Config.WALLPAPER_CHOICE_KEY)
                    .remove(Config.DOCK_OPACITY_KEY).remove(Config.CLOCK_FORMAT_KEY)
                    .remove(Config.IDLE_CLOCK_MINUTES_KEY).remove(OpenOnStart.KEY)
                    .remove(Config.DOCK_BAND_KEY).remove(Config.DOCK_GLASS_KEY)
                    .remove(Config.ALWAYS_SHOW_NAMES_KEY).remove(Config.SHOW_GREETING_KEY)
                    .remove(Config.GREETING_NAME_KEY).remove(Config.SHOW_STATS_KEY)
                    .remove(Config.SHOW_WEATHER_KEY).remove(Config.WEATHER_CITY_KEY)
                    .remove(Config.WEATHER_LAT_KEY).remove(Config.WEATHER_LON_KEY)
                    .remove(Config.SPOTLIGHT_ENABLED_KEY)
                    .remove(Config.AMBIENT_GLOW_KEY).remove(Config.APP_GLOW_KEY)
                    .remove(Config.LIBRARY_BUTTON_KEY).remove(Config.SHOW_LIBRARY_PILL_KEY)
                    .remove(Config.SETTINGS_GLASS_BACKDROP_KEY).commit();
            Config current = Config.load(this);
            columns = current.columns;
            gridDensity = current.gridDensity;
            spotlightElements = current.spotlightElements;
            dockOpacity = nearestDockOpacity(current.dockOpacity);
            clockFormat = current.clockFormat;
            idleClockMinutes = current.homeIdleClockMinutes;
            clockStyle = Config.clockStyle(this);
            themePreset = Config.themePreset(this);
            animations = current.animations;
            advancedEffects = current.animations && current.advancedEffects;
            dockBand = current.dockBand;
            dockGlass = current.dockGlass;
            alwaysShowNames = current.alwaysShowNames;
            showGreeting = current.showGreeting;
            greetingName = current.greetingName;
            showStats = current.showStats;
            showWeather = current.showWeather;
            weatherCity = current.weatherCity;
            spotlightEnabled = current.spotlightEnabled;
            ambientGlow = current.ambientGlow;
            appGlow = current.appGlow;
            libraryButton = current.libraryButton;
            showLibraryPill = current.showLibraryPill;
            settingsGlassBackdrop = Config.settingsGlassBackdrop(this);
            applySettingsGlassBackdrop();
            changed();
            refresh();
        });
        findViewById(R.id.defaultHomeChoice).setOnClickListener(v ->
                open(new Intent(this, HomeSettingsActivity.class)));
        findViewById(R.id.tvSettingsChoice).setOnClickListener(v ->
                open(SystemSettings.intent(this, Settings.ACTION_SETTINGS)));

        sectionTitle = findViewById(R.id.sectionTitle);
        contextualHintText = findViewById(R.id.contextualHintText);
        settingsScroll = findViewById(R.id.settingsScroll);
        versionChoice = findViewById(R.id.versionChoice);
        if (versionChoice != null) {
            versionChoice.setText(UpdateChecker.displayVersion(BuildConfig.VERSION_NAME));
            versionChoice.setOnClickListener(v -> checkForUpdates());
        }

        navItems = new TextView[] {
                findViewById(R.id.navAppearance),
                findViewById(R.id.navBackground),
                findViewById(R.id.navClockWeather),
                findViewById(R.id.navSystem),
                findViewById(R.id.navGeneral)
        };
        categoryPanels = new View[] {
                findViewById(R.id.panelAppearance),
                findViewById(R.id.panelBackground),
                findViewById(R.id.panelClockWeather),
                findViewById(R.id.panelSystem),
                findViewById(R.id.panelGeneral)
        };
        for (int i = 0; i < navItems.length; i++) {
            final int index = i;
            navItems[i].setOnFocusChangeListener((v, hasFocus) -> {
                if (hasFocus) selectCategory(index);
            });
            navItems[i].setOnClickListener(v -> {
                selectCategory(index);
                focusFirstInPanel(categoryPanels[index]);
            });
            attachRowFocusHighlight(categoryPanels[i]);
        }

        refresh();
        selectCategory(0);
        navItems[0].requestFocus();
    }

    /** Highlights the whole tvOS row inside each grouped card when any control in that row receives D-pad focus. */
    private void attachRowFocusHighlight(View panel) {
        if (!(panel instanceof android.view.ViewGroup)) return;
        android.view.ViewGroup group = (android.view.ViewGroup) panel;
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (!(child instanceof android.view.ViewGroup)) continue;
            android.view.ViewGroup card = (android.view.ViewGroup) child;
            for (int j = 0; j < card.getChildCount(); j++) {
                View row = card.getChildAt(j);
                if (row instanceof android.view.ViewGroup) {
                    bindFocusInsideRow(row, (android.view.ViewGroup) row);
                }
            }
        }
    }

    private void bindFocusInsideRow(final View row, android.view.ViewGroup container) {
        for (int i = 0; i < container.getChildCount(); i++) {
            View child = container.getChildAt(i);
            if (child.isFocusable()) {
                child.setOnFocusChangeListener((v, hasFocus) -> {
                    if (hasFocus) {
                        if (focusedSettingsRow != null && focusedSettingsRow != row) {
                            focusedSettingsRow.setBackground(null);
                        }
                        focusedSettingsRow = row;
                        row.setBackgroundResource(R.drawable.settings_tvos_row_focused_bg);
                        updateContextualHintForView(v);
                    } else {
                        row.post(() -> {
                            if (!row.hasFocus()) {
                                row.setBackground(null);
                                if (focusedSettingsRow == row) focusedSettingsRow = null;
                            }
                        });
                    }
                });
            } else if (child instanceof android.view.ViewGroup) {
                bindFocusInsideRow(row, (android.view.ViewGroup) child);
            }
        }
    }

    private void selectCategory(int index) {
        activeCategory = index;
        if (sectionTitle != null) sectionTitle.setText(categoryTitleRes[index]);
        for (int i = 0; i < navItems.length; i++) {
            navItems[i].setSelected(i == index);
            categoryPanels[i].setVisibility(i == index ? View.VISIBLE : View.GONE);
        }
        if (settingsScroll != null) settingsScroll.scrollTo(0, 0);
        if (contextualHintText != null) {
            contextualHintText.setText(categoryDefaultHint(index));
        }
    }

    private String categoryDefaultHint(int index) {
        switch (index) {
            case 0: return "Personalize a grade, o dock e o destaque de foco da tela inicial.";
            case 1: return "Configure capas em Full HD, elementos do Spotlight, serviços e chaves de API.";
            case 2: return "Ajuste o relógio, protetor de tela, previsão do tempo e saudação no topo.";
            case 3: return "Gerencie estatísticas, animações, efeitos visuais e atalhos da biblioteca.";
            case 4: return "Restaure o padrão, altere o launcher inicial ou verifique atualizações.";
            default: return getString(R.string.settings_footer_default);
        }
    }

    private void updateContextualHintForView(View v) {
        if (contextualHintText == null || v == null) return;
        int id = v.getId();
        String hint;
        if (id == R.id.themePresetChoice) {
            hint = "Aplica um estilo visual pronto do PureBoxTV com 1 clique (temas externos em config.json continuam compatíveis).";
        } else if (id == R.id.columns4 || id == R.id.columns5 || id == R.id.columns6 || id == R.id.columns7) {
            hint = "Define quantos aplicativos cabem horizontalmente em cada fileira da grade e do dock.";
        } else if (id == R.id.densityComfortable || id == R.id.densityCompact || id == R.id.densityDense) {
            hint = "Confortável (só dock), Compacta (dock + 1 fileira) ou Denso (dock + 2 fileiras).";
        } else if (id == R.id.alwaysShowNamesChoice) {
            hint = "Exibe o rótulo com o nome do aplicativo permanentemente abaixo de cada cartão.";
        } else if (id == R.id.dockBandChoice) {
            hint = "Exibe a cápsula visual destacando a fileira principal de aplicativos favoritos.";
        } else if (id == R.id.dock100 || id == R.id.dock70 || id == R.id.dock50 || id == R.id.dock30) {
            hint = "Ajusta a transparência da faixa do dock sobre a capa de fundo.";
        } else if (id == R.id.dockGlassChoice) {
            hint = "Aplica acabamento translúcido estilo vidro ao fundo da faixa do dock.";
        } else if (id == R.id.ambientGlowChoice) {
            hint = "Projeta um halo luminoso suave atrás do aplicativo selecionado no controle remoto.";
        } else if (id == R.id.appGlowChoice) {
            hint = "Substitui o brilho branco padrão pela cor dominante do aplicativo em foco.";
        } else if (id == R.id.wallpaperChoice) {
            hint = "Quando o Spotlight está ativo, as capas em Full HD substituem o papel de parede estático.";
        } else if (id == R.id.spotlightEnabledChoice) {
            hint = "Exibe recomendações de filmes e séries dos seus streamings diretamente no fundo da Home.";
        } else if (id == R.id.elementsFull || id == R.id.elementsTitleOnly || id == R.id.elementsCoversOnly) {
            hint = "Escolha se o Spotlight mostra título e sinopse, apenas títulos ou somente as capas limpas.";
        } else if (id == R.id.spotlightServicesChoice) {
            hint = "Clique para ativar ou desativar os catálogos de streaming exibidos no carrossel.";
        } else if (id == R.id.spotlightWatchNextChoice) {
            hint = "Integra os títulos em andamento dos aplicativos compatíveis no carrossel.";
        } else if (id == R.id.tmdbApiKeyChoice) {
            hint = "Chave principal obrigatória para recomendações, notas e capas em Full HD.";
        } else if (id == R.id.fanartApiKeyChoice) {
            hint = "Chave opcional para alternar artes de fundo extras de tempos em tempos.";
        } else if (id == R.id.tvdbApiKeyChoice) {
            hint = "Chave opcional complementar para metadados e capas alternativas de séries.";
        } else if (id == R.id.clockSystem || id == R.id.clock12 || id == R.id.clock24) {
            hint = "Define o formato de exibição da hora no topo esquerdo da tela inicial.";
        } else if (id == R.id.idleClock5 || id == R.id.idleClock15 || id == R.id.idleClock30 || id == R.id.idleClock60 || id == R.id.idleClockOff) {
            hint = "Tempo de inatividade para ativar o modo descanso minimalista com relógio.";
        } else if (id == R.id.clockStyleDefault || id == R.id.clockStyleFloating) {
            hint = "Padrão (relógio fixo com data) ou Flutuante (dígitos que flutuam suavemente para evitar burn-in).";
        } else if (id == R.id.showWeatherChoice) {
            hint = "Exibe temperatura e condição climática atual logo abaixo do relógio.";
        } else if (id == R.id.weatherCityChoice) {
            hint = "Define a cidade usada pela previsão Open-Meteo (ou automático por IP).";
        } else if (id == R.id.showGreetingChoice) {
            hint = "Mostra 'Bom dia', 'Boa tarde' ou 'Boa noite' acima do relógio.";
        } else if (id == R.id.greetingNameChoice) {
            hint = "Personaliza a saudação do topo exibindo o seu nome.";
        } else if (id == R.id.showStatsChoice) {
            hint = "Mostra um monitor discreto de uso de CPU, memória RAM e armazenamento no topo.";
        } else if (id == R.id.animationsChoice) {
            hint = "Habilita transições suaves ao navegar entre aplicativos e trocar capas do Spotlight.";
        } else if (id == R.id.advancedChoice) {
            hint = getString(R.string.advanced_effects_warning);
        } else if (id == R.id.libraryButtonChoice) {
            hint = "Adiciona um atalho rápido para todos os aplicativos instalados na barra superior.";
        } else if (id == R.id.showLibraryPillChoice) {
            hint = "Exibe o botão de acesso à Biblioteca completa ao final da grade de aplicativos.";
        } else if (id == R.id.settingsGlassBackdropChoice) {
            hint = getString(R.string.settings_glass_backdrop_sublabel);
        } else if (id == R.id.followThemeChoice) {
            hint = "Restaura o layout, o dock e as preferências para o padrão original do PureBoxTV.";
        } else if (id == R.id.defaultHomeChoice) {
            hint = "Abre o seletor de tela inicial padrão do Android TV.";
        } else if (id == R.id.tvSettingsChoice) {
            hint = "Acessa diretamente o menu nativo de configurações do Android TV.";
        } else if (id == R.id.versionChoice) {
            hint = "Consulta online no GitHub Releases se existe uma nova versão do PureBoxTV para download.";
        } else {
            hint = categoryDefaultHint(activeCategory);
        }
        contextualHintText.setText(hint);
    }

    private void focusFirstInPanel(View panel) {
        View target = findFirstFocusable(panel);
        if (target != null) target.requestFocus();
    }

    private View findFirstFocusable(View v) {
        if (v == null || v.getVisibility() != View.VISIBLE) return null;
        if (v.isFocusable() && v.isEnabled()) return v;
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View found = findFirstFocusable(g.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    private void reverseRow(TextView[] views) {
        LinearLayout row = (LinearLayout) views[0].getParent();
        row.removeAllViews();
        for (int i = views.length - 1; i >= 0; i--) row.addView(views[i]);
    }

    private void showThemePresetDialog() {
        final float d = getResources().getDisplayMetrics().density;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundResource(R.drawable.settings_update_dialog_bg);
        int pad = Math.round(20 * d);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText(R.string.theme_preset_title);
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(17f);
        title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        title.setPadding(Math.round(6 * d), 0, Math.round(6 * d), Math.round(12 * d));
        root.addView(title);

        final AlertDialog dialog = new AlertDialog.Builder(this, R.style.Theme_PureBoxDialog)
                .setView(root)
                .create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        View initialFocus = null;
        for (final LauncherTheme.Preset preset : LauncherTheme.PRESETS) {
            boolean active = preset.id.equals(themePreset);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.setFocusable(true);
            row.setFocusableInTouchMode(true);
            row.setClickable(true);
            row.setPadding(Math.round(14 * d), Math.round(10 * d), Math.round(14 * d), Math.round(10 * d));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = Math.round(6 * d);
            row.setLayoutParams(rlp);

            final android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
            bg.setCornerRadius(12 * d);
            bg.setColor(active ? 0x24FFFFFF : 0x0FFFFFFF);
            if (active) bg.setStroke(Math.max(1, Math.round(d)), 0x4D38BDF8);
            row.setBackground(bg);

            LinearLayout texts = new LinearLayout(this);
            texts.setOrientation(LinearLayout.VERTICAL);
            texts.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            final TextView nameTv = new TextView(this);
            nameTv.setText(preset.nameRes);
            nameTv.setTextColor(0xFFFFFFFF);
            nameTv.setTextSize(13.5f);
            nameTv.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            texts.addView(nameTv);

            final TextView descTv = new TextView(this);
            descTv.setText(preset.descRes);
            descTv.setTextColor(0xFF94A3B8);
            descTv.setTextSize(11f);
            texts.addView(descTv);
            row.addView(texts);

            final TextView checkTv = new TextView(this);
            checkTv.setText(active ? "✓" : "");
            checkTv.setTextColor(0xFF38BDF8);
            checkTv.setTextSize(15f);
            checkTv.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            checkTv.setPadding(Math.round(10 * d), 0, 0, 0);
            row.addView(checkTv);

            row.setOnFocusChangeListener((v, hasFocus) -> {
                if (hasFocus) {
                    bg.setColor(0xFFFFFFFF);
                    bg.setStroke(0, 0);
                    nameTv.setTextColor(0xFF0F172A);
                    descTv.setTextColor(0xFF334155);
                    checkTv.setTextColor(0xFF0284C7);
                } else {
                    bg.setColor(active ? 0x24FFFFFF : 0x0FFFFFFF);
                    bg.setStroke(active ? Math.max(1, Math.round(d)) : 0, active ? 0x4D38BDF8 : 0);
                    nameTv.setTextColor(0xFFFFFFFF);
                    descTv.setTextColor(0xFF94A3B8);
                    checkTv.setTextColor(0xFF38BDF8);
                }
            });
            row.setOnClickListener(v -> {
                SharedPreferences.Editor ed = choices.edit();
                LauncherTheme.apply(preset, ed);
                ed.commit();
                themePreset = preset.id;
                gridDensity = preset.gridDensity;
                spotlightEnabled = preset.spotlightEnabled;
                spotlightElements = preset.spotlightElements;
                dockBand = preset.dockBand;
                dockOpacity = preset.dockOpacity;
                dockGlass = preset.dockGlass;
                ambientGlow = preset.ambientGlow;
                showGreeting = preset.showGreeting;
                changed();
                refresh();
                Toast.makeText(this, getString(R.string.theme_preset_applied, getString(preset.nameRes)), Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            });
            root.addView(row);
            if (active || initialFocus == null) initialFocus = row;
        }

        dialog.show();
        if (initialFocus != null) initialFocus.requestFocus();
    }

    private void showWallpaperPicker() {
        File dir = Config.dir(this);
        List<File> images = new java.util.ArrayList<>(WallpaperRotation.images(
                dir == null ? null : new File(dir, "wallpapers")));
        // A theme with a single wallpaper.jpg offers that picture too (Config maps the choice back to it).
        File single = dir == null ? null : new File(dir, Config.WALLPAPER_NAME);
        if (single != null && single.isFile()) images.add(0, single);
        String[] labels = new String[images.size() + 1];
        for (int i = 0; i < images.size(); i++) labels[i] = images.get(i).getName();
        labels[images.size()] = getString(R.string.wallpaper_none);
        String current = choices.getString(Config.WALLPAPER_CHOICE_KEY, null);
        int checked = "none".equals(current) ? images.size()
                : indexOf(images, current);
        new AlertDialog.Builder(this, R.style.Theme_PureBoxDialog)
                .setTitle(R.string.wallpaper_label)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    dialog.dismiss();
                    spotlightEnabled = false;
                    SharedPreferences.Editor ed = choices.edit().putBoolean(Config.SPOTLIGHT_ENABLED_KEY, false);
                    if (which == images.size()) {
                        ed.putString(Config.WALLPAPER_CHOICE_KEY, "none").apply();
                    } else {
                        ed.putString(Config.WALLPAPER_CHOICE_KEY, images.get(which).getName()).apply();
                    }
                    changed();
                    Toast.makeText(this, R.string.wallpaper_applied, Toast.LENGTH_SHORT).show();
                    refresh();
                })
                .setNeutralButton(R.string.wallpaper_theme_default, (dialog, which) -> {
                    spotlightEnabled = false;
                    choices.edit()
                            .putBoolean(Config.SPOTLIGHT_ENABLED_KEY, false)
                            .remove(Config.WALLPAPER_CHOICE_KEY)
                            .apply();
                    changed();
                    refresh();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    /** Off, then every app with a TV entry point by name. Saved at once; it is read on the next boot. */
    private void showOpenOnStartPicker() {
        PackageManager pm = getPackageManager();
        List<String[]> apps = new ArrayList<>();
        Intent tv = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        for (ResolveInfo r : pm.queryIntentActivities(tv, 0)) {
            String pkg = r.activityInfo.packageName;
            if (pkg.equals(getPackageName())) continue;
            boolean seen = false;
            for (String[] a : apps) seen |= a[1].equals(pkg);
            if (!seen) apps.add(new String[]{r.loadLabel(pm).toString(), pkg});
        }
        Collections.sort(apps, (a, b) -> a[0].compareToIgnoreCase(b[0]));
        String[] labels = new String[apps.size() + 1];
        labels[0] = getString(R.string.off);
        String current = choices.getString(OpenOnStart.KEY, "");
        int checked = 0;
        for (int i = 0; i < apps.size(); i++) {
            labels[i + 1] = apps.get(i)[0];
            if (apps.get(i)[1].equals(current)) checked = i + 1;
        }
        new AlertDialog.Builder(this, R.style.Theme_PureBoxDialog)
                .setTitle(R.string.open_on_start_label)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    dialog.dismiss();
                    if (which == 0) choices.edit().remove(OpenOnStart.KEY).apply();
                    else {
                        OpenOnStart.skipThisBoot(this);
                        choices.edit().putString(OpenOnStart.KEY, apps.get(which - 1)[1]).apply();
                    }
                    refresh();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    /** The picked app's name, its package when it is gone, or Off. */
    private String openOnStartLabel() {
        String pkg = choices.getString(OpenOnStart.KEY, "");
        if (pkg.isEmpty()) return getString(R.string.off);
        try {
            PackageManager pm = getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (PackageManager.NameNotFoundException e) {
            return pkg;
        }
    }

    private static int indexOf(List<File> images, String name) {
        if (name == null) return -1;
        for (int i = 0; i < images.size(); i++) {
            if (images.get(i).getName().equals(name)) return i;
        }
        return -1;
    }

    /**
     * A choice was saved. Home rebuilds when it next resumes because the change count moved, whether these
     * settings are left with Back or with the remote's Home button (which cancels the activity result).
     */
    private void changed() {
        setResult(RESULT_OK);
        choices.edit().putLong(Config.SETTINGS_REVISION_KEY,
                choices.getLong(Config.SETTINGS_REVISION_KEY, 0) + 1).apply();
    }

    private void setAdvanced(boolean enabled) {
        advancedEffects = enabled;
        choices.edit().putBoolean("advanced_effects", enabled).apply();
        changed();
        refresh();
    }

    private void showApiKeyDialog(int titleRes, int savedToastRes, String prefKey, String defaultKey, String currentKey) {
        final float d = getResources().getDisplayMetrics().density;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundResource(R.drawable.settings_update_dialog_bg);
        int pad = Math.round(20 * d);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText(titleRes);
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(17f);
        title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        title.setPadding(Math.round(4 * d), 0, Math.round(4 * d), Math.round(4 * d));
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText(R.string.api_key_dialog_hint);
        subtitle.setTextColor(0xFF94A3B8);
        subtitle.setTextSize(11.5f);
        subtitle.setPadding(Math.round(4 * d), 0, Math.round(4 * d), Math.round(14 * d));
        root.addView(subtitle);

        final EditText input = createStyledDialogInput(currentKey, getString(R.string.api_key_not_set),
                android.view.inputmethod.EditorInfo.IME_ACTION_DONE, d);
        root.addView(input, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        final AlertDialog dialog = new AlertDialog.Builder(this, R.style.Theme_PureBoxDialog)
                .setView(root)
                .create();
        anchorDialogTopThird(dialog, d, true);

        final Runnable doSave = () -> {
            String key = input.getText().toString().trim();
            if (key.isEmpty() || defaultKey.equals(key)) {
                choices.edit().remove(prefKey).apply();
            } else {
                choices.edit().putString(prefKey, key).apply();
            }
            changed();
            Toast.makeText(this, savedToastRes, Toast.LENGTH_SHORT).show();
            refresh();
            dialog.dismiss();
        };

        input.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_DONE) {
                doSave.run();
                return true;
            }
            return false;
        });

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(android.view.Gravity.END);
        actions.setPadding(0, Math.round(16 * d), 0, 0);

        TextView btnCancel = createDialogPillButton(getString(android.R.string.cancel), d);
        btnCancel.setOnClickListener(v -> dialog.dismiss());
        LinearLayout.LayoutParams cancelLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cancelLp.setMarginEnd(Math.round(8 * d));
        actions.addView(btnCancel, cancelLp);

        TextView btnReset = createDialogPillButton(getString(R.string.reset), d);
        btnReset.setOnClickListener(v -> {
            choices.edit().remove(prefKey).apply();
            changed();
            Toast.makeText(this, savedToastRes, Toast.LENGTH_SHORT).show();
            refresh();
            dialog.dismiss();
        });
        LinearLayout.LayoutParams resetLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        resetLp.setMarginEnd(Math.round(8 * d));
        actions.addView(btnReset, resetLp);

        TextView btnSave = createDialogPillButton(getString(R.string.save), d);
        btnSave.setOnClickListener(v -> doSave.run());
        actions.addView(btnSave);

        root.addView(actions);
        dialog.show();
        input.requestFocus();
    }

    private void showGreetingNameDialog() {
        final float d = getResources().getDisplayMetrics().density;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundResource(R.drawable.settings_update_dialog_bg);
        int pad = Math.round(20 * d);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText(R.string.greeting_name_label);
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(17f);
        title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        title.setPadding(Math.round(4 * d), 0, Math.round(4 * d), Math.round(4 * d));
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText(R.string.greeting_name_dialog_hint);
        subtitle.setTextColor(0xFF94A3B8);
        subtitle.setTextSize(11.5f);
        subtitle.setPadding(Math.round(4 * d), 0, Math.round(4 * d), Math.round(14 * d));
        root.addView(subtitle);

        final EditText input = createStyledDialogInput(greetingName, getString(R.string.off),
                android.view.inputmethod.EditorInfo.IME_ACTION_DONE, d);
        root.addView(input, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        final AlertDialog dialog = new AlertDialog.Builder(this, R.style.Theme_PureBoxDialog)
                .setView(root)
                .create();
        anchorDialogTopThird(dialog, d, true);

        final Runnable doSave = () -> {
            greetingName = input.getText().toString().trim();
            choices.edit().putString(Config.GREETING_NAME_KEY, greetingName).apply();
            changed();
            refresh();
            dialog.dismiss();
        };

        input.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_DONE) {
                doSave.run();
                return true;
            }
            return false;
        });

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(android.view.Gravity.END);
        actions.setPadding(0, Math.round(16 * d), 0, 0);

        TextView btnCancel = createDialogPillButton(getString(android.R.string.cancel), d);
        btnCancel.setOnClickListener(v -> dialog.dismiss());
        LinearLayout.LayoutParams cancelLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cancelLp.setMarginEnd(Math.round(8 * d));
        actions.addView(btnCancel, cancelLp);

        TextView btnReset = createDialogPillButton(getString(R.string.reset), d);
        btnReset.setOnClickListener(v -> {
            choices.edit().remove(Config.GREETING_NAME_KEY).apply();
            greetingName = Config.load(this).greetingName;
            changed();
            refresh();
            dialog.dismiss();
        });
        LinearLayout.LayoutParams resetLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        resetLp.setMarginEnd(Math.round(8 * d));
        actions.addView(btnReset, resetLp);

        TextView btnSave = createDialogPillButton(getString(R.string.save), d);
        btnSave.setOnClickListener(v -> doSave.run());
        actions.addView(btnSave);

        root.addView(actions);
        dialog.show();
        input.requestFocus();
    }

    private EditText createStyledDialogInput(String value, String hint, int imeAction, float d) {
        final EditText input = new EditText(this);
        input.setText(value == null ? "" : value);
        input.setSelection(input.getText().length());
        input.setHint(hint);
        input.setHintTextColor(0xFF64748B);
        input.setSingleLine(true);
        input.setTextColor(0xFFFFFFFF);
        input.setTextSize(14f);
        input.setImeOptions(imeAction);
        input.setPadding(Math.round(14 * d), Math.round(11 * d), Math.round(14 * d), Math.round(11 * d));
        final android.graphics.drawable.GradientDrawable inputBg = new android.graphics.drawable.GradientDrawable();
        inputBg.setCornerRadius(12 * d);
        inputBg.setColor(0x14FFFFFF);
        inputBg.setStroke(Math.max(1, Math.round(d)), 0x33FFFFFF);
        input.setBackground(inputBg);
        input.setOnFocusChangeListener((v, hasFocus) -> {
            inputBg.setColor(hasFocus ? 0x22FFFFFF : 0x14FFFFFF);
            inputBg.setStroke(Math.max(1, Math.round((hasFocus ? 1.5f : 1f) * d)),
                    hasFocus ? 0xFF38BDF8 : 0x33FFFFFF);
        });
        return input;
    }

    /** Anchors text-input dialogs in the top third of the screen so the TV virtual keyboard never covers them. */
    private void anchorDialogTopThird(AlertDialog dialog, float d, boolean showKeyboard) {
        if (dialog.getWindow() == null) return;
        dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        if (showKeyboard) {
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        }
        WindowManager.LayoutParams lp = dialog.getWindow().getAttributes();
        lp.gravity = android.view.Gravity.TOP | android.view.Gravity.CENTER_HORIZONTAL;
        lp.y = Math.round(28 * d);
        dialog.getWindow().setAttributes(lp);
    }

    private void showWeatherCityDialog() {
        final float d = getResources().getDisplayMetrics().density;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundResource(R.drawable.settings_update_dialog_bg);
        int pad = Math.round(20 * d);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText(R.string.weather_city_label);
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(17f);
        title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        title.setPadding(Math.round(4 * d), 0, Math.round(4 * d), Math.round(4 * d));
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText(R.string.weather_city_summary);
        subtitle.setTextColor(0xFF94A3B8);
        subtitle.setTextSize(11.5f);
        subtitle.setPadding(Math.round(4 * d), 0, Math.round(4 * d), Math.round(14 * d));
        root.addView(subtitle);

        final EditText input = new EditText(this);
        input.setText(weatherCity);
        input.setSelection(input.getText().length());
        input.setHint(R.string.weather_city_auto);
        input.setHintTextColor(0xFF64748B);
        input.setSingleLine(true);
        input.setTextColor(0xFFFFFFFF);
        input.setTextSize(14f);
        input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        input.setPadding(Math.round(14 * d), Math.round(11 * d), Math.round(14 * d), Math.round(11 * d));
        final android.graphics.drawable.GradientDrawable inputBg = new android.graphics.drawable.GradientDrawable();
        inputBg.setCornerRadius(12 * d);
        inputBg.setColor(0x14FFFFFF);
        inputBg.setStroke(Math.max(1, Math.round(d)), 0x33FFFFFF);
        input.setBackground(inputBg);
        input.setOnFocusChangeListener((v, hasFocus) -> {
            inputBg.setColor(hasFocus ? 0x22FFFFFF : 0x14FFFFFF);
            inputBg.setStroke(Math.max(1, Math.round((hasFocus ? 1.5f : 1f) * d)),
                    hasFocus ? 0xFF38BDF8 : 0x33FFFFFF);
        });
        root.addView(input, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        final AlertDialog dialog = new AlertDialog.Builder(this, R.style.Theme_PureBoxDialog)
                .setView(root)
                .create();
        anchorDialogTopThird(dialog, d, true);

        final Runnable doSearch = () -> {
            String query = input.getText().toString().trim();
            dialog.dismiss();
            if (query.isEmpty()) {
                clearWeatherCity();
                return;
            }
            Toast.makeText(this, R.string.weather_city_searching, Toast.LENGTH_SHORT).show();
            WeatherManager.searchCities(this, query, results -> {
                if (isFinishing() || isDestroyed()) return;
                if (results == null || results.isEmpty()) {
                    Toast.makeText(this, R.string.weather_city_not_found, Toast.LENGTH_LONG).show();
                    return;
                }
                showWeatherCityResultsDialog(results);
            });
        };

        input.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
                    || actionId == android.view.inputmethod.EditorInfo.IME_ACTION_DONE) {
                doSearch.run();
                return true;
            }
            return false;
        });

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(android.view.Gravity.END);
        actions.setPadding(0, Math.round(16 * d), 0, 0);

        TextView btnCancel = createDialogPillButton(getString(android.R.string.cancel), d);
        btnCancel.setOnClickListener(v -> dialog.dismiss());
        LinearLayout.LayoutParams cancelLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cancelLp.setMarginEnd(Math.round(8 * d));
        actions.addView(btnCancel, cancelLp);

        TextView btnAuto = createDialogPillButton(getString(R.string.weather_city_auto), d);
        btnAuto.setOnClickListener(v -> {
            clearWeatherCity();
            dialog.dismiss();
        });
        LinearLayout.LayoutParams autoLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        autoLp.setMarginEnd(Math.round(8 * d));
        actions.addView(btnAuto, autoLp);

        TextView btnSearch = createDialogPillButton(getString(R.string.weather_city_search), d);
        btnSearch.setOnClickListener(v -> doSearch.run());
        actions.addView(btnSearch);

        root.addView(actions);
        dialog.show();
        input.requestFocus();
    }

    private void showWeatherCityResultsDialog(List<WeatherManager.CityOption> results) {
        final float d = getResources().getDisplayMetrics().density;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundResource(R.drawable.settings_update_dialog_bg);
        int pad = Math.round(20 * d);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText(R.string.weather_city_pick_title);
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(17f);
        title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        title.setPadding(Math.round(6 * d), 0, Math.round(6 * d), Math.round(12 * d));
        root.addView(title);

        final AlertDialog dialog = new AlertDialog.Builder(this, R.style.Theme_PureBoxDialog)
                .setView(root)
                .create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);

        View initialFocus = null;
        for (final WeatherManager.CityOption option : results) {
            final boolean active = option.savedLabel().equalsIgnoreCase(weatherCity);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.setFocusable(true);
            row.setFocusableInTouchMode(true);
            row.setClickable(true);
            row.setPadding(Math.round(14 * d), Math.round(10 * d), Math.round(14 * d), Math.round(10 * d));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = Math.round(6 * d);
            row.setLayoutParams(rlp);

            final android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
            bg.setCornerRadius(12 * d);
            bg.setColor(active ? 0x24FFFFFF : 0x0FFFFFFF);
            if (active) bg.setStroke(Math.max(1, Math.round(d)), 0x4D38BDF8);
            row.setBackground(bg);

            LinearLayout texts = new LinearLayout(this);
            texts.setOrientation(LinearLayout.VERTICAL);
            texts.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            final TextView nameTv = new TextView(this);
            nameTv.setText(option.name);
            nameTv.setTextColor(0xFFFFFFFF);
            nameTv.setTextSize(13.5f);
            nameTv.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            texts.addView(nameTv);

            StringBuilder region = new StringBuilder();
            if (!option.admin1.isEmpty() && !option.admin1.equalsIgnoreCase(option.name)) {
                region.append(option.admin1);
            }
            if (!option.country.isEmpty()) {
                if (region.length() > 0) region.append(", ");
                region.append(option.country);
            }
            final TextView subTv = new TextView(this);
            subTv.setText(region.length() > 0 ? region.toString() : option.pickerLabel());
            subTv.setTextColor(0xFF94A3B8);
            subTv.setTextSize(11f);
            texts.addView(subTv);
            row.addView(texts);

            final TextView checkTv = new TextView(this);
            checkTv.setText(active ? "✓" : "");
            checkTv.setTextColor(0xFF38BDF8);
            checkTv.setTextSize(15f);
            checkTv.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            checkTv.setPadding(Math.round(10 * d), 0, 0, 0);
            row.addView(checkTv);

            row.setOnFocusChangeListener((v, hasFocus) -> {
                if (hasFocus) {
                    bg.setColor(0xFFFFFFFF);
                    bg.setStroke(0, 0);
                    nameTv.setTextColor(0xFF0F172A);
                    subTv.setTextColor(0xFF334155);
                    checkTv.setTextColor(0xFF0284C7);
                } else {
                    bg.setColor(active ? 0x24FFFFFF : 0x0FFFFFFF);
                    bg.setStroke(active ? Math.max(1, Math.round(d)) : 0, active ? 0x4D38BDF8 : 0);
                    nameTv.setTextColor(0xFFFFFFFF);
                    subTv.setTextColor(0xFF94A3B8);
                    checkTv.setTextColor(0xFF38BDF8);
                }
            });
            row.setOnClickListener(v -> {
                weatherCity = option.savedLabel();
                choices.edit()
                        .putString(Config.WEATHER_CITY_KEY, weatherCity)
                        .putLong(Config.WEATHER_LAT_KEY, Double.doubleToRawLongBits(option.lat))
                        .putLong(Config.WEATHER_LON_KEY, Double.doubleToRawLongBits(option.lon))
                        .apply();
                changed();
                refresh();
                dialog.dismiss();
            });
            listBox.addView(row);
            if (active || initialFocus == null) initialFocus = row;
        }

        scroll.addView(listBox);
        int maxListH = Math.round(Math.min(results.size() * 62, 320) * d);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, maxListH));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(android.view.Gravity.END);
        actions.setPadding(0, Math.round(12 * d), 0, 0);
        TextView btnCancel = createDialogPillButton(getString(android.R.string.cancel), d);
        btnCancel.setOnClickListener(v -> dialog.dismiss());
        actions.addView(btnCancel);
        root.addView(actions);

        dialog.show();
        if (initialFocus != null) initialFocus.requestFocus();
    }

    private void clearWeatherCity() {
        choices.edit()
                .remove(Config.WEATHER_CITY_KEY)
                .remove(Config.WEATHER_LAT_KEY)
                .remove(Config.WEATHER_LON_KEY)
                .apply();
        weatherCity = Config.load(this).weatherCity;
        changed();
        refresh();
    }

    private void refresh() {
        for (int i = 0; i < columnChoices.length; i++) {
            columnChoices[i].setSelected(columns == i + 4);
        }
        for (int i = 0; i < densityChoices.length; i++) {
            densityChoices[i].setSelected(gridDensity == i);
        }
        boolean denseMode = (gridDensity == Config.GRID_DENSITY_DENSE);
        boolean compactMode = (gridDensity == Config.GRID_DENSITY_COMPACT);
        int effectiveElements = Config.effectiveSpotlightElements(gridDensity, spotlightElements);
        for (int i = 0; i < elementsChoices.length; i++) {
            boolean lockedByDensity = (denseMode && i != Config.SPOTLIGHT_ELEMENTS_COVERS_ONLY)
                    || (compactMode && i == Config.SPOTLIGHT_ELEMENTS_FULL);
            boolean disabled = !spotlightEnabled || lockedByDensity;
            elementsChoices[i].setSelected(effectiveElements == i);
            setPillDisabled(elementsChoices[i], disabled);
        }
        if (spotlightElementsDenseHint != null) {
            if (denseMode) {
                spotlightElementsDenseHint.setText(R.string.spotlight_elements_dense_hint);
                spotlightElementsDenseHint.setVisibility(View.VISIBLE);
            } else if (compactMode) {
                spotlightElementsDenseHint.setText(R.string.spotlight_elements_compact_hint);
                spotlightElementsDenseHint.setVisibility(View.VISIBLE);
            } else {
                spotlightElementsDenseHint.setVisibility(View.GONE);
            }
        }
        for (int i = 0; i < dockChoices.length; i++) {
            dockChoices[i].setSelected(dockOpacity == DOCK_OPACITIES[i]);
            setPillDisabled(dockChoices[i], !dockBand);
        }
        for (int i = 0; i < clockChoices.length; i++) {
            clockChoices[i].setSelected(CLOCK_FORMATS[i].equals(clockFormat));
        }
        for (int i = 0; i < idleClockChoices.length; i++) {
            idleClockChoices[i].setSelected(idleClockMinutes == IDLE_CLOCK_MINUTES[i]);
        }
        for (int i = 0; i < clockStyleChoices.length; i++) {
            if (clockStyleChoices[i] != null) clockStyleChoices[i].setSelected(clockStyle == i);
        }
        if (themePresetChoice != null) {
            themePresetChoice.setText(LauncherTheme.byId(themePreset).nameRes);
        }
        setTogglePill(animationsChoice, animations);
        setTogglePill(advancedChoice, advancedEffects);
        setPillDisabled(advancedChoice, !animations);

        String wallpaperCurrent = choices.getString(Config.WALLPAPER_CHOICE_KEY, null);
        wallpaperChoice.setText(spotlightEnabled ? getString(R.string.wallpaper_spotlight_active)
                : "none".equals(wallpaperCurrent) ? getString(R.string.wallpaper_none)
                : wallpaperCurrent != null ? wallpaperCurrent
                : getString(R.string.wallpaper_theme_default));
        wallpaperChoice.setSelected(!spotlightEnabled && wallpaperCurrent != null && !"none".equals(wallpaperCurrent));

        setTogglePill(spotlightEnabledChoice, spotlightEnabled);
        setTogglePill(spotlightWatchNextChoice, spotlightWatchNext);
        setPillDisabled(spotlightWatchNextChoice, !spotlightEnabled);
        updateSpotlightServicesSummary();
        setPillDisabled(spotlightServicesChoice, !spotlightEnabled);
        tmdbApiKeyChoice.setText(formatApiKeyState(SpotlightManager.getTmdbApiKey(this)));
        fanartApiKeyChoice.setText(formatApiKeyState(SpotlightManager.getFanartApiKey(this)));
        tvdbApiKeyChoice.setText(formatApiKeyState(SpotlightManager.getTvdbApiKey(this)));
        setPillDisabled(tmdbApiKeyChoice, !spotlightEnabled);
        setPillDisabled(fanartApiKeyChoice, !spotlightEnabled);
        setPillDisabled(tvdbApiKeyChoice, !spotlightEnabled);

        setTogglePill(dockBandChoice, dockBand);
        setTogglePill(dockGlassChoice, dockGlass);
        setPillDisabled(dockGlassChoice, !dockBand);
        setTogglePill(alwaysShowNamesChoice, alwaysShowNames);
        setTogglePill(showGreetingChoice, showGreeting);
        greetingNameChoice.setText(greetingName.isEmpty() ? getString(R.string.off) : greetingName);
        greetingNameChoice.setSelected(!greetingName.isEmpty());
        setPillDisabled(greetingNameChoice, !showGreeting);
        setTogglePill(showStatsChoice, showStats);
        setTogglePill(showWeatherChoice, showWeather);
        weatherCityChoice.setText(weatherCity.isEmpty() ? getString(R.string.weather_city_auto) : weatherCity);
        weatherCityChoice.setSelected(!weatherCity.isEmpty());
        setPillDisabled(weatherCityChoice, !showWeather);
        setTogglePill(ambientGlowChoice, ambientGlow);
        setTogglePill(appGlowChoice, appGlow);
        setTogglePill(libraryButtonChoice, libraryButton);
        setTogglePill(showLibraryPillChoice, showLibraryPill);
        setTogglePill(settingsGlassBackdropChoice, settingsGlassBackdrop);
        openOnStartChoice.setText(openOnStartLabel());
        followThemeChoice.setSelected(false);
        setPillDisabled(followThemeChoice, !hasOnTvChoices());
    }

    private void setPillDisabled(View pill, boolean disabled) {
        if (pill == null) return;
        pill.setEnabled(!disabled);
        pill.setFocusable(!disabled);
        pill.setFocusableInTouchMode(!disabled);
        pill.setClickable(!disabled);
        pill.setAlpha(disabled ? 0.35f : 1f);
    }

    private void setTogglePill(TvSwitchView toggle, boolean on) {
        if (toggle != null) toggle.setChecked(on);
    }

    private boolean hasOnTvChoices() {
        return choices.contains("columns") || choices.contains(Config.ROWS_BELOW_DOCK_KEY)
                || choices.contains(Config.GRID_DENSITY_KEY)
                || choices.contains(Config.SPOTLIGHT_ELEMENTS_KEY)
                || choices.contains(Config.THEME_PRESET_KEY)
                || choices.contains(Config.SKY_INTENSITY_KEY)
                || choices.contains(Config.CLOCK_STYLE_KEY)
                || choices.contains("animations") || choices.contains("advanced_effects")
                || choices.contains(Config.WALLPAPER_CHOICE_KEY) || choices.contains(Config.DOCK_OPACITY_KEY)
                || choices.contains(Config.CLOCK_FORMAT_KEY) || choices.contains(Config.IDLE_CLOCK_MINUTES_KEY)
                || choices.contains(OpenOnStart.KEY)
                || choices.contains(Config.DOCK_BAND_KEY) || choices.contains(Config.DOCK_GLASS_KEY)
                || choices.contains(Config.ALWAYS_SHOW_NAMES_KEY) || choices.contains(Config.SHOW_GREETING_KEY)
                || choices.contains(Config.GREETING_NAME_KEY) || choices.contains(Config.SHOW_STATS_KEY)
                || choices.contains(Config.SHOW_WEATHER_KEY) || choices.contains(Config.WEATHER_CITY_KEY)
                || choices.contains(Config.SPOTLIGHT_ENABLED_KEY)
                || choices.contains(Config.SPOTLIGHT_SHOW_WATCH_NEXT_KEY)
                || choices.contains(Config.SPOTLIGHT_DISABLED_SERVICES_KEY)
                || choices.contains(Config.AMBIENT_GLOW_KEY) || choices.contains(Config.APP_GLOW_KEY)
                || choices.contains(Config.LIBRARY_BUTTON_KEY) || choices.contains(Config.SHOW_LIBRARY_PILL_KEY)
                || choices.contains(Config.SETTINGS_GLASS_BACKDROP_KEY);
    }

    private void updateSpotlightServicesSummary() {
        if (spotlightServicesChoice == null) return;
        spotlightServicesChoice.removeAllViews();
        float d = getResources().getDisplayMetrics().density;
        java.util.Set<String> disabled = SpotlightManager.getDisabledServices(this);
        List<SpotlightManager.ServiceOption> active = new ArrayList<>();
        for (SpotlightManager.ServiceOption opt : detectedVideoServices) {
            if (!disabled.contains(opt.key)) active.add(opt);
        }
        spotlightServicesChoice.setSelected(false);
        if (active.isEmpty()) {
            TextView none = new TextView(this);
            none.setText(R.string.spotlight_services_none);
            none.setTextColor(0xFF94A3B8);
            none.setTextSize(12f);
            none.setSingleLine(true);
            spotlightServicesChoice.addView(none);
            return;
        }
        int badgeSize = Math.round(19 * d);
        int gap = Math.round(4 * d);
        float radius = 5 * d;
        for (int i = 0; i < active.size(); i++) {
            SpotlightManager.ServiceOption opt = active.get(i);
            TextView badge = new TextView(this);
            badge.setText(SpotlightManager.badgeLetterForService(opt.key, opt.label));
            badge.setTextColor(0xFFFFFFFF);
            badge.setTextSize(10f);
            badge.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            badge.setGravity(android.view.Gravity.CENTER);
            badge.setIncludeFontPadding(false);
            android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
            bg.setCornerRadius(radius);
            bg.setColor(SpotlightManager.badgeColorForService(opt.key));
            badge.setBackground(bg);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(badgeSize, badgeSize);
            if (i > 0) lp.setMarginStart(gap);
            spotlightServicesChoice.addView(badge, lp);
        }
    }

    private void checkForUpdates() {
        if (checkingUpdate) return;
        checkingUpdate = true;
        Toast.makeText(this, R.string.update_checking, Toast.LENGTH_SHORT).show();
        final String currentVer = BuildConfig.VERSION_NAME;
        new Thread(() -> {
            UpdateChecker.ReleaseInfo info = UpdateChecker.fetchLatest(currentVer);
            runOnUiThread(() -> {
                checkingUpdate = false;
                if (isFinishing() || isDestroyed()) return;
                if (info == null) {
                    Toast.makeText(this, R.string.update_check_failed, Toast.LENGTH_LONG).show();
                    return;
                }
                if (info.isNewer) {
                    showStyledUpdateDialog(
                            true,
                            getString(R.string.update_available_title),
                            "PureBoxTV " + UpdateChecker.displayVersion(info.tagName),
                            getString(R.string.update_available_message,
                                    UpdateChecker.displayVersion(info.tagName),
                                    UpdateChecker.displayVersion(currentVer)),
                            info.htmlUrl);
                } else {
                    showStyledUpdateDialog(
                            false,
                            getString(R.string.update_up_to_date_title),
                            "PureBoxTV " + UpdateChecker.displayVersion(currentVer),
                            getString(R.string.update_up_to_date, UpdateChecker.displayVersion(currentVer)),
                            null);
                }
            });
        }, "purebox-update-check").start();
    }

    private void showStyledUpdateDialog(boolean isNewer, String titleText, String subtitleText, String bodyText, final String downloadUrl) {
        float d = getResources().getDisplayMetrics().density;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundResource(R.drawable.settings_update_dialog_bg);
        int pad = Math.round(20 * d);
        box.setPadding(pad, pad, pad, pad);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(android.view.Gravity.CENTER_VERTICAL);

        TextView icon = new TextView(this);
        icon.setText(isNewer ? "↓" : "✓");
        icon.setTextSize(16f);
        icon.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        icon.setGravity(android.view.Gravity.CENTER);
        icon.setTextColor(isNewer ? 0xFF38BDF8 : 0xFF34D399);
        android.graphics.drawable.GradientDrawable circle = new android.graphics.drawable.GradientDrawable();
        circle.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        circle.setColor(isNewer ? 0x330EA5E9 : 0x3310B981);
        icon.setBackground(circle);
        int iconSize = Math.round(36 * d);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(iconSize, iconSize);
        iconLp.setMarginEnd(Math.round(12 * d));
        header.addView(icon, iconLp);

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        TextView titleTv = new TextView(this);
        titleTv.setText(titleText);
        titleTv.setTextColor(0xFFFFFFFF);
        titleTv.setTextSize(15f);
        titleTv.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        titles.addView(titleTv);

        TextView subTv = new TextView(this);
        subTv.setText(subtitleText);
        subTv.setTextColor(isNewer ? 0xFF7DD3FC : 0xFF94A3B8);
        subTv.setTextSize(11.5f);
        titles.addView(subTv);
        header.addView(titles);
        box.addView(header);

        TextView bodyTv = new TextView(this);
        bodyTv.setText(bodyText);
        bodyTv.setTextColor(0xFFCBD5E1);
        bodyTv.setTextSize(12.5f);
        LinearLayout.LayoutParams bodyLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bodyLp.topMargin = Math.round(14 * d);
        bodyLp.bottomMargin = Math.round(18 * d);
        box.addView(bodyTv, bodyLp);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(android.view.Gravity.END);

        final AlertDialog dialog = new AlertDialog.Builder(this, R.style.Theme_PureBoxDialog)
                .setView(box)
                .create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        if (isNewer) {
            TextView btnLater = createDialogPillButton(getString(R.string.update_available_not_now), d);
            btnLater.setOnClickListener(v -> dialog.dismiss());
            LinearLayout.LayoutParams lpLater = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lpLater.setMarginEnd(Math.round(8 * d));
            actions.addView(btnLater, lpLater);

            TextView btnDownload = createDialogPillButton(getString(R.string.update_open_browser), d);
            btnDownload.setOnClickListener(v -> {
                dialog.dismiss();
                open(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(downloadUrl)));
            });
            actions.addView(btnDownload);
            box.addView(actions);
            dialog.show();
            btnDownload.requestFocus();
        } else {
            TextView btnOk = createDialogPillButton(getString(android.R.string.ok), d);
            btnOk.setOnClickListener(v -> dialog.dismiss());
            actions.addView(btnOk);
            box.addView(actions);
            dialog.show();
            btnOk.requestFocus();
        }
    }

    private void showSpotlightServicesDialog() {
        detectedVideoServices = SpotlightManager.detectInstalledVideoServices(this);
        if (detectedVideoServices.isEmpty()) {
            Toast.makeText(this, R.string.spotlight_services_empty, Toast.LENGTH_SHORT).show();
            return;
        }
        final java.util.Set<String> disabled = SpotlightManager.getDisabledServices(this);
        final boolean[] checked = new boolean[detectedVideoServices.size()];
        for (int i = 0; i < detectedVideoServices.size(); i++) {
            checked[i] = !disabled.contains(detectedVideoServices.get(i).key);
        }

        final float d = getResources().getDisplayMetrics().density;
        final int padH = Math.round(14 * d);
        final int padV = Math.round(10 * d);

        android.widget.LinearLayout root = new android.widget.LinearLayout(this);
        root.setOrientation(android.widget.LinearLayout.VERTICAL);
        root.setBackgroundResource(R.drawable.settings_update_dialog_bg);
        int pad = Math.round(20 * d);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText(R.string.spotlight_services_title);
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(17f);
        title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        title.setPadding(Math.round(6 * d), 0, Math.round(6 * d), Math.round(12 * d));
        root.addView(title);

        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        android.widget.LinearLayout.LayoutParams scrollLp = new android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        android.widget.LinearLayout listBox = new android.widget.LinearLayout(this);
        listBox.setOrientation(android.widget.LinearLayout.VERTICAL);

        final Runnable[] styleRow = new Runnable[detectedVideoServices.size()];
        final android.widget.LinearLayout[] rows = new android.widget.LinearLayout[detectedVideoServices.size()];
        final int badgeSize = Math.round(24 * d);

        for (int i = 0; i < detectedVideoServices.size(); i++) {
            final int idx = i;
            SpotlightManager.ServiceOption opt = detectedVideoServices.get(i);

            android.widget.LinearLayout row = new android.widget.LinearLayout(this);
            row.setOrientation(android.widget.LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.setFocusable(true);
            row.setFocusableInTouchMode(true);
            row.setClickable(true);
            row.setPadding(padH, padV, padH, padV);
            android.widget.LinearLayout.LayoutParams rowLp = new android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
            rowLp.bottomMargin = Math.round(6 * d);
            row.setLayoutParams(rowLp);

            final android.graphics.drawable.GradientDrawable rowBg = new android.graphics.drawable.GradientDrawable();
            rowBg.setCornerRadius(12 * d);
            row.setBackground(rowBg);

            // Colored service mini-badge on the left
            TextView iconBadge = new TextView(this);
            iconBadge.setText(SpotlightManager.badgeLetterForService(opt.key, opt.label));
            iconBadge.setTextColor(0xFFFFFFFF);
            iconBadge.setTextSize(11.5f);
            iconBadge.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            iconBadge.setGravity(android.view.Gravity.CENTER);
            iconBadge.setIncludeFontPadding(false);
            android.graphics.drawable.GradientDrawable iconBg = new android.graphics.drawable.GradientDrawable();
            iconBg.setCornerRadius(6 * d);
            iconBg.setColor(SpotlightManager.badgeColorForService(opt.key));
            iconBadge.setBackground(iconBg);
            LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(badgeSize, badgeSize);
            iconLp.setMarginEnd(Math.round(12 * d));
            row.addView(iconBadge, iconLp);

            final TextView nameTv = new TextView(this);
            nameTv.setText(opt.label);
            nameTv.setTextSize(13.5f);
            nameTv.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            nameTv.setLayoutParams(new android.widget.LinearLayout.LayoutParams(
                    0, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(nameTv);

            final TextView stateTv = new TextView(this);
            stateTv.setTextSize(11.5f);
            stateTv.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            stateTv.setPadding(Math.round(11 * d), Math.round(4 * d), Math.round(11 * d), Math.round(4 * d));
            final android.graphics.drawable.GradientDrawable stateBg = new android.graphics.drawable.GradientDrawable();
            stateBg.setCornerRadius(100 * d);
            stateTv.setBackground(stateBg);
            row.addView(stateTv);

            styleRow[i] = () -> {
                boolean focused = row.hasFocus();
                boolean on = checked[idx];
                iconBadge.setAlpha(on ? 1f : 0.45f);
                if (focused) {
                    rowBg.setColor(0xFFFFFFFF);
                    rowBg.setStroke(0, 0);
                    nameTv.setTextColor(0xFF0F172A);
                    stateTv.setText(on ? R.string.on : R.string.off);
                    stateBg.setColor(on ? 0xFF0F172A : 0x1F0F172A);
                    stateTv.setTextColor(on ? 0xFFFFFFFF : 0xFF475569);
                } else {
                    rowBg.setColor(on ? 0x1EFFFFFF : 0x0DFFFFFF);
                    rowBg.setStroke(on ? Math.max(1, Math.round(d)) : 0, on ? 0x4038BDF8 : 0);
                    nameTv.setTextColor(on ? 0xFFFFFFFF : 0xFF94A3B8);
                    stateTv.setText(on ? R.string.on : R.string.off);
                    stateBg.setColor(on ? 0x2E38BDF8 : 0x14FFFFFF);
                    stateTv.setTextColor(on ? 0xFF7DD3FC : 0xFF94A3B8);
                }
            };
            styleRow[i].run();

            row.setOnFocusChangeListener((v, hasFocus) -> styleRow[idx].run());
            row.setOnClickListener(v -> {
                checked[idx] = !checked[idx];
                styleRow[idx].run();
            });
            rows[i] = row;
            listBox.addView(row);
        }

        scroll.addView(listBox);
        int maxListH = Math.round(Math.min(detectedVideoServices.size() * 52, 320) * d);
        scrollLp.height = maxListH;
        scrollLp.weight = 0f;
        root.addView(scroll, scrollLp);

        android.widget.LinearLayout actions = new android.widget.LinearLayout(this);
        actions.setOrientation(android.widget.LinearLayout.HORIZONTAL);
        actions.setGravity(android.view.Gravity.END);
        actions.setPadding(0, Math.round(14 * d), 0, 0);

        final AlertDialog dialog = new AlertDialog.Builder(this, R.style.Theme_PureBoxDialog)
                .setView(root)
                .create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        TextView btnCancel = createDialogPillButton(getString(android.R.string.cancel), d);
        btnCancel.setOnClickListener(v -> dialog.dismiss());
        android.widget.LinearLayout.LayoutParams cancelLp = new android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
        cancelLp.setMarginEnd(Math.round(8 * d));
        actions.addView(btnCancel, cancelLp);

        TextView btnSave = createDialogPillButton(getString(R.string.save), d);
        btnSave.setOnClickListener(v -> {
            java.util.Set<String> newDisabled = new java.util.HashSet<>();
            for (int i = 0; i < detectedVideoServices.size(); i++) {
                if (!checked[i]) newDisabled.add(detectedVideoServices.get(i).key);
            }
            choices.edit().putStringSet(Config.SPOTLIGHT_DISABLED_SERVICES_KEY, newDisabled).apply();
            changed();
            refresh();
            dialog.dismiss();
        });
        actions.addView(btnSave);
        root.addView(actions);

        dialog.show();
        if (rows.length > 0) rows[0].requestFocus();
    }

    private void applySettingsGlassBackdrop() {
        if (settingsGlassBgImage == null || settingsGlassScrim == null || settingsMainLayout == null) return;
        if (!settingsGlassBackdrop) {
            settingsGlassBgImage.setVisibility(View.GONE);
            settingsGlassScrim.setVisibility(View.GONE);
            settingsMainLayout.setBackgroundResource(R.drawable.settings_screen_bg);
            return;
        }
        if (cachedGlassBitmap == null || cachedGlassBitmap.isRecycled()) {
            android.graphics.Bitmap src = liveBackdropSource == null ? null : liveBackdropSource.get();
            if (src != null && !src.isRecycled()) {
                cachedGlassBitmap = createFrostedGlassBitmap(src);
            }
        }
        if (cachedGlassBitmap != null && !cachedGlassBitmap.isRecycled()) {
            settingsGlassBgImage.setImageBitmap(cachedGlassBitmap);
            settingsGlassBgImage.setVisibility(View.VISIBLE);
            settingsGlassScrim.setVisibility(View.VISIBLE);
            settingsMainLayout.setBackgroundColor(Color.TRANSPARENT);
        } else {
            settingsGlassBgImage.setVisibility(View.GONE);
            settingsGlassScrim.setVisibility(View.GONE);
            settingsMainLayout.setBackgroundResource(R.drawable.settings_screen_bg);
        }
    }

    /** Creates a lightweight 160x90 frosted-glass blurred copy (~57 KB RAM, ~2ms CPU) safe for HARDWARE bitmaps. */
    private static android.graphics.Bitmap createFrostedGlassBitmap(android.graphics.Bitmap src) {
        android.graphics.Bitmap soft = null;
        try {
            android.graphics.Bitmap working = src;
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O
                    && src.getConfig() == android.graphics.Bitmap.Config.HARDWARE) {
                soft = src.copy(android.graphics.Bitmap.Config.ARGB_8888, false);
                working = soft;
            }
            if (working == null || working.isRecycled()) return null;
            final int w = 160;
            final int h = 90;
            android.graphics.Bitmap scaled = android.graphics.Bitmap.createScaledBitmap(working, w, h, true);
            android.graphics.Bitmap out = scaled.getConfig() == android.graphics.Bitmap.Config.ARGB_8888 && scaled.isMutable()
                    ? scaled
                    : scaled.copy(android.graphics.Bitmap.Config.ARGB_8888, true);
            if (out != scaled && scaled != working) scaled.recycle();
            fastBoxBlur(out, 4);
            fastBoxBlur(out, 3);
            fastBoxBlur(out, 2);
            return out;
        } catch (Throwable ignored) {
            return null;
        } finally {
            if (soft != null && !soft.isRecycled()) soft.recycle();
        }
    }

    private static void fastBoxBlur(android.graphics.Bitmap bmp, int radius) {
        if (bmp == null || radius < 1) return;
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        int[] pix = new int[w * h];
        int[] tmp = new int[w * h];
        bmp.getPixels(pix, 0, w, 0, 0, w, h);
        int div = radius * 2 + 1;
        // Horizontal pass
        for (int y = 0; y < h; y++) {
            int row = y * w;
            int rSum = 0, gSum = 0, bSum = 0;
            for (int i = -radius; i <= radius; i++) {
                int c = pix[row + Math.max(0, Math.min(w - 1, i))];
                rSum += (c >> 16) & 0xFF;
                gSum += (c >> 8) & 0xFF;
                bSum += c & 0xFF;
            }
            for (int x = 0; x < w; x++) {
                tmp[row + x] = 0xFF000000 | ((rSum / div) << 16) | ((gSum / div) << 8) | (bSum / div);
                int addC = pix[row + Math.min(w - 1, x + radius + 1)];
                int subC = pix[row + Math.max(0, x - radius)];
                rSum += ((addC >> 16) & 0xFF) - ((subC >> 16) & 0xFF);
                gSum += ((addC >> 8) & 0xFF) - ((subC >> 8) & 0xFF);
                bSum += (addC & 0xFF) - (subC & 0xFF);
            }
        }
        // Vertical pass
        for (int x = 0; x < w; x++) {
            int rSum = 0, gSum = 0, bSum = 0;
            for (int i = -radius; i <= radius; i++) {
                int c = tmp[Math.max(0, Math.min(h - 1, i)) * w + x];
                rSum += (c >> 16) & 0xFF;
                gSum += (c >> 8) & 0xFF;
                bSum += c & 0xFF;
            }
            for (int y = 0; y < h; y++) {
                pix[y * w + x] = 0xFF000000 | ((rSum / div) << 16) | ((gSum / div) << 8) | (bSum / div);
                int addC = tmp[Math.min(h - 1, y + radius + 1) * w + x];
                int subC = tmp[Math.max(0, y - radius) * w + x];
                rSum += ((addC >> 16) & 0xFF) - ((subC >> 16) & 0xFF);
                gSum += ((addC >> 8) & 0xFF) - ((subC >> 8) & 0xFF);
                bSum += (addC & 0xFF) - (subC & 0xFF);
            }
        }
        bmp.setPixels(pix, 0, w, 0, 0, w, h);
    }

    private TextView createDialogPillButton(String text, float d) {
        TextView btn = new TextView(this);
        btn.setText(text);
        btn.setTextSize(14);
        btn.setFocusable(true);
        btn.setFocusableInTouchMode(true);
        btn.setClickable(true);
        btn.setPadding(Math.round(20 * d), Math.round(10 * d), Math.round(20 * d), Math.round(10 * d));
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setCornerRadius(100 * d);
        bg.setColor(0x22FFFFFF);
        btn.setBackground(bg);
        btn.setTextColor(0xFFFFFFFF);
        btn.setOnFocusChangeListener((v, hasFocus) -> {
            bg.setColor(hasFocus ? 0xFFFFFFFF : 0x22FFFFFF);
            btn.setTextColor(hasFocus ? 0xFF111111 : 0xFFFFFFFF);
        });
        return btn;
    }

    private String formatApiKeyState(String key) {
        if (key == null || key.isEmpty()) return getString(R.string.api_key_not_set);
        if (key.length() <= 4) return "••••";
        return "••••••••" + key.substring(key.length() - 4);
    }

    @Override
    protected void onDestroy() {
        if (settingsGlassBgImage != null) settingsGlassBgImage.setImageDrawable(null);
        if (cachedGlassBitmap != null && !cachedGlassBitmap.isRecycled()) {
            cachedGlassBitmap.recycle();
        }
        cachedGlassBitmap = null;
        super.onDestroy();
    }

    private void open(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException | SecurityException e) {
            Toast.makeText(this, R.string.not_available, Toast.LENGTH_LONG).show();
        }
    }
}
