package dev.senatorhaa.extension.clock.weather;

import java.util.Locale;

/** A place, rounded to 2 decimals (about 1 km) for the request and the cache key. */
public final class Coordinate {
    public final double latitude;
    public final double longitude;

    public Coordinate(double latitude, double longitude) {
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public String latitudeText() {
        return String.format(Locale.ROOT, "%.2f", latitude);
    }

    public String longitudeText() {
        return String.format(Locale.ROOT, "%.2f", longitude);
    }

    public String key() {
        return latitudeText() + "," + longitudeText();
    }
}
