package app.template.extension;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.TypedArray;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import android.graphics.Color;
import android.graphics.Typeface;
import android.webkit.MimeTypeMap;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Simple standalone Recent screen injected by the Morphe patch. */
public final class RecentFilesActivity extends Activity {
    private static final int MAX_FILES = 500;
    private static final int MAX_ROWS_TO_SCAN = 10000;
    private static final String FILE_PROVIDER_SUFFIX = ".file_provider";

    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private RecentAdapter adapter;
    private TextView status;
    private int requestId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setTitle("Recent");

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(themeColor(android.R.attr.colorBackground, Color.WHITE));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(12), dp(8), dp(12), dp(8));

        TextView back = new TextView(this);
        back.setText("‹");
        back.setTextSize(TypedValue.COMPLEX_UNIT_SP, 34);
        back.setGravity(Gravity.CENTER);
        back.setContentDescription("Back");
        header.addView(back, new LinearLayout.LayoutParams(dp(44), dp(48)));
        back.setOnClickListener(v -> finish());

        TextView title = new TextView(this);
        title.setText("Recent files");
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setTextColor(themeColor(android.R.attr.textColorPrimary, Color.BLACK));
        header.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        Button refresh = new Button(this);
        refresh.setText("Refresh");
        refresh.setOnClickListener(v -> loadRecentFiles());
        header.addView(refresh);
        root.addView(header);

        status = new TextView(this);
        status.setText("Most recently modified files on this device");
        status.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        status.setTextColor(themeColor(android.R.attr.textColorSecondary, Color.DKGRAY));
        status.setPadding(dp(16), dp(4), dp(16), dp(8));
        root.addView(status);

        ListView list = new ListView(this);
        list.setDividerHeight(dp(1));
        adapter = new RecentAdapter();
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) -> openEntry(adapter.getItem(position)));
        root.addView(list, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1
        ));
        setContentView(root);
        loadRecentFiles();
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
                    (result.isEmpty() ? "No recent files found." : result.size() + " recent files · newest first"));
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
            String encodedFileUri = Uri.encode(Uri.fromFile(file).toString());
            Uri contentUri = new Uri.Builder()
                .scheme("content")
                .authority(getPackageName() + FILE_PROVIDER_SUFFIX)
                .encodedPath("/" + encodedFileUri)
                .build();
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(contentUri,
                TextUtils.isEmpty(entry.mimeType) ? guessMimeType(entry.path) : entry.mimeType);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(intent);
        } catch (ActivityNotFoundException exception) {
            Toast.makeText(this, "No app can open this file.", Toast.LENGTH_SHORT).show();
        } catch (Exception exception) {
            Toast.makeText(this, "Could not open this file.", Toast.LENGTH_SHORT).show();
        }
    }

    private int themeColor(int attribute, int fallback) {
        TypedArray values = obtainStyledAttributes(new int[] { attribute });
        try {
            return values.getColor(0, fallback);
        } finally {
            values.recycle();
        }
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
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

    private final class RecentAdapter extends BaseAdapter {
        private final List<FileEntry> values = new ArrayList<>();
        private final SimpleDateFormat dateFormat = new SimpleDateFormat("MMM d · HH:mm", Locale.getDefault());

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
            LinearLayout row = new LinearLayout(RecentFilesActivity.this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(dp(16), dp(10), dp(16), dp(10));

            FileEntry entry = getItem(position);
            TextView name = new TextView(RecentFilesActivity.this);
            name.setText(entry.name);
            name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            name.setSingleLine(true);
            name.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
            name.setTextColor(themeColor(android.R.attr.textColorPrimary, Color.BLACK));
            row.addView(name);

            TextView details = new TextView(RecentFilesActivity.this);
            String parentPath = new File(entry.path).getParent();
            String when = entry.modified > 0 ? dateFormat.format(new Date(entry.modified)) : "Date unavailable";
            details.setText((parentPath == null ? "" : parentPath + "  ·  ") + when);
            details.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            details.setSingleLine(true);
            details.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
            details.setTextColor(themeColor(android.R.attr.textColorSecondary, Color.DKGRAY));
            row.addView(details);
            return row;
        }
    }
}
