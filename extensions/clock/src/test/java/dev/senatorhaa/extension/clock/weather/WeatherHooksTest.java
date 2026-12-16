package dev.senatorhaa.extension.clock.weather;

import static org.junit.Assert.assertNull;

import org.junit.Test;

public class WeatherHooksTest {
    @Test
    public void loadWeatherFallsBackToStockWhenTheBridgeFails() {
        // Unpatched, every WeatherBridge method throws, like a bridge that does not fit the app.
        assertNull(WeatherHooks.loadWeather(new Object()));
    }
}
