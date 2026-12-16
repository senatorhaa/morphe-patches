package dev.senatorhaa.extension.clock.weather;

/** Today's weather for one place, in Celsius. Times are Unix seconds, null when the sun does not rise or set that day. */
public final class Forecast {
    public final float temperature;
    /** A name of the Clock's weather condition enum. */
    public final String condition;
    public final float high;
    public final float low;
    public final Long sunriseEpochSeconds;
    public final Long sunsetEpochSeconds;
    public final int utcOffsetSeconds;

    public Forecast(float temperature, String condition, float high, float low,
            Long sunriseEpochSeconds, Long sunsetEpochSeconds, int utcOffsetSeconds) {
        this.temperature = temperature;
        this.condition = condition;
        this.high = high;
        this.low = low;
        this.sunriseEpochSeconds = sunriseEpochSeconds;
        this.sunsetEpochSeconds = sunsetEpochSeconds;
        this.utcOffsetSeconds = utcOffsetSeconds;
    }
}
