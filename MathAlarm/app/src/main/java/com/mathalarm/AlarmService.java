package com.mathalarm;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.Vibrator;

public class AlarmService extends Service {
    static final String CH = "alarm_channel";
    public static final String EXTRA_SNOOZED = "is_snoozed";

    // Sound mode constants:
    // 0 = Phone Default Alarm
    // 1 = Air Raid Siren (Loud Wail)
    // 2 = Emergency Klaxon (Dual Tone)
    // 3 = High-Pitch Piercing Horn
    // 4 = Police / Ambulance Yelp Sweep
    // 5 = Submarine Sonar Ping + Pulse
    // 6 = Rapid Digital Panic Beep
    // 7 = Heavy Foghorn / Deep Rumble
    // 8 = Phone Default Ringtone

    volatile boolean running = false;
    Thread sirenThread;
    AudioTrack audioTrack;
    MediaPlayer mp;
    Vibrator vib;
    PowerManager.WakeLock wl;
    AudioManager am;
    Handler h = new Handler(Looper.getMainLooper());
    boolean isSnoozed = false;

    Runnable tick = new Runnable() {
        @Override public void run() {
            if (!running) return;
            try {
                am.setStreamVolume(AudioManager.STREAM_ALARM, am.getStreamMaxVolume(AudioManager.STREAM_ALARM), 0);
            } catch (Exception ignored) { }
            if (!RingActivity.visible) launchRing();
            h.postDelayed(this, 2500);
        }
    };

