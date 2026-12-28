package app.template.patches.materialfiles

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.patch
import app.template.patches.shared.Constants.COMPATIBILITY_MATERIAL_FILES
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import org.w3c.dom.Element

private const val EXTENSION_CLASS = "Lapp/template/extension/RecentFilesPatch;"
private const val RECENT_ACTIVITY = "app.template.extension.RecentFilesActivity"
private const val ANDROID_NAMESPACE = "http://schemas.android.com/apk/res/android"

@Suppress("unused")
val recentFilesPatch = patch(
    name = "Recent files",
    description = "Adds a Recent entry at the top of the Material Files navigation drawer. It opens a unified list of recently modified files from shared storage.",
    default = true
) {
    compatibleWith(COMPATIBILITY_MATERIAL_FILES)
    extendWith("extensions/extension.mpe")

    execute {
        // Add our app-internal activity to the manifest. The application theme is inherited.
        document("AndroidManifest.xml").use { manifest ->
            val application = manifest.getElementsByTagName("application").item(0) as? Element
                ?: throw PatchException("Could not find the application element in AndroidManifest.xml")
            val existing = manifest.getElementsByTagName("activity")
            var alreadyAdded = false
            for (index in 0 until existing.length) {
                val element = existing.item(index) as? Element ?: continue
                if (element.getAttributeNS(ANDROID_NAMESPACE, "name") == RECENT_ACTIVITY) {
                    alreadyAdded = true
                    break
                }
            }
            if (!alreadyAdded) {
                val activity = manifest.createElement("activity")
                activity.setAttributeNS(ANDROID_NAMESPACE, "android:name", RECENT_ACTIVITY)
                activity.setAttributeNS(ANDROID_NAMESPACE, "android:exported", "false")
                activity.setAttributeNS(ANDROID_NAMESPACE, "android:label", "Recent")
                application.appendChild(activity)
            }
        }

        // The getter builds the drawer list. Wrap its returned list with our item and a divider.
        val method = NavigationItemsFingerprint.method
        val instructions = method.implementation?.instructions?.toList()
            ?: throw PatchException("NavigationItems getter has no implementation")
        val returnIndices = instructions.indices.filter { instructions[it].opcode == Opcode.RETURN_OBJECT }
        if (returnIndices.size != 1) {
            throw PatchException("Expected one return-object in NavigationItems getter, found ${returnIndices.size}")
        }
        val returnIndex = returnIndices.single()
        val returnRegister = (instructions[returnIndex] as? OneRegisterInstruction)?.registerA
            ?: throw PatchException("Could not read the NavigationItems getter return register")

        method.addInstructions(
            returnIndex,
            """
                invoke-static/range {v${returnRegister} .. v${returnRegister}}, ${EXTENSION_CLASS}->prependRecentItem(Ljava/util/List;)Ljava/util/List;
                move-result-object v${returnRegister}
            """.trimIndent()
        )
    }
}
