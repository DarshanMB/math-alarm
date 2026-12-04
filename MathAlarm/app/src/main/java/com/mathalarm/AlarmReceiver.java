package com.mathalarm;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        if (i.getBooleanExtra("snooze", false)) {
            AlarmService.start(c, true);
            return;
        }
        int id = i.getIntExtra("id", -1);
        for (AlarmStore.Alarm a : AlarmStore.load(c)) {
            if (a.id == id && a.on) {
                AlarmStore.schedule(c, a); // repeat tomorrow
                AlarmService.start(c, false);
                return;
            }
        }
    }
}
