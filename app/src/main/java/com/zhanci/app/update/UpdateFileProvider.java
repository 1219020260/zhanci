package com.zhanci.app.update;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import java.io.File;
import java.io.FileNotFoundException;

/** 只向系统安装器暴露 cache/update/ciya-update.apk 的只读 Provider。 */
public final class UpdateFileProvider extends ContentProvider {

    public static final String AUTHORITY = "com.zhanci.app.updates";
    public static final String APK_NAME = "ciya-update.apk";
    private static final String PREFIX = "ciya-update-";

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        String name = uri == null ? null : uri.getLastPathSegment();
        if (name == null || !name.startsWith(PREFIX) || !name.endsWith(".apk")
                || name.contains("/") || name.contains("..")) {
            throw new FileNotFoundException("unknown update file");
        }
        if (getContext() == null) {
            throw new FileNotFoundException("no context");
        }
        File dir = new File(getContext().getCacheDir(), "update");
        File file = new File(dir, name);
        try {
            String dirPath = dir.getCanonicalPath();
            String filePath = file.getCanonicalPath();
            if (!filePath.startsWith(dirPath + File.separator) || !file.isFile()) {
                throw new FileNotFoundException("update file missing");
            }
        } catch (Exception e) {
            throw new FileNotFoundException("update file invalid");
        }
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public String getType(Uri uri) {
        return "application/vnd.android.package-archive";
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection,
                        String[] selectionArgs, String sortOrder) {
        return null;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        return 0;
    }
}
