package dev.senatorhaa.patches.clock.telemetry

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.util.getReference
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.ClassDef
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import dev.senatorhaa.patches.shared.Constants.COMPATIBILITY_CLOCK_PHONE
import java.util.logging.Logger

private const val STATUS = "Lcom/google/android/gms/common/api/Status;"

private fun MethodReference.smali() = "$definingClass->$name(${parameterTypes.joinToString("")})$returnType"
private fun FieldReference.smali() = "$definingClass->$name:$type"

private fun Method.calls() = implementation?.instructions?.mapNotNull { it.getReference<MethodReference>() } ?: emptyList()

private fun Method.parameters() = parameterTypes.map { it.toString() }
private fun MethodReference.parameters() = parameterTypes.map { it.toString() }

private fun MethodReference.isCallTo(method: Method) =
    name == method.name && returnType == method.returnType && parameters() == method.parameters()

private fun Method.sameSignature(other: Method) =
    name == other.name && returnType == other.returnType && parameters() == other.parameters()

private fun mutableMethod(classDef: ClassDef, method: Method) =
    mutableClassDefBy(classDef).methods.first { it.sameSignature(method) }

/** Every Clearcut log returns a finished Task with a success Status and never reaches Play services. */
private fun skipClearcutLogging() {
    val funnel = ClearcutLogFunnelFingerprint.method
    // The same class answers an empty log-loss batch with Tasks.forResult(Status.RESULT_SUCCESS); reuse that pair.
    val result = ClearcutLogFunnelFingerprint.originalClassDef.methods.firstNotNullOfOrNull { method ->
        val instructions = method.implementation?.instructions?.toList() ?: return@firstNotNullOfOrNull null
        instructions.zipWithNext().firstNotNullOfOrNull { (first, second) ->
            val status = first.takeIf { it.opcode == Opcode.SGET_OBJECT }?.getReference<FieldReference>()
            val forResult = second.takeIf { it.opcode == Opcode.INVOKE_STATIC }?.getReference<MethodReference>()
            if (status?.type == STATUS && forResult?.parameters() == listOf("Ljava/lang/Object;") &&
                forResult.returnType == funnel.returnType
            ) status to forResult else null
        }
    } ?: throw PatchException("No Status success result next to the Clearcut log funnel")
    val (status, forResult) = result
    funnel.addInstructions(
        0,
        """
            sget-object v0, ${status.smali()}
            invoke-static { v0 }, ${forResult.smali()}
            move-result-object v0
            return-object v0
        """,
    )
}

/** The app's event tracker drops each event before it builds a log or asks Play services about usage reporting. */
private fun skipAppEvents() {
    val tracker = ClearcutEventTrackerFingerprint.originalClassDef
    // Each logXxxEvent method builds a proto and hands it to one sink method in the same class.
    val sinks = tracker.methods.filter { it.returnType == "V" && it.parameters().singleOrNull()?.startsWith("L") == true }
    val callers = tracker.methods.flatMap { it.calls() }.filter { it.definingClass == tracker.type }
    val sink = sinks.maxByOrNull { sink -> callers.count { it.isCallTo(sink) } }
        ?: throw PatchException("No event sink in ${tracker.type}")
    val calls = callers.count { it.isCallTo(sink) }
    if (calls < 10) throw PatchException("Event sink ${tracker.type}->${sink.name} has only $calls callers")
    mutableMethod(tracker, sink).addInstructions(0, "return-void")
}

/**
 * Primes starts all its metric services (startup, memory, battery, jank, network, storage, crashes, app exits)
 * from one startup listener, the only caller of the crash service's handler install. Return before any of it.
 */
private fun skipPrimesStart(): String {
    val install = PrimesCrashHandlerFingerprint.originalMethod
    val crashService = PrimesCrashHandlerFingerprint.originalClassDef
    // The listener calls the install through the abstract base class.
    val installTypes = setOf(crashService.type, crashService.superclass)
    val starts = mutableListOf<Pair<ClassDef, Method>>()
    classDefForEach { classDef ->
        classDef.methods.forEach { method ->
            val callsInstall = method.calls().any { it.definingClass in installTypes && it.isCallTo(install) }
            if (callsInstall) starts += classDef to method
        }
    }
    val (classDef, start) = starts.singleOrNull()
        ?: throw PatchException("Expected one Primes start method, found ${starts.map { "${it.first.type}->${it.second.name}" }}")
    if (start.returnType != "V") throw PatchException("Primes start ${classDef.type}->${start.name} does not return void")
    mutableMethod(classDef, start).addInstructions(0, "return-void")
    return "${classDef.type}->${start.name}"
}

@Suppress("unused")
val removeTelemetryPatch = bytecodePatch(
    name = "Remove telemetry",
    description = "Stops the app from recording usage events and Primes performance metrics (startup, memory, " +
        "battery, crashes) and from sending any Clearcut logs to Google through Play services.",
) {
    compatibleWith(COMPATIBILITY_CLOCK_PHONE)

    execute {
        skipClearcutLogging()
        skipAppEvents()
        val primesStart = skipPrimesStart()
        Logger.getLogger("RemoveTelemetryPatch").info("Primes start: $primesStart")
    }
}
