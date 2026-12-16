package dev.senatorhaa.patches.clock.microg

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.string

/** GooglePlayServicesUtil's "is this package signed by Google" check. */
internal object PlayServicesSignatureCheckFingerprint : Fingerprint(
    returnType = "Z",
    parameters = listOf("Landroid/content/pm/PackageInfo;", "Z"),
    filters = listOf(string("Unable to obtain package certificate history.")),
)

/** GooglePlayServicesUtil's isGooglePlayServicesAvailable, which returns a ConnectionResult code. */
internal object PlayServicesAvailabilityFingerprint : Fingerprint(
    returnType = "I",
    parameters = listOf("Landroid/content/Context;", "I"),
    filters = listOf(string("com.google.android.gms.version")),
)

/** The Wear OS client's service action. Its class binds the watch connection to Play services. */
internal object WearableClientFingerprint : Fingerprint(
    returnType = "Ljava/lang/String;",
    parameters = listOf(),
    filters = listOf(string("com.google.android.gms.wearable.BIND")),
)

/** The Wear listener service's check that a call comes from Play services, by its package name. */
internal object WearableListenerCallerCheckFingerprint : Fingerprint(
    returnType = "Z",
    filters = listOf(string("Caller is not GooglePlayServices; caller UID: ")),
)
