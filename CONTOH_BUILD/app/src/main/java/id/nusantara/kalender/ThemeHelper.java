package id.nusantara.kalender;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;

/**
 * Pilihan tema: AUTO mengikuti sistem, LIGHT memaksa terang, DARK memaksa gelap.
 * Warna diambil dari values/colors.xml (terang) dan values-night/colors.xml (gelap).
 *
 * Penting: uiMode aplikasi dapat diubah oleh updateConfiguration. Karena itu AUTO
 * selalu mengembalikan uiMode ke nilai SISTEM (diambil dari Resources.getSystem()),
 * supaya tidak "nyangkut" di tema terakhir yang dipilih pengguna.
 */
public final class ThemeHelper {

    public static final int AUTO = 0;
    public static final int LIGHT = 1;
    public static final int DARK = 2;

    private ThemeHelper() {
    }

    /** Panggil SEBELUM super.onCreate(). */
    public static void apply(Activity activity) {
        int mode = mode(activity);
        int night = systemNight();

        if (mode == DARK) night = Configuration.UI_MODE_NIGHT_YES;
        else if (mode == LIGHT) night = Configuration.UI_MODE_NIGHT_NO;

        Resources resources = activity.getResources();
        Configuration config = new Configuration(resources.getConfiguration());
        config.uiMode = (config.uiMode & ~Configuration.UI_MODE_NIGHT_MASK) | night;
        resources.updateConfiguration(config, resources.getDisplayMetrics());

        activity.setTheme(night == Configuration.UI_MODE_NIGHT_YES
                ? R.style.AppThemeDark : R.style.AppTheme);
    }

    /** Apakah tampilan gelap yang sedang efektif (dipakai untuk mendeteksi perubahan). */
    public static boolean isDark(Context context) {
        int mode = mode(context);
        if (mode == DARK) return true;
        if (mode == LIGHT) return false;
        return systemNight() == Configuration.UI_MODE_NIGHT_YES;
    }

    /** Mode malam dari konfigurasi SISTEM, bukan dari resources aplikasi yang bisa diubah. */
    private static int systemNight() {
        return Resources.getSystem().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;
    }

    public static int mode(Context context) {
        return Prefs.getInt(context, Prefs.KEY_THEME, AUTO);
    }
}
