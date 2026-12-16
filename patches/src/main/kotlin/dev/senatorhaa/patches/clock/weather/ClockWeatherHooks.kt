package dev.senatorhaa.patches.clock.weather

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.util.getReference
import app.morphe.patcher.util.smali.ExternalLabel
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.StringReference
import com.android.tools.smali.dexlib2.iface.reference.TypeReference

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

/** Hook 2: the Google Weather check returns true while the in-app switch is on. */
internal fun hookWeatherAppCheck() {
    val method = WeatherAppCheckFingerprint.method
    method.addInstructionsWithLabels(
        0,
        """
            invoke-static/range { p0 .. p0 }, $HOOKS->isWeatherAppAvailable(Landroid/content/Context;)Z
            move-result v0
            if-eqz v0, :stock
            return v0
        """,
        ExternalLabel("stock", method.getInstruction(0)),
    )
}

/** Hook 3: the state passed to the WeatherSet constructor goes through WeatherHooks.weatherState. */
internal fun hookWeatherState(model: WeatherModel) {
    val method = WeatherStateFingerprint.method
    if (method.returnType != model.setClass) {
        throw PatchException("The weather state method returns ${method.returnType}, expected ${model.setClass}")
    }
    val instructions = method.implementation!!.instructions.toList()
    val index = instructions.indexOfFirst { insn ->
        insn.opcode == Opcode.INVOKE_DIRECT &&
            insn.getReference<MethodReference>()?.let { it.definingClass == model.setClass && it.name == "<init>" } == true
    }
    if (index < 0) throw PatchException("No WeatherSet constructor call in the weather state method")
    val register = (instructions[index] as? FiveRegisterInstruction)?.registerD
        ?: throw PatchException("Unexpected WeatherSet constructor call in the weather state method")
    // Inserted right before the constructor call, after new-instance, so no branch skips it.
    method.addInstructions(
        index,
        """
            invoke-static/range { v$register .. v$register }, $HOOKS->weatherState(I)I
            move-result v$register
        """,
    )
}

/**
 * Before the app checks whether it may use the newer Google Weather API, jump to the loader the patch hooks.
 * Pixels ship Google Weather, so without this a server flag can pick a path the patch does not cover.
 */
internal fun hookLegacyLoader(model: WeatherModel) {
    val method = WeatherLoadStartFingerprint.method
    val instructions = method.implementation!!.instructions.toList()
    val versionCheck = instructions.indexOfFirst {
        it.getReference<StringReference>()?.string == "com.google.android.apps.weather"
    }
    val legacyStart = instructions.indexOfFirst {
        it.opcode == Opcode.NEW_INSTANCE && it.getReference<TypeReference>()?.type == model.loaderClass
    }
    if (versionCheck < 0 || legacyStart < versionCheck) {
        throw PatchException("Unexpected weather load start: version check at $versionCheck, loader at $legacyStart")
    }
    // The const-string overwrites this register next, so it is free here.
    val register = (instructions[versionCheck] as OneRegisterInstruction).registerA
    method.addInstructionsWithLabels(
        versionCheck,
        """
            invoke-static {}, $HOOKS->useLegacyLoader()Z
            move-result v$register
            if-nez v$register, :legacy
        """,
        ExternalLabel("legacy", method.getInstruction(legacyStart)),
    )
}

/** The weather promo and error taps open the location request instead of Google Weather. */
internal fun hookOptInIntent() {
    val method = WeatherOptInIntentFingerprint.method
    method.addInstructionsWithLabels(
        0,
        """
            invoke-static/range { p0 .. p0 }, $HOOKS->optInIntent(Ljava/lang/String;)Landroid/content/Intent;
            move-result-object v0
            if-eqz v0, :stock
            return-object v0
        """,
        ExternalLabel("stock", method.getInstruction(0)),
    )
}
