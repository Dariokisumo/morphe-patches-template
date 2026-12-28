package app.template.extension.justkannada;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;

/**
 * Runtime compatibility helpers keeping minSdk 16 intact while preventing
 * Android 8-16 crashes for PendingIntent mutability, dynamic BroadcastReceiver
 * export flags, and background startService restrictions.
 */
public final class AndroidCompat {
    private static final int API_MARSHMALLOW = 23;
    private static final int API_TIRAMISU = 33;
    private static final int FLAG_IMMUTABLE = 0x04000000;
    private static final int RECEIVER_EXPORTED = 2;
    private static final int RECEIVER_NOT_EXPORTED = 4;

    private AndroidCompat() {
    }

    public static int addImmutableFlag(final int flags) {
        if (Build.VERSION.SDK_INT >= API_MARSHMALLOW) {
            return flags | FLAG_IMMUTABLE;
        }
        return flags;
    }

    public static Intent registerReceiverCompat(
            final Context context,
            final BroadcastReceiver receiver,
            final IntentFilter filter,
            final boolean exported
    ) {
        if (Build.VERSION.SDK_INT >= API_TIRAMISU) {
            final int flags = exported ? RECEIVER_EXPORTED : RECEIVER_NOT_EXPORTED;
            return context.registerReceiver(receiver, filter, flags);
        }
        return context.registerReceiver(receiver, filter);
    }

    public static ComponentName safeStartService(
            final Context context,
            final Intent intent
    ) {
        try {
            return context.startService(intent);
        } catch (IllegalStateException ex) {
            return null;
        }
    }
}
