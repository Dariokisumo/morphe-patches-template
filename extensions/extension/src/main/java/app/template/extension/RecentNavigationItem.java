package app.template.extension;

import android.content.Context;
import android.content.Intent;
import me.zhanghai.android.files.navigation.NavigationItem;

public final class RecentNavigationItem extends NavigationItem {
    private static final long ITEM_ID = 0x524543454e54L;

    @Override
    public long getId() {
        return ITEM_ID;
    }

    @Override
    protected Integer getIconRes() {
        return android.R.drawable.ic_menu_recent_history;
    }

    @Override
    public String getTitle(Context context) {
        return "Recent";
    }

    @Override
    public void onClick(Listener listener) {
        Intent intent = new Intent();
        intent.setClassName(
            "me.zhanghai.android.files",
            "app.template.extension.RecentFilesActivity"
        );
        listener.launchIntent(intent);
        listener.closeNavigationDrawer();
    }
}
