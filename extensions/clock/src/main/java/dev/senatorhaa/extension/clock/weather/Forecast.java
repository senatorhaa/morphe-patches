package dev.senatorhaa.extension.clock.weather;

/** Today's weather for one place, in Celsius. Times are Unix seconds, null when the sun does not rise or set that day. */
public final class Forecast {
    public final float temperature;
    public final int weatherCode;
    public final float high;
    public final float low;
    public final Long sunriseEpochSeconds;
    public final Long sunsetEpochSeconds;
    public final int utcOffsetSeconds;

    public Forecast(float temperature, int weatherCode, float high, float low,
            Long sunriseEpochSeconds, Long sunsetEpochSeconds, int utcOffsetSeconds) {
        this.temperature = temperature;
        this.weatherCode = weatherCode;
        this.high = high;
        this.low = low;
        this.sunriseEpochSeconds = sunriseEpochSeconds;
        this.sunsetEpochSeconds = sunsetEpochSeconds;
        this.utcOffsetSeconds = utcOffsetSeconds;
    }
}
