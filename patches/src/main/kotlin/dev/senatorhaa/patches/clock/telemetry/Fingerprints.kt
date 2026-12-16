package dev.senatorhaa.patches.clock.telemetry

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.methodCall
import app.morphe.patcher.string

/**
 * ClearcutLoggerApiImpl's static step that every Clearcut log event passes through before it goes to
 * Play services. It returns the Task the caller gets back from LogEventBuilder.log().
 */
internal object ClearcutLogFunnelFingerprint : Fingerprint(
    filters = listOf(string("resolveComplianceData should not be invoked more than once per log.")),
)

/** ClearcutEventTrackerImpl's constructor. The class turns the app's own events (alarms, timers, settings) into Clearcut logs. */
internal object ClearcutEventTrackerFingerprint : Fingerprint(
    name = "<init>",
    filters = listOf(string("clearcutLogger"), string("usageReportingClient")),
)

/**
 * Wear OS: a Kotlin lateinit getter of the clearcutEventLogger property. It returns the app's event logger
 * interface, which turns alarm, timer and sync events into Clearcut counters.
 */
internal object WearEventLoggerGetterFingerprint : Fingerprint(
    returnType = "L",
    parameters = listOf(),
    filters = listOf(string("clearcutEventLogger")),
)

/** Wear OS: the constructor of Primes' PrimesApiImpl, which starts the metric services. */
internal object WearPrimesApiFingerprint : Fingerprint(
    name = "<init>",
    filters = listOf(string("Primes failed to initialize")),
)

/** Primes' CrashCounter, inlined into the crash metric service. */
internal object PrimesCrashCounterFingerprint : Fingerprint(
    filters = listOf(
        string("failed to write counter to disk."),
        string("com/google/android/libraries/performance/primes/metrics/crash/CrashCounter"),
    ),
)

/** The Primes crash metric service method that installs its uncaught exception handler. */
internal object PrimesCrashHandlerFingerprint : Fingerprint(
    classFingerprint = PrimesCrashCounterFingerprint,
    returnType = "V",
    parameters = listOf(),
    filters = listOf(methodCall(definingClass = "Ljava/lang/Thread;", name = "setDefaultUncaughtExceptionHandler")),
)
