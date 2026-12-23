/* Uygulama ile site arasındaki köprü: Filtrele'ye basar, işin bitmesini bekler, sitenin bulduğu yeni orijinleri okur.
   Kural koymaz: TP ve stop sitenin kendi değerleridir; "yeni" = orijin mumu en fazla 1 saat önce kapanmış (defterdeki Hemen kuralı). */
window.tarayiciKopru = window.tarayiciKopru || {
  kur: function() {
    var p = navigator.clipboard;
    if (p) p.writeText = function(t) { AndroidPano.kopyala(String(t)); return Promise.resolve(); };
    /* ilk kurulum: İlgi, Chrome'daki sitede kullanılan 3x ile başlar */
    var i = document.getElementById("ilMult");
    if (i && localStorage.getItem("ayar_v9") === null) { i.value = "3"; i.dispatchEvent(new Event("change", { bubbles: true })); }
  },
  mesgul: function() { return document.getElementById("go").disabled || busy.move; },
  basla: function() {
    if (!document.getElementById("go") || typeof busy === "undefined") return JSON.stringify({ hata: "Filtrele bulunamadı" });
    if (this.mesgul()) return "bekle";
    document.getElementById("go").click();
    return "oldu";
  },
  durum: function() {
    if (this.mesgul()) return "bekle";
    var s = document.getElementById("s").textContent, ms = document.getElementById("ms").textContent;
    if (/^Veri alınamadı/.test(s)) return JSON.stringify({ hata: s });
    if (/^(Veri alınamadı|Kontrol başarısız|HATA)/.test(ms)) return JSON.stringify({ hata: ms });
    var defter = restore("defter_v1", []), out = [];
    function yuzde(v) { return (v >= 0 ? "+" : "-") + "%" + Math.abs(v * 100).toFixed(1).replace(/\.0$/, "").replace(".", ","); }
    Object.keys(originBy).forEach(function(c) {
      var o = originBy[c], t = tierOf(c), x = tickers[c];
      if (!o || !t || srvNow() - o.start - 180000 > 3600000) return;
      var r = (Array.isArray(defter) ? defter : []).filter(function(d) { return d && d.s === c && d.o === o.start; })[0];
      var m = x ? /\.(\d+)$/.exec(String(x.lastPrice)) : null;
      function f(v) { return x ? v.toFixed(m ? m[1].length : 0) : String(Number(v.toPrecision(5))); }
      var tp = book.rule.TP[t[1]], st = book.rule.STOP[t[1]];
      out.push({
        id: c + "|" + o.start,
        baslik: "Yeni orijin: " + c.replace(/USDT$/, "") + " · " + t[0] + (r ? " " + r.lev + "x" : ""),
        yazi: "Giriş " + f(o.avg) + " · TP " + f(o.avg * (1 + tp)) + " (" + yuzde(tp) + ") · Stop " + f(o.avg * (1 - st)) + " (" + yuzde(-st) + ")"
          + (x ? "\nŞimdi " + x.lastPrice + " (girişe göre " + yuzde(Number(x.lastPrice) / o.avg - 1) + ") · orijin " + hhmm(o.start) : "")
      });
    });
    return JSON.stringify({ coin: watch.length, yeni: out });
  }
};
