package dev.senatorhaa.patches.clock.telemetry

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.classDefByOrNull
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.util.getReference
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.ClassDef
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.TypeReference
import dev.senatorhaa.patches.shared.Constants.COMPATIBILITY_CLOCK_PHONE
import dev.senatorhaa.patches.shared.Constants.COMPATIBILITY_CLOCK_WATCH
import java.util.logging.Logger

private const val STATUS = "Lcom/google/android/gms/common/api/Status;"

private fun MethodReference.smali() = "$definingClass->$name(${parameterTypes.joinToString("")})$returnType"
private fun FieldReference.smali() = "$definingClass->$name:$type"

private fun Method.calls() = implementation?.instructions?.mapNotNull { it.getReference<MethodReference>() } ?: emptyList()

private fun MethodReference.parameters() = parameterTypes.map { it.toString() }

private fun MethodReference.sameSignature(other: MethodReference) =
    name == other.name && returnType == other.returnType && parameters() == other.parameters()

private fun mutableMethod(classDef: ClassDef, method: Method) =
    mutableClassDefBy(classDef).methods.first { it.sameSignature(method) }

/** Every Clearcut log returns a finished Task with a success Status and never reaches Play services. */
private fun skipClearcutLogging() {
    val funnel = ClearcutLogFunnelFingerprint.method
    val logger = ClearcutLogFunnelFingerprint.originalClassDef
    // The logger answers an empty log-loss batch with Tasks.forResult(Status.RESULT_SUCCESS); reuse that pair.
    // The phone has it in the logger class, the watch in the write call that the logger creates.
    val created = logger.methods.flatMap { method ->
        method.implementation?.instructions?.filter { it.opcode == Opcode.NEW_INSTANCE }
            ?.mapNotNull { it.getReference<TypeReference>()?.type } ?: emptyList()
    }.toSet()
    val classes = listOf(logger) + created.mapNotNull { classDefByOrNull(it) }
    val pairs = classes.flatMap { it.methods }.flatMap { method ->
        val instructions = method.implementation?.instructions?.toList() ?: emptyList()
        instructions.zipWithNext().mapNotNull { (first, second) ->
            val status = first.takeIf { it.opcode == Opcode.SGET_OBJECT }?.getReference<FieldReference>()
            val forResult = second.takeIf { it.opcode == Opcode.INVOKE_STATIC }?.getReference<MethodReference>()
            if (status?.type == STATUS && forResult?.parameters() == listOf("Ljava/lang/Object;") &&
                forResult.returnType == funnel.returnType
            ) status.smali() to forResult.smali() else null
        }
    }.distinct()
    val (status, forResult) = pairs.singleOrNull()
        ?: throw PatchException("Expected one Status result next to the Clearcut log funnel, found $pairs")
    funnel.addInstructions(
        0,
        """
            sget-object v0, $status
            invoke-static { v0 }, $forResult
            move-result-object v0
            return-object v0
        """,
    )
}

/** The app's event tracker drops each event before it builds a log or asks Play services about usage reporting. */
private fun skipAppEvents() {
    val tracker = ClearcutEventTrackerFingerprint.originalClassDef
    // Each logXxxEvent method builds a proto and hands it to one sink method in the same class.
    val callers = tracker.methods.flatMap { it.calls() }.filter { it.definingClass == tracker.type }
    val sinks = tracker.methods
        .filter { it.name != "<init>" && it.implementation != null && it.returnType == "V" }
        .filter { it.parameters().singleOrNull()?.startsWith("L") == true }
        .map { sink -> sink to callers.count { it.sameSignature(sink) } }
        .sortedByDescending { it.second }
    val (sink, calls) = sinks.firstOrNull() ?: throw PatchException("No event sink in ${tracker.type}")
    if (calls < 10 || calls == sinks.getOrNull(1)?.second) {
        throw PatchException("No clear event sink in ${tracker.type}: ${sinks.take(2).map { it.first.name to it.second }}")
    }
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
            val callsInstall = method.calls().any { it.definingClass in installTypes && it.sameSignature(install) }
            if (callsInstall) starts += classDef to method
        }
    }
    val (classDef, start) = starts.singleOrNull()
        ?: throw PatchException("Expected one Primes start method, found ${starts.map { "${it.first.type}->${it.second.name}" }}")
    if (start.returnType != "V") throw PatchException("Primes start ${classDef.type}->${start.name} does not return void")
    mutableMethod(classDef, start).addInstructions(0, "return-void")
    return "${classDef.type}->${start.name}"
}

