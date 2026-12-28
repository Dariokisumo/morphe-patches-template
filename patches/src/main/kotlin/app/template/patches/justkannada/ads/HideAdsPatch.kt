package app.template.patches.justkannada.ads

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.booleanOption
import app.morphe.patcher.patch.deleteResource
import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.smali.ExternalLabel
import app.template.patches.shared.Constants.COMPATIBILITY_JUST_KANNADA
import app.template.patches.shared.skipBoolean
import app.template.patches.shared.skipVoid
import org.w3c.dom.Element

private const val ANDROID_NS = "http://schemas.android.com/apk/res/android"

private fun collapseViewById(layoutPath: String, idSuffix: String) {
    document(layoutPath).use { doc ->
        val nodes = doc.getElementsByTagName("*")
        for (i in 0 until nodes.length) {
            val el = nodes.item(i) as? Element ?: continue
            val id = el.getAttributeNS(ANDROID_NS, "id")
            if (id.endsWith(idSuffix)) {
                el.setAttributeNS(ANDROID_NS, "android:visibility", "gone")
                el.setAttributeNS(ANDROID_NS, "android:layout_height", "0dp")
            }
        }
    }
}

@Suppress("unused")
val hideAdsPatch = patch(
    name = "Hide ads",
    description = "Removes banner and interstitial ads, disables background ad loader startup, and collapses ad containers.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_JUST_KANNADA)

    val removeAdDex by booleanOption(
        key = "removeAdDex",
        default = true,
        title = "Remove bundled ad SDK DEX",
        description = "Deletes assets/audience_network.dex to prevent dynamic ad code loading and shrink the APK.",
    )

    execute {
        // 1. Skip banner and interstitial creation in MainActivity while keeping the rest of onCreate intact.
        MainActivityOnCreateAdFingerprint.let { match ->
            val adStart = match.instructionMatches[0].index
            val afterAds = match.method.implementation!!.instructions.elementAt(
                match.instructionMatches[2].index,
            )
            match.method.addInstructions(
                adStart,
                "goto :after_ads",
                ExternalLabel("after_ads", afterAds),
            )
        }
        MainActivityShowInterstitialFingerprint.method.skipVoid()

        // 2. Skip banner and interstitial creation in SetupWizardActivity.
        SetupWizardOnCreateAdFingerprint.let { match ->
            match.method.addInstructions(match.instructionMatches[0].index, "return-void")
        }
        SetupWizardShowInterstitialFingerprint.method.skipVoid()

        // 3. Skip banner ad creation in the keyboard GIF/Emoji/Sticker panel (GifskeyController).
        GifskeyControllerInitAdFingerprint.let { match ->
            val adStart = match.instructionMatches[0].index
            val afterAd = match.method.implementation!!.instructions.elementAt(
                match.instructionMatches[3].index,
            )
            match.method.addInstructions(
                adStart,
                "goto :after_ad",
                ExternalLabel("after_ad", afterAd),
            )
        }

        // 4. Neutralize Meta Audience Network initialization and load/show entry points.
        AudienceNetworkProviderOnCreateFingerprint.method.skipBoolean(false)
        AudienceNetworkAdsInitFingerprint.method.skipVoid()
        AudienceNetworkAdsIsInitializedFingerprint.method.skipBoolean(false)
        DynamicLoaderFactoryInitFingerprint.method.skipVoid()

        AdViewLoadAdFingerprint.method.skipVoid()
        AdViewLoadAdConfigFingerprint.method.skipVoid()
        AdViewLoadAdFromBidFingerprint.method.skipVoid()

        InterstitialLoadAdFingerprint.method.skipVoid()
        InterstitialLoadAdConfigFingerprint.method.skipVoid()
        InterstitialLoadAdEnumSetFingerprint.method.skipVoid()
        InterstitialShowFingerprint.method.skipBoolean(false)
        InterstitialShowConfigFingerprint.method.skipBoolean(false)
        InterstitialIsAdLoadedFingerprint.method.skipBoolean(false)

        // 5. Collapse empty ad container layouts.
        collapseViewById("res/layout/activity_main.xml", "/linearLayout")
        collapseViewById("res/layout/setup_adview_screen.xml", "/linearLayout")
        collapseViewById("res/layout/gifskey_view.xml", "/adViewLayout")

        // 6. Optionally remove the bundled dynamic ad DEX payload from assets/.
        if (removeAdDex == true) {
            deleteResource("assets/audience_network.dex")
        }
    }
}
