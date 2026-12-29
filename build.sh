#!/bin/bash
# Builds build/horizon-test.apk with Ubuntu's Android packaging tools (no Android Studio needed).
# Stop at the first error, so a failed test never produces an app file.
set -euo pipefail
cd "$(dirname "$0")"
# Android's own code, needed to compile against. It is not included in the app.
LIB=tools/android-all.jar
rm -rf build; mkdir -p build/classes build/test build/gen
# 1. Test the parts that don't need a TV.
javac -nowarn -encoding UTF-8 --release 8 -cp $LIB -d build/test src/tv/horizon/{AppRow,HomeKey,Showing,Sky,Ring,Badge}.java test/*.java 2>/dev/null
java -cp build/test tv.horizon.AppRowTest 2>/dev/null
java -cp build/test tv.horizon.HomeKeyTest 2>/dev/null
java -cp build/test tv.horizon.ShowingTest 2>/dev/null
java -cp build/test tv.horizon.SkyTest 2>/dev/null
java -cp build/test tv.horizon.RingTest 2>/dev/null
java -cp build/test:$LIB tv.horizon.BadgeTest 2>/dev/null
# 2. Turn the resources into code, then compile the app.
aapt package -f -m -J build/gen -M AndroidManifest.xml -S res -I $LIB
javac -nowarn -encoding UTF-8 --release 8 -cp $LIB -d build/classes src/tv/horizon/*.java build/gen/tv/horizon/R.java 2>&1 | grep -vE "warning|Picked up|^$" || true
test -f build/classes/tv/horizon/HomeActivity.class
# 3. Convert to the format Android runs. This older tool can't handle lambdas, so the code avoids them.
dalvik-exchange --dex --min-sdk-version=26 --output=build/classes.dex build/classes 2>&1 | grep -v "Picked up" || true
# 4. Pack the code, font and resources into one file, and line it up the way Android expects.
aapt package -f -M AndroidManifest.xml -S res -A assets -I $LIB -F build/raw.apk
(cd build && aapt add raw.apk classes.dex >/dev/null)
zipalign -f 4 build/raw.apk build/aligned.apk
# 5. Sign it. Android accepts updates only from the same key, so keep the key file safe and private.
[ -f horizon-test.keystore ] || keytool -genkeypair -keystore horizon-test.keystore -storepass android -alias test \
  -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Horizon test" 2>/dev/null
apksigner sign --ks horizon-test.keystore --ks-pass pass:android --out build/horizon-test.apk build/aligned.apk 2>/dev/null
apksigner verify --verbose build/horizon-test.apk 2>/dev/null | head -4
ls -l build/horizon-test.apk
