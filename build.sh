#!/usr/bin/env bash
# 모드 jar를 빌드한다. 사용법: ./build.sh [gradle 인자...]   예) ./build.sh clean build
# JDK 25가 없으면 .jdk/ 에 내려받고(시스템에는 설치하지 않음), 효과음이 없으면 원작 배포본에서 가져온다.
set -euo pipefail
cd "$(dirname "$0")"

JAVA_REQUIRED=25

jdk_ok() {
  local v
  [ -x "$1/bin/javac" ] || return 1
  v="$("$1/bin/javac" -version 2>&1 | sed -n 's/^javac \([0-9]*\).*/\1/p')"
  [ -n "$v" ] && [ "$v" -ge "$JAVA_REQUIRED" ]
}

find_jdk() {
  local javac dir
  if [ -n "${JAVA_HOME:-}" ] && jdk_ok "$JAVA_HOME"; then echo "$JAVA_HOME"; return 0; fi
  if [ "$(uname -s)" = Darwin ] && dir="$(/usr/libexec/java_home -v "$JAVA_REQUIRED+" 2>/dev/null)" && jdk_ok "$dir"; then
    echo "$dir"; return 0
  fi
  if [ "$(uname -s)" != Darwin ] && javac="$(command -v javac)"; then
    dir="$(dirname "$(dirname "$(readlink -f "$javac")")")"
    if jdk_ok "$dir"; then echo "$dir"; return 0; fi
  fi
  for dir in "$PWD"/.jdk/* "$PWD"/.jdk/*/Contents/Home /usr/lib/jvm/*; do
    if jdk_ok "$dir"; then echo "$dir"; return 0; fi
  done
  return 1
}

download_jdk() {
  local os arch
  case "$(uname -s)" in
    Linux) os=linux ;;
    Darwin) os=mac ;;
    *) echo "지원하지 않는 OS입니다. JDK $JAVA_REQUIRED 를 설치하고 JAVA_HOME을 지정하세요." >&2; exit 1 ;;
  esac
  case "$(uname -m)" in
    x86_64|amd64) arch=x64 ;;
    arm64|aarch64) arch=aarch64 ;;
    *) echo "지원하지 않는 CPU입니다. JDK $JAVA_REQUIRED 를 설치하고 JAVA_HOME을 지정하세요." >&2; exit 1 ;;
  esac
  echo "JDK $JAVA_REQUIRED 를 찾지 못해 .jdk/ 에 내려받습니다 (Eclipse Temurin)..."
  mkdir -p .jdk
  curl -fL --progress-bar -o .jdk/jdk.download \
    "https://api.adoptium.net/v3/binary/latest/$JAVA_REQUIRED/ga/$os/$arch/jdk/hotspot/normal/eclipse"
  tar -xzf .jdk/jdk.download -C .jdk
  rm -f .jdk/jdk.download
}

if ! JDK="$(find_jdk)"; then
  download_jdk
  JDK="$(find_jdk)" || { echo "JDK를 준비하지 못했습니다." >&2; exit 1; }
fi
export JAVA_HOME="$JDK"
echo "JDK: $JAVA_HOME"

SOUNDS=src/main/resources/assets/pomkotsmechs/sounds
if [ ! -f "$SOUNDS/se_gatling.ogg" ] || [ ! -f "$SOUNDS/bgm/mass_theme.dat" ]; then
  bash scripts/fetch-sounds.sh || echo "경고: 효과음을 받지 못했습니다. 일부 소리가 없는 jar가 됩니다." >&2
fi

[ $# -gt 0 ] || set -- build
bash ./gradlew "$@"

echo
echo "완료. 결과물 (build/libs):"
find build/libs -maxdepth 1 -name '*.jar' ! -name '*-sources.jar' 2>/dev/null || true