/**
 * Wear OS: every implementation of the app's event logger drops each event. One logs Clearcut counters,
 * the alarm sync logger only passes its events on to it.
 */
private fun skipWearAppEvents(): List<String> {
    val loggerType = WearEventLoggerGetterFingerprint.originalMethod.returnType
    val logger = classDefByOrNull(loggerType)?.takeIf { AccessFlags.INTERFACE.isSet(it.accessFlags) }
        ?: throw PatchException("The clearcutEventLogger type $loggerType is not an interface")
    val log = logger.methods.singleOrNull { it.returnType == "V" && it.parameters().singleOrNull()?.startsWith("L") == true }
        ?: throw PatchException("No single event method in $loggerType")
    val loggers = mutableListOf<Pair<ClassDef, Method>>()
    classDefForEach { classDef ->
        if (loggerType !in classDef.interfaces) return@classDefForEach
        classDef.methods.firstOrNull { it.implementation != null && it.sameSignature(log) }
            ?.let { loggers += classDef to it }
    }
    if (loggers.isEmpty()) throw PatchException("No implementation of $loggerType")
    loggers.forEach { (classDef, method) -> mutableMethod(classDef, method).addInstructions(0, "return-void") }
    return loggers.map { "${it.first.type}->${it.second.name}" }
}

/**
 * Wear OS: PrimesApiImpl behaves like Primes' own no-op implementation. Its constructor starts every metric
 * service (startup, memory, battery, jank, network, crashes) in one try block, and each API call starts or
 * times something.
 */
private fun skipWearPrimes(): String {
    val api = WearPrimesApiFingerprint.originalClassDef
    val calls = api.methods.filter {
        it.name != "<init>" && !AccessFlags.STATIC.isSet(it.accessFlags) && it.implementation != null
    }
    calls.firstOrNull { it.returnType != "V" }
        ?.let { throw PatchException("${api.type}->${it.name} does not return void") }
    calls.forEach { mutableMethod(api, it).addInstructions(0, "return-void") }

    val constructor = WearPrimesApiFingerprint.originalMethod.implementation!!
    val start = constructor.tryBlocks.singleOrNull()?.startCodeAddress
        ?: throw PatchException("Expected one try block in the ${api.type} constructor")
    val index = constructor.instructions.runningFold(0) { address, instruction -> address + instruction.codeUnits }
        .indexOf(start)
    if (index !in 0 until constructor.instructions.count()) {
        throw PatchException("No instruction at the try block start in the ${api.type} constructor")
    }
    // The super constructor call and the final field stores come before the try block, so returning there verifies.
    WearPrimesApiFingerprint.method.addInstructions(index, "return-void")
    return api.type
}

@Suppress("unused")
val removeTelemetryPatch = bytecodePatch(
    name = "Remove telemetry",
    description = "Stops the app from recording usage events and Primes performance metrics (startup, memory, " +
        "battery, crashes) and from sending any Clearcut logs to Google through Play services.",
) {
    compatibleWith(COMPATIBILITY_CLOCK_PHONE, COMPATIBILITY_CLOCK_WATCH)

    execute {
        val log = Logger.getLogger("RemoveTelemetryPatch")
        skipClearcutLogging()
        val isWatch = classDefByOrNull { it.type.startsWith("Lcom/google/android/wearable/deskclock/") } != null
        if (isWatch) {
            log.info("Event loggers: ${skipWearAppEvents()}, Primes: ${skipWearPrimes()}")
        } else {
            skipAppEvents()
            log.info("Primes start: ${skipPrimesStart()}")
        }
    }
}