    public static void start(Context c, boolean snoozed) {
        Intent i = new Intent(c, AlarmService.class);
        i.putExtra(EXTRA_SNOOZED, snoozed);
        if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i);
        else c.startService(i);
    }

    void launchRing() {
        try {
            Intent i = new Intent(this, RingActivity.class);
            i.putExtra(EXTRA_SNOOZED, isSnoozed);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(i);
        } catch (Exception ignored) { }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        isSnoozed = intent != null && intent.getBooleanExtra(EXTRA_SNOOZED, false);
        if (running) {
            launchRing();
            return START_NOT_STICKY;
        }
        running = true;

        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(CH, "Alarm Alert", NotificationManager.IMPORTANCE_HIGH);
            ch.setSound(null, null);
            ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            nm.createNotificationChannel(ch);
        }

        Intent ring = new Intent(this, RingActivity.class);
        ring.putExtra(EXTRA_SNOOZED, isSnoozed);
        ring.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pi = PendingIntent.getActivity(this, 1, ring,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CH) : new Notification.Builder(this);
        b.setSmallIcon(R.drawable.ic_alarm_logo)
                .setContentTitle("ALARM RINGING!")
                .setContentText("Solve the math challenge to silence")
                .setCategory(Notification.CATEGORY_ALARM)
                .setOngoing(true)
                .setContentIntent(pi)
                .setFullScreenIntent(pi, true);
        if (Build.VERSION.SDK_INT < 26) b.setPriority(Notification.PRIORITY_MAX);
        startForeground(1, b.build());

        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "mathalarm:ring");
        wl.acquire(20 * 60 * 1000L);

        am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        try {
            am.setStreamVolume(AudioManager.STREAM_ALARM, am.getStreamMaxVolume(AudioManager.STREAM_ALARM), 0);
        } catch (Exception ignored) { }

        SharedPreferences sp = getSharedPreferences(AlarmStore.PREFS, 0);
        int soundMode = sp.getInt("sound_mode", 1);
        boolean vibrateOn = sp.getBoolean("vibrate", true);

        if (soundMode == 0) {
            startSystemTone(RingtoneManager.TYPE_ALARM);
        } else if (soundMode == 8) {
            startSystemTone(RingtoneManager.TYPE_RINGTONE);
        } else {
            startSynthesizedSiren(soundMode);
        }

        if (vibrateOn) {
            vib = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (vib != null) vib.vibrate(new long[]{0, 700, 250, 700, 250}, 0);
        }

        h.post(tick);
        return START_NOT_STICKY;
    }

    void startSystemTone(int toneType) {
        try {
            Uri u = RingtoneManager.getDefaultUri(toneType);
            if (u == null) u = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            if (u == null) u = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
            mp = new MediaPlayer();
            mp.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
            mp.setDataSource(this, u);
            mp.setLooping(true);
            mp.setVolume(1f, 1f);
            mp.prepare();
            mp.start();
        } catch (Exception ignored) {
            startSynthesizedSiren(1);
        }
    }

    void startSynthesizedSiren(final int mode) {
        final int sampleRate = 22050;
        final int bufSize = AudioTrack.getMinBufferSize(
                sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
        AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        AudioFormat fmt = new AudioFormat.Builder()
                .setSampleRate(sampleRate)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build();
        audioTrack = new AudioTrack(attrs, fmt, Math.max(bufSize, sampleRate),
                AudioTrack.MODE_STREAM, AudioManager.AUDIO_SESSION_ID_GENERATE);
        audioTrack.play();

        sirenThread = new Thread(() -> {
            short[] pcm = new short[1024];
            double phase = 0.0;
            long sampleIndex = 0;
            while (running && audioTrack != null) {
                for (int i = 0; i < pcm.length; i++) {
                    double t = sampleIndex / (double) sampleRate;
                    double freq = 0.0;
                    double amp = 0.92;

                    switch (mode) {
                        case 2: // Emergency Klaxon (Dual Tone)
                            freq = (((int) (t * 4.0)) % 2 == 0) ? 740.0 : 520.0;
                            break;

                        case 3: // High-Pitch Piercing Horn
                            freq = ((t % 0.35) < 0.22) ? 2450.0 : 0.0;
                            break;

                        case 4: // Police / Ambulance Yelp Sweep (fast 2.2 Hz sweep)
                            double yelp = 0.5 - 0.5 * Math.cos(2.0 * Math.PI * t * 2.2);
                            freq = 580.0 + yelp * 820.0;
                            break;

                        case 5: { // Submarine Sonar Ping + Pulse
                            double cycle = t % 1.4;
                            if (cycle < 0.28) {
                                freq = 1320.0;
                                amp = 0.95 * (1.0 - (cycle / 0.28));
                            } else if (cycle >= 0.7 && cycle < 0.85) {
                                freq = 660.0;
                                amp = 0.65;
                            } else {
                                freq = 0.0;
                            }
                            break;
                        }

                        case 6: { // Rapid Digital Panic Beep (8 bursts/sec)
                            double beat = t % 0.125;
                            freq = (beat < 0.065) ? 1850.0 : 0.0;
                            break;
                        }

                        case 7: { // Heavy Foghorn / Deep Rumble (every 2.5s)
                            double cycle = t % 2.5;
                            if (cycle < 1.35) {
                                freq = 145.0;
                                double fadeIn = Math.min(1.0, cycle / 0.15);
                                double fadeOut = Math.min(1.0, (1.35 - cycle) / 0.25);
                                amp = 0.96 * fadeIn * fadeOut;
                            } else {
                                freq = 0.0;
                            }
                            break;
                        }

                        case 1:
                        default: { // Air Raid Siren (Loud Wail)
                            double sweep = 0.5 - 0.5 * Math.cos(2.0 * Math.PI * t * 0.45);
                            freq = 420.0 + sweep * 760.0;
                            break;
                        }
                    }

                    double sample = 0.0;
                    if (freq > 0.0) {
                        phase += (2.0 * Math.PI * freq) / sampleRate;
                        if (phase > 2.0 * Math.PI) phase -= 2.0 * Math.PI;
                        if (mode == 7) {
                            // Deep foghorn with 2nd harmonic warmth
                            sample = 0.75 * Math.sin(phase) + 0.25 * Math.sin(2.0 * phase);
                        } else if (mode == 5) {
                            // Clean bell-like sonar ping
                            sample = Math.sin(phase);
                        } else {
                            // Sharp harmonic blend for cut-through loudness
                            sample = 0.65 * Math.sin(phase) + 0.35 * Math.sin(3.0 * phase);
                        }
                    }
                    pcm[i] = (short) Math.max(Short.MIN_VALUE,
                            Math.min(Short.MAX_VALUE, sample * Short.MAX_VALUE * amp));
                    sampleIndex++;
                }
                if (!running || audioTrack == null) break;
                try {
                    audioTrack.write(pcm, 0, pcm.length);
                } catch (Exception ignored) {
                    break;
                }
            }
        });
        sirenThread.start();
    }

    @Override
    public void onDestroy() {
        running = false;
        h.removeCallbacks(tick);
        try { if (sirenThread != null) sirenThread.join(300); } catch (Exception ignored) { }
        try {
            if (audioTrack != null) {
                audioTrack.stop();
                audioTrack.release();
            }
        } catch (Exception ignored) { }
        audioTrack = null;
        try { if (mp != null) { mp.stop(); mp.release(); } } catch (Exception ignored) { }
        mp = null;
        if (vib != null) vib.cancel();
        if (wl != null && wl.isHeld()) wl.release();
        stopForeground(true);
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
