/* Compile-time API stub only. Material Files' original class wins when the extension is merged. */
package me.zhanghai.android.files.navigation;

import android.content.Context;
import android.content.Intent;

public abstract class NavigationItem {
    public NavigationItem() { }

    public abstract long getId();
    protected abstract Integer getIconRes();
    public abstract String getTitle(Context context);
    public abstract void onClick(Listener listener);

    public interface Listener {
        void launchIntent(Intent intent);
        void closeNavigationDrawer();
    }
}
