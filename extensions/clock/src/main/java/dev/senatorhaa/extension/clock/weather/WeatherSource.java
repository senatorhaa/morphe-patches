package dev.senatorhaa.extension.clock.weather;

import java.util.Collection;
import java.util.Map;

/** A weather provider. */
interface WeatherSource {
    /** Forecasts by Coordinate.key(). Places the source cannot serve are left out. */
    Map<String, Forecast> fetch(Collection<Coordinate> places) throws Exception;

    /** The name shown in the app's attribution row. */
    String attribution();
}
