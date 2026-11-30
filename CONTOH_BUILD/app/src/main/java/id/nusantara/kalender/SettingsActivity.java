package id.nusantara.kalender;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.widget.CheckBox;
import android.widget.RadioGroup;
import android.widget.Toast;

/** Pengaturan tampilan kalender. Perubahannya langsung dipakai saat kembali. */
public class SettingsActivity extends Activity {

    private CheckBox hijri;
    private CheckBox pasaran;
    private CheckBox holidays;
    private RadioGroup themeGroup;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.apply(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        setTitle(R.string.settings_title);

        Window window = getWindow();
        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(Color.TRANSPARENT);
        View decor = window.getDecorView();
        decor.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);

        hijri = findViewById(R.id.option_hijri);
        pasaran = findViewById(R.id.option_pasaran);
        holidays = findViewById(R.id.option_holidays);
        themeGroup = findViewById(R.id.theme_group);

        hijri.setChecked(Prefs.getBool(this, Prefs.KEY_SHOW_HIJRI, true));
        pasaran.setChecked(Prefs.getBool(this, Prefs.KEY_SHOW_PASARAN, true));
        holidays.setChecked(Prefs.getBool(this, Prefs.KEY_SHOW_HOLIDAYS, true));

        int mode = ThemeHelper.mode(this);
        if (mode == ThemeHelper.LIGHT) themeGroup.check(R.id.theme_light);
        else if (mode == ThemeHelper.DARK) themeGroup.check(R.id.theme_dark);
        else themeGroup.check(R.id.theme_auto);

        findViewById(R.id.save_settings).setOnClickListener(v -> {
            Prefs.setBool(this, Prefs.KEY_SHOW_HIJRI, hijri.isChecked());
            Prefs.setBool(this, Prefs.KEY_SHOW_PASARAN, pasaran.isChecked());
            Prefs.setBool(this, Prefs.KEY_SHOW_HOLIDAYS, holidays.isChecked());
            Prefs.setInt(this, Prefs.KEY_THEME, selectedMode());
            Toast.makeText(this, R.string.settings_saved, Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    private int selectedMode() {
        int id = themeGroup.getCheckedRadioButtonId();
        if (id == R.id.theme_light) return ThemeHelper.LIGHT;
        if (id == R.id.theme_dark) return ThemeHelper.DARK;
        return ThemeHelper.AUTO;
    }
}
