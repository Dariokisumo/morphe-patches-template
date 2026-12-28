package app.template.patches.materialfiles

import app.morphe.patcher.Fingerprint
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

/**
 * Finds the R8-optimized Material Files navigation-list builder.
 */
object NavigationItemsFingerprint : Fingerprint(
    definingClass = "L",
    isStatic = true,
    returnType = "Ljava/util/ArrayList;",
    parameters = emptyList(),
    custom = { method, _ ->
        val instructions = method.implementation?.instructions
        if (instructions == null) {
            false
        } else {
            var addAllCalls = 0
            var addCalls = 0

            for (instruction in instructions) {
                val reference = (instruction as? ReferenceInstruction)?.reference as? MethodReference
                if (reference?.definingClass == "Ljava/util/ArrayList;") {
                    when {
                        reference.name == "addAll" &&
                            reference.parameterTypes.singleOrNull() == "Ljava/util/Collection;" -> addAllCalls++
                        reference.name == "add" &&
                            reference.parameterTypes.singleOrNull() == "Ljava/lang/Object;" -> addCalls++
                    }
                }
            }

            addAllCalls >= 4 && addCalls >= 2
        }
    }
)

/**
 * Finds Material Files' existing IntentMenuItem constructor without depending
 * on its R8-renamed class name.
 */
object IntentMenuItemConstructorFingerprint : Fingerprint(
    definingClass = "L",
    name = "<init>",
    returnType = "V",
    parameters = listOf("I", "I", "Landroid/content/Intent;")
)
