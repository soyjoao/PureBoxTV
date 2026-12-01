package com.gathin.tvhome;

import android.service.dreams.DreamService;

/**
 * Screensaver: the launcher's thin clock and date on black, over a slow ambient glow (ClockScene).
 * No network, no images: cheap enough for a 1 GB TV.
 */
public class ClockDream extends DreamService {

    private ClockScene scene;
    private FloatingClockView floatingClock;

    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(LauncherLocale.wrap(base));   // the theme's locale, as ClockActivity
    }

    @Override
    public void onAttachedToWindow() {
        super.onAttachedToWindow();
        setInteractive(false);   // any key wakes the TV back to where it was
        setFullscreen(true);
        setScreenBright(false);
        Config cfg = Config.load(this);
        if (Config.clockStyle(this) == Config.CLOCK_STYLE_FLOATING) {
            floatingClock = new FloatingClockView(this);
            floatingClock.setClockFormat(cfg.clockFormat);
            setContentView(floatingClock);
        } else {
            setContentView(R.layout.dream_clock);
            ClockFormat.apply(getWindow().getDecorView(), cfg.clockFormat);
            scene = new ClockScene(getWindow().getDecorView());
            scene.useHomeWallpaper(this);
        }
    }

    @Override
    public void onDreamingStarted() {
        super.onDreamingStarted();
        if (floatingClock != null) floatingClock.start();
        if (scene != null) scene.start();
    }

    @Override
    public void onDreamingStopped() {
        if (floatingClock != null) floatingClock.stop();
        if (scene != null) scene.stop();
        super.onDreamingStopped();
    }

    @Override
    public void onDetachedFromWindow() {
        if (floatingClock != null) floatingClock.stop();
        if (scene != null) scene.stop();
        super.onDetachedFromWindow();
    }
}
