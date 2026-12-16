package dev.senatorhaa.extension.clock.weather;

import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import org.junit.Test;

public class ForecastCacheTest {
    private static final long MINUTE = 60_000L;
    private final Forecast forecast = new Forecast(3.4f, "SCATTERED_SHOWERS", 5.1f, -0.7f, 1765869120L, 1765897380L, 3600);

    @Test
    public void keepsAForecastForUnderThirtyMinutes() {
        ForecastCache cache = new ForecastCache();
        cache.put("52.52,13.41", forecast, 1_000L);
        assertSame(forecast, cache.get("52.52,13.41", 1_000L + 29 * MINUTE));
    }

    @Test
    public void dropsAForecastAfterThirtyMinutes() {
        ForecastCache cache = new ForecastCache();
        cache.put("52.52,13.41", forecast, 1_000L);
        assertNull(cache.get("52.52,13.41", 1_000L + 30 * MINUTE));
    }

    @Test
    public void unknownPlaceIsNull() {
        assertNull(new ForecastCache().get("0.00,0.00", 0L));
    }

    @Test
    public void clockGoingBackwardsDropsTheForecast() {
        ForecastCache cache = new ForecastCache();
        cache.put("52.52,13.41", forecast, 10 * MINUTE);
        assertNull(cache.get("52.52,13.41", 5 * MINUTE));
    }
}
