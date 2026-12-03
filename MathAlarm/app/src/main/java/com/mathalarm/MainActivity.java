package com.mathalarm;

import android.app.Activity;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    LinearLayout list;
    SharedPreferences sp;

    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }

    TextView label(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(14);
        t.setPadding(0, dp(12), 0, 0);
        return t;
    }

    Spinner spinner(String[] items, final String key, final int offset, int def) {
        Spinner s = new Spinner(this);
        s.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, items));
        s.setSelection(Math.max(0, Math.min(items.length - 1, sp.getInt(key, def) - offset)));
        s.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                sp.edit().putInt(key, pos + offset).apply();
            }
            @Override public void onNothingSelected(AdapterView<?> p) { }
        });
        return s;
    }

    static String fmt(int h, int m) {
        int hh = h % 12;
        if (hh == 0) hh = 12;
        return String.format(Locale.US, "%d:%02d %s", hh, m, h < 12 ? "AM" : "PM");
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        sp = getSharedPreferences(AlarmStore.PREFS, 0);
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        }

        android.widget.ScrollView sv = new android.widget.ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(24), dp(16), dp(16));
        sv.addView(root);

        TextView title = new TextView(this);
        title.setText("Math Alarm");
        title.setTextSize(28);
        root.addView(title);

        root.addView(label("Difficulty"));
        root.addView(spinner(new String[]{"Easy (add)", "Medium (multiply)", "Hard (multiply + add)"}, "diff", 0, 1));
        root.addView(label("Problems to solve before alarm stops"));
        root.addView(spinner(new String[]{"1", "2", "3", "4", "5"}, "count", 1, 1));

        Button add = new Button(this);
        add.setText("+ Add alarm");
        add.setOnClickListener(v -> new TimePickerDialog(this, (tp, h, m) -> {
            List<AlarmStore.Alarm> l = AlarmStore.load(this);
            AlarmStore.Alarm a = new AlarmStore.Alarm();
            a.id = AlarmStore.nextId(l);
            a.h = h; a.m = m; a.on = true;
            l.add(a);
            AlarmStore.save(this, l);
            toastIn(AlarmStore.schedule(this, a));
            refresh();
        }, 7, 0, false).show());
        root.addView(add);

        Button test = new Button(this);
        test.setText("Test alarm now");
        test.setOnClickListener(v -> AlarmService.start(this));
        root.addView(test);

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        root.addView(list);

        setContentView(sv);
        refresh();
    }

    void toastIn(long when) {
        long mins = Math.max(0, (when - System.currentTimeMillis()) / 60000);
        Toast.makeText(this, "Alarm rings in " + (mins / 60) + "h " + (mins % 60) + "m", Toast.LENGTH_SHORT).show();
    }

    void refresh() {
        list.removeAllViews();
        final List<AlarmStore.Alarm> alarms = AlarmStore.load(this);
        for (final AlarmStore.Alarm a : alarms) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(10), 0, dp(10));

            TextView t = new TextView(this);
            t.setText(fmt(a.h, a.m));
            t.setTextSize(30);
            t.setOnClickListener(v -> new TimePickerDialog(this, (tp, h, m) -> {
                a.h = h; a.m = m;
                AlarmStore.save(this, alarms);
                if (a.on) toastIn(AlarmStore.schedule(this, a));
                refresh();
            }, a.h, a.m, false).show());
            row.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            Switch sw = new Switch(this);
            sw.setChecked(a.on);
            sw.setOnCheckedChangeListener((bv, on) -> {
                a.on = on;
                AlarmStore.save(this, alarms);
                if (on) toastIn(AlarmStore.schedule(this, a)); else AlarmStore.cancel(this, a);
            });
            row.addView(sw);

            Button del = new Button(this);
            del.setText("Delete");
            del.setOnClickListener(v -> {
                AlarmStore.cancel(this, a);
                alarms.remove(a);
                AlarmStore.save(this, alarms);
                refresh();
            });
            row.addView(del);
            list.addView(row);
        }
    }
}
