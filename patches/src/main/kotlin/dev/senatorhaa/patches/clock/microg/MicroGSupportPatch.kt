package dev.senatorhaa.patches.clock.microg

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.replaceStrings
import app.morphe.patcher.patch.resourceXml
import app.morphe.patcher.string
import dev.senatorhaa.patches.shared.Constants.COMPATIBILITY_CLOCK_PHONE
import dev.senatorhaa.patches.shared.Constants.ORIGINAL_PACKAGE_NAME
import java.util.logging.Logger

/** Package name of microG-RE (MicroG-RE and ReVanced GmsCore). */
private const val MICROG_PACKAGE = "app.revanced.android.gms"

/**
 * SHA-1 of the signing certificate Google Clock reports to Google, as lowercase hex without colons,
 * the form microG-RE parses. Read from the stock Clock APK (CN=Android, O=Google Inc.).
 */
private const val ORIGINAL_CERT_SHA1 = "38918a453d07199354f8b19af05ec6562ced5788"

/** Play services permissions that microG-RE declares under its own names. */
private val PERMISSION_ROUTES = mapOf(
    "com.google.android.providers.gsf.permission.READ_GSERVICES" to
        "app.revanced.android.providers.gsf.permission.READ_GSERVICES",
    "com.google.android.c2dm.permission.RECEIVE" to "app.revanced.android.c2dm.permission.RECEIVE",
    "com.google.android.c2dm.permission.SEND" to "app.revanced.android.c2dm.permission.SEND",
)

private val PERMISSION_ATTRIBUTES = listOf("android:name", "android:permission")

@Suppress("unused")
val microGSupportPatch = bytecodePatch(
    name = "Add microG-RE support",
    description = "Makes the phone Clock use microG-RE instead of Google Play services, and tells microG-RE to " +
        "report the stock Clock's package name and signing certificate to Google. " +
        "The watch connection keeps using Google Play services. Install microG-RE first.",
    default = false,
) {
    compatibleWith(COMPATIBILITY_CLOCK_PHONE)

    execute {
        var routed = 0
        resourceXml("AndroidManifest.xml").use { manifest ->
            // Permissions and the push receiver's guard.
            manifest.elements().forEach { element ->
                PERMISSION_ATTRIBUTES.forEach { attribute ->
                    val newName = element.attribute(attribute)?.let { PERMISSION_ROUTES[it] }
                    if (newName != null) {
                        element.setAttribute(attribute, newName)
                        routed++
                    }
                }
            }

            // Android 11+ hides other apps unless the manifest asks for them.
            val queries = manifest.elements("queries").firstOrNull()
                ?: throw PatchException("No queries element in the manifest")
            queries.appendChild("package") { setAttribute("android:name", MICROG_PACKAGE) }

            // The names microG-RE reads from the calling app: "<microG package>.SPOOFED_PACKAGE_*".
            val application = manifest.elements("application").firstOrNull()
                ?: throw PatchException("No application element in the manifest")
            application.appendChild("meta-data") {
                setAttribute("android:name", "$MICROG_PACKAGE.SPOOFED_PACKAGE_NAME")
                setAttribute("android:value", ORIGINAL_PACKAGE_NAME)
            }
            application.appendChild("meta-data") {
                setAttribute("android:name", "$MICROG_PACKAGE.SPOOFED_PACKAGE_SIGNATURE")
                setAttribute("android:value", ORIGINAL_CERT_SHA1)
            }
        }

        // The app's bundled Play services library only trusts a Play services package signed by Google,
        // so without this it treats microG-RE as missing and reports the device as offline.
        PlayServicesSignatureCheckFingerprint.method.addInstructions(0, "const/4 v0, 0x1\nreturn v0")
        PlayServicesAvailabilityFingerprint.method.addInstructions(0, "const/4 v0, 0x0\nreturn v0")

        // The app finds Play services by this package name in code. The watch connection stays on
        // Google Play services, because the watch is paired through it and microG-RE cannot see the watch.
        // That covers the Wear client and the Wear listener's check of who calls it.
        val wearClasses = setOf(
            WearableClientFingerprint.method.definingClass,
            WearableListenerCallerCheckFingerprint.method.definingClass,
        )
        val replaced = replaceStrings(listOf(string("com.google.android.gms"))) { method, _, _ ->
            if (method.definingClass in wearClasses) null else MICROG_PACKAGE
        }
        if (replaced == 0) throw PatchException("No Play services package name found in code")

        Logger.getLogger("MicroGSupportPatch").info(
            "Routed $routed permission uses and $replaced Play services package strings to microG-RE",
        )
    }
}
