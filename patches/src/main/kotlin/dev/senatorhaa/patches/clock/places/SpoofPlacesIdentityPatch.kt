package dev.senatorhaa.patches.clock.places

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.string
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.StringReference
import dev.senatorhaa.patches.shared.Constants.COMPATIBILITY_CLOCK_PHONE
import dev.senatorhaa.patches.shared.Constants.ORIGINAL_PACKAGE_NAME

/** SHA-1 of the certificate the stock Clock reports (oldest signer in its rotation lineage), as Places sends it. */
private const val ORIGINAL_CERT_SHA1 = "38918A453D07199354F8B19AF05EC6562CED5788"

/** Places SDK's CredentialsHelper: adds the headers Google uses to check the API key's Android app restriction. */
internal object PlacesAndroidHeadersFingerprint : Fingerprint(
    returnType = "V",
    filters = listOf(string("X-Android-Package"), string("X-Android-Cert")),
)

@Suppress("unused")
val spoofPlacesIdentityPatch = bytecodePatch(
    name = "Fix online city search",
    description = "Sends the stock Clock's package name and certificate to the Places API, " +
        "whose key only accepts the stock app. Without it the world clock city search shows \"Go online for more cities\".",
) {
    compatibleWith(COMPATIBILITY_CLOCK_PHONE)

    execute {
        val method = PlacesAndroidHeadersFingerprint.method
        val instructions = method.implementation!!.instructions.toList()

        // The value goes into the header map through the first 3-register invoke-virtual after the header name.
        fun headerPutIndex(header: String): Int {
            val nameIndex = instructions.indexOfFirst {
                ((it as? ReferenceInstruction)?.reference as? StringReference)?.string == header
            }
            if (nameIndex < 0) throw PatchException("Header $header not found")
            return (nameIndex + 1 until instructions.size).firstOrNull { i ->
                val insn = instructions[i]
                insn.opcode == Opcode.INVOKE_VIRTUAL && (insn as FiveRegisterInstruction).registerCount == 3
            } ?: throw PatchException("No header put after $header")
        }

        // Patch the later header first so the earlier index stays valid.
        listOf(
            "X-Android-Cert" to ORIGINAL_CERT_SHA1,
            "X-Android-Package" to ORIGINAL_PACKAGE_NAME,
        ).map { (header, value) -> headerPutIndex(header) to value }
            .sortedByDescending { it.first }
            .forEach { (index, value) ->
                val valueRegister = (instructions[index] as FiveRegisterInstruction).registerE
                method.addInstruction(index, "const-string v$valueRegister, \"$value\"")
            }
    }
}
