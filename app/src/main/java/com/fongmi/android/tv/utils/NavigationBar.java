package com.fongmi.android.tv.utils;

import android.app.Activity;
import android.graphics.Color;
import android.os.Build;
import android.view.Window;
import android.view.WindowManager;

import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.fongmi.android.tv.theme.ThemeController;

/**
 * Bottom system navigation bar policy: never immersive.
 *
 * <p>The bar always uses the current theme's opaque surface colour and stays visible,
 * so app content cannot show through it and fullscreen playback no longer hides it.
 * Only the status bar may still be hidden for a fullscreen player.
 */
public final class NavigationBar {

    private NavigationBar() {
    }

    /** Current theme surface colour, forced to be fully opaque. */
    public static int color() {
        int surface = ThemeController.current().colorSurface();
        return Color.rgb(Color.red(surface), Color.green(surface), Color.blue(surface));
    }

    /** Apply the opaque theme colour and make sure the bar is shown. */
    public static void apply(Activity activity) {
        Window window = activity == null ? null : activity.getWindow();
        if (window == null) return;
        window.setNavigationBarColor(color());
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.setNavigationBarContrastEnforced(false);
        WindowCompat.getInsetsController(window, window.getDecorView())
                .show(WindowInsetsCompat.Type.navigationBars());
        setLightIcons(activity);
    }

    /** Hide only the status bar; the bottom navigation bar stays visible and opaque. */
    public static void hideStatusBarOnly(Activity activity) {
        Window window = activity == null ? null : activity.getWindow();
        if (window == null) return;
        WindowCompat.getInsetsController(window, window.getDecorView())
                .hide(WindowInsetsCompat.Type.statusBars());
        window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        apply(activity);
    }

    private static void setLightIcons(Activity activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        WindowCompat.getInsetsController(activity.getWindow(), activity.getWindow().getDecorView())
                .setAppearanceLightNavigationBars(!ThemeController.isNight(activity));
    }
}
