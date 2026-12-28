package app.template.patches.justkannada.privacy

import app.morphe.patcher.Fingerprint

internal object GifskeyClickRegisterFingerprint : Fingerprint(
    definingClass = "Lorg/ramanugen/gifex/utils/GifskeyClick;",
    name = "registerClick",
    parameters = listOf(
        "Ljava/lang/String;",
        "Ljava/lang/String;",
        "Ljava/lang/String;",
        "Ljava/lang/String;",
        "Ljava/lang/String;",
    ),
    returnType = "V",
)

internal object LatinIMERegisterClickFingerprint : Fingerprint(
    definingClass = "Lcom/sriandroid/justkannada/LatinIME;",
    name = "registerClick",
    parameters = listOf("Lorg/ramanugen/gifex/model/ImageObject;"),
    returnType = "V",
)

internal object AdvertisingIdLookupFingerprint : Fingerprint(
    definingClass = "Lcom/facebook/ads/internal/bridge/gms/AdvertisingId;",
    name = "getAdvertisingIdInfoDirectly",
    parameters = listOf("Landroid/content/Context;"),
    returnType = "Lcom/facebook/ads/internal/bridge/gms/AdvertisingId;",
)
