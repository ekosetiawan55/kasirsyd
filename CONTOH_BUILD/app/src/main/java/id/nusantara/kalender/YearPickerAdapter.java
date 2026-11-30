package id.nusantara.kalender;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

/** Grid 20 tahun untuk dialog "Lompat ke Tahun". */
public class YearPickerAdapter extends BaseAdapter {

    private final Context context;
    private final int[] years;
    private final int currentYear;

    public YearPickerAdapter(Context context, int startYear, int currentYear) {
        this.context = context;
        this.currentYear = currentYear;
        this.years = new int[20];
        for (int i = 0; i < years.length; i++) years[i] = startYear + i;
    }

    public int yearAt(int position) {
        return years[position];
    }

    @Override
    public int getCount() {
        return years.length;
    }

    @Override
    public Object getItem(int position) {
        return years[position];
    }

    @Override
    public long getItemId(int position) {
        return years[position];
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        TextView view;
        if (convertView == null) {
            view = (TextView) LayoutInflater.from(context)
                    .inflate(R.layout.item_year, parent, false);
        } else {
            view = (TextView) convertView;
        }
        int year = years[position];
        view.setText(String.valueOf(year));
        if (year == currentYear) {
            view.setBackgroundResource(R.drawable.bg_button_accent);
            view.setTextColor(context.getResources().getColor(R.color.on_accent, null));
        } else {
            view.setBackgroundResource(R.drawable.bg_button_outline);
            view.setTextColor(context.getResources().getColor(R.color.text_primary, null));
        }
        return view;
    }
}
