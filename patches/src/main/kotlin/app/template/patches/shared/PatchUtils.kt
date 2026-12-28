package app.template.patches.shared

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod

internal fun MutableMethod.skipVoid() {
    addInstructions(0, "return-void")
}

internal fun MutableMethod.skipBoolean(value: Boolean) {
    val literal = if (value) "0x1" else "0x0"
    addInstructions(
        0,
        """
            const/4 t0, $literal
            return t0
        """.trimIndent(),
    )
}

internal fun MutableMethod.skipObjectNull() {
    addInstructions(
        0,
        """
            const/4 t0, 0x0
            return-object t0
        """.trimIndent(),
    )
}
