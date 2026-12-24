package com.tarayici;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.MutableContextWrapper;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.Network;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.ViewGroup;
import android.webkit.JavascriptInterface;
import android.webkit.JsResult;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.util.HashSet;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;

/** Sitenin tek kopyası: ekranda da arka planda da aynı sayfa çalışır, böylece liste tek yerde kalır.
    Hesap yapmaz; sitenin kendi Filtrele düğmesine basar ve sitenin bulduğu yeni coinleri bildirir. */
class Motor {
    static final String TAG = "Tarayici", SITE = "https://inceptioncode90.github.io/tarayici/";
    interface Bitti { void ol(String sonuc); }

    private static Motor tek;
    static Motor al(Context c) { if (tek == null) tek = new Motor(c.getApplicationContext()); return tek; }

    private final Context app;
    private final MutableContextWrapper sarma;
    private final Handler el = new Handler(Looper.getMainLooper());
    WebView w;
    Activity ekran;
    boolean gorunur;
    private boolean hazir, hata, suruyor, oldu, takildi, ag;
    private Bitti bitti;
    private int tur;
    private long acilis;

    private Motor(Context c) {
        app = c;
        sarma = new MutableContextWrapper(c);
        w = new WebView(sarma);
        w.setBackgroundColor(0xff0d1420);
        w.getSettings().setJavaScriptEnabled(true);
        w.getSettings().setDomStorageEnabled(true);
        w.getSettings().setAllowFileAccess(false);
        w.addJavascriptInterface(new Haber(), "AndroidBildir");
        w.setWebViewClient(new Istemci());
        w.setWebChromeClient(new Pencere());
        w.loadUrl(SITE);
        c.getSystemService(ConnectivityManager.class).registerDefaultNetworkCallback(new ConnectivityManager.NetworkCallback() {
            @Override public void onAvailable(Network n) { ag = true; tazele(); }
            @Override public void onLost(Network n) { ag = false; }
        }, el);
    }
    /** Hata ekranında kalan sayfayı hemen yeniden açar: internet gelince ve uygulama açılınca çağrılır. */
    void tazele() {
        if (this != tek || !hata) return;
        Log.i(TAG, "sayfa tazeleniyor");
        hazir = false; hata = false;
        w.loadUrl(SITE);
    }

    void bagla(Activity a) { ekran = a; sarma.setBaseContext(a); }
    void coz(Activity a) {
        if (ekran != a) return;
        ekran = null; gorunur = false;
        if (w.getParent() != null) ((ViewGroup) w.getParent()).removeView(w);
        sarma.setBaseContext(app);
    }
    boolean anaSayfa() { String u = w.getUrl(); return u != null && (u.equals(SITE) || u.startsWith(SITE + "index.html") || u.startsWith(SITE + "?") || u.startsWith(SITE + "#")); }

