package app.template.patches.justkannada.privacy

import app.morphe.patcher.patch.patch
import app.template.patches.shared.Constants.COMPATIBILITY_JUST_KANNADA
import app.template.patches.shared.skipObjectNull
import app.template.patches.shared.skipVoid

@Suppress("unused")
val removeTelemetryPatch = patch(
    name = "Remove telemetry",
    description = "Disables GIF click-tracking uploads, local click logging, and Advertising ID lookups.",
    default = true,
    category = "Privacy",
) {
    compatibleWith(COMPATIBILITY_JUST_KANNADA)

    val blockAdvertisingId by booleanOption(
        name = "Block Advertising ID lookup",
        description = "Prevents reading Google Play Services Advertising ID via the bundled ad bridge.",
        default = true,
    )

    execute {
        GifskeyClickRegisterFingerprint.method.skipVoid()
        LatinIMERegisterClickFingerprint.method.skipVoid()

        if (blockAdvertisingId == true) {
            AdvertisingIdLookupFingerprint.method.skipObjectNull()
        }
    }
}
