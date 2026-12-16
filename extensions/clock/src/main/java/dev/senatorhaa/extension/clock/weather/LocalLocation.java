package dev.senatorhaa.extension.clock.weather;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;

/** The device's approximate location. Never waits for a new fix. */
final class LocalLocation {
    private LocalLocation() {}

    static boolean isPermitted(Context context) {
        return context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    /** The newest last known location of any provider, or null. The patch adds the permission to the Clock's manifest. */
    @SuppressLint("MissingPermission")
    static Coordinate lastKnown(Context context) {
        if (!isPermitted(context)) return null;
        LocationManager manager = context.getSystemService(LocationManager.class);
        if (manager == null) return null;
        Location best = null;
        for (String provider : manager.getProviders(false)) {
            Location location;
            try {
                location = manager.getLastKnownLocation(provider);
            } catch (SecurityException | IllegalArgumentException e) {
                continue;
            }
            if (location != null
                    && (best == null || location.getElapsedRealtimeNanos() > best.getElapsedRealtimeNanos())) {
                best = location;
            }
        }
        return best == null ? null : new Coordinate(best.getLatitude(), best.getLongitude());
    }
}
