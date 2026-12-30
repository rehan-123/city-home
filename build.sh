set -e
cd "$(dirname "$0")"; mkdir -p out; J=/usr/lib/android-sdk/platforms/android-23/android.jar
rm -rf gen cls_a cls_s pkg out/*.dex out/*.apk; mkdir -p gen cls_a cls_s pkg/car pkg/icons pkg/walls; cp walls/*.jpg pkg/walls/; cp icons/*.jpg pkg/icons/; cp assets/*.ttf pkg/; cp car/*.jpg car/*.png car/boxes.txt pkg/car/; cp assets/reel.bin assets/reel.txt assets/map_*.png assets/map_*.jpg pkg/
aapt package -0 bin -f -m -J gen -M AndroidManifest.xml -S res -A pkg -I $J -F out/u.apk
javac --release 8 -Xlint:-options -cp $J -d cls_s $(find stubs -name "*.java") 2>&1 | grep -v Picked || true
javac --release 8 -Xlint:-options -cp cls_s:$J -d cls_a src/com/rehan/cityhome/*.java gen/com/rehan/cityhome/R.java 2>&1 | grep -v Picked || true
dalvik-exchange --dex --min-sdk-version=26 --output=out/classes.dex cls_a 2>&1 | grep -v Picked || true
(cd out && aapt add u.apk classes.dex >/dev/null && zipalign -f 4 u.apk a.apk)
[ -f key.jks ] || keytool -genkeypair -keystore key.jks -storepass "${KEYPASS:?set KEYPASS to your own signing password}" -keypass "${KEYPASS:?set KEYPASS to your own signing password}" -alias c -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=City Home" 2>/dev/null
apksigner sign --ks key.jks --ks-pass pass:"${KEYPASS:?set KEYPASS to your own signing password}" --min-sdk-version 26 --out out/CityHome.apk out/a.apk 2>&1 | grep -v Picked || true
apksigner verify --min-sdk-version 26 -v out/CityHome.apk 2>&1 | grep -iE 'verif|error' | head -4
ls -la out/CityHome.apk; aapt dump badging out/CityHome.apk | grep -E 'package|launchable|sdk'
