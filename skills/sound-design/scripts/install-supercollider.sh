#!/usr/bin/env bash
# install-supercollider.sh — install a headless-capable SuperCollider for the
# HyperFrames sound-design skill.
#
#   ./install-supercollider.sh           normal install (system package manager)
#   ./install-supercollider.sh --user    NO-ROOT install: extracts distro packages
#                                        into ~/.local/share/hyperframes/sc and
#                                        writes a marker the CLI reads
#   ./install-supercollider.sh --source  build from the vendored source submodule
#                                        (external/supercollider; needs cmake, gcc)
#
# What lands: sclang + scsynth + the SCClassLibrary + the sc3-plugins UGen set.
# The engine renders offline (scsynth -N), so no audio device, JACK server or
# display is ever needed.

set -euo pipefail

MODE="${1:-}"

say()  { printf 'hf-sc install: %s\n' "$*"; }
die()  { printf 'hf-sc install: %s\n' "$*" >&2; exit 1; }

here="$(cd "$(dirname "$0")" && pwd)"
skill_root="$(dirname "$here")"

# already installed? nothing to do.
if [ -z "$MODE" ] && node "$here/hf-sc.mjs" doctor >/dev/null 2>&1; then
  say "SuperCollider already available"
  node "$here/hf-sc.mjs" doctor || true
  exit 0
fi

OS="$(uname -s)"

if [ "$MODE" = "--source" ]; then
  # Build the vendored SuperCollider (external/supercollider submodule) with the
  # IDE and Qt disabled: only sclang + scsynth + core plugins, ideal for headless.
  SRC="$skill_root/../../external/supercollider"
  [ -d "$SRC/server" ] || die "source missing — run: git submodule update --init --recursive external/supercollider"
  command -v cmake >/dev/null 2>&1 || die "cmake not found (pip install cmake)"
  BUILD="$HOME/.local/share/hyperframes/sc-build"
  PREFIX="$HOME/.local/share/hyperframes/sc"
  mkdir -p "$BUILD"
  cmake -S "$SRC" -B "$BUILD" -DCMAKE_BUILD_TYPE=Release \
    -DSC_IDE=OFF -DSC_QT=OFF -DSC_EL=OFF -DSC_VIM=OFF -DSC_ED=OFF \
    -DSUPERNOVA=OFF -DSC_ABLETON_LINK=OFF -DNATIVE=OFF \
    -DCMAKE_INSTALL_PREFIX="$PREFIX" -DINSTALL_HELP=OFF
  cmake --build "$BUILD" --parallel "$(nproc)"
  cmake --install "$BUILD"
  # class library + system plugins live under share/SuperCollider in the prefix
  python3 - <<PY
import json, os
marker = os.path.expanduser("~/.local/share/hyperframes/sc-install.json")
os.makedirs(os.path.dirname(marker), exist_ok=True)
json.dump({"prefix": "$PREFIX", "version": "source", "env": {}}, open(marker, "w"), indent=2)
print("marker:", marker)
PY
  say "built from source into $PREFIX"
  exec node "$here/hf-sc.mjs" doctor
fi

case "$OS" in
  Linux)
    if [ -x /usr/bin/apt-get ] || command -v apt-get >/dev/null 2>&1; then
      if [ "$MODE" = "--user" ] || [ "$(id -u)" != "0" ] && ! sudo -n true 2>/dev/null; then
        say "no root available — running the no-root extract into ~/.local"
        python3 "$here/fetch-debs.py"
        exec node "$here/hf-sc.mjs" doctor
      fi
      SUDO=""
      [ "$(id -u)" != "0" ] && SUDO="sudo"
      say "installing supercollider + sc3-plugins with apt"
      $SUDO apt-get update -qq || true
      $SUDO apt-get install -y supercollider sc3-plugins \
        || $SUDO apt-get install -y supercollider \
        || die "apt install failed — try: $0 --user"
      exec node "$here/hf-sc.mjs" doctor
    elif command -v pacman >/dev/null 2>&1; then
      say "installing with pacman (supercolider is in the AUR; sc3-plugins optional)"
      die "run: yay -S supercollider sc3-plugins  (then re-run doctor)"
    elif command -v dnf >/dev/null 2>&1; then
      say "installing with dnf"
      sudo dnf install -y supercollider || die "dnf install failed — try: $0 --user (Debian-family only) or build from source"
      exec node "$here/hf-sc.mjs" doctor
    else
      [ "$MODE" = "--user" ] || die "unknown package manager — try: $0 --user (apt-based) or --source"
      python3 "$here/fetch-debs.py"
      exec node "$here/hf-sc.mjs" doctor
    fi
    ;;
  Darwin)
    if command -v brew >/dev/null 2>&1; then
      say "installing with Homebrew"
      brew install supercollider || die "brew install supercollider failed"
      exec node "$here/hf-sc.mjs" doctor
    fi
    die "install Homebrew (brew.sh) first, or download the SuperCollider app from supercollider.github.io and set HF_SC_PREFIX to the .app path"
    ;;
  MINGW*|MSYS*|CYGWIN*|Windows*)
    die "Windows: run the official installer from https://supercollider.github.io/downloads, then set HF_SC_PREFIX=C:/Program Files/SuperCollider-3.13.0"
    ;;
  *)
    die "unsupported OS: $OS (build from source with: $0 --source)"
    ;;
esac
