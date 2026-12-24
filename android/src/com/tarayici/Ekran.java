package com.tarayici;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.ViewGroup;
import android.widget.FrameLayout;

public class Ekran extends Activity {
    private Motor m;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        FrameLayout f = new FrameLayout(this);
        f.setFitsSystemWindows(true);
        f.setBackgroundColor(0xff0d1420);
        setContentView(f);
        m = Motor.al(this);
        m.bagla(this);
        if (m.w.getParent() != null) ((ViewGroup) m.w.getParent()).removeView(m.w);
        f.addView(m.w, new FrameLayout.LayoutParams(-1, -1));
        m.gorunur = true;
        Nobet.kanallar(this);
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0) requestPermissions(new String[] { "android.permission.POST_NOTIFICATIONS" }, 1);
        else izinler();
        Alarm.kur(this);
        Nobet.baslat(this, !getSharedPreferences("t", 0).contains("son"));
    }
    @Override public void onRequestPermissionsResult(int k, String[] p, int[] s) { izinler(); }

    /** Pil izni ilk açılışta istenir; bildirimlerin çalıştığı bir kez deneme bildirimiyle gösterilir. */
    @SuppressLint("BatteryLife")
    private void izinler() {
        SharedPreferences p = getSharedPreferences("t", 0);
        if (p.getBoolean("izin", false)) return;
        p.edit().putBoolean("izin", true).apply();
        Nobet.bildir(this, "deneme", "Bildirimler çalışıyor", "Yeni coin bulununca böyle haber gelecek.");
        if (!((PowerManager) getSystemService(POWER_SERVICE)).isIgnoringBatteryOptimizations(getPackageName())) {
            try { startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName()))); } catch (RuntimeException e) { }
        }
    }
    @Override protected void onStart() { super.onStart(); m.gorunur = true; m.tazele(); }
    @Override protected void onStop() { super.onStop(); m.gorunur = false; }
    @Override protected void onDestroy() { m.coz(this); super.onDestroy(); }
    @Override public void onBackPressed() { if (!m.anaSayfa() && m.w.canGoBack()) m.w.goBack(); else moveTaskToBack(true); }
}
