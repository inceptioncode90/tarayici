package com.tarayici;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;
import android.service.notification.StatusBarNotification;
import android.util.Log;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Uygulamayı arka planda ayakta tutan sessiz bildirimli servis. */
public class Nobet extends Service {
    static final String COIN = "coin", SESSIZ = "nobet";
    private static PowerManager.WakeLock kilit;

    static void baslat(Context c, boolean tara) {
        if (tara) uyanik(c);
        try {
            c.startForegroundService(new Intent(c, Nobet.class).putExtra("tara", tara));
        } catch (RuntimeException e) { /* pil izni verilmediyse Android arka planda başlatmaz; sıradaki alarm yine dener */
            Log.w(Motor.TAG, "servis baslatilamadi: " + e);
            birak();
        }
    }
    private static synchronized void uyanik(Context c) {
        if (kilit == null) {
            kilit = ((PowerManager) c.getApplicationContext().getSystemService(POWER_SERVICE)).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "tarayici:tarama");
            kilit.setReferenceCounted(false);
        }
        kilit.acquire(7 * 60000L);
    }
    private static synchronized void birak() { if (kilit != null && kilit.isHeld()) kilit.release(); }

    static void kanallar(Context c) {
        NotificationManager n = c.getSystemService(NotificationManager.class);
        n.createNotificationChannel(new NotificationChannel(COIN, "Yeni coin", NotificationManager.IMPORTANCE_HIGH));
        NotificationChannel s = new NotificationChannel(SESSIZ, "Arka plan taraması", NotificationManager.IMPORTANCE_LOW);
        s.setShowBadge(false);
        n.createNotificationChannel(s);
    }
    static Notification.Builder yap(Context c, String kanal, String baslik, String yazi) {
        PendingIntent p = PendingIntent.getActivity(c, 2, new Intent(c, Ekran.class), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(c, kanal).setSmallIcon(R.drawable.bildirim).setContentTitle(baslik).setContentText(yazi)
            .setStyle(new Notification.BigTextStyle().bigText(yazi)).setContentIntent(p).setColor(0xff33cc88);
    }
    static void bildir(Context c, String kimlik, String baslik, String yazi) {
        kanallar(c);
        NotificationManager n = c.getSystemService(NotificationManager.class);
        yerAc(n);
        n.notify(kimlik, 10, yap(c, COIN, baslik, yazi).setAutoCancel(true).build());
        Log.i(Motor.TAG, "bildirim: " + baslik);
    }

    /** Android uygulama başına 50 bildirimden sonrasını göstermez: 40'a ulaşınca en eski coin bildirimi silinir. */
    private static void yerAc(NotificationManager n) {
        StatusBarNotification eski = null;
        int sayi = 0;
        for (StatusBarNotification s : n.getActiveNotifications()) {
            if (s.getTag() == null) continue; /* sürekli duran servis bildirimi */
            sayi++;
            if (eski == null || s.getPostTime() < eski.getPostTime()) eski = s;
        }
        if (sayi >= 40) n.cancel(eski.getTag(), eski.getId());
    }

    private void durum(String yazi) {
        Notification n = yap(this, SESSIZ, "Tarayıcı çalışıyor", yazi).setOngoing(true).setOnlyAlertOnce(true).build();
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else startForeground(1, n);
    }
    private String son() { return getSharedPreferences("t", 0).getString("son", "İlk tarama bekleniyor"); }

    @Override public int onStartCommand(Intent i, int f, int id) {
        kanallar(this);
        durum(son());
        if (i == null) { Alarm.kur(this); return START_STICKY; } /* Android servisi yeniden açtı */
        if (i.getBooleanExtra("tara", false)) {
            uyanik(this);
            Motor.al(this).tara(sonuc -> {
                Log.i(Motor.TAG, "tarama bitti: " + sonuc);
                String s = new SimpleDateFormat("HH:mm", new Locale("tr")).format(new Date()) + " · " + sonuc;
                getSharedPreferences("t", 0).edit().putString("son", s).apply();
                durum(s);
                birak();
            });
        }
        return START_STICKY;
    }
    @Override public IBinder onBind(Intent i) { return null; }
}
