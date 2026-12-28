package app.template.patches.justkannada.ads

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.fieldAccess
import app.morphe.patcher.methodCall
import app.morphe.patcher.newInstance
import app.morphe.patcher.string
import com.android.tools.smali.dexlib2.Opcode

internal object MainActivityOnCreateAdFingerprint : Fingerprint(
    definingClass = "Lcom/sriandroid/justkannada/MainActivity;",
    name = "onCreate",
    parameters = listOf("Landroid/os/Bundle;"),
    returnType = "V",
    filters = listOf(
        newInstance("Lcom/facebook/ads/AdView;"),
        methodCall(
            definingClass = "Lcom/facebook/ads/InterstitialAd;",
            name = "loadAd",
            parameters = emptyList(),
            returnType = "V",
        ),
        string("android.permission.READ_CONTACTS"),
    ),
)

internal object MainActivityShowInterstitialFingerprint : Fingerprint(
    definingClass = "Lcom/sriandroid/justkannada/MainActivity;",
    name = "showInterstitial",
    parameters = listOf("Landroid/view/View;"),
    returnType = "V",
)

internal object SetupWizardOnCreateAdFingerprint : Fingerprint(
    definingClass = "Lcom/sriandroid/justkannada/setup/SetupWizardActivity;",
    name = "onCreate",
    parameters = listOf("Landroid/os/Bundle;"),
    returnType = "V",
    filters = listOf(
        methodCall(
            definingClass = "Lcom/facebook/ads/AudienceNetworkAds;",
            name = "isInAdsProcess",
            parameters = listOf("Landroid/content/Context;"),
            returnType = "Z",
        ),
        newInstance("Lcom/facebook/ads/AdView;"),
        methodCall(
            definingClass = "Lcom/facebook/ads/InterstitialAd;",
            name = "loadAd",
            parameters = emptyList(),
            returnType = "V",
        ),
    ),
)

internal object SetupWizardShowInterstitialFingerprint : Fingerprint(
    definingClass = "Lcom/sriandroid/justkannada/setup/SetupWizardActivity;",
    name = "showInterstitial",
    parameters = emptyList(),
    returnType = "V",
)

internal object GifskeyControllerInitAdFingerprint : Fingerprint(
    definingClass = "Lcom/gifskey/GifskeyController;",
    name = "init",
    returnType = "V",
    filters = listOf(
        methodCall(
            definingClass = "Lcom/facebook/ads/AudienceNetworkAds;",
            name = "isInAdsProcess",
            parameters = listOf("Landroid/content/Context;"),
            returnType = "Z",
        ),
        newInstance("Lcom/facebook/ads/AdView;"),
        methodCall(
            definingClass = "Lcom/facebook/ads/AdView;",
            name = "loadAd",
            parameters = emptyList(),
            returnType = "V",
        ),
        fieldAccess(
            definingClass = "this",
            type = "Lcom/android/inputmethod/keyboard/KeyboardSwitcher;",
            opcode = Opcode.IPUT_OBJECT,
        ),
    ),
)

internal object AudienceNetworkProviderOnCreateFingerprint : Fingerprint(
    definingClass = "Lcom/facebook/ads/AudienceNetworkContentProvider;",
    name = "onCreate",
    parameters = emptyList(),
    returnType = "Z",
)

internal object AudienceNetworkAdsInitFingerprint : Fingerprint(
    definingClass = "Lcom/facebook/ads/AudienceNetworkAds;",
    name = "initialize",
    parameters = listOf("Landroid/content/Context;"),
    returnType = "V",
)

internal object AudienceNetworkAdsIsInitializedFingerprint : Fingerprint(
    definingClass = "Lcom/facebook/ads/AudienceNetworkAds;",
    name = "isInitialized",
    parameters = listOf("Landroid/content/Context;"),
    returnType = "Z",
)

internal object DynamicLoaderFactoryInitFingerprint : Fingerprint(
    definingClass = "Lcom/facebook/ads/internal/dynamicloading/DynamicLoaderFactory;",
    name = "initialize",
    returnType = "V",
)

internal object AdViewLoadAdFingerprint : Fingerprint(
    definingClass = "Lcom/facebook/ads/AdView;",
    name = "loadAd",
    parameters = emptyList(),
    returnType = "V",
)

internal object AdViewLoadAdConfigFingerprint : Fingerprint(
    definingClass = "Lcom/facebook/ads/AdView;",
    name = "loadAd",
    parameters = listOf("Lcom/facebook/ads/AdView\$AdViewLoadConfig;"),
    returnType = "V",
)

internal object AdViewLoadAdFromBidFingerprint : Fingerprint(
    definingClass = "Lcom/facebook/ads/AdView;",
    name = "loadAdFromBid",
    parameters = listOf("Ljava/lang/String;"),
    returnType = "V",
)

internal object InterstitialLoadAdFingerprint : Fingerprint(
    definingClass = "Lcom/facebook/ads/InterstitialAd;",
    name = "loadAd",
    parameters = emptyList(),
    returnType = "V",
)

internal object InterstitialLoadAdConfigFingerprint : Fingerprint(
    definingClass = "Lcom/facebook/ads/InterstitialAd;",
    name = "loadAd",
    parameters = listOf("Lcom/facebook/ads/InterstitialAd\$InterstitialLoadAdConfig;"),
    returnType = "V",
)

internal object InterstitialLoadAdEnumSetFingerprint : Fingerprint(
    definingClass = "Lcom/facebook/ads/InterstitialAd;",
    name = "loadAd",
    parameters = listOf("Ljava/util/EnumSet;"),
    returnType = "V",
)

internal object InterstitialShowFingerprint : Fingerprint(
    definingClass = "Lcom/facebook/ads/InterstitialAd;",
    name = "show",
    parameters = emptyList(),
    returnType = "Z",
)

internal object InterstitialShowConfigFingerprint : Fingerprint(
    definingClass = "Lcom/facebook/ads/InterstitialAd;",
    name = "show",
    parameters = listOf("Lcom/facebook/ads/InterstitialAd\$InterstitialShowAdConfig;"),
    returnType = "Z",
)

internal object InterstitialIsAdLoadedFingerprint : Fingerprint(
    definingClass = "Lcom/facebook/ads/InterstitialAd;",
    name = "isAdLoaded",
    parameters = emptyList(),
    returnType = "Z",
)
