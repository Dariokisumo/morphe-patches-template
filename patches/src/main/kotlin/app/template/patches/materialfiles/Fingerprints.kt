package app.template.patches.materialfiles

import app.morphe.patcher.Fingerprint

/** Stable, unobfuscated Kotlin top-level property getter in Material Files 1.7.5. */
object NavigationItemsFingerprint : Fingerprint(
    definingClass = "Lme/zhanghai/android/files/navigation/NavigationItemsKt;",
    name = "getNavigationItems",
    isStatic = true,
    returnType = "Ljava/util/List;",
    parameters = emptyList()
)
