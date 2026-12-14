#!/usr/bin/env bash
# Builds the WebView shell APK without Gradle or Android Studio.
#
# Needs a JDK 17 and an Android SDK with platforms;android-34 and
# build-tools;34.0.0. Point at them with:
#   ANDROID_TOOLS=/w/android-tools ./build.sh
# which expects $ANDROID_TOOLS/jdk/<jdk dir>, $ANDROID_TOOLS/sdk and a signing
# keystore at $ANDROID_TOOLS/keys/airforce-test.keystore (created on first run).
set -euo pipefail

cd "$(dirname "$0")"

TOOLS="${ANDROID_TOOLS:-/w/android-tools}"
SDK="$TOOLS/sdk"
BT="$SDK/build-tools/34.0.0"
ANDROID_JAR="$SDK/platforms/android-34/android.jar"
JAVA_HOME="$(ls -d "$TOOLS"/jdk/jdk-* | head -1)"
export JAVA_HOME
export PATH="$JAVA_HOME/bin:$PATH"

KEYSTORE="$TOOLS/keys/airforce-test.keystore"
KEY_PASS="${KEY_PASS:-android}"
VERSION_CODE="${VERSION_CODE:-1}"
VERSION_NAME="${VERSION_NAME:-1.0}"

rm -rf build
mkdir -p build/res build/gen build/classes build/dex

# The launcher icon is the PWA icon; copy it in rather than keeping a second copy in git.
cp -r res/. build/res/
mkdir -p build/res/mipmap-xxhdpi
cp ../icons/icon-192.png build/res/mipmap-xxhdpi/ic_launcher.png

"$BT/aapt2" compile --dir build/res -o build/res.zip
"$BT/aapt2" link -o build/unaligned.apk \
  -I "$ANDROID_JAR" \
  --manifest AndroidManifest.xml \
  --java build/gen \
  --min-sdk-version 24 --target-sdk-version 34 \
  --version-code "$VERSION_CODE" --version-name "$VERSION_NAME" \
  build/res.zip

javac -source 8 -target 8 -nowarn -Xlint:-options \
  -classpath "$ANDROID_JAR" \
  -d build/classes \
  $(find src build/gen -name '*.java')

"$BT/d8.bat" --lib "$ANDROID_JAR" --min-api 24 --output build/dex \
  $(find build/classes -name '*.class')

jar uf build/unaligned.apk -C build/dex classes.dex

"$BT/zipalign" -f 4 build/unaligned.apk build/aligned.apk

if [ ! -f "$KEYSTORE" ]; then
  mkdir -p "$(dirname "$KEYSTORE")"
  keytool -genkeypair -keystore "$KEYSTORE" -alias airforce \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass "$KEY_PASS" -keypass "$KEY_PASS" \
    -dname "CN=airforce test key"
fi

"$BT/apksigner.bat" sign --ks "$KEYSTORE" --ks-key-alias airforce \
  --ks-pass "pass:$KEY_PASS" --key-pass "pass:$KEY_PASS" \
  --out build/airforce.apk build/aligned.apk

"$BT/apksigner.bat" verify --verbose build/airforce.apk | head -6
ls -l build/airforce.apk
