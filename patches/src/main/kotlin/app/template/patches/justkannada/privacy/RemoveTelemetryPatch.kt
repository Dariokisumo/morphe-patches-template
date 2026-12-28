package app.template.patches.justkannada.privacy

import app.morphe.patcher.patch.booleanOption
import app.morphe.patcher.patch.patch
import app.template.patches.shared.Constants.COMPATIBILITY_JUST_KANNADA
import app.template.patches.shared.skipObjectNull
import app.template.patches.shared.skipVoid

@Suppress("unused")
val removeTelemetryPatch = patch(
    name = "Remove telemetry",
    description = "Disables GIF click-tracking uploads, local click logging, and Advertising ID lookups.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_JUST_KANNADA)

    val blockAdvertisingId by booleanOption(
        key = "blockAdvertisingId",
        default = true,
        title = "Block Advertising ID lookup",
        description = "Prevents reading Google Play Services Advertising ID via the bundled ad bridge.",
    )

    execute {
        GifskeyClickRegisterFingerprint.method.skipVoid()
        LatinIMERegisterClickFingerprint.method.skipVoid()

        if (blockAdvertisingId == true) {
            AdvertisingIdLookupFingerprint.method.skipObjectNull()
        }
    }
}
