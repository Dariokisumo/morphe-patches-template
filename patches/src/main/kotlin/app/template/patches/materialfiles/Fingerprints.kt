package app.template.patches.materialfiles

import app.morphe.patcher.Fingerprint
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

/**
 * Finds Material Files' top-level navigationItems getter in minified release APKs.
 * R8 may rename the generated file-facade class, so match its list-building bytecode.
 */
object NavigationItemsFingerprint : Fingerprint(
    definingClass = "Lme/zhanghai/android/files/navigation/",
    isStatic = true,
    returnType = "Ljava/util/List;",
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
                if (reference != null) {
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
