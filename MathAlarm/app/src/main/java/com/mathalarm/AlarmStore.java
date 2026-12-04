package com.mathalarm;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class AlarmStore {
    public static final String PREFS = "mathalarm";

    public static class Alarm {
        public int id, h, m;
        public boolean on;
    }

    public static List<Alarm> load(Context c) {
        List<Alarm> l = new ArrayList<>();
        String s = c.getSharedPreferences(PREFS, 0).getString("alarms", "");
        if (s.length() == 0) return l;
        for (String p : s.split(";")) {
            String[] f = p.split(",");
            if (f.length < 4) continue;
            try {
                Alarm a = new Alarm();
                a.id = Integer.parseInt(f[0]);
                a.h = Integer.parseInt(f[1]);
                a.m = Integer.parseInt(f[2]);
                a.on = f[3].equals("1");
                l.add(a);
            } catch (Exception ignored) { }
        }
        return l;
    }

    public static void save(Context c, List<Alarm> l) {
        StringBuilder sb = new StringBuilder();
        for (Alarm a : l) {
            if (sb.length() > 0) sb.append(';');
            sb.append(a.id).append(',').append(a.h).append(',').append(a.m).append(',').append(a.on ? 1 : 0);
        }
        c.getSharedPreferences(PREFS, 0).edit().putString("alarms", sb.toString()).apply();
    }

    public static int nextId(List<Alarm> l) {
        int max = 0;
        for (Alarm a : l) if (a.id > max) max = a.id;
        return max + 1;
    }

    static PendingIntent pi(Context c, int id) {
        Intent i = new Intent(c, AlarmReceiver.class);
        i.putExtra("id", id);
        return PendingIntent.getBroadcast(c, id, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    public static long computeNextMillis(Alarm a) {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, a.h);
        cal.set(Calendar.MINUTE, a.m);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        if (cal.getTimeInMillis() <= System.currentTimeMillis() + 1000) {
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
        return cal.getTimeInMillis();
    }

    /** Schedules the next occurrence (daily). Returns trigger time in millis. */
    public static long schedule(Context c, Alarm a) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        long when = computeNextMillis(a);
        PendingIntent show = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        am.setAlarmClock(new AlarmManager.AlarmClockInfo(when, show), pi(c, a.id));
        return when;
    }

    /** Schedules a snooze ring in `minutes` minutes. */
    public static void scheduleSnooze(Context c, int minutes) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        long when = System.currentTimeMillis() + minutes * 60_000L;
        Intent i = new Intent(c, AlarmReceiver.class);
        i.putExtra("snooze", true);
        PendingIntent snoozePi = PendingIntent.getBroadcast(c, 99999, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        PendingIntent show = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        am.setAlarmClock(new AlarmManager.AlarmClockInfo(when, show), snoozePi);
    }

    public static void cancel(Context c, Alarm a) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        am.cancel(pi(c, a.id));
    }

    public static void rescheduleAll(Context c) {
        for (Alarm a : load(c)) if (a.on) schedule(c, a);
    }
}
