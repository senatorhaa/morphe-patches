package dev.senatorhaa.patches.clock.weather

import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.util.smali.ExternalLabel

/** Hook 1: the loader returns Open-Meteo weather, or runs the stock code when the hook returns null. */
internal fun hookWeatherLoader() {
    val method = WeatherLoaderFingerprint.method
    // The loader is a virtual method with many registers, so p0 needs the range form.
    method.addInstructionsWithLabels(
        0,
        """
            invoke-static/range { p0 .. p0 }, $HOOKS->loadWeather(Ljava/lang/Object;)Ljava/lang/Object;
            move-result-object v0
            if-eqz v0, :stock
            return-object v0
        """,
        ExternalLabel("stock", method.getInstruction(0)),
    )
}
