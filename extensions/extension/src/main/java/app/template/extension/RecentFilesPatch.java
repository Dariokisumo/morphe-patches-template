package app.template.extension;

import java.util.ArrayList;
import java.util.List;
import me.zhanghai.android.files.navigation.NavigationItem;

public final class RecentFilesPatch {
    private RecentFilesPatch() { }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static List prependRecentItem(List original) {
        ArrayList result = new ArrayList(original.size() + 2);
        result.add(new RecentNavigationItem());
        result.add(null); // Keep Recent visually separated at the very top.
        result.addAll(original);
        return result;
    }
}
