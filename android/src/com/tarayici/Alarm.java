package com.tarayici;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;

/** 15 dakikada bir (ve telefon açılınca) taramayı başlatır. Sıradaki alarm önce kurulur: tarama başarısız olsa da zincir kopmaz. */
public class Alarm extends BroadcastReceiver {
    static final long ARA = 15 * 60000L;

    static void kur(Context c) {
        PendingIntent p = PendingIntent.getBroadcast(c, 1, new Intent(c, Alarm.class), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        ((AlarmManager) c.getSystemService(Context.ALARM_SERVICE)).setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + ARA, p);
    }

    @Override public void onReceive(Context c, Intent i) {
        kur(c);
        Nobet.baslat(c, true);
    }
}
