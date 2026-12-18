#!/bin/sh
set -eu
cd "$(dirname "$0")"
android_jar="${ANDROID_JAR:-$PREFIX/share/android-sdk/android.jar}"
keystore="${ANDROID_DEBUG_KEYSTORE:-$HOME/debug.keystore}"
build_dir="$(mktemp -d "$PWD/build.XXXXXXXX")"
trap 'python -c "import shutil, sys; shutil.rmtree(sys.argv[1])" "$build_dir"' EXIT
mkdir -p "$build_dir/classes" "$build_dir/game" "$build_dir/dex" "$build_dir/tools"
python - "$build_dir" <<'PY'
from pathlib import Path
import sys
from zipfile import ZipFile

build = Path(sys.argv[1])
for folder in ('assets', 'res/drawable'):
    (build / folder).mkdir(parents=True)
with ZipFile('game/original.jar') as source:
    for item in source.infolist():
        if item.is_dir() or item.filename.startswith('META-INF/'):
            continue
        name = Path(item.filename)
        if len(name.parts) != 1:
            raise ValueError(f'Unexpected entry: {item.filename}')
        folder = 'game' if name.suffix == '.class' else 'assets'
        (build / folder / name.name).write_bytes(source.read(item))
    (build / 'res/drawable/ic_launcher.png').write_bytes(source.read('icon.png'))
PY
javac -d "$build_dir/tools" tools/PatchResources.java
java -cp "$build_dir/tools" PatchResources "$build_dir/game"
find app/src/main/java -name '*.java' > "$build_dir/sources"
javac --release 8 -cp "$android_jar" -d "$build_dir/classes" @"$build_dir/sources"
jar cf "$build_dir/classes.jar" -C "$build_dir/classes" . -C "$build_dir/game" .
d8 --lib "$android_jar" --min-api 21 --output "$build_dir/dex" "$build_dir/classes.jar"
aapt package -f -M app/src/main/AndroidManifest.xml -S "$build_dir/res" -A "$build_dir/assets" \
    -I "$android_jar" -F "$build_dir/unsigned.apk"
(cd "$build_dir/dex" && aapt add "$build_dir/unsigned.apk" classes.dex)
zipalign -f 4 "$build_dir/unsigned.apk" "$build_dir/aligned.apk"
apksigner sign --ks "$keystore" --ks-pass pass:android --key-pass pass:android \
    --v4-signing-enabled false --out GangstarMiami.apk "$build_dir/aligned.apk"
apksigner verify GangstarMiami.apk
