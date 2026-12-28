#!/bin/bash
# Builds build/horizon-test.apk with Ubuntu's Android packaging tools (no Android Studio needed).
set -euo pipefail
cd "$(dirname "$0")"
LIB=tools/android-all.jar
rm -rf build; mkdir -p build/classes build/test build/gen
javac -nowarn -encoding UTF-8 --release 8 -d build/test src/tv/horizon/{AppRow,HomeKey,Showing}.java test/*.java 2>/dev/null
java -cp build/test tv.horizon.AppRowTest 2>/dev/null
java -cp build/test tv.horizon.HomeKeyTest 2>/dev/null
java -cp build/test tv.horizon.ShowingTest 2>/dev/null
aapt package -f -m -J build/gen -M AndroidManifest.xml -S res -I $LIB
javac -nowarn -encoding UTF-8 --release 8 -cp $LIB -d build/classes src/tv/horizon/*.java build/gen/tv/horizon/R.java 2>&1 | grep -vE "warning|Picked up|^$" || true
test -f build/classes/tv/horizon/HomeActivity.class
dalvik-exchange --dex --min-sdk-version=26 --output=build/classes.dex build/classes 2>&1 | grep -v "Picked up" || true
aapt package -f -M AndroidManifest.xml -S res -A assets -I $LIB -F build/raw.apk
(cd build && aapt add raw.apk classes.dex >/dev/null)
zipalign -f 4 build/raw.apk build/aligned.apk
[ -f horizon-test.keystore ] || keytool -genkeypair -keystore horizon-test.keystore -storepass android -alias test \
  -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Horizon test" 2>/dev/null
apksigner sign --ks horizon-test.keystore --ks-pass pass:android --out build/horizon-test.apk build/aligned.apk 2>/dev/null
apksigner verify --verbose build/horizon-test.apk 2>/dev/null | head -4
ls -l build/horizon-test.apk
