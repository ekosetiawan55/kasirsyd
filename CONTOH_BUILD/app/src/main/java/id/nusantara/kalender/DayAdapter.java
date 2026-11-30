package id.nusantara.kalender;

import android.content.Context;
import android.content.res.Resources;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import java.time.LocalDate;

/**
 * Adapter grid kalender bulanan.
 *
 * Semua data per sel (Hijriah, pasaran, libur, catatan) dihitung sekali saat bulan
 * berubah, bukan di getView. getView hanya mengikat nilai yang sudah jadi sehingga
 * scroll/fling terasa jauh lebih ringan.
 */
public class DayAdapter extends BaseAdapter {

    private final Context context;
    private final LocalDate today = LocalDate.now();
    private final Resources res;
    private final int colorOnAccent;
    private final int colorOnAccentTranslucent;
    private final int colorTextPrimary;
    private final int colorTextSecondary;
    private final int colorHoliday;

    private LocalDate month;          // tanggal 1 pada bulan yang ditampilkan
    private LocalDate selected;
    private int cells;
    private DayInfo[] infos;

    private boolean showHijri;
    private boolean showPasaran;
    private boolean showHolidays;

    public DayAdapter(Context context, LocalDate month, LocalDate selected,
                      boolean showHijri, boolean showPasaran, boolean showHolidays) {
        this.context = context;
        this.res = context.getResources();
        this.colorOnAccent = res.getColor(R.color.on_accent, null);
        this.colorOnAccentTranslucent = res.getColor(R.color.on_accent_translucent, null);
        this.colorTextPrimary = res.getColor(R.color.text_primary, null);
        this.colorTextSecondary = res.getColor(R.color.text_secondary, null);
        this.colorHoliday = res.getColor(R.color.holiday, null);
        setOptions(month, selected, showHijri, showPasaran, showHolidays);
    }

    /** Hitung ulang cache sel (dipanggil saat bulan/opsi berubah). */
    public void setOptions(LocalDate month, LocalDate selected,
                           boolean showHijri, boolean showPasaran, boolean showHolidays) {
        this.month = month.withDayOfMonth(1);
        this.selected = selected;
        this.showHijri = showHijri;
        this.showPasaran = showPasaran;
        this.showHolidays = showHolidays;

        int offset = CalendarData.sundayBasedDayOfWeek(this.month);
        int days = this.month.lengthOfMonth();
        this.cells = (int) Math.ceil((offset + days) / 7.0) * 7;
        this.infos = new DayInfo[cells];

        for (int i = 0; i < cells; i++) {
            DayInfo info = new DayInfo();
            int dayNumber = i - offset + 1;
            if (i >= offset && dayNumber <= days) {
                LocalDate date = this.month.withDayOfMonth(dayNumber);
                info.date = date;
                info.label = String.valueOf(dayNumber);
                info.hijri = showHijri ? CalendarData.hijriText(date) : "";
                info.extra = CalendarData.extraLabel(date, showPasaran, showHolidays);
                info.holiday = showHolidays && !CalendarData.holidays(date).isEmpty();
                info.weekend = CalendarData.isWeekend(date);
                info.hasNote = Prefs.hasNote(context, date);
            }
            infos[i] = info;
        }
        notifyDataSetChanged();
    }

    /** Perbarui penanda catatan tanpa menghitung ulang tanggal Hijriah/libur. */
    public void refreshNotes() {
        for (DayInfo info : infos) {
            if (info.date != null) info.hasNote = Prefs.hasNote(context, info.date);
        }
        notifyDataSetChanged();
    }

    public void setMonth(LocalDate newMonth) {
        LocalDate first = newMonth.withDayOfMonth(1);
        LocalDate newSelected = first.withDayOfMonth(
                Math.min(selected.getDayOfMonth(), first.lengthOfMonth()));
        setOptions(first, newSelected, showHijri, showPasaran, showHolidays);
    }

    public void setSelected(LocalDate date) {
        this.selected = date;
        notifyDataSetChanged();
    }

    public LocalDate getMonth() {
        return month;
    }

    public LocalDate getSelected() {
        return selected;
    }

    /** Tanggal untuk satu sel; null bila sel kosong. */
    public LocalDate getDate(int position) {
        if (position < 0 || position >= infos.length) return null;
        return infos[position].date;
    }

    @Override
    public int getCount() {
        return cells;
    }

    @Override
    public Object getItem(int position) {
        return getDate(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        View view = convertView;
        if (view == null) {
            view = LayoutInflater.from(context).inflate(R.layout.item_day, parent, false);
            holder = new ViewHolder(view);
            view.setTag(holder);
        } else {
            holder = (ViewHolder) view.getTag();
        }

        DayInfo info = infos[position];
        if (info.date == null) {
            holder.day.setText("");
            holder.hijri.setText("");
            holder.extra.setText("");
            holder.extra.setVisibility(View.GONE);
            holder.noteDot.setVisibility(View.GONE);
            setBackground(view, holder, R.drawable.bg_day_empty);
            view.setEnabled(false);
            return view;
        }

        view.setEnabled(true);
        holder.day.setText(info.label);
        holder.hijri.setText(info.hijri);
        holder.extra.setText(info.extra);
        holder.extra.setVisibility(info.extra.isEmpty() ? View.GONE : View.VISIBLE);
        holder.noteDot.setVisibility(info.hasNote ? View.VISIBLE : View.GONE);

        boolean isToday = info.date.equals(today);
        boolean isSelected = info.date.equals(selected);
        boolean isHoliday = info.holiday;
        boolean isWeekend = info.weekend;

        int background;
        if (isToday) {
            background = R.drawable.bg_day_today;
            holder.day.setTextColor(colorOnAccent);
            holder.hijri.setTextColor(colorOnAccentTranslucent);
            holder.extra.setTextColor(colorOnAccentTranslucent);
        } else {
            if (isSelected) background = R.drawable.bg_day_selected;
            else if (isHoliday) background = R.drawable.bg_day_holiday;
            else if (isWeekend) background = R.drawable.bg_day_weekend;
            else background = R.drawable.bg_day_normal;

            int color = isHoliday ? colorHoliday : colorTextPrimary;
            holder.day.setTextColor(color);
            holder.hijri.setTextColor(colorTextSecondary);
            holder.extra.setTextColor(color);
        }
        setBackground(view, holder, background);
        return view;
    }

    /** Hindari setBackgroundResource berulang untuk sel yang background-nya sama. */
    private static void setBackground(View view, ViewHolder holder, int resId) {
        if (holder.backgroundResId != resId) {
            view.setBackgroundResource(resId);
            holder.backgroundResId = resId;
        }
    }

    private static final class DayInfo {
        LocalDate date;
        String label = "";
        String hijri = "";
        String extra = "";
        boolean holiday;
        boolean weekend;
        boolean hasNote;
    }

    private static final class ViewHolder {
        final TextView day;
        final TextView hijri;
        final TextView extra;
        final TextView noteDot;
        int backgroundResId;

        ViewHolder(View view) {
            day = view.findViewById(R.id.day_number);
            hijri = view.findViewById(R.id.day_hijri);
            extra = view.findViewById(R.id.day_extra);
            noteDot = view.findViewById(R.id.note_dot);
            backgroundResId = -1;
        }
    }
}
