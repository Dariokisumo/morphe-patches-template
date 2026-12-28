package app.template.extension;

import java.util.ArrayList;

public final class RecentFilesPatch {
    private RecentFilesPatch() { }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static ArrayList prependRecentItem(ArrayList original) {
        ArrayList result = new ArrayList(original.size() + 2);
        result.add(new RecentNavigationItem());
        result.add(null); // Keep Recent visually separated at the very top.
        result.addAll(original);
        return result;
    }
}
