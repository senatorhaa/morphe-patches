package dev.senatorhaa.extension.clock.weather;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class WeatherHooksTest {
    @Test
    public void loadWeatherFallsBackToStockWhenTheBridgeFails() {
        // Unpatched, every WeatherBridge method throws, like a bridge that does not fit the app.
        assertNull(WeatherHooks.loadWeather(new Object()));
    }

    @Test
    public void missingOrOldWeatherAppStatesBecomeEnabled() {
        assertEquals(WeatherHooks.STATE_ENABLED, WeatherHooks.weatherState(WeatherHooks.STATE_WEATHER_APP_NOT_AVAILABLE));
        assertEquals(WeatherHooks.STATE_ENABLED, WeatherHooks.weatherState(WeatherHooks.STATE_WEATHER_APP_TOO_OLD));
    }

    @Test
    public void otherWeatherStatesStay() {
        for (int state : new int[] {1, 2, 3, 6}) {
            assertEquals(state, WeatherHooks.weatherState(state));
        }
    }

    @Test
    public void emptyOrBlankKeyUsesOpenMeteo() {
        for (String key : new String[] {null, "", "   "}) {
            assertEquals("Open-Meteo.com", WeatherHooks.chooseSource(key).attribution());
        }
    }

    @Test
    public void aKeyUsesOpenWeatherMap() {
        assertEquals("OpenWeatherMap.org", WeatherHooks.chooseSource("abc123").attribution());
    }

    @Test
    public void legacyLoaderIsUsedWhileSwitchedOn() {
        assertTrue(WeatherHooks.useLegacyLoader());
    }

    @Test
    public void unreadableSwitchReadsAsOff() {
        // With return-default stubs, a Context that gives no device protected storage makes Settings throw.
        android.content.Context context = new android.content.ContextWrapper(null);
        assertFalse(WeatherHooks.enabled(context));
    }
}
