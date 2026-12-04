package com.mathalarm;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Locale;
import java.util.Random;

public class RingActivity extends Activity {
    static boolean visible = false;
    int solved = 0, need = 1, diff = 1, snoozeUsed = 0, snoozeMax = 1;
    long answer;
    TextView q, status, snoozeInfo;
    EditText in;
    Random r = new Random();

    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }

    GradientDrawable bgBox(int fill, int radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fill);
        gd.setCornerRadius(dp(radiusDp));
        return gd;
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);

        SharedPreferences sp = getSharedPreferences(AlarmStore.PREFS, 0);
        boolean isSnoozed = getIntent() != null && getIntent().getBooleanExtra(AlarmService.EXTRA_SNOOZED, false);
        snoozeUsed = sp.getInt("snooze_used", isSnoozed ? 1 : 0);
        snoozeMax = sp.getInt("snooze_max", 1);

        int baseDiff = sp.getInt("diff", 1);
        diff = Math.min(2, baseDiff + (snoozeUsed > 0 ? 1 : 0)); // harder math after snoozing
        need = sp.getInt("count", 2);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(Color.parseColor("#0B0F17"));
        root.setPadding(dp(24), dp(24), dp(24), dp(24));

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_alarm_logo);
        root.addView(icon, new LinearLayout.LayoutParams(dp(64), dp(64)));

        TextView t = new TextView(this);
        t.setText(snoozeUsed > 0 ? "SNOOZE EXPIRED • HARDER MATH!" : "TIME TO WAKE UP!");
        t.setTextColor(Color.parseColor("#FF3B4E"));
        t.setTextSize(20);
        t.setTypeface(null, android.graphics.Typeface.BOLD);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(12), 0, dp(4));
        root.addView(t);

        status = new TextView(this);
        status.setTextColor(Color.parseColor("#9AA4B2"));
        status.setTextSize(15);
        status.setGravity(Gravity.CENTER);
        root.addView(status);

        q = new TextView(this);
        q.setTextColor(Color.parseColor("#FFB800"));
        q.setTextSize(42);
        q.setTypeface(null, android.graphics.Typeface.BOLD);
        q.setGravity(Gravity.CENTER);
        q.setPadding(0, dp(18), 0, dp(18));
        root.addView(q);

        in = new EditText(this);
        in.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED);
        in.setTextColor(Color.WHITE);
        in.setHint("Type answer");
        in.setHintTextColor(Color.parseColor("#667085"));
        in.setTextSize(30);
        in.setGravity(Gravity.CENTER);
        in.setSingleLine(true);
        in.setBackground(bgBox(Color.parseColor("#151C2C"), 12));
        in.setPadding(dp(16), dp(12), dp(16), dp(12));
        in.setOnEditorActionListener((v, a, e) -> { check(); return true; });
        root.addView(in, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        Button go = new Button(this);
        go.setText("SUBMIT ANSWER");
        go.setTextColor(Color.WHITE);
        go.setBackground(bgBox(Color.parseColor("#FF3B4E"), 12));
        LinearLayout.LayoutParams goLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(50));
        goLp.setMargins(0, dp(14), 0, 0);
        go.setOnClickListener(v -> check());
        root.addView(go, goLp);

        int remainingSnoozes = Math.max(0, snoozeMax - snoozeUsed);
        if (remainingSnoozes > 0) {
            Button snooze = new Button(this);
            snooze.setText(String.format(Locale.US, "Snooze 5m (%d left)", remainingSnoozes));
            snooze.setTextColor(Color.parseColor("#0B0F17"));
            snooze.setBackground(bgBox(Color.parseColor("#FFB800"), 12));
            LinearLayout.LayoutParams snLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(46));
            snLp.setMargins(0, dp(10), 0, 0);
            snooze.setOnClickListener(v -> {
                sp.edit().putInt("snooze_used", snoozeUsed + 1).apply();
                AlarmStore.scheduleSnooze(this, 5);
                stopService(new Intent(this, AlarmService.class));
                finish();
            });
            root.addView(snooze, snLp);
        }

        snoozeInfo = new TextView(this);
        snoozeInfo.setTextColor(Color.parseColor("#9AA4B2"));
        snoozeInfo.setTextSize(13);
        snoozeInfo.setGravity(Gravity.CENTER);
        snoozeInfo.setPadding(0, dp(12), 0, 0);
        root.addView(snoozeInfo);

        setContentView(root);
        newProblem();
    }

    void newProblem() {
        String text;
        if (diff == 0) {
            int a = 12 + r.nextInt(88), c = 12 + r.nextInt(88);
            answer = a + c;
            text = a + " + " + c;
        } else if (diff == 1) {
            int a = 3 + r.nextInt(10), c = 12 + r.nextInt(18);
            answer = (long) a * c;
            text = a + " \u00D7 " + c;
        } else {
            int a = 12 + r.nextInt(18), c = 12 + r.nextInt(18), d = 15 + r.nextInt(85);
            answer = (long) a * c + d;
            text = a + " \u00D7 " + c + " + " + d;
        }
        q.setText(text);
        in.setText("");
        status.setText("Solved " + solved + " of " + need);
    }

    void check() {
        String s = in.getText().toString().trim();
        if (s.length() == 0) return;
        long v;
        try { v = Long.parseLong(s); } catch (Exception e) { in.setText(""); return; }
        if (v == answer) {
            solved++;
            if (solved >= need) {
                getSharedPreferences(AlarmStore.PREFS, 0).edit().putInt("snooze_used", 0).apply();
                stopService(new Intent(this, AlarmService.class));
                finish();
                return;
            }
            newProblem();
        } else {
            in.setText("");
            snoozeInfo.setText("Wrong answer — try again!");
        }
    }

    @Override protected void onStart() { super.onStart(); visible = true; }
    @Override protected void onStop() { super.onStop(); visible = false; }
    @Override public void onBackPressed() { /* blocked while alarm rings */ }
}
