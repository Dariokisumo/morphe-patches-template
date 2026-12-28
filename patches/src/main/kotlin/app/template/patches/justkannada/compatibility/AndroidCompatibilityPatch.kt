package app.template.patches.justkannada.compatibility

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.removeInstruction
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.template.patches.shared.Constants.COMPATIBILITY_JUST_KANNADA
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.Instruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.StringReference

private const val COMPAT_EXT = "Lapp/template/extension/justkannada/AndroidCompat;"
private val EXTERNAL_ACTION_PREFIXES = listOf(
    "android.media.",
    "android.intent.",
    "android.net.",
    "com.android.vending.",
)

private fun Instruction.invokeRegisters(): List<Int> = when (this) {
    is RegisterRangeInstruction -> (startRegister until (startRegister + registerCount)).toList()
    is FiveRegisterInstruction -> listOf(registerC, registerD, registerE, registerF, registerG).take(registerCount)
    else -> error("Expected invoke instruction with registers, got $opcode")
}

private fun MutableMethod.formatRegister(reg: Int): String {
    val totalRegs = implementation!!.registerCount
    val isStatic = AccessFlags.STATIC.isSet(accessFlags)
    val paramRegs = parameterTypes.sumOf { if (it == "J" || it == "D") 2 else 1 } + if (isStatic) 0 else 1
    val firstParamReg = totalRegs - paramRegs
    return if (reg >= firstParamReg) "p${reg - firstParamReg}" else "v$reg"
}

private fun MutableMethod.patchPendingIntentCall(index: Int, methodName: String) {
    val insn = implementation!!.instructions.elementAt(index)
    val regs = insn.invokeRegisters().map(::formatRegister)
    removeInstruction(index)
    addInstructions(
        index,
        """
            invoke-static { ${regs[3]} }, $COMPAT_EXT->addImmutableFlag(I)I
            move-result t0
            invoke-static { ${regs[0]}, ${regs[1]}, ${regs[2]}, t0 }, Landroid/app/PendingIntent;->$methodName(Landroid/content/Context;ILandroid/content/Intent;I)Landroid/app/PendingIntent;
        """.trimIndent(),
    )
}

private fun MutableMethod.patchRegisterReceiverCalls(
    defaultExported: Boolean,
    detectFromIntentAction: Boolean,
) {
    val instructions = implementation!!.instructions.toList()
    val targetIndices = instructions.indices.filter { idx ->
        val insn = instructions[idx]
        if (insn.opcode != Opcode.INVOKE_VIRTUAL && insn.opcode != Opcode.INVOKE_VIRTUAL_RANGE) {
            return@filter false
        }
        val ref = (insn as? ReferenceInstruction)?.reference as? MethodReference ?: return@filter false
        ref.name == "registerReceiver" &&
            ref.parameterTypes == listOf("Landroid/content/BroadcastReceiver;", "Landroid/content/IntentFilter;") &&
            ref.returnType == "Landroid/content/Intent;"
    }.sortedDescending()

    for (idx in targetIndices) {
        val exported = if (detectFromIntentAction) {
            isExternalBroadcastBefore(instructions, idx)
        } else {
            defaultExported
        }
        val exportedConst = if (exported) "0x1" else "0x0"
        val regs = implementation!!.instructions.elementAt(idx).invokeRegisters().map(::formatRegister)
        removeInstruction(idx)
        addInstructions(
            idx,
            """
                const/4 t0, $exportedConst
                invoke-static { ${regs[0]}, ${regs[1]}, ${regs[2]}, t0 }, $COMPAT_EXT->registerReceiverCompat(Landroid/content/Context;Landroid/content/BroadcastReceiver;Landroid/content/IntentFilter;Z)Landroid/content/Intent;
            """.trimIndent(),
        )
    }
}

private fun isExternalBroadcastBefore(
    instructions: List<Instruction>,
    registerReceiverIndex: Int,
): Boolean {
    for (i in (registerReceiverIndex - 1) downTo 0) {
        val insn = instructions[i]
        val methodRef = (insn as? ReferenceInstruction)?.reference as? MethodReference
        if (methodRef?.name == "registerReceiver") {
            break
        }
        if (insn.opcode == Opcode.CONST_STRING || insn.opcode == Opcode.CONST_STRING_JUMBO) {
            val value = ((insn as? ReferenceInstruction)?.reference as? StringReference)?.string ?: continue
            if (EXTERNAL_ACTION_PREFIXES.any { value.startsWith(it) }) {
                return true
            }
        }
    }
    return false
}

@Suppress("unused")
val androidCompatibilityPatch = patch(
    name = "Android 14-16 compatibility",
    description = "Adds API-guarded PendingIntent mutability flags, dynamic BroadcastReceiver export flags, and safe background service starts.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_JUST_KANNADA)
    extendWith("extensions/extension.mpe")

    execute {
        // 1. Add FLAG_IMMUTABLE (API 23+) to every PendingIntent created by the app.
        DictionaryServiceUpdateAlarmFingerprint.let { match ->
            match.method.patchPendingIntentCall(match.instructionMatches[0].index, "getBroadcast")
        }
        DictionaryDecayAlarmFingerprint.let { match ->
            match.method.patchPendingIntentCall(match.instructionMatches[0].index, "getBroadcast")
        }
        UpdateHandlerNotificationFingerprint.let { match ->
            match.method.patchPendingIntentCall(match.instructionMatches[0].index, "getActivity")
        }

        // 2. Pass explicit RECEIVER_EXPORTED / RECEIVER_NOT_EXPORTED flags (API 33+) on dynamic receivers.
        LatinIMEOnCreateReceiversFingerprint.method.patchRegisterReceiverCalls(
            defaultExported = false,
            detectFromIntentAction = true,
        )
        DictionarySettingsOnResumeReceiverFingerprint.method.patchRegisterReceiverCalls(
            defaultExported = true,
            detectFromIntentAction = false,
        )
        BillingReceiverRegisterFingerprint.method.patchRegisterReceiverCalls(
            defaultExported = true,
            detectFromIntentAction = false,
        )

        // 3. Guard EventHandler.onReceive startService() against Android 8-16 background IllegalStateException.
        EventHandlerOnReceiveFingerprint.let { match ->
            val idx = match.instructionMatches[0].index
            val regs = match.method.implementation!!.instructions.elementAt(idx)
                .invokeRegisters()
                .map { match.method.formatRegister(it) }
            match.method.replaceInstruction(
                idx,
                "invoke-static { ${regs[0]}, ${regs[1]} }, $COMPAT_EXT->safeStartService(Landroid/content/Context;Landroid/content/Intent;)Landroid/content/ComponentName;",
            )
        }
    }
}
