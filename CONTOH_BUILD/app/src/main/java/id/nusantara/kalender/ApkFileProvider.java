package id.nusantara.kalender;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.UriMatcher;
import android.database.Cursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import java.io.File;
import java.io.FileNotFoundException;

/**
 * ContentProvider minimal untuk memberi izin baca APK hasil unduhan ke installer
 * sistem (dibutuhkan sejak Android 7 / API 24). Tanpa AndroidX.
 */
public class ApkFileProvider extends ContentProvider {

    public static final String AUTHORITY = "id.nusantara.kalender.fileprovider";
    private static final UriMatcher MATCHER = new UriMatcher(UriMatcher.NO_MATCH);

    static {
        MATCHER.addURI(AUTHORITY, "apk/*", 1);
    }

    public static Uri uriFor(String fileName) {
        return Uri.parse("content://" + AUTHORITY + "/apk/" + fileName);
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (MATCHER.match(uri) != 1) throw new FileNotFoundException("Uri tidak dikenali");
        String name = uri.getLastPathSegment();
        if (name == null || name.contains("/") || name.contains("..")) {
            throw new FileNotFoundException("Nama berkas tidak valid");
        }
        File apk = new File(new File(getContext().getCacheDir(), "apk"), name);
        if (!apk.exists()) throw new FileNotFoundException("Berkas APK tidak ditemukan");
        return ParcelFileDescriptor.open(apk, ParcelFileDescriptor.MODE_READ_ONLY);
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
