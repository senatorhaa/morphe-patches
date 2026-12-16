package dev.senatorhaa.extension.clock.weather;

import android.content.Context;

/** The in-app switch. The patch adds it to the Clock's settings screen with this key, default on. */
public final class Settings {
    public static final String KEY = "unclock_open_meteo_weather";

    private Settings() {}

    public static boolean isEnabled(Context context) {
        if (context == null) return true;
        // The app is directBootAware and the Clock writes only device protected preferences. The credential
        // protected storage throws before the first unlock.
        return context.createDeviceProtectedStorageContext()
                .getSharedPreferences(context.getPackageName() + "_preferences", Context.MODE_PRIVATE)
                .getBoolean(KEY, true);
    }
}
