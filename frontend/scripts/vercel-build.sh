#!/usr/bin/env bash
set -euo pipefail

FRONTEND_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$FRONTEND_DIR"

has_valid_jdk() {
  if ! command -v javac >/dev/null 2>&1; then
    return 1
  fi
  local version_output major
  version_output="$(javac -version 2>&1 || true)"
  if [[ "$version_output" =~ ([0-9]+)\. ]]; then
    major="${BASH_REMATCH[1]}"
    if [[ "$major" == "1" ]]; then
      return 1
    fi
    (( major >= 17 ))
    return $?
  elif [[ "$version_output" =~ ([0-9]+) ]]; then
    major="${BASH_REMATCH[1]}"
    (( major >= 17 ))
    return $?
  fi
  return 1
}

if has_valid_jdk; then
  JAVA_HOME="$(dirname "$(dirname "$(readlink -f "$(command -v javac)")")")"
  export JAVA_HOME
  export PATH="$JAVA_HOME/bin:$PATH"
  echo "Using existing JDK at $JAVA_HOME"
else
  CORRETTO_DIR="/tmp/corretto-21"
  if [[ ! -x "$CORRETTO_DIR/bin/javac" ]]; then
    echo "Installing Amazon Corretto 21 JDK to $CORRETTO_DIR..."
    mkdir -p "$CORRETTO_DIR"
    curl -fsSL "https://corretto.aws/downloads/latest/amazon-corretto-21-x64-linux-jdk.tar.gz" \
      | tar -xz -C "$CORRETTO_DIR" --strip-components=1
  fi
  export JAVA_HOME="$CORRETTO_DIR"
  export PATH="$JAVA_HOME/bin:$PATH"
  echo "Using downloaded Amazon Corretto 21 at $JAVA_HOME"
fi

java -version
javac -version

export NODE_OPTIONS="${NODE_OPTIONS:+$NODE_OPTIONS }--max-old-space-size=2048"

chmod +x ./gradlew
./gradlew :composeApp:jsBrowserDistribution \
  --no-daemon \
  --max-workers=2 \
  -PwebOnly=true \
  -Dorg.gradle.jvmargs="-Xmx2G -XX:MaxMetaspaceSize=512m" \
  -Dkotlin.daemon.jvmargs="-Xmx2G" \
  --console=plain

DIST_DIR="$FRONTEND_DIR/composeApp/build/dist/js/productionExecutable"
if [[ ! -f "$DIST_DIR/index.html" || ! -f "$DIST_DIR/composeApp.js" ]]; then
  echo "ERROR: Expected build outputs missing in $DIST_DIR" >&2
  ls -la "$DIST_DIR" >&2 || true
  exit 1
fi

echo "Vercel KMP JS build completed successfully: $DIST_DIR"