    /** Kullanıcı ekrandayken sayfa yenilenmez. Arka planda da saatte bir yenilenir: aradaki turlar indirilmiş veriyi kullanır, internet az harcanır.
        İnternet yokken saatlik yenileme yapılmaz: çalışan sayfanın yerine hata ekranı gelmesin. */
    void tara(Bitti b) {
        if (suruyor) return; /* süren taramanın kendi sonucu gelecek; burada sonuç bildirmek onu uyanık tutan kilidi bırakırdı */
        if (gorunur && !anaSayfa()) { b.ol("sayfa açık, sonraki turda taranacak"); return; }
        suruyor = true; bitti = b; oldu = false;
        if (hata || (!gorunur && (takildi || !anaSayfa() || (ag && SystemClock.elapsedRealtime() - acilis > 60 * 60000L)))) { takildi = false; hazir = false; hata = false; w.loadUrl(SITE); }
        final int benim = ++tur;
        final long son = System.currentTimeMillis() + 4 * 60000L;
        el.post(new Runnable() { public void run() {
            if (benim != tur || !suruyor) return;
            if (hata) { bitir("siteye ulaşılamadı"); return; }
            if (System.currentTimeMillis() > son) { takildi = true; bitir("tarama yarım kaldı"); return; }
            if (hazir) js(oldu ? "tarayiciKopru.durum()" : "tarayiciKopru.basla()", benim);
            el.postDelayed(this, 1000);
        } });
    }
    private void js(String cagri, int benim) {
        w.evaluateJavascript(cagri, v -> {
            if (benim != tur || !suruyor) return;
            try {
                String s = String.valueOf(new JSONTokener(v).nextValue());
                if (s.equals("oldu")) { oldu = true; return; }
                if (s.equals("bekle") || s.equals("null")) return;
                sonuc(new JSONObject(s));
            } catch (Exception e) { takildi = true; bitir("sayfa okunamadı"); Log.w(TAG, "yanit: " + v, e); }
        });
    }
    private void sonuc(JSONObject o) throws Exception {
        if (o.has("hata")) { Log.w(TAG, o.getString("hata")); bitir("veri alınamadı"); return; }
        bildir(o);
        bitir(o.getInt("coin") + " coin listede");
    }
    private void bildir(JSONObject o) throws Exception {
        SharedPreferences p = app.getSharedPreferences("t", 0);
        Set<String> eski = p.getStringSet("bildirilen", new HashSet<>()), yeni = new HashSet<>();
        JSONArray a = o.getJSONArray("yeni");
        for (int i = 0; i < a.length(); i++) {
            JSONObject x = a.getJSONObject(i);
            String id = x.getString("id");
            yeni.add(id);
            if (!eski.contains(id)) Nobet.bildir(app, id, x.getString("baslik"), x.getString("yazi"));
        }
        /* bir saatlik pencereden çıkanlar unutulmasın: son 200 kimlik yeter */
        if (eski.size() < 200) yeni.addAll(eski);
        p.edit().putStringSet("bildirilen", yeni).apply();
    }
    private void bitir(String s) { suruyor = false; Bitti b = bitti; bitti = null; if (b != null) b.ol(s); }

    /** Sayfa kendi taramasını bitirince sonucu hemen buraya verir; sıradaki alarm beklenmez. */
    class Haber {
        @JavascriptInterface public void bildir(String s) {
            el.post(() -> {
                try {
                    JSONObject o = new JSONObject(s);
                    Log.i(TAG, "sayfa bildirdi");
                    if (!o.has("hata")) Motor.this.bildir(o);
                } catch (Exception e) { Log.w(TAG, "sayfa haberi okunamadi: " + s, e); }
            });
        }
    }
    class Istemci extends WebViewClient {
        @Override public void onPageFinished(WebView v, String u) {
            if (hata) return;
            v.evaluateJavascript("window.tarayiciKopru && tarayiciKopru.kur()", null);
            hazir = true; acilis = SystemClock.elapsedRealtime();
            Log.i(TAG, "sayfa acildi");
        }
        @Override public void onPageStarted(WebView v, String u, android.graphics.Bitmap b) { hazir = false; hata = false; }
        @Override public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
            if (r.isForMainFrame()) { hata = true; Log.w(TAG, "sayfa hatasi: " + e.getDescription()); }
        }
        @Override public void onReceivedHttpError(WebView v, WebResourceRequest r, WebResourceResponse e) {
            if (r.isForMainFrame()) { hata = true; Log.w(TAG, "sayfa hatasi: HTTP " + e.getStatusCode()); }
        }
        /** Uygulamada yalnızca bu site açılır; başka bağlantı tarayıcıya gider. */
        @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
            if (r.getUrl().toString().startsWith(SITE)) return false;
            try { app.startActivity(new Intent(Intent.ACTION_VIEW, r.getUrl()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (RuntimeException e) { Log.w(TAG, "acilamadi"); }
            return true;
        }
        /** Android belleği boşaltmak için sayfayı kapattıysa sıradaki turda yenisi açılır. */
        @Override public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail d) {
            Log.w(TAG, "sayfa kapandi");
            Activity a = ekran;
            if (v.getParent() != null) ((ViewGroup) v.getParent()).removeView(v);
            v.destroy();
            tek = null; tur++;
            if (suruyor) bitir("tarama yarım kaldı");
            if (a != null) a.recreate();
            return true;
        }
    }
    class Pencere extends WebChromeClient {
        @Override public boolean onJsConfirm(WebView v, String u, String m, JsResult r) {
            if (ekran == null || ekran.isFinishing()) { r.cancel(); return true; }
            new AlertDialog.Builder(ekran).setMessage(m).setPositiveButton("Tamam", (d, x) -> r.confirm())
                .setNegativeButton("Vazgeç", (d, x) -> r.cancel()).setOnCancelListener(d -> r.cancel()).show();
            return true;
        }
    }
}
