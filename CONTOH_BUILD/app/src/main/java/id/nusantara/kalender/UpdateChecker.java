package id.nusantara.kalender;

import android.app.Activity;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Pengecekan update dari GitHub Release tanpa dependensi pihak ketiga.
 *
 * Endpoint: https://api.github.com/repos/Syuhadak27/kalender-indonesia/releases/latest
 * Respons di-parse minimal (tag_name, html_url, name, body), lalu versi dibandingkan
 * dengan versionName aplikasi yang terpasang.
 */
public final class UpdateChecker {

    private static final String OWNER = "Syuhadak27";
    private static final String REPO = "kalender-indonesia";
    private static final String API =
            "https://api.github.com/repos/" + OWNER + "/" + REPO + "/releases/latest";

    private UpdateChecker() {
    }

    public interface Callback {
        void onResult(Result result);
    }

    public static final class Result {
        final boolean updateAvailable;
        final String latestVersion;
        final String releaseName;
        final String htmlUrl;
        final String apkUrl;
        final String notes;
        final String error;

        private Result(boolean updateAvailable, String latestVersion, String releaseName,
                       String htmlUrl, String apkUrl, String notes, String error) {
            this.updateAvailable = updateAvailable;
            this.latestVersion = latestVersion;
            this.releaseName = releaseName;
            this.htmlUrl = htmlUrl;
            this.apkUrl = apkUrl;
            this.notes = notes;
            this.error = error;
        }

        static Result error(String message) {
            return new Result(false, null, null, null, null, null, message);
        }
    }

    /** Jalankan pengecekan di background, hasil dikirim kembali di UI thread. */
    public static void check(Activity activity, Callback callback) {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            Result result;
            try {
                result = fetch(activity);
            } catch (Exception e) {
                String message = e.getMessage();
                result = Result.error(message == null ? e.getClass().getSimpleName() : message);
            }
            final Result finalResult = result;
            activity.runOnUiThread(() -> callback.onResult(finalResult));
            executor.shutdown();
        });
    }

    private static Result fetch(Activity activity) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(API).openConnection();
        try {
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(8000);
            connection.setRequestProperty("Accept", "application/vnd.github+json");
            connection.setRequestProperty("User-Agent", "Kalender-Nusantara-UpdateChecker");

            int code = connection.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) {
                if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                    return Result.error("Belum ada rilis di GitHub.");
                }
                return Result.error("GitHub merespons HTTP " + code);
            }

            String json = read(connection.getInputStream());
            String tag = jsonString(json, "tag_name");
            String htmlUrl = jsonString(json, "html_url");
            if (tag == null || htmlUrl == null) {
                return Result.error("Format respons GitHub tidak dikenali.");
            }

            String current = currentVersion(activity);
            boolean newer = isNewer(tag, current);
            String notes = jsonString(json, "body");
            if (notes != null && notes.length() > 400) notes = notes.substring(0, 400) + "…";
            String apkUrl = findApkAsset(json);
            return new Result(newer, tag, jsonString(json, "name"), htmlUrl, apkUrl, notes, null);
        } finally {
            connection.disconnect();
        }
    }

    private static String read(InputStream stream) throws Exception {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null && sb.length() < 262144) {
                sb.append(line).append('\n');
            }
        }
        return sb.toString();
    }

    /** Ambil satu nilai string dari JSON sederhana (escape dasar ditangani). */
    private static String jsonString(String json, String key) {
        String marker = "\"" + key + "\"";
        int at = json.indexOf(marker);
        if (at < 0) return null;
        int colon = json.indexOf(':', at + marker.length());
        if (colon < 0) return null;
        int quote = json.indexOf('"', colon + 1);
        if (quote < 0) return null;

        StringBuilder value = new StringBuilder();
        for (int i = quote + 1; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '"') break;
            if (c == '\\' && i + 1 < json.length()) {
                char next = json.charAt(++i);
                switch (next) {
                    case 'n': value.append('\n'); break;
                    case 'r': value.append('\r'); break;
                    case 't': value.append('\t'); break;
                    case '"': value.append('"'); break;
                    case '\\': value.append('\\'); break;
                    default: value.append(next);
                }
            } else {
                value.append(c);
            }
        }
        return value.toString();
    }

    /** Cari URL aset pertama yang berakhir dengan .apk pada objek assets[]. */
    static String findApkAsset(String json) {
        int from = 0;
        int at;
        while ((at = json.indexOf("\"browser_download_url\"", from)) >= 0) {
            String url = jsonString(json.substring(at), "browser_download_url");
            if (url != null && url.toLowerCase(Locale.ROOT).endsWith(".apk")) return url;
            from = at + 1;
        }
        return null;
    }

    private static String currentVersion(Activity activity) throws Exception {
        return activity.getPackageManager()
                .getPackageInfo(activity.getPackageName(), 0).versionName;
    }

    /** Bandingkan versi numerik, mengabaikan awalan "v" dan suffix non-angka. */
    static boolean isNewer(String latest, String current) {
        int[] a = numbers(latest);
        int[] b = numbers(current);
        for (int i = 0; i < 3; i++) {
            if (a[i] != b[i]) return a[i] > b[i];
        }
        return false;
    }

    private static int[] numbers(String version) {
        int[] out = new int[3];
        String cleaned = version.replaceAll("[^0-9.]", "");
        String[] parts = cleaned.split("\\.");
        for (int i = 0; i < parts.length && i < 3; i++) {
            try {
                out[i] = Integer.parseInt(parts[i]);
            } catch (NumberFormatException ignored) {
                out[i] = 0;
            }
        }
        return out;
    }
}
