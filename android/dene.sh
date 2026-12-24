#!/usr/bin/env bash
# Sanal telefonda duman testi: kurulum, açılış, bildirim, arka planda alarm, internetsiz açılıştan sonra toparlanma.
set -u
P=com.tarayici
adb root; sleep 5; adb wait-for-device
adb install -r android/cikti/tarayici.apk || exit 1
adb shell pm grant $P android.permission.POST_NOTIFICATIONS
adb shell dumpsys deviceidle whitelist +$P
adb logcat -c
adb shell am start -W -n $P/.Ekran
sleep 60
adb exec-out screencap -p > ekran.png
echo "== ekran kapali tur"; adb shell input keyevent HOME; sleep 3
adb shell am broadcast -n $P/.Alarm
sleep 45
adb shell dumpsys alarm | grep -A3 "$P" | head -12
adb shell dumpsys activity services $P | grep -E 'isForeground|foregroundId' | head
adb shell dumpsys notification --noredact | grep -E 'android.title|android.text=' | head
echo "== gunluk"; adb logcat -d -s Tarayici AndroidRuntime chromium | tail -40
adb logcat -d | grep -q "FATAL EXCEPTION.*" && { echo COKTU; exit 1; }
adb logcat -d -s Tarayici | grep -q "sayfa acildi" || { echo "SAYFA ACILMADI"; exit 1; }
adb logcat -d -s Tarayici | grep -q "sayfa bildirdi" || { echo "SAYFA HABERI GELMEDI"; exit 1; }
[ "$(adb logcat -d -s Tarayici | grep -c 'tarama bitti')" -ge 2 ] || { echo "TARAMA EKSIK"; exit 1; }
echo "== internetsiz acilis"
adb shell cmd connectivity airplane-mode enable; sleep 5
adb shell pm clear $P; adb shell pm grant $P android.permission.POST_NOTIFICATIONS; adb logcat -c
adb shell am start -W -n $P/.Ekran; sleep 15
adb logcat -d -s Tarayici | grep -q "sayfa hatasi" || { adb logcat -d -s Tarayici; echo "INTERNET KESILEMEDI"; exit 1; }
adb shell cmd connectivity airplane-mode disable
for i in $(seq 1 30); do sleep 2; adb logcat -d -s Tarayici | grep -q "sayfa acildi" && break; done
adb logcat -d -s Tarayici
adb logcat -d -s Tarayici | grep -q "sayfa acildi" || { echo "TOPARLANMADI"; exit 1; }
adb logcat -d | grep -q "FATAL EXCEPTION.*" && { echo COKTU; exit 1; }
echo GECTI
