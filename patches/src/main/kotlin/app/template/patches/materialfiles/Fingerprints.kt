package app.template.patches.materialfiles

import app.morphe.patcher.Fingerprint
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.TypeReference

/**
 * Finds Material Files' top-level navigationItems getter in minified release APKs.
 *
 * R8 may rename the generated NavigationItemsKt file-facade class and its getter,
 * so identify it by its stable package and list-building bytecode instead.
 */
object NavigationItemsFingerprint : Fingerprint(
    definingClass = "Lme/zhanghai/android/files/navigation/",
    isStatic = true,
    returnType = "Ljava/util/List;",
    parameters = emptyList(),
    custom = { method, _ ->
        val instructions = method.implementation?.instructions ?: return@Fingerprint false
        var createsArrayList = false
        var addAllCalls = 0
        var addCalls = 0

        for (instruction in instructions) {
            if (instruction.opcode == Opcode.NEW_INSTANCE) {
                val type = (instruction as? ReferenceInstruction)?.reference as? TypeReference
                if (type?.type == "Ljava/util/ArrayList;") {
                    createsArrayList = true
                }
            }

            val reference = (instruction as? ReferenceInstruction)?.reference as? MethodReference
                ?: continue
            when {
                reference.name == "addAll" &&
                    reference.parameterTypes.singleOrNull() == "Ljava/util/Collection;" -> addAllCalls++
                reference.name == "add" &&
                    reference.parameterTypes.singleOrNull() == "Ljava/lang/Object;" -> addCalls++
            }
        }

        // navigationItems combines multiple section lists and inserts divider/add-storage rows.
        createsArrayList && addAllCalls >= 4 && addCalls >= 2
    }
)
