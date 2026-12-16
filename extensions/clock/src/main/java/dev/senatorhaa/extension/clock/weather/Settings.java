package dev.senatorhaa.extension.clock.weather;

import android.content.Context;
import android.content.SharedPreferences;

/** The in-app switch. The patch adds it to the Clock's settings screen with this key, default on. */
public final class Settings {
    public static final String KEY = "unclock_open_meteo_weather";

    private Settings() {}

    public static boolean isEnabled(Context context) {
        if (context == null) return true;
        String name = context.getPackageName() + "_preferences";
        // The Clock keeps its preferences in device protected storage; fall back to the default storage.
        SharedPreferences deviceProtected = context.createDeviceProtectedStorageContext()
                .getSharedPreferences(name, Context.MODE_PRIVATE);
        if (deviceProtected.contains(KEY)) return deviceProtected.getBoolean(KEY, true);
        return context.getSharedPreferences(name, Context.MODE_PRIVATE).getBoolean(KEY, true);
    }
}
