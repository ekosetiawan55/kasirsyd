package id.nusantara.kalender;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.GestureDetector;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.ImageButton;
import android.widget.NumberPicker;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.LocalDate;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Layar utama: kalender bulanan + catatan per tanggal. Tanpa iklan & tanpa tracker. */
public class MainActivity extends Activity {

    private DayAdapter adapter;
    private GridView grid;
    private boolean monthAnimating;
    private boolean appliedDark;
    private TextView title;
    private TextView holidaySummary;

    private boolean showHijri;
    private boolean showPasaran;
    private boolean showHolidays;
    private boolean holidayExpanded;
    private AlertDialog yearDialog;
    private File pendingInstall;
    private ProgressDialog downloadProgress;
    private static final int REQ_INSTALL_PERMISSION = 42;

    private LocalDate selected = LocalDate.now();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.apply(this);
        super.onCreate(savedInstanceState);
        appliedDark = ThemeHelper.isDark(this);
        setContentView(R.layout.activity_main);
        applyEdgeToEdge();

        title = findViewById(R.id.month_year);
        holidaySummary = findViewById(R.id.holiday_summary);

        loadOptions();
        adapter = new DayAdapter(this, selected, selected, showHijri, showPasaran, showHolidays);

        grid = findViewById(R.id.calendar_grid);
        grid.setAdapter(adapter);
        grid.setOnItemClickListener((parent, view, position, id) -> {
            LocalDate date = adapter.getDate(position);
            if (date == null) return;
            selected = date;
            adapter.setSelected(date);
            showDateDialog(date);
        });

        findViewById(R.id.prev_month).setOnClickListener(v -> changeMonth(-1));
        findViewById(R.id.next_month).setOnClickListener(v -> changeMonth(1));
        findViewById(R.id.today_button).setOnClickListener(v -> goTo(LocalDate.now()));
        title.setOnClickListener(v -> showMonthYearPicker());

        //Ketuk ringkasan untuk melihat semua tanggal merah dalam bulan.
        holidaySummary.setOnClickListener(v -> {
            holidayExpanded = !holidayExpanded;
            holidaySummary.setMaxLines(holidayExpanded ? 1000 : 4);
        });

