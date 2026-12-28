package app.template.extension;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.TypedArray;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.webkit.MimeTypeMap;
import android.widget.Toast;

import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Recent files screen using Material Files' app theme and visual conventions. */
public final class RecentFilesActivity extends Activity {
    private static final int MAX_FILES = 500;
    private static final int MAX_ROWS_TO_SCAN = 10000;

    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private RecentAdapter adapter;
    private TextView status;
    private int requestId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(resolveThemeColor("colorSurface", android.R.attr.colorBackground,
            Color.WHITE));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundColor(resolveThemeColor("colorAppBarSurface",
            android.R.attr.colorBackground, Color.WHITE));

        View toolbar = createNativeToolbar();
        header.addView(toolbar, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, actionBarSize()
        ));

        status = new TextView(this);
        status.setText("Recently modified files");
        status.setSingleLine(true);
        status.setEllipsize(TextUtils.TruncateAt.END);
        applyTextAppearance(status, "textAppearanceListItemSecondary", 14,
            android.R.attr.textColorSecondary);
        status.setPadding(dp(16), dp(4), dp(16), dp(10));
        header.addView(status, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        root.addView(header);

        ListView list = new ListView(this);
        list.setDivider(null);
        list.setDividerHeight(0);
        list.setCacheColorHint(Color.TRANSPARENT);
        list.setSelector(android.R.color.transparent);
        adapter = new RecentAdapter();
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) ->
            openEntry(adapter.getItem(position)));
        root.addView(list, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1
        ));

        // Android 15+ enforces edge-to-edge. Keep the app bar below the status
        // bar and the final list item above the navigation/gesture area.
        final int headerLeft = header.getPaddingLeft();
        final int headerTop = header.getPaddingTop();
        final int headerRight = header.getPaddingRight();
        final int headerBottom = header.getPaddingBottom();
        final int listLeft = list.getPaddingLeft();
        final int listTop = list.getPaddingTop();
        final int listRight = list.getPaddingRight();
        final int listBottom = list.getPaddingBottom();
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            header.setPadding(
                headerLeft + insets.getSystemWindowInsetLeft(),
                headerTop + insets.getSystemWindowInsetTop(),
                headerRight + insets.getSystemWindowInsetRight(),
                headerBottom
            );
            list.setPadding(
                listLeft + insets.getSystemWindowInsetLeft(),
                listTop,
                listRight + insets.getSystemWindowInsetRight(),
                listBottom + insets.getSystemWindowInsetBottom()
            );
            return insets.consumeSystemWindowInsets();
        });

        setContentView(root);
        root.requestApplyInsets();
        loadRecentFiles();
    }

    /**
     * Material Files already ships AppCompat Toolbar. Instantiate it by
     * reflection so this extension remains independent of app compile-time
     * implementation classes while still inheriting the app's toolbar style.
     */
    private View createNativeToolbar() {
        try {
            Class<?> toolbarClass = Class.forName("androidx.appcompat.widget.Toolbar");
            Constructor<?> constructor = toolbarClass.getConstructor(android.content.Context.class);
            Object toolbar = constructor.newInstance(this);
            toolbarClass.getMethod("setTitle", CharSequence.class).invoke(toolbar, "Recent files");

            Drawable backIcon = themedDrawable("homeAsUpIndicator", android.R.attr.homeAsUpIndicator);
            if (backIcon != null) {
                toolbarClass.getMethod("setNavigationIcon", Drawable.class).invoke(toolbar, backIcon);
            }
            toolbarClass.getMethod("setNavigationContentDescription", CharSequence.class)
                .invoke(toolbar, "Back");
            toolbarClass.getMethod("setNavigationOnClickListener", View.OnClickListener.class)
                .invoke(toolbar, (View.OnClickListener) view -> finish());

            Menu menu = (Menu) toolbarClass.getMethod("getMenu").invoke(toolbar);
            MenuItem refreshItem = menu.add(Menu.NONE, 1, Menu.NONE, "Refresh");
            Drawable refreshIcon = getResources().getDrawable(android.R.drawable.ic_popup_sync).mutate();
            refreshIcon.setTint(resolveThemeColor("colorControlNormal",
                android.R.attr.textColorPrimary, Color.WHITE));
            refreshItem.setIcon(refreshIcon);
            refreshItem.setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);

            Class<?> listenerClass = Class.forName(
                "androidx.appcompat.widget.Toolbar$OnMenuItemClickListener");
            Object listener = Proxy.newProxyInstance(
                listenerClass.getClassLoader(),
                new Class<?>[] { listenerClass },
                (proxy, method, args) -> {
                    if ("onMenuItemClick".equals(method.getName())) {
                        loadRecentFiles();
                        return true;
                    }
                    return null;
                }
            );
            toolbarClass.getMethod("setOnMenuItemClickListener", listenerClass)
                .invoke(toolbar, listener);

            View toolbarView = (View) toolbar;
            toolbarView.setBackgroundColor(resolveThemeColor("colorAppBarSurface",
                android.R.attr.colorBackground, Color.WHITE));
            return toolbarView;
        } catch (Exception ignored) {
            // Keep the screen functional if a future Material Files version
            // replaces AppCompat Toolbar with a different implementation.
            return createFallbackToolbar();
        }
    }

    private View createFallbackToolbar() {
        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setPadding(dp(8), 0, dp(8), 0);
        toolbar.setBackgroundColor(resolveThemeColor("colorAppBarSurface",
            android.R.attr.colorBackground, Color.WHITE));

        TextView back = new TextView(this);
        back.setText("‹");
        back.setTextSize(TypedValue.COMPLEX_UNIT_SP, 32);
        back.setGravity(Gravity.CENTER);
        back.setContentDescription("Back");
        back.setOnClickListener(view -> finish());
        toolbar.addView(back, new LinearLayout.LayoutParams(dp(48), dp(56)));

        TextView title = new TextView(this);
        title.setText("Recent files");
        title.setSingleLine(true);
        applyTextAppearance(title, "textAppearanceListItem", 20, android.R.attr.textColorPrimary);
        toolbar.addView(title, new LinearLayout.LayoutParams(0, dp(56), 1));

        TextView refresh = new TextView(this);
        refresh.setText("↻");
        refresh.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        refresh.setGravity(Gravity.CENTER);
        refresh.setContentDescription("Refresh");
        refresh.setOnClickListener(view -> loadRecentFiles());
        toolbar.addView(refresh, new LinearLayout.LayoutParams(dp(48), dp(56)));
        return toolbar;
    }

    private int actionBarSize() {
        TypedArray values = obtainStyledAttributes(new int[] { android.R.attr.actionBarSize });
        try {
            return values.getDimensionPixelSize(0, dp(56));
        } finally {
            values.recycle();
        }
    }

    private Drawable themedDrawable(String attributeName, int fallbackAttribute) {
        int attribute = getResources().getIdentifier(attributeName, "attr", getPackageName());
        if (attribute == 0) attribute = fallbackAttribute;
        if (attribute == 0) return null;
        TypedArray values = obtainStyledAttributes(new int[] { attribute });
        try {
            Drawable drawable = values.getDrawable(0);
            return drawable == null ? null : drawable.mutate();
        } catch (RuntimeException ignored) {
            return null;
        } finally {
            values.recycle();
        }
    }

    private int resolveThemeColor(String attributeName, int fallbackAttribute, int fallback) {
        int attribute = getResources().getIdentifier(attributeName, "attr", getPackageName());
        if (attribute == 0) attribute = fallbackAttribute;
        if (attribute == 0) return fallback;

        TypedValue value = new TypedValue();
        if (!getTheme().resolveAttribute(attribute, value, true)) return fallback;
        if (value.type >= TypedValue.TYPE_FIRST_COLOR_INT &&
            value.type <= TypedValue.TYPE_LAST_COLOR_INT) {
            return value.data;
        }
        if (value.resourceId != 0) {
            try {
                return getResources().getColor(value.resourceId);
            } catch (RuntimeException ignored) {
                return fallback;
            }
        }
        return fallback;
    }

    private void applyTextAppearance(TextView view, String attributeName,
                                     int fallbackSizeSp, int fallbackColorAttribute) {
        int attribute = getResources().getIdentifier(attributeName, "attr", getPackageName());
        TypedValue value = new TypedValue();
        if (attribute != 0 && getTheme().resolveAttribute(attribute, value, true) &&
            value.resourceId != 0) {
            try {
                view.setTextAppearance(this, value.resourceId);
                return;
            } catch (RuntimeException ignored) {
                // Fall through to a theme-colour fallback.
            }
        }
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, fallbackSizeSp);
        view.setTextColor(resolveThemeColor("", fallbackColorAttribute, Color.GRAY));
    }

    private Drawable selectableItemBackground() {
        TypedArray values = obtainStyledAttributes(
            new int[] { android.R.attr.selectableItemBackground });
        try {
            Drawable drawable = values.getDrawable(0);
            return drawable == null ? null : drawable.mutate();
        } finally {
            values.recycle();
        }
    }

    private void loadRecentFiles() {
        final int currentRequest = ++requestId;
        status.setText("Loading recent files…");
        worker.execute(() -> {
            List<FileEntry> loaded;
            String error = null;
            try {
                loaded = queryRecentFiles();
            } catch (SecurityException exception) {
                loaded = Collections.emptyList();
                error = "Storage access is unavailable. Grant Material Files access to all files in Android settings.";
            } catch (Exception exception) {
                loaded = Collections.emptyList();
                error = "Could not load recent files: " + exception.getClass().getSimpleName();
            }
            final List<FileEntry> result = loaded;
            final String errorText = error;
            runOnUiThread(() -> {
                if (isFinishing() || currentRequest != requestId) return;
                adapter.replace(result);
                status.setText(errorText != null ? errorText :
                    (result.isEmpty() ? "No recent files found." :
                        result.size() + " recent files · newest first"));
            });
        });
    }

    private List<FileEntry> queryRecentFiles() {
        List<FileEntry> result = new ArrayList<>();
        Uri collection = MediaStore.Files.getContentUri("external");
        String[] projection = new String[] {
            MediaStore.Files.FileColumns.DATA,
            MediaStore.Files.FileColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns.DATE_MODIFIED,
            MediaStore.Files.FileColumns.MIME_TYPE
        };
        String sortOrder = MediaStore.Files.FileColumns.DATE_MODIFIED + " DESC";

        Cursor cursor = getContentResolver().query(collection, projection, null, null, sortOrder);
        if (cursor == null) return result;
        try {
            int pathColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATA);
            int nameColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.DISPLAY_NAME);
            int modifiedColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATE_MODIFIED);
            int mimeColumn = cursor.getColumnIndex(MediaStore.Files.FileColumns.MIME_TYPE);
            int scanned = 0;
            while (cursor.moveToNext() && result.size() < MAX_FILES && scanned++ < MAX_ROWS_TO_SCAN) {
                if (pathColumn < 0 || cursor.isNull(pathColumn)) continue;
                String path = cursor.getString(pathColumn);
                if (TextUtils.isEmpty(path) || isJunkPath(path)) continue;

                File file = new File(path);
                if (!file.isFile() || !file.canRead()) continue;

                String name = nameColumn >= 0 && !cursor.isNull(nameColumn)
                    ? cursor.getString(nameColumn) : file.getName();
                long modified = file.lastModified();
                if (modified <= 0 && modifiedColumn >= 0 && !cursor.isNull(modifiedColumn)) {
                    modified = cursor.getLong(modifiedColumn) * 1000L;
                }
                String mime = mimeColumn >= 0 && !cursor.isNull(mimeColumn)
                    ? cursor.getString(mimeColumn) : guessMimeType(path);
                result.add(new FileEntry(path, name, mime, modified));
            }
        } finally {
            cursor.close();
        }

        Collections.sort(result, (left, right) -> Long.compare(right.modified, left.modified));
        return result;
    }

    private static boolean isJunkPath(String path) {
        String lower = path.toLowerCase(Locale.ROOT);
        if (lower.contains("/android/obb/")) return true;
        String[] segments = lower.split("/");
        if (segments.length == 0) return true;
        String name = segments[segments.length - 1];
        for (int i = 0; i < segments.length - 1; i++) {
            String segment = segments[i];
            if (segment.startsWith(".")) return true;
            if (isJunkDirectory(segment)) return true;
        }
        if (name.startsWith(".")) return true;
        if (name.equals(".ds_store") || name.equals(".nomedia") ||
            name.equals("desktop.ini") || name.equals("thumbs.db")) return true;
        if (name.startsWith(".pending-") || name.startsWith(".trashed-") ||
            name.startsWith("~$") || name.startsWith("._") || name.startsWith(".thumbdata")) return true;
        if (name.endsWith("~") || name.endsWith("-journal") ||
            name.endsWith("-shm") || name.endsWith("-wal")) return true;
        int dot = name.lastIndexOf('.');
        String extension = dot >= 0 ? name.substring(dot + 1) : "";
        return extension.equals("aria2") || extension.equals("crdownload") ||
            extension.equals("download") || extension.equals("lck") ||
            extension.equals("lock") || extension.equals("log") ||
            extension.equals("opdownload") || extension.equals("part") ||
            extension.equals("partial") || extension.equals("swo") ||
            extension.equals("swp") || extension.equals("temp") ||
            extension.equals("tmp") || extension.equals("xlog");
    }

    private static boolean isJunkDirectory(String name) {
        return name.equals(".cache") || name.equals(".temp") || name.equals(".thumbnails") ||
            name.equals(".tmp") || name.equals(".trash") || name.equals(".trashes") ||
            name.equals("cache") || name.equals("log") || name.equals("logs") ||
            name.equals("lost.dir") || name.equals("temp") || name.equals("tmp");
    }

    private static String guessMimeType(String path) {
        String extension = MimeTypeMap.getFileExtensionFromUrl(path);
        String type = TextUtils.isEmpty(extension) ? null :
            MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension.toLowerCase(Locale.ROOT));
        return type != null ? type : "application/octet-stream";
    }

    private void openEntry(FileEntry entry) {
        try {
            File file = new File(entry.path);
            String mimeType = TextUtils.isEmpty(entry.mimeType)
                ? guessMimeType(entry.path) : entry.mimeType;

            // Match Material Files' OpenFileActivity contract.
            Intent intent = new Intent("me.zhanghai.android.files.intent.action.OPEN_FILE");
            intent.setPackage(getPackageName());
            intent.setType(mimeType);
            intent.putExtra(getPackageName() + ".extra.PATH_URI", Uri.fromFile(file).toString());
            startActivity(intent);
        } catch (ActivityNotFoundException exception) {
            Toast.makeText(this, "Material Files could not open this file.", Toast.LENGTH_SHORT).show();
        } catch (Exception exception) {
            Toast.makeText(this, "Could not open this file.", Toast.LENGTH_SHORT).show();
        }
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private int fileIconResource(String mimeType) {
        String icon = "file_generic_icon";
        if ("inode/directory".equals(mimeType)) {
            icon = "file_directory_icon";
        } else if (mimeType == null) {
            icon = "file_generic_icon";
        } else if (mimeType.equals("application/pdf")) {
            icon = "file_pdf_icon";
        } else if (mimeType.equals("application/vnd.android.package-archive")) {
            icon = "file_apk_icon";
        } else if (mimeType.startsWith("image/")) {
            icon = "file_image_icon";
        } else if (mimeType.startsWith("audio/")) {
            icon = "file_audio_icon";
        } else if (mimeType.startsWith("video/")) {
            icon = "file_video_icon";
        } else if (mimeType.startsWith("text/")) {
            icon = "file_text_icon";
        } else if (mimeType.contains("zip") || mimeType.contains("rar") ||
                   mimeType.contains("tar") || mimeType.contains("gzip") ||
                   mimeType.contains("7z") || mimeType.contains("compressed")) {
            icon = "file_archive_icon";
        } else if (mimeType.contains("word") || mimeType.contains("msword")) {
            icon = "file_word_icon";
        } else if (mimeType.contains("sheet") || mimeType.contains("excel")) {
            icon = "file_excel_icon";
        } else if (mimeType.contains("presentation") || mimeType.contains("powerpoint")) {
            icon = "file_powerpoint_icon";
        } else if (mimeType.contains("json") || mimeType.contains("xml") ||
                   mimeType.contains("javascript")) {
            icon = "file_code_icon";
        }
        return getResources().getIdentifier(icon, "drawable", getPackageName());
    }

    @Override
    protected void onDestroy() {
        requestId++;
        worker.shutdownNow();
        super.onDestroy();
    }

    private static final class FileEntry {
        final String path;
        final String name;
        final String mimeType;
        final long modified;

        FileEntry(String path, String name, String mimeType, long modified) {
            this.path = path;
            this.name = name;
            this.mimeType = mimeType;
            this.modified = modified;
        }
    }

    private static final class RowHolder {
        ImageView icon;
        TextView name;
        TextView details;
    }

    private final class RecentAdapter extends BaseAdapter {
        private final List<FileEntry> values = new ArrayList<>();
        private final SimpleDateFormat dateFormat =
            new SimpleDateFormat("MMM d · HH:mm", Locale.getDefault());

        void replace(List<FileEntry> items) {
            values.clear();
            values.addAll(items);
            notifyDataSetChanged();
        }

        @Override public int getCount() { return values.size(); }
        @Override public FileEntry getItem(int position) { return values.get(position); }
        @Override public long getItemId(int position) { return position; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            LinearLayout row;
            RowHolder holder;
            if (convertView == null) {
                row = new LinearLayout(RecentFilesActivity.this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(12), 0, dp(16), 0);
                row.setMinimumHeight(dp(72));
                row.setBackground(selectableItemBackground());

                holder = new RowHolder();
                holder.icon = new ImageView(RecentFilesActivity.this);
                holder.icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                LinearLayout.LayoutParams iconParams =
                    new LinearLayout.LayoutParams(dp(24), dp(24));
                iconParams.setMargins(0, 0, dp(24), 0);
                row.addView(holder.icon, iconParams);

                LinearLayout textLayout = new LinearLayout(RecentFilesActivity.this);
                textLayout.setOrientation(LinearLayout.VERTICAL);
                textLayout.setGravity(Gravity.CENTER_VERTICAL);
                row.addView(textLayout, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1
                ));

                holder.name = new TextView(RecentFilesActivity.this);
                holder.name.setSingleLine(true);
                holder.name.setEllipsize(TextUtils.TruncateAt.END);
                applyTextAppearance(holder.name, "textAppearanceListItem", 16,
                    android.R.attr.textColorPrimary);
                textLayout.addView(holder.name);

                holder.details = new TextView(RecentFilesActivity.this);
                holder.details.setSingleLine(true);
                holder.details.setEllipsize(TextUtils.TruncateAt.MIDDLE);
                applyTextAppearance(holder.details, "textAppearanceListItemSecondary", 14,
                    android.R.attr.textColorSecondary);
                textLayout.addView(holder.details);

                row.setTag(holder);
            } else {
                row = (LinearLayout) convertView;
                holder = (RowHolder) row.getTag();
            }

            FileEntry entry = getItem(position);
            int iconResource = fileIconResource(entry.mimeType);
            if (iconResource != 0) {
                holder.icon.setImageResource(iconResource);
            } else {
                holder.icon.setImageResource(android.R.drawable.ic_menu_save);
            }
            holder.name.setText(entry.name);

            String parentPath = new File(entry.path).getParent();
            String when = entry.modified > 0
                ? dateFormat.format(new Date(entry.modified)) : "Date unavailable";
            holder.details.setText((parentPath == null ? "" : parentPath + "  ·  ") + when);
            return row;
        }
    }
}
