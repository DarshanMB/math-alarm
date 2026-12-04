package com.mathalarm;

import android.app.Activity;
import android.app.TimePickerDialog;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    static final int BG_DARK = Color.parseColor("#0B0F17");
    static final int CARD_BG = Color.parseColor("#151C2C");
    static final int ACCENT_RED = Color.parseColor("#FF3B4E");
    static final int ACCENT_AMBER = Color.parseColor("#FFB800");
    static final int TEXT_MUTED = Color.parseColor("#9AA4B2");

    LinearLayout list;
    TextView nextBanner;
    SharedPreferences sp;

    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }

    GradientDrawable cardBg(int fillColor, int strokeColor, float radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fillColor);
        gd.setCornerRadius(dp((int) radiusDp));
        if (strokeColor != Color.TRANSPARENT) {
            gd.setStroke(dp(1), strokeColor);
        }
        return gd;
    }

    TextView label(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(TEXT_MUTED);
        t.setTextSize(13);
        t.setPadding(0, dp(10), 0, dp(4));
        return t;
    }

    Spinner spinner(String[] items, final String key, final int offset, int def) {
        Spinner s = new Spinner(this);
        ArrayAdapter<String> ad = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, items);
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        s.setAdapter(ad);
        s.setBackground(cardBg(Color.parseColor("#1D273B"), Color.parseColor("#2B3852"), 10));
        s.setPadding(dp(10), dp(10), dp(10), dp(10));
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

        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(BG_DARK);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(20), dp(16), dp(28));
        sv.addView(root);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, 0, 0, dp(12));

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic_alarm_logo);
        header.addView(logo, new LinearLayout.LayoutParams(dp(52), dp(52)));

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        titleCol.setPadding(dp(12), 0, 0, 0);

        TextView title = new TextView(this);
        title.setText("MATH ALARM PRO");
        title.setTextColor(Color.WHITE);
        title.setTextSize(22);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        titleCol.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Heavy-sleeper siren & math wake-up");
        sub.setTextColor(ACCENT_AMBER);
        sub.setTextSize(13);
        titleCol.addView(sub);

        header.addView(titleCol);
        root.addView(header);

        nextBanner = new TextView(this);
        nextBanner.setTextColor(Color.WHITE);
        nextBanner.setTextSize(14);
        nextBanner.setPadding(dp(14), dp(12), dp(14), dp(12));
        nextBanner.setBackground(cardBg(CARD_BG, Color.parseColor("#27344D"), 12));
        root.addView(nextBanner);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(0, dp(12), 0, dp(6));

        Button add = new Button(this);
        add.setText("+ Add Alarm");
        add.setTextColor(Color.WHITE);
        add.setBackground(cardBg(ACCENT_RED, Color.TRANSPARENT, 12));
        add.setOnClickListener(v -> new TimePickerDialog(this, (tp, h, m) -> {
            List<AlarmStore.Alarm> l = AlarmStore.load(this);
            AlarmStore.Alarm a = new AlarmStore.Alarm();
            a.id = AlarmStore.nextId(l);
            a.h = h; a.m = m; a.on = true;
            l.add(a);
            AlarmStore.save(this, l);
            toastIn(AlarmStore.schedule(this, a));
            refresh();
        }, 6, 0, false).show());
        LinearLayout.LayoutParams addLp = new LinearLayout.LayoutParams(0, dp(48), 1f);
        addLp.setMargins(0, 0, dp(8), 0);
        actions.addView(add, addLp);

        Button test = new Button(this);
        test.setText("Test Siren");
        test.setTextColor(Color.parseColor("#0B0F17"));
        test.setBackground(cardBg(ACCENT_AMBER, Color.TRANSPARENT, 12));
        test.setOnClickListener(v -> AlarmService.start(this, false));
        actions.addView(test, new LinearLayout.LayoutParams(0, dp(48), 1f));

        root.addView(actions);

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, dp(6), 0, dp(8));
        root.addView(list);

        LinearLayout cfg = new LinearLayout(this);
        cfg.setOrientation(LinearLayout.VERTICAL);
        cfg.setPadding(dp(14), dp(12), dp(14), dp(16));
        cfg.setBackground(cardBg(CARD_BG, Color.parseColor("#243047"), 14));

        TextView cfgTitle = new TextView(this);
        cfgTitle.setText("Wake-Up Challenge & Siren");
        cfgTitle.setTextColor(Color.WHITE);
        cfgTitle.setTextSize(16);
        cfgTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        cfg.addView(cfgTitle);

        cfg.addView(label("Siren / Sound Mode"));
        cfg.addView(spinner(new String[]{
                "Phone Default Alarm",
                "Air Raid Siren (Loud Wail)",
                "Emergency Klaxon (Dual Tone)",
                "High-Pitch Piercing Horn",
                "Police / Ambulance Yelp Sweep",
                "Submarine Sonar Ping + Pulse",
                "Rapid Digital Panic Beep",
                "Heavy Foghorn / Deep Rumble",
                "Phone Default Ringtone"
        }, "sound_mode", 0, 1));

        cfg.addView(label("Math Difficulty"));
        cfg.addView(spinner(new String[]{
                "Easy (Addition)",
                "Medium (Multiplication)",
                "Hard (Multiply + Add)"
        }, "diff", 0, 1));

        cfg.addView(label("Problems Required to Stop"));
        cfg.addView(spinner(new String[]{"1", "2", "3", "4", "5"}, "count", 1, 2));

        cfg.addView(label("Snooze Allowance (Harder Math on Snooze)"));
        cfg.addView(spinner(new String[]{
                "Disabled (No Snooze)",
                "Max 1 Snooze (5 min)",
                "Max 2 Snoozes (5 min)"
        }, "snooze_max", 0, 1));

        Switch vibSw = new Switch(this);
        vibSw.setText("Strong Vibration");
        vibSw.setTextColor(Color.WHITE);
        vibSw.setChecked(sp.getBoolean("vibrate", true));
        vibSw.setPadding(0, dp(14), 0, 0);
        vibSw.setOnCheckedChangeListener((bv, checked) -> sp.edit().putBoolean("vibrate", checked).apply());
        cfg.addView(vibSw);

        root.addView(cfg);

        setContentView(sv);
        refresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    void toastIn(long when) {
        long mins = Math.max(0, (when - System.currentTimeMillis()) / 60000);
        Toast.makeText(this, "Rings in " + (mins / 60) + "h " + (mins % 60) + "m", Toast.LENGTH_SHORT).show();
    }

    void updateNextBanner(List<AlarmStore.Alarm> alarms) {
        long earliest = Long.MAX_VALUE;
        AlarmStore.Alarm nextAlarm = null;
        for (AlarmStore.Alarm a : alarms) {
            if (!a.on) continue;
            long t = AlarmStore.computeNextMillis(a);
            if (t < earliest) {
                earliest = t;
                nextAlarm = a;
            }
        }
        if (nextAlarm == null) {
            nextBanner.setText("No active daily alarms");
        } else {
            long mins = Math.max(0, (earliest - System.currentTimeMillis()) / 60000);
            nextBanner.setText(String.format(Locale.US, "Next alarm: %s  •  in %dh %dm",
                    fmt(nextAlarm.h, nextAlarm.m), mins / 60, mins % 60));
        }
    }

    void refresh() {
        list.removeAllViews();
        final List<AlarmStore.Alarm> alarms = AlarmStore.load(this);
        updateNextBanner(alarms);

        for (final AlarmStore.Alarm a : alarms) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(14), dp(12), dp(12), dp(12));
            row.setBackground(cardBg(CARD_BG, a.on ? Color.parseColor("#35486B") : Color.parseColor("#1D2638"), 12));

            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rowLp.setMargins(0, 0, 0, dp(8));

            LinearLayout timeCol = new LinearLayout(this);
            timeCol.setOrientation(LinearLayout.VERTICAL);

            TextView t = new TextView(this);
            t.setText(fmt(a.h, a.m));
            t.setTextColor(a.on ? Color.WHITE : TEXT_MUTED);
            t.setTextSize(28);
            t.setTypeface(null, android.graphics.Typeface.BOLD);
            t.setOnClickListener(v -> new TimePickerDialog(this, (tp, h, m) -> {
                a.h = h; a.m = m;
                AlarmStore.save(this, alarms);
                if (a.on) toastIn(AlarmStore.schedule(this, a));
                refresh();
            }, a.h, a.m, false).show());
            timeCol.addView(t);

            TextView rep = new TextView(this);
            rep.setText("Daily • Tap time to edit");
            rep.setTextColor(TEXT_MUTED);
            rep.setTextSize(12);
            timeCol.addView(rep);

            row.addView(timeCol, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            Switch sw = new Switch(this);
            sw.setChecked(a.on);
            sw.setOnCheckedChangeListener((bv, on) -> {
                a.on = on;
                AlarmStore.save(this, alarms);
                if (on) toastIn(AlarmStore.schedule(this, a));
                else AlarmStore.cancel(this, a);
                updateNextBanner(alarms);
            });
            row.addView(sw);

            Button del = new Button(this);
            del.setText("Delete");
            del.setTextColor(Color.WHITE);
            del.setBackground(cardBg(Color.parseColor("#2B3344"), Color.TRANSPARENT, 8));
            del.setPadding(dp(10), dp(4), dp(10), dp(4));
            LinearLayout.LayoutParams delLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, dp(36));
            delLp.setMargins(dp(8), 0, 0, 0);
            del.setOnClickListener(v -> {
                AlarmStore.cancel(this, a);
                alarms.remove(a);
                AlarmStore.save(this, alarms);
                refresh();
            });
            row.addView(del, delLp);

            list.addView(row, rowLp);
        }
    }
}
