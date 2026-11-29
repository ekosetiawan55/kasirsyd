package id.nusantara.kalender;

import android.content.Context;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.chrono.HijrahDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoField;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Logika kalender murni: tanggal Masehi, Hijriah (Umm al-Qura lewat java.time),
 * Pasaran Jawa, dan daftar hari libur nasional yang paling umum.
 *
 * Catatan: tanggal Hijriah dan libur berbasis Hijriah bersifat perkiraan
 * (hisab). Penetapan resmi di Indonesia bisa berbeda karena rukyah/hisab
 * pemerintah, jadi tampilan diberi keterangan "perkiraan".
 */
public final class CalendarData {

    public static final String[] MONTHS = {
            "Januari", "Februari", "Maret", "April", "Mei", "Juni",
            "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    };

    public static final String[] WEEKDAYS = {
            "Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab"
    };

    /**
     * Urutan siklus 5 hari Pasaran Jawa, mengikuti konvensi aplikasi referensi:
     * 1970-01-01 = Wage, sehingga 2001-01-01 = Pahing (Senin Paing, Wikipedia Pancawara).
     */
    public static final String[] PASARAN = {"Wage", "Kliwon", "Legi", "Pahing", "Pon"};

    public static final String[] HIJRI_MONTHS = {
            "Muharram", "Safar", "Rabiul Awal", "Rabiul Akhir",
            "Jumadil Awal", "Jumadil Akhir", "Rajab", "Sya'ban",
            "Ramadan", "Syawal", "Dzulkaidah", "Dzulhijjah"
    };

    private static final DateTimeFormatter LONG_DATE =
            DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", new Locale("id", "ID"));

    private static final Map<LocalDate, String> IMLEK = new HashMap<>();

    static {
        // Imlek 2025-2030 (tanggal tetap, bukan hasil hisab di aplikasi ini).
        putImlek(2025, 1, 29);
        putImlek(2026, 2, 17);
        putImlek(2027, 2, 6);
        putImlek(2028, 1, 26);
        putImlek(2029, 2, 13);
        putImlek(2030, 2, 3);
    }

    private static void putImlek(int y, int m, int d) {
        IMLEK.put(LocalDate.of(y, m, d), "Tahun Baru Imlek");
    }

    private CalendarData() {
    }

    /** 1970-01-01 (Kamis) adalah "Wage"; siklus 5 hari berulang dari situ. */
    public static String pasaran(LocalDate date) {
        int index = (int) Math.floorMod(date.toEpochDay(), 5L);
        return PASARAN[index];
    }

    /** Posisi kolom untuk GridView yang minggunya dimulai pada Minggu. */
    public static int sundayBasedDayOfWeek(LocalDate date) {
        return date.getDayOfWeek().getValue() % 7;
    }

    public static boolean isWeekend(LocalDate date) {
        DayOfWeek day = date.getDayOfWeek();
        return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
    }

    public static String longDate(LocalDate date) {
        return LONG_DATE.format(date);
    }

    /** Contoh: "10 Rajab 1364 H". */
    public static String hijriText(LocalDate date) {
        HijrahDate hijri = HijrahDate.from(date);
        int day = hijri.get(ChronoField.DAY_OF_MONTH);
        int month = hijri.get(ChronoField.MONTH_OF_YEAR);
        int year = hijri.get(ChronoField.YEAR_OF_ERA);
        return day + " " + HIJRI_MONTHS[month - 1] + " " + year + " H";
    }

    /** Hari libur untuk satu tanggal; kosong bila bukan libur. */
    public static List<String> holidays(LocalDate date) {
        List<String> result = new ArrayList<>();

        // Libur nasional tetap.
        if (is(date, 1, 1)) result.add("Tahun Baru Masehi");
        if (is(date, 5, 1)) result.add("Hari Buruh");
        if (is(date, 6, 1)) result.add("Pancasila");
        if (is(date, 8, 17)) result.add("Hari Kemerdekaan");
        if (is(date, 12, 25)) result.add("Hari Natal");

        String imlek = IMLEK.get(date);
        if (imlek != null) result.add(imlek);

        // Libur berbasis Hijriah (perkiraan).
        HijrahDate hijri = HijrahDate.from(date);
        int hDay = hijri.get(ChronoField.DAY_OF_MONTH);
        int hMonth = hijri.get(ChronoField.MONTH_OF_YEAR);
        if (hMonth == 1 && hDay == 1) result.add("Tahun Baru Hijriah");
        if (hMonth == 3 && hDay == 12) result.add("Maulid Nabi");
        if (hMonth == 7 && hDay == 27) result.add("Isra Mikraj");
        if (hMonth == 10 && (hDay == 1 || hDay == 2)) result.add("Idul Fitri");
        if (hMonth == 12 && hDay == 10) result.add("Idul Adha");

        return result;
    }

    /** Satu baris ringkas untuk sel tanggal, mis. "Pon • Idul Fitri". */
    public static String extraLabel(LocalDate date, boolean showPasaran, boolean showHolidays) {
        List<String> parts = new ArrayList<>();
        if (showPasaran) parts.add(pasaran(date));
        if (showHolidays) parts.addAll(holidays(date));
        if (parts.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) sb.append(" • ");
            sb.append(parts.get(i));
        }
        return sb.toString();
    }

    /** Detail lengkap untuk panel bawah. */
    public static String detailText(Context context, LocalDate date,
                                    boolean showHijri, boolean showPasaran, boolean showHolidays) {
        StringBuilder sb = new StringBuilder();
        sb.append(longDate(date));
        if (showHijri) sb.append('\n').append("Hijriah: ").append(hijriText(date)).append(" (perkiraan)");
        if (showPasaran) sb.append('\n').append("Pasaran: ").append(pasaran(date));
        if (showHolidays) {
            List<String> holidays = holidays(date);
            sb.append('\n').append("Libur: ");
            if (holidays.isEmpty()) {
                sb.append("Tidak ada");
            } else {
                sb.append(android.text.TextUtils.join(", ", holidays));
            }
        }
        return sb.toString();
    }

    private static boolean is(LocalDate date, int month, int day) {
        return date.getMonthValue() == month && date.getDayOfMonth() == day;
    }

    /** Daftar nama hari libur (dipakai untuk legenda, urutan tetap). */
    public static String holidayLegend() {
        return Arrays.toString(new String[]{
                "Tahun Baru", "Imlek", "Buruh", "Pancasila",
                "Kemerdekaan", "Natal", "libur Hijriah (perkiraan)"
        });
    }
}
