package app.template.patches.materialfiles

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.classDefBy
import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.template.patches.shared.Constants.COMPATIBILITY_MATERIAL_FILES
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.Opcode
import org.w3c.dom.Element

private const val EXTENSION_CLASS = "Lapp/template/extension/RecentFilesPatch;"
private const val RECENT_ACTIVITY = "app.template.extension.RecentFilesActivity"
private const val ANDROID_NAMESPACE = "http://schemas.android.com/apk/res/android"
private const val RECENT_TITLE_MARKER = 0x7f7f0001

@Suppress("unused")
val recentFilesPatch = patch(
    name = "Recent files",
    description = "Adds a Recent entry after Add storage in the Material Files navigation drawer. It opens a unified list of recently modified files from shared storage.",
    default = true
) {
    compatibleWith(COMPATIBILITY_MATERIAL_FILES)
    extendWith("extensions/extension.mpe")

    execute {
        var openFileActivityClassType: String? = null

        // Add our app-internal activity to the manifest. The application theme is inherited.
        // While reading it, resolve Material Files' existing OPEN_FILE activity. Its
        // superclass is the actual (possibly R8-renamed) AppActivity used by the app.
        document("AndroidManifest.xml").use { manifest ->
            val application = manifest.getElementsByTagName("application").item(0) as? Element
                ?: throw PatchException("Could not find the application element in AndroidManifest.xml")
            val existing = manifest.getElementsByTagName("activity")
            var alreadyAdded = false
            for (index in 0 until existing.length) {
                val element = existing.item(index) as? Element ?: continue

                if (element.getAttributeNS(ANDROID_NAMESPACE, "name") == RECENT_ACTIVITY) {
                    alreadyAdded = true
                }

                if (openFileActivityClassType == null) {
                    val actions = element.getElementsByTagName("action")
                    for (actionIndex in 0 until actions.length) {
                        val action = actions.item(actionIndex) as? Element ?: continue
                        if (action.getAttributeNS(ANDROID_NAMESPACE, "name") ==
                            "me.zhanghai.android.files.intent.action.OPEN_FILE"
                        ) {
                            val declaredName = element.getAttributeNS(ANDROID_NAMESPACE, "name")
                            if (declaredName.isNullOrBlank()) {
                                throw PatchException("OPEN_FILE activity has no android:name")
                            }
                            val qualifiedName = when {
                                declaredName.startsWith(".") -> "me.zhanghai.android.files$declaredName"
                                declaredName.contains(".") -> declaredName
                                else -> "me.zhanghai.android.files.$declaredName"
                            }
                            openFileActivityClassType =
                                "L${qualifiedName.replace('.', '/')};"
                            break
                        }
                    }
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

        /*
         * OpenFileActivity is a manifest-declared app component, so its final
         * name is authoritative even if R8 adapts it. The upstream source
         * declares OpenFileActivity : AppActivity; read the superclass from
         * the actual APK instead of guessing AppActivity's obfuscated type.
         */
        val openFileActivityType = openFileActivityClassType
            ?: throw PatchException("Could not locate Material Files' OPEN_FILE activity in AndroidManifest.xml")
        val appActivityType = classDefBy(openFileActivityType).superclass
            ?: throw PatchException("Material Files' OPEN_FILE activity has no superclass")

        // Re-parent the extension Activity to the actual, obfuscated AppActivity.
        // Also retarget its constructor and Java super calls to the new superclass.
        val recentActivityClass = mutableClassDefBy("Lapp/template/extension/RecentFilesActivity;")
        recentActivityClass.setSuperClass(appActivityType)

        var constructorsUpdated = 0
        var onCreateCallsUpdated = 0
        var onDestroyCallsUpdated = 0
        recentActivityClass.methods.forEach { recentMethod ->
            val instructions = recentMethod.implementation?.instructions?.toList() ?: return@forEach
            instructions.forEachIndexed { index, instruction ->
                val reference = (instruction as? ReferenceInstruction)?.reference as? MethodReference
                    ?: return@forEachIndexed
                if (reference.definingClass != "Landroid/app/Activity;") return@forEachIndexed

                when {
                    instruction.opcode == Opcode.INVOKE_DIRECT &&
                        reference.name == "<init>" && reference.parameterTypes.isEmpty() -> {
                        recentMethod.replaceInstruction(
                            index,
                            "invoke-direct { p0 }, $appActivityType-><init>()V"
                        )
                        constructorsUpdated++
                    }
                    (instruction.opcode == Opcode.INVOKE_SUPER ||
                        instruction.opcode == Opcode.INVOKE_SUPER_RANGE) &&
                        reference.name == "onCreate" &&
                        reference.parameterTypes == listOf("Landroid/os/Bundle;") -> {
                        // The larger UI implementation can require a range invoke
                        // because p0/p1 map to high physical registers.
                        recentMethod.replaceInstruction(
                            index,
                            "invoke-super/range { p0 .. p1 }, $appActivityType->onCreate(Landroid/os/Bundle;)V"
                        )
                        onCreateCallsUpdated++
                    }
                    instruction.opcode == Opcode.INVOKE_SUPER &&
                        reference.name == "onDestroy" && reference.parameterTypes.isEmpty() -> {
                        recentMethod.replaceInstruction(
                            index,
                            "invoke-super { p0 }, $appActivityType->onDestroy()V"
                        )
                        onDestroyCallsUpdated++
                    }
                }
            }
        }

        if (constructorsUpdated != 1 || onCreateCallsUpdated != 1 || onDestroyCallsUpdated != 1) {
            throw PatchException(
                "Could not safely re-parent RecentFilesActivity to AppActivity " +
                    "(constructors=$constructorsUpdated, onCreate=$onCreateCallsUpdated, onDestroy=$onDestroyCallsUpdated)"
            )
        }

        /*
         * R8 removes/renames NavigationItem, so an extension subclass compiled
         * against the source-level class cannot safely run in the release APK.
         * Reuse Material Files' own IntentMenuItem class instead. Its second
         * constructor argument is the title resource id; a private marker lets
         * its title method return our literal label for just this new item.
         */
        val intentItemConstructor = IntentMenuItemConstructorFingerprint.method
        val intentItemClass = classDefBy(intentItemConstructor.definingClass)
        val mutableIntentItemClass = mutableClassDefBy(intentItemClass)

        val titleMethod = mutableIntentItemClass.methods.singleOrNull {
            it.parameterTypes == listOf("Landroid/content/Context;") &&
                it.returnType == "Ljava/lang/String;"
        } ?: throw PatchException("Could not locate IntentMenuItem title method")

        val titleFields = titleMethod.implementation?.instructions
            ?.mapNotNull { instruction ->
                ((instruction as? ReferenceInstruction)?.reference as? FieldReference)
            }
            ?.filter { it.definingClass == intentItemClass.type && it.type == "I" }
            ?.distinctBy { "${it.definingClass}->${it.name}:${it.type}" }
            ?: emptyList()

        if (titleFields.size != 1) {
            throw PatchException("Expected one title resource field in IntentMenuItem, found ${titleFields.size}")
        }
        val titleField = titleFields.single()

        titleMethod.addInstructions(
            0,
            """
                iget t0, p0, ${titleField.definingClass}->${titleField.name}:${titleField.type}
                const t1, ${RECENT_TITLE_MARKER}
                if-ne t0, t1, :original_title
                const-string t0, "Recent"
                return-object t0
                :original_title
                nop
            """.trimIndent()
        )

        // Wrap the R8-optimized navigation-list builder's returned ArrayList.
        val method = NavigationItemsFingerprint.method
        val instructions = method.implementation?.instructions?.toList()
            ?: throw PatchException("Navigation list builder has no implementation")
        val returnIndices = instructions.indices.filter { instructions[it].opcode == Opcode.RETURN_OBJECT }
        if (returnIndices.size != 1) {
            throw PatchException("Expected one return-object in navigation list builder, found ${returnIndices.size}")
        }
        val returnIndex = returnIndices.single()
        val returnRegister = (instructions[returnIndex] as? OneRegisterInstruction)?.registerA
            ?: throw PatchException("Could not read the navigation list builder return register")

        method.addInstructions(
            returnIndex,
            """
                invoke-static/range {v${returnRegister} .. v${returnRegister}}, ${EXTENSION_CLASS}->prependRecentItem(Ljava/util/ArrayList;)Ljava/util/ArrayList;
                move-result-object v${returnRegister}
            """.trimIndent()
        )
    }
}
