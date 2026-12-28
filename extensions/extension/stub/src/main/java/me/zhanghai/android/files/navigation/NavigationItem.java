/*
 * Compile-time API stub for Material Files 1.7.5.
 * This class belongs to the stub module and is compileOnly; it must not ship in the extension.
 */
package me.zhanghai.android.files.navigation;

import android.content.Context;
import android.content.Intent;

public abstract class NavigationItem {
    public abstract long getId();
    protected abstract Integer getIconRes();
    public abstract String getTitle(Context context);
    public abstract void onClick(Listener listener);

    public interface Listener {
        void launchIntent(Intent intent);
        void closeNavigationDrawer();
    }
}