        //Geser kiri/kanan untuk bulan berikutnya/sebelumnya.
        GestureDetector detector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                if (e1 == null || e2 == null) return false;
                float dx = e2.getX() - e1.getX();
                float dy = e2.getY() - e1.getY();
                // Lebih responsif: geseran pendek atau cepat tetap terdeteksi.
                if (Math.abs(dx) > Math.abs(dy) * 1.2f
                        && (Math.abs(dx) > 60 || Math.abs(vx) > 700)) {
                    changeMonth(dx < 0 ? 1 : -1);
                    return true;
                }
                return false;
            }
        });
        // Pasang pada grid: DOWN/MOVE tetap diteruskan ke GridView (klik & scroll vertikal
        // tidak terganggu), hanya fling horizontal yang dikonsumsi di ACTION_UP.
        grid.setOnTouchListener((v, event) -> {
            boolean handled = detector.onTouchEvent(event);
            return event.getAction() == MotionEvent.ACTION_UP && handled;
        });

        ImageButton more = findViewById(R.id.more_button);
        more.setOnClickListener(this::showMenu);

        updateTitle();
        updateHolidaySummary();
    }

    /**
     * Layout memenuhi layar: background header masuk ke bawah status bar (ikon sinyal,
     * baterai, jam) dan konten bawah tidak tertutup navigation bar.
     */
    private void applyEdgeToEdge() {
        Window window = getWindow();
        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(Color.TRANSPARENT);
        View decor = window.getDecorView();
        decor.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);

        View root = findViewById(R.id.root_view);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(),
                    insets.getSystemWindowInsetBottom());
            return insets;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (ThemeHelper.isDark(this) != appliedDark) {
            recreate();
            return;
        }
        loadOptions();
        if (adapter != null) {
            adapter.setOptions(adapter.getMonth(), selected, showHijri, showPasaran, showHolidays);
        }
        updateHolidaySummary();
    }

    private void loadOptions() {
        showHijri = Prefs.getBool(this, Prefs.KEY_SHOW_HIJRI, true);
        showPasaran = Prefs.getBool(this, Prefs.KEY_SHOW_PASARAN, true);
        showHolidays = Prefs.getBool(this, Prefs.KEY_SHOW_HOLIDAYS, true);
    }

    /** Pindah bulan dengan transisi geser + fade yang halus (hardware-accelerated). */
    private void changeMonth(int direction) {
        if (monthAnimating) {
            // Geseran cepat berturut-turut: batalkan animasi dan terapkan langsung.
            grid.animate().cancel();
            grid.setAlpha(1f);
            grid.setTranslationX(0f);
            monthAnimating = false;
            applyGoTo(adapter.getMonth().plusMonths(direction));
            return;
        }
        monthAnimating = true;
        float travel = 56f * (direction > 0 ? -1f : 1f);
        grid.animate().cancel();
        grid.setAlpha(1f);
        grid.setTranslationX(0f);
        grid.animate()
                .alpha(0f)
                .translationX(travel)
                .setDuration(110)
                .withEndAction(() -> {
                    applyGoTo(adapter.getMonth().plusMonths(direction));
                    grid.setAlpha(0f);
                    grid.setTranslationX(-travel);
                    grid.animate()
                            .alpha(1f)
                            .translationX(0f)
                            .setDuration(170)
                            .withEndAction(() -> monthAnimating = false)
                            .start();
                })
                .start();
    }

    /** Navigasi langsung (tombol hari ini / pemilih bulan) tanpa animasi. */
    private void goTo(LocalDate date) {
        grid.animate().cancel();
        grid.setAlpha(1f);
        grid.setTranslationX(0f);
        monthAnimating = false;
        applyGoTo(date);
    }

    private void applyGoTo(LocalDate date) {
        selected = date;
        adapter.setMonth(date);
        updateTitle();
        updateHolidaySummary();
    }

    private void updateTitle() {
        LocalDate month = adapter.getMonth();
        title.setText(CalendarData.MONTHS[month.getMonthValue() - 1] + " " + month.getYear());
    }

    /** Dialog tanggal: detail + catatan, dibuka saat tanggal diklik. */
    private void showDateDialog(LocalDate date) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_date_note, null);
        TextView titleText = view.findViewById(R.id.dialog_date_title);
        TextView detailText = view.findViewById(R.id.dialog_date_details);
        EditText editor = view.findViewById(R.id.dialog_note_editor);

        titleText.setText(CalendarData.longDate(date));
        StringBuilder info = new StringBuilder();
        if (showHijri) info.append("Hijriah: ").append(CalendarData.hijriText(date))
                .append(" (perkiraan)\n");
        if (showPasaran) info.append("Pasaran: ").append(CalendarData.pasaran(date)).append('\n');
        if (showHolidays) {
            info.append("Libur: ");
            java.util.List<String> holidays = CalendarData.holidays(date);
            info.append(holidays.isEmpty() ? "Tidak ada"
                    : android.text.TextUtils.join(", ", holidays));
        }
        detailText.setText(info.toString());
        editor.setText(Prefs.getNote(this, date));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(view)
                .create();
        view.findViewById(R.id.dialog_save_note).setOnClickListener(v -> {
            Prefs.saveNote(this, date, editor.getText().toString());
            adapter.refreshNotes();
            Toast.makeText(this, R.string.note_saved, Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        });
        view.findViewById(R.id.dialog_close).setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    /** Daftar tanggal merah sebulan penuh, seperti halaman tanggalan fisik. */
    private void updateHolidaySummary() {
        if (!showHolidays) {
            holidaySummary.setText(R.string.holiday_disabled);
            return;
        }
        LocalDate month = adapter.getMonth();
        String shortMonth = CalendarData.MONTHS[month.getMonthValue() - 1].substring(0, 3);
        StringBuilder sb = new StringBuilder();
        int count = 0;
        for (int day = 1; day <= month.lengthOfMonth(); day++) {
            LocalDate date = month.withDayOfMonth(day);
            for (String name : CalendarData.holidays(date)) {
                if (count > 0) sb.append('\n');
                sb.append("• ").append(day).append(' ').append(shortMonth)
                        .append("  —  ").append(name);
                count++;
            }
        }
        if (count == 0) sb.append(getString(R.string.holiday_empty));
        holidaySummary.setText(sb.toString());
        holidaySummary.setMaxLines(holidayExpanded ? 1000 : 4);
    }

    private void showMonthYearPicker() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_month_year, null);
        NumberPicker month = view.findViewById(R.id.picker_month);
        NumberPicker year = view.findViewById(R.id.picker_year);

        month.setMinValue(1);
        month.setMaxValue(12);
        month.setDisplayedValues(CalendarData.MONTHS);
        month.setValue(adapter.getMonth().getMonthValue());
        month.setWrapSelectorWheel(false);

        year.setMinValue(1945);
        year.setMaxValue(2100);
        year.setValue(adapter.getMonth().getYear());
        year.setWrapSelectorWheel(false);

        new AlertDialog.Builder(this)
                .setTitle(R.string.change_month_year)
                .setView(view)
                .setPositiveButton(R.string.atur, (dialog, which) ->
                        goTo(LocalDate.of(year.getValue(), month.getValue(), 1)))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    /** Lompat cepat ke tahun mana pun lewat grid 20 tahun. */
    private void showYearPicker() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_year_picker, null);
        TextView range = view.findViewById(R.id.year_range_label);
        GridView yearGrid = view.findViewById(R.id.year_grid);

        int current = adapter.getMonth().getYear();
        int start = (current / 20) * 20;
        if (start < 1945) start = 1945;
        if (start > 2081) start = 2081;

        final int[] page = {start};
        Runnable render = () -> {
            yearGrid.setAdapter(new YearPickerAdapter(this, page[0], current));
            range.setText(getString(R.string.year_range, page[0], page[0] + 19));
        };
        render.run();

        view.findViewById(R.id.year_prev_page).setOnClickListener(v -> {
            page[0] = Math.max(1945, page[0] - 20);
            render.run();
        });
        view.findViewById(R.id.year_next_page).setOnClickListener(v -> {
            page[0] = Math.min(2081, page[0] + 20);
            render.run();
        });
        yearGrid.setOnItemClickListener((parent, v, position, id) -> {
            int year = ((YearPickerAdapter) parent.getAdapter()).yearAt(position);
            goTo(LocalDate.of(year, adapter.getMonth().getMonthValue(), 1));
            if (yearDialog != null) yearDialog.dismiss();
        });

        yearDialog = new AlertDialog.Builder(this)
                .setTitle(R.string.jump_year)
                .setView(view)
                .setNegativeButton(R.string.cancel, null)
                .create();
        yearDialog.show();
    }

    private void showMenu(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.inflate(R.menu.menu_main);
        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.action_update) {
                showUpdateDialog();
                return true;
            }
            if (id == R.id.action_jump_year) {
                showYearPicker();
                return true;
            }
            if (id == R.id.action_settings) {
                startActivity(new Intent(this, SettingsActivity.class));
                return true;
            }
            if (id == R.id.action_about) {
                showAboutDialog();
                return true;
            }
            return false;
        });
        popup.show();
    }

    /** Cek rilis terbaru dari GitHub Release. */
    private void showUpdateDialog() {
        AlertDialog waiting = new AlertDialog.Builder(this)
                .setTitle(R.string.check_update)
                .setMessage(R.string.update_checking)
                .setCancelable(false)
                .create();
        waiting.show();

        UpdateChecker.check(this, result -> {
            waiting.dismiss();
            if (result.error != null) {
                new AlertDialog.Builder(this)
                        .setTitle(R.string.check_update)
                        .setMessage(getString(R.string.update_error, result.error))
                        .setPositiveButton(R.string.close, null)
                        .show();
                return;
            }
            if (!result.updateAvailable) {
                new AlertDialog.Builder(this)
                        .setTitle(R.string.check_update)
                        .setMessage(getString(R.string.update_up_to_date, result.latestVersion))
                        .setPositiveButton(R.string.close, null)
                        .show();
                return;
            }
            String installed;
            try {
                installed = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            } catch (Exception e) {
                installed = "?";
            }
            String notes = (result.notes == null || result.notes.trim().isEmpty())
                    ? getString(R.string.update_no_notes) : result.notes;
            new AlertDialog.Builder(this)
                    .setTitle(R.string.update_available_title)
                    .setMessage(getString(R.string.update_available_message,
                            result.latestVersion, installed, notes))
                    .setPositiveButton(R.string.update_download_install, (dialog, which) -> {
                        if (result.apkUrl == null) {
                            new AlertDialog.Builder(this)
                                    .setTitle(R.string.check_update)
                                    .setMessage(R.string.update_no_apk)
                                    .setPositiveButton(R.string.update_open_release, (d, w) ->
                                            startActivity(new Intent(Intent.ACTION_VIEW,
                                                    Uri.parse(result.htmlUrl))))
                                    .setNegativeButton(R.string.close, null)
                                    .show();
                        } else {
                            downloadAndInstall(result.apkUrl, result.latestVersion);
                        }
                    })
                    .setNeutralButton(R.string.update_open_release, (dialog, which) ->
                            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(result.htmlUrl))))
                    .setNegativeButton(R.string.close, null)
                    .show();
        });
    }

    /** Unduh APK aset rilis lalu langsung memanggil installer sistem. */
    private void downloadAndInstall(String apkUrl, String version) {
        downloadProgress = new ProgressDialog(this);
        downloadProgress.setTitle(R.string.check_update);
        downloadProgress.setMessage(getString(R.string.update_downloading));
        downloadProgress.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);
        downloadProgress.setMax(100);
        downloadProgress.setCancelable(false);
        downloadProgress.show();

        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            try {
                File apk = downloadApk(apkUrl, version);
                runOnUiThread(() -> {
                    if (downloadProgress != null) downloadProgress.dismiss();
                    installApk(apk);
                });
            } catch (Exception e) {
                String message = e.getMessage();
                final String error = message == null ? e.getClass().getSimpleName() : message;
                runOnUiThread(() -> {
                    if (downloadProgress != null) downloadProgress.dismiss();
                    new AlertDialog.Builder(this)
                            .setTitle(R.string.check_update)
                            .setMessage(getString(R.string.update_download_failed, error))
                            .setPositiveButton(R.string.close, null)
                            .show();
                });
            } finally {
                executor.shutdown();
            }
        });
    }

    private File downloadApk(String urlString, String version) throws Exception {
        String safeVersion = version.replaceAll("[^A-Za-z0-9._-]", "_");
        File dir = new File(getCacheDir(), "apk");
        if (!dir.exists() && !dir.mkdirs()) throw new Exception("Gagal membuat folder unduhan");
        File output = new File(dir, "update-" + safeVersion + ".apk");
        if (output.exists() && !output.delete()) throw new Exception("Gagal menimpa APK lama");

        HttpURLConnection connection = (HttpURLConnection) new URL(urlString).openConnection();
        try {
            connection.setInstanceFollowRedirects(true);
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(15000);
            connection.setRequestProperty("User-Agent", "Kalender-Nusantara-UpdateChecker");
            int code = connection.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) {
                throw new Exception("HTTP " + code + " saat mengunduh APK");
            }
            long total = connection.getContentLengthLong();
            int readTotal = 0;
            byte[] buffer = new byte[8192];
            try (InputStream raw = new BufferedInputStream(connection.getInputStream());
                 FileOutputStream out = new FileOutputStream(output)) {
                int read;
                while ((read = raw.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                    readTotal += read;
                    if (total > 0) {
                        final int percent = (int) (readTotal * 100 / total);
                        runOnUiThread(() -> {
                            if (downloadProgress != null && downloadProgress.isShowing()) {
                                downloadProgress.setProgress(Math.min(percent, 100));
                            }
                        });
                    }
                }
            }
        } finally {
            connection.disconnect();
        }
        return output;
    }

    private void installApk(File apk) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                && !getPackageManager().canRequestPackageInstalls()) {
            pendingInstall = apk;
            new AlertDialog.Builder(this)
                    .setTitle(R.string.check_update)
                    .setMessage(R.string.update_install_permission)
                    .setPositiveButton(R.string.update_settings, (dialog, which) -> {
                        Intent intent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                Uri.parse("package:" + getPackageName()));
                        startActivityForResult(intent, REQ_INSTALL_PERMISSION);
                    })
                    .setNegativeButton(R.string.close, null)
                    .show();
            return;
        }
        launchInstaller(apk);
    }

    private void launchInstaller(File apk) {
        Intent intent = new Intent(Intent.ACTION_INSTALL_PACKAGE);
        intent.setDataAndType(ApkFileProvider.uriFor(apk.getName()),
                "application/vnd.android.package-archive");
        intent.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_INSTALL_PERMISSION && pendingInstall != null) {
            File apk = pendingInstall;
            pendingInstall = null;
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O
                    || getPackageManager().canRequestPackageInstalls()) {
                launchInstaller(apk);
            } else {
                Toast.makeText(this, R.string.update_install_permission, Toast.LENGTH_LONG).show();
            }
        }
    }

    private void showAboutDialog() {
        String version;
        try {
            version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            version = "?";
        }
        String message = getString(R.string.about_message, version);
        new AlertDialog.Builder(this)
                .setTitle(R.string.app_name)
                .setMessage(message)
                .setPositiveButton(R.string.close, null)
                .show();
    }
}
