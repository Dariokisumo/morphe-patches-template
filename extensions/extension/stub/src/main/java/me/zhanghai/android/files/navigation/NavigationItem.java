/*
 * Compile-time API stub for Material Files 1.7.5.
 * This class belongs to the stub module and is compileOnly; it must not ship in the extension.
 */
package me.zhanghai.android.files.navigation;

import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import java8.nio.file.Path;

public abstract class NavigationItem {
    public abstract long getId();

    public Drawable getIcon(Context context) {
        return null;
    }

    protected abstract Integer getIconRes();

    public abstract String getTitle(Context context);

    public String getSubtitle(Context context) {
        return null;
    }

    public boolean isChecked(Listener listener) {
        return false;
    }

    public abstract void onClick(Listener listener);

    public boolean onLongClick(Listener listener) {
        return false;
    }

    public interface Listener {
        Path getCurrentPath();
        void navigateTo(Path path);
        void navigateToRoot(Path path);
        void launchIntent(Intent intent);
        void closeNavigationDrawer();
    }
}
