set -x
P=com.enskygr234.eclyra
adb install -r -g app/build/outputs/apk/debug/app-debug.apk
adb install -r -g app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb install -r deneme/build/outputs/apk/debug/deneme-debug.apk
adb shell settings put secure enabled_accessibility_services $P/$P.AutoSend
adb shell settings put secure accessibility_enabled 1
adb shell input keyevent 82
adb logcat -c
adb shell am instrument -w $P.test/androidx.test.runner.AndroidJUnitRunner | tee sonuc.txt
adb exec-out screencap -p > son.png
echo "=== KAYIT"; adb logcat -d -s SAHTE DENEME AndroidRuntime:E | cut -c1-900
set +x
grep -q "^OK (" sonuc.txt && [ "$(adb logcat -d -s SAHTE | grep -c IZINSIZ)" = 0 ]
