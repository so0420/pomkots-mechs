#!/usr/bin/env bash
# 저장소에서 제외(.gitignore)된 효과음·BGM을 원작자의 Modrinth 정식 배포본
# (Pomkots Mechs 0.0.1-alpha.8, Fabric, 1.20.1)에서 추출해 리소스 폴더에 넣는다.
# - 원작자가 의도적으로 git에서 뺀 파일이므로 추출 결과는 커밋하지 않는다(.gitignore 유지).
# - 이미 있는 파일은 덮어쓰지 않는다.
# - alpha.8 이후 추가된 se_beam2_loop / se_panel_open / se_panel_close 는 배포본에도 없다.
#   sounds.json 에서 se_beam2 / se_beep 로 대신한다.
set -euo pipefail

URL="https://cdn.modrinth.com/data/2rcrhKI8/versions/T0AMRg8m/pomkotsmechs-fabric-0.0.1-alpha.8.jar"
SHA512="cef1752182d6573e11e79eb4dff2846e61ad2b89161553db14e35706596daac6100107d73b48382c6bd314fb96a3e3ff7e770c61efe41e39a9b6302c7fc27b11"

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
DEST="${1:-$ROOT/src/main/resources/assets/pomkotsmechs/sounds}"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

echo "다운로드: $URL"
curl -fsSL -o "$TMP/mod.jar" "$URL"
echo "$SHA512  $TMP/mod.jar" | sha512sum -c --quiet -

python3 -I - "$TMP/mod.jar" "$DEST" <<'PY'
import os, sys, zipfile
jar, dest = sys.argv[1], sys.argv[2]
prefix = "assets/pomkotsmechs/sounds/"
added = skipped = 0
with zipfile.ZipFile(jar) as z:
    for name in z.namelist():
        if not name.startswith(prefix) or name.endswith("/"):
            continue
        rel = name[len(prefix):]
        if ".." in rel.split("/"):
            continue
        out = os.path.join(dest, rel)
        if os.path.exists(out):
            skipped += 1
            continue
        os.makedirs(os.path.dirname(out), exist_ok=True)
        with z.open(name) as s, open(out, "wb") as d:
            d.write(s.read())
        added += 1
print(f"추출 {added}개, 기존 파일 유지 {skipped}개 -> {dest}")
PY
