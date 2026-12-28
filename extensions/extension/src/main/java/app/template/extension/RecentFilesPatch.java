package app.template.extension;

import android.content.Intent;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;

public final class RecentFilesPatch {
    private static final int RECENT_ICON_RES = android.R.drawable.ic_menu_recent_history;

    // Intercepted by the patch in IntentMenuItem's title method.
    private static final int RECENT_TITLE_MARKER = 0x7f7f0001;

    private static final String APP_PACKAGE = "me.zhanghai.android.files";
    private static final String RECENT_ACTIVITY =
        "app.template.extension.RecentFilesActivity";

    private RecentFilesPatch() { }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static ArrayList prependRecentItem(ArrayList original) {
        Object recentItem = createRecentMenuItem(original);
        if (recentItem == null) {
            // Fail open: keep the app usable if a future app version changes
            // the existing menu-item constructor.
            return original;
        }

        // Material Files builds this order:
        // storage roots -> Add storage -> null divider -> standard directories.
        // Put Recent immediately after that first divider, before DCIM.
        int dividerIndex = original.indexOf(null);
        if (dividerIndex < 0) {
            // No standard-directory divider exists; don't disturb the menu.
            return original;
        }

        ArrayList result = new ArrayList(original.size() + 1);
        for (int i = 0; i < original.size(); i++) {
            Object item = original.get(i);
            result.add(item);
            if (i == dividerIndex) {
                result.add(recentItem);
            }
        }
        return result;
    }

    private static Object createRecentMenuItem(ArrayList original) {
        for (Object item : original) {
            if (item == null) continue;

            Constructor<?> constructor = findIntentMenuItemConstructor(item.getClass());
            if (constructor == null) continue;

            try {
                constructor.setAccessible(true);
                Intent intent = new Intent();
                intent.setClassName(APP_PACKAGE, RECENT_ACTIVITY);
                return constructor.newInstance(
                    RECENT_ICON_RES,
                    RECENT_TITLE_MARKER,
                    intent
                );
            } catch (InstantiationException | IllegalAccessException |
                     InvocationTargetException | RuntimeException exception) {
                return null;
            }
        }
        return null;
    }

    private static Constructor<?> findIntentMenuItemConstructor(Class<?> type) {
        try {
            return type.getDeclaredConstructor(
                int.class,
                int.class,
                Intent.class
            );
        } catch (NoSuchMethodException ignored) {
            return null;
        }
    }
}
