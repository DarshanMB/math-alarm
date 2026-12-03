package com.mathalarm;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Random;

public class RingActivity extends Activity {
    static boolean visible = false;
    int solved = 0, need = 1, diff = 1;
    long answer;
    TextView q, status;
    EditText in;
    Random r = new Random();

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);

        SharedPreferences sp = getSharedPreferences(AlarmStore.PREFS, 0);
        diff = sp.getInt("diff", 1);
        need = sp.getInt("count", 1);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(Color.parseColor("#101820"));
        int p = (int) (24 * getResources().getDisplayMetrics().density);
        root.setPadding(p, p, p, p);

        TextView t = new TextView(this);
        t.setText("WAKE UP! Solve to stop the alarm");
        t.setTextColor(Color.WHITE);
        t.setTextSize(20);
        t.setGravity(Gravity.CENTER);
        root.addView(t);

        q = new TextView(this);
        q.setTextColor(Color.parseColor("#FFD54F"));
        q.setTextSize(44);
        q.setGravity(Gravity.CENTER);
        q.setPadding(0, p, 0, p);
        root.addView(q);

        in = new EditText(this);
        in.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED);
        in.setTextColor(Color.WHITE);
        in.setTextSize(32);
        in.setGravity(Gravity.CENTER);
        in.setSingleLine(true);
        in.setOnEditorActionListener((v, a, e) -> { check(); return true; });
        root.addView(in);

        Button go = new Button(this);
        go.setText("Submit");
        go.setOnClickListener(v -> check());
        root.addView(go);

        status = new TextView(this);
        status.setTextColor(Color.LTGRAY);
        status.setTextSize(16);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, p, 0, 0);
        root.addView(status);

        setContentView(root);
        newProblem();
    }

    void newProblem() {
        String text;
        if (diff == 0) {
            int a = 10 + r.nextInt(90), c = 10 + r.nextInt(90);
            answer = a + c;
            text = a + " + " + c;
        } else if (diff == 1) {
            int a = 2 + r.nextInt(11), c = 11 + r.nextInt(19);
            answer = (long) a * c;
            text = a + " \u00D7 " + c;
        } else {
            int a = 12 + r.nextInt(18), c = 12 + r.nextInt(18), d = 10 + r.nextInt(90);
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
                stopService(new Intent(this, AlarmService.class));
                finish();
                return;
            }
            newProblem();
        } else {
            in.setText("");
            status.setText("Wrong! Try again  (" + solved + " of " + need + " solved)");
        }
    }

    @Override protected void onStart() { super.onStart(); visible = true; }
    @Override protected void onStop() { super.onStop(); visible = false; }
    @Override public void onBackPressed() { /* blocked while alarm rings */ }
}
