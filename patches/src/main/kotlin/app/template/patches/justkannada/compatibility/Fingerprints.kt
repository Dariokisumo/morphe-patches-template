package app.template.patches.justkannada.compatibility

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.methodCall

internal object DictionaryServiceUpdateAlarmFingerprint : Fingerprint(
    definingClass = "Lcom/sriandroid/justkannada/dictionarypack/DictionaryService;",
    name = "checkTimeAndMaybeSetupUpdateAlarm",
    parameters = listOf("Landroid/content/Context;"),
    returnType = "V",
    filters = listOf(
        methodCall(
            definingClass = "Landroid/app/PendingIntent;",
            name = "getBroadcast",
            parameters = listOf("Landroid/content/Context;", "I", "Landroid/content/Intent;", "I"),
            returnType = "Landroid/app/PendingIntent;",
        ),
    ),
)

internal object DictionaryDecayAlarmFingerprint : Fingerprint(
    definingClass = "Lcom/sriandroid/justkannada/personalization/DictionaryDecayBroadcastReciever;",
    name = "setUpIntervalAlarmForDictionaryDecaying",
    parameters = listOf("Landroid/content/Context;"),
    returnType = "V",
    filters = listOf(
        methodCall(
            definingClass = "Landroid/app/PendingIntent;",
            name = "getBroadcast",
            parameters = listOf("Landroid/content/Context;", "I", "Landroid/content/Intent;", "I"),
            returnType = "Landroid/app/PendingIntent;",
        ),
    ),
)

internal object UpdateHandlerNotificationFingerprint : Fingerprint(
    definingClass = "Lcom/sriandroid/justkannada/dictionarypack/UpdateHandler;",
    name = "showDictionaryAvailableNotification",
    parameters = listOf("Landroid/content/Context;", "Ljava/lang/String;", "Landroid/content/ContentValues;"),
    returnType = "V",
    filters = listOf(
        methodCall(
            definingClass = "Landroid/app/PendingIntent;",
            name = "getActivity",
            parameters = listOf("Landroid/content/Context;", "I", "Landroid/content/Intent;", "I"),
            returnType = "Landroid/app/PendingIntent;",
        ),
    ),
)

internal object LatinIMEOnCreateReceiversFingerprint : Fingerprint(
    definingClass = "Lcom/sriandroid/justkannada/LatinIME;",
    name = "onCreate",
    parameters = emptyList(),
    returnType = "V",
    filters = listOf(
        methodCall(
            name = "registerReceiver",
            parameters = listOf("Landroid/content/BroadcastReceiver;", "Landroid/content/IntentFilter;"),
            returnType = "Landroid/content/Intent;",
        ),
    ),
)

internal object DictionarySettingsOnResumeReceiverFingerprint : Fingerprint(
    definingClass = "Lcom/sriandroid/justkannada/dictionarypack/DictionarySettingsFragment;",
    name = "onResume",
    parameters = emptyList(),
    returnType = "V",
    filters = listOf(
        methodCall(
            name = "registerReceiver",
            parameters = listOf("Landroid/content/BroadcastReceiver;", "Landroid/content/IntentFilter;"),
            returnType = "Landroid/content/Intent;",
        ),
    ),
)

internal object BillingReceiverRegisterFingerprint : Fingerprint(
    definingClass = "Lcom/android/billingclient/api/BillingBroadcastManager\$BillingBroadcastReceiver;",
    name = "register",
    parameters = listOf("Landroid/content/Context;", "Landroid/content/IntentFilter;"),
    returnType = "V",
    filters = listOf(
        methodCall(
            name = "registerReceiver",
            parameters = listOf("Landroid/content/BroadcastReceiver;", "Landroid/content/IntentFilter;"),
            returnType = "Landroid/content/Intent;",
        ),
    ),
)

internal object EventHandlerOnReceiveFingerprint : Fingerprint(
    definingClass = "Lcom/sriandroid/justkannada/dictionarypack/EventHandler;",
    name = "onReceive",
    parameters = listOf("Landroid/content/Context;", "Landroid/content/Intent;"),
    returnType = "V",
    filters = listOf(
        methodCall(
            definingClass = "Landroid/content/Context;",
            name = "startService",
            parameters = listOf("Landroid/content/Intent;"),
            returnType = "Landroid/content/ComponentName;",
        ),
    ),
)
