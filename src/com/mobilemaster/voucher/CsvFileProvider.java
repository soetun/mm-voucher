package com.mobilemaster.voucher;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;

/**
 * Minimal file provider (no AndroidX in this app) so the
 * missing-code list can be shared as a real .csv attachment
 * instead of a huge text body that chat apps reject
 * (Manus limit 3000 chars, list was 21745 — v7.6).
 * Serves only files inside cacheDir/shared, read-only,
 * and only to apps the owner grants via the share intent.
 */
public final class CsvFileProvider extends ContentProvider {
    public static final String AUTHORITY =
            "com.mobilemaster.voucher.fileprovider";
    public static final String FILE_NAME = "missing-codes.csv";

    @Override public boolean onCreate() { return true; }

    private File resolve(Uri uri) throws FileNotFoundException {
        String name = uri.getLastPathSegment();
        if (name == null || !FILE_NAME.equals(name))
            throw new FileNotFoundException("unknown file");
        try {
            File dir = new File(getContext().getCacheDir(), "shared");
            File f = new File(dir, FILE_NAME);
            String dirPath = dir.getCanonicalPath();
            String filePath = f.getCanonicalPath();
            if (!filePath.startsWith(dirPath + File.separator))
                throw new FileNotFoundException("outside shared dir");
            return f;
        } catch (IOException e) {
            throw new FileNotFoundException(e.getMessage());
        }
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode)
            throws FileNotFoundException {
        if (mode != null && !mode.startsWith("r"))
            throw new FileNotFoundException("read only");
        return ParcelFileDescriptor.open(resolve(uri),
                ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection,
                        String[] selectionArgs, String sortOrder) {
        MatrixCursor cursor = new MatrixCursor(new String[]{
                OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE});
        try {
            File f = resolve(uri);
            cursor.addRow(new Object[]{FILE_NAME, f.length()});
        } catch (FileNotFoundException ignored) {
            // empty cursor
        }
        return cursor;
    }

    @Override public String getType(Uri uri) { return "text/csv"; }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        throw new UnsupportedOperationException("read only");
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection,
                      String[] selectionArgs) {
        throw new UnsupportedOperationException("read only");
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException("read only");
    }
}
